"""Chronological strategy backtesting engine on verified OHLCV history."""

from __future__ import annotations

from typing import Any

from app.schemas import Candle
from app.services.indicators import atr_series, ema_series, macd_series, rsi_series


def run_backtest(
    candles: list[Candle],
    strategy: str = "ema_rsi_macd",
    initial_capital: float = 10000.0,
    risk_per_trade_pct: float = 1.0,
    fee_pct: float = 0.05,
) -> dict[str, Any]:
    """Run conservative bar-by-bar simulation with ATR-based SL/TP and trading fees."""
    n = len(candles)
    if n < 80:
        raise ValueError(f"Backtest requires at least 80 candles; got {n}.")

    closes = [c.close for c in candles]
    e9 = ema_series(closes, 9)
    e21 = ema_series(closes, 21)
    e50 = ema_series(closes, 50)
    rsi = rsi_series(closes, 14)
    _, _, macd_hist = macd_series(closes, 12, 26, 9)
    atr = atr_series(candles, 14)

    equity = initial_capital
    peak_equity = initial_capital
    max_drawdown_pct = 0.0
    trades: list[dict[str, Any]] = []

    open_pos: dict[str, Any] | None = None
    fee_rate = fee_pct / 100.0

    for i in range(55, n):
        bar = candles[i]

        # 1. Manage open trade first (conservative: if both SL and TP hit in same bar, assume SL)
        if open_pos is not None:
            direction = open_pos["direction"]
            sl = open_pos["stop_loss"]
            tp = open_pos["take_profit"]
            exit_price = None
            exit_reason = ""

            if direction == "BUY":
                if bar.low <= sl:
                    exit_price = sl
                    exit_reason = "STOP_LOSS"
                elif bar.high >= tp:
                    exit_price = tp
                    exit_reason = "TAKE_PROFIT"
            else:
                if bar.high >= sl:
                    exit_price = sl
                    exit_reason = "STOP_LOSS"
                elif bar.low <= tp:
                    exit_price = tp
                    exit_reason = "TAKE_PROFIT"

            if exit_price is not None:
                qty = open_pos["qty"]
                entry = open_pos["entry_price"]
                gross_pnl = (exit_price - entry) * qty if direction == "BUY" else (entry - exit_price) * qty
                fees = (entry * qty + exit_price * qty) * fee_rate
                net_pnl = gross_pnl - fees
                pnl_pct = (net_pnl / equity) * 100.0 if equity > 0 else 0.0
                equity += net_pnl
                if equity > peak_equity:
                    peak_equity = equity
                dd = ((peak_equity - equity) / peak_equity) * 100.0 if peak_equity > 0 else 0.0
                max_drawdown_pct = max(max_drawdown_pct, dd)

                trades.append({
                    "direction": direction,
                    "entry_time": open_pos["entry_time"],
                    "exit_time": bar.timestamp,
                    "entry_price": round(entry, 6),
                    "exit_price": round(exit_price, 6),
                    "stop_loss": round(sl, 6),
                    "take_profit": round(tp, 6),
                    "pnl": round(net_pnl, 2),
                    "pnl_pct": round(pnl_pct, 3),
                    "exit_reason": exit_reason,
                })
                open_pos = None
            continue

        # 2. Check entry signals on closed bar
        if (
            e9[i] is None or e21[i] is None or e50[i] is None
            or e9[i - 1] is None or e21[i - 1] is None
            or atr[i] is None or atr[i] <= 0
        ):
            continue

        signal_dir: str | None = None
        if strategy == "ema_crossover":
            if e9[i - 1] <= e21[i - 1] and e9[i] > e21[i]:
                signal_dir = "BUY"
            elif e9[i - 1] >= e21[i - 1] and e9[i] < e21[i]:
                signal_dir = "SELL"
        else:
            # ema_rsi_macd confluence
            if rsi[i] is None or macd_hist[i] is None or macd_hist[i - 1] is None:
                continue
            bull = (e9[i] > e21[i] > e50[i]) and (45 <= rsi[i] <= 68) and (macd_hist[i] > 0 and macd_hist[i] >= macd_hist[i - 1])
            bear = (e9[i] < e21[i] < e50[i]) and (32 <= rsi[i] <= 55) and (macd_hist[i] < 0 and macd_hist[i] <= macd_hist[i - 1])
            if bull:
                signal_dir = "BUY"
            elif bear:
                signal_dir = "SELL"

        if signal_dir and equity > 0:
            entry_price = bar.close
            sl_dist = 1.5 * atr[i]
            risk_amount = equity * (risk_per_trade_pct / 100.0)
            qty = risk_amount / sl_dist
            if signal_dir == "BUY":
                sl = entry_price - sl_dist
                tp = entry_price + 2.2 * sl_dist
            else:
                sl = entry_price + sl_dist
                tp = entry_price - 2.2 * sl_dist
            open_pos = {
                "direction": signal_dir,
                "entry_time": bar.timestamp,
                "entry_price": entry_price,
                "stop_loss": sl,
                "take_profit": tp,
                "qty": qty,
            }

    # Close any open position at last close so metrics reflect mark-to-market
    if open_pos is not None:
        last = candles[-1]
        direction = open_pos["direction"]
        qty = open_pos["qty"]
        entry = open_pos["entry_price"]
        gross_pnl = (last.close - entry) * qty if direction == "BUY" else (entry - last.close) * qty
        fees = (entry * qty + last.close * qty) * fee_rate
        net_pnl = gross_pnl - fees
        pnl_pct = (net_pnl / equity) * 100.0 if equity > 0 else 0.0
        equity += net_pnl
        peak_equity = max(peak_equity, equity)
        dd = ((peak_equity - equity) / peak_equity) * 100.0 if peak_equity > 0 else 0.0
        max_drawdown_pct = max(max_drawdown_pct, dd)
        trades.append({
            "direction": direction,
            "entry_time": open_pos["entry_time"],
            "exit_time": last.timestamp,
            "entry_price": round(entry, 6),
            "exit_price": round(last.close, 6),
            "stop_loss": round(open_pos["stop_loss"], 6),
            "take_profit": round(open_pos["take_profit"], 6),
            "pnl": round(net_pnl, 2),
            "pnl_pct": round(pnl_pct, 3),
            "exit_reason": "END_OF_DATA",
        })

    wins = [t for t in trades if t["pnl"] > 0]
    losses = [t for t in trades if t["pnl"] <= 0]
    gross_profit = sum(t["pnl"] for t in wins)
    gross_loss = abs(sum(t["pnl"] for t in losses))
    profit_factor = round(gross_profit / gross_loss, 2) if gross_loss > 0 else (99.9 if gross_profit > 0 else 0.0)
    win_rate_pct = round((len(wins) / len(trades)) * 100.0, 2) if trades else 0.0
    total_return_pct = round(((equity - initial_capital) / initial_capital) * 100.0, 2)

    return {
        "bars_tested": n - 55,
        "initial_capital": round(initial_capital, 2),
        "final_equity": round(equity, 2),
        "total_return_pct": total_return_pct,
        "win_rate_pct": win_rate_pct,
        "total_trades": len(trades),
        "winning_trades": len(wins),
        "losing_trades": len(losses),
        "max_drawdown_pct": round(max_drawdown_pct, 2),
        "profit_factor": profit_factor,
        "trades": trades,
    }
