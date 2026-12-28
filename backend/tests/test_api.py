"""End-to-end FastAPI tests verifying auth, vault encryption, rate limits, DB persistence, sync, and zero fake data."""

from __future__ import annotations

import io
import os
import tempfile
from unittest.mock import patch

import pytest
from fastapi.testclient import TestClient
from PIL import Image

from app import database
from app.rate_limit import limiter
from app.schemas import Candle


@pytest.fixture()
def client():
    fd, path = tempfile.mkstemp(suffix=".db")
    os.close(fd)
    database.reset_engine_for_url(f"sqlite:///{path}")
    database.init_db()
    limiter.reset()

    from app.main import app
    with TestClient(app) as tc:
        yield tc

    if os.path.exists(path):
        os.remove(path)


def _register(client: TestClient, email: str = "trader@example.com", password: str = "StrongPass123!"):
    r = client.post("/api/v1/auth/register", json={"email": email, "password": password, "full_name": "Test Trader"})
    assert r.status_code == 201, r.text
    return r.json()


def _synthetic_candles(n: int = 220) -> list[Candle]:
    out = []
    p = 50000.0
    for i in range(n):
        c = p + 120.0
        out.append(Candle(timestamp=1_700_000_000_000 + i * 3_600_000, open=p, high=c + 80, low=p - 40, close=c, volume=250.0))
        p = c
    return out


def test_health_truthfulness(client: TestClient):
    r = client.get("/api/v1/health")
    assert r.status_code == 200
    body = r.json()
    assert body["database"]["connected"] is True
    assert body["providers"]["forex"]["status"] == "api_key_missing"
    assert body["providers"]["ai_vision"]["status"] == "api_key_missing"


def test_auth_lifecycle_and_protected_routes(client: TestClient):
    # Unauthenticated request must fail with 401
    assert client.get("/api/v1/auth/me").status_code == 401
    assert client.get("/api/v1/analysis/signals").status_code == 401

    tok = _register(client)
    headers = {"Authorization": f"Bearer {tok['access_token']}"}
    assert client.get("/api/v1/auth/me", headers=headers).json()["email"] == "trader@example.com"

    # Refresh rotates token and revokes old one
    r_ref = client.post("/api/v1/auth/refresh", json={"refresh_token": tok["refresh_token"]})
    assert r_ref.status_code == 200
    r_old = client.post("/api/v1/auth/refresh", json={"refresh_token": tok["refresh_token"]})
    assert r_old.status_code == 401

    # Preferences update (robot ON/OFF persisted)
    r_pref = client.patch("/api/v1/auth/me/preferences", headers=headers, json={"robot_enabled": True, "default_symbol": "ETHUSDT"})
    assert r_pref.status_code == 200
    assert r_pref.json()["robot_enabled"] is True
    assert r_pref.json()["default_symbol"] == "ETHUSDT"


def test_encrypted_api_key_vault_never_exposes_plaintext(client: TestClient):
    tok = _register(client, email="vault@example.com")
    headers = {"Authorization": f"Bearer {tok['access_token']}"}
    secret_val = "AIzaSyFakeKeyForUnitTest98765"

    r = client.put("/api/v1/auth/api-keys", headers=headers, json={"provider": "gemini", "api_key": secret_val})
    assert r.status_code == 200
    assert secret_val not in r.text
    assert r.json()["key_hint"] == "***8765"

    r_list = client.get("/api/v1/auth/api-keys", headers=headers)
    assert r_list.status_code == 200
    assert secret_val not in r_list.text

    assert client.delete("/api/v1/auth/api-keys/gemini", headers=headers).status_code == 200


def test_forex_and_scanner_refuse_fake_data_when_unconfigured(client: TestClient):
    tok = _register(client, email="honest@example.com")
    headers = {"Authorization": f"Bearer {tok['access_token']}"}

    # Forex without key -> 503, never fake prices
    rf = client.post("/api/v1/analysis/signal", headers=headers, json={"symbol": "EURUSD", "asset_class": "forex", "timeframe": "1h"})
    assert rf.status_code == 503
    assert "TWELVEDATA_API_KEY" in rf.json()["detail"]

    # Chart screenshot without AI key -> 503, never fake signal
    img = Image.new("RGB", (640, 480), color=(20, 24, 32))
    buf = io.BytesIO()
    img.save(buf, format="PNG")
    buf.seek(0)
    rs = client.post(
        "/api/v1/scanner/chart",
        headers=headers,
        files={"file": ("chart.png", buf, "image/png")},
        data={"symbol_hint": "BTCUSDT", "timeframe_hint": "1h"},
    )
    assert rs.status_code == 503
    assert "No fake signal" in rs.json()["detail"]


def test_signal_generation_persistence_backtest_and_cloud_sync(client: TestClient):
    tok = _register(client, email="engine@example.com")
    headers = {"Authorization": f"Bearer {tok['access_token']}"}

    with patch("app.routers.analysis.fetch_klines", return_value=(_synthetic_candles(220), "mock_verified_binance")):
        r = client.post("/api/v1/analysis/signal", headers=headers, json={"symbol": "BTCUSDT", "asset_class": "crypto", "timeframe": "1h"})
        assert r.status_code == 200, r.text
        sig = r.json()
        assert sig["action"] in {"BUY", "SELL", "WAIT"}
        assert sig["data_provider"] == "mock_verified_binance"
        assert sig["indicators"]["rsi_14"] is not None

    # Signal saved in DB history
    hist = client.get("/api/v1/analysis/signals", headers=headers)
    assert hist.status_code == 200
    assert len(hist.json()) == 1

    # Backtest runs and persists
    with patch("app.routers.backtest.fetch_klines", return_value=(_synthetic_candles(240), "mock_verified_binance")):
        rb = client.post("/api/v1/backtest/run", headers=headers, json={"symbol": "BTCUSDT", "asset_class": "crypto", "timeframe": "1h", "strategy": "ema_rsi_macd"})
        assert rb.status_code == 200, rb.text
        assert rb.json()["bars_tested"] == 185

    assert len(client.get("/api/v1/backtest/history", headers=headers).json()) == 1

    # Cloud sync push/pull
    push = client.post(
        "/api/v1/sync/push",
        headers=headers,
        json={
            "signals": [{
                "client_id": "device-1-sig-1",
                "symbol": "ETHUSDT",
                "asset_class": "crypto",
                "timeframe": "15m",
                "action": "WAIT",
                "confidence": 42.0,
                "signal_timestamp": "2026-12-28T10:00:00Z",
            }]
        },
    )
    assert push.status_code == 200
    assert push.json()["accepted"] == 1

    pull = client.get("/api/v1/sync/pull", headers=headers)
    assert pull.status_code == 200
    assert len(pull.json()["signals"]) == 2


def test_mtf_assistant_and_rate_limit(client: TestClient):
    tok = _register(client, email="mtf@example.com")
    headers = {"Authorization": f"Bearer {tok['access_token']}"}

    # Symbols catalog works
    syms = client.get("/api/v1/market/symbols")
    assert syms.status_code == 200
    assert "BTCUSDT" in syms.json()["crypto"]
    assert "EURUSD" in syms.json()["forex"]

    # Multi-timeframe analysis
    with patch("app.routers.analysis.fetch_klines", return_value=(_synthetic_candles(220), "mock_verified_binance")):
        rm = client.post(
            "/api/v1/analysis/multi-timeframe",
            headers=headers,
            json={"symbol": "BTCUSDT", "asset_class": "crypto", "timeframes": ["15m", "1h", "4h"]},
        )
        assert rm.status_code == 200, rm.text
        assert len(rm.json()["timeframe_results"]) == 3
        assert rm.json()["consensus_action"] in {"BUY", "SELL", "WAIT"}

        # Grounded AI assistant (without LLM key -> honest quant_engine_only readout)
        ra = client.post(
            "/api/v1/analysis/assistant",
            headers=headers,
            json={"question": "Should I enter BTCUSDT now?", "symbol": "BTCUSDT", "asset_class": "crypto", "timeframe": "1h"},
        )
        assert ra.status_code == 200, ra.text
        assert ra.json()["provider"] == "quant_engine_only"
        assert "BTCUSDT" in ra.json()["answer"]

    # Rate limit enforcement (auth_login default 15/min)
    hit_429 = False
    for _ in range(20):
        rl = client.post("/api/v1/auth/login", json={"email": "nobody@example.com", "password": "wrong"})
        if rl.status_code == 429:
            hit_429 = True
            break
    assert hit_429, "Expected HTTP 429 after exceeding auth rate limit"
