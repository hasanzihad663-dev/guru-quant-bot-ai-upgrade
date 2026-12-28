"""Signal generation, multi-timeframe analysis, history persistence, and AI assistant."""

from __future__ import annotations

from datetime import datetime, timezone
from typing import Optional

from fastapi import APIRouter, Depends, HTTPException, Query, Request
from sqlalchemy.orm import Session

from app.config import get_settings
from app.database import get_db
from app.models import SignalRecord, User
from app.rate_limit import enforce_rate_limit
from app.schemas import (
    AssistantRequest,
    AssistantResponse,
    MultiTimeframeRequest,
    MultiTimeframeResponse,
    SignalRequest,
    SignalResponse,
)
from app.security import get_current_user
from app.services.ai_assistant import answer_question
from app.services.market_data import MarketDataError, fetch_klines, normalize_symbol
from app.services.trading_engine import analyze_candles, compute_mtf_consensus

router = APIRouter(prefix="/analysis", tags=["Analysis & Signals"])


def _to_signal_response(rec: SignalRecord) -> SignalResponse:
    return SignalResponse(
        id=rec.id,
        source=rec.source,
        asset_class=rec.asset_class,
        symbol=rec.symbol,
        timeframe=rec.timeframe,
        action=rec.action,  # type: ignore[arg-type]
        confidence=rec.confidence,
        entry_price=rec.entry_price,
        stop_loss=rec.stop_loss,
        take_profit=rec.take_profit,
        trend=rec.trend,
        indicators=rec.indicators_json or {},
        patterns=rec.patterns_json or [],
        support_levels=rec.support_levels_json or [],
        resistance_levels=rec.resistance_levels_json or [],
        reasons=rec.reasons_json or [],
        explanation=rec.explanation or "",
        data_provider=rec.data_provider or "",
        signal_timestamp=rec.signal_timestamp,
    )


def _persist_signal(db: Session, user_id: str, result: dict) -> SignalRecord:
    rec = SignalRecord(
        user_id=user_id,
        source=result["source"],
        asset_class=result["asset_class"],
        symbol=result["symbol"],
        timeframe=result["timeframe"],
        action=result["action"],
        confidence=result["confidence"],
        entry_price=result["entry_price"],
        stop_loss=result["stop_loss"],
        take_profit=result["take_profit"],
        trend=result["trend"],
        indicators_json=result["indicators"],
        patterns_json=result["patterns"],
        support_levels_json=result["support_levels"],
        resistance_levels_json=result["resistance_levels"],
        reasons_json=result["reasons"],
        explanation=result["explanation"],
        data_provider=result["data_provider"],
        signal_timestamp=result["signal_timestamp"],
    )
    db.add(rec)
    db.commit()
    db.refresh(rec)
    return rec


@router.post("/signal", response_model=SignalResponse)
def generate_signal(
    payload: SignalRequest,
    request: Request,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    enforce_rate_limit(request, "analysis_signal", get_settings().rate_limit_per_minute)
    sym = normalize_symbol(payload.symbol)
    try:
        candles, provider = fetch_klines(
            sym, payload.asset_class, payload.timeframe, limit=payload.limit, db=db, user_id=user.id
        )
    except MarketDataError as exc:
        raise HTTPException(status_code=exc.status_code, detail=str(exc))

    result = analyze_candles(candles, sym, payload.asset_class, payload.timeframe, provider)
    rec = _persist_signal(db, user.id, result)
    return _to_signal_response(rec)


@router.post("/multi-timeframe", response_model=MultiTimeframeResponse)
def multi_timeframe_analysis(
    payload: MultiTimeframeRequest,
    request: Request,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    enforce_rate_limit(request, "analysis_mtf", get_settings().rate_limit_per_minute)
    sym = normalize_symbol(payload.symbol)
    results: list[dict] = []
    responses: list[SignalResponse] = []

    for tf in payload.timeframes:
        try:
            candles, provider = fetch_klines(sym, payload.asset_class, tf, limit=220, db=db, user_id=user.id)
        except MarketDataError as exc:
            raise HTTPException(status_code=exc.status_code, detail=f"[{tf}] {exc}")
        res = analyze_candles(candles, sym, payload.asset_class, tf, provider)
        rec = _persist_signal(db, user.id, res)
        results.append(res)
        responses.append(_to_signal_response(rec))

    action, conf, summary = compute_mtf_consensus(results)
    return MultiTimeframeResponse(
        symbol=sym,
        asset_class=payload.asset_class,
        consensus_action=action,
        consensus_confidence=conf,
        alignment_summary=summary,
        timeframe_results=responses,
        signal_timestamp=datetime.now(timezone.utc),
    )


@router.get("/signals", response_model=list[SignalResponse])
def list_signal_history(
    symbol: Optional[str] = Query(default=None, max_length=20),
    action: Optional[str] = Query(default=None, pattern="^(BUY|SELL|WAIT)$"),
    limit: int = Query(default=50, ge=1, le=200),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    q = db.query(SignalRecord).filter(SignalRecord.user_id == user.id, SignalRecord.is_deleted.is_(False))
    if symbol:
        q = q.filter(SignalRecord.symbol == normalize_symbol(symbol))
    if action:
        q = q.filter(SignalRecord.action == action)
    rows = q.order_by(SignalRecord.signal_timestamp.desc()).limit(limit).all()
    return [_to_signal_response(r) for r in rows]


@router.post("/assistant", response_model=AssistantResponse)
def ask_assistant(
    payload: AssistantRequest,
    request: Request,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    enforce_rate_limit(request, "analysis_assistant", get_settings().rate_limit_scan_per_minute)
    grounded_dict = None
    grounded_resp = None
    if payload.symbol:
        sym = normalize_symbol(payload.symbol)
        try:
            candles, provider = fetch_klines(sym, payload.asset_class, payload.timeframe, limit=220, db=db, user_id=user.id)
            grounded_dict = analyze_candles(candles, sym, payload.asset_class, payload.timeframe, provider)
            rec = _persist_signal(db, user.id, grounded_dict)
            grounded_resp = _to_signal_response(rec)
        except MarketDataError:
            grounded_dict = None

    answer, provider_used = answer_question(payload.question, grounded_dict, db=db, user_id=user.id)
    return AssistantResponse(
        answer=answer,
        provider=provider_used,
        grounded_signal=grounded_resp,
        timestamp=datetime.now(timezone.utc),
    )
