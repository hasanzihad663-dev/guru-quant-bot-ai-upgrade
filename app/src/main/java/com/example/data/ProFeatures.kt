package com.example.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pro feature hisab (v1.2) — shob pure function, real candle data diye,
 * unit test kora jay. Kono fake number na: pattern/divergence/squeeze
 * candle thekei ber hoy, backtest ager candle-e strategy chaliye hoy.
 */
object ProFeatures {

    // ---------- Candlestick pattern ----------
    private fun body(c: Candle) = abs(c.close - c.open)
    private fun range(c: Candle) = max(c.high - c.low, 1e-12)
    private fun upperWick(c: Candle) = c.high - max(c.open, c.close)
    private fun lowerWick(c: Candle) = min(c.open, c.close) - c.low
    private fun isBull(c: Candle) = c.close > c.open
    private fun isBear(c: Candle) = c.close < c.open

    /**
     * Sesh candle-gulote pattern khuje. Return: score (-18..18) + karon.
     * Pattern ekai signal na, indicator score-er sathe jog hoy.
     */
    fun detectPatterns(candles: List<Candle>): Pair<Int, List<IndicatorReason>> {
        // v8.3: 40 pattern library (ager 6ta shoho, duplicate na)
        val (score, reasons) = V83PatternLibrary.detect(candles)
        val out = reasons.toMutableList()
        // Sadharon Doji (neutral) — Dragonfly/Gravestone hole setai ashe
        if (candles.size >= 3) {
            val last = candles.last()
            val avgBody = candles.takeLast(14).map { body(it) }.average()
                .coerceAtLeast(1e-12)
            val hasDojiPattern = reasons.any {
                it.name.contains("Doji") }
            if (!hasDojiPattern && body(last) <= 0.1 * range(last) &&
                range(last) >= 0.5 * avgBody
            ) {
                out.add(IndicatorReason(
                    "Pattern: Doji", "CENTER dike · sesh candle", 0,
                    "Doji candle — buyer/seller keu jitche na, market " +
                        "didhay ache. Porer candle confirm na hole " +
                        "trade sabdhan."))
            }
        }
        return score to out
    }

    // ---------- RSI divergence ----------
    fun rsiSeries(closes: List<Double>, period: Int = 14): List<Double> {
        if (closes.size <= period) return List(closes.size) { 50.0 }
        val out = ArrayList<Double>(closes.size)
        repeat(period) { out.add(50.0) }
        var gain = 0.0
        var loss = 0.0
        for (i in 1..period) {
            val d = closes[i] - closes[i - 1]
            if (d >= 0) gain += d else loss -= d
        }
        gain /= period; loss /= period
        fun rsiOf(g: Double, l: Double) = when {
            // v1.7: flat market-e RSI 50 (neutral), 100 na
            g == 0.0 && l == 0.0 -> 50.0
            l == 0.0 -> 100.0
            g == 0.0 -> 0.0
            else -> 100.0 - 100.0 / (1.0 + g / l)
        }
        out.add(rsiOf(gain, loss))
        for (i in period + 1 until closes.size) {
            val d = closes[i] - closes[i - 1]
            gain = (gain * (period - 1) + max(d, 0.0)) / period
            loss = (loss * (period - 1) + max(-d, 0.0)) / period
            out.add(rsiOf(gain, loss))
        }
        return out
    }

    /** Return: score (-10/0/10) + karon (thakle). */
    fun detectRsiDivergence(
        candles: List<Candle>,
        rsiPeriod: Int = 14
    ): Pair<Int, IndicatorReason?> {
        if (candles.size < 40) return 0 to null
        val closes = candles.map { it.close }
        val rsi = rsiSeries(closes, rsiPeriod)
        val start = max(2, candles.size - 50)
        val swingLows = mutableListOf<Int>()
        val swingHighs = mutableListOf<Int>()
        for (i in start until candles.size - 2) {
            val c = candles[i]
            if (c.low < candles[i - 1].low && c.low < candles[i - 2].low &&
                c.low < candles[i + 1].low && c.low < candles[i + 2].low
            ) swingLows.add(i)
            if (c.high > candles[i - 1].high && c.high > candles[i - 2].high &&
                c.high > candles[i + 1].high && c.high > candles[i + 2].high
            ) swingHighs.add(i)
        }
        if (swingLows.size >= 2) {
            val a = swingLows[swingLows.size - 2]
            val b = swingLows.last()
            // Price aro niche low, kintu RSI ager cheye upore = bullish divergence
            if (candles[b].low < candles[a].low && rsi[b] > rsi[a] + 2.0) {
                return 10 to IndicatorReason(
                    "RSI Divergence (Bullish)",
                    "RSI ${"%.0f".format(rsi[a])} → ${"%.0f".format(rsi[b])}",
                    1,
                    "Price notun low korleo RSI ager cheye upore — niche jawar " +
                        "shokti komche, upor ghure jawar somvabona."
                )
            }
        }
        if (swingHighs.size >= 2) {
            val a = swingHighs[swingHighs.size - 2]
            val b = swingHighs.last()
            if (candles[b].high > candles[a].high && rsi[b] < rsi[a] - 2.0) {
                return -10 to IndicatorReason(
                    "RSI Divergence (Bearish)",
                    "RSI ${"%.0f".format(rsi[a])} → ${"%.0f".format(rsi[b])}",
                    -1,
                    "Price notun high korleo RSI ager cheye niche — upor jawar " +
                        "shokti komche, niche ghure jawar somvabona."
                )
            }
        }
        return 0 to null
    }

    // ---------- Bollinger squeeze / breakout ----------
    data class SqueezeResult(
        val isSqueeze: Boolean,
        val breakoutBias: Int, // +1 upor breakout, -1 niche, 0 nai
        val bandwidthPct: Double,
        val score: Int,
        val reason: IndicatorReason?
    )

    fun bollingerSqueeze(candles: List<Candle>): SqueezeResult {
        if (candles.size < 40) return SqueezeResult(false, 0, 0.0, 0, null)
        val closes = candles.map { it.close }
        val bb = Indicators.bollinger(closes)
        val bandwidth = bb.upper.indices.map { i ->
            if (bb.middle[i] > 0) (bb.upper[i] - bb.lower[i]) / bb.middle[i] * 100.0
            else 0.0
        }
        val current = bandwidth.last()
        val history = bandwidth.takeLast(100).dropLast(1)
        if (history.isEmpty()) return SqueezeResult(false, 0, current, 0, null)
        val sorted = history.sorted()
        val p20 = sorted[(sorted.size * 0.20).toInt().coerceIn(0, sorted.size - 1)]
        val isSqueeze = current <= p20
        val expanding = bandwidth.size >= 4 &&
            bandwidth.last() > bandwidth[bandwidth.size - 4]
        val price = closes.last()
        val prevPrice = closes[closes.size - 2]
        val breakoutBias = when {
            expanding && price > bb.upper.last() &&
                prevPrice <= bb.upper[bb.upper.size - 2] -> 1
            expanding && price < bb.lower.last() &&
                prevPrice >= bb.lower[bb.lower.size - 2] -> -1
            else -> 0
        }
        val reason = when {
            breakoutBias == 1 -> IndicatorReason(
                "Bollinger Breakout ↑",
                "bandwidth ${"%.2f".format(current)}%", 1,
                "Squeeze-er por price upper band venge upore — volatility " +
                    "breakout, upor momentum ashte pare."
            )
            breakoutBias == -1 -> IndicatorReason(
                "Bollinger Breakout ↓",
                "bandwidth ${"%.2f".format(current)}%", -1,
                "Squeeze-er por price lower band venge niche — volatility " +
                    "breakout, niche momentum ashte pare."
            )
            isSqueeze -> IndicatorReason(
                "Bollinger Squeeze",
                "bandwidth ${"%.2f".format(current)}%", 0,
                "Band khub chapa (squeeze) — market chup ache, erpor boro " +
                    "move ashte pare. Breakout confirm na hole sabdhan."
            )
            else -> null
        }
        return SqueezeResult(
            isSqueeze = isSqueeze,
            breakoutBias = breakoutBias,
            bandwidthPct = current,
            score = breakoutBias * 8,
            reason = reason
        )
    }

    // ---------- Payout filter ----------
    /** Payout kom hole warning, na hole null. */
    fun payoutWarning(payoutPct: Double, minPayoutPct: Double): String? =
        if (payoutPct < minPayoutPct) {
            "Payout kom (${"%.0f".format(payoutPct)}% < " +
                "${"%.0f".format(minPayoutPct)}%) — ei trade skip koro, " +
                "payout beshi pair khujo. Kom payout-e jit leo labh kom, " +
                "harle pura stake jay."
        } else null

    // ---------- Expiry suggestion ----------
    /**
     * Volatility (ATR%) + trend strength (ADX) dekhe expiry suggestion.
     * Return: suggested expiry + Bangla karon.
     */
    fun suggestExpiry(
        atrPct: Double,
        adx: Double,
        category: QuotexCategory
    ): Pair<QuotexExpiry, String> {
        val (lowVol, highVol) = when (category) {
            QuotexCategory.FOREX -> 0.02 to 0.10
            QuotexCategory.CRYPTO -> 0.10 to 0.90
            QuotexCategory.METALS -> 0.05 to 0.40
            QuotexCategory.INDICES -> 0.05 to 0.40
            QuotexCategory.STOCKS -> 0.05 to 0.40
        }
        return when {
            atrPct > highVol -> QuotexExpiry.M5 to
                "Volatility beshi — chhoto expiry-te spike-e here jete paro, " +
                    "5m expiry nirapod."
            atrPct < lowVol -> QuotexExpiry.M5 to
                "Market aste cholche — 1m-e movement kom hobe, 5m expiry " +
                    "dile direction clear howar somoy pabe."
            adx >= 30 -> QuotexExpiry.M2 to
                "Trend shokto (ADX ${"%.0f".format(adx)}) — 2m expiry trend-er " +
                    "sathe valo kaj korbe."
            adx >= 20 -> QuotexExpiry.M1 to
                "Trend majhari ar volatility thik ache — 1m expiry cholbe."
            else -> QuotexExpiry.M2 to
                "Trend durbol — ektu beshi somoy nao, 2m expiry valo hobe."
        }
    }

    // ---------- Backtest ----------
    data class BacktestResult(
        val trades: Int,
        val wins: Int,
        val losses: Int,
        val winRatePct: Double,
        val noteBangla: String
    )

    /**
     * Last candle-gulote strategy chaliye historical result.
     * Prottek step-e sudhu oi somoy porjonto candle diye score
     * (lookahead nai), expiry candle pore close diye win/loss.
     * Past result future-er guarantee na — note-e bola ache.
     */
    fun backtest(
        candles: List<Candle>,
        config: QuantConfig,
        expiryCandles: Int = 1,
        scoreThreshold: Int = 30,
        patterns: Boolean = true,
        divergence: Boolean = true,
        squeeze: Boolean = true
    ): BacktestResult {
        // v9.9 live-path backtest: scoreCandles + ChartStructure +
        // RecentFlip + StrongFilter confirmation + autoDecision
        // (Sure62 + strong gate). Limitation: HTF/DXY/ScreenChart/
        // journal blocker/news ekhane nai — live result alada
        // hote pare, eta past data, guarantee na.
        val step = expiryCandles.coerceAtLeast(1)
        var trades = 0
        var wins = 0
        var i = 60
        while (i + step < candles.size) {
            val window = candles.subList(maxOf(0, i - 219), i + 1)
            val (ind, reasons) = AnalysisEngine.scoreCandles(
                window, config, patterns, divergence, squeeze)
            val chart = ChartStructureAnalyzer.analyze(window).chartScore
            val dir = when { ind > 0 -> 1; ind < 0 -> -1; else -> 0 }
            val confirmation = StrongFilter.confirmation(
                reasons, dir, chartScore = chart)
            val d = autoDecision(
                ind, chart, highSureMode = true, highSureThreshold = 62,
                recentFlipScore = RecentFlip.fromCandles(window),
                strongSignalMode = true, confirmation = confirmation)
            if (d.signal != QuotexSignal.WAIT &&
                abs(d.finalScore) >= scoreThreshold) {
                trades++
                val win = if (d.finalScore > 0)
                    candles[i + step].close > candles[i].close
                else candles[i + step].close < candles[i].close
                if (win) wins++
                i += step
            } else i++
        }
        val losses = trades - wins
        val rate = if (trades > 0) wins * 100.0 / trades else 0.0
        val note = if (trades == 0) {
            "Backtest: ager candle-e strong take signal ashe nai, " +
                "tai trade-o hoto na. HTF/DXY/screen-chart backtest-e " +
                "nai. Eta past data, future-er guarantee na."
        } else {
            "Backtest (live-path, ager ${candles.size} candle): " +
                "$trades trade, $wins win / $losses loss " +
                "(${"%.0f".format(rate)}%). 80% payout-e break-even " +
                "55.6% win lagbe. HTF/DXY/screen-chart nai bole " +
                "live alada hote pare, guarantee na."
        }
        return BacktestResult(trades, wins, losses, rate, note)
    }
    // ---------- Kokhon nibe / nibe na nirdesh ----------
    /**
     * Clear Bangla nirdesh: Ekhon nao / Ekhon nio na + karon.
     * High Sure threshold-er niche hole WAIT manei "nio na".
     */
    fun tradeInstruction(
        signal: QuotexSignal,
        confidencePct: Int,
        score: Int,
        expiryLabel: String,
        waitReason: String? = null
    ): String = when (signal) {
        QuotexSignal.CALL ->
            "✅ EKHON NAO — Next candle-e CALL (Buy) nao, expiry $expiryLabel. " +
                "Sure $confidencePct% · Score ${if (score >= 0) "+" else ""}$score"
        QuotexSignal.PUT ->
            "✅ EKHON NAO — Next candle-e PUT (Sell) nao, expiry $expiryLabel. " +
                "Sure $confidencePct% · Score ${if (score >= 0) "+" else ""}$score"
        QuotexSignal.WAIT ->
            "🚫 EKHON NIO NA — WAIT koro. Sure $confidencePct% · " +
                "Score ${if (score >= 0) "+" else ""}$score. " +
                (waitReason ?: "Signal ekhono strong na, next candle-e abar scan koro.")
    }

    // ---------- Streak guard ----------
    /** Journal-er sesh theke por por koyta LOSS (WIN ele theme jay). */
    fun consecutiveLosses(entries: List<JournalEntry>): Int {
        val resolved = entries
            .filter { it.result == "WIN" || it.result == "LOSS" }
            .sortedByDescending { it.timestampMs }
        var streak = 0
        for (entry in resolved) {
            if (entry.result == "LOSS") streak++ else break
        }
        return streak
    }

    fun streakGuardReason(
        entries: List<JournalEntry>,
        enabled: Boolean,
        lossLimit: Int
    ): String? {
        if (!enabled) return null
        val streak = consecutiveLosses(entries)
        return if (streak >= lossLimit.coerceAtLeast(1)) {
            "Streak Guard: por por $streak trade loss hoyeche — bot WAIT " +
                "mode-e geche. Ektu break nao, matha thanda kore abar asho. " +
                "Chaile Settings theke Streak Guard off korte paro."
        } else null
    }
}
