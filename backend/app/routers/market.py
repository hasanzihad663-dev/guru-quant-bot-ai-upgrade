"""Live market data endpoints for Crypto & Forex."""

from __future__ import annotations

from typing import Literal

from fastapi import APIRouter, Depends, HTTPException, Query, Request
from sqlalchemy.orm import Session

from app.config import get_settings
from app.database import get_db
from app.models import User
from app.rate_limit import enforce_rate_limit
from app.schemas import KlinesResponse, QuoteResponse
from app.security import get_current_user
from app.services.market_data import CRYPTO_SYMBOLS, FOREX_SYMBOLS, MarketDataError, fetch_klines, normalize_symbol

router = APIRouter(prefix="/market", tags=["Market Data"])


@router.get("/symbols")
def list_symbols() -> dict:
    return {
        "crypto": CRYPTO_SYMBOLS,
        "forex": FOREX_SYMBOLS,
        "timeframes": ["1m", "5m", "15m", "30m", "1h", "4h", "1d"],
    }


@router.get("/klines", response_model=KlinesResponse)
def get_klines(
    request: Request,
    symbol: str = Query(..., min_length=3, max_length=20),
    asset_class: Literal["crypto", "forex"] = "crypto",
    timeframe: Literal["1m", "5m", "15m", "30m", "1h", "4h", "1d"] = "1h",
    limit: int = Query(default=150, ge=10, le=500),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    enforce_rate_limit(request, "market_klines", get_settings().rate_limit_per_minute)
    try:
        candles, provider = fetch_klines(symbol, asset_class, timeframe, limit=limit, db=db, user_id=user.id)
    except MarketDataError as exc:
        raise HTTPException(status_code=exc.status_code, detail=str(exc))
    return KlinesResponse(
        symbol=normalize_symbol(symbol),
        asset_class=asset_class,
        timeframe=timeframe,
        provider=provider,
        candles=candles,
    )


@router.get("/quote", response_model=QuoteResponse)
def get_quote(
    request: Request,
    symbol: str = Query(..., min_length=3, max_length=20),
    asset_class: Literal["crypto", "forex"] = "crypto",
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    enforce_rate_limit(request, "market_quote", get_settings().rate_limit_per_minute)
    try:
        candles, provider = fetch_klines(symbol, asset_class, "1m", limit=10, db=db, user_id=user.id)
    except MarketDataError as exc:
        raise HTTPException(status_code=exc.status_code, detail=str(exc))
    latest = candles[-1]
    return QuoteResponse(
        symbol=normalize_symbol(symbol),
        asset_class=asset_class,
        price=latest.close,
        timestamp=latest.timestamp,
        provider=provider,
    )
