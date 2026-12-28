"""Cloud database delta synchronization endpoints (multi-device push/pull)."""

from __future__ import annotations

from datetime import datetime, timezone
from typing import Optional

from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session

from app.database import get_db
from app.models import SignalRecord, User
from app.routers.analysis import _to_signal_response
from app.schemas import SyncPullResponse, SyncPushRequest, SyncPushResponse
from app.security import get_current_user
from app.services.market_data import normalize_symbol

router = APIRouter(prefix="/sync", tags=["Cloud Sync"])


@router.post("/push", response_model=SyncPushResponse)
def push_records(
    payload: SyncPushRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    accepted = 0
    updated = 0
    for item in payload.signals:
        existing = (
            db.query(SignalRecord)
            .filter(SignalRecord.user_id == user.id, SignalRecord.client_id == item.client_id)
            .first()
        )
        if existing:
            existing.action = item.action
            existing.confidence = item.confidence
            existing.entry_price = item.entry_price
            existing.stop_loss = item.stop_loss
            existing.take_profit = item.take_profit
            existing.trend = item.trend
            existing.reasons_json = item.reasons
            existing.explanation = item.explanation
            existing.is_deleted = item.is_deleted
            updated += 1
        else:
            db.add(
                SignalRecord(
                    user_id=user.id,
                    client_id=item.client_id,
                    source="manual_sync",
                    asset_class=item.asset_class,
                    symbol=normalize_symbol(item.symbol),
                    timeframe=item.timeframe,
                    action=item.action,
                    confidence=item.confidence,
                    entry_price=item.entry_price,
                    stop_loss=item.stop_loss,
                    take_profit=item.take_profit,
                    trend=item.trend,
                    reasons_json=item.reasons,
                    explanation=item.explanation,
                    signal_timestamp=item.signal_timestamp,
                    is_deleted=item.is_deleted,
                )
            )
            accepted += 1
    db.commit()
    return SyncPushResponse(
        accepted=accepted,
        updated=updated,
        server_timestamp=datetime.now(timezone.utc),
    )


@router.get("/pull", response_model=SyncPullResponse)
def pull_records(
    since: Optional[datetime] = Query(default=None),
    limit: int = Query(default=100, ge=1, le=200),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    q = db.query(SignalRecord).filter(SignalRecord.user_id == user.id)
    if since is not None:
        q = q.filter(SignalRecord.updated_at > since)
    rows = q.order_by(SignalRecord.updated_at.asc()).limit(limit + 1).all()
    has_more = len(rows) > limit
    page = rows[:limit]
    return SyncPullResponse(
        signals=[_to_signal_response(r) for r in page],
        server_timestamp=datetime.now(timezone.utc),
        has_more=has_more,
    )
