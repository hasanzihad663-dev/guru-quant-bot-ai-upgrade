# GURU Quant Bot — Real AI Trading Upgrade Package (v2.1.0)

### Instant Download & Cloud Deploy
- **Download Android APK (v2.1.0 — Live Crypto Ready Out of the Box!):**
  https://github.com/hasanzihad663-dev/guru-quant-bot-ai-upgrade/raw/main/releases/GURU-Quant-Bot-v2.1.0.apk
- **Download Full Source Code ZIP (Backend + Android + Docker + Tests):**
  https://github.com/hasanzihad663-dev/guru-quant-bot-ai-upgrade/raw/main/releases/GURU-Quant-Bot-v2.1.0-Source.zip
- **One-Click Backend Cloud Deploy (Render + Free PostgreSQL):**
  Use the included [`render.yaml`](render.yaml) blueprint via Render Dashboard → **New → Blueprint** → connect this repository.

> **Important (Existing App Preservation):**  
> Only the `AndroidManifest.xml` snippet for **GURU Quant Bot** was provided in chat — the original `MainActivity`, `FloatingBotService`, layouts, and Gradle files were **not** uploaded.  
> To guarantee **zero damage or replacement** of your existing app, every new Android feature lives inside the isolated module `com.guru.quantbot.ai_upgrade` with `ai_*` prefixed resources.

> **v2.1.0 Upgrade:** Includes `DirectCryptoEngine.kt` (real keyless HTTPS Binance market data + RSI/MACD/EMA/ATR/S&R/Candlestick/MTF/Backtesting) so live Crypto signals, Floating AI Robot alerts, History, and Backtests work **immediately upon installing the APK**, even before deploying the optional backend server (required for Forex, AI Chart Screenshot Scanning, Login, and Cloud Sync). Never invents prices or fakes server connectivity!

---

## What Is Included

### 1. Full Real Backend Server (`backend/`)
- **Framework:** FastAPI + Uvicorn + Pydantic v2
- **Database:** SQLAlchemy 2.0 supporting **PostgreSQL** (production/cloud via Docker, Supabase, Neon, Railway, Render) and **SQLite** (instant local runs)
- **Live Market Data (`app/services/market_data.py`):**
  - **Crypto:** Binance public REST API (`api.binance.com` with automatic fallback to `data-api.binance.vision`) — **no API key needed**
  - **Forex:** Twelve Data, Alpha Vantage, or OANDA — configured via backend `.env` or per-user encrypted API Key Vault
  - **Zero fake prices:** If unconfigured or offline, returns explicit HTTP `503` / error message
- **Technical Indicators & Patterns (`app/services/indicators.py`):**
  - RSI(14), MACD(12,26,9), EMA(9/21/50/200), ATR(14)
  - Pivot-clustered Support & Resistance levels
  - Trend detection (`STRONG_UPTREND`, `UPTREND`, `SIDEWAYS`, `DOWNTREND`, `STRONG_DOWNTREND`)
  - Candlestick patterns: Doji, Hammer, Shooting Star, Bullish/Bearish Engulfing, Inside Bar, Morning Star, Evening Star
- **AI Trading Engine (`app/services/trading_engine.py`):**
  - Deterministic confluence scoring producing `BUY`, `SELL`, or `WAIT`
  - ATR/structure-based Entry, Stop Loss, and Take Profit (~1:2.2 R:R)
  - Confidence score, exact reasons list, explanation, and signal timestamp
  - Multi-timeframe consensus (`15m`, `1h`, `4h`, etc.)
- **Strategy Backtester (`app/services/backtester.py`):**
  - Chronological bar-by-bar simulation (`ema_rsi_macd` & `ema_crossover`)
  - Conservative SL/TP handling (same-bar collision assumes SL), fees, equity, win rate, profit factor, max drawdown
- **AI Chart Screenshot Scanner (`app/services/chart_scanner.py`):**
  - Validates uploaded PNG/JPEG/WEBP images via Pillow
  - Calls **Gemini Vision** or **OpenAI Vision** strictly on the backend
  - **Zero fake signals:** Refuses with HTTP `503` if no AI Vision key is configured
- **Security & Reliability:**
  - bcrypt password hashing + JWT access & rotating refresh tokens
  - Per-user **Fernet-encrypted server-side API Key Vault** (`/api/v1/auth/api-keys`)
  - Sliding-window rate limiting (HTTP `429`)
  - Secret-redacting structured logging + `X-Request-ID` + security headers
  - Truthful `/api/v1/health` (checks real DB ping and external provider status)
  - Cloud database delta sync (`/api/v1/sync/push` & `/api/v1/sync/pull`)

### 2. Modular Android AI Upgrade (`android_app/`)
- **Preserves your exact `AndroidManifest.xml`** (all original permissions, `usesCleartextTraffic="false"`, `MainActivity`, `FloatingBotService`).
- **Debug-only** `src/debug/res/xml/network_security_config.xml` lets debug builds test against local `10.0.2.2` / `127.0.0.1` without weakening release builds.
- **Zero API keys stored in Android code or device storage.** JWT session tokens are stored in `EncryptedSharedPreferences`.
- Isolated package `com.guru.quantbot.ai_upgrade`:
  - `service/FloatingAiRobotService.kt`: Compact draggable floating AI Robot icon (`48dp`), pulsing animation while ON, tap opens panel, long-press toggles ON/OFF, periodic real backend analysis loop when ON (stops immediately when OFF), real notification alerts on `BUY`/`SELL`.
  - `service/AiRobotController.kt`: Centralized `StateFlow` live state.
  - `ui/AiPanelActivity.kt`: Robot ON/OFF toggle, truthful server connection badge, manual analysis, MTF consensus check, full professional signal display, AI assistant Q&A.
  - `ui/ChartScannerActivity.kt`: Screenshot gallery upload -> multipart backend Vision AI scan.
  - `ui/SignalsHistoryActivity.kt`: Persisted DB signal history + cloud sync button.
  - `ui/BacktestActivity.kt`: Run strategy backtests on real historical candles.
  - `ui/AuthSettingsActivity.kt`: Server URL config, Register/Login/Logout, encrypted server-side API Key Vault management.
  - `AiRobotIntegration.kt`: 1-line drop-in helper for your original `MainActivity`.

---

## Quick Start — Backend Server

### Option A: Local Run (SQLite)
```bash
cd backend
cp .env.example .env
# Generate real secrets and set JWT_SECRET_KEY + VAULT_ENCRYPTION_KEY in .env:
python3 -c "import secrets; print(secrets.token_urlsafe(48))"
python3 -c "from cryptography.fernet import Fernet; print(Fernet.generate_key().decode())"

python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8000
```
Open API docs: `http://localhost:8000/docs`  
Health check: `http://localhost:8000/api/v1/health?check_external=true`

### Option B: Production Stack (PostgreSQL + Docker)
```bash
cp backend/.env.example backend/.env
# Edit backend/.env with your secrets + optional TWELVEDATA_API_KEY / GEMINI_API_KEY / OPENAI_API_KEY
docker compose up -d --build
```
Place Caddy/Nginx/Cloudflare HTTPS reverse proxy in front of port `8000` so Android connects over `https://`.

### Run Automated Backend Tests
```bash
cd backend
./.venv/bin/pytest -v
```

---

## Drop-In Integration into Your Existing Android App
**Do NOT overwrite your existing `MainActivity`, `FloatingBotService`, or existing layouts.**
1. Copy `android_app/app/src/main/java/com/guru/quantbot/ai_upgrade/` into your existing project's source folder (adjust package import if your app uses a different package name).
2. Copy all `ai_*` files from `res/anim/`, `res/drawable/`, `res/layout/`, and `res/values/` into your project's `res/` folder.
3. Add the additive `<service>` and `<activity>` entries from `android_app/app/src/main/AndroidManifest.xml` (lines under `ADDITIVE AI UPGRADE MODULE COMPONENTS`).
4. Ensure dependencies in `android_app/app/build.gradle.kts` (`okhttp`, `gson`, `coroutines`, `security-crypto`, `lifecycle-runtime-ktx`, `material`) are present.
5. Call ONE line from any button/menu in your existing `MainActivity`:
   ```kotlin
   AiRobotIntegration.openAiPanel(this)
   // or directly show the floating robot bubble:
   AiRobotIntegration.showFloatingAiRobot(this, enableAutoAnalysis = false)
   ```
   *(If you upload your original `MainActivity`/`FloatingBotService` files later, this exact wiring can be merged directly for you.)*
