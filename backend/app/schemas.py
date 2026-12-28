"""Strict Pydantic schemas shared across all API routes."""

from __future__ import annotations

from datetime import datetime
from typing import Any, Literal, Optional

from pydantic import BaseModel, ConfigDict, EmailStr, Field


# ---------- Auth ----------

class RegisterRequest(BaseModel):
    email: EmailStr
    password: str = Field(min_length=8, max_length=128)
    full_name: str = Field(default="", max_length=120)


class LoginRequest(BaseModel):
    email: EmailStr
    password: str = Field(min_length=1, max_length=128)


class RefreshRequest(BaseModel):
    refresh_token: str = Field(min_length=20)


class UserProfile(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: str
    email: str
    full_name: str
    robot_enabled: bool
    default_symbol: str
    default_timeframe: str
    created_at: datetime


class UpdatePreferencesRequest(BaseModel):
    robot_enabled: Optional[bool] = None
    default_symbol: Optional[str] = Field(default=None, min_length=3, max_length=20)
    default_timeframe: Optional[str] = Field(default=None, min_length=2, max_length=10)


class TokenResponse(BaseModel):
    access_token: str
    refresh_token: str
    token_type: str = "bearer"
    expires_in: int
    user: UserProfile


class ApiKeyUpsertRequest(BaseModel):
    provider: Literal["twelvedata", "alphavantage", "oanda", "gemini", "openai"]
    api_key: str = Field(min_length=8, max_length=256)


class ApiKeyStatus(BaseModel):
    provider: str
    key_hint: str
    source: str  # "user_vault" or "server_env"
    updated_at: Optional[datetime] = None


# ---------- Market Data ----------

class Candle(BaseModel):
    timestamp: int  # epoch ms
    open: float
    high: float
    low: float
    close: float
    volume: float


class QuoteResponse(BaseModel):
    symbol: str
    asset_class: Literal["crypto", "forex"]
    price: float
    timestamp: int
    provider: str


class KlinesResponse(BaseModel):
    symbol: str
    asset_class: Literal["crypto", "forex"]
    timeframe: str
    provider: str
    candles: list[Candle]


# ---------- Analysis & Signals ----------

class SignalRequest(BaseModel):
    symbol: str = Field(min_length=3, max_length=20, examples=["BTCUSDT", "EURUSD"])
    asset_class: Literal["crypto", "forex"] = "crypto"
    timeframe: Literal["1m", "5m", "15m", "30m", "1h", "4h", "1d"] = "1h"
    limit: int = Field(default=220, ge=60, le=500)


class MultiTimeframeRequest(BaseModel):
    symbol: str = Field(min_length=3, max_length=20)
    asset_class: Literal["crypto", "forex"] = "crypto"
    timeframes: list[Literal["1m", "5m", "15m", "30m", "1h", "4h", "1d"]] = Field(
        default_factory=lambda: ["15m", "1h", "4h"],
        min_length=2,
        max_length=5,
    )


class SignalResponse(BaseModel):
    model_config = ConfigDict(from_attributes=True)
    id: str
    source: str
    asset_class: str
    symbol: str
    timeframe: str
    action: Literal["BUY", "SELL", "WAIT"]
    confidence: float
    entry_price: Optional[float] = None
    stop_loss: Optional[float] = None
    take_profit: Optional[float] = None
    trend: str
    indicators: dict[str, Any] = Field(default_factory=dict)
    patterns: list[str] = Field(default_factory=list)
    support_levels: list[float] = Field(default_factory=list)
    resistance_levels: list[float] = Field(default_factory=list)
    reasons: list[str] = Field(default_factory=list)
    explanation: str = ""
    data_provider: str = ""
    signal_timestamp: datetime


class MultiTimeframeResponse(BaseModel):
    symbol: str
    asset_class: str
    consensus_action: Literal["BUY", "SELL", "WAIT"]
    consensus_confidence: float
    alignment_summary: str
    timeframe_results: list[SignalResponse]
    signal_timestamp: datetime


class AssistantRequest(BaseModel):
    question: str = Field(min_length=2, max_length=1500)
    symbol: Optional[str] = Field(default="BTCUSDT", max_length=20)
    asset_class: Literal["crypto", "forex"] = "crypto"
    timeframe: Literal["1m", "5m", "15m", "30m", "1h", "4h", "1d"] = "1h"


class AssistantResponse(BaseModel):
    answer: str
    provider: str
    grounded_signal: Optional[SignalResponse] = None
    timestamp: datetime


# ---------- Backtest ----------

class BacktestRequest(BaseModel):
    symbol: str = Field(min_length=3, max_length=20)
    asset_class: Literal["crypto", "forex"] = "crypto"
    timeframe: Literal["5m", "15m", "30m", "1h", "4h", "1d"] = "1h"
    strategy: Literal["ema_rsi_macd", "ema_crossover"] = "ema_rsi_macd"
    limit: int = Field(default=300, ge=100, le=500)
    initial_capital: float = Field(default=10000.0, gt=0)
    risk_per_trade_pct: float = Field(default=1.0, gt=0.1, le=5.0)
    fee_pct: float = Field(default=0.05, ge=0.0, le=1.0)


class BacktestTrade(BaseModel):
    direction: Literal["BUY", "SELL"]
    entry_time: int
    exit_time: int
    entry_price: float
    exit_price: float
    stop_loss: float
    take_profit: float
    pnl: float
    pnl_pct: float
    exit_reason: str


class BacktestResponse(BaseModel):
    id: str
    symbol: str
    asset_class: str
    timeframe: str
    strategy: str
    provider: str
    bars_tested: int
    initial_capital: float
    final_equity: float
    total_return_pct: float
    win_rate_pct: float
    total_trades: int
    winning_trades: int
    losing_trades: int
    max_drawdown_pct: float
    profit_factor: float
    trades: list[BacktestTrade]
    created_at: datetime


# ---------- Sync ----------

class SyncSignalInput(BaseModel):
    client_id: str = Field(min_length=1, max_length=64)
    symbol: str = Field(min_length=3, max_length=20)
    asset_class: Literal["crypto", "forex"] = "crypto"
    timeframe: str = Field(min_length=2, max_length=10)
    action: Literal["BUY", "SELL", "WAIT"]
    confidence: float = Field(ge=0.0, le=100.0)
    entry_price: Optional[float] = None
    stop_loss: Optional[float] = None
    take_profit: Optional[float] = None
    trend: str = "UNKNOWN"
    reasons: list[str] = Field(default_factory=list)
    explanation: str = ""
    signal_timestamp: datetime
    is_deleted: bool = False


class SyncPushRequest(BaseModel):
    signals: list[SyncSignalInput] = Field(default_factory=list, max_length=100)


class SyncPushResponse(BaseModel):
    accepted: int
    updated: int
    server_timestamp: datetime


class SyncPullResponse(BaseModel):
    signals: list[SignalResponse]
    server_timestamp: datetime
    has_more: bool
