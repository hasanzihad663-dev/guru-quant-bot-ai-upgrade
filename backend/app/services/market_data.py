"""Real live market data adapters (Crypto & Forex).

Strictly NEVER invents, simulates, or falls back to fake prices.
If a provider is unconfigured, rate-limited, or unreachable, raises MarketDataError.
"""

from __future__ import annotations

import logging
from datetime import datetime, timezone
from typing import Optional

import httpx
from sqlalchemy.orm import Session

from app.config import get_settings
from app.models import EncryptedApiKey
from app.schemas import Candle
from app.security import decrypt_secret

logger = logging.getLogger("guru_quant.market_data")

CRYPTO_SYMBOLS = [
    "BTCUSDT", "ETHUSDT", "BNBUSDT", "SOLUSDT", "XRPUSDT",
    "ADAUSDT", "DOGEUSDT", "AVAXUSDT", "LINKUSDT", "LTCUSDT",
]

FOREX_SYMBOLS = [
    "EURUSD", "GBPUSD", "USDJPY", "AUDUSD", "USDCAD",
    "USDCHF", "NZDUSD", "EURGBP", "EURJPY", "XAUUSD",
]

TWELVEDATA_INTERVAL = {
    "1m": "1min", "5m": "5min", "15m": "15min", "30m": "30min",
    "1h": "1h", "4h": "4h", "1d": "1day",
}

ALPHAVANTAGE_INTERVAL = {
    "1m": "1min", "5m": "5min", "15m": "15min", "30m": "30min",
    "1h": "60min", "1d": "daily",
}

OANDA_GRANULARITY = {
    "1m": "M1", "5m": "M5", "15m": "M15", "30m": "M30",
    "1h": "H1", "4h": "H4", "1d": "D",
}


class MarketDataError(Exception):
    def __init__(self, message: str, status_code: int = 502) -> None:
        super().__init__(message)
        self.status_code = status_code


def resolve_provider_key(db: Optional[Session], user_id: Optional[str], provider: str, env_fallback: str) -> str:
    """Resolve user-vault encrypted API key first, otherwise server .env key."""
    if db is not None and user_id:
        record = (
            db.query(EncryptedApiKey)
            .filter(EncryptedApiKey.user_id == user_id, EncryptedApiKey.provider == provider.lower())
            .first()
        )
        if record:
            try:
                return decrypt_secret(record.encrypted_value)
            except ValueError as exc:
                logger.error("Failed to decrypt user key for %s: %s", provider, exc)
    return env_fallback.strip()


def normalize_symbol(symbol: str) -> str:
    return symbol.upper().replace("/", "").replace("-", "").replace("_", "").strip()


def _format_forex_slash(symbol: str) -> str:
    clean = normalize_symbol(symbol)
    if len(clean) == 6:
        return f"{clean[:3]}/{clean[3:]}"
    return clean


def _format_oanda_instrument(symbol: str) -> str:
    clean = normalize_symbol(symbol)
    if len(clean) == 6:
        return f"{clean[:3]}_{clean[3:]}"
    return clean


def _parse_iso_ms(ts: str) -> int:
    s = ts.strip()
    if s.endswith("Z"):
        s = s[:-1] + "+00:00"
    if len(s) == 10:
        dt = datetime.strptime(s, "%Y-%m-%d").replace(tzinfo=timezone.utc)
    elif "T" in s:
        dt = datetime.fromisoformat(s)
        if dt.tzinfo is None:
            dt = dt.replace(tzinfo=timezone.utc)
    else:
        dt = datetime.strptime(s, "%Y-%m-%d %H:%M:%S").replace(tzinfo=timezone.utc)
    return int(dt.timestamp() * 1000)


def fetch_klines(
    symbol: str,
    asset_class: str,
    timeframe: str,
    limit: int = 220,
    db: Optional[Session] = None,
    user_id: Optional[str] = None,
) -> tuple[list[Candle], str]:
    clean_symbol = normalize_symbol(symbol)
    if asset_class == "crypto":
        return _fetch_binance_klines(clean_symbol, timeframe, limit)
    if asset_class == "forex":
        return _fetch_forex_klines(clean_symbol, timeframe, limit, db=db, user_id=user_id)
    raise MarketDataError(f"Unsupported asset_class: {asset_class}", status_code=400)


def _fetch_binance_klines(symbol: str, timeframe: str, limit: int) -> tuple[list[Candle], str]:
    settings = get_settings()
    urls = [settings.binance_base_url.rstrip("/")]
    fb = settings.binance_fallback_url.rstrip("/")
    if fb and fb not in urls:
        urls.append(fb)

    last_err = ""
    for base in urls:
        endpoint = f"{base}/api/v3/klines"
        try:
            with httpx.Client(timeout=settings.market_http_timeout_seconds) as client:
                resp = client.get(
                    endpoint,
                    params={"symbol": symbol, "interval": timeframe, "limit": min(max(limit, 10), 500)},
                )
            if resp.status_code == 400:
                raise MarketDataError(f"Invalid crypto symbol or timeframe: {symbol} ({timeframe})", status_code=400)
            if resp.status_code != 200:
                last_err = f"Binance HTTP {resp.status_code}"
                continue
            rows = resp.json()
            if not isinstance(rows, list) or len(rows) == 0:
                last_err = "Binance returned empty candle list"
                continue
            candles = [
                Candle(
                    timestamp=int(r[0]),
                    open=float(r[1]),
                    high=float(r[2]),
                    low=float(r[3]),
                    close=float(r[4]),
                    volume=float(r[5]),
                )
                for r in rows
            ]
            return candles, f"binance:{base}"
        except MarketDataError:
            raise
        except httpx.HTTPError as exc:
            last_err = f"Network error reaching {base}: {type(exc).__name__}"
            logger.warning("Binance fetch failed for %s: %s", base, last_err)

    raise MarketDataError(f"Unable to fetch live crypto data for {symbol}. {last_err}", status_code=503)


def _fetch_forex_klines(
    symbol: str,
    timeframe: str,
    limit: int,
    db: Optional[Session],
    user_id: Optional[str],
) -> tuple[list[Candle], str]:
    settings = get_settings()
    provider = settings.forex_provider.lower()

    if provider == "twelvedata":
        api_key = resolve_provider_key(db, user_id, "twelvedata", settings.twelvedata_api_key)
        if not api_key:
            raise MarketDataError(
                "Forex API key not configured. Add TWELVEDATA_API_KEY in backend .env or in your server-side API Key Vault.",
                status_code=503,
            )
        return _fetch_twelvedata(symbol, timeframe, limit, api_key, settings.market_http_timeout_seconds)

    if provider == "alphavantage":
        api_key = resolve_provider_key(db, user_id, "alphavantage", settings.alphavantage_api_key)
        if not api_key:
            raise MarketDataError(
                "Forex API key not configured. Add ALPHAVANTAGE_API_KEY in backend .env or in your server-side API Key Vault.",
                status_code=503,
            )
        return _fetch_alphavantage(symbol, timeframe, limit, api_key, settings.market_http_timeout_seconds)

    if provider == "oanda":
        api_key = resolve_provider_key(db, user_id, "oanda", settings.oanda_api_key)
        if not api_key:
            raise MarketDataError(
                "Forex API key not configured. Add OANDA_API_KEY in backend .env or in your server-side API Key Vault.",
                status_code=503,
            )
        return _fetch_oanda(symbol, timeframe, limit, api_key, settings.oanda_environment, settings.market_http_timeout_seconds)

    raise MarketDataError(f"Unsupported FOREX_PROVIDER configured: {provider}", status_code=500)


def _fetch_twelvedata(symbol: str, timeframe: str, limit: int, api_key: str, timeout: float) -> tuple[list[Candle], str]:
    interval = TWELVEDATA_INTERVAL.get(timeframe)
    if not interval:
        raise MarketDataError(f"Unsupported TwelveData timeframe: {timeframe}", status_code=400)
    pair = _format_forex_slash(symbol)
    try:
        with httpx.Client(timeout=timeout) as client:
            resp = client.get(
                "https://api.twelvedata.com/time_series",
                params={"symbol": pair, "interval": interval, "outputsize": min(limit, 500), "apikey": api_key},
            )
        data = resp.json()
    except Exception as exc:
        raise MarketDataError(f"TwelveData request failed: {type(exc).__name__}", status_code=503)

    if resp.status_code != 200 or data.get("status") == "error":
        raise MarketDataError(f"TwelveData error: {data.get('message', f'HTTP {resp.status_code}')}", status_code=502)

    values = data.get("values")
    if not values:
        raise MarketDataError(f"No live Forex candles returned for {pair}", status_code=502)

    candles = [
        Candle(
            timestamp=_parse_iso_ms(v["datetime"]),
            open=float(v["open"]),
            high=float(v["high"]),
            low=float(v["low"]),
            close=float(v["close"]),
            volume=float(v.get("volume") or 0.0),
        )
        for v in reversed(values)
    ]
    return candles, "twelvedata"


def _fetch_alphavantage(symbol: str, timeframe: str, limit: int, api_key: str, timeout: float) -> tuple[list[Candle], str]:
    clean = normalize_symbol(symbol)
    if len(clean) != 6:
        raise MarketDataError(f"Alpha Vantage Forex requires 6-letter pair like EURUSD (got {symbol})", status_code=400)
    from_sym, to_sym = clean[:3], clean[3:]
    interval = ALPHAVANTAGE_INTERVAL.get(timeframe)
    if not interval:
        raise MarketDataError(f"Alpha Vantage does not support {timeframe} for Forex", status_code=400)

    params = {"from_symbol": from_sym, "to_symbol": to_sym, "outputsize": "full", "apikey": api_key}
    if timeframe == "1d":
        params["function"] = "FX_DAILY"
        series_key = "Time Series FX (Daily)"
    else:
        params["function"] = "FX_INTRADAY"
        params["interval"] = interval
        series_key = f"Time Series FX ({interval})"

    try:
        with httpx.Client(timeout=timeout) as client:
            resp = client.get("https://www.alphavantage.co/query", params=params)
        data = resp.json()
    except Exception as exc:
        raise MarketDataError(f"Alpha Vantage request failed: {type(exc).__name__}", status_code=503)

    if "Error Message" in data or "Note" in data or "Information" in data:
        msg = data.get("Error Message") or data.get("Note") or data.get("Information")
        raise MarketDataError(f"Alpha Vantage error: {msg}", status_code=502)

    series = data.get(series_key)
    if not series:
        raise MarketDataError(f"No live Forex series returned for {clean}", status_code=502)

    items = sorted(series.items(), key=lambda kv: kv[0])[-limit:]
    candles = [
        Candle(
            timestamp=_parse_iso_ms(ts),
            open=float(vals["1. open"]),
            high=float(vals["2. high"]),
            low=float(vals["3. low"]),
            close=float(vals["4. close"]),
            volume=0.0,
        )
        for ts, vals in items
    ]
    return candles, "alphavantage"


def _fetch_oanda(
    symbol: str,
    timeframe: str,
    limit: int,
    api_key: str,
    environment: str,
    timeout: float,
) -> tuple[list[Candle], str]:
    gran = OANDA_GRANULARITY.get(timeframe)
    if not gran:
        raise MarketDataError(f"Unsupported OANDA granularity: {timeframe}", status_code=400)
    instrument = _format_oanda_instrument(symbol)
    host = "https://api-fxtrade.oanda.com" if environment.lower() == "live" else "https://api-fxpractice.oanda.com"
    try:
        with httpx.Client(timeout=timeout) as client:
            resp = client.get(
                f"{host}/v3/instruments/{instrument}/candles",
                headers={"Authorization": f"Bearer {api_key}"},
                params={"granularity": gran, "count": min(limit, 500), "price": "M"},
            )
        if resp.status_code != 200:
            raise MarketDataError(f"OANDA HTTP {resp.status_code}", status_code=502)
        data = resp.json()
    except MarketDataError:
        raise
    except Exception as exc:
        raise MarketDataError(f"OANDA request failed: {type(exc).__name__}", status_code=503)

    raw_candles = data.get("candles", [])
    candles = [
        Candle(
            timestamp=_parse_iso_ms(c["time"][:26]),
            open=float(c["mid"]["o"]),
            high=float(c["mid"]["h"]),
            low=float(c["mid"]["l"]),
            close=float(c["mid"]["c"]),
            volume=float(c.get("volume", 0)),
        )
        for c in raw_candles
        if c.get("complete", True) or c is raw_candles[-1]
    ]
    if not candles:
        raise MarketDataError(f"No live OANDA candles for {instrument}", status_code=502)
    return candles, f"oanda:{environment.lower()}"


def check_live_crypto_reachability() -> tuple[bool, str]:
    settings = get_settings()
    for base in [settings.binance_base_url.rstrip("/"), settings.binance_fallback_url.rstrip("/")]:
        if not base:
            continue
        try:
            with httpx.Client(timeout=4.0) as client:
                r = client.get(f"{base}/api/v3/ping")
            if r.status_code == 200:
                return True, f"reachable ({base})"
        except Exception:
            continue
    return False, "unreachable"
