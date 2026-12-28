"""Authentication, user preferences, and encrypted server-side API key vault."""

from __future__ import annotations

from datetime import datetime, timezone

from fastapi import APIRouter, Depends, HTTPException, Request, status
from sqlalchemy.orm import Session

from app.config import get_settings
from app.database import get_db
from app.models import EncryptedApiKey, RefreshTokenRecord, User
from app.rate_limit import enforce_rate_limit
from app.schemas import (
    ApiKeyStatus,
    ApiKeyUpsertRequest,
    LoginRequest,
    RefreshRequest,
    RegisterRequest,
    TokenResponse,
    UpdatePreferencesRequest,
    UserProfile,
)
from app.security import (
    create_access_token,
    create_refresh_token_string,
    encrypt_secret,
    get_current_user,
    hash_password,
    hash_token,
    mask_key_hint,
    verify_password,
)

router = APIRouter(prefix="/auth", tags=["Auth & Vault"])


def _issue_tokens(user: User, db: Session) -> TokenResponse:
    access_token, expires_in = create_access_token(user.id, user.email)
    refresh_raw, refresh_exp = create_refresh_token_string()
    db.add(
        RefreshTokenRecord(
            user_id=user.id,
            token_hash=hash_token(refresh_raw),
            expires_at=refresh_exp,
            revoked=False,
        )
    )
    db.commit()
    return TokenResponse(
        access_token=access_token,
        refresh_token=refresh_raw,
        expires_in=expires_in,
        user=UserProfile.model_validate(user),
    )


@router.post("/register", response_model=TokenResponse, status_code=status.HTTP_201_CREATED)
def register(payload: RegisterRequest, request: Request, db: Session = Depends(get_db)):
    enforce_rate_limit(request, "auth_register", get_settings().rate_limit_auth_per_minute)
    email = payload.email.lower().strip()
    existing = db.query(User).filter(User.email == email).first()
    if existing:
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="An account with this email already exists.")
    user = User(
        email=email,
        full_name=payload.full_name.strip(),
        password_hash=hash_password(payload.password),
    )
    db.add(user)
    db.commit()
    db.refresh(user)
    return _issue_tokens(user, db)


@router.post("/login", response_model=TokenResponse)
def login(payload: LoginRequest, request: Request, db: Session = Depends(get_db)):
    enforce_rate_limit(request, "auth_login", get_settings().rate_limit_auth_per_minute)
    email = payload.email.lower().strip()
    user = db.query(User).filter(User.email == email).first()
    if not user or not verify_password(payload.password, user.password_hash):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid email or password.")
    if not user.is_active:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Account is disabled.")
    return _issue_tokens(user, db)


@router.post("/refresh", response_model=TokenResponse)
def refresh_token(payload: RefreshRequest, request: Request, db: Session = Depends(get_db)):
    enforce_rate_limit(request, "auth_refresh", get_settings().rate_limit_auth_per_minute)
    th = hash_token(payload.refresh_token)
    rec = db.query(RefreshTokenRecord).filter(RefreshTokenRecord.token_hash == th).first()
    if not rec or rec.revoked:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid or revoked refresh token.")
    exp = rec.expires_at
    if exp.tzinfo is None:
        exp = exp.replace(tzinfo=timezone.utc)
    if exp <= datetime.now(timezone.utc):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Refresh token expired.")
    user = db.get(User, rec.user_id)
    if not user or not user.is_active:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="User not active.")
    rec.revoked = True
    db.add(rec)
    return _issue_tokens(user, db)


@router.post("/logout")
def logout(payload: RefreshRequest, db: Session = Depends(get_db)):
    th = hash_token(payload.refresh_token)
    rec = db.query(RefreshTokenRecord).filter(RefreshTokenRecord.token_hash == th).first()
    if rec:
        rec.revoked = True
        db.commit()
    return {"status": "logged_out"}


@router.get("/me", response_model=UserProfile)
def get_me(user: User = Depends(get_current_user)):
    return UserProfile.model_validate(user)


@router.patch("/me/preferences", response_model=UserProfile)
def update_preferences(
    payload: UpdatePreferencesRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    if payload.robot_enabled is not None:
        user.robot_enabled = payload.robot_enabled
    if payload.default_symbol is not None:
        user.default_symbol = payload.default_symbol.upper().strip()
    if payload.default_timeframe is not None:
        user.default_timeframe = payload.default_timeframe.strip()
    db.commit()
    db.refresh(user)
    return UserProfile.model_validate(user)


@router.get("/api-keys", response_model=list[ApiKeyStatus])
def list_api_keys(user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    settings = get_settings()
    user_keys = {
        k.provider: k
        for k in db.query(EncryptedApiKey).filter(EncryptedApiKey.user_id == user.id).all()
    }
    env_map = {
        "twelvedata": settings.twelvedata_api_key,
        "alphavantage": settings.alphavantage_api_key,
        "oanda": settings.oanda_api_key,
        "gemini": settings.gemini_api_key,
        "openai": settings.openai_api_key,
    }
    out: list[ApiKeyStatus] = []
    for provider, env_val in env_map.items():
        if provider in user_keys:
            k = user_keys[provider]
            out.append(ApiKeyStatus(provider=provider, key_hint=k.key_hint, source="user_vault", updated_at=k.updated_at))
        elif env_val.strip():
            out.append(ApiKeyStatus(provider=provider, key_hint=mask_key_hint(env_val), source="server_env"))
    return out


@router.put("/api-keys", response_model=ApiKeyStatus)
def upsert_api_key(
    payload: ApiKeyUpsertRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    encrypted = encrypt_secret(payload.api_key.strip())
    hint = mask_key_hint(payload.api_key)
    existing = (
        db.query(EncryptedApiKey)
        .filter(EncryptedApiKey.user_id == user.id, EncryptedApiKey.provider == payload.provider)
        .first()
    )
    if existing:
        existing.encrypted_value = encrypted
        existing.key_hint = hint
        db.commit()
        db.refresh(existing)
        rec = existing
    else:
        rec = EncryptedApiKey(
            user_id=user.id,
            provider=payload.provider,
            encrypted_value=encrypted,
            key_hint=hint,
        )
        db.add(rec)
        db.commit()
        db.refresh(rec)
    return ApiKeyStatus(provider=rec.provider, key_hint=rec.key_hint, source="user_vault", updated_at=rec.updated_at)


@router.delete("/api-keys/{provider}")
def delete_api_key(provider: str, user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    rec = (
        db.query(EncryptedApiKey)
        .filter(EncryptedApiKey.user_id == user.id, EncryptedApiKey.provider == provider.lower())
        .first()
    )
    if not rec:
        raise HTTPException(status_code=status.HTTP_404_NOT_FOUND, detail="Key not found in vault.")
    db.delete(rec)
    db.commit()
    return {"status": "deleted", "provider": provider.lower()}
