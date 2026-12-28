"""AI Trading Signal Engine with strict confluence rules and zero fake signals."""

from __future__ import annotations

from datetime import datetime, timezone
from typing import Any, Literal

from app.config import get_settings
from app.schemas import Candle
from app.services.indicators import compute_snapshot


BULLISH_PATTERNS = {"Hammer (Bullish Pin Bar)", "Bullish Engulfing", "Morning Star"}
BEARISH_PATTERNS = {"Shooting Star (Bearish Pin Bar)", "Bearish Engulfing", "Evening Star"}


def analyze_candles(
    candles: list[Candle],
    symbol: str,
    asset_class: str,
    timeframe: str,
    data_provider: str,
) -> dict[str, Any]:
    """Produce a real technical signal (BUY, SELL, or WAIT) from live OHLCV candles."""
    now = datetime.now(timezone.utc)
    if len(candles) < 60:
        return {
            "source": "live_engine",
            "asset_class": asset_class,
            "symbol": symbol.upper(),
            "timeframe": timeframe,
            "action": "WAIT",
            "confidence": 0.0,
            "entry_price": None,
            "stop_loss": None,
            "take_profit": None,
            "trend": "UNKNOWN",
            "indicators": {},
            "patterns": [],
            "support_levels": [],
            "resistance_levels": [],
            "reasons": [f"Insufficient historical candles ({len(candles)} received; minimum 60 required)."],
            "explanation": "Signal withheld (WAIT) because there is not enough verified candle history to calculate reliable indicators.",
            "data_provider": data_provider,
            "signal_timestamp": now,
        }

    snap = compute_snapshot(candles)
    precision = snap["precision"]
    price = snap["close"]
    atr = snap["atr_14"]
    rsi = snap["rsi_14"]
    macd_hist = snap["macd_hist"]
    macd_hist_prev = snap["macd_hist_prev"]
    trend = snap["trend"]
    patterns = snap["patterns"]
    supports = snap["support_levels"]
    resistances = snap["resistance_levels"]

    bull_score = 0.0
    bear_score = 0.0
    reasons: list[str] = []

    # 1. Trend / EMA alignment (up to 30 pts)
    if trend == "STRONG_UPTREND":
        bull_score += 30
        reasons.append("Price is aligned in a Strong Uptrend (Close > EMA9 > EMA21 > EMA50 > EMA200).")
    elif trend == "UPTREND":
        bull_score += 22
        reasons.append("Short-to-medium EMAs are bullishly aligned (EMA9 > EMA21 > EMA50).")
    elif trend == "STRONG_DOWNTREND":
        bear_score += 30
        reasons.append("Price is aligned in a Strong Downtrend (Close < EMA9 < EMA21 < EMA50 < EMA200).")
    elif trend == "DOWNTREND":
        bear_score += 22
        reasons.append("Short-to-medium EMAs are bearishly aligned (EMA9 < EMA21 < EMA50).")
    else:
        reasons.append("EMAs show mixed / sideways structure — no clean directional trend.")

    # 2. RSI momentum (up to 22 pts)
    if rsi is not None:
        if rsi <= 30:
            bull_score += 20
            reasons.append(f"RSI(14) is oversold at {rsi:.2f} (potential mean-reversion bounce).")
        elif 45 <= rsi <= 65:
            bull_score += 12
            reasons.append(f"RSI(14) at {rsi:.2f} supports healthy bullish momentum.")
        elif rsi >= 70:
            bear_score += 20
            reasons.append(f"RSI(14) is overbought at {rsi:.2f} (potential pullback risk).")
        elif 35 <= rsi <= 55:
            bear_score += 8
            reasons.append(f"RSI(14) at {rsi:.2f} leans slightly bearish/neutral.")

    # 3. MACD histogram & crossover momentum (up to 24 pts)
    if macd_hist is not None and macd_hist_prev is not None:
        if macd_hist > 0 and macd_hist_prev <= 0:
            bull_score += 24
            reasons.append("MACD crossed bullish above the signal line (fresh upward momentum).")
        elif macd_hist > 0 and macd_hist > macd_hist_prev:
            bull_score += 16
            reasons.append("MACD histogram is positive and expanding.")
        elif macd_hist < 0 and macd_hist_prev >= 0:
            bear_score += 24
            reasons.append("MACD crossed bearish below the signal line (fresh downward momentum).")
        elif macd_hist < 0 and macd_hist < macd_hist_prev:
            bear_score += 16
            reasons.append("MACD histogram is negative and expanding downward.")

    # 4. Support / Resistance proximity (up to 14 pts)
    if supports:
        nearest_sup = supports[0]
        dist_sup_pct = (price - nearest_sup) / price if price else 1.0
        if 0 <= dist_sup_pct <= 0.012:
            bull_score += 14
            reasons.append(f"Price is testing nearby support zone at {nearest_sup}.")
    if resistances:
        nearest_res = resistances[0]
        dist_res_pct = (nearest_res - price) / price if price else 1.0
        if 0 <= dist_res_pct <= 0.012:
            bear_score += 14
            reasons.append(f"Price is approaching nearby resistance zone at {nearest_res}.")

    # 5. Candlestick pattern confirmation (up to 15 pts)
    for pat in patterns:
        if pat in BULLISH_PATTERNS:
            bull_score += 15
            reasons.append(f"Bullish candlestick pattern detected: {pat}.")
        elif pat in BEARISH_PATTERNS:
            bear_score += 15
            reasons.append(f"Bearish candlestick pattern detected: {pat}.")
        else:
            reasons.append(f"Indecision candlestick pattern detected: {pat}.")

    total = max(bull_score + bear_score, 1.0)
    net_diff = bull_score - bear_score
    min_conf = float(get_settings().signal_min_confidence)

    raw_bull_conf = min(95.0, (bull_score / total) * 100.0 * min(1.0, bull_score / 55.0))
    raw_bear_conf = min(95.0, (bear_score / total) * 100.0 * min(1.0, bear_score / 55.0))

    action: Literal["BUY", "SELL", "WAIT"] = "WAIT"
    confidence = round(max(raw_bull_conf, raw_bear_conf), 1)
    entry_price: float | None = None
    stop_loss: float | None = None
    take_profit: float | None = None

    effective_atr = atr if (atr is not None and atr > 0) else (price * 0.008)

    if net_diff >= 18 and raw_bull_conf >= min_conf:
        action = "BUY"
        confidence = round(raw_bull_conf, 1)
        entry_price = round(price, precision)
        sl_atr = price - 1.5 * effective_atr
        sl_sup = supports[0] * 0.997 if supports and (price - supports[0]) <= 3.0 * effective_atr else sl_atr
        stop_loss = round(min(sl_atr, sl_sup), precision)
        risk = max(entry_price - stop_loss, effective_atr * 0.5)
        take_profit = round(entry_price + 2.2 * risk, precision)
        explanation = (
            f"BUY setup on {symbol.upper()} ({timeframe}) with {confidence:.1f}% confluence "
            f"(bull={bull_score:.0f}, bear={bear_score:.0f}). Risk/reward targeted at ~1:2.2 using ATR/structure."
        )
    elif net_diff <= -18 and raw_bear_conf >= min_conf:
        action = "SELL"
        confidence = round(raw_bear_conf, 1)
        entry_price = round(price, precision)
        sl_atr = price + 1.5 * effective_atr
        sl_res = resistances[0] * 1.003 if resistances and (resistances[0] - price) <= 3.0 * effective_atr else sl_atr
        stop_loss = round(max(sl_atr, sl_res), precision)
        risk = max(stop_loss - entry_price, effective_atr * 0.5)
        take_profit = round(entry_price - 2.2 * risk, precision)
        explanation = (
            f"SELL setup on {symbol.upper()} ({timeframe}) with {confidence:.1f}% confluence "
            f"(bear={bear_score:.0f}, bull={bull_score:.0f}). Risk/reward targeted at ~1:2.2 using ATR/structure."
        )
    else:
        action = "WAIT"
        confidence = round(max(raw_bull_conf, raw_bear_conf), 1)
        entry_price = round(price, precision)
        reasons.append(
            f"No trade triggered: confluence below threshold ({min_conf:.0f}%) or conflicting signals "
            f"(bull={bull_score:.0f}, bear={bear_score:.0f})."
        )
        explanation = (
            f"WAIT on {symbol.upper()} ({timeframe}). Market signals are mixed or below the "
            f"{min_conf:.0f}% minimum confidence rule. Avoid forcing an entry."
        )

    indicators_clean = {
        "price": snap["close"],
        "rsi_14": snap["rsi_14"],
        "macd": snap["macd"],
        "macd_signal": snap["macd_signal"],
        "macd_hist": snap["macd_hist"],
        "ema_9": snap["ema_9"],
        "ema_21": snap["ema_21"],
        "ema_50": snap["ema_50"],
        "ema_200": snap["ema_200"],
        "atr_14": snap["atr_14"],
        "bull_score": round(bull_score, 1),
        "bear_score": round(bear_score, 1),
    }

    return {
        "source": "live_engine",
        "asset_class": asset_class,
        "symbol": symbol.upper(),
        "timeframe": timeframe,
        "action": action,
        "confidence": confidence,
        "entry_price": entry_price,
        "stop_loss": stop_loss,
        "take_profit": take_profit,
        "trend": trend,
        "indicators": indicators_clean,
        "patterns": patterns,
        "support_levels": supports,
        "resistance_levels": resistances,
        "reasons": reasons,
        "explanation": explanation,
        "data_provider": data_provider,
        "signal_timestamp": now,
    }


def compute_mtf_consensus(results: list[dict[str, Any]]) -> tuple[Literal["BUY", "SELL", "WAIT"], float, str]:
    if not results:
        return "WAIT", 0.0, "No timeframe results available."
    buys = [r for r in results if r["action"] == "BUY"]
    sells = [r for r in results if r["action"] == "SELL"]
    waits = [r for r in results if r["action"] == "WAIT"]

    if len(buys) > len(sells) and len(buys) >= max(2, (len(results) + 1) // 2) and not sells:
        conf = round(sum(r["confidence"] for r in buys) / len(buys), 1)
        return "BUY", conf, f"Bullish alignment: {len(buys)}/{len(results)} timeframes signal BUY ({len(waits)} WAIT)."
    if len(sells) > len(buys) and len(sells) >= max(2, (len(results) + 1) // 2) and not buys:
        conf = round(sum(r["confidence"] for r in sells) / len(sells), 1)
        return "SELL", conf, f"Bearish alignment: {len(sells)}/{len(results)} timeframes signal SELL ({len(waits)} WAIT)."
    return (
        "WAIT",
        round(max(r["confidence"] for r in results), 1),
        f"Mixed timeframes: {len(buys)} BUY, {len(sells)} SELL, {len(waits)} WAIT. Higher-timeframe confirmation recommended.",
    )
