"""Chart screenshot scanner endpoint."""

from __future__ import annotations

from datetime import datetime, timezone

from fastapi import APIRouter, Depends, File, Form, HTTPException, Request, UploadFile
from sqlalchemy.orm import Session

from app.config import get_settings
from app.database import get_db
from app.models import ChartScanRecord, SignalRecord, User
from app.rate_limit import enforce_rate_limit
from app.schemas import SignalResponse
from app.security import get_current_user
from app.services.chart_scanner import ChartScannerError, scan_chart_image

router = APIRouter(prefix="/scanner", tags=["Chart Scanner"])


@router.post("/chart", response_model=SignalResponse)
async def scan_chart(
    request: Request,
    file: UploadFile = File(...),
    symbol_hint: str = Form(default=""),
    timeframe_hint: str = Form(default=""),
    asset_class: str = Form(default="crypto"),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    enforce_rate_limit(request, "scanner_chart", get_settings().rate_limit_scan_per_minute)
    raw_bytes = await file.read()
    try:
        parsed, meta, provider_used = scan_chart_image(
            raw_bytes=raw_bytes,
            filename=file.filename or "chart.png",
            symbol_hint=symbol_hint.strip(),
            timeframe_hint=timeframe_hint.strip(),
            db=db,
            user_id=user.id,
        )
    except ChartScannerError as exc:
        raise HTTPException(status_code=exc.status_code, detail=str(exc))

    now = datetime.now(timezone.utc)
    action = str(parsed.get("action", "WAIT")).upper()
    if action not in {"BUY", "SELL", "WAIT"}:
        action = "WAIT"

    try:
        confidence = float(parsed.get("confidence") or 0.0)
    except (TypeError, ValueError):
        confidence = 0.0
    confidence = max(0.0, min(100.0, confidence))

    symbol_final = str(parsed.get("symbol_detected") or symbol_hint or "UNKNOWN").upper()[:32]
    tf_final = str(parsed.get("timeframe_detected") or timeframe_hint or "UNKNOWN")[:16]
    ac_final = "forex" if asset_class.lower() == "forex" else "crypto"

    scan_rec = ChartScanRecord(
        user_id=user.id,
        filename=(file.filename or "chart.png")[:255],
        image_width=meta["width"],
        image_height=meta["height"],
        image_format=meta["format"],
        symbol_hint=symbol_hint.strip()[:32],
        timeframe_hint=timeframe_hint.strip()[:16],
        ai_provider=provider_used,
        result_json=parsed,
    )
    db.add(scan_rec)

    def _safe_float(v):
        try:
            return float(v) if v is not None else None
        except (TypeError, ValueError):
            return None

    sig_rec = SignalRecord(
        user_id=user.id,
        source="chart_scan",
        asset_class=ac_final,
        symbol=symbol_final,
        timeframe=tf_final,
        action=action,
        confidence=confidence,
        entry_price=_safe_float(parsed.get("entry_price")),
        stop_loss=_safe_float(parsed.get("stop_loss")),
        take_profit=_safe_float(parsed.get("take_profit")),
        trend=str(parsed.get("trend") or "UNKNOWN")[:32],
        indicators_json=parsed.get("indicators") if isinstance(parsed.get("indicators"), dict) else {},
        patterns_json=parsed.get("patterns") if isinstance(parsed.get("patterns"), list) else [],
        support_levels_json=parsed.get("support_levels") if isinstance(parsed.get("support_levels"), list) else [],
        resistance_levels_json=parsed.get("resistance_levels") if isinstance(parsed.get("resistance_levels"), list) else [],
        reasons_json=parsed.get("reasons") if isinstance(parsed.get("reasons"), list) else [],
        explanation=str(parsed.get("explanation") or ""),
        data_provider=provider_used,
        signal_timestamp=now,
    )
    db.add(sig_rec)
    db.commit()
    db.refresh(sig_rec)

    return SignalResponse(
        id=sig_rec.id,
        source=sig_rec.source,
        asset_class=sig_rec.asset_class,
        symbol=sig_rec.symbol,
        timeframe=sig_rec.timeframe,
        action=sig_rec.action,  # type: ignore[arg-type]
        confidence=sig_rec.confidence,
        entry_price=sig_rec.entry_price,
        stop_loss=sig_rec.stop_loss,
        take_profit=sig_rec.take_profit,
        trend=sig_rec.trend,
        indicators=sig_rec.indicators_json,
        patterns=sig_rec.patterns_json,
        support_levels=sig_rec.support_levels_json,
        resistance_levels=sig_rec.resistance_levels_json,
        reasons=sig_rec.reasons_json,
        explanation=sig_rec.explanation,
        data_provider=sig_rec.data_provider,
        signal_timestamp=sig_rec.signal_timestamp,
    )
