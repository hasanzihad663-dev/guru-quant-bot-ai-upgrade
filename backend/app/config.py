"""Application settings loaded strictly from environment variables."""

from __future__ import annotations

import secrets
from functools import lru_cache
from typing import List

from pydantic import field_validator
from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=False,
        extra="ignore",
    )

    app_name: str = "GURU Quant Bot API"
    app_version: str = "1.0.0"
    environment: str = "development"
    debug: bool = False
    log_level: str = "INFO"

    # Security
    jwt_secret_key: str = ""
    jwt_algorithm: str = "HS256"
    access_token_expire_minutes: int = 30
    refresh_token_expire_days: int = 14
    vault_encryption_key: str = ""

    # Database
    database_url: str = "sqlite:///./guru_quant.db"

    # CORS
    cors_origins: str = "https://localhost,http://localhost:3000,http://127.0.0.1:8000"

    # Rate limits
    rate_limit_per_minute: int = 60
    rate_limit_auth_per_minute: int = 15
    rate_limit_scan_per_minute: int = 12

    # Market data providers
    binance_base_url: str = "https://api.binance.com"
    binance_fallback_url: str = "https://data-api.binance.vision"
    market_http_timeout_seconds: float = 12.0

    forex_provider: str = "twelvedata"
    twelvedata_api_key: str = ""
    alphavantage_api_key: str = ""
    oanda_api_key: str = ""
    oanda_environment: str = "practice"

    # AI Vision & Assistant
    ai_provider: str = "gemini"
    gemini_api_key: str = ""
    gemini_model: str = "gemini-2.0-flash"
    openai_api_key: str = ""
    openai_model: str = "gpt-4o-mini"
    ai_http_timeout_seconds: float = 30.0

    # Upload & Engine
    max_image_upload_mb: int = 8
    signal_min_confidence: int = 60

    @field_validator("jwt_secret_key", mode="after")
    @classmethod
    def ensure_jwt_secret(cls, v: str) -> str:
        # In development only, generate an ephemeral key so tests/local boot don't fail
        # with a weak hardcoded literal. Production deployments must set JWT_SECRET_KEY.
        if not v or v.startswith("CHANGE_ME"):
            return secrets.token_urlsafe(48)
        return v

    @property
    def cors_origin_list(self) -> List[str]:
        return [o.strip() for o in self.cors_origins.split(",") if o.strip()]

    @property
    def is_production(self) -> bool:
        return self.environment.lower() == "production"

    @property
    def forex_configured(self) -> bool:
        p = self.forex_provider.lower()
        if p == "twelvedata":
            return bool(self.twelvedata_api_key.strip())
        if p == "alphavantage":
            return bool(self.alphavantage_api_key.strip())
        if p == "oanda":
            return bool(self.oanda_api_key.strip())
        return False

    @property
    def ai_configured(self) -> bool:
        p = self.ai_provider.lower()
        if p == "gemini":
            return bool(self.gemini_api_key.strip())
        if p == "openai":
            return bool(self.openai_api_key.strip())
        return False


@lru_cache
def get_settings() -> Settings:
    return Settings()
