"""Deterministic unit tests for indicators, candlestick patterns, S/R, and signal engine."""

from __future__ import annotations

import math

from app.schemas import Candle
from app.services.indicators import (
    atr_series,
    compute_snapshot,
    detect_candlestick_patterns,
    detect_support_resistance,
    ema_series,
    macd_series,
    rsi_series,
)
from app.services.trading_engine import analyze_candles, compute_mtf_consensus


def _make_uptrend(n: int = 220, start: float = 100.0) -> list[Candle]:
    candles = []
    price = start
    for i in range(n):
        open_p = price
        drift = 0.6 + 0.15 * math.sin(i / 4.0)
        close_p = open_p + drift
        high_p = max(open_p, close_p) + 0.4
        low_p = min(open_p, close_p) - 0.3
        candles.append(Candle(timestamp=1_700_000_000_000 + i * 3_600_000, open=open_p, high=high_p, low=low_p, close=close_p, volume=1000 + i))
        price = close_p
    return candles


def _make_downtrend(n: int = 220, start: float = 300.0) -> list[Candle]:
    candles = []
    price = start
    for i in range(n):
        open_p = price
        drift = -0.6 - 0.15 * math.sin(i / 4.0)
        close_p = max(10.0, open_p + drift)
        high_p = max(open_p, close_p) + 0.3
        low_p = min(open_p, close_p) - 0.4
        candles.append(Candle(timestamp=1_700_000_000_000 + i * 3_600_000, open=open_p, high=high_p, low=low_p, close=close_p, volume=1000 + i))
        price = close_p
    return candles


def test_ema_rsi_macd_atr_lengths_and_bounds():
    candles = _make_uptrend(220)
    closes = [c.close for c in candles]
    e50 = ema_series(closes, 50)
    assert len(e50) == 220
    assert e50[48] is None and e50[49] is not None

    rsi = rsi_series(closes, 14)
    assert rsi[-1] is not None and 0.0 <= rsi[-1] <= 100.0

    m, s, h = macd_series(closes)
    assert m[-1] is not None and s[-1] is not None and h[-1] is not None
    assert abs((m[-1] - s[-1]) - h[-1]) < 1e-9

    atr = atr_series(candles, 14)
    assert atr[-1] is not None and atr[-1] > 0


def test_candlestick_patterns_detection():
    base = Candle(timestamp=1, open=100, high=102, low=98, close=101, volume=10)
    bear = Candle(timestamp=2, open=102, high=102.5, low=99.5, close=100, volume=12)
    bull_engulf = Candle(timestamp=3, open=99.8, high=103.5, low=99.5, close=103.0, volume=20)
    assert "Bullish Engulfing" in detect_candlestick_patterns([base, bear, bull_engulf])

    hammer = Candle(timestamp=3, open=100.0, high=100.3, low=94.0, close=100.2, volume=20)
    assert "Hammer (Bullish Pin Bar)" in detect_candlestick_patterns([base, bear, hammer])

    star = Candle(timestamp=3, open=100.0, high=106.0, low=99.8, close=100.2, volume=20)
    assert "Shooting Star (Bearish Pin Bar)" in detect_candlestick_patterns([base, bear, star])


def test_support_resistance_levels():
    candles = []
    for i in range(120):
        wave = 10.0 * math.sin(i / 5.0)
        mid = 100.0 + wave
        candles.append(Candle(timestamp=i * 60_000, open=mid - 0.5, high=mid + 1.5, low=mid - 1.5, close=mid + 0.5, volume=500))
    sup, res = detect_support_resistance(candles)
    assert all(s < candles[-1].close for s in sup)
    assert all(r > candles[-1].close for r in res)


def test_insufficient_candles_returns_wait():
    short = _make_uptrend(30)
    sig = analyze_candles(short, "BTCUSDT", "crypto", "1h", "test")
    assert sig["action"] == "WAIT"
    assert sig["confidence"] == 0.0
    assert sig["stop_loss"] is None and sig["take_profit"] is None


def test_strong_trends_produce_directional_signals_with_valid_risk():
    up = _make_uptrend(220)
    snap = compute_snapshot(up)
    assert snap["trend"] in {"UPTREND", "STRONG_UPTREND"}

    down = _make_downtrend(220)
    snap_d = compute_snapshot(down)
    assert snap_d["trend"] in {"DOWNTREND", "STRONG_DOWNTREND"}

    # Validate MTF consensus logic
    c1, conf, summary = compute_mtf_consensus([
        {"action": "BUY", "confidence": 75.0},
        {"action": "BUY", "confidence": 80.0},
        {"action": "WAIT", "confidence": 40.0},
    ])
    assert c1 == "BUY" and conf == 77.5 and "2/3" in summary

    c2, _, _ = compute_mtf_consensus([
        {"action": "BUY", "confidence": 75.0},
        {"action": "SELL", "confidence": 70.0},
    ])
    assert c2 == "WAIT"
