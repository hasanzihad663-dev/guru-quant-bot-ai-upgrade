# QA Checklist — GURU Quant Bot v9.9 (2027-01-01)

## v9.9 — Last-candle chasing + correlated overload + fade
- RecentFlip eki dike 0.55->0.18 (spike chase kom), ulta dike
  0.40 (CENTER/flip, sticking na). Chart body last candle
  40%->26%, Recent Momentum x2.0->x1.2 cap 26->18.
- Indicator group cap (trend18/osc16/mom-vol16/level6),
  v1.6/v1.9/v2.2 weight 20/5/5->12/4/4, exhaustion guard
  kora (EUR/USD strong SELL win 33.8%, Gold 38.3% comment
  verify). Sure cap 65, score45->63, 95->65 alada.
- WalkForward: train-only selection, validation OOS,
  min 360 candle/30 train/20 valid trade na hole tuning OFF.
  Backtest live-path (autoDecision+chart+flip+StrongFilter),
  HTF/DXY/ScreenChart limitation note.
- StrongFilter structured group tag, ScreenChart mtfAgree
  boolean, zero neutral. Stale data dampen/blocker kora,
  Market Reality reason (1m noise, break-even 55.6%).
- Fade/Mean-Reversion optional default OFF (Quotex tab,
  Demo Practice-er niche), settings+backup save. Evidence
  3/5+ hole ulta, na hole CENTER.
- In-app auto scan 15s (5s pre-close conflict sorano);
  floating 15s/no-scan-during-trade/7s/3s ager motoi.
- Kraken real backtest (6 pair 1m+5m, n=2885, step2):
  old dir 48.5% strong 47.8% (n=1313) take 48.2%;
  new dir 48.4% strong 49.0% (n=771) take-strong 49.2%
  (n=769), fade 52.0% (n=273) fade-CENTER 777.
  Shob-i 55.6% break-even-er niche — demo only, guarantee na.
- Build success, versionCode 90/v9.9 visible, cert v9.8 ek
  (install over, uninstall na), test 148/149 pass
  (1 known JSONObject stub). Drive size/md5 verify.
- Phone test pending: install, v9.9 dekha, Fade toggle
  OFF/ON, BUY/SELL/CENTER cycling, nao kom/beshi, journal.

# QA Checklist — GURU Quant Bot v9.7 (2027-01-01)

## v9.7 — Signal Center (BrainMax-moto, honest)
Quotex tab-e GOLDX card-er niche "📡 Signal Center (v9.7)":
1. Screenshot Analysis: gallery theke chart screenshot upload,
   OCR pair/time/OTC/payout, chart pixel analysis ->
   BUY/SELL/CENTER + Score + Sure (cap 65) + nao/nio na.
   Detected pair hole "Live data diye check" button.
2. Live Signal: current analysis direction/Score/Sure/nao-nio na
   + Live scan button.
3. News Signal: high-impact calendar, blocker hole nio na,
   porer news time, refresh button. Fake news na.
4. Signal History: journal Win/Loss/Pending + sesh 8 signal.
Future Signal nai — next-candle estimate lekha, guarantee na.
Card chhoto, 15s/7s/3s timing, design ager, robot nai.
- Install v9.6-er upore, uninstall na, PIN/journal/key thakbe.
  versionCode 88 / v9.7, cert 3ded7187…330c (v9.6 ek).
- QA: offline build success, unit test 144/145 pass (1 known
  android.jar JSONObject stub), Drive size verify 58476927.
- Phone test pending: gallery screenshot OCR/pair, Live scan,
  News refresh, History list, card size.

# QA Checklist — GURU Quant Bot v9.6 (2027-01-01)

## v9.6 — Nao kom ashe: karon + counter + Demo Practice + sabdhan
1. Card-e nio na hole ek line karon: "Nio na — Strong na /
   Sure kom / CENTER / Payout kom / Confirmation mile ni" +
   countdown. Card chhoto 140dp-i, design ager, robot nai.
2. "Aaj nao: X bar" counter card-e chhoto line-e, ek candle-e
   ekbar count, notun din reset, app bondho holeo thake.
3. Demo Practice Mode (Quotex tab, Strong Signal-er niche,
   default OFF): ON hole "DEMO PRACTICE · nao (demo)" demo-te
   beshi (Sure55+ score20+), hard blocker-e nao na. Real
   gate ager motoi kora, fake nao/win guarantee na.
4. Pair-e aaj loss 3+ ar win-er cheye beshi hole card-e
   "⚠ pair-e aaj loss X bar — sabdhan, pair bodlao".
- 15s/7s/3s timing, Sure cap 65% bodlay ni.
- Install v9.5-er upore, uninstall na, PIN/journal/key thakbe.
  versionCode 87 / v9.6, cert SHA-256 3ded7187…330c (v9.5 ek).
- QA: offline build success, unit test 143/144 pass (1 known
  android.jar JSONObject stub), Drive size verify 57222788.
- Phone test pending: karon line, counter barha, Demo
  Practice toggle, sabdhan note, card size.

# QA Checklist — GURU Quant Bot v9.3 (2026-12-31)

## Install
- v9.2-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v9.3-NOTUN.apk` (55MB, versionCode 84 / v9.3,
  minSdk 24), PIN/settings/journal/TwelveData key thakbe (cert
  SHA-256 v9.2-er sathe hubuhu ek: 3ded7187…330c, apksigner
  verify). Drive upload parent korbe.

## v9.3 — Signal-quality audit fix (evidence-based)
Journal evidence 2026-12-31 22:26: WIN93 LOSS78 (171 settled,
54.4%), Sure50-59 58%, Sure60-65 ~51%, Silver PUT Sure65
porpor loss, 1 minute-e 3ta NZD PUT Sure56 PENDING.
Kraken public real candle backtest (6 pair, 1m+5m, 1041
direction signal, step 5): direction 51.2%, take-gate
(Sure62+score35+confirmation) 52.8% (n=468), pair-pause
filter dile take 54.8% (n=345). Split half: take prothom
47.9% / ditiyo 57.8% — unstable, win guarantee na.

1. **Journal duplicate fix:** dedupe window expiry onujayi
   (15s-60s cap), ek candle-e ek pair-er ekta-i entry —
   direction/result jai hok. Porer candle-e notun entry.
2. **Pair Pause:** ek pair+direction-e porpor 2 loss hole
   15 minute oi pair-e "nio na" karon shoho (direction
   card-e dekhabe, take gate atke).
3. **Floating card blocker fix:** loss cooldown + daily
   target + pair pause ekhon floating card-eo pouchay
   (age combineVerdict-e hariye jeto, card "nao" bolto).
4. Sure% formula bodlano hoyni — cap 65-i, Sure confidence
   score, win probability na (journal-e Sure60-65 band
   ~51% win, tai Sure62+ holeo win guarantee na).
5. Purano design/feature/card (~140dp) ek-i, robot nai,
   Quotex auto-trade nai.

## Test
BUILD SUCCESSFUL (offline). Unit test 141/142 pass (1 fail
jana android.jar JSONObject stub, phone-e asol chole).
Notun test: pair pause 2-loss/ulta direction/16min sesh/
win thakle na; dedupe ek-candle/ulta direction/porer candle.

## Phone test baki (fixed bola jabe na)
1. v9.2-er upore install, journal/key thake kina, v9.3 label.
2. Ek minute-e bar bar scan — journal-e ekta-i entry kina.
3. Ek pair-e 2 loss-er por card-e Pair Pause "nio na" ashe kina.
4. Demo-te Sure62+ Score40+ diye notun journal hisab —
   win rate barbe kina sudhu phone demo proof-ei bojha jabe.

---

# QA Checklist — GURU Quant Bot v9.2 (2026-12-31)

## Install
- v9.1-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v9.2-NOTUN.apk` (55MB, versionCode 83 / v9.2,
  minSdk 24), PIN/settings/journal/TwelveData key thakbe (cert
  SHA-256 v9.1-er sathe hubuhu ek: 3ded7187…330c, apksigner
  verify). App-e upore "GURU Quant Bot · v9.2".
- Drive upload kora hoyni (parent korbe).

## v9.2 — Robot sorano, ager moto chhoto card + auto scan
User bolche robot soraw, agei thik chilo. Purano shob
feature/design thakbe, GOLDX tools app tab-e thakbe, Sure
cap 65, win guarantee na, Quotex auto trade na (Buy/Sell
manual).

1. **Robot button/toggle shob jayga theke sorano:** floating
   card-er 🤖 ON/OFF button nai, pill style-eo nai, app
   Quotex tab-er AI Auto Pilot (Robot) toggle nai, Engine
   tab-er Auto-Scan/Robot toggle nai (sekhane sudhu "Auto-
   Scan: sobsomoy ON" note). "Robot Check" naam bodle "Bot
   Check" (kaj ek-i). GOLDX Tools card thakbe (Money
   Management, Copy, Sync, session lock, Session Reset).
2. **Card ager chhoto size (~140dp), lomba na:** robot row
   sorano-te SCAN + 📸 ek row-tei, extra note/line jog
   hoyni. BUY/SELL boro + Score/Sure/time readable, cut na.
3. **Auto scan robot charai ager moto sobsomoy ON:** candle
   close-er 5s age auto scan, signal lock, journal auto
   pending + expiry seshe auto Win/Loss — kono toggle diye
   bondho hobe na. Purano version-e Robot OFF saved
   thakleo v9.2-te auto scan ON hobe (backup restore-eo).
4. **Session lock sudhu note, scan atkabe na:** max trade /
   loss / trailing / target lock holeo auto scan (manual+
   auto) choltei thakbe, trade neya na neya user-er
   siddhanto. Card-e sudhu ek line chhoto note, jemon
   "🔒 Lock (17/10)" — lomba reset instruction card-e nai
   (card lomba hoye jeto), reset app Quotex tab > GOLDX
   card > "Session Reset (lock kholo)"-tei thakbe. Lock
   notun hole ekbar chhoto toast, spam na.

## Full check v9.2
- BUILD SUCCESSFUL (offline local-maven, --no-daemon), aapt2
  verify versionCode 83/v9.2/minSdk 24, cert v9.1=v9.2
  (SHA-256 3ded7187…330c).
- Unit test 140/141 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub (Silver test),
  phone-e asol JSONObject chole. Notun test: 17 settled/max
  10-e card note hubuhu "🔒 Lock (17/10)", full reason-e
  auto scan cholche + Session Reset, "bondho" kotha nai,
  loss lock note "🔒 Lock (3/3)", money plan note-e trade
  bondho nai, auto scan default ON.
- Dead handler audit: TODO/FIXME 0, empty onClick 0.
  Robot button/toggle-er code-i sorano (makeRobotButton/
  toggleRobot/setAutoPilot/setAutoScan nai).
- Analysis check count ager motoi 116 (test print).
- ZIP-e keystore/build folder nai (check kora).

## Phone-e test baki
1. v9.1-er upore install, PIN/journal/TwelveData key thake
   kina, upore v9.2 lekha dekha jay kina.
2. Floating card kholo: 🤖 button nai kina, card ager moto
   chhoto kina (lomba na), Score/Sure/time cut hoy kina.
   Pill style-eo robot nai kina dekho.
3. Kichu chap na diye Quotex chart-e thako: candle close-er
   age nije nije scan + signal lock hoy kina, journal-e
   auto pending + expiry seshe auto Win/Loss hoy kina.
4. Max trade lock thaka obosthay (ba max chhoto kore) card-e
   sudhu ek line "🔒 Lock (x/y)" ashe kina, card lomba hoy
   kina, tobuo auto scan chole kina. Reset app GOLDX card
   theke kaj kore kina.
5. Ek chart-e BUY/SELL/CENTER ghore kina (ager test-o baki —
   fixed bola jabe na, phone-e confirm lagbe).

---

# QA Checklist — GURU Quant Bot v9.1 (2026-12-31)

## Install
- v9.0-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v9.1-NOTUN.apk` (55MB, versionCode 82 / v9.1,
  minSdk 24), PIN/settings/journal/TwelveData key thakbe (cert
  SHA-256 v9.0-er sathe hubuhu ek: 3ded7187…330c, apksigner
  verify). App-e upore "GURU Quant Bot · v9.1".
- Drive upload kora hoyni (parent korbe).

## v9.1 — Free data full use (purano feature delete na, card ek-i)
Floating card ~140dp ek-i, robot ON/OFF SCAN-er pashe, BUY/SELL/
CENTER + Score/Sure/time readable, Sure cap 65, win guarantee
na, Quotex auto-trade na (Buy/Sell manual), journal auto-add +
auto Win/Loss + v9.0 session lock fix shob ager motoi.

1. **TwelveData free Basic full use:** key thakle forex 8 pair,
   gold/silver/oil, crypto (exchange shob fail hole fallback),
   notun stock AAPL/MSFT/NVDA/TSLA candle TwelveData theke.
   Volume-o parse hoy. Cache (1m 20s, 5m 60s, boro tf beshi) +
   rate guard (nijer cap 7/min, 750/day; free limit 8/min,
   800/day) + 429 cooldown — quota sesh hole biquote/Alpha/
   Yahoo/exchange fallback, card-e asol source naam. Engine +
   Quotex tab-e status: key ache/nai, ajker usage estimate
   (app-er hisab), sesh success, fallback karon. US index
   (US30/NAS100/SPX500) TwelveData free-te nai (Grow+) — tai
   index-e call-i hoy na, Yahoo free data honest. Indicator
   server endpoint credit khay bole indicator candle theke
   local hisab (ager engine, credit bache). TwelveData free-te
   news/economic calendar nai — ager biquote calendar +
   ForexFactory news block-i thake.
2. **Onno free source check (2026-12-31 live probe):**
   - Add: Alpha Vantage optional nijer free key (25/day, nijer
     cap 20/day + cache) forex/stock candle fallback; Finnhub
     optional nijer free key stock quote + market news headline
     + keyword sentiment estimate (Engine > Free Data Check);
     Frankfurter keyless ECB daily EUR/USD reference; CoinGecko
     keyless BTC price cross-check (global dominance age thekei).
   - Reject: Stooq (JS bot-verify elo, app-e cholbe na),
     exchangerate.host (ekhon key lage), FMP/Tiingo/Polygon/
     FRED (key lage, TwelveData/Alpha/Finnhub diyei kaj hoy,
     bloat hobe bole add na). Fake/shared/leaked key na.
3. **Binance + Kraken public (key lage na), crypto scan-e:**
   Age chilo: Binance klines/ticker24hr/depth fallback/ping,
   futures funding + OI history, Kraken OHLC/Ticker/Time.
   Notun: Binance bookTicker imbalance+spread, aggTrades taker
   buy flow, avgPrice (5m) deviation, exchangeInfo symbol
   status, futures global long/short ratio + taker buy/sell
   ratio; Kraken Depth imbalance, Trades buy flow, Spread,
   AssetPairs pair status. Cache 60s, Kraken ~1.1s spacing
   guard, mot adjustment cap ±3 ek score-e, data na pele
   score 0 honest. Ei machine theke Binance futures 451
   (geo-block) — phone-e na eleo honest 0, spot/Kraken cholbe.
   Private/account endpoint na, auto-trade na.
4. **Stock pair notun:** Quotex tab Stock category-te AAPL/
   MSFT/NVDA/TSLA (TwelveData/Alpha/Yahoo real candle,
   TradingView NASDAQ symbol, chart OCR naam). Market bondho
   thakle candle purano — stale check honest note dibe.

## Full check v9.1
- BUILD SUCCESSFUL (offline local-maven, --no-daemon), aapt2
  verify versionCode 82/v9.1/minSdk 24, cert v9.0=v9.1
  (SHA-256 3ded7187…330c).
- Unit test 139/140 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub (Silver test),
  phone-e asol JSONObject chole. Notun test 5ta: TwelveData
  stock/crypto symbol + volume + 429, rate guard minute/day/
  cooldown + status line, Alpha/Finnhub/Frankfurter/CoinGecko
  parse, Binance/Kraken parser fixture, public pack combine
  cap ±3 + symmetric + data-na-hole 0.
- Live probe 2026-12-31: Frankfurter 200, CoinGecko 200,
  Binance spot bookTicker/aggTrades/avgPrice/exchangeInfo 200,
  Kraken Depth/Trades/Spread/AssetPairs 200, Binance futures
  long/short + taker 451 (geo), Stooq JS-verify, Alpha/Finnhub/
  FMP/Tiingo/Polygon/FRED key chara reject (key lage confirm).
- Dead handler audit: TODO/FIXME 0, empty onClick 0.
- Analysis check count ager 116 (test print) + Binance/Kraken
  public 8 reason crypto scan-e alada jog hoy.
- ZIP-e keystore/build folder nai (check kora).

## Phone-e test baki
1. v9.0-er upore install, PIN/journal/TwelveData key thake
   kina, upore v9.1 + Quotex tab-e TwelveData status line
   (key ache, ajker usage) dekha jay kina.
2. EUR/USD + Gold scan — card-e source "TwelveData Live"
   ashe kina, porpor scan-e cache-e credit bache kina
   (usage khub druto bare kina dekho).
3. Stock AAPL scan (US market time-e valo) — candle/signal
   ashe kina; market bondho thakle stale note honest kina.
4. BTC scan — Quotex tab reasons-e Binance Trade Flow /
   Kraken Order Book line ashe kina, card boro hoy kina,
   Score/Sure/time cut hoy kina.
5. Engine > Free Data Sources: Free Data Check chap dao —
   Frankfurter + CoinGecko line ashe kina. Alpha/Finnhub
   nijer free key thakle bosiye save + check (na thakleo
   app cholbe, jor na).
6. Robot ON/OFF, journal auto Win/Loss, ek chart-e BUY/SELL/
   CENTER ghora — ager test-o baki, fixed bola jabe na,
   phone-e confirm lagbe.

---

# QA Checklist — GURU Quant Bot v9.0 (2026-12-31)

## Install
- v8.9-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v9.0-NOTUN.apk` (56MB, versionCode 81 / v9.0,
  minSdk 24), PIN/settings/journal thakbe (cert SHA-256
  v8.9-er sathe hubuhu ek: 3ded7187…330c, apksigner verify).
- App-e version dekha jabe: upore "GURU Quant Bot · v9.0",
  Quotex tab-e "Quotex Mode · v9.0", GOLDX card-e v9.0.
- Drive upload kora hoyni (bola chilo na korte).

## v9.0 — Robot fix (purano feature delete na, Sure cap 65)
v8.9 check-e paoa 5 problem fix. Floating card width 140dp-i
boro na, BUY/SELL/Score/Sure/time size ager motoi, cut na.
Quotex-e auto trade click hobe NA — robot scan/signal lock/
alert/journal korbe, Buy/Sell chap nije dite hobe (card,
toast ar app note-e clear bola). Win guarantee na, fake na.

1. **Session lock pending diye atkabe na:** session/max-trade
   hisabe ekhon sudhu settled/confirmed (WIN/LOSS) gonona,
   auto journal PENDING gonona na. 10 pending thakleo max
   10/day lock hobe na, auto scan bondho hobe na. Money
   Management-er trade count-o settled, pending alada dekhay.
   **Trailing safe:** default OFF (notun install-e); purano
   phone-e saved ON thakleo kompokkhe 4 settled trade + peak
   kompokkhe 2 unit (amount hole gar stake-er 2x) chara
   trailing lock hobe na — 1 Win + 1 Loss-e robot atkabe na.
   Lock hole floating card-e karon + reset upay lekha thakbe
   (app Quotex tab > GOLDX card > "Session Reset (lock
   kholo)"), toast-eo ekbar karon asbe, spam na. Manual
   SCAN lock thakleo cholbe.
2. **Robot OFF = autoScan OFF (ek switch):** floating 🤖
   button, app-er AI Auto Pilot toggle ar Engine-er
   Auto-Scan toggle ek-i switch. OFF korle auto scan-o OFF,
   sudhu manual SCAN — toast/note ekhon sotti. Purano
   version-er saved autoScan ON thakleo Robot OFF thakle
   v9.0-te auto scan cholbe na (robot state-i asol, backup
   restore-eo ek-i niyom). Default dutai OFF.
3. **ON korlei scan, permission guide-e atkabe na:** floating
   card-e 🤖 ON korle sathe sathe scan — chart permission na
   thakle guide na khule live data diye scan hobe, karon
   toast-e clear ("chart candle pora hobe na, Allow Dao chap
   dao"). Manual SCAN/📸-te ager motoi Allow guide asbe.
   App toggle (Quotex tab/Engine) ON korleo sathe sathe
   ekbar analyze hobe; session lock thakle analyze na kore
   karon toast + banner-e dekhabe.
4. **Service na cholle chup na:** Robot ON kintu floating
   service na cholle app card-e holud status note + toast-e
   clear: Quotex-er upore card/auto scan hobe na, Engine/
   Overlay tab theke floating icon ON korte hobe, app khola
   thakle Quotex tab-e candle-close scan cholbe. Robot
   Check-eo floating service cholche kina alada line ache.
5. **Button hit area boro:** compact card-e SCAN full-width
   44dp row, niche 🤖 Robot + 📸 44dp row, pair ◀▶ 22dp
   theke 34dp, server line/collapse/Allow button-er chap
   jayga boro, pill style-eo button 46dp. Card width 140dp-i,
   Score/Sure/time cut hobe na.

## Full check v9.0
- BUILD SUCCESSFUL (offline local-maven, --no-daemon),
  aapt2 verify versionCode 81/v9.0/minSdk 24, cert
  v8.9=v9.0 (SHA-256 3ded7187…330c).
- Unit test 134/135 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub (Silver test),
  phone-e asol JSONObject chole. Notun/updated test: 10
  pending-e lock na, 9 settled+5 pending-e lock na, 10
  settled-e max lock + karon/reset line, 1W+1L trailing
  lock na, chhoto peak-e lock na, 3W+1L-e trailing lock,
  money plan pending diye max na, robot check service-off
  line, default Robot/autoScan/trailing OFF.
- Analysis check count ager motoi 116 (test-e print).
- ZIP-e keystore/build folder nai (check kora).

## Phone-e test baki
1. v8.9-er upore install, PIN/journal/settings thake kina,
   upore v9.0 lekha dekha jay kina. Robot OFF thaka obosthay
   Quotex-e candle close-e nije nije scan hoy kina dekho —
   howar kotha na (manual SCAN-ei scan).
2. Floating card-e 🤖 ON chap dao: chart permission na
   thakleo live scan shuru hoy kina, karon toast ashe kina,
   candle close-e auto scan + signal lock hoy kina.
   Buy/Sell nije chap dite hobe — auto trade hobe na.
3. App Quotex tab-e Robot toggle ON koro: sathe sathe
   analyze hoy kina. Floating service OFF rekhe ON kore
   holud service note + toast ashe kina dekho.
4. Journal-e onek pending thaka obosthay robot atkay kina
   dekho — pending diye lock howar kotha na. 1 Win + 1
   Loss-er por-o trailing lock howar kotha na.
5. Max settled trade chhoto (jemon 1) kore lock banner +
   floating card-e karon/reset lekha dekho, Session Reset-e
   khule kina.
6. Card-er SCAN/🤖/📸/◀▶ button chap dite subidha hoy kina,
   card boro lagche kina, Score/Sure/time cut hocche kina.
7. Ek chart-e BUY/SELL/CENTER ghore kina (ager test-o baki —
   fixed bola jabe na, phone-e confirm lagbe).

---

# QA Checklist — GURU Quant Bot v8.9 (2026-12-31)

## Install
- v8.8-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v8.9-NOTUN.apk` (55MB, versionCode 80 / v8.9,
  minSdk 24), PIN/settings/journal thakbe (cert SHA-256
  v8.8-er sathe hubuhu ek: 3ded7187…330c, apksigner verify).
- App-e version dekha jabe: upore "GURU Quant Bot · v8.9",
  Quotex tab-e "Quotex Mode · v8.9".

## v8.9 — GOLDX Tools + Floating Card Robot (ager icon/card ek-i)
Floating icon/card design-size ager motoi (~140dp, boro na).
Quotex tab-er upore notun card: "🤖 AI Auto Pilot / GOLDX
Tools · v8.9". Purano Daily Loss Lock / Daily Target Lock /
stake calculator / Signal Card Share reuse, duplicate na.
Sure cap 65, win guarantee na, fake kichu na.

1. **🤖 Robot toggle floating card-e:** SCAN button-er pashe
   chhoto "🤖 ON/OFF" button (pill style-eo ache), Score/Sure/
   time cut hobe na. App tab-er AI Auto Pilot switch-er sathe
   ek-i state, persist hoy. ON korle: candle close-er 5s age
   auto scan, BUY/SELL/CENTER signal lock, vibration/voice/
   notification alert, journal auto pending + expiry seshe
   auto Win/Loss (v8.7/v8.8 system). OFF korle ager manual
   SCAN. **Quotex-e auto trade click hobe NA** — official API
   nai, auto-click-e account ban risk; robot signal lock kore
   dibe, Buy/Sell chap nije dite hobe (card-e chhoto note +
   toast-e clear bola).
2. **👥 Copy Trading (real):** Signal Copy/Share button —
   pair/direction/expiry/Sure/Score/stake/time shoho text +
   GURU1 code. Copy Mode ON kore onno phone theke code/text
   paste korle same pair/expiry/OTC setting bosbe. Onno
   Quotex account-e auto copy hobe na, server/API lagbe.
3. **🔄 Signal Sync (local):** sesh signal time/pair/direction
   + journal pending status; journal + floating card +
   notification-e same signal. Settings code (GURU-SET1)
   copy/share + paste import (pair/expiry/threshold/risk/
   balance/max trade). Onno phone-e live sync-er jonno
   server lagbe, ekhon local.
4. **💰 AI Money Management:** balance, risk%/trade (default
   1%, slider 0.5-5%), suggested stake, max trade/day,
   anti-martingale (loss streak-e stake kome x0.75, win
   streak-e cap porjonto bare — base 2x / balance 5% cap).
   Martingale warning clear, martingale nai-i. Settings
   persist + backup-eo jay.
5. **🎯 R:R 1:3 Calculator:** binary-te R:R payout diye hoy
   (80% payout = 1:0.80, break-even win 55.6%, 1:3 binary-te
   sombhob na — clear bola), Sure estimate diye EV. Classic
   forex/crypto plan: current real price + risk distance
   (khali = price-er 0.1%) diye SL + TP1 1:1 / TP2 1:2 /
   TP3 1:3.
6. **🔒 Auto SL/TP + Profit Lock + Trailing (session):**
   aajker journal net/peak/Win-Loss/trade count live.
   Profit target (ager Daily Target Lock) ba daily loss
   SL (ager Daily Loss Lock limit) ba trailing giveback
   (default peak theke 30% namle) ba max trade sesh hole
   "🔒 TRADE BONDHO" banner + floating card-e lock note +
   auto scan bondho (manual SCAN cholbe). Stake set na
   thakle unit hisab (fake amount na). Session Reset button,
   porer din nijei reset. Per-signal trailing: pending
   trade-er entry theke best price track, ulta 0.10% ghure
   gele exit suggestion — auto exit na, nije chap.
7. **🩺 Robot Check:** server online count, journal pending/
   stale pending, floating + notification permission, sesh
   scan boyosh — OK/problem honest. Auto-fix: server ping,
   stale pending resolve try, purano scan hole re-scan
   (session lock thakle re-scan na). Robot nije feature add
   kore na, code fix kore na — card-e clear bola.

## Full check v8.9
- BUILD SUCCESSFUL (offline local-maven, --no-daemon),
  aapt2 verify versionCode 80/v8.9/minSdk 24, cert v8.8=v8.9
  (SHA-256 3ded7187…330c).
- Unit test 133/134 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub (Silver test),
  phone-e asol JSONObject chole. Gradle test executor-o
  ager env NPE-te fail, tai JUnitCore direct. Notun test
  7ta: money stake/anti-martingale cap/max trade, R:R
  break-even/EV/SL-TP plan, session profit target/trailing
  giveback/loss SL/max/reset/unit hisab, per-signal
  trailing, signal copy code+loose text parse, settings
  sync code parse, robot check + auto pilot wait.
- Analysis check count ager motoi 116 (test-e print).
- ZIP-e keystore/build folder nai (check kora).

## Phone-e test baki
1. v8.8-er upore install, PIN/journal/settings thake kina,
   upore v8.9 lekha dekha jay kina.
2. Floating card khulo — SCAN-er pashe 🤖 OFF button,
   Score/Sure/time cut hocche kina, card boro lagche kina.
   🤖 ON chap dao: toast note ashe kina, sathe sathe scan
   hoy kina, candle close-e nije nije abar scan + signal
   lock + journal pending + expiry seshe auto Win/Loss
   hoy kina. Buy/Sell nije chap dite hobe — auto trade
   hobe na, eta confirm koro.
3. Robot OFF kore manual SCAN ager moto chole kina.
4. Quotex tab-e GOLDX card: balance/risk bosiye suggested
   stake bodlay kina, max trade, anti-martingale note.
5. SIGNAL NAO diye Signal Copy -> onno jaygay paste; Copy
   Mode ON kore code paste -> pair/expiry boshe kina.
   Settings code copy/import test.
6. R:R line: payout 80% hole 55.6% break-even + SL/TP plan
   price onujayi ashe kina.
7. Daily target chhoto bosiye (ba max trade 1 kore) session
   lock banner + floating card lock note + auto scan bondho
   hoy kina; Session Reset-e khule kina.
8. Robot Check chap dao — server/pending/permission/scan
   line gula sotyi kina.
9. Ek chart-e BUY/SELL/CENTER ghore kina (ager test-o baki —
   fixed bola jabe na, phone-e confirm lagbe).

---

# QA Checklist — GURU Quant Bot v8.8 (2026-12-31)

## Install
- v8.7-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v8.8-NOTUN.apk` (55MB, versionCode 79 / v8.8,
  minSdk 24), PIN/settings/journal thakbe (cert SHA-256
  v8.7-er sathe hubuhu ek: 3ded7187…330c, apksigner verify).

## v8.8 — Auto Win/Loss (bot nijei result add + show korbe)
1. **Expiry seshe nijei mark:** PENDING journal entry-r expiry
   (5s/15s/30s/1m/2m/3m/5m/15m/30m/45m/1h) sesh hole bot
   external real price diye nijei Win/Loss mark kore journal-e
   add kore dibe — manual chap lagbe na. CALL: exit price
   entry-r upore = Win, niche = Loss; PUT ulta.
2. **Real exit price:** crypto selected server theke (fallback
   shoho) 1m sesh close; forex/gold/index TwelveData key thakle
   seta, na hole biquote.io/Yahoo 1m sesh close. Fake price na.
3. **Show hobe:** journal card-e "✅ Auto Win — entry X → exit Y"
   / "❌ Auto Loss — entry X → exit Y" line, floating card-e
   chhoto line "Sesh: ✅ Win SOL/USD" (card boro na, 140dp-i)
   + toast. Floating cholle expiry-r ~2 second porei check;
   app khulle / Quotex theke fire ele (ON_RESUME) due pending
   gulao nijei resolve hobe.
4. **Honest niyom:** exit price entry-r soman hole, entry price
   0 hole, asset na mille ba data fetch fail hole PENDING-i
   thakbe, fake Win/Loss bosbe na (backoff diye koyekbar try,
   pore app khulle abar try). Manual mark kora entry auto
   overwrite korbe na.
5. **OTC note + correction:** OTC entry-te "OTC price alada
   hote pare, vul hole manual Win/Loss chap daw" note thakbe,
   auto-mark kora entry-teo manual correction option ache
   (vul hole ulta-ta chap daw). Pending-e boro Win/Loss
   button ager motoi ache.
Purano feature delete na, Sure cap 65, win guarantee na.

## Full check v8.8
- BUILD SUCCESSFUL (offline local-maven), aapt2 verify
  versionCode 79/v8.8/minSdk 24, cert v8.7=v8.8.
- Unit test 126/127 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub (Silver test),
  phone-e asol JSONObject chole. Notun test 7ta: expiry parse
  (5s–1h), due check, CALL/PUT/BUY/SELL win-loss, soman
  price/price 0 = PENDING, asset label OTC match, auto line +
  OTC note + card line, manual correction.

## Phone-e test baki
1. v8.7-er upore install, PIN/journal thake kina.
2. Floating scan-e BUY/SELL (jemon SOL/USD OTC 1m) — expiry
   sesh howar por bot nijei Win/Loss mark kore toast +
   floating card-e "Sesh: ✅ Win / ❌ Loss" line show kore kina.
3. App-e fire eshe Journal-e "Auto Win/Loss — entry → exit"
   line ashe kina, count ALL/WIN/LOSS bare kina.
4. OTC-te vul mone hole manual correction chap diye ulta mark
   hoy kina; pending entry-te manual Win/Loss button kaj kore
   kina.
5. Internet bondho rekhe expiry sesh hole fake mark na hoye
   PENDING thake kina, internet ashle/app khulle mark hoy kina.
6. Ek chart-e BUY/SELL/CENTER ghore kina (ager test-o baki —
   fixed bola jabe na, phone-e confirm lagbe).

---

# QA Checklist — GURU Quant Bot v8.7 (2026-12-31)

## Install
- v8.6-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v8.7-NOTUN.apk` (55MB, versionCode 78 / v8.7,
  minSdk 24), PIN/settings/journal thakbe (cert SHA-256
  v8.6-er sathe hubuhu ek: 3ded7187…330c, apksigner verify).

## v8.7 — Journal fix (ALL 0 / Win-Loss mark hoi na)
1. **Karon:** scan signal journal-e dhukto sudhu "Auto
   Screenshot Journal" toggle ON thakle (default OFF), ar
   Sure 62-er niche BUY/SELL card dekhaleo vitore take-signal
   WAIT thakay entry hoto na. App-er bhitore scan-e auto-add
   chilo-i na, dedupe chilo 5 minute.
2. **Ekhon scan signal auto PENDING:** floating scan + app-er
   bhitore scan — card-e BUY/SELL (direction) elei, Sure
   62-er niche holeo, journal-e PENDING entry nijei add hobe.
   Kono toggle lagbe na. CENTER hole add hobe na (trade na).
3. **Demo-te jotogula trade shob add:** dedupe matro 3 second
   (ek-i scan double add atkate) — porpor trade/scan atke
   thakbe na, Win/Loss mark holeo porer-ta sathe sathe asbe.
4. **Win/Loss button clear:** screenshot-er Journal Filter
   card-ei PENDING entry-r niche boro ✅ Win / ❌ Loss button,
   niche Trade Journal card-eo boro button. Mark korle store
   theke fresh load kore save — purano list notun entry
   muchbe na, mark save hobei.
5. **App-e fire elei dekhabe:** Quotex theke app-e ashle
   (ON_RESUME) journal reload — notun pending sathe sathe.
Purano feature delete na, Sure cap 65, win guarantee na.

## Full check v8.7
- BUILD SUCCESSFUL (offline local-maven), aapt2 verify
  versionCode 78/v8.7/minSdk 24, cert v8.6=v8.7.
- Unit test 119/120 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub (Silver test),
  phone-e asol JSONObject chole. Notun test: shob demo trade
  auto add (3s dedupe, mark-er por notun entry, CENTER na).

## Phone-e test baki
1. v8.6-er upore install, PIN/journal thake kina.
2. Floating scan-e BUY/SELL ele (Sure 62-er niche holeo)
   app-e fire eshe Journal-e PENDING entry ashe kina.
3. Journal Filter card-e ✅ Win / ❌ Loss chap dile count
   ALL/WIN/LOSS bare kina, app bondho kore khulleo thake kina.
4. Porpor 2-3ta demo trade scan kore dekho shob entry ashe kina.
5. Ek chart-e BUY/SELL/CENTER ghore kina (ager test-o baki —
   fixed bola jabe na, phone-e confirm lagbe).

---

# QA Checklist — GURU Quant Bot v8.6 (2026-12-31)

## Install
- v8.5-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v8.6-NOTUN.apk` (55MB, versionCode 77 / v8.6,
  minSdk 24), PIN/settings/journal thakbe (cert SHA-256
  v8.5-er sathe hubuhu ek: 3ded7187…330c, apksigner verify).

## v8.6 — Full check-e pawa 7ta problem fix
1. **Signal Lock pre-close bug fix**: current candle-e lock
   thakle close-er 5 second ager (pre-close) scan-er notun
   signal fele deya hoto, porer candle-e lock-i hoto na.
   Ekhon pre-close signal porer candle-er lock hisebe save
   hoy; oi candle-er lock age theke thakle flip hoy na,
   pre-close WAIT ele current lock hariye jay na.
2. **Card Allow button lekha cut fix**: button ekhon chhoto
   "📷 Allow Dao" + auto-size — 140dp card-e purota dekha
   jabe, kata porbe na. Sob action pill-ei auto-size.
3. **Gol icon ring timer fix**: ring countdown ekhon expiry
   second diye (5s/15s/30s/2m/3m-eo thik) — age candle
   timeframe (1m) diye hoto bole vul dekhaito.
4. **Projection callback race fix**: purano MediaProjection-er
   onStop deri kore ele notun projection chhere dibe na
   (identity check) — permission hothat sesh dekhabe na.
5. **Icon off-er por Allow guide fix**: delayed runnable,
   3-fail path ar guide kholar jaygay serviceStopping check —
   icon off korle Allow guide nije nije khulbe na.
6. **Card source label fix**: je source asole data diyeche
   card-e sei naam-i dekhabe — TwelveData Live / biquote.io
   Live / Yahoo Finance Live / exchange naam. Age biquote/
   TwelveData data eleo "Yahoo Finance Live" dekhaito.
   Scan-er age forex/gold-e "Biquote/Yahoo Live", index-e
   "Yahoo Finance Live" (honest generic).
7. **Chhoto scale-e CENTER text fix**: BUY/SELL/CENTER 27sp
   auto-size (16–27sp) — card chhoto hole lekha auto chhoto
   hoye purota thakbe, cut hobe na. Error card-eo same.
Purano feature delete na, Sure cap 65, win guarantee na.

## Full check v8.6
- BUILD SUCCESSFUL (offline local-maven), aapt2 verify
  versionCode 77/v8.6/minSdk 24, cert v8.5=v8.6.
- Unit test 118/119 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub (Silver test),
  phone-e asol JSONObject chole. Notun test 4ta: pre-close
  lock porer candle-e (flip na, WAIT-e current lock thake),
  asol source label (TwelveData/biquote/Yahoo/exchange),
  ring timer expiry second, icon off-e auto Allow na.

## Phone-e test baki
1. v8.5-er upore install, PIN/journal thake kina.
2. 1m candle-e scan — close-er 5 second age porer candle-er
   lock signal ashe kina, candle bodlale lock thake kina.
3. Card-e "📷 Allow Dao" purota dekha jay kina; chhoto
   scale-e CENTER cut hoy kina.
4. 30s / 2m / 3m expiry-te gol icon ring countdown thik
   second dekhay kina.
5. Forex/gold scan-e card-e asol source naam (TwelveData/
   biquote.io/Yahoo) ashe kina.
6. Icon off kore dekho — Allow guide nije khule kina
   (khulbe na). Permission diye abar scan — hothat
   "permission sesh" bole kina.
7. Ek chart-e BUY/SELL/CENTER ghore kina (ager test-o baki —
   fixed bola jabe na, phone-e confirm lagbe).

---

# QA Checklist — GURU Quant Bot v8.5 (2026-12-31)

## Install
- v8.4-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v8.5-NOTUN.apk` (55MB, versionCode 76 / v8.5,
  minSdk 24), PIN/settings/journal thakbe (cert SHA-256
  v8.4-er sathe hubuhu ek: 3ded7187…330c, apksigner verify).

## v8.5 — Chart permission dhore rakha + card Allow + icon off
1. Screenshot 2026-12-31: card-e "Chart permission sesh" bar bar
   asto. Karon: ekbar frame na elei permission chere dito.
2. Ekhon frame miss hole abar chesta, 3 bar por por fail na hole
   permission chharbe na. Frame 400ms por por taja rakhe
   (memory-tei, save/upload na) — VirtualDisplay active thake,
   chart-e duklei auto connect/scan.
3. Permission sotti sesh hole auto abar Allow chaibe
   (minute-e ekbar-er beshi na, live-only chaile chaibe na).
   Android-er niyome "Start now" chap user-kei dite hobe.
4. Card-e clear boro button: "📷 Allow Dao — Chart Connect" —
   card thekei Allow dewa jabe, app khujte hobe na.
5. Icon off (drag ✕ / Bondho Koro) korle chart permission +
   scan shob off, auto Allow chaibe na.
Purano feature delete na, Sure cap 65, win guarantee na.

## Full check v8.5
- BUILD SUCCESSFUL (offline local-maven), aapt2 verify
  versionCode 76/v8.5/minSdk 24, cert v8.4=v8.5.
- Unit test 114/115 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub (Silver test),
  phone-e asol JSONObject chole. Notun test: permission policy
  (1-2 fail-e chharbe na, 3 fail-e chharbe, auto Allow throttle,
  live-only hole chaibe na, frame throttle).

## Phone-e test baki
1. v8.4-er upore install, PIN/journal thake kina.
2. Card-e Allow Dao button chap diye Start now — chart connect
   hoye auto scan hoy kina.
3. Quotex chart-e kichukhon rekhe scan — permission bar bar
   sesh bole kina.
4. Icon off kore dekho — permission/scan off hoy kina, Allow
   chaay kina (chaibe na).
5. Ek chart-e BUY/SELL/CENTER ghore kina (ager test-o baki).

---

# QA Checklist — GURU Quant Bot v8.4 (2026-12-31)

## Install
- v8.3-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v8.4-NOTUN.apk` (56MB, versionCode 75 / v8.4,
  minSdk 24), PIN/settings/journal thakbe (cert SHA-256
  v8.3-er sathe hubuhu ek: 3ded7187…330c, apksigner verify).

## v8.4 — Timer hh:mm:ss fix + card-e time clear
1. Zihad screenshot 2026-12-31: Gold OTC Timer field 00:02:00
   (2 minute), card-e 15m · 673s aschilo. Karon OCR text-e
   "Timer" label ar value pasapasi chilo na (majhe Investment
   ityadi lekha), purano parse miss kore ager 15m dekhaito.
2. Ekhon Timer label-er kache (80 char) value priority,
   hh:mm:ss age: 00:01:00=1m, 00:02:00=2m, 00:03:00=3m,
   00:05:00=5m, 00:00:30=30s. Picker 01:00=1m. Label OCR-e
   miss holeo screen-er hh:mm:ss expiry value theke dhore.
   Countdown 00:03:47 / axis time expiry bole dhora hoy na.
   OCR space (00 : 02 : 00) ar O/0 vul-o cholbe.
3. Card boro na (140dp-i): time line ekhon clear —
   "2m · ⏱ 1:47 baki · close-e nao" (673s na), 11sp bold
   auto-fit, cut hobe na. Score/Sure 14sp ager motoi.
Purano feature delete na, Sure cap 65, win guarantee na.

## Full check v8.4
- BUILD SUCCESSFUL (offline local-maven), aapt2 verify
  versionCode 75/v8.4/minSdk 24, cert v8.3=v8.4.
- Unit test 113/114 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub (Silver test),
  phone-e asol JSONObject chole. Notun test: Timer hh:mm:ss
  screenshot case, picker 01:00, label chara value, countdown
  m:ss format.
- Gradle test task-e resultProcessor NPE (environment), tai
  JUnitCore direct chalano hoice.

## Phone-e test baki
1. v8.3-er upore install, PIN/journal thake kina.
2. Gold OTC Timer 00:02:00 diye scan — card-e 2m + ⏱ countdown
   clear ashe kina, Score/Sure cut hoy kina.
3. Timer 00:01:00 / picker 01:00 — card-e 1m ashe kina.
4. Ek chart-e BUY/SELL/CENTER ghore kina (ager test-o baki —
   fixed bola jabe na, phone-e confirm lagbe).

---

# QA Checklist — GURU Quant Bot v8.3 (2026-12-30)

## Install
- v8.2-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v8.3-NOTUN.apk` (56MB, versionCode 74 / v8.3,
  minSdk 24), PIN/settings/journal thakbe (cert SHA-256
  v8.2-er sathe hubuhu ek: 3ded7187…330c, apksigner verify).

## v8.3 — Pattern Library 40 + Strong item + biquote + TwelveData
1. **40 candlestick pattern** real formula diye (bullish 20 +
   bearish 20). Ager 6ta shoho, duplicate na. Trade course +
   public pattern list research theke aro 20ta (Kicker,
   Abandoned Baby, Three Inside/Outside, Belt Hold, Breakaway,
   Ladder, Matching, Rising/Falling Three Methods, Tasuki Gap).
   Pic copy na. Score capped ±18, Quotex tab-e pattern naam +
   BUY/SELL dike, card chhoto-i thakbe.
2. **Journal learning weight**: pair + somoy + expiry (notun)
   win/loss theke score adjust max ±6, data kom hole na.
3. **Pair onujayi setting**: Gold/Silver/Index threshold +2,
   Crypto +1, Forex normal.
4. **News time block**: high-impact news-er 30 min age theke
   15 min por trade block (ForexFactory + biquote calendar).
5. **Payout 80%+ na hole nio na** note, min payout 80.
6. **biquote.io free server** (key lage na): forex/gold/silver
   OHLC live test 2026-12-30 HTTP 200, Yahoo fallback.
7. **TwelveData key field** setting-e: masked, encrypted save,
   test button. Key thakle TwelveData live, na thakle free
   server. Key log-e jay na.
Purano feature delete na, Sure cap 65, win guarantee na.

## Full check v8.3
- BUILD SUCCESSFUL (offline local-maven), aapt2 verify
  versionCode 74/v8.3/minSdk 24, cert v8.2=v8.3.
- Unit test 111/112 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub (Silver test),
  phone-e asol JSONObject chole.
- Pattern replay (synthetic 600 candle): bull pattern 185,
  bear 175, pattern-only next-candle win 179/360 (49.7%) —
  pattern ekai jothesto na, baki analysis-er sathe kaj kore.
- biquote live: EURUSD/XAUUSD/XAGUSD OHLC + calendar HTTP 200
  (2026-12-30). TwelveData key chara test hoy nai — Zihad
  nijer key bosiye Test button-e dekhbe.

## Honest audit score: 100-te 84 (phone test chara)
- Signal 15/20, Timer 13/15, Card 12/15, Server 14/15
  (biquote+TwelveData jog), Feature 14/15, Speed 16/20.
- Phone test pass na hole 88-90 bola jabe na.

## Phone-e test baki
1. v8.2-er upore install, PIN/journal thake kina.
2. Quotex tab-e pattern naam ashe kina, card chhoto kina.
3. Setting-e TwelveData key bosiye Test — kaj kore kina.
4. Silver/Gold scan biquote data diye ashe kina.
5. Ek chart-e BUY/SELL/CENTER ghore kina (ager test-o baki).

# QA Checklist — GURU Quant Bot v8.2 (2026-12-30)

## Install
- v8.1-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v8.2-NOTUN.apk` (55MB, versionCode 73 / v8.2,
  minSdk 24), PIN/settings/journal thakbe (cert SHA-256
  v8.1-er sathe hubuhu ek: 3ded7187…330c, apksigner verify).

## v8.2 — Auto-scan candle onujayi (10s/15s por por na)
Zihad: "Scan proti 10s-e kore kno" — majhe bar bar scan-e
confusion. Fix:
1. 15 second slot auto-scan bondho. Signal Lock ON thakle
   shudhu candle close-er 5s age prepare scan, 3s age card-e
   lock "ekhon nao", majh candle-e scan na.
2. Timeframe onujayi: 5s hole proti candle, 1m hole proti
   minute, 3m hole proti 3 minute-e ekbar scan.
3. Prepare miss hole notun candle-er prothom 3s-e ekbar
   catch-up. Overlay shurute ekbar scan, manual SCAN chap
   dile tokhoni scan. Card countdown thakbe.
4. Lekha thik: "Auto-Scan (Candle Onujayi)", privacy/tip
   lekha-teo candle close-er age scan.
Purano feature delete na, Sure cap 65, win guarantee na.

## Full Audit v8.2 (shob check)
- BUILD SUCCESSFUL (offline local-maven), aapt2 verify
  versionCode 73/v8.2/minSdk 24, cert v8.1=v8.2.
- Unit test 108/109 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub (Silver test),
  phone-e asol JSONObject chole. Notun test
  v82AutoScanCandleOnujayi: 1m majhe scan na, close-5s-e
  ekbar, dubar na; 3m/30s/5s thik; catch-up ekbar.
- BUY/SELL/CENTER: direction/lock test pass (lock majhe
  bodlay na, notun candle-e notun). Ager replay audit-e
  BUY/SELL/CENTER tintai ashe, ek dike atke na — kintu
  phone-e ek chart-e ghora ekhono Zihad confirm kore nai.
- Timer: 00:03=3m, 00:05=5m, 00:00:30=30s test pass.
- Card: compact 150dp, BUY/SELL 27sp boro, Score/Sure
  pora jay emon size, error card chhoto. Phone-e kata
  pore kina test baki.
- Admin code (AccessCode + PIN screen), journal, support
  link https://t.me/Hihddbhajjanl99 code-e ache.
- Server: 27 live server list; spot-check Yahoo/OKX/
  Binance public/Kraken HTTP 200 (2026-12-30). Quotex-er
  API nai — bahirer live data + chart scan, OTC alada
  hote pare.
- Dead button audit: empty onClick/TODO/FIXME nai.
  Fake/mock/dummy grep clean. Mot analysis check 116.

## Score /100 (honest, fake 100 na)
- Signal (BUY/SELL/CENTER + lock): 15/20 — logic test
  pass, kintu win-rate backtest-e 45-51%, break-even-er
  niche; phone-e direction ghora confirm baki.
- Timer/timeframe: 13/15 — parse test pass, phone OCR
  test baki (3m/5m/30s screenshot).
- Card/UI: 12/15 — chhoto, boro BUY/SELL, countdown;
  phone-e readable kina confirm baki.
- Server/data: 13/15 — 27 server, spot-check 200;
  Quotex OTC data mile na, majhe majhe data fail hoy.
- Feature: 14/15 — purano shob ache, admin/journal/
  support ache; kichu feature phone-e test hoyni.
- Speed/battery: 16/20 — ekhon candle-e ekbar scan,
  battery/data kom; scan-e koyek second lage.
- **Mot: 83/100** — phone test pass hole barbe, ekhon
  phone test baki bole 100 bola jabe na.

## Phone-e Test Baki v8.2
1. 1m chart-e 2-3 minute dekha — scan shudhu candle
   close-er age hoy kina, majhe 10s por por na.
2. Timer 3m/5m/30s — card-e thik time ashe kina.
3. Ek chart-e BUY/SELL/CENTER ghore kina, card kata
   pore kina, Grade A alert, journal Win/Loss.

---

# QA Checklist — GURU Quant Bot v8.1 (2026-12-30)

## Install
- v8.0-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v8.1-NOTUN.apk` (versionCode 72 / v8.1,
  minSdk 24), PIN/settings/journal thakbe (cert SHA-256
  v8.0-er sathe hubuhu ek: 3ded7187…330c, apksigner verify).

## v8.1 — Timer minute/second ulta parse fix
Screenshot: Quotex USD/JPY OTC, Timer picker 03:00 selected,
Timer field 00:03, kintu card-e 15m + "timeframe pora jayni".
Aro: 5 minute dile 5s aschilo.
1. Timer field hh:mm — 00:03=3m, 00:05=5m, 00:30=30m.
2. hh:mm:ss — 00:00:05=5s, 00:00:15=15s, 00:00:30=30s.
3. Picker mm:ss — 03:00=3m, 05:00=5m, 15:00=15m.
4. Notun expiry M3/M30/M45/H1 (age M3 chilo na bole detect
   fail kore ager 15m dekhaito). Expiry chip-eo asbe.
5. Timer lekha thakle etai priority — screen-e 15m lekha
   ba ager setting thakleo Timer-er time-i bosbe.
6. Bare countdown (00:17) expiry na. Card-e timeframe
   thik dekhabe, note chhoto "✅ Screen pair milche · 3m".
Jeita dibe oitai ashte hobe — minute dile minute, second
dile second. Sure cap 65, win guarantee na, purano
feature delete na.

## Full Check v8.1
- BUILD SUCCESSFUL (offline local-maven), aapt2 verify
  versionCode 72/v8.1/minSdk 24.
- Unit test 107/108 pass (JUnitCore direct) — 1 fail jana
  environment: android.jar JSONObject stub, phone-e asol
  JSONObject chole. Notun test v81TimerMinuteSecondUltaNa:
  00:03=3m, 03:00=3m, 00:05=5m, 05:00=5m, 00:00:05=5s,
  00:00:30=30s, Timer priority, AutoSwitch 15m->3m.
- Cert v8.0 = v8.1, ZIP-e keystore/build folder nai.

## Phone-e Test Baki v8.1
1. Timer 3 minute diye USD/JPY scan — card-e 3m ashe kina.
2. Timer 5 minute — 5m ashe kina, 5s na.
3. Timer 30 second — 30s ashe kina.

---
# QA Checklist — GURU Quant Bot v8.0 (2026-12-30)

## Install
- v7.9-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v8.0-NOTUN.apk` (versionCode 71 / v8.0,
  minSdk 24), PIN/settings/journal thakbe (cert SHA-256
  v7.9-er sathe hubuhu ek: 3ded7187…330c, apksigner verify).

## v8.0 — Silver screenshot fix + Signal Lock + Timeframe
Screenshot: Quotex demo Silver 20% payout, boro card-e
"Scan kora gelo na (Yahoo timestamp nai)" lomba lekha.
1. Yahoo fallback: query1/query2 host, alternate symbol
   SI=F<->XAGUSD=X / GC=F<->XAUUSD=X, coarser interval,
   timestamp na thakle meta regularMarketTime theke time
   (fake fresh na, meta-o na thakle fail).
2. Error card chhoto 140dp: CENTER + Score — + Sure —% +
   "Data nai · Abar Scan" + Abar Scan/Gol Icon button.
   Lomba karon card-e na.
3. Payout OCR: bonus line bad diye sesher %; payout <50%
   hole entry line "Payout X% kom · nio na".
4. Signal Lock default ON (Quotex tab toggle): close-er
   5s age prepare scan, card-e 5-4-3-2-1 countdown,
   close-er 3s age lock boro BUY/SELL + "ekhon nao",
   majh candle-e direction/entry bodlabe na, notun
   candle-e notun signal.
5. Timeframe 5s/15s/30s/1m/2m/5m/15m option + screen OCR
   Timer detect (Timer 00:05/00:15/00:30/01:00...), bot
   timeframe auto set, candle close align oi timeframe-e,
   card entry line-e timeframe+countdown. Detect na hole
   ager setting + honest note. 5s/15s candle data source
   nai — 1m data + chart scan estimate, honest note.
Flow: live chart scan -> pair+timeframe+payout detect ->
server connect (sticky, fail hole fallback) -> 5s age
prepare scan -> 3s age lock BUY (upor) / SELL (niche) /
CENTER (majhe) -> notun candle-e trade, majhe bodlabe na.
Purano design/feature delete na, Sure cap 65, guarantee na.

## Full Check (2026-12-30)
- BUILD SUCCESSFUL (offline local-maven), v71/v8.0, minSdk 24
- Unit test 106/107 pass (JUnitCore direct); 1 fail env:
  android.jar JSONObject stub (v80SilverFallbackPayout
  parse ongsho) — phone-e asol JSONObject chole.
  Notun test: v80SilverFallbackPayout, v80SignalLock,
  v80TimeframeDetect, v80PreCloseCountdown.
- Cert v7.9 = v8.0, aapt2 badging verify, ZIP-e
  keystore/build nai, dead button/TODO grep notun code-e clean.

## Phone-e Test Baki
1. Silver chart scan — data ashe kina, card chhoto kina,
   payout 20% hole "nio na" ashe kina
2. Timer 00:30 screen-e bot 30s set kore kina, card-e
   "30s ·" + countdown, 5-4-3-2-1, 3s age lock BUY/SELL
3. Ek candle majhe signal bodlay kina (bodlanor kotha na)

---


## Install
- v7.8-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v7.9-NOTUN.apk` (versionCode 70 / v7.9,
  minSdk 24), PIN/settings/journal thakbe (cert apksigner
  diye v7.8-er sathe miliye verify).

## v7.9 — Strong Filter + Grade/Alert/Cooldown/Heatmap/Target
Purano design/feature/card (BUY/SELL/CENTER+Score+Sure%+
entry time) unchanged, kichu delete na. Sure cap 65,
90%/100% win guarantee na, fake na.

1. Strong Signal Mode (default ON, Quotex tab toggle):
   "Ekhon nao" shudhu Sure>=threshold + |score|>=35 +
   confirmation 3+ group ar 60%+ mile + conflict/news/
   flat/stale blocker na thakle. Na hole direction
   dekhabe, entry line "Strong na · Grade · nio na",
   Quotex tab-e karon shoho.
2. Weak/conflicting: indicator vs chart ulta hole score
   0.6x dampen + take block karon shoho.
3. Signal Grade A/B/C (Sure+score+confirmation theke) —
   Quotex tab + entry line-e.
4. Strong Alert: shudhu A grade-e vibration/voice
   (toggle on thakle), 5 minute dedupe.
5. Loss Cooldown (toggle): journal porpor 3 loss hole
   30 minute "nio na" karon.
6. Pair Heatmap card: best-pair scan result score rong
   diye, tap korle pair change + scan.
7. Daily Target Lock (toggle + target amount setting):
   aajker journal net target-e pouchale lock note.

## Backtest / Demo Simulation (2026-12-30, real candle)
Binance public-data 1m, BTC/ETH/SOL/XRP, proti pair 999
candle, 3192 window, next-candle settle, stake 100
payout 80%. Quotex demo login na, external data —
OTC result alada hote pare.
- Ager filter: take 1456, win 663 (45.5%)
- Strong filter: take 1364, win 626 (45.9%)
  Signal komeche, win samanno bereche — boro labh na,
  sotti hisab. Break-even 55.6% ekhono par hoyni.
- Grade A: 1035 take, 45.2% win. Grade B: 329, 48.0%.
  (Ek diner sample, B A-er cheye beshi — guarantee na)
- BUY 642 take 45.6%, SELL 722 take 46.1%
- Direction: BUY 1407 / SELL 1415 / CENTER 370,
  transition 1451 (BUY->CENTER 153, CENTER->SELL 155,
  SELL->CENTER 156, CENTER->BUY 154, direct flip 833)
- Uptrend-e BUY 66.2%, downtrend-e SELL 62.0%,
  flat-e CENTER 11.2%
- Synthetic reversal: strong BUY + lal candle flip
  -20 score 33 BUY, -40 score 8 BUY, -70 score -8 SELL;
  mirror-eo ek-i.

## Full Check (2026-12-30)
- BUILD SUCCESSFUL, versionCode 70 / v7.9, minSdk 24
- Unit test 103/103 pass (JUnitCore direct), notun
  v79StrongFilter + v79Extras test shoho
- Dead button audit: empty onClick/onCheckedChange nai,
  TODO/FIXME nai, fake/mock grep clean (shudhu honest
  "fake na" lekha), support link t.me/Hihddbhajjanl99 ache
- Market Intel endpoint live ping: OKX books/long-short/
  trades, Deribit options, CoinGecko global — 200 OK
- Permission flow code check: overlay canDrawOverlays,
  MediaProjection capture intent + callback, manifest
  permission thik ache
- Bug fix ei version-e: confirmation neutral group
  biruddhe count hoto (clear trend-eo block) — thik;
  threshold default 70 chilo analyzer-e, user default
  62-r sathe milano hoice

## Phone chara test hobe na (baki)
1. Install over v7.8, PIN/settings/journal thake kina
2. Floating card Quotex chart-er upore, permission Allow
   flow, SCAN/screenshot scan, card size/Score/Sure pora
3. Ek chart-e BUY/SELL/CENTER ghore kina, A grade alert
   vibration/voice, heatmap tap pair change
4. Server live status tar network-e, journal Win/Loss
   mark, admin code onno phone-e, support link khole kina

---
# QA Checklist — GURU Quant Bot v7.8 (2026-12-30)

## Install
- v7.7-er uporei install hobe, uninstall lagbe na —
  `GURU-Quant-Bot-v7.8-NOTUN.apk` (56MB, versionCode 69 / v7.8, minSdk 24),
  PIN/settings/journal thakbe (cert SHA-256 v7.7-er sathe hubuhu ek:
  3ded7187…330c, apksigner diye verify kora).

## v7.8 — Market Intel, mot notun 54ta analysis check (purano delete na)
Quotex tab-e Brain Tools 40-er niche "🌐 Market Intel (v7.8)" card,
upore "Mot analysis check: Xta" — asol reasons list theke guna
(test-e 116ta). Floating card unchanged: shudhu
BUY/SELL/CENTER + Score + Sure% + entry time.

1-6: Asol Order Book (OKX, fallback Binance public-data),
Long/Short Ratio (OKX), Whale Trade (OKX recent), Liquidation
(OKX asol filled, fake map na), Pair Correlation (BTC/ETH/SOL
real candle), Volatility Regime (ATR percentile).
7-14: Taker Buy/Sell (OKX), CVD (taker delta), BTC Dominance
(CoinGecko/Coinpaprika), Market Breadth (OKX top coin),
Futures Basis (OKX swap-spot), Options Put/Call (Deribit
BTC/ETH), News Sentiment (Cointelegraph RSS keyword estimate),
Altseason Meter (estimate label shoho).
15-24: Volume Profile POC, Anchored VWAP, Delta Divergence,
Absorption, Max Pain (Deribit BTC/ETH), IV Rank (Deribit),
Stablecoin Dominance (CoinGecko), Risk On/Off (SPX/gold/DXY
Yahoo estimate), Seasonality (journal), Auto Weight Tuning
(journal, cap shoho).
25-54: Wyckoff, Stop Hunt, Premium/Discount, Opening Range,
Gap Fill, Gamma/Skew (Deribit estimate), ETF Flow (public free
source nai — honest nai, fake na), Social Sentiment
(HackerNews estimate), Footprint (proxy estimate), Iceberg
(estimate), Breaker Block, Mitigation Block, Inducement,
Equilibrium, OTE Zone, Auction Theory, TPO Profile,
Initial Balance, Spoofing Detect (estimate), Exchange Netflow
(public free source nai — honest nai, fake na),
Order Flow Imbalance, Trade Size Filter, Spread Check,
Depth Slope, Funding Divergence, OI Divergence,
Basis Divergence, Volatility Squeeze, Trend Exhaustion,
Mean Reversion.

Data na pele score 0 + honest note, fake number na.
Forex/gold-e crypto-only jinish honest nai, score 0.
Mot intel adjustment cap ±6, direction atke na.
Direction BUY/SELL/CENTER ar Sure% cap 65 ager motoi —
kono signal-i 100% sure/win guarantee na.
Quotex-er official API nai — external market data,
OTC price alada hote pare.

## Full Check (2026-12-30)
- BUILD SUCCESSFUL (offline, local-maven init script),
  versionCode 69 / v7.8, minSdk 24 (aapt2 verify)
- Unit test 101/101 pass (JUnitCore direct) — notun test
  v78MarketIntel, MOT_ANALYSIS_CHECK=116 (target 94+)
- Live endpoint test 21/21 HTTP 200: OKX books/long-short/
  trades/liquidation/candles/taker/tickers/spot+swap ticker/
  funding/OI history, Binance public-data depth, CoinGecko,
  Coinpaprika, Deribit options/IV, Cointelegraph RSS,
  HackerNews, Yahoo SPX/gold/DXY
- ETF Flow (Farside 403) ar Exchange Netflow (key lage) —
  honest nai, fake na. Binance main 451 / Bybit 403 geo-block
  bole primary na, OKX primary.
- Dead button audit: empty onClick nai; fake/TODO/mock grep
  notun file-e clean; guarantee claim nai (shudhu "guarantee na")
- Cert v7.7 = v7.8 (apksigner verify)
- ZIP verify 208 file (keystore/build folder nai;
  SecureKeyStore.kt source file ache, seta code)
- Purano feature regression: ager 100 test shoho shob pass,
  floating card/design change hoyni

## Phone-e test baki
1. Quotex tab-e BTC scan kore Market Intel card + "Mot analysis
   check" count dekha jay kina — screenshot dio
2. EUR/USD scan-e crypto-only line-e honest nai ashe kina
3. Ek chart-e BUY/SELL/CENTER ager moto ghore kina, scan slow kina
