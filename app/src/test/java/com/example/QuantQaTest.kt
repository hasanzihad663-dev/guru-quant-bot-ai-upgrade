package com.example

import com.example.data.AccessCode
import com.example.data.AccessCodeResult
import com.example.data.AccessExpiry
import com.example.data.Candle
import com.example.data.ChartPixelAnalyzer
import com.example.data.ChartStructureAnalyzer
import com.example.data.Indicators
import com.example.data.QuantConfig
import com.example.data.QuotexAnalyzer
import com.example.data.QuotexAsset
import com.example.data.QuotexExpiry
import com.example.data.JournalEntry
import com.example.data.ProFeatures
import com.example.data.QuotexCategory
import com.example.data.QuotexSignal
import com.example.data.Timeframe
import com.example.data.TradingViewSymbols
import com.example.data.autoDecision
import com.example.data.RecentFlip
import com.example.data.IndicatorReason
import com.example.data.SignalTrailEntry
import com.example.data.SignalTrailLogic
import com.example.data.QuotexAnalysis
import com.example.data.V33
import com.example.data.V35
import com.example.data.V38
import com.example.data.V39
import com.example.data.V40
import com.example.data.V41
import com.example.data.V42
import com.example.data.V43
import com.example.data.V44
import com.example.data.V45
import com.example.data.V46
import com.example.data.V47
import com.example.data.V48
import com.example.data.V49
import com.example.data.V50
import com.example.data.V51
import com.example.data.V52
import com.example.data.V53
import com.example.data.V54
import com.example.data.V55
import com.example.data.V56
import com.example.data.V57
import com.example.data.V58
import com.example.data.V59
import com.example.data.V60
import com.example.data.V61
import com.example.data.V62
import com.example.data.V63
import com.example.data.V64
import com.example.data.V65
import com.example.data.V66
import com.example.data.V67
import com.example.data.V68
import com.example.data.V69
import com.example.data.V70
import com.example.data.V71
import com.example.data.V72
import com.example.data.V73
import com.example.data.V74
import com.example.data.V75
import com.example.data.V76
import com.example.data.V77
import com.example.data.V78MarketIntel
import com.example.data.SignalQualityEngine
import com.example.data.combineVerdict
import com.example.data.ScreenChartAnalysis
import com.example.data.AdminCodeRecord
import com.example.data.AiLearning
import com.example.data.BestPairFinder
import com.example.data.DailyLossLock
import com.example.data.JournalStats
import com.example.data.NewsCalendar
import com.example.data.OverlaySettings
import com.example.data.StrategyPreset
import com.example.data.TelegramSignal
import com.example.data.WeekendMode
import com.example.data.MentorMode
import com.example.data.ResultDetect
import com.example.data.VoiceCommand
import com.example.data.V16Indicators
import com.example.data.AnalysisEngine
import com.example.data.JournalAutoSave
import com.example.data.JournalAutoResult
import com.example.data.V89
import com.example.data.SentimentMeter
import com.example.data.Tournament
import com.example.data.AutoSwitch
import com.example.data.ExchangeServer
import com.example.data.OcrPairParser
import com.example.data.ScreenDetection
import com.example.data.ServerAutoSelector
import com.example.data.ServerStatus
import com.example.data.PairCycle
import com.example.data.PairServerCycle
import com.example.data.ServerCycle
import com.example.data.V19Indicators
import com.example.data.V22Indicators
import com.example.data.V22Sentiment
import com.example.service.OverlayToggle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sin

class QuantQaTest {

    private fun upCandles() = (0 until 160).map { i ->
        val base = 100.0 + i * 0.35 + sin(i / 4.0) * 1.5
        Candle(i * 60L, base, base + 0.9, base - 0.7, base + 0.45, 1000.0 + i)
    }

    private fun downCandles() = (0 until 160).map { i ->
        val base = 220.0 - i * 0.35 + sin(i / 4.0) * 1.5
        Candle(i * 60L, base, base + 0.7, base - 0.9, base - 0.45, 1000.0 + i)
    }

    @Test
    fun indicatorsSanity() {
        val ema = Indicators.emaSeries(listOf(1.0, 2.0, 3.0, 4.0), 3)
        assertEquals(4, ema.size)
        assertTrue(ema.last() > ema.first())
        assertTrue(Indicators.rsi(upCandles().map { it.close }) > 55)
        assertTrue(Indicators.rsi(downCandles().map { it.close }) < 45)
    }

    @Test
    fun chartPixelGreenRed() {
        val w = 360; val h = 640
        val greenPx = IntArray(w * h) { 0xFF0B1526.toInt() }
        for (y in 0 until h) for (x in 0 until w) {
            val trendY = (h * 0.75 - (x.toDouble() / w) * h * 0.45).toInt()
            if (abs(y - trendY) < 26) greenPx[y * w + x] = 0xFF00C853.toInt()
        }
        val g = ChartPixelAnalyzer.analyzePixels(greenPx, w, h)
        assertTrue("green score ${g.chartScore}", g.chartScore > 15)
        assertTrue(g.greenSharePct > 60)

        val redPx = IntArray(w * h) { 0xFF0B1526.toInt() }
        for (y in 0 until h) for (x in 0 until w) {
            val trendY = (h * 0.25 + (x.toDouble() / w) * h * 0.45).toInt()
            if (abs(y - trendY) < 26) redPx[y * w + x] = 0xFFFF1744.toInt()
        }
        val r = ChartPixelAnalyzer.analyzePixels(redPx, w, h)
        assertTrue("red score ${r.chartScore}", r.chartScore < -15)

        val blank = ChartPixelAnalyzer.analyzePixels(
            IntArray(w * h) { 0xFF0B1526.toInt() }, w, h
        )
        assertEquals(0, blank.chartScore)
    }

    @Test
    fun ocrParse() {
        val base = ChartPixelAnalyzer.analyzePixels(
            IntArray(360 * 640) { 0xFF0B1526.toInt() }, 360, 640
        )
        val ocr = ChartPixelAnalyzer.parseOcr(
            "EUR/USD (OTC) 1m 1.08542 Payout 85%", base
        )
        assertEquals(QuotexAsset.EURUSD, ocr.detectedAsset)
        assertEquals("1M", ocr.detectedTimeframe)
    }

    @Test
    fun autoDecisionAndHighSure() {
        assertEquals(QuotexSignal.CALL, autoDecision(60, 50).signal)
        assertEquals(QuotexSignal.PUT, autoDecision(-60, -50).signal)
        val conflict = autoDecision(60, -60)
        assertEquals(QuotexSignal.WAIT, conflict.signal)
        assertTrue(conflict.conflict)
        assertEquals(QuotexSignal.WAIT, autoDecision(5, -3).signal)
        // High Sure: majhari WAIT, khub strong CALL (v1.7 calibrated
        // Sure cap 65, tai threshold 65-e strong signal TAKE)
        assertEquals(
            QuotexSignal.WAIT,
            autoDecision(30, 20, highSureMode = true, highSureThreshold = 65).signal
        )
        assertEquals(
            QuotexSignal.CALL,
            autoDecision(98, 95, highSureMode = true, highSureThreshold = 65).signal
        )
        assertEquals(
            QuotexSignal.WAIT,
            autoDecision(95, -80, highSureMode = true, highSureThreshold = 65).signal
        )
        // Threshold cap-er beshi (90) hole WAIT + karon-e cap bola
        val capWait = autoDecision(98, 95, highSureMode = true, highSureThreshold = 90)
        assertEquals(QuotexSignal.WAIT, capWait.signal)
        assertTrue(capWait.waitReasonBangla!!.contains("cap 65%"))
    }

    @Test
    fun sure71Threshold70TakesTrade() {
        // v1.7 calibration (real backtest): Sure cap 65%.
        // Niyom eki: Sure >= threshold hole TAKE, lukano gate nai.
        val d = autoDecision(80, 10, highSureMode = true, highSureThreshold = 64)
        assertEquals(64, d.confidencePct)
        assertEquals(QuotexSignal.CALL, d.signal)
        assertEquals(null, d.waitReasonBangla)
        val put = autoDecision(-80, -10, highSureMode = true, highSureThreshold = 64)
        assertEquals(QuotexSignal.PUT, put.signal)
        // Sure 65% (cap) < threshold 70% — WAIT + cap karon
        val low = autoDecision(80, 10, highSureMode = true, highSureThreshold = 70)
        assertEquals(64, low.confidencePct)
        assertEquals(QuotexSignal.WAIT, low.signal)
        assertTrue(low.waitReasonBangla!!.contains("cap 65%"))
        assertTrue(low.waitReasonBangla!!.contains("70%"))
        // 68% sure vul howar case: majhari score-e Sure ekhon kom
        val mid = autoDecision(65, 20)
        assertTrue("mid sure ${mid.confidencePct}", mid.confidencePct <= 65)
        // Clear direction-e BUY/SELL ashe (threshold 14)
        assertEquals(QuotexSignal.CALL, autoDecision(20, 5).signal)
        assertEquals(QuotexSignal.PUT, autoDecision(-20, -5).signal)
        // Threshold bodlale eki score-e decision bodlay (live settings)
        assertEquals(
            QuotexSignal.WAIT,
            autoDecision(80, 10, highSureMode = true, highSureThreshold = 90).signal
        )
        // Hard blocker: Sure beshi holeo WAIT, kintu karon clear
        val blocked = autoDecision(
            90, 80, highSureMode = true, highSureThreshold = 70,
            forceWaitReason = "Payout kom (65% < 70%) tai nio na."
        )
        assertEquals(QuotexSignal.WAIT, blocked.signal)
        assertTrue(blocked.waitReasonBangla!!.contains("Payout kom"))
        // Conflict blocker-eo karon ache
        val conflict = autoDecision(60, -60, highSureMode = true, highSureThreshold = 70)
        assertEquals(QuotexSignal.WAIT, conflict.signal)
        assertTrue(conflict.waitReasonBangla!!.contains("ulta"))
    }

    @Test
    fun chartStructureDirection() {
        assertTrue(ChartStructureAnalyzer.analyze(upCandles()).chartScore > 10)
        assertTrue(ChartStructureAnalyzer.analyze(downCandles()).chartScore < -10)
    }

    @Test
    fun tradingViewMapping() {
        assertEquals("FX:EURUSD", TradingViewSymbols.forQuotexAsset(QuotexAsset.EURUSD))
        assertEquals(
            "BINANCE:BTCUSDT",
            TradingViewSymbols.forQuotexAsset(QuotexAsset.BTCUSD)
        )
        assertEquals("OANDA:XAUUSD", TradingViewSymbols.forQuotexAsset(QuotexAsset.GOLD))
        assertEquals("15", TradingViewSymbols.intervalFor(Timeframe.M15))
    }

    private fun flatCandles(n: Int, price: Double = 100.0) =
        (0 until n).map { i ->
            Candle(i * 60L, price, price + 0.4, price - 0.4, price + 0.05, 1000.0)
        }

    @Test
    fun candlestickPatterns() {
        // Bullish engulfing sesh candle-e
        val engulf = flatCandles(20) + listOf(
            Candle(2000, 101.0, 101.2, 99.8, 100.0, 1000.0),
            Candle(2060, 99.9, 102.4, 99.7, 102.2, 1000.0)
        )
        val (engScore, engReasons) = ProFeatures.detectPatterns(engulf)
        assertTrue(engScore > 0)
        assertTrue(engReasons.any { it.name.contains("Engulfing") })

        // Hammer
        val hammer = flatCandles(20) + Candle(2000, 100.0, 100.6, 97.0, 100.5, 1000.0)
        val (hamScore, hamReasons) = ProFeatures.detectPatterns(hammer)
        assertTrue(hamScore > 0)
        assertTrue(hamReasons.any { it.name.contains("Hammer") })

        // Doji neutral
        val doji = flatCandles(20) + Candle(2000, 100.0, 101.0, 99.0, 100.03, 1000.0)
        val (_, dojiReasons) = ProFeatures.detectPatterns(doji)
        assertTrue(dojiReasons.any { it.name.contains("Doji") && it.bias == 0 })

        // Morning star
        val morning = flatCandles(20) + listOf(
            Candle(2000, 104.0, 104.2, 100.8, 101.0, 1000.0),
            Candle(2060, 100.8, 101.2, 100.4, 100.9, 1000.0),
            Candle(2120, 101.0, 103.2, 100.9, 103.0, 1000.0)
        )
        val (mScore, mReasons) = ProFeatures.detectPatterns(morning)
        assertTrue(mScore > 0)
        assertTrue(mReasons.any { it.name.contains("Morning Star") })
    }

    @Test
    fun rsiDivergenceAndSqueeze() {
        // Price niche namche kintu seshe aste: RSI divergence hote pare,
        // ontoto function crash na kore score range-e thakbe
        val (divScore, _) = ProFeatures.detectRsiDivergence(downCandles())
        assertTrue(divScore in -10..10)
        assertEquals(50.0, ProFeatures.rsiSeries(listOf(1.0, 2.0)).last(), 0.001)

        // Flat market = squeeze
        val squeeze = ProFeatures.bollingerSqueeze(flatCandles(120))
        assertTrue(squeeze.isSqueeze || squeeze.bandwidthPct < 1.0)
    }

    @Test
    fun payoutExpiryStreak() {
        assertTrue(ProFeatures.payoutWarning(60.0, 70.0) != null)
        assertEquals(null, ProFeatures.payoutWarning(85.0, 70.0))
        val (expiry, _) = ProFeatures.suggestExpiry(0.5, 35.0, QuotexCategory.CRYPTO)
        assertTrue(expiry == QuotexExpiry.M2 || expiry == QuotexExpiry.M5)

        fun entry(result: String, ts: Long) = JournalEntry(
            "j$ts", "EUR/USD", "CALL", "1m", true, 80, 1.1, 85.0, 10.0,
            result, ts
        )
        val losses = listOf(entry("LOSS", 300), entry("LOSS", 200), entry("LOSS", 100))
        assertEquals(3, ProFeatures.consecutiveLosses(losses))
        assertTrue(ProFeatures.streakGuardReason(losses, true, 3) != null)
        assertEquals(null, ProFeatures.streakGuardReason(losses, false, 3))
        val mixed = listOf(entry("WIN", 400)) + losses
        assertEquals(0, ProFeatures.consecutiveLosses(mixed))
    }

    @Test
    fun backtestUptrend() {
        val result = ProFeatures.backtest(upCandles(), QuantConfig(), 1)
        assertTrue("trades ${result.trades}", result.trades > 0)
        assertTrue(result.winRatePct >= 50.0)
        assertTrue(result.noteBangla.contains("guarantee na"))
    }

    @Test
    fun accessCodeGenerateVerifyExpiryTamper() {
        val today = 20_000L
        val code = AccessCode.generate(AccessExpiry.SEVEN_DAYS, today)
        assertTrue(code.startsWith("GURU-"))
        val valid = AccessCode.verify(code, today + 3)
        assertTrue(valid is AccessCodeResult.Valid)
        assertEquals(today + 7, (valid as AccessCodeResult.Valid).expiryEpochDay)
        // Meyad sesh
        assertTrue(
            AccessCode.verify(code, today + 8) is AccessCodeResult.Expired
        )
        // Unlimited
        val unlimited = AccessCode.generate(AccessExpiry.UNLIMITED, today)
        assertTrue(
            AccessCode.verify(unlimited, today + 100_000) is AccessCodeResult.Valid
        )
        // Tamper: sesh character bodlale invalid
        val tampered = code.dropLast(1) +
            if (code.last() == 'A') 'B' else 'A'
        assertTrue(AccessCode.verify(tampered, today) is AccessCodeResult.Invalid)
        assertTrue(AccessCode.verify("GURU-AAAAAA", today) is AccessCodeResult.Invalid)
        assertTrue(AccessCode.verify("", today) is AccessCodeResult.Invalid)
        // Chhoto haat / space shoho likhleo kaj korbe
        assertTrue(
            AccessCode.verify(code.lowercase().replace("-", " "), today)
                is AccessCodeResult.Valid
        )
    }

    @Test
    fun quotexAnalyzerAutoBreakdown() {
        val candles = upCandles()
        val qa = QuotexAnalyzer.analyze(
            QuotexAsset.BTCUSD, QuotexExpiry.M1, true,
            candles, QuantConfig(), "test", null,
            nowEpochSec = candles.last().timestampSec + 30
        )
        assertTrue(qa.autoBreakdown != null)
        assertTrue(qa.chartNote != null)
    }

    private fun journalEntry(
        asset: String, result: String, stake: Double = 10.0,
        ts: Long = System.currentTimeMillis(), payout: Double = 80.0
    ) = JournalEntry(
        id = "t-${asset}-${result}-${ts}-${stake}",
        assetLabel = asset, signalLabel = "CALL", expiryLabel = "1m",
        isOtc = true, confidencePct = 75, price = 1.0,
        payoutPct = payout, stake = stake, result = result,
        timestampMs = ts
    )

    @Test
    fun dailyLossLockAmountCountUnlockReset() {
        val now = System.currentTimeMillis()
        val journal = listOf(
            journalEntry("EUR/USD", "LOSS", 15.0, now),
            journalEntry("EUR/USD", "LOSS", 10.0, now),
            journalEntry("EUR/USD", "WIN", 10.0, now)
        )
        // Amount limit 20 par (25 loss) -> lock + karon
        val locked = DailyLossLock.evaluate(journal, true, 20.0, 0, 0L, now)
        assertTrue(locked.locked)
        assertTrue(locked.reasonBangla!!.contains("Daily Loss Lock"))
        // Count limit 2 -> lock
        assertTrue(
            DailyLossLock.evaluate(journal, true, 0.0, 2, 0L, now).locked
        )
        // Limit-er niche -> lock na
        assertTrue(
            !DailyLossLock.evaluate(journal, true, 100.0, 5, 0L, now).locked
        )
        // Admin unlock aajker din -> lock na
        val today = java.time.LocalDate.now().toEpochDay()
        assertTrue(
            !DailyLossLock.evaluate(journal, true, 20.0, 0, today, now).locked
        )
        // Gotokal-er loss aaj count hoy na (daily reset)
        val yesterday = now - 24L * 3600 * 1000
        val oldJournal = listOf(
            journalEntry("EUR/USD", "LOSS", 50.0, yesterday)
        )
        assertTrue(
            !DailyLossLock.evaluate(oldJournal, true, 20.0, 0, 0L, now)
                .locked
        )
        // Disabled -> lock na
        assertTrue(
            !DailyLossLock.evaluate(journal, false, 1.0, 1, 0L, now).locked
        )
    }

    @Test
    fun strategyPresets() {
        val base = OverlaySettings()
        val safe = StrategyPreset.SAFE.applyTo(base)
        assertEquals(65, safe.highSureThreshold)
        assertTrue(safe.payoutFilterEnabled)
        val normal = StrategyPreset.NORMAL.applyTo(base)
        assertEquals(62, normal.highSureThreshold)
        val aggressive = StrategyPreset.AGGRESSIVE.applyTo(base)
        assertEquals(60, aggressive.highSureThreshold)
        assertTrue(!aggressive.payoutFilterEnabled)
        assertEquals(
            StrategyPreset.SAFE, StrategyPreset.fromName("SAFE")
        )
        assertEquals(
            StrategyPreset.NORMAL, StrategyPreset.fromName("unknown")
        )
    }

    @Test
    fun pairAccuracyAndWeeklyReport() {
        val now = System.currentTimeMillis()
        val journal = listOf(
            journalEntry("EUR/USD", "WIN", 10.0, now),
            journalEntry("EUR/USD", "WIN", 10.0, now),
            journalEntry("EUR/USD", "LOSS", 10.0, now),
            journalEntry("GBP/USD", "LOSS", 10.0, now),
            journalEntry("GBP/USD", "LOSS", 10.0, now),
            journalEntry("BTC/USD", "PENDING", 10.0, now),
            // 10 din ager — weekly-te asbe na
            journalEntry("EUR/USD", "LOSS", 10.0, now - 10L * 24 * 3600 * 1000)
        )
        val accuracy = JournalStats.pairAccuracy(journal)
        val eur = accuracy.first { it.assetLabel == "EUR/USD" }
        assertEquals(2, eur.wins)
        assertEquals(2, eur.losses) // puran loss shoho
        assertTrue(eur.noteBangla.contains("data kom"))
        val weekly = JournalStats.weeklyReport(journal, now)
        assertEquals(2, weekly.wins)
        assertEquals(3, weekly.losses)
        assertEquals(40, weekly.winPct)
        assertEquals("EUR/USD", weekly.bestPair!!.assetLabel)
        assertEquals("GBP/USD", weekly.worstPair!!.assetLabel)
        assertTrue(weekly.textBangla().contains("Weekly Report"))
        assertTrue(weekly.textBangla().contains("guarantee na"))
    }

    @Test
    fun newsParseAndBlockingWarning() {
        val now = System.currentTimeMillis()
        val eventTime = java.time.OffsetDateTime.now()
            .plusMinutes(10)
        val json = """
            [{"title":"Core CPI m/m","country":"USD",
              "date":"$eventTime","impact":"High",
              "forecast":"0.3%","previous":"0.2%"},
             {"title":"Speech","country":"EUR",
              "date":"$eventTime","impact":"Low",
              "forecast":"","previous":""}]
        """.trimIndent()
        val events = NewsCalendar.parse(json)
        assertEquals(2, events.size)
        assertEquals("USD", events[0].currency)
        assertTrue(events[0].isHighImpact)
        // USD pair (EUR/USD) news window-e block
        val warning = NewsCalendar.blockingWarning(
            events, QuotexAsset.EURUSD, now
        )
        assertTrue(warning != null && warning.contains("News Alert"))
        // Gold-o USD news-e block
        assertTrue(
            NewsCalendar.blockingWarning(events, QuotexAsset.GOLD, now)
                != null
        )
        // 2 ghonta pore ar block na
        assertTrue(
            NewsCalendar.blockingWarning(
                events, QuotexAsset.EURUSD, now + 2L * 3600 * 1000
            ) == null
        )
        // Vul JSON -> empty, fake event na
        assertTrue(NewsCalendar.parse("not json").isEmpty())
    }

    @Test
    fun telegramMessageFormat() {
        val candles = upCandles()
        val qa = QuotexAnalyzer.analyze(
            QuotexAsset.BTCUSD, QuotexExpiry.M1, true,
            candles, QuantConfig(), "test", null,
            nowEpochSec = candles.last().timestampSec + 30
        )
        val msg = TelegramSignal.formatMessage(qa)
        assertTrue(msg.contains("GURU Quant Bot"))
        assertTrue(msg.contains("Admin: Zihad"))
        assertTrue(msg.contains("BTC/USD"))
        assertTrue(msg.contains("guarantee na"))
        assertTrue(
            TelegramSignal.formatTestMessage().contains("connect")
        )
    }

    @Test
    fun aiLearningAdjustmentAndDataKom() {
        val now = System.currentTimeMillis()
        // Data kom -> adjustment 0, honest note
        val empty = AiLearning.adjustment(emptyList(), "EUR/USD", now)
        assertEquals(0, empty.scoreAdjustment)
        assertTrue(empty.noteBangla!!.contains("data kom"))
        // EUR/USD 8 win 2 loss (80%) -> positive adjustment
        val journal = (1..8).map {
            journalEntry("EUR/USD", "WIN", 10.0, now - it * 1000L)
        } + (1..2).map {
            journalEntry("EUR/USD", "LOSS", 10.0, now - it * 2000L)
        }
        val learned = AiLearning.adjustment(journal, "EUR/USD", now)
        assertTrue(
            "adj ${learned.scoreAdjustment}",
            learned.scoreAdjustment > 0
        )
        assertTrue(learned.noteBangla!!.contains("AI Learning"))
        // Onno pair-e pair adjustment na (hour data thakte pare, max ±2)
        val other = AiLearning.adjustment(journal, "GBP/USD", now)
        assertTrue(kotlin.math.abs(other.scoreAdjustment) <= 2)
    }

    @Test
    fun weekendModeAndBestPairRankAndAdminRecord() {
        val saturday = java.time.LocalDate.of(2026, 12, 26) // Saturday
        val monday = java.time.LocalDate.of(2026, 12, 28) // Monday
        assertTrue(WeekendMode.isWeekend(saturday))
        assertTrue(!WeekendMode.isWeekend(monday))
        assertTrue(WeekendMode.active(true, true, saturday))
        assertTrue(!WeekendMode.active(true, false, saturday))
        assertTrue(!WeekendMode.active(false, true, saturday))

        val take = QuotexAnalyzer.analyze(
            QuotexAsset.BTCUSD, QuotexExpiry.M1, true,
            upCandles(), QuantConfig(), "test", null,
            highSureMode = true, highSureThreshold = 60
        )
        val wait = QuotexAnalyzer.analyze(
            QuotexAsset.ETHUSD, QuotexExpiry.M1, true,
            flatCandles(160), QuantConfig(), "test", null,
            highSureMode = true, highSureThreshold = 99
        )
        val ranked = BestPairFinder.rank(listOf(wait, take))
        assertEquals(take.asset, ranked.first().asset)

        val today = java.time.LocalDate.now().toEpochDay()
        val active = AdminCodeRecord(
            "1", "Rahim", "7 din", today + 7, now(), "hash"
        )
        val expired = AdminCodeRecord(
            "2", "Karim", "1 din", today - 1, now(), "hash"
        )
        assertTrue(active.isActive(today))
        assertTrue(!expired.isActive(today))
        assertTrue(expired.statusBangla(today).contains("Meyad sesh"))
    }

    private fun now() = System.currentTimeMillis()

    @Test
    fun resultDetectVoiceMentor() {
        val win = ResultDetect.parse("Trade closed WIN +$8.00 payout")
        assertEquals("WIN", win.result)
        val loss = ResultDetect.parse("Result: LOSS -$10")
        assertEquals("LOSS", loss.result)
        val unsure = ResultDetect.parse("EUR/USD OTC 1.0850 chart")
        assertTrue(unsure.result == null)
        assertTrue(unsure.noteBangla.contains("sure bujha gelo na"))
        assertEquals("SCAN", VoiceCommand.parse("Scan koro"))
        assertEquals("BEST_PAIR", VoiceCommand.parse("best pair khujo"))
        assertTrue(VoiceCommand.parse("hello") == null)
        assertTrue(MentorMode.lessons.size >= 6)
        assertTrue(
            MentorMode.lessons.any { it.bodyBangla.contains("demo") }
        )
    }

    @Test
    fun v16IndicatorsDirection() {
        val up = V16Indicators.evaluate(upCandles())
        val down = V16Indicators.evaluate(downCandles())
        assertTrue("up v16 ${up.score}", up.score > 15)
        assertTrue("down v16 ${down.score}", down.score < -15)
        // Prottek notun indicator-er karon ache
        val names = up.reasons.map { it.name }
        listOf(
            "Supertrend", "Ichimoku", "Parabolic SAR", "CCI",
            "Williams", "Fibonacci", "Pivot", "Heikin Ashi",
            "Order Block", "Fair Value Gap", "Liquidity Sweep",
            "BOS/CHoCH", "Auto Trendline", "Breakout", "Volume Spike",
            "Harmonic", "Elliott", "Supply/Demand", "Pullback"
        ).forEach { key ->
            assertTrue("missing $key in $names", names.any { it.contains(key) })
        }
        assertTrue(up.reasons.all { it.explanationBangla.isNotBlank() })
        // Individual indicator sanity
        assertEquals(1, V16Indicators.supertrend(upCandles()).first)
        assertEquals(-1, V16Indicators.supertrend(downCandles()).first)
        assertTrue(V16Indicators.cci(upCandles()) > 0)
        assertTrue(V16Indicators.williamsR(upCandles()) > -60)
        val ha = V16Indicators.heikinAshi(upCandles())
        assertEquals(upCandles().size, ha.size)
        val piv = V16Indicators.pivotPoints(upCandles())
        assertTrue(piv.r1 > piv.pivot && piv.pivot > piv.s1)
        val fib = V16Indicators.fibonacci(upCandles())
        assertTrue(fib.upSwing)
    }

    @Test
    fun v16SessionDataQualityDxy() {
        // London+NY overlap 14:00 UTC, killzone
        val overlap = V16Indicators.sessionInfo(14L * 3600)
        assertEquals(2, overlap.strength)
        assertTrue(overlap.killzone)
        val night = V16Indicators.sessionInfo(22L * 3600 + 1800)
        assertEquals(0, night.strength)
        // Fresh data ok, stale data blocker
        val candles = upCandles()
        val fresh = V16Indicators.dataQuality(
            candles, 60, candles.last().timestampSec + 30
        )
        assertEquals(null, fresh.blockerBangla)
        val stale = V16Indicators.dataQuality(
            candles, 60, candles.last().timestampSec + 7200
        )
        assertTrue(stale.blockerBangla != null)
        // DXY ulta correlation: EUR/USD up, DXY down
        val dxy = (0 until 160).map { i ->
            val base = 110.0 - sin(i / 5.0) * 0.8 - i * 0.01
            Candle(i * 60L, base, base + 0.1, base - 0.1, base - 0.03, 0.0)
        }
        val eur = (0 until 160).map { i ->
            val base = 1.05 + sin(i / 5.0) * 0.004 + i * 0.0001
            Candle(i * 60L, base, base + 0.0005, base - 0.0005, base + 0.0002, 0.0)
        }
        val bias = V16Indicators.dxyBias("EUR/USD", eur, dxy)
        assertTrue("corr ${bias.correlation}", bias.correlation < -0.5)
        assertTrue("dxy score ${bias.score}", bias.score > 0)
        // DXY data na thakle fake score na
        assertEquals(0.0, V16Indicators.dxyBias("EUR/USD", eur, emptyList()).score, 0.001)
    }

    @Test
    fun v16WalkForwardAndBlend() {
        val tuning = com.example.data.WalkForwardTuning.tune(upCandles(), QuantConfig(), 1)
        assertTrue(tuning.noteBangla.contains("guarantee na"))
        assertTrue(tuning.profile in com.example.data.WalkForwardTuning.PROFILES)
        // Blend: dui dol ulta bolle score kome
        assertTrue(AnalysisEngine.blendScore(80, -80, 0.45) < AnalysisEngine.blendScore(80, 80, 0.45))
        assertEquals(70, AnalysisEngine.blendScore(80, 80, 0.45))
        // Full score-e v1.6 karon shoho ashe
        val (score, reasons) = AnalysisEngine.scoreCandles(upCandles(), QuantConfig())
        assertTrue("score $score", score > 10)
        assertTrue(reasons.any { it.name.contains("Supertrend") })
        assertTrue(reasons.any { it.name.contains("Score Hisab") })
        assertTrue(reasons.any { it.name.startsWith("MFI") })
    }

    @Test
    fun v16QuotexHtfBlockerAndStale() {
        val candles = upCandles()
        val qa = QuotexAnalyzer.analyze(
            QuotexAsset.EURUSD, QuotexExpiry.M1, true,
            candles, QuantConfig(), "test",
            higherTf15Score = -60, higherTf1hScore = -55,
            nowEpochSec = candles.last().timestampSec + 30
        )
        // Boro timeframe ulta: hoy score komeche, noy WAIT + karon
        assertTrue(
            qa.signal == QuotexSignal.WAIT || qa.score < 60
        )
        assertTrue(qa.reasons.any { it.name.contains("Boro Timeframe") })
        assertTrue(qa.reasons.any { it.name.contains("Session") })
        assertTrue(qa.reasons.any { it.name.contains("DXY") })
        assertTrue(qa.reasons.any { it.name.contains("Data Quality") })
        assertTrue(qa.reasons.any { it.name.contains("Expiry Match") })
        assertTrue(qa.reasons.any { it.name.contains("Candle Close") })
        // Stale data -> WAIT + karon, fake signal na
        val staleQa = QuotexAnalyzer.analyze(
            QuotexAsset.EURUSD, QuotexExpiry.M1, true,
            candles, QuantConfig(), "test",
            nowEpochSec = candles.last().timestampSec + 7200
        )
        assertEquals(QuotexSignal.WAIT, staleQa.signal)
        assertTrue(staleQa.waitReasonBangla!!.contains("stale"))
    }

    // ---------- v1.7 BUY/SELL bias fix ----------
    private fun mirrored(candles: List<Candle>): List<Candle> {
        val k = candles.map { it.close }.average()
        return candles.map { c ->
            Candle(
                c.timestampSec,
                2 * k - c.open, 2 * k - c.low,
                2 * k - c.high, 2 * k - c.close, c.volume
            )
        }
    }

    @Test
    fun v17MirrorScoreSignFlips() {
        // Price ulta (mirror) dile score-er sign ulta hobe,
        // magnitude kachakachi thakbe — BUY/SELL soman sujog
        val up = upCandles()
        val down = mirrored(up)
        val upScore = AnalysisEngine.scoreCandles(up, QuantConfig()).first
        val downScore = AnalysisEngine.scoreCandles(down, QuantConfig()).first
        assertTrue("up score $upScore", upScore > 14)
        assertTrue("mirrored score $downScore", downScore < -14)
        assertTrue(
            "magnitude up=$upScore down=$downScore",
            abs(abs(upScore) - abs(downScore)) <= 18
        )
        // Forex style volume-charа candle-eo mirror kaj korbe
        val upNoVol = up.map { it.copy(volume = 0.0) }
        val downNoVol = mirrored(upNoVol)
        val upNv = AnalysisEngine.scoreCandles(upNoVol, QuantConfig()).first
        val downNv = AnalysisEngine.scoreCandles(downNoVol, QuantConfig()).first
        assertTrue("up no-vol $upNv", upNv > 14)
        assertTrue("down no-vol $downNv", downNv < -14)
        assertTrue(
            "no-vol magnitude up=$upNv down=$downNv",
            abs(abs(upNv) - abs(downNv)) <= 18
        )
    }

    @Test
    fun v17ClearTrendBuySellVerdict() {
        val up = upCandles()
        val qaUp = QuotexAnalyzer.analyze(
            QuotexAsset.BTCUSD, QuotexExpiry.M1, true,
            up, QuantConfig(), "test", null,
            nowEpochSec = up.last().timestampSec + 30
        )
        assertEquals(
            "uptrend verdict score=${qaUp.score} sure=${qaUp.confidencePct}",
            QuotexSignal.CALL, qaUp.signal
        )
        val down = downCandles()
        val qaDown = QuotexAnalyzer.analyze(
            QuotexAsset.BTCUSD, QuotexExpiry.M1, true,
            down, QuantConfig(), "test", null,
            nowEpochSec = down.last().timestampSec + 30
        )
        // v9.9 group cap/exhaustion-e score -32: direction PUT,
        // strong gate (35+) take atke karon dekhay — direction
        // atke nai, etai clear-trend proman.
        assertEquals(
            "downtrend verdict score=${qaDown.score}",
            QuotexSignal.PUT, qaDown.directionSignal
        )
        // Halka uptrend-eo BUY ashe (age mean-reversion cliff-e
        // atke SELL/WAIT asto), halka downtrend-e SELL
        val mildUp = (0 until 160).map { i ->
            val base = 100.0 + i * 0.12 + sin(i / 4.0) * 1.2
            Candle(i * 60L, base, base + 0.8, base - 0.6, base + 0.35, 0.0)
        }
        val qaMildUp = QuotexAnalyzer.analyze(
            QuotexAsset.EURUSD, QuotexExpiry.M1, true,
            mildUp, QuantConfig(), "test", null,
            nowEpochSec = mildUp.last().timestampSec + 30
        )
        assertTrue(
            "mild up score=${qaMildUp.score} signal=${qaMildUp.signal}",
            qaMildUp.score > 0
        )
        assertTrue(qaMildUp.signal != QuotexSignal.PUT)
        val mildDown = mirrored(mildUp)
        val qaMildDown = QuotexAnalyzer.analyze(
            QuotexAsset.EURUSD, QuotexExpiry.M1, true,
            mildDown, QuantConfig(), "test", null,
            nowEpochSec = mildDown.last().timestampSec + 30
        )
        assertTrue(
            "mild down score=${qaMildDown.score}",
            qaMildDown.score < 0
        )
        assertTrue(qaMildDown.signal != QuotexSignal.CALL)
    }

    @Test
    fun v17FlatMarketNoSellBias() {
        // Ekdom flat, volume nai (forex style): score 0-r kache,
        // SELL dike nambe na
        val flat = (0 until 160).map { i ->
            Candle(i * 60L, 100.0, 100.0, 100.0, 100.0, 0.0)
        }
        val score = AnalysisEngine.scoreCandles(flat, QuantConfig()).first
        assertTrue("flat score $score", abs(score) < 14)
        assertEquals(50.0, Indicators.rsi(flat.map { it.close }), 0.001)
        // VWAP reason honest: volume nai bola ache
        val (_, reasons) = AnalysisEngine.scoreCandles(flat, QuantConfig())
        val vwapReason = reasons.first { it.name == "VWAP" }
        assertEquals(0, vwapReason.bias)
        assertTrue(vwapReason.explanationBangla.contains("volume nai"))
    }

    @Test
    fun v17ExpiryAndLearningDoNotFlipDirection() {
        // Expiry mismatch (1m chosen, suggested boro) holeo uptrend
        // CALL thakbe; learning adjustment negative holeo direction
        // ultabe na, sudhu jor kombe
        val up = upCandles()
        val base = QuotexAnalyzer.analyze(
            QuotexAsset.BTCUSD, QuotexExpiry.M1, true,
            up, QuantConfig(), "test", null,
            nowEpochSec = up.last().timestampSec + 30
        )
        val withLearning = QuotexAnalyzer.analyze(
            QuotexAsset.BTCUSD, QuotexExpiry.M1, true,
            up, QuantConfig(), "test", null,
            learningAdjustment = -6,
            nowEpochSec = up.last().timestampSec + 30
        )
        assertEquals(QuotexSignal.CALL, base.signal)
        assertTrue(
            "learning score ${withLearning.score} vs ${base.score}",
            withLearning.score in 1..base.score
        )
        val down = downCandles()
        val downLearning = QuotexAnalyzer.analyze(
            QuotexAsset.BTCUSD, QuotexExpiry.M1, true,
            down, QuantConfig(), "test", null,
            learningAdjustment = 6,
            nowEpochSec = down.last().timestampSec + 30
        )
        assertEquals(QuotexSignal.PUT, downLearning.signal)
        assertTrue(downLearning.score < 0)
    }

    @Test
    fun v17SentimentMeterRealData() {
        val upSentiment = SentimentMeter.compute(upCandles())
        assertTrue(
            "up sentiment ${upSentiment.buyPct}",
            (upSentiment.buyPct ?: 0) > 55
        )
        val downSentiment = SentimentMeter.compute(downCandles())
        assertTrue(
            "down sentiment ${downSentiment.buyPct}",
            (downSentiment.buyPct ?: 100) < 45
        )
        // Data kom / flat hole fake number na, null
        assertEquals(null, SentimentMeter.compute(upCandles().take(5)).buyPct)
        val flat = (0 until 30).map { i ->
            Candle(i * 60L, 100.0, 100.0, 100.0, 100.0, 0.0)
        }
        assertEquals(null, SentimentMeter.compute(flat).buyPct)
        assertTrue(
            SentimentMeter.compute(flat).noteBangla.contains("data nai")
        )
    }

    @Test
    fun v17TournamentWeeklyAndJournalAutoSave() {
        val now = System.currentTimeMillis()
        val journal = listOf(
            journalEntry("EUR/USD", "WIN", 10.0, now),
            journalEntry("EUR/USD", "WIN", 10.0, now - 1000),
            journalEntry("EUR/USD", "WIN", 10.0, now - 2000),
            journalEntry("EUR/USD", "LOSS", 10.0, now - 3000),
            journalEntry("EUR/USD", "PENDING", 10.0, now - 4000),
            // 3 soptaho ager — ei soptaho-te asbe na
            journalEntry(
                "EUR/USD", "WIN", 10.0, now - 21L * 24 * 3600 * 1000
            )
        )
        val weekly = Tournament.weekly(journal, now)
        assertEquals(3, weekly.wins)
        assertEquals(1, weekly.losses)
        assertEquals(1, weekly.pending)
        assertEquals(3, weekly.bestStreak)
        // 3 win (+30) - 1 loss (-5) + streak bonus (+2) = 27
        assertEquals(27, weekly.points)
        assertTrue(weekly.noteBangla.contains("nijer weekly record"))
        assertTrue(weekly.noteBangla.contains("server"))
        // Journal auto-save dedupe
        assertTrue(
            JournalAutoSave.shouldSave(
                emptyList(), "EUR/USD", QuotexSignal.CALL, now
            )
        )
        assertTrue(
            !JournalAutoSave.shouldSave(
                emptyList(), "EUR/USD", QuotexSignal.WAIT, now
            )
        )
        val existing = listOf(
            journalEntry("EUR/USD", "PENDING", 0.0, now - 60_000)
                .copy(signalLabel = "CALL")
        )
        assertTrue(
            !JournalAutoSave.shouldSave(
                existing, "EUR/USD", QuotexSignal.CALL, now
            )
        )
        // v9.3: ek candle-e ek pair-er ekta-i entry, ulta
        // direction holeo duplicate dhukbe na
        assertTrue(
            !JournalAutoSave.shouldSave(
                existing, "EUR/USD", QuotexSignal.PUT, now
            )
        )
        assertTrue(
            JournalAutoSave.shouldSave(
                existing, "EUR/USD", QuotexSignal.CALL,
                now + 10 * 60_000
            )
        )
    }

    @Test
    fun v87JournalShobDemoTradeAutoAdd() {
        val now = System.currentTimeMillis()
        // v9.3: dedupe window expiry onujayi, sorboccho 60s —
        // ek candle-e ek pair-er ekta-i entry, porer candle-e
        // notun demo trade abar add hobe
        assertEquals(30_000L, JournalAutoSave.windowMsForExpiry(30))
        assertEquals(60_000L, JournalAutoSave.windowMsForExpiry(900))
        assertEquals(15_000L, JournalAutoSave.windowMsForExpiry(5))
        val w = JournalAutoSave.windowMsForExpiry(60)
        val pending = listOf(
            journalEntry("BTC/USD", "PENDING", 0.0, now - 1_000)
                .copy(signalLabel = "CALL")
        )
        // ek-i candle-e abar scan (10s por) duplicate atkano
        assertTrue(!JournalAutoSave.shouldSave(
            pending, "BTC/USD", QuotexSignal.CALL, now + 10_000,
            windowMs = w))
        // ulta direction holeo ek candle-e duplicate na
        assertTrue(!JournalAutoSave.shouldSave(
            pending, "BTC/USD", QuotexSignal.PUT, now + 10_000,
            windowMs = w))
        // porer candle (61s por) notun entry add hobe
        assertTrue(JournalAutoSave.shouldSave(
            pending, "BTC/USD", QuotexSignal.CALL, now + 61_000,
            windowMs = w))
        // Win mark hoye geleo ek candle-e duplicate na
        val marked = listOf(pending[0].copy(result = "WIN"))
        assertTrue(!JournalAutoSave.shouldSave(
            marked, "BTC/USD", QuotexSignal.CALL, now, windowMs = w))
        // CENTER/WAIT trade na — add hobe na
        assertTrue(!JournalAutoSave.shouldSave(
            emptyList(), "BTC/USD", QuotexSignal.WAIT, now, windowMs = w))
    }

    @Test
    fun v93PairPauseAfterTwoLosses() {
        val now = System.currentTimeMillis()
        val twoLoss = listOf(
            journalEntry("Silver (XAG/USD)", "LOSS", 0.0, now - 60_000)
                .copy(signalLabel = "PUT"),
            journalEntry("Silver (XAG/USD)", "LOSS", 0.0, now - 120_000)
                .copy(signalLabel = "PUT")
        )
        val r = com.example.data.V79Extras.pairPauseReason(
            twoLoss, "Silver (XAG/USD)", "PUT", now)
        assertTrue(r != null && r.contains("Pair Pause"))
        // ulta direction pause na
        assertTrue(com.example.data.V79Extras.pairPauseReason(
            twoLoss, "Silver (XAG/USD)", "CALL", now) == null)
        // 16 minute por pause sesh
        assertTrue(com.example.data.V79Extras.pairPauseReason(
            twoLoss, "Silver (XAG/USD)", "PUT",
            now + 16 * 60_000) == null)
        // ekta win thakle pause na
        val mixed = listOf(twoLoss[0].copy(result = "WIN"), twoLoss[1])
        assertTrue(com.example.data.V79Extras.pairPauseReason(
            mixed, "Silver (XAG/USD)", "PUT", now) == null)
    }

    @Test
    fun v17MentorStepsAndChecklist() {
        assertTrue(MentorMode.steps.size >= 6)
        assertTrue(
            MentorMode.steps.all {
                it.title.isNotBlank() && it.bodyBangla.isNotBlank() &&
                    it.tipBangla.isNotBlank()
            }
        )
        assertTrue(MentorMode.preTradeChecklist.size >= 5)
        assertTrue(
            MentorMode.preTradeChecklist.any { it.contains("WAIT") }
        )
        // Puran lesson-o thakbe (remove kora hoy ni)
        assertTrue(MentorMode.lessons.size >= 6)
    }

    @Test
    fun v17SureCalibrationCapAndDxySigns() {
        // Backtest calibration: Sure% cap 65, score jotoi boro hok
        assertEquals(65, autoDecision(100, 100).confidencePct)
        assertEquals(65, autoDecision(-100, -100).confidencePct)
        assertTrue(autoDecision(35, 35).confidencePct in 60..63)
        assertTrue(autoDecision(14, 14).confidencePct < 60)
        // BUY/SELL soman: eki magnitude-e sure soman
        assertEquals(
            autoDecision(45, 40).confidencePct,
            autoDecision(-45, -40).confidencePct
        )
        // DXY sign: EUR/USD ulta, USD/JPY soja (DXY down series)
        val dxyDown = (0 until 160).map { i ->
            val base = 110.0 - i * 0.03 + sin(i / 5.0) * 0.2
            Candle(i * 60L, base, base + 0.1, base - 0.1, base - 0.02, 0.0)
        }
        val eurUp = (0 until 160).map { i ->
            val base = 1.05 + i * 0.0002 + sin(i / 5.0) * 0.001
            Candle(i * 60L, base, base + 0.0005, base - 0.0005, base + 0.0001, 0.0)
        }
        val jpyDown = (0 until 160).map { i ->
            val base = 155.0 - i * 0.03 + sin(i / 5.0) * 0.2
            Candle(i * 60L, base, base + 0.1, base - 0.1, base - 0.02, 0.0)
        }
        assertTrue(V16Indicators.dxyBias("EUR/USD", eurUp, dxyDown).score > 0)
        assertTrue(V16Indicators.dxyBias("USD/JPY", jpyDown, dxyDown).score < 0)
        assertTrue(V16Indicators.dxyBias("Gold (XAU/USD)", eurUp, dxyDown).score > 0)
    }

    @Test
    fun v18OcrPairNormalizeVariants() {
        assertEquals(QuotexAsset.EURUSD, OcrPairParser.detectAsset("EUR/USD OTC 77%"))
        assertEquals(QuotexAsset.EURUSD, OcrPairParser.detectAsset("EURUSD"))
        assertEquals(QuotexAsset.EURUSD, OcrPairParser.detectAsset("eur usd live"))
        assertEquals(QuotexAsset.EURUSD, OcrPairParser.detectAsset("EUR-USD"))
        assertEquals(QuotexAsset.EURGBP, OcrPairParser.detectAsset("EUR/GBP OTC"))
        assertEquals(QuotexAsset.BTCUSD, OcrPairParser.detectAsset("BTC/USD"))
        assertEquals(QuotexAsset.BTCUSD, OcrPairParser.detectAsset("BTCUSDT"))
        assertEquals(QuotexAsset.ETHUSD, OcrPairParser.detectAsset("ETH USD OTC"))
        assertEquals(QuotexAsset.GOLD, OcrPairParser.detectAsset("XAU/USD"))
        assertEquals(QuotexAsset.GOLD, OcrPairParser.detectAsset("Gold OTC"))
        assertEquals(QuotexAsset.SILVER, OcrPairParser.detectAsset("XAGUSD"))
        assertEquals(QuotexAsset.OIL, OcrPairParser.detectAsset("WTI Crude Oil"))
        assertEquals(QuotexAsset.NAS100, OcrPairParser.detectAsset("NAS100"))
        assertEquals(QuotexAsset.US30, OcrPairParser.detectAsset("US30 Dow"))
        assertEquals(QuotexAsset.USDJPY, OcrPairParser.detectAsset("USDJPY OTC"))
        assertNull(OcrPairParser.detectAsset("Demo account balance 525267"))
        // OTC / Live / expiry detect
        assertEquals(true, OcrPairParser.detectOtc("EUR/USD OTC"))
        assertEquals(false, OcrPairParser.detectOtc("EUR/USD LIVE"))
        assertNull(OcrPairParser.detectOtc("EUR/USD"))
        assertEquals(QuotexExpiry.M1, OcrPairParser.detectExpiry("EUR/USD 1m"))
        assertEquals(QuotexExpiry.M5, OcrPairParser.detectExpiry("Timeframe M5"))
        assertEquals(QuotexExpiry.S30, OcrPairParser.detectExpiry("30 sec"))
        assertEquals(QuotexExpiry.M15, OcrPairParser.detectExpiry("15 min"))
        assertEquals(QuotexExpiry.M2, OcrPairParser.detectExpiry("2 minutes"))
        // v2.3 Quotex UI variant + OCR vul pora
        assertEquals(QuotexAsset.EURUSD, OcrPairParser.detectAsset("EUR.USD (OTC) 77%"))
        assertEquals(QuotexAsset.GBPUSD, OcrPairParser.detectAsset("GBP/USD Live"))
        assertEquals(QuotexAsset.BTCUSD, OcrPairParser.detectAsset("BTC/USD OTC"))
        assertEquals(QuotexAsset.GOLD, OcrPairParser.detectAsset("XAU/USD OTC"))
        assertEquals(QuotexAsset.EURUSD, OcrPairParser.detectAsset("EURUSO 0TC"))
        assertEquals(true, OcrPairParser.detectOtc("EUR/USD 0TC"))
        assertEquals(QuotexExpiry.M1, OcrPairParser.detectExpiry("60 sec"))
        val full = OcrPairParser.parse("BTC/USD OTC 5m 97441.5")
        assertEquals(QuotexAsset.BTCUSD, full.asset)
        assertEquals(QuotexExpiry.M5, full.expiry)
        assertEquals(true, full.isOtc)
    }

    @Test
    fun v18ServerSelectionAndMedian() {
        // Forex/gold scan-er age Biquote/Yahoo (v8.6: asol source
        // scan-er pore), index-e sudhu Yahoo, crypto = exchange
        assertEquals(
            "Biquote/Yahoo Live",
            ServerAutoSelector.serverLabelFor(QuotexAsset.EURUSD, null)
        )
        assertEquals(
            "Yahoo Finance Live",
            ServerAutoSelector.serverLabelFor(QuotexAsset.NAS100, null)
        )
        assertEquals(
            "Binance Live",
            ServerAutoSelector.serverLabelFor(
                QuotexAsset.BTCUSD, ExchangeServer.BINANCE
            )
        )
        // Online ping onujayi best age; preferred online thakle age
        val statuses = listOf(
            ServerStatus(ExchangeServer.KRAKEN, online = true, pingMs = 300),
            ServerStatus(ExchangeServer.BINANCE, online = true, pingMs = 80),
            ServerStatus(ExchangeServer.OKX, online = false, pingMs = -1)
        )
        assertEquals(
            ExchangeServer.BINANCE,
            ServerAutoSelector.cryptoCandidates(statuses).first()
        )
        assertEquals(
            ExchangeServer.KRAKEN,
            ServerAutoSelector.cryptoCandidates(
                statuses, ExchangeServer.KRAKEN
            ).first()
        )
        // Preferred offline hole auto best-e change
        assertEquals(
            ExchangeServer.BINANCE,
            ServerAutoSelector.cryptoCandidates(
                statuses, ExchangeServer.OKX
            ).first()
        )
        // Median cross-check: outlier server bad
        val picked = ServerAutoSelector.pickMedianServer(
            listOf(
                ExchangeServer.BINANCE to 100.0,
                ExchangeServer.KRAKEN to 100.1,
                ExchangeServer.OKX to 130.0
            )
        )
        assertTrue(picked == ExchangeServer.BINANCE ||
            picked == ExchangeServer.KRAKEN)
        assertEquals(100.1, ServerAutoSelector.medianPrice(
            listOf(100.0, 100.1, 130.0))!!, 0.001)
        assertNull(ServerAutoSelector.pickMedianServer(emptyList()))
    }

    @Test
    fun v18AutoSwitchStateAndHonestNote() {
        // Screen-e BTC OTC 5m, current EUR/USD Live 1m -> sob change
        val switched = AutoSwitch.apply(
            QuotexAsset.EURUSD, QuotexExpiry.M1, false,
            ScreenDetection(QuotexAsset.BTCUSD, QuotexExpiry.M5, true, null)
        )
        assertEquals(QuotexAsset.BTCUSD, switched.asset)
        assertEquals(QuotexExpiry.M5, switched.expiry)
        assertTrue(switched.isOtc)
        assertTrue(switched.changed)
        assertTrue(switched.pairDetected)
        assertTrue(switched.noteBangla.contains("auto change"))
        // Pair na mille ager pair, honest note, fake claim na
        val kept = AutoSwitch.apply(
            QuotexAsset.EURUSD, QuotexExpiry.M1, true,
            ScreenDetection(null, null, null, null)
        )
        assertEquals(QuotexAsset.EURUSD, kept.asset)
        assertFalse(kept.changed)
        assertFalse(kept.pairDetected)
        assertTrue(kept.noteBangla.contains("pora jayni"))
        // Ek-i pair hole change na
        val same = AutoSwitch.apply(
            QuotexAsset.EURUSD, QuotexExpiry.M1, true,
            ScreenDetection(QuotexAsset.EURUSD, QuotexExpiry.M1, true, null)
        )
        assertFalse(same.changed)
        assertTrue(same.noteBangla.contains("milche"))
    }

    // ---------- v1.9 pair/server cycle + notun indicator ----------

    @Test
    fun v19PairCycleWrap() {
        val entries = QuotexAsset.entries
        // Dane (▶) porer pair, bame (◀) ager pair
        assertEquals(
            entries[1], PairCycle.cycle(entries[0], 1)
        )
        assertEquals(
            entries[0], PairCycle.cycle(entries[1], -1)
        )
        // Sesh theke dane gele ghure prothome, prothom theke
        // bame gele seshe — atke jabe na
        assertEquals(
            entries.first(), PairCycle.cycle(entries.last(), 1)
        )
        assertEquals(
            entries.last(), PairCycle.cycle(entries.first(), -1)
        )
        // Pura ghure ele ager pair-ei fire ashe
        var asset = QuotexAsset.EURUSD
        repeat(entries.size) { asset = PairCycle.cycle(asset, 1) }
        assertEquals(QuotexAsset.EURUSD, asset)
    }

    @Test
    fun v19ServerCycleAndPin() {
        // Crypto: server cycle + manual pin ON
        val cycled = PairServerCycle.cycleServer(
            QuotexAsset.BTCUSD, ExchangeServer.BINANCE, 1, emptyList()
        )
        assertTrue(cycled.server != ExchangeServer.BINANCE)
        assertTrue(cycled.manualServerPin)
        assertTrue(cycled.noteBangla.contains("Server change"))
        // Pura cycle ghure ager server-e fire ashe
        var server = ExchangeServer.BINANCE
        repeat(ExchangeServer.entries.size) {
            server = ServerCycle.cycle(server, 1, emptyList())
        }
        assertEquals(ExchangeServer.BINANCE, server)
        // Forex: server ektai, fake naam na, pin-o na
        val forex = PairServerCycle.cycleServer(
            QuotexAsset.EURUSD, ExchangeServer.KRAKEN, 1, emptyList()
        )
        assertEquals(ExchangeServer.KRAKEN, forex.server)
        assertFalse(forex.manualServerPin)
        assertTrue(forex.noteBangla.contains("Yahoo Finance"))
        assertTrue(forex.noteBangla.contains("biquote.io"))
        assertFalse(ServerCycle.canCycle(QuotexAsset.GOLD))
        assertTrue(ServerCycle.canCycle(QuotexAsset.ETHUSD))
        // Card-er server line: crypto-te ⟳, pin hole 📌, forex-e na
        val line = ServerCycle.serverLine(
            QuotexAsset.BTCUSD, ExchangeServer.BINANCE, true
        )
        assertTrue(line.contains("Binance"))
        assertTrue(line.contains("📌"))
        assertTrue(line.contains("⟳"))
        val forexLine = ServerCycle.serverLine(
            QuotexAsset.EURUSD, ExchangeServer.KRAKEN, false
        )
        assertTrue(forexLine.contains("Biquote/Yahoo"))
        assertFalse(forexLine.contains("⟳"))
    }

    @Test
    fun v19PairCycleStateSync() {
        // Card theke pair bodlale settings-er asset bodlay —
        // Quotex tab eki settings pore, tai sync thake
        val statuses = listOf(
            ServerStatus(ExchangeServer.OKX, online = true, pingMs = 40),
            ServerStatus(ExchangeServer.BINANCE, online = true, pingMs = 90)
        )
        // EUR/USD theke dane GBP/USD (forex, server Yahoo)
        val forex = PairServerCycle.cyclePair(
            QuotexAsset.EURUSD, ExchangeServer.KRAKEN, false, 1, statuses
        )
        assertEquals(QuotexAsset.GBPUSD, forex.asset)
        assertTrue(forex.noteBangla.contains("Pair change"))
        assertTrue(forex.noteBangla.contains("Yahoo"))
        // EUR/GBP theke dane BTC/USD: best online server auto (OKX)
        val crypto = PairServerCycle.cyclePair(
            QuotexAsset.EURGBP, ExchangeServer.KRAKEN, false, 1, statuses
        )
        assertEquals(QuotexAsset.BTCUSD, crypto.asset)
        assertEquals(ExchangeServer.OKX, crypto.server)
        // Manual pin thakle pair bodlaleo user-er server-i thake
        val pinned = PairServerCycle.cyclePair(
            QuotexAsset.BTCUSD, ExchangeServer.BITSTAMP, true, 1, statuses
        )
        assertEquals(QuotexAsset.ETHUSD, pinned.asset)
        assertEquals(ExchangeServer.BITSTAMP, pinned.server)
        assertTrue(pinned.manualServerPin)
    }

    @Test
    fun v19IndicatorsMirrorAndDirection() {
        val up = upCandles()
        val down = mirrored(up)
        val upResult = V19Indicators.evaluate(up)
        val downResult = V19Indicators.evaluate(down)
        assertTrue("v19 up ${upResult.score}", upResult.score > 10)
        assertTrue("v19 down ${downResult.score}", downResult.score < -10)
        assertTrue(
            "v19 magnitude up=${upResult.score} down=${downResult.score}",
            abs(abs(upResult.score) - abs(downResult.score)) <= 25
        )
        // 6ta indicator-er karon-i ache
        val names = upResult.reasons.map { it.name }
        assertTrue(names.any { it.startsWith("MFI") })
        assertTrue(names.any { it.startsWith("Aroon") })
        assertTrue(names.any { it.startsWith("Donchian") })
        assertTrue(names.any { it.startsWith("Keltner") })
        assertTrue(names.any { it.startsWith("Vortex") })
        assertTrue(names.any { it.startsWith("TRIX") })
        // Volume na thakle MFI fake na: score 0 + honest karon
        val noVol = up.map { it.copy(volume = 0.0) }
        assertNull(V19Indicators.mfi(noVol))
        val noVolReasons = V19Indicators.evaluate(noVol).reasons
        assertTrue(
            noVolReasons.first { it.name.startsWith("MFI") }
                .explanationBangla.contains("fake volume")
        )
        // Flat market-e v1.9 score 0-r kache, ek dike jhuke na
        val flat = (0 until 160).map { i ->
            Candle(i * 60L, 100.0, 100.0, 100.0, 100.0, 0.0)
        }
        val flatScore = V19Indicators.evaluate(flat).score
        assertTrue("v19 flat $flatScore", abs(flatScore) <= 10)
        // Full score-eo mirror thik thake (calibration/bias regression)
        val fullUp = AnalysisEngine.scoreCandles(up, QuantConfig()).first
        val fullDown = AnalysisEngine.scoreCandles(down, QuantConfig()).first
        assertTrue("full up $fullUp", fullUp > 14)
        assertTrue("full down $fullDown", fullDown < -14)
        assertTrue(
            "full magnitude up=$fullUp down=$downResult",
            abs(abs(fullUp) - abs(fullDown)) <= 18
        )
    }

    @Test
    fun v20NotunServerCycleLiveLine() {
        // v3.7: 22 ager + 5 notun live-test server (Toobit/
        // Ourbit/Bitunix/Deepcoin/Coinstore) = 27 server
        assertEquals(27, ExchangeServer.entries.size)
        val order = ServerAutoSelector.cryptoDefaultOrder
        assertEquals(27, order.distinct().size)
        listOf(
            ExchangeServer.BITFINEX, ExchangeServer.GEMINI,
            ExchangeServer.CRYPTOCOM, ExchangeServer.BINGX,
            ExchangeServer.WHITEBIT, ExchangeServer.DERIBIT,
            ExchangeServer.LBANK, ExchangeServer.XT,
            ExchangeServer.POLONIEX, ExchangeServer.WOOX,
            ExchangeServer.BLOFIN, ExchangeServer.TOOBIT,
            ExchangeServer.OURBIT, ExchangeServer.BITUNIX,
            ExchangeServer.DEEPCOIN, ExchangeServer.COINSTORE
        ).forEach { assertTrue(order.contains(it)) }
        // Cycle notun server diyeo ghure ashe
        val statuses = ExchangeServer.entries.map {
            ServerStatus(it, online = true, pingMs = 100)
        }
        var cur = ExchangeServer.BINANCE
        val seen = mutableSetOf<ExchangeServer>()
        repeat(27) {
            cur = ServerCycle.cycle(cur, 1, statuses)
            seen.add(cur)
        }
        assertEquals(27, seen.size)
        // Card server line-e live status dekhabe
        val line = ServerCycle.serverLine(
            QuotexAsset.BTCUSD, ExchangeServer.BITFINEX, false
        )
        assertTrue(line.contains("Bitfinex"))
        assertFalse(line.contains("🟢")) // v3.0: status na jene green dot na
    }

    @Test
    fun v22IndicatorsMirrorDirectionAndHonestVolume() {
        val up = upCandles()
        val down = mirrored(up)
        val upResult = V22Indicators.evaluate(up)
        val downResult = V22Indicators.evaluate(down)
        assertTrue("v22 up ${upResult.score}", upResult.score > 10)
        assertTrue("v22 down ${downResult.score}", downResult.score < -10)
        assertTrue(
            "v22 magnitude up=${upResult.score} down=${downResult.score}",
            abs(abs(upResult.score) - abs(downResult.score)) <= 30
        )
        // 12ta notun indicator-er karon-i ache
        val names = upResult.reasons.map { it.name }
        listOf(
            "VWAP Band", "Volume Delta", "Liquidity Sweep",
            "Squeeze Momentum", "Hull MA", "Fisher Transform",
            "Elder Ray", "KST", "Coppock", "WaveTrend", "TSI", "DPO"
        ).forEach { prefix ->
            assertTrue(
                "missing $prefix in $names",
                names.any { it.startsWith(prefix) }
            )
        }
        // Volume na thakle VWAP Band + Volume Delta score 0 honest
        val noVol = up.map { it.copy(volume = 0.0) }
        assertNull(V22Indicators.vwapBandPosition(noVol))
        assertNull(V22Indicators.volumeDeltaRatio(noVol))
        val noVolReasons = V22Indicators.evaluate(noVol).reasons
        assertTrue(
            noVolReasons.first { it.name.startsWith("VWAP Band") }
                .explanationBangla.contains("fake volume")
        )
        assertTrue(
            noVolReasons.first { it.name.startsWith("Volume Delta") }
                .explanationBangla.contains("score 0")
        )
        // Flat market-e score 0-r kache, ek dike jhuke na
        val flat = (0 until 160).map { i ->
            Candle(i * 60L, 100.0, 100.0, 100.0, 100.0, 0.0)
        }
        val flatScore = V22Indicators.evaluate(flat).score
        assertTrue("v22 flat $flatScore", abs(flatScore) <= 10)
        // Full score-eo mirror + calibration thik thake
        val fullUp = AnalysisEngine.scoreCandles(up, QuantConfig()).first
        val fullDown = AnalysisEngine.scoreCandles(down, QuantConfig()).first
        assertTrue("full up $fullUp", fullUp > 14)
        assertTrue("full down $fullDown", fullDown < -14)
        assertTrue(
            "full magnitude up=$fullUp down=$fullDown",
            abs(abs(fullUp) - abs(fullDown)) <= 18
        )
        // Mot indicator karon 30+ (ager + v1.6 + v1.9 + v2.2)
        val allReasons = AnalysisEngine.scoreCandles(up, QuantConfig()).second
        assertTrue(
            "indicator count ${allReasons.size}",
            allReasons.size >= 30
        )
    }

    @Test
    fun v22SentimentParseScoreCapAndHonestSkip() {
        // Parse: alternative.me + Binance + Bybit + OI history
        assertEquals(
            72,
            V22Sentiment.parseFearGreed(
                "{\"data\":[{\"value\":\"72\",\"value_classification\":\"Greed\"}]}"
            )
        )
        assertEquals(
            0.0001,
            V22Sentiment.parseBinanceFunding(
                "{\"symbol\":\"BTCUSDT\",\"lastFundingRate\":\"0.00010000\"}"
            )!!, 1e-9
        )
        assertEquals(
            -0.0002,
            V22Sentiment.parseBybitFunding(
                "{\"result\":{\"list\":[{\"fundingRate\":\"-0.0002\"}]}}"
            )!!, 1e-9
        )
        val oi = V22Sentiment.parseOiChangePct(
            "[{\"sumOpenInterest\":\"1000\"},{\"sumOpenInterest\":\"1050\"}]"
        )
        assertEquals(5.0, oi!!, 1e-9)
        // Data na thakle adjustment 0 + honest karon, fake na
        val none = V22Sentiment.combine(null, null, null, 1.0, "test")
        assertEquals(0, none.adjustment)
        assertTrue(
            none.reasons.all {
                it.explanationBangla.contains("fake")
            }
        )
        // Extreme holeo cap ±4-r beshi na
        val extreme = V22Sentiment.combine(0, -0.01, 50.0, 5.0, "test")
        assertTrue("cap ${extreme.adjustment}", extreme.adjustment in -4..4)
        val extremeDown = V22Sentiment.combine(100, 0.01, 50.0, -5.0, "test")
        assertTrue(
            "cap down ${extremeDown.adjustment}",
            extremeDown.adjustment in -4..4
        )
        // Funding positive beshi = long crowded = negative chap
        assertTrue(V22Sentiment.fundingScore(0.001) < 0)
        assertTrue(V22Sentiment.fundingScore(-0.001) > 0)
        // OI barle price-er dik confirm
        assertTrue(V22Sentiment.oiScore(4.0, 1.0) > 0)
        assertTrue(V22Sentiment.oiScore(4.0, -1.0) < 0)
    }

    @Test
    fun v22OverlayToggleIconPageIcon() {
        // Gol icon tap -> page khulbe
        assertTrue(OverlayToggle.onIconTap(expanded = false, scanning = false))
        // Page-er uporer button -> gol icon
        assertFalse(OverlayToggle.onCollapseButton())
        // Abar tap -> abar page (toggle loop)
        assertTrue(
            OverlayToggle.onIconTap(
                expanded = OverlayToggle.onCollapseButton(),
                scanning = false
            )
        )
        // Scanning-er somoy icon tap-e state bodlabe na
        assertFalse(OverlayToggle.onIconTap(expanded = false, scanning = true))
        // Chhoto movement tap, boro movement drag (✕-te neya)
        assertFalse(OverlayToggle.isDrag(3f, 4f, 30))
        assertTrue(OverlayToggle.isDrag(40f, 0f, 30))
        assertTrue(OverlayToggle.isDrag(0f, -40f, 30))
    }

    @Test
    fun v24BounceMomentumAndMirror() {
        // Downtrend-er sheshe green bounce: score ager moto extreme
        // SELL-e atke thakbe na, CENTER-er dike uthbe. Mirror
        // (uptrend-e red pullback) ulta-ta hobe — soman niyom.
        val downBounce = (0 until 160).map { i ->
            val base = if (i < 150) 220.0 - i * 0.35
                else 220.0 - 150 * 0.35 + (i - 149) * 0.9
            Candle(i * 60L, base, base + 0.7, base - 0.9, base - 0.2, 0.0)
        }
        val bounceScore =
            AnalysisEngine.scoreCandles(downBounce, QuantConfig()).first
        val pureDown = downCandles().map { it.copy(volume = 0.0) }
        val pureDownScore =
            AnalysisEngine.scoreCandles(pureDown, QuantConfig()).first
        assertTrue(
            "bounce $bounceScore pureDown $pureDownScore",
            bounceScore > pureDownScore + 5
        )
        val pullback = mirrored(downBounce)
        val pullbackScore =
            AnalysisEngine.scoreCandles(pullback, QuantConfig()).first
        assertTrue(
            "mirror bounce $bounceScore pullback $pullbackScore",
            abs(bounceScore + pullbackScore) <= 18
        )
        // Uptrend-e BUY, downtrend-e SELL ekhono ashe
        assertTrue(
            AnalysisEngine.scoreCandles(upCandles(), QuantConfig()).first > 14
        )
        assertTrue(
            AnalysisEngine.scoreCandles(downCandles(), QuantConfig()).first < -14
        )
    }

    @Test
    fun v24EntryTimeText() {
        // Candle shuru (into 5s): ekhon nao
        assertTrue(
            V16Indicators.entryTimeText(QuotexSignal.CALL, 60, 6005)
                .contains("Ekhon nao")
        )
        // Majhkhane: opekkha + baki second
        val mid = V16Indicators.entryTimeText(QuotexSignal.PUT, 60, 6030)
        assertTrue(mid.contains("close-e nao") && mid.contains("30s"))
        // Close-er kache: ekhon nao
        assertTrue(
            V16Indicators.entryTimeText(QuotexSignal.CALL, 60, 6057)
                .contains("Ekhon nao")
        )
        // WAIT hole sobsomoy opekkha
        assertTrue(
            V16Indicators.entryTimeText(QuotexSignal.WAIT, 60, 6005)
                .contains("Opekkha")
        )
    }

    @Test
    fun v24ScreenChartRecentWeight() {
        // Dan dik green, bam dik red: recent bias positive hobe
        val w = 200; val h = 200
        val pixels = IntArray(w * h) { idx ->
            val x = idx % w; val y = idx / w
            when {
                y < 30 || y > 130 -> 0xFF101820.toInt()
                x < w / 2 -> 0xFFFF3040.toInt()
                else -> 0xFF00C853.toInt()
            }
        }
        val a = ChartPixelAnalyzer.analyzePixels(pixels, w, h)
        assertTrue("recentBias ${a.recentBias}", a.recentBias > 50)
        assertTrue("chartScore ${a.chartScore}", a.chartScore > 0)
        // Mirror: dan dik red hole ulta
        val pixels2 = IntArray(w * h) { idx ->
            val x = idx % w; val y = idx / w
            when {
                y < 30 || y > 130 -> 0xFF101820.toInt()
                x < w / 2 -> 0xFF00C853.toInt()
                else -> 0xFFFF3040.toInt()
            }
        }
        val b = ChartPixelAnalyzer.analyzePixels(pixels2, w, h)
        assertTrue("mirror chartScore ${b.chartScore}", b.chartScore < 0)
        assertTrue(abs(a.chartScore + b.chartScore) <= 5)
    }

    @Test
    fun v24RenkoAndDailyReport() {
        val up = V22Indicators.renkoTrend(upCandles())
        val down = V22Indicators.renkoTrend(downCandles())
        assertTrue("renko up $up", (up ?: 0) > 0)
        assertTrue("renko down $down", (down ?: 0) < 0)
        val now = System.currentTimeMillis()
        val journal = listOf(
            JournalEntry(
                "1", "EUR/USD", "CALL", "1m", false, 62, 1.1, 80.0,
                100.0, "WIN", now
            ),
            JournalEntry(
                "2", "EUR/USD", "PUT", "1m", false, 62, 1.1, 80.0,
                100.0, "LOSS", now
            )
        )
        val daily = com.example.data.JournalStats.dailyReportText(journal, now)
        assertTrue(daily.contains("Win 1") && daily.contains("Loss 1"))
        assertTrue(daily.contains("-$20.00") || daily.contains("20.00"))
    }

    @Test
    fun v25DirectionBuySellCenterTakeGateAlada() {
        // Score +20 (Sure ~57) threshold 62: direction BUY dekhabe,
        // kintu take gate WAIT + karon thakbe (fake take na)
        val buy = autoDecision(20, 20, highSureMode = true, highSureThreshold = 62)
        assertEquals(QuotexSignal.CALL, buy.directionSignal)
        assertEquals(QuotexSignal.WAIT, buy.signal)
        assertTrue(buy.waitReasonBangla!!.contains("threshold"))
        // Mirror SELL
        val sell = autoDecision(-20, -20, highSureMode = true, highSureThreshold = 62)
        assertEquals(QuotexSignal.PUT, sell.directionSignal)
        assertEquals(QuotexSignal.WAIT, sell.signal)
        // Flat CENTER
        val flat = autoDecision(-5, -5, highSureMode = true, highSureThreshold = 62)
        assertEquals(QuotexSignal.WAIT, flat.directionSignal)
        assertEquals(-5, flat.finalScore)
        // Strong score: direction + take dui-i BUY
        val strong = autoDecision(45, 45, highSureMode = true, highSureThreshold = 62)
        assertEquals(QuotexSignal.CALL, strong.directionSignal)
        assertEquals(QuotexSignal.CALL, strong.signal)
        // Boundary ±7 symmetric (v2.7 ek server transition audit)
        assertEquals(
            QuotexSignal.CALL,
            autoDecision(7, 7).directionSignal
        )
        assertEquals(
            QuotexSignal.PUT,
            autoDecision(-7, -7).directionSignal
        )
        assertEquals(
            QuotexSignal.WAIT,
            autoDecision(6, 6).directionSignal
        )
        assertEquals(
            QuotexSignal.WAIT,
            autoDecision(-6, -6).directionSignal
        )
        // Entry line: direction BUY kintu Sure kom -> baron clear
        val t = V16Indicators.entryTimeText(
            QuotexSignal.WAIT, 60, 30, QuotexSignal.CALL
        )
        assertTrue(t.contains("Strong na") && t.contains("nio na"))
    }

    @Test
    fun v26UnreadableScreenChartBuyLukabeNa() {
        // Indicator +30, candle chart +30, kintu screen chart pora
        // jayni (score 0, green/red 0) — age 0 weight-e score
        // +18-e neme jeto, ekhon asol chart score diye BUY thakbe
        val analysis = QuotexAnalysis(
            asset = QuotexAsset.BTCUSD, expiry = QuotexExpiry.M1,
            isOtc = false, price = 100.0, signal = QuotexSignal.WAIT,
            confidencePct = 55, score = 30, dataSource = "test",
            reasons = emptyList(), support = 90.0, resistance = 110.0,
            indicatorScore = 30, chartScore = 30,
            updatedAtMs = System.currentTimeMillis()
        )
        val unreadable = ScreenChartAnalysis(
            0, 0, 0, 0, 0, null, null, null, "pora jayni"
        )
        val v = combineVerdict(analysis, unreadable)
        assertEquals(30, v.combinedScore)
        assertEquals(QuotexSignal.CALL, v.directionSignal)
        // Mirror SELL
        val sellAnalysis = analysis.copy(
            indicatorScore = -30, chartScore = -30, score = -30
        )
        val sv = combineVerdict(sellAnalysis, unreadable)
        assertEquals(-30, sv.combinedScore)
        assertEquals(QuotexSignal.PUT, sv.directionSignal)
        // Readable screen chart hole setai weight pabe
        val readable = ScreenChartAnalysis(
            -50, 20, 80, -60, -40, null, null, null, "red beshi"
        )
        val rv = combineVerdict(analysis, readable)
        assertTrue(rv.combinedScore < 30)
    }

    @Test
    fun v27EkServerTransitionBuyCenterSell() {
        // Ek server-e candle by candle: score upor -> BUY,
        // majhe -> CENTER, niche -> SELL, abar upor -> BUY.
        // Kono direction hariye jabe na, symmetric.
        val seq = listOf(20, 8, 3, -3, -8, -20, -3, 3, 12)
        val dirs = seq.map { autoDecision(it, it).directionSignal }
        assertEquals(
            listOf(
                QuotexSignal.CALL, QuotexSignal.CALL,
                QuotexSignal.WAIT, QuotexSignal.WAIT,
                QuotexSignal.PUT, QuotexSignal.PUT,
                QuotexSignal.WAIT, QuotexSignal.WAIT,
                QuotexSignal.CALL
            ), dirs
        )
        // Screen chart: purano bam dik red beshi holeo dan dik
        // (recent) green hole chartScore upor dike ghore, mirror ulta
        val w = 200; val h = 200
        fun px(recentGreen: Boolean) = IntArray(w * h) { idx ->
            val x = idx % w; val y = idx / w
            when {
                y < 30 || y > 130 -> 0xFF101820.toInt()
                x >= w * 2 / 3 ->
                    if (recentGreen) 0xFF00C853.toInt()
                    else 0xFFFF3040.toInt()
                else ->
                    if (recentGreen) 0xFFFF3040.toInt()
                    else 0xFF00C853.toInt()
            }
        }
        val bounce = ChartPixelAnalyzer.analyzePixels(px(true), w, h)
        val drop = ChartPixelAnalyzer.analyzePixels(px(false), w, h)
        assertTrue("bounce ${bounce.chartScore}", bounce.chartScore > 0)
        assertTrue("drop ${drop.chartScore}", drop.chartScore < 0)
        assertTrue(abs(bounce.chartScore + drop.chartScore) <= 5)
    }

    @Test
    fun v28SellAtkeThakbeNaReversalGhorbe() {
        // Downtrend-er por shokto green candle ashle score
        // SELL theke CENTER/BUY dike ghurbe, atke thakbe na.
        // Mirror: uptrend-er por red candle-e ulta-ta.
        fun series(downFirst: Boolean, reversal: Int): List<Candle> {
            val out = mutableListOf<Candle>()
            var price = 100.0
            for (i in 0 until 160) {
                val step = if (downFirst) -0.18 else 0.18
                val open = price; price += step
                out.add(Candle(i * 60L, open, maxOf(open, price) + 0.25,
                    minOf(open, price) - 0.25, price, 1000.0))
            }
            for (j in 0 until reversal) {
                val step = if (downFirst) 0.85 else -0.85
                val open = price; price += step
                out.add(Candle((160 + j) * 60L, open,
                    maxOf(open, price) + 0.25,
                    minOf(open, price) - 0.25, price, 1500.0))
            }
            return out
        }
        fun finalScore(c: List<Candle>): Int {
            val ind = AnalysisEngine.scoreCandles(c, QuantConfig()).first
            val chart = ChartStructureAnalyzer.analyze(c).chartScore
            return autoDecision(ind, chart, chartWeight = 0.4).finalScore
        }
        val sellScore = finalScore(series(true, 0))
        val bounceScore = finalScore(series(true, 3))
        assertTrue("downtrend SELL $sellScore", sellScore <= -7)
        assertTrue(
            "bounce-e score ghurbe sell=$sellScore bounce=$bounceScore",
            bounceScore > sellScore + 15
        )
        val buyScore = finalScore(series(false, 0))
        val dropScore = finalScore(series(false, 3))
        assertTrue("uptrend BUY $buyScore", buyScore >= 7)
        assertTrue(
            "drop-e score ghurbe buy=$buyScore drop=$dropScore",
            dropScore < buyScore - 15
        )
        // Mirror magnitude kachakachi
        assertTrue(abs(bounceScore + dropScore) <= 20)
    }

    @Test
    fun v29BuyCandleScreenChartGhorbeMirror() {
        // GBP/USD screenshot 2026-12-29: bam/majhe boro red candle,
        // dan dike chhoto green buy candle — pixel area diye SELL
        // atke thakto. Column vote-e sesh candle score ghurabe.
        // Mirror: boro green + chhoto red sell candle ulta hobe.
        val w = 240; val h = 240
        fun px(buyLast: Boolean) = IntArray(w * h) { idx ->
            val x = idx % w; val y = idx / w
            val big = if (buyLast) 0xFFFF3040.toInt() else 0xFF00C853.toInt()
            val small = if (buyLast) 0xFF00C853.toInt() else 0xFFFF3040.toInt()
            when {
                y < 36 || y > 156 -> 0xFF101820.toInt()
                // sesh column-e chhoto candle (kom pixel area)
                x >= w * 7 / 8 && y in 80..110 -> small
                x >= w * 7 / 8 -> 0xFF101820.toInt()
                // baki chart boro candle body (beshi pixel area)
                else -> big
            }
        }
        val buy = ChartPixelAnalyzer.analyzePixels(px(true), w, h)
        val sell = ChartPixelAnalyzer.analyzePixels(px(false), w, h)
        assertTrue("buy candle recentBias ${buy.recentBias}", buy.recentBias > 0)
        assertTrue("sell candle recentBias ${sell.recentBias}", sell.recentBias < 0)
        assertTrue(
            "buy chartScore ghurbe ${buy.chartScore} vs sell ${sell.chartScore}",
            buy.chartScore > 0 && sell.chartScore < 0
        )
        assertTrue(abs(buy.chartScore + sell.chartScore) <= 6)
    }

    @Test
    fun v30TinyLastCandleInvisibleNaMirror() {
        // v3.0 cliff fix: sesh column-e khub chhoto green candle
        // (kom pixel) holeo recentBias BUY dike ghurbe, mirror ulta.
        val w = 240; val h = 240
        fun px(buyLast: Boolean) = IntArray(w * h) { idx ->
            val x = idx % w; val y = idx / w
            val big = if (buyLast) 0xFFFF3040.toInt() else 0xFF00C853.toInt()
            val small = if (buyLast) 0xFF00C853.toInt() else 0xFFFF3040.toInt()
            when {
                y < 36 || y > 156 -> 0xFF101820.toInt()
                x >= w * 22 / 24 && y in 92..100 -> small
                x >= w * 7 / 8 -> 0xFF101820.toInt()
                else -> big
            }
        }
        val buy = ChartPixelAnalyzer.analyzePixels(px(true), w, h)
        val sell = ChartPixelAnalyzer.analyzePixels(px(false), w, h)
        assertTrue("tiny buy recentBias ${buy.recentBias}", buy.recentBias > 0)
        assertTrue("tiny sell recentBias ${sell.recentBias}", sell.recentBias < 0)
        assertTrue(abs(buy.chartScore + sell.chartScore) <= 6)
    }

    @Test
    fun v31StrongScoreLalCandleGhurbeMirror() {
        // USD/CHF screenshot 2026-12-30: BUY Score +44 Sure 65%,
        // porer candle lal kintu direction ghurto na. Ekhon
        // strong base + shokto lal candle = CENTER/SELL direction,
        // mirror-e strong SELL + shokto green = CENTER/BUY.
        val strongBuy = autoDecision(60, 55, chartWeight = 0.5,
            recentFlipScore = 60)
        val redFlip = autoDecision(60, 55, chartWeight = 0.5,
            recentFlipScore = -70)
        assertTrue("strong BUY ${strongBuy.finalScore}",
            strongBuy.directionSignal == QuotexSignal.CALL)
        assertTrue("lal candle ghore ${redFlip.finalScore}",
            redFlip.finalScore < strongBuy.finalScore - 40)
        assertTrue("lal candle BUY na ${redFlip.finalScore}",
            redFlip.directionSignal != QuotexSignal.CALL)
        val strongSell = autoDecision(-60, -55, chartWeight = 0.5,
            recentFlipScore = -60)
        val greenFlip = autoDecision(-60, -55, chartWeight = 0.5,
            recentFlipScore = 70)
        assertTrue("strong SELL ${strongSell.finalScore}",
            strongSell.directionSignal == QuotexSignal.PUT)
        assertTrue("green candle ghore ${greenFlip.finalScore}",
            greenFlip.finalScore > strongSell.finalScore + 40)
        assertTrue("green candle SELL na ${greenFlip.finalScore}",
            greenFlip.directionSignal != QuotexSignal.PUT)
        // Mirror magnitude soman
        assertTrue(abs(redFlip.finalScore + greenFlip.finalScore) <= 2)
        assertTrue(abs(strongBuy.finalScore + strongSell.finalScore) <= 2)
        // Majhari lal candle: score kome kintu ekbare ultay na
        val midRed = autoDecision(60, 55, chartWeight = 0.5,
            recentFlipScore = -35)
        assertTrue("majhari lal ${midRed.finalScore}",
            midRed.finalScore in 0..20)
        // Candle series diyeo: uptrend + 1 shokto lal candle
        fun series(upFirst: Boolean, reversal: Int): List<Candle> {
            val out = mutableListOf<Candle>()
            var price = 100.0
            for (i in 0 until 160) {
                val step = if (upFirst) 0.18 else -0.18
                val open = price; price += step
                out.add(Candle(i * 60L, open, maxOf(open, price) + 0.25,
                    minOf(open, price) - 0.25, price, 1000.0))
            }
            for (j in 0 until reversal) {
                val step = if (upFirst) -0.85 else 0.85
                val open = price; price += step
                out.add(Candle((160 + j) * 60L, open,
                    maxOf(open, price) + 0.25,
                    minOf(open, price) - 0.25, price, 1500.0))
            }
            return out
        }
        fun finalScore(c: List<Candle>): Int {
            val ind = AnalysisEngine.scoreCandles(c, QuantConfig()).first
            val chart = ChartStructureAnalyzer.analyze(c).chartScore
            return autoDecision(ind, chart, chartWeight = 0.4,
                recentFlipScore = RecentFlip.fromCandles(c)).finalScore
        }
        val buy = finalScore(series(true, 0))
        val oneRed = finalScore(series(true, 1))
        val threeRed = finalScore(series(true, 3))
        assertTrue("uptrend BUY $buy", buy >= 7)
        assertTrue("1 lal candle ghore buy=$buy oneRed=$oneRed",
            oneRed < buy - 20)
        assertTrue("3 lal candle SELL/CENTER $threeRed", threeRed <= 0)
        val sell = finalScore(series(false, 0))
        val oneGreen = finalScore(series(false, 1))
        assertTrue("downtrend SELL $sell", sell <= -7)
        assertTrue("1 green candle ghore sell=$sell oneGreen=$oneGreen",
            oneGreen > sell + 20)
    }

    @Test fun v32SignalQuality() {
        fun analysis(score:Int, dir:QuotexSignal, sig:QuotexSignal, sure:Int) =
            QuotexAnalysis(QuotexAsset.EURUSD, QuotexExpiry.M1, false, 1.1,
                sig, sure, score, "test",
                listOf(IndicatorReason("EMA Trend","",if(score>=0)1 else -1,""),
                    IndicatorReason("RSI","",if(score>=0)1 else -1,""),
                    IndicatorReason("MACD","",if(score>=0)-1 else 1,"")),
                1.09, 1.11, directionSignal = dir, updatedAtMs = 1L)
        val strong = SignalQualityEngine.evaluate(
            analysis(50, QuotexSignal.CALL, QuotexSignal.CALL, 65))
        assertTrue(strong.strengthLabel.contains("Shokto"))
        assertTrue(strong.confirmations >= 1)
        assertTrue(strong.filterPassed)
        assertTrue(strong.smartSummary.contains("guarantee na"))
        val weak = SignalQualityEngine.evaluate(
            analysis(-10, QuotexSignal.PUT, QuotexSignal.WAIT, 52))
        assertTrue(weak.strengthLabel == "Durbol")
        assertTrue(!weak.filterPassed)
        assertTrue(weak.riskLabel != "Kom")
        val center = SignalQualityEngine.evaluate(
            analysis(0, QuotexSignal.WAIT, QuotexSignal.WAIT, 50))
        assertTrue(center.strengthLabel.contains("CENTER"))
    }

    @Test fun v33StrongTools() {
        assertTrue(V33.freshness(5_000).contains("fresh"))
        assertTrue(V33.freshness(200_000).contains("purano"))
        assertTrue(V33.signalExpired(120_000, 60))
        assertTrue(!V33.signalExpired(30_000, 60))
        val q = V33.qualityScore(65, 6, 6, true, 50)
        assertTrue("quality $q", q in 80..100)
        assertTrue(V33.qualityScore(50, 0, 6, false, 0) < q)
        assertTrue(V33.srZone(1.12, 1.09, 1.11).contains("breakout"))
        assertTrue(V33.srZone(1.08, 1.09, 1.11).contains("breakdown"))
        assertTrue(V33.srZone(1.10, 1.09, 1.11).contains("Majher"))
        assertTrue(kotlin.math.abs(V33.breakevenWinRate(80.0) - 55.56) < 0.1)
        assertTrue(V33.priceAlertHit(1.10, true, 1.11))
        assertTrue(!V33.priceAlertHit(1.10, true, 1.09))
        assertTrue(V33.priceAlertHit(1.10, false, 1.09))
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, stake: Double = 10.0) = JournalEntry(
            ts.toString(), "EUR/USD", "CALL", "1m", false, 62, 1.1, 80.0,
            stake, result, ts)
        val entries = listOf(entry("WIN", now - 3000), entry("LOSS", now - 2000),
            entry("LOSS", now - 1000))
        val st = V33.journalStats(entries, now)
        assertTrue(st.todayCount == 3 && st.todayWin == 1 && st.todayLoss == 2)
        assertTrue(kotlin.math.abs(st.todayNet - -12.0) < 0.01)
        assertTrue(st.maxDrawdown >= 20.0)
        assertTrue(st.consecLoss == 2)
        assertTrue(!st.overtrading)
        val many = (1..10).map { entry("PENDING", now - it * 1000L) }
        assertTrue(V33.journalStats(many, now).overtrading)
        assertTrue(V33.isDuplicate(many, "EUR/USD", "CALL", now, 60_000))
        assertTrue(!V33.isDuplicate(entries, "EUR/USD", "CALL", now, 60_000))
        assertTrue(V33.journalCsv(entries).contains("EUR/USD"))
        assertTrue(V33.sessionClock(now).contains("Dubai"))
        assertTrue(V33.abnormalMove(60).contains("Hothat"))
    }

    @Test fun v34FlipSmoothNoJumpTrail() {
        // Chhoto flip-e score laf dibe na (age +57 -> +29 hoto)
        val base = autoDecision(60, 55, chartWeight = 0.5, recentFlipScore = 0)
        val tinyRed = autoDecision(60, 55, chartWeight = 0.5, recentFlipScore = -2)
        assertTrue("tiny flip laf na base=${base.finalScore} tiny=${tinyRed.finalScore}",
            base.finalScore - tinyRed.finalScore in 0..6)
        assertTrue(tinyRed.directionSignal == QuotexSignal.CALL)
        val tinyGreen = autoDecision(-60, -55, chartWeight = 0.5, recentFlipScore = 2)
        assertTrue("mirror tiny ${tinyGreen.finalScore}",
            abs(tinyRed.finalScore + tinyGreen.finalScore) <= 2)
        // Shokto flip-e ager motoi ghore
        val strongRed = autoDecision(60, 55, chartWeight = 0.5, recentFlipScore = -70)
        assertTrue(strongRed.directionSignal != QuotexSignal.CALL)
        val strongGreen = autoDecision(-60, -55, chartWeight = 0.5, recentFlipScore = 70)
        assertTrue(strongGreen.directionSignal != QuotexSignal.PUT)
        // Score flip barar sathe mosrin bhabe kome (monotonic)
        var prev = Int.MAX_VALUE
        for (f in listOf(20, 0, -10, -20, -35, -50, -70)) {
            val sc = autoDecision(60, 55, chartWeight = 0.5, recentFlipScore = f).finalScore
            assertTrue("monotonic f=$f sc=$sc prev=$prev", sc <= prev)
            prev = sc
        }
        // Signal trail: bodol record, duplicate na, cap
        var trail = emptyList<SignalTrailEntry>()
        fun e(dir: QuotexSignal, t: Long, pair: String = "EUR/USD") =
            SignalTrailEntry(pair, dir, 10, 55, t)
        trail = SignalTrailLogic.append(trail, e(QuotexSignal.CALL, 1))
        trail = SignalTrailLogic.append(trail, e(QuotexSignal.CALL, 2))
        assertTrue(trail.size == 1)
        trail = SignalTrailLogic.append(trail, e(QuotexSignal.WAIT, 3))
        trail = SignalTrailLogic.append(trail, e(QuotexSignal.PUT, 4))
        assertTrue(trail.map { it.directionLabel } == listOf("BUY", "CENTER", "SELL"))
        trail = SignalTrailLogic.append(trail, e(QuotexSignal.PUT, 5, "BTC/USD"))
        assertTrue(trail.size == 4)
        var big = emptyList<SignalTrailEntry>()
        for (i in 0 until 40) {
            big = SignalTrailLogic.append(big,
                e(if (i % 2 == 0) QuotexSignal.CALL else QuotexSignal.PUT, i.toLong()))
        }
        assertTrue(big.size == 30)
    }

    @Test fun v35NewFeatures() {
        assertTrue(kotlin.math.abs(V35.stakeForRisk(1000.0, 2.0) - 20.0) < 0.01)
        assertTrue(V35.stakeForRisk(0.0, 2.0) == 0.0)
        assertTrue(V35.riskWarning(10.0).contains("beshi"))
        assertTrue(V35.goalProgressPct(50.0, 100.0) == 50)
        assertTrue(V35.goalProgressPct(10.0, 0.0) == 0)
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, sure: Int = 62) = JournalEntry(
            ts.toString(), "EUR/USD", "CALL", "1m", false, sure, 1.1, 80.0,
            10.0, result, ts)
        val entries = listOf(
            entry("WIN", now - 5000), entry("WIN", now - 4000),
            entry("WIN", now - 3000, 55), entry("LOSS", now - 2000),
            entry("WIN", now - 1000))
        val pf = V35.profitStats(entries)
        // gross win 4*8=32, gross loss 10 -> PF 3.2
        assertTrue(kotlin.math.abs(pf.profitFactor - 3.2) < 0.01)
        assertTrue(kotlin.math.abs(pf.avgWin - 8.0) < 0.01)
        val st = V35.streakStats(entries)
        assertTrue(st.bestWinStreak == 3 && st.currentStreak == 1 && st.currentIsWin)
        assertTrue(V35.sureBandAccuracy(entries).contains("60-65%"))
        assertTrue(V35.bestHour(entries).contains("best hour") ||
            V35.bestHour(entries).contains("data lagbe"))
        assertTrue(V35.entryGrade(3, 60).contains("next candle"))
        assertTrue(V35.entryGrade(45, 60).contains("valo"))
        assertTrue(V35.secondsLeftInMinute(0L) == 60)
        assertTrue(V35.overlapCountdown(now).contains("overlap"))
        val counts = V35.filterCounts(entries + entry("PENDING", now))
        assertTrue(counts["WIN"] == 4 && counts["PENDING"] == 1)
        assertTrue(V35.winsToRecover(16.0, 10.0, 80.0) == 2)
        assertTrue(V35.winsToRecover(0.0, 10.0, 80.0) == 0)
        assertTrue(V35.compoundSim(1000.0, 2.0, 30) > 1800.0)
        assertTrue(V35.tradePlan("BUY", "1m", 80.0, 10.0, 62).contains("BUY"))
    }

    @Test fun v36FullCheckFixes() {
        // Input sanitize: ekadhik dot holeo number pora jabe
        assertTrue(V35.sanitizeDecimal("1.2.3") == "1.23")
        assertTrue(V35.sanitizeDecimal("80..5") == "80.5")
        assertTrue(V35.sanitizeDecimal("abc") == "")
        assertTrue(V35.sanitizeDecimal("1.2.3").toDoubleOrNull() != null)
        // NaN/Infinity guard
        assertTrue(V35.stakeForRisk(Double.NaN, 2.0) == 0.0)
        assertTrue(V35.stakeForRisk(1000.0, Double.POSITIVE_INFINITY) == 0.0)
        assertTrue(V35.goalProgressPct(50.0, Double.NaN) == 0)
        assertTrue(V35.compoundSim(1000.0, -100.0, 30) == 0.0)
        assertTrue(V35.compoundSim(1000.0, -150.0, 30) == 0.0)
        assertTrue(V35.winsToRecover(1e9, 1.0, 1.0) <= 9999)
        // Profit factor: win ache loss nai -> infinity (0.00 na)
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long) = JournalEntry(
            ts.toString(), "EUR/USD", "CALL", "1m", false, 62, 1.1, 80.0,
            10.0, result, ts)
        val onlyWins = V35.profitStats(listOf(
            entry("WIN", now - 2000), entry("WIN", now - 1000)))
        assertTrue(onlyWins.profitFactor.isInfinite())
        val none = V35.profitStats(emptyList())
        assertTrue(none.profitFactor == 0.0 && none.decided == 0)
    }

    @Test fun v38BrainTools() {
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, signal: String = "CALL",
                  otc: Boolean = false, expiry: String = "1m") = JournalEntry(
            ts.toString() + signal, "EUR/USD", signal, expiry, otc, 62, 1.1,
            80.0, 10.0, result, ts)
        val entries = listOf(
            entry("WIN", now - 5000), entry("WIN", now - 4000),
            entry("LOSS", now - 3000, "PUT", otc = true),
            entry("WIN", now - 2000, "PUT"),
            entry("PENDING", now - 60000))
        // net = 8+8-10+8 = 14, decided 4 -> expectancy 3.5
        val exp = V38.expectancy(entries)
        assertTrue(kotlin.math.abs(exp.perTrade - 3.5) < 0.01)
        assertTrue(exp.decided == 4)
        assertTrue(V38.directionAccuracy(entries).contains("BUY: 2/2"))
        assertTrue(V38.directionAccuracy(entries).contains("SELL: 1/2"))
        assertTrue(V38.otcVsLiveAccuracy(entries).contains("OTC: 0/1"))
        assertTrue(V38.expiryAccuracy(entries).contains("1m: 3/4"))
        assertTrue(V38.sessionAccuracy(entries).contains("accuracy"))
        assertTrue(V38.weekdayAccuracy(entries).contains("best bar") ||
            V38.weekdayAccuracy(entries).contains("lagbe"))
        // Kelly: data kom hole -1, edge na thakle 0, cap 5%
        assertTrue(V38.kellyStakePct(entries, 80.0) == -1.0)
        val many = (1..20).map {
            entry(if (it <= 14) "WIN" else "LOSS", now - it * 1000L)
        }
        val kelly = V38.kellyStakePct(many, 80.0)
        assertTrue(kelly > 0 && kelly <= 5.0)
        val losing = (1..20).map {
            entry(if (it <= 5) "WIN" else "LOSS", now - it * 1000L)
        }
        assertTrue(V38.kellyStakePct(losing, 80.0) == 0.0)
        assertTrue(V38.survivalLosses(1000.0, 20.0) == 50)
        assertTrue(V38.survivalLosses(0.0, 20.0) == 0)
        assertTrue(V38.survivalText(100.0, 20.0).contains("chhoto"))
        // 55 win x8 - 45 loss x10 = 440-450 = -10
        assertTrue(kotlin.math.abs(
            V38.hundredTradeSim(55.0, 10.0, 80.0) + 10.0) < 0.01)
        assertTrue(V38.hundredTradeSim(Double.NaN, 10.0, 80.0) == 0.0)
        assertTrue(V38.pendingReminder(entries, now).contains("1-ta pending"))
        assertTrue(V38.pendingReminder(emptyList(), now).contains("nai"))
        val vol = V38.volumeStats(entries)
        assertTrue(kotlin.math.abs(vol.totalStake - 40.0) < 0.01)
        assertTrue(kotlin.math.abs(vol.biggestLoss - 10.0) < 0.01)
        assertTrue(V38.agreementText(20, 15).contains("ek-moto"))
        assertTrue(V38.agreementText(20, -15).contains("ulta"))
        assertTrue(V38.agreementText(0, 15).contains("flat"))
        assertTrue(V38.cooldownLeftSec(now, now) == 300)
        assertTrue(V38.cooldownLeftSec(now - 400000, now) == 0)
        assertTrue(V38.cooldownLeftSec(0, now) == 0)
    }

    @Test fun v39BrainTools2() {
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  payout: Double = 80.0, stake: Double = 10.0) = JournalEntry(
            ts.toString() + pair + result, pair, "CALL", "1m", false, 62,
            1.1, payout, stake, result, ts)
        val entries = listOf(
            entry("WIN", now - 500000), entry("WIN", now - 400000),
            entry("WIN", now - 300000),
            entry("LOSS", now - 200000, "GBP/USD", payout = 70.0),
            entry("LOSS", now - 100000, "GBP/USD", payout = 70.0),
            entry("LOSS", now - 50000, "GBP/USD", payout = 70.0, stake = 40.0))
        assertTrue(V39.pairAccuracy(entries).contains("Best pair: EUR/USD: 3/3"))
        assertTrue(V39.pairAccuracy(entries).contains("Worst: GBP/USD: 0/3"))
        assertTrue(V39.recentForm(entries).contains("50%"))
        assertTrue(V39.payoutBandAccuracy(entries).contains("80%+: 3/3"))
        assertTrue(V39.payoutBandAccuracy(entries).contains("80%-er kom: 0/3"))
        assertTrue(V39.stakeSizeAccuracy(entries).contains("Boro stake"))
        assertTrue(V39.afterResultAccuracy(entries).contains("Loss-er pore"))
        assertTrue(V39.tradeGap(entries).contains("Gar biroti"))
        assertTrue(V39.consistency(entries).contains("Consistency"))
        assertTrue(V39.bestWorstDay(entries).contains("Best din"))
        // win 50%, gar payout 75 -> lagbe 57.1, gap kom
        assertTrue(V39.breakevenGap(entries).contains("kom"))
        assertTrue(V39.consecLossChance(entries) == -1.0)
        val many = (1..20).map {
            entry(if (it <= 10) "WIN" else "LOSS", now - it * 60000L)
        }
        // lossP 0.5 ^5 = 3.125%
        assertTrue(kotlin.math.abs(V39.consecLossChance(many) - 3.125) < 0.01)
        assertTrue(V39.stakeJump(entries).contains("2.0x") ||
            V39.stakeJump(entries).contains("4.0x"))
        assertTrue(V39.dataReliability(entries).contains("khub kom"))
        assertTrue(V39.dataReliability(many).contains("motamuti"))
        assertTrue(V39.monthlyPlan(3000.0, 30.0).contains("100.00"))
        assertTrue(V39.monthlyPlan(0.0, 30.0).contains("dao"))
        assertTrue(V39.monthlyPlan(Double.NaN, 30.0).contains("dao"))
        assertTrue(V39.pairAccuracy(emptyList()).contains("lagbe"))
    }

    @Test fun v40BrainTools3() {
        val day = 86400000L
        val base = System.currentTimeMillis() - 10 * day
        fun entry(result: String, ts: Long, payout: Double = 80.0,
                  stake: Double = 10.0, sure: Int = 62) = JournalEntry(
            ts.toString() + result + sure, "EUR/USD", "CALL", "1m", false,
            sure, 1.1, payout, stake, result, ts)
        // Ek dine: LOSS, LOSS, LOSS, WIN -> 2 loss stop rule sesh 2 bad dibe
        val entries = listOf(
            entry("LOSS", base), entry("LOSS", base + 60000),
            entry("LOSS", base + 120000), entry("WIN", base + 180000),
            entry("WIN", base + day, payout = 70.0, sure = 55),
            entry("WIN", base + day + 60000))
        assertTrue(V40.equityPeakDrawdown(entries).contains("Equity"))
        assertTrue(V40.firstTradeAccuracy(entries).contains("lagbe") ||
            V40.firstTradeAccuracy(entries).contains("1st"))
        assertTrue(V40.stopAfterLossReplay(entries).contains("2 loss-e stop"))
        assertTrue(V40.stopAfterLossReplay(entries).contains("4/6"))
        assertTrue(V40.stopAfterWinReplay(entries).contains("profit") ||
            V40.stopAfterWinReplay(entries).contains("Profit-lock") ||
            V40.stopAfterWinReplay(entries).contains("win-e stop"))
        assertTrue(V40.maxTradesReplay(entries).contains("max 5"))
        assertTrue(V40.payoutOnlyReplay(entries).contains("5/6"))
        assertTrue(V40.sureOnlyReplay(entries).contains("5/6"))
        assertTrue(V40.flatStakeSim(entries).contains("Flat") ||
            V40.flatStakeSim(entries).contains("flat"))
        assertTrue(V40.profitPerHour(entries).contains("Profit") ||
            V40.profitPerHour(entries).contains("net"))
        assertTrue(V40.dailyStability(entries).contains("lagbe") ||
            V40.dailyStability(entries).contains("stability"))
        assertTrue(V40.tradeCountBand(entries).contains("lagbe"))
        assertTrue(V40.weekendAccuracy(entries).contains("Weekend"))
        assertTrue(V40.riskOfRuin(entries, 1000.0, 10.0).contains("20"))
        val many = (1..30).map {
            entry(if (it % 5 <= 2) "WIN" else "LOSS", base + it * 3600000L)
        }
        assertTrue(V40.riskOfRuin(many, 1000.0, 10.0).contains("Risk-of-ruin"))
        assertTrue(V40.riskOfRuin(many, Double.NaN, 10.0).contains("dao"))
        assertTrue(V40.equityPeakDrawdown(emptyList()).contains("nai"))
        assertTrue(V40.stopAfterLossReplay(emptyList()).contains("lagbe"))
    }

    @Test fun v41BrainTools4() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        val base = now - 6 * day
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", payout: Double = 80.0,
                  stake: Double = 10.0, sure: Int = 62) = JournalEntry(
            ts.toString() + result + pair + signal, pair, signal, "1m",
            false, sure, 1.1, payout, stake, result, ts)
        // 12 trade: EUR CALL 3 win 1 loss, baki mixed, stake loss-er por boro
        val entries = listOf(
            entry("WIN", base), entry("WIN", base + 60000),
            entry("WIN", base + 120000), entry("LOSS", base + 180000),
            entry("WIN", base + day, stake = 30.0),
            entry("LOSS", base + day + 60000, pair = "GBP/USD", signal = "PUT"),
            entry("WIN", base + day + 120000, stake = 30.0),
            entry("LOSS", base + 2 * day, pair = "GBP/USD", signal = "PUT", sure = 55, payout = 70.0),
            entry("WIN", base + 2 * day + 60000),
            entry("WIN", base + 3 * day),
            entry("LOSS", base + 3 * day + 60000),
            entry("WIN", base + 3 * day + 120000))
        assertTrue(V41.sureCalibration(entries).contains("Calibration"))
        assertTrue(V41.currentSignalHistory(entries, "EUR/USD", "CALL")
            .contains("ager record"))
        assertTrue(V41.currentSignalHistory(entries, "EUR/USD", "WAIT")
            .contains("WAIT"))
        assertTrue(V41.currentSignalHistory(entries, "XAU/USD", "CALL")
            .contains("lagbe"))
        assertTrue(V41.pairConcentration(entries).contains("concentration"))
        assertTrue(V41.pairNetRank(entries).contains("best"))
        assertTrue(V41.stakeAfterLoss(entries).contains("Loss-er por"))
        assertTrue(V41.halfSplitForm(entries).contains("Form trend"))
        assertTrue(V41.alternationRate(entries).contains("ultano"))
        assertTrue(V41.drawdownRecovery(entries).contains("Drawdown"))
        assertTrue(V41.busyDayAccuracy(entries).contains("din"))
        assertTrue(V41.jointQuality(entries).contains("Sure62"))
        assertTrue(V41.perTradeSharpe(entries).contains("Per-trade"))
        assertTrue(V41.threeHourBlock(entries).contains("Somoy-block"))
        assertTrue(V41.todayVsAverage(entries, now).contains("Aj"))
        // Empty / kom data guard
        assertTrue(V41.sureCalibration(emptyList()).contains("lagbe"))
        assertTrue(V41.pairConcentration(emptyList()).contains("lagbe"))
        assertTrue(V41.drawdownRecovery(emptyList()).contains("lagbe"))
        assertTrue(V41.todayVsAverage(emptyList(), now).contains("lagbe"))
    }

    @Test fun v42BrainTools5() {
        val day = 86400000L
        val base = System.currentTimeMillis() - 5 * day
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", expiry: String = "1m",
                  otc: Boolean = false, payout: Double = 80.0,
                  stake: Double = 10.0, sure: Int = 62) = JournalEntry(
            ts.toString() + result + pair + signal + expiry, pair, signal,
            expiry, otc, sure, 1.1, payout, stake, result, ts)
        val entries = listOf(
            entry("WIN", base), entry("WIN", base + 60000),
            entry("WIN", base + 120000), entry("LOSS", base + 180000),
            entry("WIN", base + day, stake = 30.0),
            entry("LOSS", base + day + 60000, pair = "GBP/USD", signal = "PUT"),
            entry("WIN", base + day + 120000, stake = 30.0),
            entry("LOSS", base + 2 * day, pair = "GBP/USD", signal = "PUT",
                sure = 55, payout = 70.0),
            entry("WIN", base + 2 * day + 60000),
            entry("WIN", base + 3 * day),
            entry("LOSS", base + 3 * day + 60000),
            entry("WIN", base + 3 * day + 120000))
        assertTrue(V42.exactSetupHistory(entries, "EUR/USD", "CALL", "1m", false)
            .contains("Exact setup"))
        assertTrue(V42.exactSetupHistory(entries, "EUR/USD", "WAIT", "1m", false)
            .contains("WAIT"))
        assertTrue(V42.exactSetupHistory(entries, "XAU/USD", "CALL", "5m", true)
            .contains("lagbe"))
        assertTrue(V42.nearSureHistory(entries, 62).contains("Sure 62"))
        assertTrue(V42.nearSureHistory(entries, 200).contains("thik dao"))
        assertTrue(V42.nearPayoutHistory(entries, 80.0).contains("Payout 80"))
        assertTrue(V42.nearPayoutHistory(entries, Double.NaN).contains("thik dao"))
        assertTrue(V42.winUncertainty(entries).contains("uncertainty"))
        assertTrue(V42.roiOnStake(entries).contains("ROI"))
        assertTrue(V42.payoffRatio(entries).contains("Payoff"))
        assertTrue(V42.outlierShare(entries).contains("Outlier"))
        assertTrue(V42.stakeVariation(entries).contains("otha-nama"))
        assertTrue(V42.trimmedNet(entries).contains("Trimmed"))
        assertTrue(V42.equityPositiveShare(entries).contains("Equity positive"))
        assertTrue(V42.recoveryFactor(entries).contains("Recovery"))
        assertTrue(V42.activeDayDensity(entries).contains("Active din"))
        assertTrue(V42.winUncertainty(emptyList()).contains("lagbe"))
        assertTrue(V42.roiOnStake(emptyList()).contains("lagbe"))
        assertTrue(V42.payoffRatio(emptyList()).contains("lagbe"))
        assertTrue(V42.recoveryFactor(emptyList()).contains("lagbe"))
    }
    @Test fun v43BrainTools6() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", expiry: String = "1m",
                  stake: Double = 10.0, sure: Int = 62) = JournalEntry(
            ts.toString() + result + pair + signal, pair, signal,
            expiry, false, sure, 1.1, 80.0, stake, result, ts)
        val entries = (0 until 24).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 40 * day + i * day / 2,
                pair = if (i % 4 == 0) "GBP/USD" else "EUR/USD",
                signal = if (i % 2 == 0) "CALL" else "PUT",
                expiry = if (i % 2 == 0) "1m" else "5m",
                stake = if (i % 5 == 0) 30.0 else 10.0,
                sure = 55 + i % 10)
        } + entry("PENDING", now - 2 * day)
        assertTrue(V43.rollingWindow(entries).contains("Rolling"))
        assertTrue(V43.medianNet(entries).contains("Median"))
        assertTrue(V43.profitPairShare(entries).contains("Profit pair"))
        assertTrue(V43.postLossSpeed(entries).contains("Loss-er por"))
        assertTrue(V43.sureCorrelation(entries).contains("correlation"))
        assertTrue(V43.stakeWeightedWin(entries).contains("Stake-weighted"))
        assertTrue(V43.comboRecord(entries).contains("Combo"))
        assertTrue(V43.fourHourBlock(entries).contains("4-hour"))
        assertTrue(V43.underwaterLength(entries).contains("Underwater"))
        assertTrue(V43.afterTwoLosses(entries).contains("2 loss"))
        assertTrue(V43.monthlyTrend(entries, now).contains("Monthly"))
        assertTrue(V43.pendingAge(entries, now).contains("Pending"))
        assertTrue(V43.pendingAge(emptyList(), now).contains("nai"))
        assertTrue(V43.signalMix(entries).contains("Signal mix"))
        assertTrue(V43.rollingWindow(emptyList()).contains("lagbe"))
        assertTrue(V43.sureCorrelation(emptyList()).contains("lagbe"))
        assertTrue(V43.signalMix(emptyList()).contains("lagbe"))
    }

    @Test fun v44BrainTools7() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  sure: Int = 62) = JournalEntry(
            ts.toString() + result + pair + signal, pair, signal,
            "1m", false, sure, 1.1, 80.0, stake, result, ts)
        val entries = (0 until 30).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 10 * day + i * day / 3,
                pair = if (i % 4 == 0) "GBP/USD" else "EUR/USD",
                signal = if (i % 2 == 0) "CALL" else "PUT",
                stake = if (i % 5 == 0) 30.0 else 10.0,
                sure = 55 + i % 10)
        }
        assertTrue(V44.equitySlope(entries).contains("Equity slope"))
        assertTrue(V44.pairSwitchAccuracy(entries).contains("Pair switch"))
        assertTrue(V44.directionRepeatAccuracy(entries).contains("Direction repeat"))
        assertTrue(V44.minuteBucket(entries).contains("Minute bucket"))
        assertTrue(V44.stakeSizeSplit(entries).contains("Stake split"))
        assertTrue(V44.confidenceSpread(entries).contains("Sure spread"))
        assertTrue(V44.worstRunNet(entries).contains("Worst"))
        assertTrue(V44.stakeChangeAccuracy(entries).contains("Stake-change"))
        assertTrue(V44.gapBucketAccuracy(entries).contains("Biroti"))
        assertTrue(V44.volumeWinCorrelation(entries).contains("Volume-win"))
        assertTrue(V44.drawdownNow(entries).contains("Drawdown"))
        assertTrue(V44.winsNeededNext10(entries, 80.0).contains("break-even"))
        assertTrue(V44.winsNeededNext10(emptyList(), 80.0).contains("6 win"))
        assertTrue(V44.equitySlope(emptyList()).contains("lagbe"))
        assertTrue(V44.drawdownNow(emptyList()).contains("lagbe"))
    }

    @Test fun v45BrainTools8() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  price: Double = 1.1, shot: String = "") = JournalEntry(
            ts.toString() + result + pair + signal, pair, signal,
            "1m", false, 62, price, 80.0, stake, result, ts, shot)
        val entries = (0 until 36).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 12 * day + i * day / 3,
                pair = if (i % 4 == 0) "BTC/USD" else "EUR/USD",
                signal = if (i % 2 == 0) "CALL" else "PUT",
                stake = if (i > 24) 20.0 else 10.0,
                price = if (i % 4 == 0) 90000.0 else 1.1,
                shot = if (i % 5 == 0) "/tmp/shot.jpg" else "")
        }
        assertTrue(V45.exactHour(entries).contains("Exact hour"))
        assertTrue(V45.pairRunPosition(entries).contains("porpor"))
        assertTrue(V45.afterLongBreak(entries).contains("Long break"))
        assertTrue(V45.callPutNet(entries).contains("CALL net"))
        assertTrue(V45.priceBand(entries).contains("Price band"))
        assertTrue(V45.screenshotAccuracy(entries).contains("Screenshot"))
        assertTrue(V45.morningEvening(entries).contains("Diner ongsho"))
        assertTrue(V45.streakLengths(entries).contains("Streak length"))
        assertTrue(V45.lossClustering(entries).contains("Loss clustering"))
        assertTrue(V45.drawdownRecoverTrades(entries).contains("Drawdown recover"))
        assertTrue(V45.activeDayStreak(entries).contains("Active day"))
        assertTrue(V45.stakeTrend(entries).contains("Stake trend"))
        assertTrue(V45.exactHour(emptyList()).contains("lagbe"))
        assertTrue(V45.callPutNet(emptyList()).contains("lagbe"))
        assertTrue(V45.activeDayStreak(emptyList()).contains("nai"))
    }

    @Test fun v46BrainTools9() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  conf: Int = 62, payout: Double = 80.0) = JournalEntry(
            ts.toString() + result + pair + signal + stake, pair, signal,
            "1m", false, conf, 1.1, payout, stake, result, ts, "")
        val entries = (0 until 40).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 10 * day + i * 5 * 3600000L,
                pair = if (i % 4 == 0) "BTC/USD" else "EUR/USD",
                signal = if (i % 2 == 0) "CALL" else "PUT",
                stake = if (i % 5 == 0) 13.0 else 10.0,
                conf = if (i % 3 == 2) 55 else 63,
                payout = if (i % 3 == 2) 70.0 else 85.0)
        }
        assertTrue(V46.currentDrought(entries).contains("Drought"))
        assertTrue(V46.rollingFiveNet(entries).contains("Rolling 5"))
        assertTrue(V46.intradayDrawdown(entries).contains("Intraday"))
        assertTrue(V46.profitLockReplay(entries).contains("Profit-lock"))
        assertTrue(V46.dailyStopLossReplay(entries).contains("stop-loss"))
        assertTrue(V46.skipFirstReplay(entries).contains("Skip-first"))
        assertTrue(V46.onlyAfterWinReplay(entries).contains("Only-after-win"))
        assertTrue(V46.pairDiversity(entries).contains("diversity"))
        assertTrue(V46.sureMedianWinLoss(entries).contains("Sure median"))
        assertTrue(V46.payoutMedianWinLoss(entries).contains("Payout median"))
        assertTrue(V46.gapRegularity(entries).contains("Gap regularity"))
        assertTrue(V46.roundStakeBias(entries).contains("Round-stake"))
        assertTrue(V46.currentDrought(emptyList()).contains("nai"))
        assertTrue(V46.rollingFiveNet(emptyList()).contains("lagbe"))
        assertTrue(V46.pairDiversity(emptyList()).contains("lagbe"))
    }

    @Test fun v47BrainTools10() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", otc: Boolean = false) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry, pair, signal,
            expiry, otc, 62, 1.1, 80.0, stake, result, ts, "")
        val entries = (0 until 48).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 14 * day + i * 7 * 3600000L,
                pair = if (i % 4 == 0) "BTC/USD" else "EUR/USD",
                signal = if (i % 2 == 0) "CALL" else "PUT",
                stake = if (i % 5 == 0) 25.0 else 10.0,
                expiry = if (i % 3 == 0) "5m" else "1m",
                otc = i % 2 == 0)
        }
        assertTrue(V47.dayOfMonthBand(entries).contains("Day-of-month"))
        assertTrue(V47.tradeOrdinalBand(entries).contains("ordinal"))
        assertTrue(V47.maxRunUp(entries).contains("run-up"))
        assertTrue(V47.profitConcentration(entries).contains("Profit concentration"))
        assertTrue(V47.lossConcentration(entries).contains("Loss concentration"))
        assertTrue(V47.skipLastReplay(entries).contains("Skip-last"))
        assertTrue(V47.afterTwoWins(entries).contains("After-two-wins"))
        assertTrue(V47.bestWorstWeek(entries).contains("week"))
        assertTrue(V47.busyDayNextDay(entries).contains("Busy-day"))
        assertTrue(V47.medianGapBeforeWinLoss(entries).contains("Gap before"))
        assertTrue(V47.expiryNetRank(entries).contains("Expiry net"))
        assertTrue(V47.otcLiveNet(entries).contains("OTC vs Live net"))
        assertTrue(V47.dayOfMonthBand(emptyList()).contains("lagbe"))
        assertTrue(V47.maxRunUp(emptyList()).contains("lagbe"))
        assertTrue(V47.otcLiveNet(emptyList()).contains("lagbe"))
    }

    @Test fun v48BrainTools11() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + payout,
            pair, signal, expiry, false, 62, 1.1, payout, stake, result, ts, "")
        // 60 trade, 5 ghonta por por, mixed pair/signal/expiry/stake/payout
        val entries = (0 until 60).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 16 * day + i * 5 * 3600000L,
                pair = when (i % 4) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" },
                signal = if (i % 2 == 0) "CALL" else "PUT",
                stake = if (i % 5 == 0) 25.0 else 10.0,
                expiry = if (i % 3 == 0) "5m" else "1m",
                payout = if (i % 4 == 0) 70.0 else 85.0)
        } + listOf(entry("PENDING", now - 3600000L))
        assertTrue(V48.greenDayShare(entries).contains("Green-day"))
        assertTrue(V48.lossDayNextDay(entries).contains("Loss-day"))
        assertTrue(V48.tradesSincePeak(entries).contains("since peak"))
        assertTrue(V48.stakeAfterWin(entries).contains("Stake after win"))
        assertTrue(V48.expirySwitchAccuracy(entries).contains("Expiry switch"))
        assertTrue(V48.directionSwitchAccuracy(entries).contains("Direction switch"))
        assertTrue(V48.payoutDropAccuracy(entries).contains("Payout-drop"))
        assertTrue(V48.hourNetRank(entries).contains("Hour net"))
        assertTrue(V48.weekdayNetRank(entries).contains("Weekday net"))
        assertTrue(V48.assetClassNet(entries).contains("Asset-class"))
        assertTrue(V48.capStakeReplay(entries).contains("Cap-stake"))
        assertTrue(V48.journalCompleteness(entries).contains("completeness"))
        // break-after-loss: loss-er 10 min pore trade thakle replay line ashe
        val quick = (0 until 24).map { i ->
            entry(if (i % 2 == 0) "LOSS" else "WIN",
                now - 3 * day + i * 10 * 60000L)
        }
        assertTrue(V48.breakAfterLossReplay(quick).contains("Break-after-loss replay:"))
        assertTrue(V48.greenDayShare(emptyList()).contains("lagbe"))
        assertTrue(V48.tradesSincePeak(emptyList()).contains("lagbe"))
        assertTrue(V48.journalCompleteness(emptyList()).contains("lagbe"))
    }

    @Test fun v49BrainTools12() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + payout + otc,
            pair, signal, expiry, otc, 62, 1.1, payout, stake, result, ts, "")
        // 72 trade, 6 ghonta por por, mixed pair/signal/expiry/stake
        val entries = (0 until 72).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 20 * day + i * 6 * 3600000L,
                pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" },
                signal = if (i % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 10.0; 1 -> 15.0; 2 -> 25.0; else -> 10.0 },
                expiry = if (i % 2 == 0) "1m" else "5m",
                payout = if (i % 4 == 0) 70.0 else 85.0)
        }
        assertTrue(V49.revengeStakeReplay(entries).contains("Revenge-stake"))
        assertTrue(V49.onlyBestPairReplay(entries).contains("Only-best-pair"))
        assertTrue(V49.skipWorstHourReplay(entries).contains("Skip-worst-hour"))
        assertTrue(V49.recoveryDaysAvg(entries).contains("Recovery days"))
        assertTrue(V49.pairExpiryNetRank(entries).contains("Pair+expiry"))
        assertTrue(V49.stakeEscalationRun(entries).contains("Stake-escalation"))
        assertTrue(V49.confidenceNowVsJournal(entries, 62).contains("Sure% vs journal"))
        assertTrue(V49.payoutNowVsJournal(entries, 80.0).contains("Payout vs journal"))
        // rest-day: 3 din por por, 2 din biroti, abar 3 din
        val restEntries = (0 until 36).map { i ->
            val dayOffset = if (i < 18) i / 6 else 5 + (i - 18) / 6
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 12 * day + dayOffset * day + (i % 6) * 3600000L)
        }
        assertTrue(V49.restDayAccuracy(restEntries).contains("Rest-day:"))
        // hour-density: ek ghontay 6ta kore trade
        val denseEntries = (0 until 30).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 6 * day + (i / 6) * day + (i % 6) * 5 * 60000L)
        }
        assertTrue(V49.hourDensityAccuracy(denseEntries).contains("Hour-density"))
        // otc-weekend: shoni/rovi OTC trade + weekday live
        val weekendEntries = (0 until 24).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 14 * day + i * 12 * 3600000L, otc = i % 2 == 0)
        }
        assertTrue(V49.otcWeekendNet(weekendEntries).contains("OTC-weekend"))
        // same-pair flip + quick-after-win: 3 min por por, dik bodlay
        val flipEntries = (0 until 24).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 2 * day + i * 3 * 60000L,
                signal = if (i % 2 == 0) "CALL" else "PUT")
        }
        assertTrue(V49.samePairFlipAccuracy(flipEntries).contains("Same-pair flip:"))
        assertTrue(V49.quickAfterWinAccuracy(flipEntries).contains("Quick-after-win:"))
        assertTrue(V49.revengeStakeReplay(emptyList()).contains("lagbe"))
        assertTrue(V49.restDayAccuracy(emptyList()).contains("lagbe"))
        assertTrue(V49.confidenceNowVsJournal(emptyList(), 62).contains("lagbe"))
        assertTrue(V49.payoutNowVsJournal(entries, 0.0).contains("thik nai"))
    }

    @Test fun v50BrainTools13() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + payout + otc,
            pair, signal, expiry, otc, 62, 1.1, payout, stake, result, ts, "")
        // 72 trade, 6 ghonta por por, mixed pair/signal/expiry/otc
        val entries = (0 until 72).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 20 * day + i * 6 * 3600000L,
                pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" },
                signal = if (i % 2 == 0) "CALL" else "PUT",
                expiry = if (i % 2 == 0) "1m" else "5m",
                payout = if (i % 4 == 0) 70.0 else 85.0,
                otc = i % 3 == 0)
        }
        assertTrue(V50.directionOtcNet(entries).contains("Direction+OTC"))
        assertTrue(V50.highSureDirection(entries).contains("High-Sure direction"))
        assertTrue(V50.payoutExpiryRank(entries).contains("Payout+expiry"))
        assertTrue(V50.hourDirectionRank(entries).contains("Hour+direction"))
        assertTrue(V50.expectancyByDirection(entries).contains("Expectancy"))
        assertTrue(V50.sureTrendHalves(entries).contains("Sure% trend"))
        assertTrue(V50.payoutTrendHalves(entries).contains("Payout trend"))
        assertTrue(V50.blockFirstTrade(entries).contains("Block-first"))
        assertTrue(V50.currentDirectionJournal(entries, "CALL")
            .contains("Direction vs journal: ekhon CALL"))
        assertTrue(V50.currentDirectionJournal(entries, "WAIT")
            .contains("CENTER/WAIT"))
        // new-pair: 6ta pair por por, prothom 6ta notun
        val newPairEntries = (0 until 36).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 6 * day + i * 4 * 3600000L,
                pair = "PAIR" + (i % 6))
        }
        assertTrue(V50.newPairFirstTrade(newPairEntries)
            .contains("New-pair first trade:"))
        // return-to-pair: EUR/USD 5 din por fire, majhe BTC/USD
        val returnEntries = (0 until 30).map { i ->
            val ts = if (i < 15) now - 12 * day + i * 3600000L
                     else now - 5 * day + (i - 15) * 3600000L
            entry(if (i % 3 == 2) "LOSS" else "WIN", ts,
                pair = if (i % 5 == 0) "EUR/USD" else "BTC/USD")
        }
        assertTrue(V50.returnToPairGap(returnEntries)
            .contains("Return-to-pair:"))
        // expiry + direction run: por por same expiry/dik
        val runEntries = (0 until 30).map { i ->
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 3 * day + i * 3600000L,
                signal = if (i % 6 < 4) "CALL" else "PUT",
                expiry = if (i % 6 < 4) "1m" else "5m")
        }
        assertTrue(V50.expiryRunPosition(runEntries).contains("Expiry run:"))
        assertTrue(V50.directionRunLength(runEntries).contains("Direction run:"))
        assertTrue(V50.directionOtcNet(emptyList()).contains("lagbe"))
        assertTrue(V50.newPairFirstTrade(emptyList()).contains("lagbe"))
        assertTrue(V50.currentDirectionJournal(emptyList(), "CALL")
            .contains("lagbe"))
    }

    @Test fun v51BrainTools14() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        // 96 trade, 5 ghonta por por, mixed pair/signal/expiry/otc/stake
        val entries = (0 until 96).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 22 * day + i * 5 * 3600000L,
                pair = pair,
                signal = if ((i / 3) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V51.pairDirectionNet(entries).contains("Pair+direction net:"))
        assertTrue(V51.expiryDirectionNet(entries).contains("Expiry+direction net:"))
        assertTrue(V51.otcExpiryNet(entries).contains("OTC+expiry net:"))
        assertTrue(V51.sureExpiryRank(entries).contains("Sure+expiry rank:"))
        assertTrue(V51.stakeDirectionNet(entries).contains("Stake+direction net"))
        assertTrue(V51.priceBandAccuracy(entries).contains("Price band net:"))
        assertTrue(V51.exactSureRank(entries).contains("Exact Sure% rank:"))
        assertTrue(V51.weekdayOtcNet(entries).contains("Weekday+OTC net"))
        assertTrue(V51.sessionDirectionNet(entries).contains("Session+direction net"))
        assertTrue(V51.pairSwitchDirection(entries).contains("Pair-switch direction:"))
        assertTrue(V51.densityTrendHalves(entries).contains("Density trend:"))
        assertTrue(V51.afterPairLossReturn(entries).contains("After-pair-loss:"))
        assertTrue(V51.currentPairDirectionJournal(entries, "BTC/USD", "CALL")
            .contains("Pair+direction vs journal: ekhon BTC/USD CALL"))
        assertTrue(V51.currentPairDirectionJournal(entries, "BTC/USD", "WAIT")
            .contains("CENTER/WAIT"))
        assertTrue(V51.pairDirectionNet(emptyList()).contains("lagbe"))
        assertTrue(V51.priceBandAccuracy(emptyList()).contains("lagbe"))
        assertTrue(V51.currentPairDirectionJournal(emptyList(), "BTC/USD", "CALL")
            .contains("lagbe"))
    }

    @Test fun v52BrainTools15() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 144).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 3 == 2) "LOSS" else "WIN",
                now - 40 * day + i * 7 * 3600000L,
                pair = pair,
                signal = if ((i / 3) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V52.tripleSetupNet(entries).contains("Triple setup net"))
        assertTrue(V52.hourOtcNet(entries).contains("Hour+OTC net"))
        assertTrue(V52.weekdayDirectionNet(entries).contains("Weekday+direction net"))
        assertTrue(V52.payoutDirectionNet(entries).contains("Payout+direction net"))
        assertTrue(V52.sureDirectionNet(entries).contains("Sure+direction net"))
        assertTrue(V52.sessionOtcNet(entries).contains("Session+OTC net"))
        assertTrue(V52.expiryOtcDirectionNet(entries).contains("Expiry+OTC+direction net"))
        assertTrue(V52.stakeExpiryNet(entries).contains("Stake+expiry net"))
        assertTrue(V52.priceDirectionNet(entries).contains("Price+direction net"))
        assertTrue(V52.afterDirectionLossReturn(entries).contains("After-direction-loss:"))
        assertTrue(V52.gapDirectionNet(entries).contains("Gap+direction net"))
        assertTrue(V52.monthHalfDirectionNet(entries).contains("Month-half+direction net"))
        assertTrue(V52.currentTripleJournal(entries, "BTC/USD", "1m", "CALL")
            .contains("Triple vs journal:"))
        assertTrue(V52.currentTripleJournal(entries, "BTC/USD", "1m", "WAIT")
            .contains("CENTER/WAIT"))
        assertTrue(V52.tripleSetupNet(emptyList()).contains("lagbe"))
        assertTrue(V52.hourOtcNet(emptyList()).contains("lagbe"))
        assertTrue(V52.currentTripleJournal(emptyList(), "BTC/USD", "1m", "CALL")
            .contains("lagbe"))
    }

    @Test fun v53BrainTools16() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        // 144 trade: 3 pair, OTC/Live, CALL/PUT run, 3-loss run (i%9 in 6,7,8)
        val entries = (0 until 144).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 9 in 6..8) "LOSS" else "WIN",
                now - 40 * day + i * 7 * 3600000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V53.pairOtcNet(entries).contains("Pair+OTC net"))
        assertTrue(V53.pairSessionNet(entries).contains("Pair+session net"))
        assertTrue(V53.pairWeekdayNet(entries).contains("Pair+weekday net"))
        assertTrue(V53.expiryWeekdayNet(entries).contains("Expiry+weekday net"))
        assertTrue(V53.sureOtcNet(entries).contains("Sure+OTC net"))
        assertTrue(V53.stakeOtcNet(entries).contains("Stake+OTC net"))
        assertTrue(V53.payoutOtcNet(entries).contains("Payout+OTC net"))
        assertTrue(V53.priceOtcNet(entries).contains("Price+OTC net"))
        assertTrue(V53.weekendDirectionNet(entries).contains("Weekend+direction net"))
        assertTrue(V53.directionShareTrend(entries).contains("Direction share:"))
        assertTrue(V53.afterThreeLosses(entries).contains("After-3-losses:"))
        assertTrue(V53.afterDirectionRun(entries).contains("Direction-run"))
        assertTrue(V53.currentPairOtcJournal(entries, "BTC/USD", true)
            .contains("Pair+OTC vs journal:"))
        assertTrue(V53.currentPairOtcJournal(entries, "BTC/USD", false)
            .contains("Pair+OTC vs journal:"))
        assertTrue(V53.pairOtcNet(emptyList()).contains("lagbe"))
        assertTrue(V53.directionShareTrend(emptyList()).contains("lagbe"))
        assertTrue(V53.currentPairOtcJournal(emptyList(), "BTC/USD", true)
            .contains("lagbe"))
    }

    @Test fun v54BrainTools17() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        // 144 trade: 3 pair, OTC/Live, 3-win run (i%9 in 0,1,2 win, 6,7,8 loss)
        val entries = (0 until 144).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 9 in 6..8) "LOSS" else "WIN",
                now - 40 * day + i * 7 * 3600000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V54.sessionWeekdayNet(entries).contains("Session+weekday net"))
        assertTrue(V54.sessionExpiryNet(entries).contains("Session+expiry net"))
        assertTrue(V54.pairPriceBandNet(entries).contains("Pair+price net"))
        assertTrue(V54.pairStakeBandNet(entries).contains("Pair+stake net"))
        assertTrue(V54.pairPayoutBandNet(entries).contains("Pair+payout net"))
        assertTrue(V54.expiryStakeBandNet(entries).contains("Expiry+stake net"))
        assertTrue(V54.directionStakeOtcNet(entries).contains("Direction+stake+OTC net"))
        assertTrue(V54.afterThreeWins(entries).contains("After-3-wins:"))
        assertTrue(V54.firstTradeOfSession(entries).contains("Session-er prothom:"))
        assertTrue(V54.beforeLongBreak(entries).contains("Break-er age"))
        assertTrue(V54.currentSessionJournal(entries, now)
            .contains("Session vs journal:"))
        assertTrue(V54.currentExpiryOtcJournal(entries, "1m", true)
            .contains("Expiry+OTC vs journal:"))
        assertTrue(V54.currentExpiryOtcJournal(entries, "1m", false)
            .contains("Expiry+OTC vs journal:"))
        assertTrue(V54.stakeQuartileNet(entries).contains("Stake quartile net"))
        assertTrue(V54.sessionWeekdayNet(emptyList()).contains("lagbe"))
        assertTrue(V54.afterThreeWins(emptyList()).contains("lagbe"))
        assertTrue(V54.currentSessionJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v55BrainTools18() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 144).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 9 in 6..8) "LOSS" else "WIN",
                now - 40 * day + i * 7 * 3600000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V55.sessionStakeBandNet(entries).contains("Session+stake net"))
        assertTrue(V55.sessionPayoutBandNet(entries).contains("Session+payout net"))
        assertTrue(V55.sureStakeBandNet(entries).contains("Sure+stake net"))
        assertTrue(V55.surePayoutBandNet(entries).contains("Sure+payout net"))
        assertTrue(V55.expiryPriceBandNet(entries).contains("Expiry+price net"))
        assertTrue(V55.directionPayoutBandNet(entries).contains("Direction+payout net"))
        assertTrue(V55.weekdayStakeBandNet(entries).contains("Weekday+stake net"))
        assertTrue(V55.hourBlockWeekendNet(entries).contains("Hour-block+weekend net"))
        assertTrue(V55.afterFourWins(entries).contains("After-4-wins:"))
        assertTrue(V55.afterFourLosses(entries).contains("After-4-losses:"))
        assertTrue(V55.lastTradeOfSession(entries).contains("Session-er sesh:"))
        assertTrue(V55.payoutQuartileNet(entries).contains("Payout quartile net"))
        assertTrue(V55.currentWeekdayJournal(entries, now)
            .contains("Weekday vs journal:"))
        assertTrue(V55.sessionStakeBandNet(emptyList()).contains("lagbe"))
        assertTrue(V55.afterFourWins(emptyList()).contains("lagbe"))
        assertTrue(V55.currentWeekdayJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v56BrainTools19() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 180).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 12 in 9..11) "LOSS" else "WIN",
                now - 50 * day + i * 6 * 3600000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V56.weekdayPayoutBandNet(entries).contains("Weekday+payout net"))
        assertTrue(V56.weekdaySureBandNet(entries).contains("Weekday+Sure net"))
        assertTrue(V56.hourBlockStakeBandNet(entries).contains("Hour-block+stake net"))
        assertTrue(V56.afterFiveWins(entries).contains("After-5-wins:"))
        assertTrue(V56.afterFiveLosses(entries).contains("After-5-losses:"))
        assertTrue(V56.firstTradeOfDay(entries).contains("Din-er prothom:"))
        assertTrue(V56.lastTradeOfDay(entries).contains("Din-er sesh:"))
        assertTrue(V56.pricePayoutBandNet(entries).contains("Price+payout net"))
        assertTrue(V56.stakePayoutBandNet(entries).contains("Stake+payout net"))
        assertTrue(V56.sessionPriceBandNet(entries).contains("Session+price net"))
        assertTrue(V56.pairWeekendNet(entries).contains("Pair+weekend net"))
        assertTrue(V56.expiryWeekendNet(entries).contains("Expiry+weekend net"))
        assertTrue(V56.currentHourBlockJournal(entries, now)
            .contains("Hour-block vs journal:"))
        assertTrue(V56.weekdayPayoutBandNet(emptyList()).contains("lagbe"))
        assertTrue(V56.afterFiveWins(emptyList()).contains("lagbe"))
        assertTrue(V56.currentHourBlockJournal(emptyList(), now).contains("lagbe"))
    }
    @Test fun v57BrainTools20() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 240).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 14 in 11..13) "LOSS" else "WIN",
                now - 60 * day + i * 6 * 3600000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V57.weekdayPriceBandNet(entries).contains("Weekday+price net"))
        assertTrue(V57.weekdayHourBlockNet(entries).contains("Weekday+hour-block net"))
        assertTrue(V57.sessionSureBandNet(entries).contains("Session+Sure net"))
        assertTrue(V57.hourBlockPayoutBandNet(entries).contains("Hour-block+payout net"))
        assertTrue(V57.hourBlockSureBandNet(entries).contains("Hour-block+Sure net"))
        assertTrue(V57.hourBlockExpiryNet(entries).contains("Hour-block+expiry net"))
        assertTrue(V57.pairSureBandNet(entries).contains("Pair+Sure net"))
        assertTrue(V57.pairHourBlockNet(entries).contains("Pair+hour-block net"))
        assertTrue(V57.afterSixWins(entries).contains("After-6-wins:"))
        assertTrue(V57.afterSixLosses(entries).contains("After-6-losses:"))
        assertTrue(V57.secondTradeOfDay(entries).contains("Din-er 2nd:"))
        assertTrue(V57.monthHalfPayoutBandNet(entries).contains("Month-half+payout net"))
        assertTrue(V57.currentWeekdaySessionJournal(entries, now)
            .contains("Weekday+session vs journal:"))
        assertTrue(V57.weekdayPriceBandNet(emptyList()).contains("lagbe"))
        assertTrue(V57.afterSixWins(emptyList()).contains("lagbe"))
        assertTrue(V57.currentWeekdaySessionJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v58BrainTools21() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 360).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 16 in 13..15) "LOSS" else "WIN",
                now - 90 * day + i * 6 * 3600000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V58.monthHalfWeekdayNet(entries).contains("Month-half+weekday net"))
        assertTrue(V58.monthHalfPairNet(entries).contains("Month-half+pair net"))
        assertTrue(V58.monthHalfExpiryNet(entries).contains("Month-half+expiry net"))
        assertTrue(V58.monthHalfOtcNet(entries).contains("Month-half+OTC/Live net"))
        assertTrue(V58.monthHalfStakeBandNet(entries).contains("Month-half+stake net"))
        assertTrue(V58.monthHalfSureBandNet(entries).contains("Month-half+Sure net"))
        assertTrue(V58.monthHalfPriceBandNet(entries).contains("Month-half+price net"))
        assertTrue(V58.monthHalfHourBlockNet(entries).contains("Month-half+hour-block net"))
        assertTrue(V58.monthHalfSessionNet(entries).contains("Month-half+session net"))
        assertTrue(V58.afterSevenWins(entries).contains("After-7-wins:"))
        assertTrue(V58.afterSevenLosses(entries).contains("After-7-losses:"))
        assertTrue(V58.thirdTradeOfDay(entries).contains("Din-er 3rd:"))
        assertTrue(V58.currentHourBlockMonthHalfJournal(entries, now)
            .contains("Hour-block+month-half vs journal:"))
        assertTrue(V58.monthHalfPairNet(emptyList()).contains("lagbe"))
        assertTrue(V58.afterSevenWins(emptyList()).contains("lagbe"))
        assertTrue(V58.currentHourBlockMonthHalfJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v59BrainTools22() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 480).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 18 in 15..17) "LOSS" else "WIN",
                now - 120 * day + i * 6 * 3600000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V59.weekPairNet(entries).contains("Week+pair net"))
        assertTrue(V59.weekSessionNet(entries).contains("Week+session net"))
        assertTrue(V59.weekDirectionNet(entries).contains("Week+direction net"))
        assertTrue(V59.weekOtcNet(entries).contains("Week+OTC/Live net"))
        assertTrue(V59.weekExpiryNet(entries).contains("Week+expiry net"))
        assertTrue(V59.weekStakeBandNet(entries).contains("Week+stake net"))
        assertTrue(V59.weekSureBandNet(entries).contains("Week+Sure net"))
        assertTrue(V59.weekHourBlockNet(entries).contains("Week+hour-block net"))
        assertTrue(V59.weekPayoutBandNet(entries).contains("Week+payout net"))
        assertTrue(V59.afterEightWins(entries).contains("After-8-wins:"))
        assertTrue(V59.afterEightLosses(entries).contains("After-8-losses:"))
        assertTrue(V59.fourthTradeOfDay(entries).contains("Din-er 4th:"))
        assertTrue(V59.currentWeekSessionJournal(entries, now)
            .contains("Week+session vs journal:"))
        assertTrue(V59.weekPairNet(emptyList()).contains("lagbe"))
        assertTrue(V59.afterEightWins(emptyList()).contains("lagbe"))
        assertTrue(V59.currentWeekSessionJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v60BrainTools23() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 480).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 18 in 15..17) "LOSS" else "WIN",
                now - 120 * day + i * 6 * 3600000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V60.minutePairNet(entries).contains("Minute+pair net"))
        assertTrue(V60.minuteSessionNet(entries).contains("Minute+session net"))
        assertTrue(V60.minuteDirectionNet(entries).contains("Minute+direction net"))
        assertTrue(V60.minuteOtcNet(entries).contains("Minute+OTC/Live net"))
        assertTrue(V60.minuteExpiryNet(entries).contains("Minute+expiry net"))
        assertTrue(V60.minuteStakeBandNet(entries).contains("Minute+stake net"))
        assertTrue(V60.minuteSureBandNet(entries).contains("Minute+Sure net"))
        assertTrue(V60.minuteHourBlockNet(entries).contains("Minute+hour-block net"))
        assertTrue(V60.minutePayoutBandNet(entries).contains("Minute+payout net"))
        assertTrue(V60.afterNineWins(entries).contains("After-9-wins:"))
        assertTrue(V60.afterNineLosses(entries).contains("After-9-losses:"))
        assertTrue(V60.fifthTradeOfDay(entries).contains("Din-er 5th:"))
        assertTrue(V60.currentMinuteSessionJournal(entries, now)
            .contains("Minute+session vs journal:"))
        assertTrue(V60.minutePairNet(emptyList()).contains("lagbe"))
        assertTrue(V60.afterNineWins(emptyList()).contains("lagbe"))
        assertTrue(V60.currentMinuteSessionJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v61BrainTools24() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 480).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 18 in 15..17) "LOSS" else "WIN",
                now - 120 * day + i * 6 * 3600000L + (i % 6) * 600000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V61.tenPairNet(entries).contains("10min+pair net"))
        assertTrue(V61.tenSessionNet(entries).contains("10min+session net"))
        assertTrue(V61.tenDirectionNet(entries).contains("10min+direction net"))
        assertTrue(V61.tenOtcNet(entries).contains("10min+OTC/Live net"))
        assertTrue(V61.tenExpiryNet(entries).contains("10min+expiry net"))
        assertTrue(V61.tenStakeBandNet(entries).contains("10min+stake net"))
        assertTrue(V61.tenSureBandNet(entries).contains("10min+Sure net"))
        assertTrue(V61.tenHourBlockNet(entries).contains("10min+hour-block net"))
        assertTrue(V61.tenPayoutBandNet(entries).contains("10min+payout net"))
        assertTrue(V61.afterTenWins(entries).contains("After-10-wins:"))
        assertTrue(V61.afterTenLosses(entries).contains("After-10-losses:"))
        assertTrue(V61.sixthTradeOfDay(entries).contains("Din-er 6th:"))
        assertTrue(V61.currentTenSessionJournal(entries, now)
            .contains("10min+session vs journal:"))
        assertTrue(V61.tenPairNet(emptyList()).contains("lagbe"))
        assertTrue(V61.afterTenWins(emptyList()).contains("lagbe"))
        assertTrue(V61.currentTenSessionJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v62BrainTools25() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 720).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 18 in 15..17) "LOSS" else "WIN",
                now - 180 * day + i * 6 * 3600000L + (i % 12) * 300000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V62.fivePairNet(entries).contains("5min+pair net"))
        assertTrue(V62.fiveSessionNet(entries).contains("5min+session net"))
        assertTrue(V62.fiveDirectionNet(entries).contains("5min+direction net"))
        assertTrue(V62.fiveOtcNet(entries).contains("5min+OTC/Live net"))
        assertTrue(V62.fiveExpiryNet(entries).contains("5min+expiry net"))
        assertTrue(V62.fiveStakeBandNet(entries).contains("5min+stake net"))
        assertTrue(V62.fiveSureBandNet(entries).contains("5min+Sure net"))
        assertTrue(V62.fiveHourBlockNet(entries).contains("5min+hour-block net"))
        assertTrue(V62.fivePayoutBandNet(entries).contains("5min+payout net"))
        assertTrue(V62.afterElevenWins(entries).contains("After-11-wins:"))
        assertTrue(V62.afterElevenLosses(entries).contains("After-11-losses:"))
        assertTrue(V62.seventhTradeOfDay(entries).contains("Din-er 7th:"))
        assertTrue(V62.currentFiveSessionJournal(entries, now)
            .contains("5min+session vs journal:"))
        assertTrue(V62.fivePairNet(emptyList()).contains("lagbe"))
        assertTrue(V62.afterElevenWins(emptyList()).contains("lagbe"))
        assertTrue(V62.currentFiveSessionJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v63BrainTools26() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 960).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 20 in 17..19) "LOSS" else "WIN",
                now - 240 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V63.threePairNet(entries).contains("3min+pair net"))
        assertTrue(V63.threeSessionNet(entries).contains("3min+session net"))
        assertTrue(V63.threeDirectionNet(entries).contains("3min+direction net"))
        assertTrue(V63.threeOtcNet(entries).contains("3min+OTC/Live net"))
        assertTrue(V63.threeExpiryNet(entries).contains("3min+expiry net"))
        assertTrue(V63.threeStakeBandNet(entries).contains("3min+stake net"))
        assertTrue(V63.threeSureBandNet(entries).contains("3min+Sure net"))
        assertTrue(V63.threeHourBlockNet(entries).contains("3min+hour-block net"))
        assertTrue(V63.threePayoutBandNet(entries).contains("3min+payout net"))
        assertTrue(V63.afterTwelveWins(entries).contains("After-12-wins:"))
        assertTrue(V63.afterTwelveLosses(entries).contains("After-12-losses:"))
        assertTrue(V63.eighthTradeOfDay(entries).contains("Din-er 8th:"))
        assertTrue(V63.currentThreeSessionJournal(entries, now)
            .contains("3min+session vs journal:"))
        assertTrue(V63.threePairNet(emptyList()).contains("lagbe"))
        assertTrue(V63.afterTwelveWins(emptyList()).contains("lagbe"))
        assertTrue(V63.currentThreeSessionJournal(emptyList(), now).contains("lagbe"))
    }
    @Test fun v64BrainTools27() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 960).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 20 in 17..19) "LOSS" else "WIN",
                now - 240 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V64.fourPairNet(entries).contains("4min+pair net"))
        assertTrue(V64.fourSessionNet(entries).contains("4min+session net"))
        assertTrue(V64.fourDirectionNet(entries).contains("4min+direction net"))
        assertTrue(V64.fourOtcNet(entries).contains("4min+OTC/Live net"))
        assertTrue(V64.fourExpiryNet(entries).contains("4min+expiry net"))
        assertTrue(V64.fourStakeBandNet(entries).contains("4min+stake net"))
        assertTrue(V64.fourSureBandNet(entries).contains("4min+Sure net"))
        assertTrue(V64.fourHourBlockNet(entries).contains("4min+hour-block net"))
        assertTrue(V64.fourPayoutBandNet(entries).contains("4min+payout net"))
        assertTrue(V64.afterThirteenWins(entries).contains("After-13-wins:"))
        assertTrue(V64.afterThirteenLosses(entries).contains("After-13-losses:"))
        assertTrue(V64.ninthTradeOfDay(entries).contains("Din-er 9th:"))
        assertTrue(V64.currentFourSessionJournal(entries, now)
            .contains("4min+session vs journal:"))
        assertTrue(V64.fourPairNet(emptyList()).contains("lagbe"))
        assertTrue(V64.afterThirteenWins(emptyList()).contains("lagbe"))
        assertTrue(V64.currentFourSessionJournal(emptyList(), now).contains("lagbe"))
    }
    @Test fun v65BrainTools28() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 960).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 20 in 17..19) "LOSS" else "WIN",
                now - 240 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V65.sixPairNet(entries).contains("6min+pair net"))
        assertTrue(V65.sixSessionNet(entries).contains("6min+session net"))
        assertTrue(V65.sixDirectionNet(entries).contains("6min+direction net"))
        assertTrue(V65.sixOtcNet(entries).contains("6min+OTC/Live net"))
        assertTrue(V65.sixExpiryNet(entries).contains("6min+expiry net"))
        assertTrue(V65.sixStakeBandNet(entries).contains("6min+stake net"))
        assertTrue(V65.sixSureBandNet(entries).contains("6min+Sure net"))
        assertTrue(V65.sixHourBlockNet(entries).contains("6min+hour-block net"))
        assertTrue(V65.sixPayoutBandNet(entries).contains("6min+payout net"))
        assertTrue(V65.afterFourteenWins(entries).contains("After-14-wins:"))
        assertTrue(V65.afterFourteenLosses(entries).contains("After-14-losses:"))
        assertTrue(V65.tenthTradeOfDay(entries).contains("Din-er 10th:"))
        assertTrue(V65.currentSixSessionJournal(entries, now)
            .contains("6min+session vs journal:"))
        assertTrue(V65.sixPairNet(emptyList()).contains("lagbe"))
        assertTrue(V65.afterFourteenWins(emptyList()).contains("lagbe"))
        assertTrue(V65.currentSixSessionJournal(emptyList(), now).contains("lagbe"))
    }
    @Test fun v66BrainTools29() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 960).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 20 in 17..19) "LOSS" else "WIN",
                now - 240 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V66.twelvePairNet(entries).contains("12min+pair net"))
        assertTrue(V66.twelveSessionNet(entries).contains("12min+session net"))
        assertTrue(V66.twelveDirectionNet(entries).contains("12min+direction net"))
        assertTrue(V66.twelveOtcNet(entries).contains("12min+OTC/Live net"))
        assertTrue(V66.twelveExpiryNet(entries).contains("12min+expiry net"))
        assertTrue(V66.twelveStakeBandNet(entries).contains("12min+stake net"))
        assertTrue(V66.twelveSureBandNet(entries).contains("12min+Sure net"))
        assertTrue(V66.twelveHourBlockNet(entries).contains("12min+hour-block net"))
        assertTrue(V66.twelvePayoutBandNet(entries).contains("12min+payout net"))
        assertTrue(V66.afterFifteenWins(entries).contains("After-15-wins:"))
        assertTrue(V66.afterFifteenLosses(entries).contains("After-15-losses:"))
        assertTrue(V66.eleventhTradeOfDay(entries).contains("Din-er 11th:"))
        assertTrue(V66.currentTwelveSessionJournal(entries, now)
            .contains("12min+session vs journal:"))
        assertTrue(V66.twelvePairNet(emptyList()).contains("lagbe"))
        assertTrue(V66.afterFifteenWins(emptyList()).contains("lagbe"))
        assertTrue(V66.currentTwelveSessionJournal(emptyList(), now).contains("lagbe"))
    }
    @Test fun v67BrainTools30() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 960).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 20 in 17..19) "LOSS" else "WIN",
                now - 240 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V67.fifteenPairNet(entries).contains("15min+pair net"))
        assertTrue(V67.fifteenSessionNet(entries).contains("15min+session net"))
        assertTrue(V67.fifteenDirectionNet(entries).contains("15min+direction net"))
        assertTrue(V67.fifteenOtcNet(entries).contains("15min+OTC/Live net"))
        assertTrue(V67.fifteenExpiryNet(entries).contains("15min+expiry net"))
        assertTrue(V67.fifteenStakeBandNet(entries).contains("15min+stake net"))
        assertTrue(V67.fifteenSureBandNet(entries).contains("15min+Sure net"))
        assertTrue(V67.fifteenHourBlockNet(entries).contains("15min+hour-block net"))
        assertTrue(V67.fifteenPayoutBandNet(entries).contains("15min+payout net"))
        assertTrue(V67.afterSixteenWins(entries).contains("After-16-wins:"))
        assertTrue(V67.afterSixteenLosses(entries).contains("After-16-losses:"))
        assertTrue(V67.twelfthTradeOfDay(entries).contains("Din-er 12th:"))
        assertTrue(V67.currentFifteenSessionJournal(entries, now)
            .contains("15min+session vs journal:"))
        assertTrue(V67.fifteenPairNet(emptyList()).contains("lagbe"))
        assertTrue(V67.afterSixteenWins(emptyList()).contains("lagbe"))
        assertTrue(V67.currentFifteenSessionJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v68BrainTools31() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 960).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 20 in 17..19) "LOSS" else "WIN",
                now - 240 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V68.twentyPairNet(entries).contains("20min+pair net"))
        assertTrue(V68.twentySessionNet(entries).contains("20min+session net"))
        assertTrue(V68.twentyDirectionNet(entries).contains("20min+direction net"))
        assertTrue(V68.twentyOtcNet(entries).contains("20min+OTC/Live net"))
        assertTrue(V68.twentyExpiryNet(entries).contains("20min+expiry net"))
        assertTrue(V68.twentyStakeBandNet(entries).contains("20min+stake net"))
        assertTrue(V68.twentySureBandNet(entries).contains("20min+Sure net"))
        assertTrue(V68.twentyHourBlockNet(entries).contains("20min+hour-block net"))
        assertTrue(V68.twentyPayoutBandNet(entries).contains("20min+payout net"))
        assertTrue(V68.afterSeventeenWins(entries).contains("After-17-wins:"))
        assertTrue(V68.afterSeventeenLosses(entries).contains("After-17-losses:"))
        assertTrue(V68.thirteenthTradeOfDay(entries).contains("Din-er 13th:"))
        assertTrue(V68.currentTwentySessionJournal(entries, now)
            .contains("20min+session vs journal:"))
        assertTrue(V68.twentyPairNet(emptyList()).contains("lagbe"))
        assertTrue(V68.afterSeventeenWins(emptyList()).contains("lagbe"))
        assertTrue(V68.currentTwentySessionJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v69BrainTools32() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 1056).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 22 in 19..21) "LOSS" else "WIN",
                now - 264 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V69.thirtyPairNet(entries).contains("30min+pair net"))
        assertTrue(V69.thirtySessionNet(entries).contains("30min+session net"))
        assertTrue(V69.thirtyDirectionNet(entries).contains("30min+direction net"))
        assertTrue(V69.thirtyOtcNet(entries).contains("30min+OTC/Live net"))
        assertTrue(V69.thirtyExpiryNet(entries).contains("30min+expiry net"))
        assertTrue(V69.thirtyStakeBandNet(entries).contains("30min+stake net"))
        assertTrue(V69.thirtySureBandNet(entries).contains("30min+Sure net"))
        assertTrue(V69.thirtyHourBlockNet(entries).contains("30min+hour-block net"))
        assertTrue(V69.thirtyPayoutBandNet(entries).contains("30min+payout net"))
        assertTrue(V69.afterEighteenWins(entries).contains("After-18-wins:"))
        assertTrue(V69.afterEighteenLosses(entries).contains("After-18-losses:"))
        assertTrue(V69.fourteenthTradeOfDay(entries).contains("Din-er 14th:"))
        assertTrue(V69.currentThirtySessionJournal(entries, now)
            .contains("30min+session vs journal:"))
        assertTrue(V69.thirtyPairNet(emptyList()).contains("lagbe"))
        assertTrue(V69.afterEighteenWins(emptyList()).contains("lagbe"))
        assertTrue(V69.currentThirtySessionJournal(emptyList(), now).contains("lagbe"))
    }
    @Test fun v70BrainTools33() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 1056).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 22 in 19..21) "LOSS" else "WIN",
                now - 264 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V70.parityPairNet(entries).contains("jor-bijor+pair net"))
        assertTrue(V70.paritySessionNet(entries).contains("jor-bijor+session net"))
        assertTrue(V70.parityDirectionNet(entries).contains("jor-bijor+direction net"))
        assertTrue(V70.parityOtcNet(entries).contains("jor-bijor+OTC/Live net"))
        assertTrue(V70.parityExpiryNet(entries).contains("jor-bijor+expiry net"))
        assertTrue(V70.parityStakeBandNet(entries).contains("jor-bijor+stake net"))
        assertTrue(V70.paritySureBandNet(entries).contains("jor-bijor+Sure net"))
        assertTrue(V70.parityHourBlockNet(entries).contains("jor-bijor+hour-block net"))
        assertTrue(V70.parityPayoutBandNet(entries).contains("jor-bijor+payout net"))
        assertTrue(V70.afterNineteenWins(entries).contains("After-19-wins:"))
        assertTrue(V70.afterNineteenLosses(entries).contains("After-19-losses:"))
        assertTrue(V70.fifteenthTradeOfDay(entries).contains("Din-er 15th:"))
        assertTrue(V70.currentParitySessionJournal(entries, now)
            .contains("jor-bijor+session vs journal:"))
        assertTrue(V70.parityPairNet(emptyList()).contains("lagbe"))
        assertTrue(V70.afterNineteenWins(emptyList()).contains("lagbe"))
        assertTrue(V70.currentParitySessionJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v71BrainTools34() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 1056).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 44 in 20..39) "LOSS" else "WIN",
                now - 264 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V71.mod7PairNet(entries).contains("7-bhag+pair net"))
        assertTrue(V71.mod7SessionNet(entries).contains("7-bhag+session net"))
        assertTrue(V71.mod7DirectionNet(entries).contains("7-bhag+direction net"))
        assertTrue(V71.mod7OtcNet(entries).contains("7-bhag+OTC/Live net"))
        assertTrue(V71.mod7ExpiryNet(entries).contains("7-bhag+expiry net"))
        assertTrue(V71.mod7StakeBandNet(entries).contains("7-bhag+stake net"))
        assertTrue(V71.mod7SureBandNet(entries).contains("7-bhag+Sure net"))
        assertTrue(V71.mod7HourBlockNet(entries).contains("7-bhag+hour-block net"))
        assertTrue(V71.mod7PayoutBandNet(entries).contains("7-bhag+payout net"))
        assertTrue(V71.afterTwentyWins(entries).contains("After-20-wins:"))
        assertTrue(V71.afterTwentyLosses(entries).contains("After-20-losses:"))
        assertTrue(V71.sixteenthTradeOfDay(entries).contains("Din-er 16th:"))
        assertTrue(V71.currentMod7SessionJournal(entries, now)
            .contains("7-bhag+session vs journal:"))
        assertTrue(V71.mod7PairNet(emptyList()).contains("lagbe"))
        assertTrue(V71.afterTwentyWins(emptyList()).contains("lagbe"))
        assertTrue(V71.currentMod7SessionJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v72BrainTools35() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 1104).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 46 in 21..41) "LOSS" else "WIN",
                now - 276 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V72.mod11PairNet(entries).contains("11-bhag+pair net"))
        assertTrue(V72.mod11SessionNet(entries).contains("11-bhag+session net"))
        assertTrue(V72.mod11DirectionNet(entries).contains("11-bhag+direction net"))
        assertTrue(V72.mod11OtcNet(entries).contains("11-bhag+OTC/Live net"))
        assertTrue(V72.mod11ExpiryNet(entries).contains("11-bhag+expiry net"))
        assertTrue(V72.mod11StakeBandNet(entries).contains("11-bhag+stake net"))
        assertTrue(V72.mod11SureBandNet(entries).contains("11-bhag+Sure net"))
        assertTrue(V72.mod11HourBlockNet(entries).contains("11-bhag+hour-block net"))
        assertTrue(V72.mod11PayoutBandNet(entries).contains("11-bhag+payout net"))
        assertTrue(V72.afterTwentyOneWins(entries).contains("After-21-wins:"))
        assertTrue(V72.afterTwentyOneLosses(entries).contains("After-21-losses:"))
        assertTrue(V72.seventeenthTradeOfDay(entries).contains("Din-er 17th:"))
        assertTrue(V72.currentMod11SessionJournal(entries, now)
            .contains("11-bhag+session vs journal:"))
        assertTrue(V72.mod11PairNet(emptyList()).contains("lagbe"))
        assertTrue(V72.afterTwentyOneWins(emptyList()).contains("lagbe"))
        assertTrue(V72.currentMod11SessionJournal(emptyList(), now).contains("lagbe"))
    }
    @Test fun v73BrainTools36() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 1104).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 48 in 22..43) "LOSS" else "WIN",
                now - 276 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V73.mod13PairNet(entries).contains("13-bhag+pair net"))
        assertTrue(V73.mod13SessionNet(entries).contains("13-bhag+session net"))
        assertTrue(V73.mod13DirectionNet(entries).contains("13-bhag+direction net"))
        assertTrue(V73.mod13OtcNet(entries).contains("13-bhag+OTC/Live net"))
        assertTrue(V73.mod13ExpiryNet(entries).contains("13-bhag+expiry net"))
        assertTrue(V73.mod13StakeBandNet(entries).contains("13-bhag+stake net"))
        assertTrue(V73.mod13SureBandNet(entries).contains("13-bhag+Sure net"))
        assertTrue(V73.mod13HourBlockNet(entries).contains("13-bhag+hour-block net"))
        assertTrue(V73.mod13PayoutBandNet(entries).contains("13-bhag+payout net"))
        assertTrue(V73.afterTwentyTwoWins(entries).contains("After-22-wins:"))
        assertTrue(V73.afterTwentyTwoLosses(entries).contains("After-22-losses:"))
        assertTrue(V73.eighteenthTradeOfDay(entries).contains("Din-er 18th:"))
        assertTrue(V73.currentMod13SessionJournal(entries, now)
            .contains("13-bhag+session vs journal:"))
        assertTrue(V73.mod13PairNet(emptyList()).contains("lagbe"))
        assertTrue(V73.afterTwentyTwoWins(emptyList()).contains("lagbe"))
        assertTrue(V73.currentMod13SessionJournal(emptyList(), now).contains("lagbe"))
    }
    @Test fun v74BrainTools37() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 1200).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 50 in 23..46) "LOSS" else "WIN",
                now - 300 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V74.mod17PairNet(entries).contains("17-bhag+pair net"))
        assertTrue(V74.mod17SessionNet(entries).contains("17-bhag+session net"))
        assertTrue(V74.mod17DirectionNet(entries).contains("17-bhag+direction net"))
        assertTrue(V74.mod17OtcNet(entries).contains("17-bhag+OTC/Live net"))
        assertTrue(V74.mod17ExpiryNet(entries).contains("17-bhag+expiry net"))
        assertTrue(V74.mod17StakeBandNet(entries).contains("17-bhag+stake net"))
        assertTrue(V74.mod17SureBandNet(entries).contains("17-bhag+Sure net"))
        assertTrue(V74.mod17HourBlockNet(entries).contains("17-bhag+hour-block net"))
        assertTrue(V74.mod17PayoutBandNet(entries).contains("17-bhag+payout net"))
        assertTrue(V74.afterTwentyThreeWins(entries).contains("After-23-wins:"))
        assertTrue(V74.afterTwentyThreeLosses(entries).contains("After-23-losses:"))
        assertTrue(V74.nineteenthTradeOfDay(entries).contains("Din-er 19th:"))
        assertTrue(V74.currentMod17SessionJournal(entries, now)
            .contains("17-bhag+session vs journal:"))
        assertTrue(V74.mod17PairNet(emptyList()).contains("lagbe"))
        assertTrue(V74.afterTwentyThreeWins(emptyList()).contains("lagbe"))
        assertTrue(V74.currentMod17SessionJournal(emptyList(), now).contains("lagbe"))
    }
    @Test fun v75BrainTools38() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 1200).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 50 in 23..46) "LOSS" else "WIN",
                now - 300 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V75.mod19PairNet(entries).contains("19-bhag+pair net"))
        assertTrue(V75.mod19SessionNet(entries).contains("19-bhag+session net"))
        assertTrue(V75.mod19DirectionNet(entries).contains("19-bhag+direction net"))
        assertTrue(V75.mod19OtcNet(entries).contains("19-bhag+OTC/Live net"))
        assertTrue(V75.mod19ExpiryNet(entries).contains("19-bhag+expiry net"))
        assertTrue(V75.mod19StakeBandNet(entries).contains("19-bhag+stake net"))
        assertTrue(V75.mod19SureBandNet(entries).contains("19-bhag+Sure net"))
        assertTrue(V75.mod19HourBlockNet(entries).contains("19-bhag+hour-block net"))
        assertTrue(V75.mod19PayoutBandNet(entries).contains("19-bhag+payout net"))
        assertTrue(V75.afterTwentyFourWins(entries).contains("After-24-wins:"))
        assertTrue(V75.afterTwentyFourLosses(entries).contains("After-24-losses:"))
        assertTrue(V75.twentiethTradeOfDay(entries).contains("Din-er 20th:"))
        assertTrue(V75.currentMod19SessionJournal(entries, now)
            .contains("19-bhag+session vs journal:"))
        assertTrue(V75.mod19PairNet(emptyList()).contains("lagbe"))
        assertTrue(V75.afterTwentyFourWins(emptyList()).contains("lagbe"))
        assertTrue(V75.currentMod19SessionJournal(emptyList(), now).contains("lagbe"))
    }
    @Test fun v76BrainTools39() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 1200).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 50 in 23..46) "LOSS" else "WIN",
                now - 300 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V76.mod23PairNet(entries).contains("23-bhag+pair net"))
        assertTrue(V76.mod23SessionNet(entries).contains("23-bhag+session net"))
        assertTrue(V76.mod23DirectionNet(entries).contains("23-bhag+direction net"))
        assertTrue(V76.mod23OtcNet(entries).contains("23-bhag+OTC/Live net"))
        assertTrue(V76.mod23ExpiryNet(entries).contains("23-bhag+expiry net"))
        assertTrue(V76.mod23StakeBandNet(entries).contains("23-bhag+stake net"))
        assertTrue(V76.mod23SureBandNet(entries).contains("23-bhag+Sure net"))
        assertTrue(V76.mod23HourBlockNet(entries).contains("23-bhag+hour-block net"))
        assertTrue(V76.mod23PayoutBandNet(entries).contains("23-bhag+payout net"))
        assertTrue(V76.afterTwentyFiveWins(entries).contains("After-25-wins:"))
        assertTrue(V76.afterTwentyFiveLosses(entries).contains("After-25-losses:"))
        assertTrue(V76.twentyFirstTradeOfDay(entries).contains("Din-er 21st:"))
        assertTrue(V76.currentMod23SessionJournal(entries, now)
            .contains("23-bhag+session vs journal:"))
        assertTrue(V76.mod23PairNet(emptyList()).contains("lagbe"))
        assertTrue(V76.afterTwentyFiveWins(emptyList()).contains("lagbe"))
        assertTrue(V76.currentMod23SessionJournal(emptyList(), now).contains("lagbe"))
    }
    @Test fun v77BrainTools40() {
        val day = 86400000L
        val now = System.currentTimeMillis()
        fun entry(result: String, ts: Long, pair: String = "EUR/USD",
                  signal: String = "CALL", stake: Double = 10.0,
                  expiry: String = "1m", payout: Double = 80.0,
                  otc: Boolean = false, conf: Int = 62,
                  price: Double = 1.1) = JournalEntry(
            ts.toString() + result + pair + signal + stake + expiry + conf,
            pair, signal, expiry, otc, conf, price, payout, stake, result, ts, "")
        val entries = (0 until 1200).map { i ->
            val pair = when (i % 3) { 0 -> "BTC/USD"; 1 -> "XAU/USD"; else -> "EUR/USD" }
            entry(if (i % 50 in 23..46) "LOSS" else "WIN",
                now - 300 * day + i * 6 * 3600000L + (i % 20) * 180000L,
                pair = pair,
                signal = if ((i / 4) % 2 == 0) "CALL" else "PUT",
                stake = when (i % 4) { 0 -> 5.0; 1 -> 10.0; 2 -> 20.0; else -> 40.0 },
                expiry = if ((i / 2) % 2 == 0) "1m" else "5m",
                payout = when (i % 3) { 0 -> 90.0; 1 -> 80.0; else -> 70.0 },
                otc = i % 3 == 0,
                conf = when (i % 3) { 0 -> 65; 1 -> 60; else -> 55 },
                price = when (pair) { "BTC/USD" -> 90000.0; "XAU/USD" -> 2600.0; else -> 1.1 })
        }
        assertTrue(V77.mod29PairNet(entries).contains("29-bhag+pair net"))
        assertTrue(V77.mod29SessionNet(entries).contains("29-bhag+session net"))
        assertTrue(V77.mod29DirectionNet(entries).contains("29-bhag+direction net"))
        assertTrue(V77.mod29OtcNet(entries).contains("29-bhag+OTC/Live net"))
        assertTrue(V77.mod29ExpiryNet(entries).contains("29-bhag+expiry net"))
        assertTrue(V77.mod29StakeBandNet(entries).contains("29-bhag+stake net"))
        assertTrue(V77.mod29SureBandNet(entries).contains("29-bhag+Sure net"))
        assertTrue(V77.mod29HourBlockNet(entries).contains("29-bhag+hour-block net"))
        assertTrue(V77.mod29PayoutBandNet(entries).contains("29-bhag+payout net"))
        assertTrue(V77.afterTwentySixWins(entries).contains("After-26-wins:"))
        assertTrue(V77.afterTwentySixLosses(entries).contains("After-26-losses:"))
        assertTrue(V77.twentySecondTradeOfDay(entries).contains("Din-er 22nd:"))
        assertTrue(V77.currentMod29SessionJournal(entries, now)
            .contains("29-bhag+session vs journal:"))
        assertTrue(V77.mod29PairNet(emptyList()).contains("lagbe"))
        assertTrue(V77.afterTwentySixWins(emptyList()).contains("lagbe"))
        assertTrue(V77.currentMod29SessionJournal(emptyList(), now).contains("lagbe"))
    }

    @Test fun v78MarketIntel() {
        // Order book mirror: bid beshi positive, ultale negative soman
        val imbUp = V78MarketIntel.orderBookImbalance(80.0, 20.0)
        val imbDown = V78MarketIntel.orderBookImbalance(20.0, 80.0)
        assertTrue(imbUp > 0.5 && imbDown < -0.5)
        assertTrue(kotlin.math.abs(imbUp + imbDown) < 0.001)
        assertTrue(V78MarketIntel.orderBookScore(imbUp) > 0)
        assertTrue(V78MarketIntel.orderBookScore(imbDown) < 0)
        assertTrue(V78MarketIntel.orderBookImbalance(0.0, 0.0) == 0.0)
        // Long/short contrarian: long crowded negative, short crowded positive
        assertTrue(V78MarketIntel.longShortScore(3.0) < 0)
        assertTrue(V78MarketIntel.longShortScore(0.33) > 0)
        assertTrue(V78MarketIntel.longShortScore(null) == 0.0)
        assertTrue(kotlin.math.abs(V78MarketIntel.longShortScore(1.0)) < 0.01)
        // Whale mirror
        assertTrue(V78MarketIntel.whaleScore(200000.0, 0.0) > 0)
        assertTrue(V78MarketIntel.whaleScore(0.0, 200000.0) < 0)
        assertTrue(V78MarketIntel.whaleScore(0.0, 0.0) == 0.0)
        // Liquidation: short liq beshi positive, long liq beshi negative
        assertTrue(V78MarketIntel.liquidationScore(0.2, 0.8) > 0)
        assertTrue(V78MarketIntel.liquidationScore(0.8, 0.2) < 0)
        assertTrue(V78MarketIntel.liquidationScore(null, null) == 0.0)
        // Parse: OKX books shape
        val book = """{"code":"0","data":[{"asks":[["100","1.5"],["101","0.5"]],"bids":[["99","3"],["98","1"]]}]}"""
        assertTrue(V78MarketIntel.parseBookSide(book, "bids") == 4.0)
        assertTrue(V78MarketIntel.parseBookSide(book, "asks") == 2.0)
        // Parse long/short
        assertTrue(V78MarketIntel.parseLongShortRatio(
            """{"code":"0","data":[["123","1.94"],["122","1.95"]]}""") == 1.94)
        // Parse trades + whale flow
        val trades = V78MarketIntel.parseOkxTrades(
            """{"data":[{"px":"50000","sz":"2","side":"buy"},{"px":"50000","sz":"0.1","side":"sell"}]}""")
        assertTrue(trades.size == 2)
        val (wb, ws, largest) = V78MarketIntel.whaleFlow(trades)
        assertTrue(wb == 100000.0 && ws == 0.0 && largest == 100000.0)
        // Parse liquidation shares
        val liq = V78MarketIntel.parseLiquidationShares(
            """{"data":[{"details":[{"bkPx":"100","posSide":"long","side":"sell","sz":"3"},{"bkPx":"100","posSide":"short","side":"buy","sz":"1"}]}]}""")
        assertTrue(liq != null && liq.first > 0.7 && liq.second < 0.3)
        assertTrue(V78MarketIntel.parseLiquidationShares("{}") == null)
        // Correlation: eksathe uthle ~1, ulta ~-1, data kom null
        fun series(start: Double, sign: Double): List<Double> {
            var v = start; val out = mutableListOf(v)
            for (i in 1 until 40) {
                v *= 1.0 + sign * (0.001 + (i % 5) * 0.001)
                out.add(v)
            }
            return out
        }
        val up = series(100.0, 1.0)
        val up2 = series(50.0, 1.0)
        val down = series(200.0, -1.0)
        assertTrue((V78MarketIntel.correlation(up, up2) ?: 0.0) > 0.9)
        assertTrue((V78MarketIntel.correlation(up, down) ?: 0.0) < -0.9)
        assertTrue(V78MarketIntel.correlation(listOf(1.0, 2.0), listOf(1.0, 2.0)) == null)
        // Volatility regime: shanto pore osthir hole Osthir/Majhari
        val calm = (0 until 60).map { i ->
            Candle(i * 60L, 100.0, 100.1, 99.9, 100.0, 1.0) }
        val wild = calm + (60 until 80).map { i ->
            Candle(i * 60L, 100.0, 105.0, 95.0, 100.0, 1.0) }
        val regime = V78MarketIntel.volatilityRegime(wild)
        assertTrue(regime != null && regime.second >= 66)
        assertTrue(V78MarketIntel.volatilityRegime(calm.take(10)) == null)
        // Combine crypto: shob data thakle lines 6ta, adjustment cap-e
        val full = V78MarketIntel.combine(
            "BTC/USD", true, 80.0, 20.0, "OKX", 0.5, trades,
            0.2 to 0.8, "🔗 Correlation test", wild)
        assertTrue(full.lines.size == 54)
        assertTrue(full.adjustment in -6..6)
        assertTrue(full.lines[0].contains("Order Book"))
        assertTrue(full.lines[3].contains("Liquidation"))
        // Combine forex: honest nai, adjustment 0
        val fx = V78MarketIntel.combine(
            "EUR/USD", false, null, null, "", null, null, null,
            "🔗 Correlation note", wild)
        assertTrue(fx.adjustment == 0)
        assertTrue(fx.lines[0].contains("nai"))
        // Data na pele fake na
        val none = V78MarketIntel.combine(
            "BTC/USD", true, null, null, "OKX", null, null, null,
            null, wild)
        assertTrue(none.adjustment == 0)
        assertTrue(none.lines.any { it.contains("fake") })

        // v7.8 aro 8ta: taker/CVD/dominance/breadth/basis/putcall/news/altseason
        val rows = V78MarketIntel.parseTakerRows(
            """{"data":[["3","10","30"],["2","20","20"],["1","30","10"]]}""")
        assertTrue(rows.size == 3 && rows[0].first == 10.0 && rows[0].second == 30.0)
        assertTrue(V78MarketIntel.parseBtcDominance(
            """{"bitcoin_dominance_percentage":52.49}""") == 52.49)
        assertTrue(V78MarketIntel.parseBtcDominance(
            """{"data":{"market_cap_percentage":{"btc":54.25,"eth":10.7}}}""") == 54.25)
        val tickers = (listOf("BTC","ETH","SOL","XRP","ADA","DOGE")).joinToString(",") {
            """{"instId":"$it-USDT","last":"110","open24h":"100"}""" }
        val breadth = V78MarketIntel.parseBreadth("""{"data":[$tickers]}""")
        assertTrue(breadth != null && breadth.first == 100 && breadth.second == 6)
        assertTrue(V78MarketIntel.parseTickerLast(
            """{"data":[{"last":"48928.5"}]}""") == 48928.5)
        val pc = V78MarketIntel.parsePutCallRatio(
            """{"result":[{"instrument_name":"BTC-1JAN27-90000-P","open_interest":300.0},{"instrument_name":"BTC-1JAN27-90000-C","open_interest":100.0}]}""")
        assertTrue(pc != null && pc > 2.9 && pc < 3.1)
        val news = V78MarketIntel.parseNewsSentiment(
            "<rss><channel><title>Cointelegraph</title>" +
            "<item><title>Bitcoin surge rally bullish</title></item>" +
            "<item><title>Ethereum gains breakout</title></item>" +
            "<item><title>Solana adoption growth launch</title></item>" +
            "<item><title>XRP approval win</title></item>" +
            "<item><title>Dogecoin jump rise</title></item>" +
            "<item><title>Market crash warning</title></item>" +
            "</channel></rss>")
        assertTrue(news != null && news.first > 0 && news.second == 6)
        assertTrue(V78MarketIntel.altseasonMeter(45.0, 80)!! >= 65)
        assertTrue(V78MarketIntel.altseasonMeter(62.0, 20)!! <= 35)
        assertTrue(V78MarketIntel.altseasonMeter(null, null) == null)
        // Full combine aro 8ta shoho: taker buy beshi positive dik
        val full2 = V78MarketIntel.combine(
            "BTC/USD", true, 80.0, 20.0, "OKX", 0.5, trades,
            0.2 to 0.8, "corr", wild,
            takerBuyVol = 90.0, takerSellVol = 10.0, cvdNorm = 0.5,
            btcDominancePct = 52.0, breadthUpPct = 80, breadthCount = 12,
            basisPct = 0.01, putCallRatio = 1.4, putCallAvailable = true,
            newsSentiment = 0.5, newsCount = 20)
        assertTrue(full2.lines.size == 54)
        assertTrue(full2.adjustment in 1..6)
        assertTrue(full2.lines.any { it.contains("Taker") })
        assertTrue(full2.lines.any { it.contains("Altseason") })
        // Put/call onno pair-e honest nai
        val sol = V78MarketIntel.combine(
            "SOL/USD", true, null, null, "OKX", null, null, null,
            null, wild, putCallAvailable = false)
        assertTrue(sol.lines.any { it.contains("Put/Call") && it.contains("nai") })

        // v7.8 aro 10ta (mot notun 24ta)
        val volCandles = (0 until 60).map { i ->
            val base = 100.0 + i * 0.1
            Candle(i * 60L, base, base + 0.5, base - 0.5, base + 0.2,
                if (i == 30) 100.0 else 10.0) }
        assertTrue(V78MarketIntel.volumeProfilePoc(volCandles) != null)
        assertTrue(V78MarketIntel.anchoredVwap(volCandles) != null)
        val noVol = volCandles.map { it.copy(volume = 0.0) }
        assertTrue(V78MarketIntel.volumeProfilePoc(noVol) == null)
        assertTrue(V78MarketIntel.anchoredVwap(noVol) == null)
        val absorb = (0 until 30).map { i ->
            if (i == 29) Candle(i * 60L, 100.7, 101.0, 99.0, 100.9, 500.0)
            else Candle(i * 60L, 100.0, 100.5, 99.5, 100.1, 10.0) }
        assertTrue(V78MarketIntel.detectAbsorption(absorb) == 1)
        val mp = V78MarketIntel.parseMaxPain(
            """{"result":[{"instrument_name":"BTC-1JAN27-90000-C","open_interest":10.0},{"instrument_name":"BTC-1JAN27-90000-P","open_interest":10.0},{"instrument_name":"BTC-1JAN27-100000-C","open_interest":50.0},{"instrument_name":"BTC-1JAN27-80000-P","open_interest":50.0}]}""")
        assertTrue(mp == 90000.0)
        val iv = V78MarketIntel.parseIvRank(
            """{"result":{"data":[[1,50,50,50,50],[2,55,55,55,55],[3,60,60,60,60],[4,65,65,65,65],[5,70,70,70,70],[6,75,75,75,75],[7,80,80,80,80],[8,85,85,85,85],[9,90,90,90,90],[10,95,95,95,95]]}}""")
        assertTrue(iv != null && iv.first == 100 && iv.second == 95.0)
        assertTrue(V78MarketIntel.parseStableDominance(
            """{"data":{"market_cap_percentage":{"btc":54.0,"usdt":9.3,"usdc":3.8}}}""")!! > 13.0)
        assertTrue(V78MarketIntel.parseYahooChangePct(
            """{"chart":{"result":[{"meta":{"regularMarketPrice":110.0,"chartPreviousClose":100.0}}]}}""") == 10.0)
        // Seasonality + auto weight journal theke
        val nowMs = System.currentTimeMillis()
        val journal = (0 until 20).map { i ->
            JournalEntry("j$i", "BTC/USD", "CALL", "1m", false, 62,
                50000.0, 80.0, 10.0, if (i < 15) "WIN" else "LOSS",
                nowMs - i * 7L * 24 * 3600 * 1000, "") }
        val season = V78MarketIntel.seasonality(journal, nowMs)
        assertTrue(season != null && season.first == 75)
        assertTrue(V78MarketIntel.autoWeightFactor(journal) > 1.0)
        assertTrue(V78MarketIntel.autoWeightFactor(emptyList()) == 1.0)
        val full3 = V78MarketIntel.combine(
            "BTC/USD", true, 80.0, 20.0, "OKX", 0.5, trades,
            0.2 to 0.8, "corr", volCandles,
            takerBuyVol = 90.0, takerSellVol = 10.0, cvdNorm = 0.5,
            btcDominancePct = 52.0, breadthUpPct = 80, breadthCount = 12,
            basisPct = 0.01, putCallRatio = 1.4, putCallAvailable = true,
            newsSentiment = 0.5, newsCount = 20,
            maxPainPrice = 52000.0, ivRankPct = 80, ivLevel = 70.0,
            stableDominancePct = 13.1, riskOnOff = 0.6,
            riskDetail = "SPX +1.0%", journalEntries = journal,
            nowMs = nowMs)
        assertTrue(full3.lines.size == 54)
        assertTrue(full3.reasons.size == 54)
        assertTrue(full3.lines.any { it.contains("Volume Profile") })
        assertTrue(full3.lines.any { it.contains("Max Pain") })
        assertTrue(full3.lines.any { it.contains("Auto Weight") })
        assertTrue(full3.adjustment in -6..6)

        // Mot analysis check 64+ (asol reasons theke guna)
        val sentiment = com.example.data.V22Sentiment.combine(
            50, 0.0001, 1.0, 0.5, "test")
        val qa = QuotexAnalyzer.analyze(
            QuotexAsset.BTCUSD, QuotexExpiry.M1, false,
            upCandles(), QuantConfig(), "test", null,
            sentimentAdjustment = sentiment.adjustment,
            sentimentReasons = sentiment.reasons,
            intelAdjustment = full3.adjustment,
            intelReasons = full3.reasons,
            intelLines = full3.lines,
            nowEpochSec = upCandles().last().timestampSec + 30
        )
        val motCheck = qa.reasons.map { it.name }.distinct().size
        println("MOT_ANALYSIS_CHECK=" + motCheck)
        assertTrue("mot check $motCheck < 94", motCheck >= 94)
        assertTrue(qa.marketIntelLines.size == 54)

        // v7.8 aro 30ta parse/helper check
        assertTrue(com.example.data.V78Extra.parseFunding(
            """{"data":[{"fundingRate":"0.0000412"}]}""") != null)
        assertTrue(com.example.data.V78Extra.parseOiChange(
            """{"data":[["12","110"],["11","108"],["10","106"],["9","104"],["8","102"],["7","100"]]}""")!! > 9.0)
        val gs = com.example.data.V78Extra.parseGammaSkew(
            """{"result":[{"instrument_name":"BTC-1JAN27-90000-P","mark_iv":80.0,"open_interest":10.0},{"instrument_name":"BTC-1JAN27-90000-C","mark_iv":60.0,"open_interest":10.0}]}""",
            90000.0)
        assertTrue(gs != null && gs.first == 20.0)
        val social = com.example.data.V78Extra.parseSocialSentiment(
            """{"hits":[{"title":"Bitcoin rally gains"},{"title":"Bitcoin adoption record"},{"title":"Crypto growth win"},{"title":"Ethereum surge"},{"title":"Bitcoin crash warning"}]}""")
        assertTrue(social != null && social.first > 0)
        assertTrue(full3.lines.any { it.contains("Wyckoff") })
        assertTrue(full3.lines.any { it.contains("ETF Flow") && it.contains("fake") })
        assertTrue(full3.lines.any { it.contains("Exchange Netflow") })
        assertTrue(full3.lines.any { it.contains("Mean Reversion") })
        assertTrue(full3.reasons.map { it.name }.distinct().size == 54)
    }

    @Test fun v79StrongFilter() {
        val ok = com.example.data.StrongFilter.Confirmation(5, 7)
        val weak = com.example.data.StrongFilter.Confirmation(2, 7)
        // Strong: Sure>=62, score>=35, confirmation beshi -> nao
        val strong = autoDecision(60, 55, highSureMode = true,
            highSureThreshold = 62, strongSignalMode = true,
            confirmation = ok)
        assertEquals(QuotexSignal.CALL, strong.signal)
        assertEquals(QuotexSignal.CALL, strong.directionSignal)
        val strongSell = autoDecision(-60, -55, highSureMode = true,
            highSureThreshold = 62, strongSignalMode = true,
            confirmation = ok)
        assertEquals(QuotexSignal.PUT, strongSell.signal)
        // Sure 62 kintu score majhari (28) -> direction BUY, take na
        val mid = autoDecision(30, 25, highSureMode = true,
            highSureThreshold = 62, strongSignalMode = true,
            confirmation = ok)
        assertEquals(QuotexSignal.CALL, mid.directionSignal)
        assertEquals(QuotexSignal.WAIT, mid.signal)
        assertTrue(mid.waitReasonBangla!!.contains("Strong Signal Mode"))
        // Confirmation kom -> take na, karon shoho
        val lowConf = autoDecision(60, 55, highSureMode = true,
            highSureThreshold = 62, strongSignalMode = true,
            confirmation = weak)
        assertEquals(QuotexSignal.WAIT, lowConf.signal)
        assertTrue(lowConf.waitReasonBangla!!.contains("confirmation"))
        // Conflict: score dampen + take na
        val conf = autoDecision(70, -70, highSureMode = true,
            highSureThreshold = 62, strongSignalMode = true,
            confirmation = ok)
        assertTrue(conf.conflict)
        assertEquals(QuotexSignal.WAIT, conf.signal)
        assertTrue(kotlin.math.abs(conf.finalScore) < 35)
        // Strong OFF hole ager moto take (toggle kaj kore)
        val off = autoDecision(30, 25, highSureMode = true,
            highSureThreshold = 62, strongSignalMode = false,
            confirmation = weak)
        // Sure score 28-e ~59 <62 tai high-sure gate-e WAIT; threshold
        // 55 dile take hobe — strong gate off proman
        val off2 = autoDecision(30, 25, highSureMode = true,
            highSureThreshold = 55, strongSignalMode = false,
            confirmation = weak)
        assertEquals(QuotexSignal.CALL, off2.signal)
        assertEquals(QuotexSignal.WAIT, off.signal)
        // Confirmation hisab: group mile kina
        val reasons = listOf(
            com.example.data.IndicatorReason("EMA Trend", "", 1, "", com.example.data.IndicatorGroup.TREND),
            com.example.data.IndicatorReason("RSI", "", 1, "", com.example.data.IndicatorGroup.MOMENTUM),
            com.example.data.IndicatorReason("MACD", "", 1, "", com.example.data.IndicatorGroup.MOMENTUM),
            com.example.data.IndicatorReason("Bollinger", "", -1, "", com.example.data.IndicatorGroup.VOLATILITY)
        )
        val c = com.example.data.StrongFilter.confirmation(
            reasons, 1, chartScore = 40, mtfAgree = true)
        assertTrue(c.confirmed >= 3 && c.total >= 4)
        // Entry line strong na hole clear
        val line = com.example.data.V16Indicators.entryTimeText(
            QuotexSignal.WAIT, 60, 30, QuotexSignal.CALL)
        assertTrue(line.contains("Strong na"))
        // Sure cap 65-i ache
        assertTrue(strong.confidencePct <= 65)
    }

    @Test fun v79Extras() {
        val ok = com.example.data.StrongFilter.Confirmation(6, 7)
        assertEquals("A", com.example.data.V79Extras.grade(65, 55, ok, false))
        assertEquals("B", com.example.data.V79Extras.grade(62, 40,
            com.example.data.StrongFilter.Confirmation(5, 7), false))
        assertEquals("C", com.example.data.V79Extras.grade(62, 20, ok, false))
        assertEquals("C", com.example.data.V79Extras.grade(65, 55, ok, true))
        fun entry(result: String, ts: Long, stake: Double = 100.0) =
            com.example.data.JournalEntry(
                id = "$ts", assetLabel = "BTC/USD", signalLabel = "CALL",
                expiryLabel = "1m", isOtc = false, confidencePct = 62,
                price = 100.0, payoutPct = 80.0, stake = stake,
                result = result, timestampMs = ts)
        val now = System.currentTimeMillis()
        val losses = listOf(
            entry("LOSS", now - 60_000), entry("LOSS", now - 120_000),
            entry("LOSS", now - 180_000))
        assertTrue(com.example.data.V79Extras.lossCooldownReason(
            losses, true, now)!!.contains("Loss Cooldown"))
        assertTrue(com.example.data.V79Extras.lossCooldownReason(
            losses, false, now) == null)
        assertTrue(com.example.data.V79Extras.lossCooldownReason(
            losses, true, now + 31 * 60_000L) == null)
        val wins = listOf(entry("WIN", now - 60_000, 1000.0))
        assertTrue(com.example.data.V79Extras.dailyTargetReason(
            wins, true, 500.0, now)!!.contains("Daily Target"))
        assertTrue(com.example.data.V79Extras.dailyTargetReason(
            wins, true, 0.0, now) == null)
        assertTrue(com.example.data.V79Extras.dailyTargetReason(
            wins, true, 900.0, now) == null)
    }

    @Test fun v80SilverFallbackPayout() {
        // Alternate symbol map
        assertEquals("XAGUSD=X",
            com.example.data.YahooDataSource.alternateSymbol("SI=F"))
        assertEquals("SI=F",
            com.example.data.YahooDataSource.alternateSymbol("XAGUSD=X"))
        assertEquals("XAUUSD=X",
            com.example.data.YahooDataSource.alternateSymbol("GC=F"))
        assertTrue(com.example.data.YahooDataSource
            .alternateSymbol("EURUSD=X") == null)
        // Timestamp chara, meta time diye parse
        val closes = (1..40).joinToString(",") { "${40.0 + it * 0.01}" }
        val body = "{\"chart\":{\"result\":[{\"meta\":" +
            "{\"regularMarketTime\":1798700000}," +
            "\"indicators\":{\"quote\":[{\"close\":[$closes]}]}}]}}"
        val candles = com.example.data.YahooDataSource
            .parseChart(body, "1m")
        assertEquals(40, candles.size)
        assertEquals(1798700000L, candles.last().timestampSec)
        assertEquals(1798700000L - 39 * 60L, candles.first().timestampSec)
        // Timestamp-o nai meta-o nai: fail, fake fresh na
        val body2 = "{\"chart\":{\"result\":[{\"indicators\":" +
            "{\"quote\":[{\"close\":[$closes]}]}}]}}"
        assertTrue(runCatching {
            com.example.data.YahooDataSource.parseChart(body2, "1m")
        }.isFailure)
        // Payout OCR: bonus bad, sesher % payout
        assertEquals(20.0, ChartPixelAnalyzer.parsePayoutPct(
            "Get a 50% bonus on your deposit!\nSilver 20%\nBuy Sell")!!, 0.001)
        assertEquals(77.0, ChartPixelAnalyzer.parsePayoutPct(
            "EUR/USD OTC 77%")!!, 0.001)
        assertTrue(ChartPixelAnalyzer.parsePayoutPct("Silver Buy Sell") == null)
    }

    @Test fun v80SignalLock() {
        val tf = 60L
        val t0 = 1798700040L // candle start + 0? aligned below
        val start = com.example.data.SignalLock.candleStart(t0, tf)
        // strong SELL lock
        var lock = com.example.data.SignalLock.update(
            null, "Silver (XAG/USD)", QuotexSignal.PUT, "A",
            -45, 64, start + 5, tf, true)
        assertTrue(lock != null && lock.direction == QuotexSignal.PUT)
        // 15s pore ulta BUY/WAIT eleo lock bodlabe na
        lock = com.example.data.SignalLock.update(
            lock, "Silver (XAG/USD)", QuotexSignal.CALL, "A",
            50, 65, start + 20, tf, true)
        assertEquals(QuotexSignal.PUT, lock!!.direction)
        lock = com.example.data.SignalLock.update(
            lock, "Silver (XAG/USD)", QuotexSignal.WAIT, "C",
            0, 50, start + 35, tf, true)
        assertEquals(QuotexSignal.PUT, lock!!.direction)
        // entry line clear
        assertTrue(com.example.data.SignalLock.entryText(
            lock, start + 5, tf).contains("Lock SELL nao"))
        assertTrue(com.example.data.SignalLock.entryText(
            lock, start + 30, tf).contains("30s baki"))
        // majh candle-e strong signal eleo lock hobe na,
        // candle close / notun candle shurutei lock
        assertTrue(com.example.data.SignalLock.update(
            null, "EUR/USD", QuotexSignal.CALL, "A", 50, 65,
            start + 30, tf, true) == null)
        assertTrue(com.example.data.SignalLock
            .isCandleCloseMoment(start + 2, tf))
        assertTrue(!com.example.data.SignalLock
            .isCandleCloseMoment(start + 30, tf))
        // notun candle-e lock nai, notun signal lock hobe
        assertTrue(com.example.data.SignalLock.activeLock(
            lock, "Silver (XAG/USD)", start + 61, tf) == null)
        val lock2 = com.example.data.SignalLock.update(
            lock, "Silver (XAG/USD)", QuotexSignal.CALL, "B",
            40, 63, start + 65, tf, true)
        assertEquals(QuotexSignal.CALL, lock2!!.direction)
        // WAIT lock hoy na, toggle off hole lock nai
        assertTrue(com.example.data.SignalLock.update(
            null, "EUR/USD", QuotexSignal.WAIT, "C", 0, 50,
            start + 5, tf, true) == null)
        assertTrue(com.example.data.SignalLock.update(
            null, "EUR/USD", QuotexSignal.CALL, "A", 50, 65,
            start + 5, tf, false) == null)
        // onno asset-e lock cholbe na
        assertTrue(com.example.data.SignalLock.activeLock(
            lock, "EUR/USD", start + 10, tf) == null)
    }

    @Test fun v80TimeframeDetect() {
        val parse = com.example.data.OcrPairParser
        // v8.1: Timer field hh:mm — 00:05 mane 5 MINUTE, 5s na
        // (Zihad: 5 minute dicilo, 5s asche — ulta parse chilo)
        assertEquals(QuotexExpiry.M5, parse.detectExpiry("Timer 00:05"))
        assertEquals(QuotexExpiry.M15, parse.detectExpiry("Timer 00:15"))
        assertEquals(QuotexExpiry.S15, parse.detectExpiry("EUR/USD 15s"))
        assertEquals(QuotexExpiry.M30, parse.detectExpiry("Silver Timer 00:30 Buy"))
        // Picker mm:ss — 01:00/02:00/05:00/15:00 minute
        assertEquals(QuotexExpiry.M1, parse.detectExpiry("Timer 01:00"))
        assertEquals(QuotexExpiry.M2, parse.detectExpiry("Timer 02:00"))
        assertEquals(QuotexExpiry.M5, parse.detectExpiry("Timer 05:00"))
        assertEquals(QuotexExpiry.M15, parse.detectExpiry("Timer 15:00"))
        assertEquals(QuotexExpiry.S30, parse.detectExpiry("EUR/USD 30s"))
        assertEquals(QuotexExpiry.M5, parse.detectExpiry("BTC 5m chart"))
        // countdown eka expiry na
        assertTrue(parse.detectExpiry("00:32 baki") == null)
        // 30s lock: 30 second candle align
        val start = com.example.data.SignalLock.candleStart(1798700040L, 30L)
        val lock = com.example.data.SignalLock.update(
            null, "Silver (XAG/USD)", QuotexSignal.PUT, "A",
            -45, 64, start + 2, 30L, true)
        assertTrue(lock != null)
        assertTrue(com.example.data.SignalLock.activeLock(
            lock, "Silver (XAG/USD)", start + 29, 30L) != null)
        assertTrue(com.example.data.SignalLock.activeLock(
            lock, "Silver (XAG/USD)", start + 31, 30L) == null)
    }


    @Test fun v81TimerMinuteSecondUltaNa() {
        val parse = com.example.data.OcrPairParser
        // Zihad screenshot: Timer 00:03 = 3 minute, ager 15m na
        assertEquals(QuotexExpiry.M3, parse.detectExpiry("USD/JPY OTC Timer 00:03"))
        assertEquals(QuotexExpiry.M3, parse.detectExpiry("Timer\n00:03"))
        // Picker 03:00 = 3 minute
        assertEquals(QuotexExpiry.M3, parse.detectExpiry("Timer 03:00"))
        // 5 minute dile 5m-i, 5s na; 5s hole hh:mm:ss
        assertEquals(QuotexExpiry.M5, parse.detectExpiry("Timer 00:05"))
        assertEquals(QuotexExpiry.M5, parse.detectExpiry("Timer 05:00"))
        assertEquals(QuotexExpiry.S5, parse.detectExpiry("Timer 00:00:05"))
        assertEquals(QuotexExpiry.S15, parse.detectExpiry("Timer 00:00:15"))
        assertEquals(QuotexExpiry.S30, parse.detectExpiry("Timer 00:00:30"))
        assertEquals(QuotexExpiry.M1, parse.detectExpiry("Timer 00:01"))
        assertEquals(QuotexExpiry.M2, parse.detectExpiry("Timer 00:02"))
        assertEquals(QuotexExpiry.M30, parse.detectExpiry("Timer 00:30"))
        assertEquals(QuotexExpiry.M45, parse.detectExpiry("Timer 00:45"))
        assertEquals(QuotexExpiry.H1, parse.detectExpiry("Timer 01:00:00"))
        assertEquals(QuotexExpiry.M3, parse.detectExpiry("3 min"))
        assertEquals(QuotexExpiry.M30, parse.detectExpiry("30 min"))
        // Timer priority: screen-e 15m lekha thakleo Timer 00:03 jitbe
        assertEquals(QuotexExpiry.M3,
            parse.detectExpiry("USD/JPY 15m Timer 00:03"))
        // AutoSwitch: ager 15m setting Timer detect-e bodle 3m hobe
        val sw = com.example.data.AutoSwitch.apply(
            QuotexAsset.USDJPY, QuotexExpiry.M15, true,
            parse.parse("USD/JPY OTC Timer 00:03"))
        assertEquals(QuotexExpiry.M3, sw.expiry)
        assertTrue(sw.noteBangla.contains("3m"))
    }

    @Test fun v84TimerHhMmSsScreenshot() {
        val parse = com.example.data.OcrPairParser
        // Zihad screenshot 2026-12-31: Gold OTC Timer 00:02:00,
        // card-e 15m aschilo — ekhon 2m-i asbe
        assertEquals(QuotexExpiry.M2,
            parse.detectExpiry("Gold OTC Timer 00:02:00"))
        assertEquals(QuotexExpiry.M3,
            parse.detectExpiry("Timer 00:03:00"))
        assertEquals(QuotexExpiry.M5,
            parse.detectExpiry("Timer 00:05:00"))
        assertEquals(QuotexExpiry.S30,
            parse.detectExpiry("Timer 00:00:30"))
        // OCR-e Timer label ar value-er majhe onno lekha
        assertEquals(QuotexExpiry.M2, parse.detectExpiry(
            "Gold OTC 92% Timer Investment 00:02:00 100 Payout 192"))
        // Label OCR-e miss holeo hh:mm:ss value theke 2m
        assertEquals(QuotexExpiry.M2, parse.detectExpiry(
            "Gold OTC 00:03:47 Beginning of trade 00:02:00 Buy Sell"))
        // Timer priority: 15m lekha/ager setting thakleo Timer jitbe
        assertEquals(QuotexExpiry.M2, parse.detectExpiry(
            "Gold OTC 15m Timer 00:02:00"))
        // Countdown 00:03:47 expiry na, axis time-o na
        assertTrue(parse.detectExpiry("00:03:47 baki 23:56 00:04") == null)
        // OCR space / O vul
        assertEquals(QuotexExpiry.M2,
            parse.detectExpiry("Timer 00 : 02 : 00"))
        assertEquals(QuotexExpiry.M3,
            parse.detectExpiry("Timer OO:03:OO"))
        // Picker 01:00 selected, field 00:01:00 = 1m (2m na)
        assertEquals(QuotexExpiry.M1,
            parse.detectExpiry("Timer 00:01:00"))
        assertEquals(QuotexExpiry.M1,
            parse.detectExpiry("Timer 01:00"))
        assertEquals(QuotexExpiry.M1, parse.detectExpiry(
            "00:05 00:10 00:30 01:00 02:00 Timer 00:01:00"))
        // AutoSwitch: ager 15m bodle 2m, note-e 2m
        val sw = com.example.data.AutoSwitch.apply(
            QuotexAsset.GOLD, QuotexExpiry.M15, true,
            parse.parse("Gold OTC Timer Investment 00:02:00"))
        assertEquals(QuotexExpiry.M2, sw.expiry)
        assertTrue(sw.noteBangla.contains("2m"))
    }

    @Test fun v84CardCountdownClear() {
        val v16 = com.example.data.V16Indicators
        // 673s na — clear m:ss
        assertEquals("45s", v16.countdownText(45))
        assertEquals("1:47", v16.countdownText(107))
        assertEquals("11:13", v16.countdownText(673))
        // 2m candle, 13s geche = 1:47 baki card-e
        val line = v16.entryTimeText(
            QuotexSignal.PUT, 120, 120L * 1000 + 13)
        assertTrue(line.contains("⏱ 1:47 baki"))
        assertTrue(!line.contains("107s"))
    }

    @Test fun v80PreCloseCountdown() {
        val tf = 60L
        val start = com.example.data.SignalLock.candleStart(1798700040L, tf)
        assertTrue(com.example.data.SignalLock.isPreClose(start + 55, tf))
        assertTrue(com.example.data.SignalLock.isPreClose(start + 59, tf))
        assertTrue(!com.example.data.SignalLock.isPreClose(start + 54, tf))
        assertEquals(5L, com.example.data.SignalLock
            .secondsLeft(start + 55, tf))
        assertEquals(1L, com.example.data.SignalLock
            .secondsLeft(start + 59, tf))
        // T-5 scan-e lock porer candle-er jonno
        val lock = com.example.data.SignalLock.update(
            null, "EUR/USD", QuotexSignal.PUT, "A", -45, 64,
            start + 56, tf, true)!!
        assertEquals(start + 60, lock.candleStartSec)
        assertTrue(com.example.data.SignalLock.entryText(
            lock, start + 55, tf).contains("5... ready thako"))
        // candle ashar 3 second age ekhon nao
        assertTrue(com.example.data.SignalLock.entryText(
            lock, start + 57, tf).contains("SELL ekhon nao"))
        assertTrue(com.example.data.SignalLock.entryText(
            lock, start + 62, tf).contains("Lock SELL nao"))
        assertTrue(com.example.data.SignalLock.activeLock(
            lock, "EUR/USD", start + 62, tf) != null)
    }

    @Test fun v82AutoScanCandleOnujayi() {
        val lock = com.example.data.SignalLock
        // 1m candle: majhe (10s/15s/30s/45s-e) scan na
        val start = lock.candleStart(1798700100L, 60L)
        var last = start
        for (off in listOf(10L, 15L, 20L, 30L, 45L, 50L, 54L)) {
            assertEquals(null, lock.autoScanDueCandle(start + off, 60L, last))
        }
        // Close-er 5 second age ekbar prepare scan (porer candle)
        assertEquals(start + 60, lock.autoScanDueCandle(start + 55, 60L, last))
        last = start + 60
        // Ek candle-e dubar na (56/57/58/59-eo na)
        for (off in listOf(56L, 57L, 58L, 59L)) {
            assertEquals(null, lock.autoScanDueCandle(start + off, 60L, last))
        }
        // Porer candle majheo scan na, tar close-er 5s age abar
        assertEquals(null, lock.autoScanDueCandle(start + 90, 60L, last))
        assertEquals(start + 120, lock.autoScanDueCandle(start + 115, 60L, last))
        // 3m: proti 3 minute-e ekbar, majhe 10s por por na
        val s3 = lock.candleStart(1798700100L, 180L)
        assertEquals(null, lock.autoScanDueCandle(s3 + 10, 180L, s3))
        assertEquals(null, lock.autoScanDueCandle(s3 + 100, 180L, s3))
        assertEquals(s3 + 180, lock.autoScanDueCandle(s3 + 175, 180L, s3))
        // 5s: proti candle-e ekbar
        val s5 = lock.candleStart(1798700100L, 5L)
        assertEquals(s5 + 5, lock.autoScanDueCandle(s5 + 1, 5L, s5))
        assertEquals(null, lock.autoScanDueCandle(s5 + 2, 5L, s5 + 5))
        assertEquals(s5 + 10, lock.autoScanDueCandle(s5 + 6, 5L, s5 + 5))
        // 30s: close-er 5s age, majhe na
        val s30 = lock.candleStart(1798700100L, 30L)
        assertEquals(null, lock.autoScanDueCandle(s30 + 15, 30L, s30))
        assertEquals(s30 + 30, lock.autoScanDueCandle(s30 + 25, 30L, s30))
        // Prepare miss hole notun candle-er prothom 3s-e catch-up ekbar
        assertEquals(start + 60, lock.autoScanDueCandle(start + 61, 60L, start))
        assertEquals(null, lock.autoScanDueCandle(start + 70, 60L, start))
    }

    @Test fun v83PatternLibrary40() {
        val lib = com.example.data.V83PatternLibrary
        assertEquals(40, lib.TOTAL)
        assertEquals(20, lib.BULLISH.size)
        assertEquals(20, lib.BEARISH.size)
        assertEquals(40, (lib.BULLISH + lib.BEARISH).toSet().size)
        fun names(cs: List<Candle>) =
            ProFeatures.detectPatterns(cs).second.map { it.name }
        fun has(cs: List<Candle>, n: String) =
            assertTrue("$n paoa jayni: ${names(cs)}",
                names(cs).any { it.contains(n) })
        val base = flatCandles(20)
        // Piercing / Dark Cloud
        has(base + listOf(Candle(1,102.0,102.2,99.8,100.0,1.0),
            Candle(2,99.9,101.6,99.7,101.5,1.0)), "Piercing")
        has(base + listOf(Candle(1,100.0,102.2,99.8,102.0,1.0),
            Candle(2,102.1,102.3,100.4,100.5,1.0)), "Dark Cloud")
        // Harami
        has(base + listOf(Candle(1,103.0,103.2,99.8,100.0,1.0),
            Candle(2,100.8,101.4,100.6,101.2,1.0)), "Bullish Harami")
        has(base + listOf(Candle(1,100.0,103.2,99.8,103.0,1.0),
            Candle(2,102.2,102.4,101.6,101.8,1.0)), "Bearish Harami")
        // Tweezer
        has(base + listOf(Candle(1,101.0,101.2,99.0,100.0,1.0),
            Candle(2,100.0,101.2,99.02,101.0,1.0)), "Tweezer Bottom")
        has(base + listOf(Candle(1,100.0,102.0,99.8,101.0,1.0),
            Candle(2,101.0,102.02,99.8,100.0,1.0)), "Tweezer Top")
        // Soldiers / Crows
        has(base + listOf(Candle(1,100.0,101.2,99.9,101.0,1.0),
            Candle(2,100.5,102.2,100.4,102.0,1.0),
            Candle(3,101.5,103.2,101.4,103.0,1.0)), "Three White Soldiers")
        has(base + listOf(Candle(1,103.0,103.1,101.8,102.0,1.0),
            Candle(2,102.5,102.6,100.8,101.0,1.0),
            Candle(3,101.5,101.6,99.8,100.0,1.0)), "Three Black Crows")
        // Dragonfly / Gravestone
        has(base + Candle(1,100.0,100.05,98.0,100.02,1.0), "Dragonfly Doji")
        has(base + Candle(1,100.0,102.0,99.95,99.98,1.0), "Gravestone Doji")
        // Marubozu
        has(base + Candle(1,100.0,102.05,99.95,102.0,1.0), "Bullish Marubozu")
        has(base + Candle(1,102.0,102.05,99.95,100.0,1.0), "Bearish Marubozu")
        // Kicker
        has(base + listOf(Candle(1,101.0,101.2,99.8,100.0,1.0),
            Candle(2,101.5,103.2,101.4,103.0,1.0)), "Bullish Kicker")
        has(base + listOf(Candle(1,100.0,101.2,99.8,101.0,1.0),
            Candle(2,99.5,99.6,97.8,98.0,1.0)), "Bearish Kicker")
        // Three Inside / Outside
        has(base + listOf(Candle(1,103.0,103.2,99.8,100.0,1.0),
            Candle(2,100.8,101.4,100.6,101.2,1.0),
            Candle(3,101.2,103.6,101.1,103.5,1.0)), "Three Inside Up")
        has(base + listOf(Candle(1,100.0,103.2,99.8,103.0,1.0),
            Candle(2,102.2,102.4,101.6,101.8,1.0),
            Candle(3,101.8,101.9,99.4,99.5,1.0)), "Three Inside Down")
        // Rising / Falling Three Methods
        has(base + listOf(Candle(1,100.0,103.2,99.9,103.0,1.0),
            Candle(2,102.5,102.7,101.8,102.0,1.0),
            Candle(3,102.0,102.2,101.3,101.5,1.0),
            Candle(4,101.5,101.7,101.0,101.2,1.0),
            Candle(5,101.5,104.2,101.4,104.0,1.0)), "Rising Three Methods")
        has(base + listOf(Candle(1,103.0,103.1,99.8,100.0,1.0),
            Candle(2,100.5,101.2,100.3,101.0,1.0),
            Candle(3,101.0,101.7,100.8,101.5,1.0),
            Candle(4,101.5,102.0,101.3,101.8,1.0),
            Candle(5,101.5,101.6,98.8,99.0,1.0)), "Falling Three Methods")
        // Cap: onek pattern ekshathe holeo score cap-er bhitore
        val (capScore, _) = ProFeatures.detectPatterns(base + listOf(
            Candle(1,103.0,103.2,99.8,100.0,1.0),
            Candle(2,99.9,104.2,99.8,104.0,1.0)))
        assertTrue(capScore in -18..18)
        // Replay: deterministic random-walk-e dui diker pattern-i ashe
        var seed = 42L; var price = 100.0
        val cs = mutableListOf<Candle>()
        repeat(600) { i ->
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val d = ((seed ushr 33) % 200 - 100) / 50.0
            val o = price; price += d
            cs.add(Candle(i * 60L, o, maxOf(o, price) + 0.3,
                minOf(o, price) - 0.3, price, 1000.0))
        }
        var bullHits = 0; var bearHits = 0; var wins = 0; var takes = 0
        for (i in 30 until cs.size - 1) {
            val (sc, _) = lib.detect(cs.subList(0, i + 1))
            assertTrue(sc in -18..18)
            if (sc > 0) bullHits++; if (sc < 0) bearHits++
            if (sc != 0) {
                takes++
                val up = cs[i + 1].close > cs[i + 1].open
                if ((sc > 0) == up) wins++
            }
        }
        assertTrue("bull pattern $bullHits", bullHits > 20)
        assertTrue("bear pattern $bearHits", bearHits > 20)
        println("v83 replay bull=$bullHits bear=$bearHits " +
            "pattern-only next-candle win=$wins/$takes")
    }

    @Test fun v83StrongBiquotePairPayout() {
        val v = com.example.data.V83Strong
        assertEquals("EURUSD", v.biquoteSymbol("EURUSD=X"))
        assertEquals("XAUUSD", v.biquoteSymbol("GC=F"))
        assertEquals("XAGUSD", v.biquoteSymbol("SI=F"))
        assertEquals(null, v.biquoteSymbol("^DJI"))
        // biquote OHLC parse (newest-first -> oldest-first)
        val bars = (0 until 40).joinToString(",") { i ->
            val m = 39 - i
            "{\"openTime\":\"2026-12-30T19:${"%02d".format(m)}:00Z\"," +
                "\"open\":100.0,\"high\":101.0,\"low\":99.0," +
                "\"close\":100.5}"
        }
        val cs = v.parseBiquoteOhlc("{\"bars\":[$bars]}")
        assertEquals(40, cs.size)
        assertTrue(cs.first().timestampSec < cs.last().timestampSec)
        // Pair setting + payout 80
        assertEquals(64, v.effectiveThreshold(62, QuotexAsset.GOLD))
        assertEquals(62, v.effectiveThreshold(62, QuotexAsset.EURUSD))
        assertEquals(80.0, v.effectiveMinPayout(70.0, QuotexAsset.EURUSD), 0.01)
        assertTrue(v.payoutNote(76.0)!!.contains("80%+ na hole nio na"))
        assertEquals(null, v.payoutNote(85.0))
        // biquote calendar parse -> news block
        val cal = v.parseBiquoteCalendar(
            "[{\"time\":\"2026-12-31T13:30:00Z\",\"currency\":\"USD\"," +
                "\"name\":\"Jobless Claims\",\"importance\":\"high\"}]")
        assertEquals(1, cal.size)
        assertTrue(cal[0].isHighImpact)
        val warn = com.example.data.NewsCalendar.blockingWarning(
            cal, QuotexAsset.EURUSD, cal[0].timeMs - 10 * 60_000L)
        assertTrue(warn != null && warn.contains("trade nio na"))
        // Journal expiry weight
        val journal = (0 until 6).map { i ->
            JournalEntry("j$i", "EUR/USD", "CALL", "1m", true, 62,
                1.1, 85.0, 100.0, if (i < 5) "WIN" else "LOSS",
                System.currentTimeMillis())
        }
        val adj = com.example.data.AiLearning.adjustment(
            journal, "EUR/USD", expiryLabel = "1m")
        assertTrue(adj.noteBangla!!.contains("1m expiry"))
    }

    @Test fun v83TwelveDataParse() {
        val v = com.example.data.V83Strong
        assertEquals("EUR/USD", v.twelveDataSymbol("EURUSD=X"))
        assertEquals("XAU/USD", v.twelveDataSymbol("GC=F"))
        assertEquals(null, v.twelveDataSymbol("^DJI"))
        val vals = (0 until 40).joinToString(",") { i ->
            val m = 39 - i
            "{\"datetime\":\"2026-12-30 19:${"%02d".format(m)}:00\"," +
                "\"open\":\"1.0600\",\"high\":\"1.0610\"," +
                "\"low\":\"1.0590\",\"close\":\"1.0605\"}"
        }
        val cs = v.parseTwelveData("{\"values\":[$vals],\"status\":\"ok\"}")
        assertEquals(40, cs.size)
        assertTrue(cs.first().timestampSec < cs.last().timestampSec)
        var threw = false
        try {
            v.parseTwelveData("{\"code\":401,\"status\":\"error\"}")
        } catch (e: IllegalStateException) { threw = true }
        assertTrue(threw)
    }

    @Test fun v85CapturePermissionPolicy() {
        val p = com.example.service.CapturePermissionPolicy
        // Ek-dui fail-e permission chharbe na, 3 bar-e chharbe
        assertTrue(!p.shouldRelease(1))
        assertTrue(!p.shouldRelease(2))
        assertTrue(p.shouldRelease(3))
        // Auto Allow: throttle + live-only hole chaibe na
        assertTrue(p.shouldAutoRequest(0L, 120_000L, false))
        assertTrue(!p.shouldAutoRequest(100_000L, 120_000L, false))
        assertTrue(!p.shouldAutoRequest(0L, 120_000L, true))
        // Frame taja rakha throttle
        assertTrue(p.shouldKeepFrame(0L, 1_000L))
        assertTrue(!p.shouldKeepFrame(900L, 1_000L))
    }
    @Test fun v86SignalLockPreCloseNextCandle() {
        val lock = com.example.data.SignalLock
        val tf = 60L
        val start = lock.candleStart(1798700040L, tf)
        // Current candle-e SELL lock
        var cur = lock.update(
            null, "EUR/USD", QuotexSignal.PUT, "A", -45, 64,
            start + 5, tf, true)!!
        assertEquals(start, cur.candleStartSec)
        // v8.6 bug: pre-close (T-4) BUY signal current lock-er
        // karone fele deya hoto — ekhon porer candle-er lock hobe
        cur = lock.update(
            cur, "EUR/USD", QuotexSignal.CALL, "A", 50, 65,
            start + 56, tf, true)!!
        assertEquals(QuotexSignal.CALL, cur.direction)
        assertEquals(start + 60, cur.candleStartSec)
        // Pre-close-e abar ulta signal ele lock flip hobe na
        cur = lock.update(
            cur, "EUR/USD", QuotexSignal.PUT, "A", -50, 65,
            start + 58, tf, true)!!
        assertEquals(QuotexSignal.CALL, cur.direction)
        assertEquals(start + 60, cur.candleStartSec)
        // Notun candle-e lock active, entry clear
        assertTrue(lock.activeLock(cur, "EUR/USD", start + 62, tf) != null)
        assertTrue(lock.entryText(cur, start + 57, tf)
            .contains("BUY ekhon nao"))
        // Pre-close WAIT hole current lock hariye jabe na,
        // porer candle-er lock-o banabe na
        val curOnly = lock.update(
            null, "EUR/USD", QuotexSignal.PUT, "A", -45, 64,
            start + 5, tf, true)
        val afterWait = lock.update(
            curOnly, "EUR/USD", QuotexSignal.WAIT, "C", 0, 50,
            start + 56, tf, true)
        assertEquals(start, afterWait!!.candleStartSec)
        assertEquals(QuotexSignal.PUT, afterWait.direction)
        // Lock chara pre-close signal porer candle-ei lock (ager moto)
        val pre = lock.update(
            null, "EUR/USD", QuotexSignal.PUT, "B", -40, 63,
            start + 55, tf, true)!!
        assertEquals(start + 60, pre.candleStartSec)
    }

    @Test fun v86ActualSourceLabel() {
        val sel = ServerAutoSelector
        // biquote/TwelveData data ele card-e sei naam-i, Yahoo na
        assertEquals("TwelveData Live", sel.serverLabelFor(
            QuotexAsset.EURUSD, null,
            "Server: TwelveData Live (external market, Quotex price na)"))
        assertEquals("biquote.io Live", sel.serverLabelFor(
            QuotexAsset.GOLD, null,
            "Server: biquote.io Live (external market, Quotex price na)"))
        assertEquals("Yahoo Finance Live", sel.serverLabelFor(
            QuotexAsset.EURUSD, null,
            "Server: Yahoo Finance Live (external market)"))
        assertEquals("Binance Live", sel.serverLabelFor(
            QuotexAsset.BTCUSD, ExchangeServer.BINANCE,
            "Server: Binance Live (ek server-ei scan, external market)"))
        // Actual jana na thakle generic honest label
        assertEquals("Biquote/Yahoo Live",
            sel.serverLabelFor(QuotexAsset.EURUSD, null, null))
        assertEquals("Yahoo Finance Live",
            sel.serverLabelFor(QuotexAsset.US30, null, ""))
        // Card server line-eo asol naam
        val line = ServerCycle.serverLine(
            QuotexAsset.EURUSD, ExchangeServer.KRAKEN, false,
            actualDataSource =
                "Server: TwelveData Live (external market)")
        assertTrue(line.contains("TwelveData"))
        assertFalse(line.contains("Yahoo"))
    }

    @Test fun v86RingTimerExpirySeconds() {
        // Gol icon ring timer expiry second diye (candleTf 1m na):
        // 5s/15s/30s/2m/3m-eo thik countdown
        assertEquals(5, QuotexExpiry.S5.seconds)
        assertEquals(15, QuotexExpiry.S15.seconds)
        assertEquals(30, QuotexExpiry.S30.seconds)
        assertEquals(60, QuotexExpiry.M1.seconds)
        assertEquals(120, QuotexExpiry.M2.seconds)
        assertEquals(180, QuotexExpiry.M3.seconds)
        assertEquals(300, QuotexExpiry.M5.seconds)
        // S30/M2/M3 candle data 1m theke asleo timer alada
        assertTrue(QuotexExpiry.S30.seconds !=
            QuotexExpiry.S30.candleTf.krakenMinutes * 60)
        assertTrue(QuotexExpiry.M3.seconds !=
            QuotexExpiry.M3.candleTf.krakenMinutes * 60)
    }

    @Test fun v86IconOffAllowGuideNa() {
        val p = com.example.service.CapturePermissionPolicy
        // Icon off (serviceStopping) hole auto Allow chaibe na,
        // throttle/live-only thik thakleo na
        assertTrue(!p.shouldAutoRequest(0L, 120_000L, false, true))
        assertTrue(p.shouldAutoRequest(0L, 120_000L, false, false))
        assertTrue(!p.shouldAutoRequest(0L, 120_000L, true, false))
    }

    // ---------- v8.8 auto Win/Loss ----------

    private fun pendingEntry(
        signal: String = "CALL",
        expiry: String = "1m",
        price: Double = 100.0,
        asset: String = "SOL/USD",
        otc: Boolean = true,
        ts: Long = 1_000_000L,
        result: String = "PENDING"
    ) = JournalEntry(
        id = "auto-$ts", assetLabel = asset, signalLabel = signal,
        expiryLabel = expiry, isOtc = otc, confidencePct = 63,
        price = price, payoutPct = 80.0, stake = 0.0,
        result = result, timestampMs = ts
    )

    @Test fun v88ExpiryParse() {
        assertEquals(5L, JournalAutoResult.expirySeconds("5s"))
        assertEquals(15L, JournalAutoResult.expirySeconds("15s"))
        assertEquals(30L, JournalAutoResult.expirySeconds("30s"))
        assertEquals(60L, JournalAutoResult.expirySeconds("1m"))
        assertEquals(120L, JournalAutoResult.expirySeconds("2m"))
        assertEquals(180L, JournalAutoResult.expirySeconds("3m"))
        assertEquals(300L, JournalAutoResult.expirySeconds("5m"))
        assertEquals(900L, JournalAutoResult.expirySeconds("15m"))
        assertEquals(1800L, JournalAutoResult.expirySeconds("30m"))
        assertEquals(2700L, JournalAutoResult.expirySeconds("45m"))
        assertEquals(3600L, JournalAutoResult.expirySeconds("1h"))
        assertNull(JournalAutoResult.expirySeconds(""))
        assertNull(JournalAutoResult.expirySeconds("abc"))
        assertNull(JournalAutoResult.expirySeconds("0m"))
    }

    @Test fun v88DueCheck() {
        val e = pendingEntry(expiry = "1m", ts = 1_000_000L)
        // Expiry sesh howar age due na, sesh holei due
        assertFalse(JournalAutoResult.isDue(e, 1_000_000L + 59_999L))
        assertTrue(JournalAutoResult.isDue(e, 1_000_000L + 60_000L))
        assertTrue(JournalAutoResult.isDue(e, 1_000_000L + 600_000L))
        // Mark hoye gele ar due na (manual overwrite hobe na)
        assertFalse(
            JournalAutoResult.isDue(
                e.copy(result = "WIN"), 1_000_000L + 600_000L
            )
        )
        // 5s expiry taratari due
        val fast = pendingEntry(expiry = "5s", ts = 0L)
        assertFalse(JournalAutoResult.isDue(fast, 4_999L))
        assertTrue(JournalAutoResult.isDue(fast, 5_000L))
    }

    @Test fun v88CallPutWinLoss() {
        val call = pendingEntry(signal = "CALL", price = 100.0)
        assertEquals("WIN", JournalAutoResult.decide(call, 101.0))
        assertEquals("LOSS", JournalAutoResult.decide(call, 99.0))
        val put = pendingEntry(signal = "PUT", price = 100.0)
        assertEquals("WIN", JournalAutoResult.decide(put, 99.0))
        assertEquals("LOSS", JournalAutoResult.decide(put, 101.0))
        // BUY/SELL label-o cholbe
        assertEquals(
            "WIN",
            JournalAutoResult.decide(
                pendingEntry(signal = "BUY", price = 100.0), 101.0
            )
        )
        assertEquals(
            "WIN",
            JournalAutoResult.decide(
                pendingEntry(signal = "SELL", price = 100.0), 99.0
            )
        )
    }

    @Test fun v88EqualZeroPendingThake() {
        // Soman price = PENDING (fake mark na)
        assertNull(
            JournalAutoResult.decide(
                pendingEntry(price = 100.0), 100.0
            )
        )
        // Entry price 0 / exit price 0 = PENDING
        assertNull(
            JournalAutoResult.decide(pendingEntry(price = 0.0), 101.0)
        )
        assertNull(
            JournalAutoResult.decide(pendingEntry(price = 100.0), 0.0)
        )
        // Ajana direction = PENDING
        assertNull(
            JournalAutoResult.decide(
                pendingEntry(signal = "WAIT", price = 100.0), 101.0
            )
        )
        // applyResult-o null dibe, entry bodlabe na
        assertNull(
            JournalAutoResult.applyResult(
                pendingEntry(price = 100.0), 100.0
            )
        )
    }

    @Test fun v88AssetLabelMatch() {
        assertEquals(
            QuotexAsset.SOLUSD,
            JournalAutoResult.assetForLabel("SOL/USD")
        )
        assertEquals(
            QuotexAsset.SOLUSD,
            JournalAutoResult.assetForLabel("SOL/USD OTC")
        )
        assertEquals(
            QuotexAsset.EURUSD,
            JournalAutoResult.assetForLabel("EUR/USD (OTC)")
        )
        assertEquals(
            QuotexAsset.GOLD,
            JournalAutoResult.assetForLabel("Gold (XAU/USD)")
        )
        assertEquals(
            QuotexAsset.GOLD,
            JournalAutoResult.assetForLabel("XAU/USD OTC")
        )
        assertNull(JournalAutoResult.assetForLabel("Ajana Pair"))
        assertNull(JournalAutoResult.assetForLabel(""))
    }

    @Test fun v88AutoMarkShowLine() {
        val marked = JournalAutoResult.applyResult(
            pendingEntry(
                signal = "CALL", price = 123.45,
                asset = "SOL/USD", otc = true
            ),
            124.10
        )!!
        assertEquals("WIN", marked.result)
        assertTrue(marked.autoResult)
        assertEquals(124.10, marked.exitPrice, 0.0001)
        val line = JournalAutoResult.resultLine(marked)!!
        assertTrue(line.startsWith("✅ Auto Win"))
        assertTrue(line.contains("123.45"))
        assertTrue(line.contains("124.10"))
        // OTC honest note
        assertTrue(
            JournalAutoResult.otcNote(marked)
                .contains("OTC price alada hote pare")
        )
        assertTrue(marked.resultNote.contains("OTC"))
        // Floating card chhoto line
        assertEquals(
            "Sesh: ✅ Win SOL/USD",
            JournalAutoResult.cardLine(marked)
        )
        // Loss line
        val lost = JournalAutoResult.applyResult(
            pendingEntry(signal = "PUT", price = 100.0, otc = false),
            101.0
        )!!
        assertTrue(
            JournalAutoResult.resultLine(lost)!!
                .startsWith("❌ Auto Loss")
        )
        assertEquals("", JournalAutoResult.otcNote(lost))
        // Pending / manual entry-te auto line nai
        assertNull(JournalAutoResult.resultLine(pendingEntry()))
        assertNull(JournalAutoResult.cardLine(pendingEntry()))
        assertNull(JournalAutoResult.cardLine(null))
    }

    @Test fun v88ManualCorrection() {
        val marked = JournalAutoResult.applyResult(
            pendingEntry(signal = "CALL", price = 100.0), 101.0
        )!!
        // Vul hole manual-e ulta mark: auto line chole jabe
        val fixed = JournalAutoResult.manualMark(marked, "LOSS")
        assertEquals("LOSS", fixed.result)
        assertFalse(fixed.autoResult)
        assertNull(JournalAutoResult.resultLine(fixed))
        assertEquals(101.0, fixed.exitPrice, 0.0001)
        // Sesh auto entry bachai
        val older = marked.copy(id = "a", timestampMs = 100L)
        val newer = marked.copy(id = "b", timestampMs = 200L)
        assertEquals(
            "b",
            JournalAutoResult.lastAutoEntry(
                listOf(older, pendingEntry(), newer, fixed)
            )?.id
        )
    }

    // ---------- v8.9 GOLDX Tools ----------
    private fun v89Entry(
        result: String, ts: Long, stake: Double = 10.0,
        payout: Double = 80.0
    ) = JournalEntry(
        id = "v89-$result-$ts-$stake", assetLabel = "EUR/USD",
        signalLabel = "CALL", expiryLabel = "1m", isOtc = true,
        confidencePct = 62, price = 1.1, payoutPct = payout,
        stake = stake, result = result, timestampMs = ts
    )

    @Test fun v89MoneyManagementStake() {
        val now = System.currentTimeMillis()
        // Balance 100, risk 1% = base stake $1, streak nai
        val flat = V89.moneyPlan(100.0, 1.0, emptyList(), 10, true, now)
        assertEquals(1.0, flat.baseStake, 0.0001)
        assertEquals(1.0, flat.suggestedStake, 0.0001)
        assertTrue(flat.canTrade)
        // 2% risk, balance 500 = $10
        assertEquals(
            10.0,
            V89.moneyPlan(500.0, 2.0, emptyList(), 10, true, now)
                .suggestedStake, 0.0001
        )
        // Porpor 2 loss: anti-martingale stake kome (x0.75^2)
        val losses = listOf(
            v89Entry("LOSS", now), v89Entry("LOSS", now - 60_000)
        )
        val afterLoss = V89.moneyPlan(100.0, 1.0, losses, 10, true, now)
        assertEquals(-2, afterLoss.streak)
        assertEquals(0.5625, afterLoss.suggestedStake, 0.0001)
        assertTrue(afterLoss.noteBangla.contains("martingale"))
        // Anti OFF: flat stake-i thakbe
        assertEquals(
            1.0,
            V89.moneyPlan(100.0, 1.0, losses, 10, false, now)
                .suggestedStake, 0.0001
        )
        // Win streak-e bare kintu cap (base 2x / balance 5%) par na
        val wins = (0..4).map { v89Entry("WIN", now - it * 60_000L) }
        val afterWin = V89.moneyPlan(100.0, 4.0, wins, 10, true, now)
        assertEquals(5, afterWin.streak)
        // base 4, cap min(8, 5)=5
        assertEquals(5.0, afterWin.suggestedStake, 0.0001)
        // v9.0: PENDING diye max sesh na — auto journal pending
        // 10 ta thakleo canTrade true, tradesToday 0
        val manyPending = (0..9).map {
            v89Entry("PENDING", now - it * 60_000L)
        }
        val pendingPlan =
            V89.moneyPlan(100.0, 1.0, manyPending, 10, true, now)
        assertEquals(0, pendingPlan.tradesToday)
        assertTrue(pendingPlan.canTrade)
        // Max settled trade/day sesh hole canTrade false
        val many = (0..9).map {
            v89Entry("WIN", now - it * 60_000L)
        }
        val maxed = V89.moneyPlan(100.0, 1.0, many, 10, true, now)
        assertEquals(10, maxed.tradesToday)
        assertFalse(maxed.canTrade)
        // Balance 0 / risk 0 = stake 0, fake na
        assertEquals(
            0.0,
            V89.moneyPlan(0.0, 1.0, emptyList(), 10, true, now)
                .suggestedStake, 0.0001
        )
    }

    @Test fun v89RiskRewardCalc() {
        // 80% payout: break-even 55.6%, R:R 1:0.80
        assertEquals(55.5556, V89.requiredWinPct(80.0), 0.001)
        assertEquals(0.80, V89.binaryRrReward(80.0), 0.0001)
        assertEquals(100.0, V89.requiredWinPct(0.0), 0.0001)
        // EV: 60% win, 80% payout = +0.08/unit; 50% = -0.10
        assertEquals(0.08, V89.expectedValuePerUnit(60.0, 80.0), 0.0001)
        assertEquals(-0.10, V89.expectedValuePerUnit(50.0, 80.0), 0.0001)
        // Classic BUY plan 1:1/1:2/1:3
        val buy = V89.rrPlan(100.0, true, 2.0)!!
        assertEquals(98.0, buy.stopLoss, 0.0001)
        assertEquals(102.0, buy.tp1, 0.0001)
        assertEquals(104.0, buy.tp2, 0.0001)
        assertEquals(106.0, buy.tp3, 0.0001)
        // SELL ulta
        val sell = V89.rrPlan(100.0, false, 2.0)!!
        assertEquals(102.0, sell.stopLoss, 0.0001)
        assertEquals(94.0, sell.tp3, 0.0001)
        // Vul input = null, fake plan na
        assertNull(V89.rrPlan(0.0, true, 2.0))
        assertNull(V89.rrPlan(100.0, true, 0.0))
    }

    @Test fun v89SessionProfitTrailingLossLock() {
        val now = System.currentTimeMillis()
        fun session(
            entries: List<JournalEntry>,
            target: Double = 0.0, lossAmt: Double = 0.0,
            lossCount: Int = 0, trailing: Boolean = true,
            giveback: Double = 30.0, max: Int = 0,
            resetAt: Long = 0L
        ) = V89.sessionState(
            entries = entries, profitTarget = target,
            profitTargetEnabled = true, lossLimitAmount = lossAmt,
            lossLimitCount = lossCount, lossLockEnabled = true,
            trailingEnabled = trailing, givebackPct = giveback,
            maxTradesPerDay = max, resetAtMs = resetAt, nowMs = now
        )
        // 2 win ($10 stake, 80% payout = +$16) target $15 par = lock
        val wins = listOf(
            v89Entry("WIN", now - 120_000),
            v89Entry("WIN", now - 60_000)
        )
        val targetHit = session(wins, target = 15.0)
        assertTrue(targetHit.locked)
        assertTrue(targetHit.reasonBangla!!.contains("Profit Target"))
        assertEquals(16.0, targetHit.netToday, 0.0001)
        assertTrue(targetHit.usingAmounts)
        // v9.0: 2 Win + 1 Loss (3 settled) trailing lock NA —
        // minimum 4 settled shorto. Peak/giveback hisab thik.
        val earlyTrail = session(wins + v89Entry("LOSS", now))
        assertFalse(earlyTrail.locked)
        assertEquals(16.0, earlyTrail.peakNet, 0.0001)
        assertEquals(10.0, earlyTrail.giveback, 0.0001)
        // 3 Win (peak +24) + 1 Loss = 4 settled, giveback 10
        // >= 24*30%=7.2 ar peak >= 2x stake ($20) = lock
        val trail = session(
            wins + v89Entry("WIN", now - 30_000) +
                v89Entry("LOSS", now)
        )
        assertTrue(trail.locked)
        assertTrue(trail.reasonBangla!!.contains("Trailing Profit"))
        assertTrue(trail.reasonBangla!!.contains("Session Reset"))
        // v9.2 card note ek line chhoto, reset lekha card-e na
        assertEquals("🔒 Lock (trailing)", trail.shortReasonBangla)
        assertEquals(24.0, trail.peakNet, 0.0001)
        // Trailing OFF + target nai = lock na
        assertFalse(
            session(
                wins + v89Entry("WIN", now - 30_000) +
                    v89Entry("LOSS", now),
                trailing = false
            ).locked
        )
        // Loss SL amount: net -20, limit 15 = lock
        val losses = listOf(
            v89Entry("LOSS", now - 60_000), v89Entry("LOSS", now)
        )
        val slHit = session(losses, lossAmt = 15.0)
        assertTrue(slHit.locked)
        assertTrue(slHit.reasonBangla!!.contains("Daily Loss SL"))
        // Loss count limit
        assertTrue(session(losses, lossCount = 2).locked)
        // Max trade lock
        assertTrue(session(wins, max = 2).locked)
        // Manual reset: reset-er ager entry hisabe nai
        val reset = session(
            wins, target = 15.0, resetAt = now - 30_000
        )
        assertFalse(reset.locked)
        assertEquals(0, reset.tradesToday)
        // Stake 0 hole unit hisab, amount target lock na
        val unitWins = listOf(
            v89Entry("WIN", now - 60_000, stake = 0.0),
            v89Entry("WIN", now, stake = 0.0)
        )
        val unit = session(unitWins, target = 1.0)
        assertFalse(unit.usingAmounts)
        assertEquals(1.6, unit.netToday, 0.0001)
        assertFalse(unit.locked)
        // Goto kal-er entry aajker hisabe na
        val yesterday = listOf(
            v89Entry("WIN", now - 25L * 3600 * 1000),
            v89Entry("WIN", now - 26L * 3600 * 1000)
        )
        assertFalse(session(yesterday, target = 15.0).locked)
    }

    @Test fun v89TrailingStopNote() {
        // BUY entry 100, peak 101, ekhon 100.85: ulta 0.15%
        // >= limit 0.10% = exit suggestion
        val exit = V89.trailingNote(true, 100.0, 101.0, 100.85, 0.10)!!
        assertTrue(exit.exitSuggested)
        assertTrue(exit.textBangla.contains("Auto exit hobe na"))
        // Ulta kom hole dhore rakho
        val hold = V89.trailingNote(true, 100.0, 101.0, 100.95, 0.10)!!
        assertFalse(hold.exitSuggested)
        // SELL mirror
        val sellExit = V89.trailingNote(false, 100.0, 99.0, 99.15, 0.10)!!
        assertTrue(sellExit.exitSuggested)
        // Favorable na hole suggestion na
        val none = V89.trailingNote(true, 100.0, 99.9, 99.5, 0.10)!!
        assertFalse(none.exitSuggested)
        // Vul price = null
        assertNull(V89.trailingNote(true, 0.0, 101.0, 100.0, 0.10))
    }

    @Test fun v89SignalCopyCodeParse() {
        val text = V89.signalText(
            assetLabel = "SOL/USD", direction = "BUY",
            expiryLabel = "1m", isOtc = true, surePct = 62,
            score = 40, stake = 2.0, payoutPct = 80.0,
            timeMs = System.currentTimeMillis()
        )
        assertTrue(text.contains("SOL/USD OTC"))
        assertTrue(text.contains("win guarantee na"))
        assertTrue(text.contains("nije chap"))
        val parsed = V89.parseSignal(text)!!
        assertEquals("SOL/USD", parsed.assetLabel)
        assertEquals("BUY", parsed.direction)
        assertEquals("1m", parsed.expiryLabel)
        assertEquals(62, parsed.surePct)
        assertEquals(40, parsed.score)
        assertTrue(parsed.isOtc)
        assertEquals(QuotexAsset.SOLUSD, V89.assetForLabel(parsed.assetLabel))
        assertEquals(QuotexExpiry.M1, V89.expiryForLabel(parsed.expiryLabel))
        // Loose text-o pora jay
        val loose = V89.parseSignal("EUR/USD SELL 5m Sure 60% OTC")!!
        assertEquals("EUR/USD", loose.assetLabel)
        assertEquals("SELL", loose.direction)
        assertEquals("5m", loose.expiryLabel)
        assertEquals(60, loose.surePct)
        // Gold code (space wala label)
        val gold = V89.parseSignal(
            V89.signalCode("Gold (XAU/USD)", "SELL", "3m", true, 63, -45)
        )!!
        assertEquals(QuotexAsset.GOLD, V89.assetForLabel(gold.assetLabel))
        assertEquals(QuotexExpiry.M3, V89.expiryForLabel(gold.expiryLabel))
        // Ajana text = null, fake setting na
        assertNull(V89.parseSignal("hello world"))
        assertNull(V89.parseSignal(""))
    }

    @Test fun v89SettingsCodeSyncParse() {
        val code = V89.settingsCode(
            assetLabel = "EUR/USD", expiryLabel = "3m", isOtc = true,
            threshold = 63, riskPct = 1.5, balance = 250.0,
            maxTradesPerDay = 8
        )
        val parsed = V89.parseSettingsCode("amar code: $code")!!
        assertEquals("EUR/USD", parsed.assetLabel)
        assertEquals("3m", parsed.expiryLabel)
        assertTrue(parsed.isOtc)
        assertEquals(63, parsed.threshold)
        assertEquals(1.5, parsed.riskPct, 0.0001)
        assertEquals(250.0, parsed.balance, 0.0001)
        assertEquals(8, parsed.maxTradesPerDay)
        assertNull(V89.parseSettingsCode("GURU1|pair=EUR/USD"))
        // Sync status honest local note
        val line = V89.syncStatusLine(
            System.currentTimeMillis() - 30_000, "EUR/USD", "BUY", 2
        )
        assertTrue(line.contains("server lagbe"))
        assertTrue(
            V89.syncStatusLine(0L, null, null, 0)
                .contains("ekhono signal nai")
        )
    }

    @Test fun v89RobotCheckHonest() {
        val now = System.currentTimeMillis()
        val ok = V89.robotCheck(
            serverOnline = 20, serverTotal = 27, pendingCount = 1,
            stalePendingCount = 0, overlayPermission = true,
            notificationPermission = true,
            lastScanMs = now - 30_000, nowMs = now
        )
        assertEquals(6, ok.size)
        assertTrue(ok.all { it.ok })
        // v9.0: service na cholle status note clear
        val noService = V89.robotCheck(
            serverOnline = 20, serverTotal = 27, pendingCount = 0,
            stalePendingCount = 0, overlayPermission = true,
            notificationPermission = true,
            lastScanMs = now - 30_000, overlayRunning = false,
            nowMs = now
        )
        assertTrue(
            noService.any {
                !it.ok && it.textBangla.contains("cholche NA")
            }
        )
        val bad = V89.robotCheck(
            serverOnline = 0, serverTotal = 27, pendingCount = 3,
            stalePendingCount = 2, overlayPermission = false,
            notificationPermission = false, lastScanMs = 0L,
            overlayRunning = false, nowMs = now
        )
        assertTrue(bad.none { it.ok })
        assertTrue(bad.any { it.textBangla.contains("internet") })
        assertTrue(bad.any { it.textBangla.contains("fake mark na") })
        // Auto Pilot wait: 1m candle, close-er 5s age scan
        // nowSec=100, into=40, toClose=20, wait=15
        assertEquals(15L, V89.autoPilotWaitSec(100L, 60L))
        // Close-er 3s age thakle porer candle (3+60-5=58)
        assertEquals(58L, V89.autoPilotWaitSec(117L, 60L))
    }

    // ---------- v9.0 Robot fix ----------
    @Test fun v90SessionPendingDiyeLockNa() {
        val now = System.currentTimeMillis()
        fun session(
            entries: List<JournalEntry>, max: Int = 10,
            trailing: Boolean = true
        ) = V89.sessionState(
            entries = entries, profitTarget = 0.0,
            profitTargetEnabled = true, lossLimitAmount = 0.0,
            lossLimitCount = 0, lossLockEnabled = true,
            trailingEnabled = trailing, givebackPct = 30.0,
            maxTradesPerDay = max, nowMs = now
        )
        // 10 PENDING (auto journal) = lock na, settled 0
        val pending = (0..9).map {
            v89Entry("PENDING", now - it * 60_000L, stake = 0.0)
        }
        val p = session(pending)
        assertFalse(p.locked)
        assertEquals(0, p.tradesToday)
        assertEquals(10, p.pendingToday)
        // 9 settled + 5 pending, max 10 = lock na
        val mixed = (0..8).map {
            v89Entry("WIN", now - it * 60_000L, stake = 0.0)
        } + (0..4).map {
            v89Entry("PENDING", now - it * 30_000L, stake = 0.0)
        }
        assertFalse(session(mixed).locked)
        // 10 settled = max lock, karon+reset short line-eo ache
        val settled10 = (0..9).map {
            v89Entry("WIN", now - it * 60_000L, stake = 0.0)
        }
        val locked = session(settled10)
        assertTrue(locked.locked)
        assertEquals(10, locked.tradesToday)
        assertTrue(locked.reasonBangla!!.contains("Max Trade"))
        assertTrue(locked.reasonBangla!!.contains("pending gonona na"))
        // v9.2 card-e sudhu ek line "🔒 Lock (10/10)",
        // reset upay app-er full reason-e thakbe
        assertEquals("🔒 Lock (10/10)", locked.shortReasonBangla)
        assertTrue(locked.reasonBangla!!.contains("Session Reset"))
        assertTrue(
            locked.reasonBangla!!.contains("auto scan cholche")
        )
        // 1 Win + 1 Loss unit hisab: trailing default ON thakleo
        // lock na (age ekhanei robot atke jeto)
        val oneOne = listOf(
            v89Entry("WIN", now - 60_000, stake = 0.0),
            v89Entry("LOSS", now, stake = 0.0)
        )
        assertFalse(session(oneOne).locked)
        // 4 settled kintu peak chhoto (<2 unit): W L W L,
        // peak 0.8 unit = lock na
        val smallPeak = listOf(
            v89Entry("WIN", now - 240_000, stake = 0.0),
            v89Entry("LOSS", now - 180_000, stake = 0.0),
            v89Entry("WIN", now - 120_000, stake = 0.0),
            v89Entry("LOSS", now - 60_000, stake = 0.0)
        )
        assertFalse(session(smallPeak).locked)
        // 3 Win + 1 Loss unit: peak 2.4, giveback 1.0 >=
        // 2.4*30%=0.72, 4 settled = trailing lock hobe
        val realTrail = listOf(
            v89Entry("WIN", now - 240_000, stake = 0.0),
            v89Entry("WIN", now - 180_000, stake = 0.0),
            v89Entry("WIN", now - 120_000, stake = 0.0),
            v89Entry("LOSS", now - 60_000, stake = 0.0)
        )
        val rt = session(realTrail)
        assertTrue(rt.locked)
        assertTrue(rt.reasonBangla!!.contains("Trailing"))
        // v9.2 robot sorano: auto scan default sobsomoy ON,
        // trailing default OFF ager motoi
        val defaults = com.example.data.OverlaySettings()
        assertTrue(defaults.autoPilotEnabled)
        assertTrue(defaults.autoScan)
        assertFalse(defaults.profitLockEnabled)
        assertFalse(defaults.trailingStopEnabled)
        // Sure cap 65 ager motoi (confidence cap check)
        assertTrue(defaults.highSureThreshold in 50..100)
    }

    // ---------- v9.2 robot sorano ----------
    @Test fun v92LockNoteChhotoAutoScanCholbe() {
        val now = System.currentTimeMillis()
        fun session(
            entries: List<JournalEntry>, max: Int = 10,
            lossCount: Int = 0
        ) = V89.sessionState(
            entries = entries, profitTarget = 0.0,
            profitTargetEnabled = true, lossLimitAmount = 0.0,
            lossLimitCount = lossCount, lossLockEnabled = true,
            trailingEnabled = false, givebackPct = 30.0,
            maxTradesPerDay = max, nowMs = now
        )
        // 17 settled, max 10: card note hubuhu ek line chhoto
        val settled17 = (0..16).map {
            v89Entry("WIN", now - it * 60_000L, stake = 0.0)
        }
        val maxLock = session(settled17)
        assertTrue(maxLock.locked)
        assertEquals("🔒 Lock (17/10)", maxLock.shortReasonBangla)
        // Full reason app-e: auto scan cholche + reset upay,
        // "auto scan bondho" / "trade bondho" kothao nai
        assertTrue(maxLock.reasonBangla!!.contains("auto scan cholche"))
        assertTrue(maxLock.reasonBangla!!.contains("Session Reset"))
        assertFalse(maxLock.reasonBangla!!.contains("bondho"))
        assertFalse(maxLock.shortReasonBangla!!.contains("\n"))
        // Loss count lock-o chhoto note
        val losses3 = (0..2).map {
            v89Entry("LOSS", now - it * 60_000L, stake = 0.0)
        }
        val lossLock = session(losses3, max = 100, lossCount = 3)
        assertTrue(lossLock.locked)
        assertEquals("🔒 Lock (3/3)", lossLock.shortReasonBangla)
        // Money plan note-eo max sesh hole bondho kotha nai
        val plan = V89.moneyPlan(
            balance = 100.0, riskPct = 1.0, entries = settled17,
            maxTradesPerDay = 10, antiMartingale = true, nowMs = now
        )
        assertTrue(plan.noteBangla.contains("auto scan cholbe"))
        assertFalse(plan.noteBangla.contains("trade bondho"))
    }

    // ---------- v9.1 free data ----------
    @Test fun v91TwelveDataSymbolsAndVolume() {
        val v = com.example.data.V83Strong
        assertEquals("AAPL", v.twelveDataSymbol("AAPL"))
        assertEquals("BTC/USD", v.twelveDataSymbol("BTC-USD"))
        assertEquals(null, v.twelveDataSymbol("^DJI"))
        assertEquals(null, v.twelveDataSymbol("^GSPC"))
        val vals = (0 until 40).joinToString(",") { i ->
            val m = 39 - i
            "{\"datetime\":\"2026-12-31 10:${"%02d".format(m)}:00\"," +
                "\"open\":\"200.0\",\"high\":\"201.0\"," +
                "\"low\":\"199.0\",\"close\":\"200.5\"," +
                "\"volume\":\"12345\"}"
        }
        val cs = v.parseTwelveData("{\"values\":[$vals],\"status\":\"ok\"}")
        assertEquals(40, cs.size)
        assertEquals(12345.0, cs.last().volume, 0.001)
        var msg = ""
        try { v.parseTwelveData("{\"code\":429,\"status\":\"error\"}") }
        catch (e: IllegalStateException) { msg = e.message ?: "" }
        assertTrue(msg.contains("429"))
        assertEquals(QuotexCategory.STOCKS, QuotexAsset.AAPL.category)
        assertTrue(com.example.data.V83Strong
            .pairSetting(QuotexAsset.AAPL).thresholdAdj == 2)
    }

    @Test fun v91RateGuardCacheStatus() {
        val g = com.example.data.RateGuard(7, 750)
        val t0 = 1798710000000L
        repeat(7) { assertTrue(g.tryAcquire(t0 + it * 1000L)) }
        assertFalse(g.tryAcquire(t0 + 8000L)) // minute cap
        assertTrue(g.tryAcquire(t0 + 61000L)) // porer minute
        assertEquals(8, g.usedTodayAt(t0 + 61000L))
        g.recordRateLimited(t0 + 62000L)
        assertFalse(g.tryAcquire(t0 + 63000L)) // cooldown
        assertTrue(g.tryAcquire(t0 + 62000L + 61000L))
        val daily = com.example.data.RateGuard(100, 3)
        repeat(3) { assertTrue(daily.tryAcquire(t0 + it * 61000L)) }
        assertFalse(daily.tryAcquire(t0 + 4 * 61000L)) // day cap
        assertTrue(daily.tryAcquire(t0 + 86400000L)) // porer din
        val line = com.example.data.TwelveDataGuard
            .statusLine(true, System.currentTimeMillis())
        assertTrue(line.contains("key ache"))
        assertTrue(line.contains("/800"))
        assertTrue(com.example.data.TwelveDataGuard
            .statusLine(false, System.currentTimeMillis())
            .contains("key nai"))
        assertEquals(20000L, com.example.data.TwelveDataGuard
            .cacheTtlMs(Timeframe.M1))
    }

    @Test fun v91AlphaFinnhubFrankGeckoParse() {
        val av = com.example.data.AlphaVantage
        assertEquals("EUR/USD", av.symbol("EURUSD=X"))
        assertEquals("AAPL", av.symbol("AAPL"))
        assertEquals(null, av.symbol("GC=F"))
        val rows = (0 until 40).joinToString(",") { i ->
            val m = 39 - i
            "\"2026-12-31 10:${"%02d".format(m)}:00\": {" +
                "\"1. open\": \"1.0600\", \"2. high\": \"1.0610\", " +
                "\"3. low\": \"1.0590\", \"4. close\": \"1.0605\"}"
        }
        val cs = av.parse("{\"Time Series FX (1min)\": {$rows}}")
        assertEquals(40, cs.size)
        var threw = false
        try { av.parse("{\"Note\": \"rate limit\"}") }
        catch (e: IllegalStateException) { threw = true }
        assertTrue(threw)
        val fd = com.example.data.FreeDataCheck
        assertEquals(250.5, fd.parseFinnhubQuote(
            "{\"c\":250.5,\"h\":255.0}")!!, 0.001)
        val news = fd.parseFinnhubNews(
            "[{\"headline\":\"Stocks rally to record\"}," +
                "{\"headline\":\"Market fall continues\"}]")
        assertEquals(2, news.size)
        assertEquals(0, fd.newsSentiment(news))
        assertEquals(1.0597, fd.parseFrankfurter(
            "{\"base\":\"EUR\",\"rates\":{\"USD\":1.0597}}",
            "USD")!!, 0.0001)
        assertEquals(50816.0, fd.parseCoinGeckoPrice(
            "{\"bitcoin\":{\"usd\":50816}}", "bitcoin")!!, 0.001)
    }

    @Test fun v91BinanceKrakenParsers() {
        val b = com.example.data.BinanceKrakenPublic
        val book = b.parseBookTicker(
            "{\"symbol\":\"BTCUSDT\",\"bidPrice\":\"100.0\"," +
                "\"bidQty\":\"3.0\",\"askPrice\":\"100.1\"," +
                "\"askQty\":\"1.0\"}")!!
        assertEquals(100.0, book.bid, 0.001)
        val agg = b.parseAggTradeBuyPct(
            "[{\"q\":\"2.0\",\"m\":false},{\"q\":\"1.0\",\"m\":true}]")!!
        assertTrue(agg > 66.0 && agg < 67.0)
        assertEquals(100.05, b.parseAvgPrice(
            "{\"mins\":5,\"price\":\"100.05\"}")!!, 0.001)
        assertEquals("TRADING", b.parseExchangeInfoStatus(
            "{\"symbols\":[{\"status\":\"TRADING\"}]}"))
        assertEquals(1.8, b.parseLongShortRatio(
            "[{\"longShortRatio\":\"1.5\"},{\"longShortRatio\":\"1.8\"}]")!!,
            0.001)
        assertEquals(0.7, b.parseTakerRatio(
            "[{\"buySellRatio\":\"0.7\"}]")!!, 0.001)
        val depth = b.parseKrakenDepthImbalance(
            "{\"result\":{\"XXBTZUSD\":{\"asks\":[[\"101\",\"1.0\",1]]," +
                "\"bids\":[[\"100\",\"3.0\",1]]}}}")!!
        assertEquals(50.0, depth, 0.001)
        val kflow = b.parseKrakenTradeBuyPct(
            "{\"result\":{\"XXBTZUSD\":[[\"100\",\"3.0\",1.0,\"b\",\"l\"]," +
                "[\"100\",\"1.0\",2.0,\"s\",\"l\"]]}}")!!
        assertEquals(75.0, kflow, 0.001)
        val spread = b.parseKrakenSpreadPct(
            "{\"result\":{\"XXBTZUSD\":[[1,\"100.0\",\"100.1\"]]}}")!!
        assertEquals(0.1, spread, 0.001)
        assertEquals("online", b.parseKrakenPairStatus(
            "{\"result\":{\"XXBTZUSD\":{\"status\":\"online\"}}}"))
    }

    @Test fun v91PublicPackCombineCapSymmetric() {
        val b = com.example.data.BinanceKrakenPublic
        val book = com.example.data.BinanceKrakenPublic.BookTicker(
            100.0, 9.0, 100.1, 1.0)
        val bull = b.combine(book, 90.0, 99.0, 0.5, 1.8,
            80.0, 90.0, 0.01, "TRADING", "online")
        assertTrue(bull.adjustment in 1..3)
        assertEquals(8, bull.reasons.size)
        val bearBook = com.example.data.BinanceKrakenPublic.BookTicker(
            100.0, 1.0, 100.1, 9.0)
        val bear = b.combine(bearBook, 10.0, 101.0, 1.8, 0.4,
            -80.0, 10.0, 0.01, "TRADING", "online")
        assertTrue(bear.adjustment in -3..-1)
        val none = b.combine(null, null, null, null, null,
            null, null, null, null, null)
        assertEquals(0, none.adjustment)
        assertTrue(none.reasons.all { it.bias == 0 })
        assertTrue(none.lines[0].contains("auto-trade na"))
    }

    @Test fun v94FlipLogVerdictAndDedupe() {
        val f = com.example.data.FlipLog
        fun e(dir: String, ts: Long) = com.example.data.FlipEntry(
            "EUR/USD OTC", "TwelveData", dir, 42, 63, "1m", ts)
        val cycled = listOf(e("BUY", 0), e("CENTER", 60_000),
            e("SELL", 120_000), e("BUY", 180_000))
        assertTrue(f.verdict(cycled).startsWith("CYCLED"))
        val stuck = listOf(e("SELL", 0), e("SELL", 60_000),
            e("SELL", 120_000))
        assertTrue(f.verdict(stuck).startsWith("STUCK"))
        assertTrue(f.verdict(cycled.take(2)).contains("porjapto"))
        // ek candle-e duplicate na, porer candle-e hobe
        val stored = listOf(e("BUY", 100_000))
        assertTrue(!f.shouldRecord(stored, "EUR/USD OTC",
            "TwelveData", 130_000, 60_000))
        assertTrue(f.shouldRecord(stored, "EUR/USD OTC",
            "TwelveData", 161_000, 60_000))
        // pair bodle gele notun entry
        assertTrue(f.shouldRecord(stored, "GBP/USD OTC",
            "TwelveData", 110_000, 60_000))
        val summary = f.summaryText(cycled.reversed())
        assertTrue(summary.contains("CYCLED"))
        assertTrue(summary.contains("BUY Score 42 Sure 63%"))
        assertTrue(summary.contains("win guarantee na"))
    }

    @Test fun v96KaronCounterDemoWarning() {
        val v = com.example.data.V96
        // Gold screenshot case: SELL -48 Sure 65 Strong na
        assertEquals("Nio na — Confirmation mile ni", v.shortReason(
            "Strong Signal Mode: confirmation 2/4 — mile ni, ekhon nio na.",
            com.example.data.QuotexSignal.PUT, 65, 62, -48, 85.0))
        assertEquals("Nio na — CENTER", v.shortReason(
            null, com.example.data.QuotexSignal.WAIT, 52, 62, 3, 85.0))
        assertEquals("Nio na — Sure kom", v.shortReason(
            "Sure 58% threshold 62%-er niche", 
            com.example.data.QuotexSignal.CALL, 58, 62, 30, 85.0))
        assertEquals("Nio na — Payout kom", v.shortReason(
            null, com.example.data.QuotexSignal.CALL, 63, 62, 40, 20.0))
        // Demo Practice: demo-te nao, hard blocker-e na, CENTER-e na
        assertTrue(v.practiceTake(com.example.data.QuotexSignal.PUT,
            65, -48, "confirmation mile ni", 85.0))
        assertTrue(!v.practiceTake(com.example.data.QuotexSignal.PUT,
            65, -48, "pair pause cholche", 85.0))
        assertTrue(!v.practiceTake(com.example.data.QuotexSignal.WAIT,
            65, 0, null, 85.0))
        assertTrue(!v.practiceTake(com.example.data.QuotexSignal.CALL,
            52, 12, null, 85.0))
        // Counter: ek candle ekbar, porer candle abar, notun din reset
        var st = com.example.data.V96.NaoState(0, 0, "")
        st = v.recordNao(st, 100, "Gold|1"); assertEquals(1, st.count)
        st = v.recordNao(st, 100, "Gold|1"); assertEquals(1, st.count)
        st = v.recordNao(st, 100, "Gold|2"); assertEquals(2, st.count)
        assertEquals(0, v.todayCount(st, 101))
        st = v.recordNao(st, 101, "Gold|3"); assertEquals(1, st.count)
        // Pair warning: aaj 3 loss > win holei
        fun je(result: String, ts: Long) = com.example.data.JournalEntry(
            "id$ts$result", "Gold (XAU/USD)", "PUT", "1m", true,
            65, 1.0, 85.0, 10.0, result, ts)
        val now = 200L * 86_400_000L + 3_600_000L
        val entries = listOf(je("LOSS", now), je("LOSS", now),
            je("LOSS", now), je("WIN", now))
        assertTrue(v.pairLossWarning(entries, "Gold (XAU/USD)", now)
            ?.contains("loss 3 bar") == true)
        assertEquals(null, v.pairLossWarning(
            entries.drop(1), "Gold (XAU/USD)", now))
        assertEquals(null, v.pairLossWarning(
            entries, "Silver (XAG/USD)", now))
    }

    @Test fun v97SignalCenter() {
        val v = com.example.data.V97
        fun chart(score:Int, green:Int, red:Int) =
            com.example.data.ScreenChartAnalysis(score, green, red, 0, 0,
                null, null, null, "note")
        // BUY / SELL / CENTER dui dikei, Sure cap 65
        val buy = v.screenshotVerdict(chart(80, 70, 30))
        assertEquals("BUY", buy.direction); assertEquals(62, buy.surePct)
        val sell = v.screenshotVerdict(chart(-100, 10, 90))
        assertEquals("SELL", sell.direction); assertEquals(65, sell.surePct)
        assertEquals("CENTER", v.screenshotVerdict(chart(5, 52, 48)).direction)
        // Chart pora na gele CENTER, fake direction na
        val unread = v.screenshotVerdict(chart(90, 0, 0))
        assertEquals("CENTER", unread.direction); assertEquals(50, unread.surePct)
        assertTrue(buy.noteBangla.contains("future signal na"))
        // History summary
        fun je(r:String) = com.example.data.JournalEntry("i$r","Gold","CALL",
            "1m",true,63,1.0,85.0,10.0,r,1000L)
        val h = v.historySummary(listOf(je("WIN"),je("WIN"),je("LOSS"),je("PENDING")))
        assertEquals(2,h.win); assertEquals(1,h.loss); assertEquals(1,h.pending)
        assertTrue(h.winRateText.contains("66%"))
        // News line: blocker / upcoming / nai
        val now = 1_000_000_000_000L
        val ev = com.example.data.NewsEvent("CPI","USD","High", now+10*60_000L)
        assertTrue(v.newsLine(listOf(ev),
            com.example.data.QuotexAsset.GOLD, now).contains("nio na"))
        val ev2 = com.example.data.NewsEvent("CPI","USD","High", now+5*3_600_000L)
        assertTrue(v.newsLine(listOf(ev2),
            com.example.data.QuotexAsset.GOLD, now).contains("5 ghonta"))
        assertTrue(v.newsLine(emptyList(),
            com.example.data.QuotexAsset.GOLD, now).contains("nai"))
        // Live line null honest
        assertTrue(v.liveLine(null).contains("scan hoy ni"))
    }

    @Test
    fun v98ExitPriceUsesExpiryCandleNotLatest() {
        // Candle open time sec; close = open + 60
        fun c(openSec: Long, close: Double) =
            Candle(openSec, close, close, close, close, 1.0)
        val dueMs = 1_700_000_100_000L // due sec = 1700000100
        val nowMs = dueMs + 3_600_000L // app 1 ghonta pore khullo
        val candles = listOf(
            c(1_700_000_040L, 100.0), // close thik expiry-te
            c(1_700_000_100L, 105.0),
            c(1_700_003_600L, 999.0)  // ekhonkar dam — neya hobe na
        )
        assertEquals(
            100.0,
            JournalAutoResult.exitPriceFromCandles(candles, dueMs, nowMs)!!,
            0.0001
        )
        // Expiry theke 30s-er beshi dure candle thakle PENDING (null)
        assertNull(
            JournalAutoResult.exitPriceFromCandles(
                listOf(c(1_700_000_200L, 105.0)), dueMs, nowMs
            )
        )
        // Sesh na howa candle (close future-e) neya hobe na
        assertNull(
            JournalAutoResult.exitPriceFromCandles(
                listOf(c(1_700_000_040L, 100.0)), dueMs, dueMs - 30_000L
            )
        )
        // Kacher candle (close expiry-r 20s age) cholbe
        assertEquals(
            100.0,
            JournalAutoResult.exitPriceFromCandles(
                listOf(c(1_700_000_020L, 100.0)), dueMs, nowMs
            )!!, 0.0001
        )
    }

    @Test
    fun v98AccessCodeV2AndLegacyV1() {
        val today = 20_000L
        // Notun code v2: ager cheye lomba (lomba MAC)
        val code = AccessCode.generate(AccessExpiry.SEVEN_DAYS, today)
        assertTrue(code.replace("-", "").length > 29)
        assertTrue(AccessCode.verify(code, today + 3)
            is AccessCodeResult.Valid)
        assertTrue(AccessCode.verify(code, today + 8)
            is AccessCodeResult.Expired)
        val tampered = code.dropLast(1) +
            if (code.last() == 'A') 'B' else 'A'
        assertTrue(AccessCode.verify(tampered, today)
            is AccessCodeResult.Invalid)
        // Ager v1 code (user-ke deya) ekhono cholbe — expiry day 20007
        val legacy = "GURU-04000K-H70410-613G5Y-M9RYPY"
        val v = AccessCode.verify(legacy, today)
        assertTrue(v is AccessCodeResult.Valid)
        assertEquals(20_007L, (v as AccessCodeResult.Valid).expiryEpochDay)
        assertTrue(AccessCode.verify(legacy, 20_008L)
            is AccessCodeResult.Expired)
    }

    @Test fun v100PlanAndFreeScan() {
        // Price: 7 din 200 / 30 din 600 / Lifetime 1000
        assertEquals(200, AccessExpiry.SEVEN_DAYS.priceTaka)
        assertEquals(600, AccessExpiry.THIRTY_DAYS.priceTaka)
        assertEquals(1000, AccessExpiry.UNLIMITED.priceTaka)
        assertEquals(3, AccessExpiry.entries.size)
        val today = 20_000L
        // 30 din code: expiry today+30, lifetime expiry 0
        val c30 = AccessCode.generate(AccessExpiry.THIRTY_DAYS, today)
        val v30 = AccessCode.verify(c30, today + 29)
        assertTrue(v30 is AccessCodeResult.Valid)
        assertEquals(today + 30, (v30 as AccessCodeResult.Valid).expiryEpochDay)
        assertTrue(AccessCode.verify(c30, today + 31)
            is AccessCodeResult.Expired)
        val life = AccessCode.generate(AccessExpiry.UNLIMITED, today)
        val vl = AccessCode.verify(life, today + 100_000)
        assertTrue(vl is AccessCodeResult.Valid)
        assertEquals(0L, (vl as AccessCodeResult.Valid).expiryEpochDay)
        // Plan policy
        val pp = com.example.data.PlanPolicy
        assertTrue(pp.hasUnlimited(true, null, false, today)) // admin
        assertTrue(pp.hasUnlimited(false, 0L, false, today)) // lifetime
        assertTrue(pp.hasUnlimited(false, today + 5, false, today))
        assertTrue(!pp.hasUnlimited(false, today - 1, true, today)) // meyad sesh
        assertTrue(pp.hasUnlimited(false, null, true, today)) // purano user
        assertTrue(!pp.hasUnlimited(false, null, false, today)) // free
        // Daily 6 free scan
        assertEquals(6, pp.FREE_DAILY_SCAN_LIMIT)
        assertTrue(pp.canFreeScan(0) && pp.canFreeScan(5))
        assertTrue(!pp.canFreeScan(6) && !pp.canFreeScan(7))
        assertEquals(6, pp.freeLeft(0))
        assertEquals(1, pp.freeLeft(5))
        assertEquals(0, pp.freeLeft(9))
        // Bonus scan (ad reward) jog hole limit bare
        assertEquals(2, pp.freeLeft(6, bonusToday = 2))
        assertTrue(pp.canFreeScan(6, bonusToday = 2))
        assertTrue(!pp.canFreeScan(8, bonusToday = 2))
        // 2ta ad = +2 scan, 1ta ad-e kichu na
        assertEquals(1 to 0, pp.nextAdProgress(0))
        assertEquals(0 to 2, pp.nextAdProgress(1))
    }

    @Test fun v101FreeUserNoPin() {
        val pp = com.example.data.PlanPolicy
        // Free user: PIN lagbe na
        assertTrue(!pp.needsPin(isAdmin = false, activated = false, freeChosen = true))
        // Admin: PIN lagbe
        assertTrue(pp.needsPin(isAdmin = true, activated = false, freeChosen = true))
        assertTrue(pp.needsPin(isAdmin = true, activated = true, freeChosen = false))
        // Code/VIP user: PIN lagbe
        assertTrue(pp.needsPin(isAdmin = false, activated = true, freeChosen = true))
        // Fresh setup choice baki: PIN/setup lagbe
        assertTrue(pp.needsPin(isAdmin = false, activated = false, freeChosen = false))
    }

    @Test fun v101RewardedAdRepeatable() {
        val pp = com.example.data.PlanPolicy
        // 6 free sesh, tarpor 2 ad = +2, sesh hole abar 2 ad = aro +2
        var used = 6
        var bonus = 0
        var progress = 0
        repeat(3) { cycle ->
            assertTrue(!pp.canFreeScan(used, bonus))
            repeat(2) {
                val (next, granted) = pp.nextAdProgress(progress)
                progress = next
                bonus += granted
            }
            assertEquals(0, progress)
            assertEquals(2 * (cycle + 1), bonus)
            assertEquals(2, pp.freeLeft(used, bonus))
            used += 2 // +2 scan-o sesh
        }
        // Daily cap nai: 10 cycle-eo bonus bare
        repeat(10) {
            repeat(2) {
                val (next, granted) = pp.nextAdProgress(progress)
                progress = next; bonus += granted
            }
        }
        assertEquals(26, bonus)
    }

    @Test fun v99ScoringFixes() {
        // Sure cap 65, score45 vs 95 alada
        val s45 = autoDecision(45, 45).confidencePct
        val s95 = autoDecision(95, 95).confidencePct
        assertTrue("s45=$s45 s95=$s95", s95 > s45 && s95 <= 65)
        // Same-direction spike chasing kom, ulta flip CENTER ane
        val spike = autoDecision(60, 55, chartWeight = 0.5, recentFlipScore = 70)
        val noFlip = autoDecision(60, 55, chartWeight = 0.5, recentFlipScore = 0)
        assertTrue("spike ${spike.finalScore} base ${noFlip.finalScore}",
            spike.finalScore - noFlip.finalScore in 0..16)
        val red = autoDecision(60, 55, chartWeight = 0.5, recentFlipScore = -70)
        assertTrue(red.directionSignal != QuotexSignal.CALL)
        val green = autoDecision(-60, -55, chartWeight = 0.5, recentFlipScore = 70)
        assertTrue(green.directionSignal != QuotexSignal.PUT)
        // Structured group: v1.9/v2.2 name-o count hoy tag diye
        val reasons = listOf(
            com.example.data.IndicatorReason("MFI (14)", "", 1, "", com.example.data.IndicatorGroup.VOLUME),
            com.example.data.IndicatorReason("WaveTrend", "", 1, "", com.example.data.IndicatorGroup.MOMENTUM),
            com.example.data.IndicatorReason("Hull MA (16)", "", 1, "", com.example.data.IndicatorGroup.TREND),
            com.example.data.IndicatorReason("Donchian (20)", "", -1, "", com.example.data.IndicatorGroup.LEVEL)
        )
        val conf = com.example.data.StrongFilter.confirmation(reasons, 1)
        assertEquals(4, conf.total); assertEquals(3, conf.confirmed)
        // Walk-forward choto sample-e tuning OFF
        val few = (0 until 120).map {
            Candle(it * 60L, 100.0, 101.0, 99.0, 100.5, 1000.0)
        }
        val tuned = com.example.data.WalkForwardTuning.tune(few, QuantConfig())
        assertTrue(tuned.noteBangla.contains("OFF"))
        assertEquals(com.example.data.WalkForwardTuning.PROFILES[0], tuned.profile)
    }
    @Test fun v99FadeMode() {
        // Flat market: fade active na
        val flat = (0 until 100).map {
            Candle(it * 60L, 100.0, 100.1, 99.9, 100.0, 1000.0)
        }
        assertTrue(!com.example.data.FadeMode.evaluate(flat).exhaustion)
        // Boro spike up: exhaustion, ulta ba CENTER (BUY na)
        val spike = mutableListOf<Candle>()
        var price = 100.0
        for (i in 0 until 90) {
            spike.add(Candle(i * 60L, price, price + 0.05, price - 0.05, price + 0.01, 1000.0))
            price += 0.01
        }
        spike.add(Candle(90 * 60L, price, price + 3.2, price - 0.05, price + 3.0, 3000.0))
        val r = com.example.data.FadeMode.evaluate(spike)
        assertTrue("fade $r", r.exhaustion && r.directionSign <= 0)
    }
}
