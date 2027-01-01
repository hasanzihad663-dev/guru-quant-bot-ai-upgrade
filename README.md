# GURU Quant Bot — Recreated App

Eta tomar ager **GURU Quant Bot** app-er moto kore notun kore banano version.
Tumi sudhu APK disila, source code chilo na — tai APK analysis kore ager
shob feature rekhe app ta abar banano hoyeche.

## v8.0 (2026-12-30) — Silver Fix + Signal Lock + Timeframe
Silver Yahoo timestamp fail fix: query1/query2, alternate symbol
(SI=F<->XAGUSD=X, GC=F<->XAUUSD=X), coarser interval, meta time
diye timestamp bosano. Error card chhoto (CENTER+Score/Sure —+
"Data nai · Abar Scan"), lomba explanation card-e na. Payout
OCR (20% hole "Payout kom, nio na"). Signal Lock (default ON,
Quotex tab toggle): candle close-er 5s age prepare scan,
5-4-3-2-1 countdown, close-er 3s age signal lock boro
BUY/SELL + "ekhon nao", majh candle-e bodlabe na, notun
candle-e notun signal. Timeframe 5s/15s/30s/1m/2m/5m/15m,
screen OCR Timer detect, candle align oi timeframe-e, card-e
timeframe+countdown. 5s/15s candle data nai — 1m+chart scan
estimate honest note. Sure cap 65, win guarantee na.

## v7.9 (2026-12-30) — Strong Filter
Strong Signal Mode default ON: "Ekhon nao" shudhu Sure
threshold par + score 35+ + confirmation beshi + blocker
na thakle; direction lukano na, strong na hole karon shoho
"nio na". Signal Grade A/B/C, shudhu A grade-e alert,
Loss Cooldown (porpor 3 loss = 30 min), Pair Heatmap,
Daily Target Lock. Backtest real 1m data: ager filter win
45.5%, strong filter 45.9% (signal kom) — win guarantee
na, Sure cap 65.


## v2.1 (2026-12-29) — Sohoj Card + Premium Polish + Full Audit
Floating icon card-e ekhon sudhu boro BUY/SELL/CENTER + Score +
Sure%. Pair/server chhoto line, ◀▶ pair change, server change,
SCAN button ache. Karon/details lekha card-e nai. Sob screen-e
premium polish (gradient, glow, spacing, typography), design
identity ek. Full audit: dead button nai, fake claim nai.

## v2.0 (2026-12-29) — Admin-er Masked Pic Logo + Aro Live Server
App launcher logo + floating bubble icon-e Admin Zihad-er masked
picture (premium emerald/cyan ring, glow, chhoto bot shield badge
corner-e). Bubble default aro chhoto (36dp), size slider ache.
Aro 6 live crypto server add: Bitfinex, Gemini, Crypto.com,
BingX, WhiteBIT, Deribit — endpoint live test kore add kora, mot
17 server. CoinEx/Phemex endpoint test-e fail (connection/500),
tai add kora hoyni — fake server naam na. Sob server-e live
check: stale/invalid candle hole oi server bad diye fallback onno
live server-e jay, card-e server line-e 🟢 Live status. BUY/SELL
alada vibration pattern (CALL 2 chhoto, PUT 3 lomba). Ager
design/feature sob ek ache, sohoj-mode sajano change kora hoyni
(user cancel koreche). Sure% confidence, win guarantee na.

## v1.9 (2026-12-29) — Card Thekei Pair/Server Change + Notun Indicator
Floating icon/card-ei ◀ ▶ button: bame chaple ager pair, dane
chaple porer pair — change holei auto scan, app khola lage na.
Druto bame/dane swipe korleo pair bodlay (aste tanle card sore).
Server line-e (🌐 naam ⟳) chap dile crypto-te onno exchange
server + manual pin 📌, oi server diyei scan; forex/gold-e live
server ektai (Yahoo Finance), fake naam deya hoy na. Manual
change-er scan-e screen OCR auto-switch cholbe na, jeno bachai
kora pair fire na jay. Notun indicator: MFI, Aroon, Donchian,
Keltner, Vortex, TRIX — real hisab, mot score-er ~10% weight,
calibration (Sure cap 65%) ar BUY/SELL bias fix thik ache.
Engine tab-er Admin card-e Admin Zihad-er masked chhobi +
premium logo + Support (Telegram) button.

## v1.8 (2026-12-29) — Scan-e Pair + Server Auto Change
SCAN chaple screen-er chart theke pair/expiry/OTC bujhe bot-er
pair + data server auto change hoy, oi server-er live data +
chart scan miliye ek score, ek sure%, ek decision (BUY/SELL/
CENTER) card-e ashe. Crypto-te best server cross-check, forex/
gold-e Yahoo Finance. Quotex-er official API nai bole Quotex
server claim kora hoy na; OTC price external data theke alada
hote pare. Threshold slider 50–100 (default 62, Sure cap 65%).
Fast scan, chhoto premium icon/card.

## Ki ki feature ache (ager shob)

### 1. Terminal tab
- BTC, ETH, SOL, XRP, ADA, DOGE — shob pair-er live price chip
- Timeframe: 1m, 5m, 15m, 1h, 4h, 1d
- Interactive candle chart — drag/tap kore OHLC dekha jay, line mode-o ache
- EMA ar Bollinger Band (BB 20) overlay on/off
- Signal gauge (score -100 theke +100), STRONG BUY / BUY / NEUTRAL / SELL / STRONG SELL
- RSI meter, MACD histogram chart, EMA cross state (Golden/Death Cross)
- Quant Engine Rationale — signal keno aslo tar karon
- ATR reference levels: Stop (1.5× ATR), TP1, TP2 (educational, order hoy na)
- 24h high/low/volume/change

### 2. Signals tab
- Quant Signal Scanner — shob pair ekshathe, score onujayi sajano
- Filter: All / Bullish / Bearish / Strong
- Bullish / Neutral / Bearish counter
- Pair card-e tap korle Terminal-e khulbe
- Signal Shift Log — signal bodlale record thakbe, bell icon diye manual snapshot,
  Clear button

### 3. Engine tab
- Indicator parameter slider: EMA fast/slow, RSI period, RSI overbought/oversold
- Force Full Market Scan button
- HTTPS Feed Diagnostics: active endpoint, latency, successful/failed poll,
  last success, refresh interval slider
- Transport security info
- **Optional API Key (Paper Mode)** — eta ager app-e chilo na, future-er jonno
  jog kora. Key Android Keystore diye encrypted thake. Ekhon paper mode,
  kono live order hobe na.

### 4. Overlay tab (Floating Bot)
- Onno app-er upor floating bubble/pill/mini-card (Bubble, Pill, Mini Card style)
- Drag kora jay, auto-snap to edge, opacity ar scale slider
- Bubble-e tap korle boro card: price, 24h %, sparkline, score, RSI, EMA Δ,
  Stop/TP1/TP2, Prev/Next pair, Refresh, Open app, close
- Show 24h % on pill, signal alerts on/off
- In-app preview — app-er vitorei drag kore test kora jay
- Foreground notification theke Stop kora jay

### Market data
- Kraken public API (primary) + Coinbase public API (fallback), shudhu HTTPS
- Kono API key lage na, app theke kono trade/order place hoy na
- Settings DataStore-e save thake, backup off (allowBackup=false)

## Kivabe build korba (Android Studio)

1. Android Studio kholo (latest version hole valo).
2. **Open** diye ei `GURU-Quant-Bot` folder ta select koro.
3. Gradle sync shesh hote dao (prothombar internet lagbe).
4. Phone USB diye connect kore ba emulator diye **Run ▶** chap dao.
5. APK banate: **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
   APK paba `app/build/outputs/apk/debug/app-debug.apk` folder-e.

Command line diyeo hobe:

```bash
./gradlew assembleDebug
```

## API key kothay bosabe

Ekhon bosano lagbe na — market data public, key charai chole.
Future-e jodi Futures/auto-trade jog kori, tokhon Engine tab-er
**Optional API Key (Paper Mode)** ongsho theke key bosate parba.
Key kokhono code-er vitore likhba na, ar kauke pathaba na.

## Ager app theke ki ki alada hote pare

- Eta original source code na, APK dekhe recreate kora — tai score-er exact
  hisab (weight/threshold) ager tar sathe 100% nao milte pare, kintu indicator
  gula (EMA, RSI, MACD, Bollinger, ATR) same niyome hisab hoy.
- Layout/design kachakachi rakha hoyeche (same color, font, icon, emblem),
  kintu pixel-perfect same na.
- Package name same (`com.aistudio.guruquant.kqzvmx`), kintu signing key alada,
  tai purono app-er upor update hisebe install hobe na — purono ta uninstall
  kore eta install korte hobe. Saved settings-o notun kore set korte hobe.
- Ager app-e targetSdk 37 chilo, ekhane 35 (stable toolchain-er jonno).
- Coinbase fallback-e 4h timeframe-e 6h candle ashe (Coinbase-e 4h nai).

## Erpor ki?

Tumi age "future" boshaite chaisila — seta ki **Futures trading**?
Jodi hoy, bolo kon exchange (Binance/Bybit/onno), ami ei app-er upor
Futures feature jog kore dibo. Ager shob feature thakbe, kichu bad jabe na.

## Notun feature (updated version)

### Shob Server
Analyze tab theke server select kora jay: **Kraken, Coinbase, Binance,
Bybit, OKX, KuCoin** — protteker online/offline ar ping (ms) dekhay.
Ekta server fail korle app nijei onno server theke data ney (automatic fallback).
Shob public API, analysis-er jonno API key lage na.

### Live Server (real-time)
- **Binance, Bybit, OKX, Kraken**: WebSocket live stream — price ar candle
  real-time update hoy, chart live move kore.
- **Coinbase**: WebSocket ticker stream (candle REST theke refresh).
- **KuCoin**: REST polling (WebSocket-e token lage).
- Connection status: LIVE / RECONNECTING / OFFLINE, auto-reconnect backoff shoho.
- WebSocket fail hole REST polling choltei thake, app bondho hoy na.
- Shudhu selected coin/timeframe + watchlist ticker subscribe kore, tai
  battery/data kom khoroch hoy.
- Terminal chart-e EMA/Bollinger overlay, buy (sobuj ▲) / sell (lal ▼)
  marker ar live price dashed line ache — live dekhe analysis kora jay.

### Screenshot Diye Analysis
Analyze tab-e gallery theke chart screenshot dao, ba onno app theke
**Share → GURU Quant Bot** pathao. App OCR (ML Kit) diye screenshot theke
coin/timeframe porar chesta kore, tarpor live market data diye full
analysis dey. Screenshot-er pixel pore chart analysis kora hoy na —
coin/timeframe confirm kore live data diye hisab hoy, vul hole nije
bodle nite parba.

### Full Indicators + Upor/Niche
EMA 9/21/50/200, SMA 50, RSI, MACD, Bollinger Bands, Stochastic, ATR,
ADX, VWAP, OBV/volume trend, support/resistance, trend structure
(HH/HL vs LH/LL) — shob indicator-er karon shoho Banglay bujhiye dey.
15m/1h/4h multi-timeframe confluence-o hisab hoy.

### Buy/Sell Nirdeshona
Strong Buy / Buy / Neutral / Sell / Strong Sell, confidence %,
entry zone, stop loss, TP1, TP2, risk:reward, invalidation level,
suggested risk % — shob ek card-e.

**Confidence mane probability, 100% guarantee na.** Market ulta jetei
pare. Stop loss chara trade koro na. Eta financial advice na,
app theke live order place hoy na (paper mode).

### Icon
Ager emblem identity rekhei icon polish kora hoyeche — dark premium
background, glow ring, adaptive icon (foreground+background) shoho.
Preview: `icon-preview.png`.

### PIN Lock
App khulle PIN chaibe (tomar deya default PIN). 5 bar vul PIN dile
30 second lock thakbe. App 60 second-er beshi background-e thakle
abar PIN chaibe. PIN bodlate: Engine tab → PIN Lock ongsho theke
notun 5-digit PIN set kora jabe. PIN plain text-e save thake na,
salted hash hisebe thake.

### Quotex Mode (prothom tab)
- Asset: Forex (EUR/USD, GBP/USD, USD/JPY, AUD/USD, USD/CAD, USD/CHF,
  NZD/USD, EUR/GBP), Crypto (BTC/ETH/SOL/XRP), Gold, Silver, Oil,
  Indices (US30, NAS100, SPX500)
- OTC / Live Market select, expiry 30s/1m/2m/5m/15m
- Signal: CALL (Upor) / PUT (Niche) / WAIT, confidence %, karon shoho
- Next candle countdown, payout % ar trade amount nije bosate hoy
  (Quotex theke dekhe), profit/loss hisab dekhay
- Trade Journal: signal save kore Win/Loss mark koro, win-rate shudhu
  tomar nijer mark kora result theke hisab hoy — fake stats nai

**Quotex niye sotyi kotha:** Quotex-er official public API nai, tai app
Quotex-e login/connect kore na, fake "Quotex server" dekhay na.
Crypto analysis real exchange data diye, forex/gold/indices analysis
Yahoo Finance public data diye hoy — eta external market data, Quotex
OTC price na. OTC price alada hote pare, bishesh kore weekend-e.
Quotex-er nijer price pete third-party paid API key lagbe (jemon
OTCharts) — ekhon seta connect kora nai, app-e clear lekha ache.
Binary option high risk, age demo-te practice koro.

### Shob Real, Fake Kichu Nai
- Shob price/candle real exchange public API / WebSocket theke ashe
- Indicator real candle diye hisab hoy, signal shei hisab theke ashe
- Server status real ping/connection theke ashe
- Data load na hole error dekhabe, fake number bosabe na
- Screenshot analysis-e app ki pore (coin/timeframe OCR) ar ki pore na,
  UI-te clear lekha ache

## Phone-e Install Kora (Sohoj)

1. `GURU-Quant-Bot-debug.apk` file-ta download koro
2. File-e tap koro
3. "Unknown app" / "Install unknown apps" permission chaile **Allow** dao
   (Settings > Apps > Special access > Install unknown apps)
4. **Install** button-e tap koro
5. App khule tomar deya PIN diye dhoko
6. Prothome Quotex tab khulbe — asset select kore **ANALYZE KORO** chap dao

Note: Ager app install thakle age uninstall kore nio (signing key alada,
tai update hisebe bosbe na). Settings abar set korte hobe.

## Aro Notun Feature

- **No-Trade Filter:** indicator conflict ba volatility khub kom/beshi hole
  app bolbe "Ekhon trade nio na" — vul signal-er cheye na deya valo
- **Pair Scanner:** Quotex tab-e category-r shob asset scan kore konta
  sobcheye strong signal dicche rank kore dekhay
- **Multi-Timeframe Confluence:** chhoto timeframe-er sathe boro
  timeframe-er trend mile kina check kore confidence baray/komay
- **Market Session:** Asia / London / New York session open-closed
  (UTC time diye real hisab), overlap hole market active
- **Risk Manager:** capital dile trade amount suggestion (1-2%),
  daily loss limit, por por loss hole warning, limit sesh hole
  "aaj ar trade koro na"
- **Candle Countdown + Entry Alert:** next candle shuru hote koto
  second baki, chaile notification alert on kora jay
- **Journal Win-Rate:** shudhu tomar nijer mark kora Win/Loss theke

## Next Update (Pore Add Kora Jabe)

- Biometric (fingerprint) unlock
- Third-party Quotex data API connector (paid key lagbe, jemon OTCharts)
- Futures trading (tumi confirm korle, kon exchange bolle)
- Ager app-er exact scoring formula (source code pele)
- Release (signed) APK Play Store-er jonno

## Update v1.1 — Floating Scan Icon + Chart Scan + TradingView + Auto Decision

### Floating Scan Icon (Quotex-er upore vase)
1. App-er **Overlay** tab-e **Floating Scan Icon** switch ON koro.
2. Prothombar duto permission chaibe: **Display over other apps** (Allow dao)
   ar **screen capture / chart scan** permission (Allow dao).
3. Quotex app kholo — chhoto GURU logo icon (default 58dp, iPhone icon-er
   moto) upore vasbe, charpashe candle countdown ring + baki second.
4. Icon / **SCAN** badge-e chap dao: "Live scan hocche…" animation-er por
   **NEXT SIGNAL** card asbe — **UPOR ↑ CALL / NICHE ↓ PUT / WAIT**,
   confidence %, pair, expiry, candle countdown, karon (Banglay).
5. Card-e tap korle chhoto hoye jabe. Bondho korte icon niche drag kore
   **✕** target-er upore chere dao, ba card-er ✕ chap dao. Notification
   thekeo "Bondho Koro" ache.
6. Icon chhoto-boro: Overlay tab-e **Icon Size** slider (44–96dp),
   sathe sathe apply hoy, save thake. Expanded card ager same dark design-e.

### Pura Chart Scan (screen theke)
- SCAN chaple screen-er pura chart ek frame capture kore phone-er vitorei
  analysis hoy: green/red candle dominance, recent candle bias, trend
  slope, ar ML Kit OCR diye pair/timeframe/price lekha pora.
- Screenshot **save hoy na, upload hoy na** — memory-te hisab kore fele deya hoy.
- Permission na dile ba capture fail hole app honest vabe bolbe chart scan
  hoy nai, sudhu live data diye analysis hobe. Fake "chart scan hoyeche"
  bola hobe na.
- Eta Quotex-er vitorer data na, screen-e dekha chart pora. Accessibility
  service use kora hoy na.

### Auto Decision (manual milano lage na)
- Source 1: live indicator engine (multi-timeframe, real server data).
- Source 2: chart analysis (floating mode-e screen scan, app-er vitore
  chart structure: trend/support-resistance/candle pattern).
- Duto weighted (indicator 60% + chart 40%) miliye **ekta final decision**:
  UPOR CALL / NICHE PUT / WAIT, confidence %, breakdown shoho
  ("Indicator: Upor · Chart: Upor · Final: CALL 78%").
- Duto ulta bolle confidence kome / WAIT ase — jor kore signal deya hoy na.
- Quotex tab, Analyze tab, floating card — sob jaygay Auto Decision default.

### 🎯 High Sure Mode
- Default ON, threshold 90% (Overlay tab-e slider diye 70–92% adjust kora jay,
  Quotex tab-eo toggle ache).
- ON thakle sudhu khub strong confluence (indicator + chart + timeframe
  sob ek dike, confidence threshold-er upore) holei CALL/PUT asbe,
  na hole **WAIT** bolbe. Signal kom asbe, kintu strong gulai asbe.
- ⚠ Eta confidence score-er threshold, **win guarantee na**. 90% mane
  proti 10 trade-e 9ta jitbei — emon na. Asol win-rate Journal-e nijer
  mark kora Win/Loss result theke dekhba.

### TradingView Chart tab
- Official TradingView widget embed (tv.js), dark theme, RSI + MACD study.
- Pair select korle symbol sync hoy (crypto BINANCE:BTCUSDT, forex
  FX:EURUSD, gold OANDA:XAUUSD ityadi), timeframe selector ache.
- Net na thakle honest error + "Abar Try Koro" button.
- TradingView widget theke programmatic indicator pora jay na — decision
  real server data hisab theke automatic ase, chart dekhar jonno.
  Kono "sure trade" guarantee nai.

### Server (mot 11-ta, shob real public API, key lage na)
Kraken, Coinbase, Binance, Bybit, OKX, KuCoin, **Gate.io, MEXC, Bitget,
HTX, Bitstamp** (notun 5-ta live test-e pass kore add kora).
Selected server fail hole automatic onno server-e fallback, ping/status
real check diye dekhay. Notun server gula REST mode-e chole (WebSocket
live feed ager 6-tar moddhe Binance/Bybit/OKX/Kraken/Coinbase-e ache).

### Scan alert option (Overlay tab)
- 📳 Vibration alert: strong signal ele vibrate (default ON)
- 🔊 Voice announcement: "Upor jete pare / Niche jete pare / Wait koro"
  mukhe bolbe (default OFF)
- 🔄 Auto-scan: proti candle close-e nije nije scan (default OFF,
  battery/data beshi lagbe)
- Icon-er charpashe candle countdown ring + baki second

### Next Update
- Biometric (fingerprint) unlock
- Third-party Quotex data API connector (paid key lagbe, jemon OTCharts)
- Futures trading (confirm korle)
- Notun server gulay WebSocket live feed
- Release (signed) APK

## Update v1.2 — SCAN Button Fix + Pro Feature

### Floating SCAN (ekhon aro clear)
1. **Note:** v1.1 install thakle seta age **uninstall** korte hobe
   (ei version-er signing key bodle geche, tai update hisebe bosbe na;
   settings/journal muche jabe, PIN abar set korte hobe).
   v1.2 theke signing key fixed rakha hoyeche, porer update gula
   uninstall charai bosbe.
2. App-er **Overlay** tab-e **Floating Scan Icon** switch ON koro.
3. Permission status okhanei dekhabe: **Uporer App Permission ON/OFF**
   ar **📷 Chart Scan Permission ON/OFF** — OFF thakle boro
   **Allow Dao** button-e chap dao, phone-er dialog-e **Start now** dao.
4. Quotex kholo — baame **NEXT SIGNAL** mini-card, daane gol GURU logo.
   Card-er boro sobuj **🔍 SCAN** lekha button-e chap dilei samner
   pura chart automatic scan kore bolbe:
   **✅ EKHON NAO — Next candle-e CALL/PUT, expiry koto** ba
   **🚫 EKHON NIO NA — WAIT, karon...**
   Sathe boro kore **Sure: koto %** ar **Score: +43 / -37** type score.
   (Sure mane confidence score, win guarantee na.)
5. Chart scan permission na thaka obosthay SCAN chaple app nije khule
   boro Allow button shoho guide dekhabe. Chaile "Permission Chara
   Live Scan" diye sudhu live data diyeo scan kora jabe (chart porbe na,
   card-e lekha thakbe).
6. Icon drag kora jay, niche drag kore **✕**-er upore chere dile bondho.
   Kichu phone-e (Android 14+) overlay abar ON korle chart scan
   permission abar chaite pare — Android-er niyom, Allow diye dio.

### Pro Feature (Quotex tab-e toggle/settings)
- 🕯 **Candlestick Pattern:** engulfing, hammer, shooting star, doji,
  morning/evening star — signal karon-e dekhabe
- 📐 **RSI Divergence:** price ar RSI ulta dike gele warning/score
- 🎈 **Bollinger Squeeze / Breakout:** band chapa hole squeeze alert,
  band vangle breakout dik
- 💸 **Payout Filter:** payout select koro; minimum payout-er niche hole
  signal **WAIT** + "payout kom, skip koro" warning
- ⏱ **Expiry Suggestion:** volatility/trend dekhe konta expiry valo
  (1m/2m/5m) karon shoho bolbe
- 🧪 **Backtest:** ager candle-gulote strategy chaliye real historical
  win/loss dekhabe — past result, future-er guarantee na
- 🛡 **Streak Guard:** por por loss (default 3) hole bot nije theke
  WAIT mode-e jabe; chaile off kora jay, limit bodlano jay

### Next Update
- Biometric (fingerprint) unlock
- Third-party Quotex data API connector (paid key lagbe)
- Futures trading (confirm korle)
- Release (signed) APK

## Update v1.3 — Chhoto Card + Minute Auto-Scan + Admin/Share

### Install (v1.2-er upore)
v1.2 install thakle **uninstall lagbe na** — notun APK ta ager tar
uporei install hobe, PIN/settings/journal thakbe. File-er naam:
`GURU-Quant-Bot-v1.3-NOTUN.apk`.

### Chhoto Floating Card
SCAN korle ekhon boro card asbe na, **chhoto card** asbe:
- Upor gele **BUY ↑** (sobuj), niche gele **SELL ↓** (lal),
  majkhane/flat hole **WAIT** (holud)
- Sudhu **Sure %**, **Score**, pair, expiry, candle countdown
- Quotex-er Buy/Sell button dhake na
- **Details** chaple ager boro card (karon shoho), **Chhoto** chaple
  abar chhoto card

### Minute Auto-Scan (default ON)
Overlay ON thakle proti minute-e nije nije scan kore chhoto card-e
verdict update hobe. High-sure signal ele vibration/voice alert
(option on thakle) + card-e **Ekhon nao** dekhabe. Overlay tab-e
**Auto-Scan (Proti Minute)** toggle diye off kora jay.
Chart permission na thakle proti minute-e dialog asbe na — live data
diye scan hobe, card-e lekha thakbe chart pora hoyni.
Nijer app khola thakle (PIN screen shoho) floating icon hide thakbe,
Quotex-e gele abar dekhabe.

### 👑 Admin: Zihad + Onno Mobile-e Share
- App-er Admin **Zihad**. Access code banano sudhu admin-er kaj.
- **Prothom bar app khulle:** "Ami Admin Zihad" chap diye nijer PIN
  set koro, ba onno keu app dile "Access Code Ache" chap diye
  owner-er deya code bosao — tarpor tomar nijer alada PIN hobe.
- **Onno mobile-e dite:** Engine tab → **Onno Mobile / Share** →
  Admin PIN diye unlock → meyad select koro (1 din / 7 din /
  30 din / Unlimited) → **Notun Access Code Banao** → Copy/Share
  kore pathiye dao.
- Code diye dhukle se admin hobe na, notun code banate parbe na —
  sudhu nijer PIN set korte parbe.
- Code-er meyad mane oi somoyer moddhe code use korte hobe; ekbar
  PIN set hole oi phone-e ar code lagbe na.
- ⚠ Offline system bole banano code batil (revoke) kora jay na —
  puran code meyad sesh na howa porjonto kaj korbe. Chhoto meyader
  code dao, sudhu jar dorkar takei dao.
- Ager version theke update hole tomar PIN/settings thakbe; default
  PIN-e thakle ekbar nijer alada PIN set korte bolbe (skip kora jay).

---

## v1.5 Notun Feature (2026-12-29)

Core 11:
1. **Best Pair Finder** — sob Quotex pair scan kore strongest signal
   (Quotex tab + floating card-e 🏆 Best button, ek tap-e switch+scan).
2. **Daily Loss Lock** — amount/loss-count limit, journal theke hisab,
   limit par hole WAIT/lock + karon, porer din auto reset, Admin PIN
   diye aajker jonno unlock.
3. **Signal Card Share** — sundor card image (pair, BUY/SELL, Sure%,
   score, expiry, Admin Zihad, guarantee-na note) share sheet diye.
4. **News Alert** — ForexFactory public calendar (FairEconomy JSON)
   theke high-impact news-er 30 min age–15 min pore oi currency pair-e
   WAIT + karon. Cache 30 min, data na pele honest error, fake news na.
5. **Pair Accuracy** — journal theke per-pair win/loss/win%, data kom
   hole label.
6. **Strategy Preset** — Safe (85%) / Normal (70%) / Aggressive (60%)
   ek tap, pore slider bodlano jay.
7. **OTC Weekend Mode** — weekend+OTC hole chart scan-e 55% weight +
   jore warning, auto detect + toggle.
8. **Bangla Voice** — "Ekhon CALL nao, Sure 78 percent" TTS-e;
   phone-e Bangla voice na thakle English fallback.
9. **Admin Panel** — Admin Zihad code list local record (naam,
   referral, expiry, banano tarikh, active/expired). Code plain
   text-e save na, hash thake. Offline bole onno phone-er usage
   dekha jay na.
10. **Telegram Signal** — bot token (Keystore-encrypted) + channel ID
    dile high-sure signal automatic post, test message button.
    Token na dile off + guide.
11. **Weekly Report** — shesh 7 din win/loss/win%/best-worst pair
    journal theke + share.

Extra feasible:
- **AI Learning (local)** — journal win/loss theke pair + somoy
  accuracy shikhe score-e max ±6 adjustment, "Bot Ja Shikhlo" card,
  data kom hole honest label.
- **Home Screen Widget** — last signal pair/direction/Sure%/time,
  tap-e app khole, scan-e update.
- **WhatsApp Alert** — share intent diye WhatsApp-e signal pathano
  (automatic send WhatsApp API chara somvob na, UI-te bola ache).
- **Mentor Mode** — Bangla tutorial lesson (scan, CALL/PUT, Sure%,
  risk, demo age).
- **Auto Result Detect** — result screenshot OCR diye Win/Loss detect,
  confirm screen; sure na hole user-ke jiggesh, fake detect na.
- **Voice Command** — mic button, "Scan koro" / "Best pair" shune
  kaj kore (mic permission lagbe).
- **Multi Language** — Bangla (Roman) / English toggle main label-e;
  full translation aste aste asbe.
- **Backup/Restore** — settings+journal+code list JSON export/import.
  PIN/token backup-e na.
- **Content Mode** — TikTok/YouTube Shorts 9:16 vertical signal card.
- **Referral System** — code bananor somoy referral naam record +
  local list; free din Admin manually dibe.
- **Sentiment Meter** — candle body+volume theke buy/sell pressure %
  (estimate label shoho).
- **Smart Money Tracker** — OBV/VWAP volume proxy direction note
  (proxy, sure na — asol boro order dekha jay na).
- **Dark/Light Theme** toggle (default ager dark design).
- **Tournament Mode** — local demo points journal theke (win +10,
  loss -5, level), nijer score; online leaderboard na.
- **Auto Screenshot Journal** — toggle on thakle (default off) scan-er
  chart thumbnail phone-ei save, journal-e mark thake. Upload hoy na.

## Future Plan (server/account/platform lagbe — v1.5-e nai)

Fake screen banano hoyni. Egula korte ja lagbe:

1. **Admin Cloud Panel** — server (jemon Firebase/Supabase) + login
   system lagbe. Steps: Firebase project → user database → app-e
   cloud sync → web panel. Monthly cost hote pare.
2. **Paid Subscription / VIP Payment** — payment gateway (bKash/
   Nagad merchant ba Stripe) + server-e subscription check lagbe.
   Play Store diye bikri korle Google Play Billing lagbe.
3. **Play Store Publish** — Google Play Console developer account
   ($25 one-time), privacy policy website, app review. Binary
   options signal app review-te reject hote pare — policy check age.
4. **Website / Signal History Website** — domain + hosting lagbe,
   signal history server-e save kore website-e dekhate hobe.
5. **Leaderboard / Copy Trade Community / VIP Group** — server +
   user account + real-time database lagbe; copy trade-e onner
   account-e trade neya Quotex API chara somvob na.
6. **iPhone Version** — alada iOS app (Swift/Flutter rewrite) +
   Apple Developer account ($99/year) + Mac lagbe. Floating overlay
   iPhone-e Apple allow kore na.
7. **Desktop Version** — Windows/Mac app alada kore banate hobe
   (Kotlin Multiplatform/Flutter diye share kora jete pare).
8. **Smart Watch** — Wear OS companion app alada banate hobe,
   phone app-er sathe sync kore signal dekhano jete pare.

Chaile porer update-e egular jekono ekta niye kaj shuru kora jabe —
age account/server ready korte hobe.

## v1.6 Notun Indicator (2026-12-29)

- **Notun indicator:** Supertrend, Ichimoku Cloud, Parabolic SAR,
  CCI, Williams %R, Fibonacci, Pivot Points, Heikin Ashi.
- **Smart Money Concept:** Order Block, Liquidity Sweep, Fair
  Value Gap — real candle theke hisab, note-e "sure na" bola ache.
- **Structure:** Market Structure BOS/CHoCH, Auto Trendline,
  Breakout+Retest, Supply/Demand Zone.
- **Pattern approx:** Harmonic Pattern ar Elliott Wave approx
  hisab, chhoto weight (score-e kom ongsho) — clear na hole
  score deya hoy na.
- **Volume Spike:** volume thakle real spike hisab; forex
  data-te volume na thakle score deya hoy na (fake volume na).
- **Session + Killzone:** UTC hisabe London/New York strong
  session, overlap ar killzone time-e alert note.
- **DXY correlation:** real DXY candle diye correlation; EUR/USD
  ulta, USD/JPY soja somporko. Data na pele score na.
- **Boro timeframe bias:** 15m ar 1h dui-tai ulta bolle ulta
  signal deya hoy na — WAIT + karon.
- **Entry:** Pullback entry, confirmation candle, candle close
  confirm, expiry match — prottekta karon Roman Bangla-te.
- **Data quality:** stale/purano data hole signal na, karon
  card-e dekhabe.
- **Walk-forward tuning:** ager candle diye weight profile
  bachai kore, lookahead nai. Past result future-er guarantee na.
- **Calibration:** 68% sure vul howar por majhari score-e Sure%
  komano hoyeche; clear direction-e BUY/SELL ashar jonno
  direction threshold 14 kora hoyeche. Sure% confidence,
  win guarantee na.
- **OTC:** chart scan-e beshi weight (50%, weekend-e 55%).
- **Floating card:** chhoto kora hoyeche, dan diker button
  kata problem thik kora hoyeche.

## v1.7 — BUY/SELL Bias Fix + Feature Improve (2026-12-29)

### "Sudhu niche jawar signal" problem fix
Zihad-er feedback: bot sudhu SELL/down signal dito, BUY/up dito na.
Code check kore jey asymmetry gula paoa geche, sob fix kora hoyeche:

- **Expiry Match:** age expiry match hole +2 (BUY dike), mismatch
  hole -4/-2 (SELL dike) soja score-e jog hoto — 1m expiry nile
  suggested pray-i 2m/5m hoto bole pray prottek scan-e score niche
  namto. Ekhon expiry match signal-er jor baray/komay, direction
  bodlay na.
- **VWAP (forex):** volume na thakle VWAP = sesh price hoto ar
  prottek scan-e -6 (SELL dike) porto. Ekhon volume na thakle
  score 0 + honest karon.
- **AI Learning:** pair-e loss beshi hole score SELL dike, win
  beshi hole BUY dike namto/uthto. Ekhon adjustment signal-er
  direction-e kaj kore (jor bare/kome, direction ultay na).
- **Mean-reversion cliff:** RSI/Stochastic/CCI/Williams overbought
  hole hothat boro negative score porto, tai shokto uptrend-eo
  BUY atke jeto. Ekhon continuous taper — dui dikei ek-i niyom.
- **Flat market bias:** RSI flat-e 100 (overbought) dhora hoto,
  Heikin Ashi flat-e -7, EMA200/SMA50/Pivot soman holeo negative,
  Pullback flat-e -4, Supertrend/SAR initial direction theke bias
  — sob neutral kora hoyeche.
- **Chart S/R position:** uptrend-e resistance-er kache -14 porto,
  weight komano hoyeche (8) + flat range-e position score na.
- **DXY:** EUR/GBP-r moto USD-chara pair-e DXY score deya hoy na.
- **Test:** mirrored candle series (price ulta) dile score-er sign
  ulta hoy, magnitude kachakachi thake; clear uptrend-e CALL,
  clear downtrend-e PUT — unit test diye verify kora.
- **Sure% calibration:** real backtest-e Sure barlei win barto na
  bole Sure% cap 65% kora hoyeche. Threshold 62-65 rakho —
  66%+ dile signal asbe na, WAIT karon-e seta bola thakbe.
  Sure% confidence, win guarantee na.

### Feature improve
- **Auto Screenshot Journal:** toggle ON thakle floating scan-e
  CALL/PUT signal + chart screenshot + pair/time/Sure% nijei
  journal-e save hoy (WAIT save hoy na, 5 minute-e duplicate na).
  Journal-e thumbnail, date/time, filter (Shob/Pending/Win/Loss),
  boro Win/Loss button, delete option. Screenshot sudhu phone-e.
- **Sentiment Meter live:** real candle body + close location +
  relative volume diye buyer/seller pressure % bar — Quotex tab
  ar Terminal tab-e, live data update hole meter update hoy.
  Data na thakle "data nai", fake 50% dekhano hoy na.
- **Mentor Mode step guide:** video-style Step 1-8 guide
  (Next/Back, progress bar), shesh step-e trade neyar age
  checklist tick; puran lesson list-o ache.
- **Theme polish:** light mode-e accent color dark kore contrast
  thik kora; bottom menu label ek line-e; floating card ager
  motoi chhoto (164dp).
- **Tournament Weekly Prize Card:** ei soptaher (Sombar-Robibar)
  nijer journal record — point, win/loss, streak, level, soptaho
  sesh hote koy din baki. Server nai bole onno player-er fake
  leaderboard/prize banano hoy ni — asol prize admin server
  ashle hobe.

### Server feature (ekhono nai, fake-o nai)
Admin Cloud Panel, Leaderboard, Signal History Website,
VIP/Paid Subscription — egular jonno account/server/taka lagbe.
Konta age hobe seta Zihad siddhanto nile porer update-e shuru
hobe.
