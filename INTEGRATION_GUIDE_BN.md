# GURU Quant Bot — বাংলা গাইড (ব্যবহার ও সেটআপ)

## গুরুত্বপূর্ণ কথা (আপনার আগের অ্যাপ সুরক্ষিত আছে)
আপনি এখন পর্যন্ত শুধু `AndroidManifest.xml`-এর ৩৩ লাইন দিয়েছিলেন। আপনার আসল `MainActivity`, `FloatingBotService`, layout XML এবং Gradle ফাইল এখনো না পাওয়ায় আমি আপনার **আগের কোনো ফাইল বদলাইনি বা ডিলিট করিনি**।

তার বদলে আপনার চাওয়া **সবগুলো নতুন ফিচার** আলাদা ও ক্লিনভাবে তৈরি করে দিয়েছি:
1. **`backend/`** — সম্পূর্ণ আসল FastAPI সার্ভার, আসল Database (PostgreSQL / SQLite), লাইভ মার্কেট ডেটা (Binance Crypto + Forex provider config), টেকনিক্যাল ইন্ডিকেটর (RSI, MACD, EMA, Support/Resistance, Candlestick Patterns), Multi-timeframe Trading Engine, Strategy Backtester, Chart Screenshot Scanner (Gemini/OpenAI Vision), JWT Login/Register, Encrypted API Key Vault, Rate Limit, Health Monitor, Logging এবং Cloud Sync।
2. **`android_app/`** — আপনার দেওয়া `AndroidManifest.xml` হুবহু রেখে **`ai_upgrade/`** নামে আলাদা মডিউল:
   - ছোট Floating AI Robot আইকন (`48dp`, ড্র্যাগ করা যায়, অ্যানিমেশনসহ)
   - ON/OFF টগল (ON করলে অটো অ্যানালাইসিস ও নোটিফিকেশন অ্যালার্ট চলে, OFF করলে সাথে সাথে বন্ধ হয়)
   - আইকনে ক্লিক করলে AI Assistant Panel খোলে
   - লং-প্রেস করেও সরাসরি ON/OFF করা যায়
   - Chart Screenshot Scanner (গ্যালারি থেকে স্ক্রিনশট আপলোড)
   - BUY / SELL / WAIT, Entry, SL, TP, Timeframe, Confidence, Reasons, Timestamp
   - Signal History, Cloud Sync ও Strategy Backtesting স্ক্রিন
   - Server URL, Login/Register এবং Server-Side Encrypted API Key Vault

---

## ১. ব্যাকএন্ড সার্ভার চালু করবেন কীভাবে?
```bash
cd guru-quant-bot-upgrade/backend
cp .env.example .env
```
`.env` ফাইল খুলে এইগুলো সেট করুন:
- `JWT_SECRET_KEY` (র‍্যান্ডম লম্বা কি)
- `VAULT_ENCRYPTION_KEY` (Fernet কি)
- **Crypto (Binance):** কোনো API key লাগে না, সাথে সাথে কাজ করে!
- **Forex (ঐচ্ছিক):** `TWELVEDATA_API_KEY` (অথবা `ALPHAVANTAGE_API_KEY` / `OANDA_API_KEY`)
- **Chart Screenshot AI Scan (ঐচ্ছিক):** `GEMINI_API_KEY` (অথবা `OPENAI_API_KEY`)

এরপর চালু করুন:
```bash
./.venv/bin/uvicorn app.main:app --host 0.0.0.0 --port 8000
```
অথবা PostgreSQL + Docker সহ প্রোডাকশন সার্ভারের জন্য:
```bash
docker compose up -d --build
```

> **নিরাপত্তা:** কোনো API key Android অ্যাপের ভেতরে রাখা হয়নি। সব গোপন key শুধুমাত্র ব্যাকএন্ড `.env` অথবা এনক্রিপ্টেড সার্ভার ভল্টে থাকবে। সার্ভার অফলাইন থাকলে বা key না থাকলে অ্যাপ **কখনোই ভুয়া সিগন্যাল বা বানানো দাম দেখাবে না**।

---

## ২. আপনার আসল অ্যাপের ভেতরে কীভাবে বসাবেন (কিছুই ডিলিট না করে)
1. `android_app/app/src/main/java/com/guru/quantbot/ai_upgrade/` ফোল্ডারটা আপনার আসল প্রজেক্টে কপি করুন।
2. `res/` ফোল্ডারের সব **`ai_*`** ফাইল (`ai_colors.xml`, `ai_strings.xml`, `ai_ic_robot.xml`, `ai_robot_pulse.xml`, `ai_activity_*.xml` ইত্যাদি) আপনার প্রজেক্টের `res/`-এ কপি করুন।
3. `AndroidManifest.xml`-এ শুধু `ADDITIVE AI UPGRADE MODULE COMPONENTS` অংশের `<service>` ও `<activity>` লাইনগুলো যোগ করুন। (আপনার পুরোনো সব লাইন আগের মতোই থাকবে।)
4. আপনার আসল `MainActivity`-র যেকোনো বাটনে শুধু ১ লাইন যোগ করুন:
   ```kotlin
   AiRobotIntegration.openAiPanel(this)
   // অথবা সরাসরি Floating AI Robot দেখাতে:
   AiRobotIntegration.showFloatingAiRobot(this, enableAutoAnalysis = false)
   ```

আপনার আসল প্রজেক্টের `.zip` ফাইল বা `MainActivity` + `FloatingBotService` কোড পাঠালে আমি সরাসরি আপনার আসল ফাইলগুলোর ভেতরেই এগুলো বসিয়ে নতুন APK বানিয়ে দেব!

---

## ৩. অ্যাপ ব্যবহারের নিয়ম
1. অ্যাপ খুলে উপরের ডানদিকে **Server** বাটনে যান।
2. আপনার চালু করা Backend সার্ভারের **HTTPS URL** (লোকাল টেস্টের জন্য emulator-এ `http://10.0.2.2:8000`) দিয়ে **Save & Test Connection** চাপুন।
3. **Register** করে অ্যাকাউন্ট তৈরি করুন (বা Login করুন)।
4. প্রয়োজন হলে Server-Side Vault-এ `gemini` / `openai` / `twelvedata` API key সেভ করুন (ফোনে সেভ থাকে না, সার্ভারে এনক্রিপ্টেড থাকে)।
5. ফিরে এসে **Floating AI Robot** টগল ON/OFF করুন, **Analyze Now**, **MTF Check**, **Scan Chart**, **History**, বা **Backtest** ব্যবহার করুন!
