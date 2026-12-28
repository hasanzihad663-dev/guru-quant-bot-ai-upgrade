"""Server health monitoring endpoints — strictly truthful, never fakes online status."""

from __future__ import annotations

import time
from datetime import datetime, timezone

from fastapi import APIRouter

from app.config import get_settings
from app.database import check_db_health
from app.services.market_data import check_live_crypto_reachability

router = APIRouter(prefix="/health", tags=["Health"])
_START_TIME = time.monotonic()


@router.get("/live")
def liveness() -> dict:
    return {
        "status": "ok",
        "uptime_seconds": round(time.monotonic() - _START_TIME, 1),
        "timestamp": datetime.now(timezone.utc).isoformat(),
    }


@router.get("")
def full_health(check_external: bool = False) -> dict:
    settings = get_settings()
    db_ok, db_msg = check_db_health()

    crypto_status = "configured_public_api"
    if check_external:
        reachable, detail = check_live_crypto_reachability()
        crypto_status = detail if reachable else "unreachable"

    overall = "healthy" if db_ok else "degraded"
    return {
        "status": overall,
        "app": settings.app_name,
        "version": settings.app_version,
        "environment": settings.environment,
        "uptime_seconds": round(time.monotonic() - _START_TIME, 1),
        "database": {"connected": db_ok, "detail": db_msg},
        "providers": {
            "crypto": {"provider": "binance", "status": crypto_status},
            "forex": {
                "provider": settings.forex_provider,
                "configured": settings.forex_configured,
                "status": "configured" if settings.forex_configured else "api_key_missing",
            },
            "ai_vision": {
                "provider": settings.ai_provider,
                "configured": settings.ai_configured,
                "status": "configured" if settings.ai_configured else "api_key_missing",
            },
        },
        "timestamp": datetime.now(timezone.utc).isoformat(),
    }
