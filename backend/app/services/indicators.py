"""Technical indicators, support/resistance clustering, trend & candlestick pattern detection."""

from __future__ import annotations

from typing import Optional

from app.schemas import Candle


def ema_series(values: list[float], period: int) -> list[Optional[float]]:
    n = len(values)
    out: list[Optional[float]] = [None] * n
    if n < period or period <= 0:
        return out
    k = 2.0 / (period + 1.0)
    sma = sum(values[:period]) / period
    out[period - 1] = sma
    prev = sma
    for i in range(period, n):
        curr = (values[i] - prev) * k + prev
        out[i] = curr
        prev = curr
    return out


def rsi_series(closes: list[float], period: int = 14) -> list[Optional[float]]:
    n = len(closes)
    out: list[Optional[float]] = [None] * n
    if n <= period:
        return out
    gains = []
    losses = []
    for i in range(1, period + 1):
        delta = closes[i] - closes[i - 1]
        gains.append(max(delta, 0.0))
        losses.append(max(-delta, 0.0))
    avg_gain = sum(gains) / period
    avg_loss = sum(losses) / period
    out[period] = 100.0 if avg_loss == 0 else 100.0 - (100.0 / (1.0 + avg_gain / avg_loss))
    for i in range(period + 1, n):
        delta = closes[i] - closes[i - 1]
        gain = max(delta, 0.0)
        loss = max(-delta, 0.0)
        avg_gain = (avg_gain * (period - 1) + gain) / period
        avg_loss = (avg_loss * (period - 1) + loss) / period
        if avg_loss == 0:
            out[i] = 100.0
        else:
            rs = avg_gain / avg_loss
            out[i] = 100.0 - (100.0 / (1.0 + rs))
    return out


def macd_series(
    closes: list[float],
    fast: int = 12,
    slow: int = 26,
    signal_period: int = 9,
) -> tuple[list[Optional[float]], list[Optional[float]], list[Optional[float]]]:
    n = len(closes)
    ema_fast = ema_series(closes, fast)
    ema_slow = ema_series(closes, slow)
    macd_line: list[Optional[float]] = [None] * n
    valid_vals: list[float] = []
    valid_indices: list[int] = []
    for i in range(n):
        if ema_fast[i] is not None and ema_slow[i] is not None:
            val = ema_fast[i] - ema_slow[i]
            macd_line[i] = val
            valid_vals.append(val)
            valid_indices.append(i)

    sig_line: list[Optional[float]] = [None] * n
    hist_line: list[Optional[float]] = [None] * n
    sig_compact = ema_series(valid_vals, signal_period)
    for idx_pos, orig_idx in enumerate(valid_indices):
        sv = sig_compact[idx_pos]
        if sv is not None and macd_line[orig_idx] is not None:
            sig_line[orig_idx] = sv
            hist_line[orig_idx] = macd_line[orig_idx] - sv
    return macd_line, sig_line, hist_line


def atr_series(candles: list[Candle], period: int = 14) -> list[Optional[float]]:
    n = len(candles)
    out: list[Optional[float]] = [None] * n
    if n <= period:
        return out
    trs: list[float] = []
    for i in range(1, n):
        high = candles[i].high
        low = candles[i].low
        prev_close = candles[i - 1].close
        tr = max(high - low, abs(high - prev_close), abs(low - prev_close))
        trs.append(tr)
    first_atr = sum(trs[:period]) / period
    out[period] = first_atr
    prev = first_atr
    for i in range(period, len(trs)):
        curr = (prev * (period - 1) + trs[i]) / period
        out[i + 1] = curr
        prev = curr
    return out


def detect_support_resistance(
    candles: list[Candle],
    lookback: int = 120,
    window: int = 3,
    tolerance_pct: float = 0.004,
) -> tuple[list[float], list[float]]:
    """Cluster local swing lows (support) and swing highs (resistance)."""
    subset = candles[-lookback:] if len(candles) > lookback else candles
    n = len(subset)
    if n < window * 2 + 1:
        return [], []

    current_price = subset[-1].close
    raw_lows: list[float] = []
    raw_highs: list[float] = []

    for i in range(window, n - window):
        low_i = subset[i].low
        high_i = subset[i].high
        if all(low_i <= subset[j].low for j in range(i - window, i + window + 1) if j != i):
            raw_lows.append(low_i)
        if all(high_i >= subset[j].high for j in range(i - window, i + window + 1) if j != i):
            raw_highs.append(high_i)

    def cluster(levels: list[float]) -> list[tuple[float, int]]:
        if not levels:
            return []
        levels_sorted = sorted(levels)
        groups: list[list[float]] = [[levels_sorted[0]]]
        for lv in levels_sorted[1:]:
            anchor = sum(groups[-1]) / len(groups[-1])
            if anchor > 0 and abs(lv - anchor) / anchor <= tolerance_pct:
                groups[-1].append(lv)
            else:
                groups.append([lv])
        return [(sum(g) / len(g), len(g)) for g in groups]

    sup_clusters = [c for c in cluster(raw_lows) if c[0] < current_price]
    res_clusters = [c for c in cluster(raw_highs) if c[0] > current_price]

    # Sort closest & most-tested levels first
    sup_clusters.sort(key=lambda x: (-x[1], current_price - x[0]))
    res_clusters.sort(key=lambda x: (-x[1], x[0] - current_price))

    precision = 6 if current_price < 5 else (4 if current_price < 100 else 2)
    supports = sorted([round(p, precision) for p, _ in sup_clusters[:3]], reverse=True)
    resistances = sorted([round(p, precision) for p, _ in res_clusters[:3]])
    return supports, resistances


def detect_candlestick_patterns(candles: list[Candle]) -> list[str]:
    """Detect common single, two-candle, and three-candle price action patterns."""
    patterns: list[str] = []
    if len(candles) < 3:
        return patterns

    c3, c2, c1 = candles[-3], candles[-2], candles[-1]

    def body(c: Candle) -> float:
        return abs(c.close - c.open)

    def rng(c: Candle) -> float:
        return max(c.high - c.low, 1e-12)

    def upper_wick(c: Candle) -> float:
        return c.high - max(c.open, c.close)

    def lower_wick(c: Candle) -> float:
        return min(c.open, c.close) - c.low

    b1, r1 = body(c1), rng(c1)
    b2, r2 = body(c2), rng(c2)
    b3 = body(c3)

    # Single-candle patterns on latest bar
    if b1 / r1 <= 0.1:
        patterns.append("Doji")
    if lower_wick(c1) >= 2.0 * max(b1, r1 * 0.05) and upper_wick(c1) <= 0.25 * r1:
        patterns.append("Hammer (Bullish Pin Bar)")
    if upper_wick(c1) >= 2.0 * max(b1, r1 * 0.05) and lower_wick(c1) <= 0.25 * r1:
        patterns.append("Shooting Star (Bearish Pin Bar)")

    # Two-candle patterns
    if c2.close < c2.open and c1.close > c1.open and c1.open <= c2.close and c1.close >= c2.open and b1 > b2:
        patterns.append("Bullish Engulfing")
    if c2.close > c2.open and c1.close < c1.open and c1.open >= c2.close and c1.close <= c2.open and b1 > b2:
        patterns.append("Bearish Engulfing")
    if c1.high < c2.high and c1.low > c2.low:
        patterns.append("Inside Bar")

    # Three-candle patterns
    if (
        c3.close < c3.open
        and b2 / r2 <= 0.35
        and c1.close > c1.open
        and c1.close >= (c3.open + c3.close) / 2.0
        and b1 > b2
        and b3 > b2
    ):
        patterns.append("Morning Star")

    if (
        c3.close > c3.open
        and b2 / r2 <= 0.35
        and c1.close < c1.open
        and c1.close <= (c3.open + c3.close) / 2.0
        and b1 > b2
        and b3 > b2
    ):
        patterns.append("Evening Star")

    return patterns


def identify_trend(
    close: float,
    ema9: Optional[float],
    ema21: Optional[float],
    ema50: Optional[float],
    ema200: Optional[float],
) -> str:
    if ema9 is None or ema21 is None or ema50 is None:
        return "UNKNOWN"
    if ema200 is not None:
        if close > ema9 > ema21 > ema50 > ema200:
            return "STRONG_UPTREND"
        if close < ema9 < ema21 < ema50 < ema200:
            return "STRONG_DOWNTREND"
    if ema9 > ema21 > ema50:
        return "UPTREND"
    if ema9 < ema21 < ema50:
        return "DOWNTREND"
    return "SIDEWAYS"


def compute_snapshot(candles: list[Candle]) -> dict:
    closes = [c.close for c in candles]
    e9 = ema_series(closes, 9)[-1]
    e21 = ema_series(closes, 21)[-1]
    e50 = ema_series(closes, 50)[-1]
    e200 = ema_series(closes, 200)[-1]
    rsi_vals = rsi_series(closes, 14)
    macd_l, sig_l, hist_l = macd_series(closes, 12, 26, 9)
    atr_vals = atr_series(candles, 14)

    close = closes[-1]
    precision = 6 if close < 5 else (4 if close < 100 else 2)

    def r(v: Optional[float], p: int = precision) -> Optional[float]:
        return round(v, p) if v is not None else None

    supports, resistances = detect_support_resistance(candles)
    patterns = detect_candlestick_patterns(candles)
    trend = identify_trend(close, e9, e21, e50, e200)

    return {
        "close": r(close),
        "precision": precision,
        "rsi_14": r(rsi_vals[-1], 2),
        "rsi_prev": r(rsi_vals[-2], 2) if len(rsi_vals) > 1 else None,
        "macd": r(macd_l[-1], max(precision, 4)),
        "macd_signal": r(sig_l[-1], max(precision, 4)),
        "macd_hist": r(hist_l[-1], max(precision, 4)),
        "macd_hist_prev": r(hist_l[-2], max(precision, 4)) if len(hist_l) > 1 else None,
        "ema_9": r(e9),
        "ema_21": r(e21),
        "ema_50": r(e50),
        "ema_200": r(e200),
        "atr_14": r(atr_vals[-1], max(precision, 5)),
        "trend": trend,
        "patterns": patterns,
        "support_levels": supports,
        "resistance_levels": resistances,
    }
