"""Strategy backtesting endpoints."""

from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, Query, Request
from sqlalchemy.orm import Session

from app.config import get_settings
from app.database import get_db
from app.models import BacktestRun, User
from app.rate_limit import enforce_rate_limit
from app.schemas import BacktestRequest, BacktestResponse, BacktestTrade
from app.security import get_current_user
from app.services.backtester import run_backtest
from app.services.market_data import MarketDataError, fetch_klines, normalize_symbol

router = APIRouter(prefix="/backtest", tags=["Backtesting"])


@router.post("/run", response_model=BacktestResponse)
def execute_backtest(
    payload: BacktestRequest,
    request: Request,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    enforce_rate_limit(request, "backtest_run", get_settings().rate_limit_scan_per_minute)
    sym = normalize_symbol(payload.symbol)
    try:
        candles, provider = fetch_klines(
            sym, payload.asset_class, payload.timeframe, limit=payload.limit, db=db, user_id=user.id
        )
    except MarketDataError as exc:
        raise HTTPException(status_code=exc.status_code, detail=str(exc))

    try:
        metrics = run_backtest(
            candles=candles,
            strategy=payload.strategy,
            initial_capital=payload.initial_capital,
            risk_per_trade_pct=payload.risk_per_trade_pct,
            fee_pct=payload.fee_pct,
        )
    except ValueError as exc:
        raise HTTPException(status_code=400, detail=str(exc))

    rec = BacktestRun(
        user_id=user.id,
        asset_class=payload.asset_class,
        symbol=sym,
        timeframe=payload.timeframe,
        strategy=payload.strategy,
        initial_capital=metrics["initial_capital"],
        final_equity=metrics["final_equity"],
        total_return_pct=metrics["total_return_pct"],
        win_rate_pct=metrics["win_rate_pct"],
        total_trades=metrics["total_trades"],
        max_drawdown_pct=metrics["max_drawdown_pct"],
        profit_factor=metrics["profit_factor"],
        metrics_json={
            "provider": provider,
            "bars_tested": metrics["bars_tested"],
            "winning_trades": metrics["winning_trades"],
            "losing_trades": metrics["losing_trades"],
            "trades": metrics["trades"][-100:],
        },
    )
    db.add(rec)
    db.commit()
    db.refresh(rec)

    return BacktestResponse(
        id=rec.id,
        symbol=rec.symbol,
        asset_class=rec.asset_class,
        timeframe=rec.timeframe,
        strategy=rec.strategy,
        provider=provider,
        bars_tested=metrics["bars_tested"],
        initial_capital=metrics["initial_capital"],
        final_equity=metrics["final_equity"],
        total_return_pct=metrics["total_return_pct"],
        win_rate_pct=metrics["win_rate_pct"],
        total_trades=metrics["total_trades"],
        winning_trades=metrics["winning_trades"],
        losing_trades=metrics["losing_trades"],
        max_drawdown_pct=metrics["max_drawdown_pct"],
        profit_factor=metrics["profit_factor"],
        trades=[BacktestTrade(**t) for t in metrics["trades"][-100:]],
        created_at=rec.created_at,
    )


@router.get("/history", response_model=list[dict])
def backtest_history(
    limit: int = Query(default=25, ge=1, le=100),
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    rows = (
        db.query(BacktestRun)
        .filter(BacktestRun.user_id == user.id)
        .order_by(BacktestRun.created_at.desc())
        .limit(limit)
        .all()
    )
    return [
        {
            "id": r.id,
            "symbol": r.symbol,
            "asset_class": r.asset_class,
            "timeframe": r.timeframe,
            "strategy": r.strategy,
            "initial_capital": r.initial_capital,
            "final_equity": r.final_equity,
            "total_return_pct": r.total_return_pct,
            "win_rate_pct": r.win_rate_pct,
            "total_trades": r.total_trades,
            "max_drawdown_pct": r.max_drawdown_pct,
            "profit_factor": r.profit_factor,
            "created_at": r.created_at.isoformat(),
        }
        for r in rows
    ]
