"""Deterministic unit tests for the strategy backtester."""

from __future__ import annotations

import math
import pytest

from app.schemas import Candle
from app.services.backtester import run_backtest


def _make_swing_series(n: int = 260) -> list[Candle]:
    candles = []
    price = 100.0
    for i in range(n):
        # Alternating multi-week trends to trigger entries & exits cleanly
        drift = 1.1 if (i // 35) % 2 == 0 else -0.9
        wave = 0.4 * math.sin(i / 2.5)
        open_p = price
        close_p = max(15.0, open_p + drift + wave)
        high_p = max(open_p, close_p) + 1.2
        low_p = min(open_p, close_p) - 1.2
        candles.append(Candle(timestamp=1_700_000_000_000 + i * 3_600_000, open=open_p, high=high_p, low=low_p, close=close_p, volume=1000))
        price = close_p
    return candles


def test_backtest_runs_and_accounts_properly():
    candles = _make_swing_series(260)
    res = run_backtest(candles, strategy="ema_crossover", initial_capital=10000.0, risk_per_trade_pct=1.0, fee_pct=0.05)
    assert res["bars_tested"] == 205
    assert res["total_trades"] > 0
    assert res["winning_trades"] + res["losing_trades"] == res["total_trades"]
    assert res["max_drawdown_pct"] >= 0.0
    sum_pnl = sum(t["pnl"] for t in res["trades"])
    assert abs((10000.0 + sum_pnl) - res["final_equity"]) < 0.5


def test_backtest_rejects_too_few_candles():
    with pytest.raises(ValueError):
        run_backtest(_make_swing_series(40))
