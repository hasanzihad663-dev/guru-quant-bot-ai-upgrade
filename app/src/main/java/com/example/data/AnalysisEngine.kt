package com.example.data

import java.util.Locale
import kotlin.math.abs

enum class Direction(val labelBangla: String) {
    UP("Upor jete pare (Long)"),
    DOWN("Niche jete pare (Short)"),
    NEUTRAL("Sideways / Neutral")
}

data class IndicatorReason(
    val name: String,
    val valueText: String,
    val bias: Int, // +1 bullish, -1 bearish, 0 neutral
    val explanationBangla: String
)

data class AdvancedAnalysis(
    val pair: TradingPair,
    val timeframe: Timeframe,
    val serverLabel: String,
    val price: Double,
    val direction: Direction,
    val confidencePct: Int,
    val score: Int,
    val signal: SignalType,
    val entryLow: Double,
    val entryHigh: Double,
    val stopLoss: Double,
    val takeProfit1: Double,
    val takeProfit2: Double,
    val riskReward: Double,
    val invalidationLevel: Double,
    val suggestedRiskPct: Double,
    val support: Double,
    val resistance: Double,
    val trendStructure: String,
    val reasons: List<IndicatorReason>,
    val mtfScores: Map<Timeframe, Int>,
    val indicatorScore: Int = 0,
    val chartScore: Int = 0,
    val autoBreakdown: String? = null,
    val updatedAtMs: Long
)

/**
 * Full indicator weighted scoring. Confidence = probability estimate,
 * 100% guarantee na — UI-teo shetai bola ache.
 */
object AnalysisEngine {

    private fun fmt(v: Double, d: Int = 2) = String.format(Locale.US, "%.${d}f", v)

    /** Legacy (v1.5 porjonto) indicator score + karon. */
    fun legacyScoreCandles(
        candles: List<Candle>,
        config: QuantConfig,
        patterns: Boolean = true,
        divergence: Boolean = true,
        squeeze: Boolean = true
    ): Pair<Int, List<IndicatorReason>> {
        if (candles.size < 30) return 0 to emptyList()
        val closes = candles.map { it.close }
        val price = closes.last()
        var score = 0.0
        val reasons = mutableListOf<IndicatorReason>()

        // EMA 9/21/50/200 stack
        val ema9 = Indicators.emaSeries(closes, 9).last()
        val ema21 = Indicators.emaSeries(closes, 21).last()
        val ema50 = Indicators.emaSeries(closes, 50).last()
        val ema200 = Indicators.emaSeries(closes, 200).last()
        val stackScore = when {
            // v2.8: lagging EMA stack 15 -> 12 — purano trend
            // score atke rakhto, candle ghure geleo SELL/BUY
            // theke jeto. Recent candle ekhon beshi weight pay.
            price > ema9 && ema9 > ema21 && ema21 > ema50 -> 12.0
            price < ema9 && ema9 < ema21 && ema21 < ema50 -> -12.0
            price > ema50 -> 6.0
            price < ema50 -> -6.0
            else -> 0.0
        }
        score += stackScore
        reasons.add(
            IndicatorReason(
                "EMA 9/21/50/200",
                "9:${fmt(ema9, 1)} 21:${fmt(ema21, 1)} 50:${fmt(ema50, 1)} 200:${fmt(ema200, 1)}",
                stackScore.compareTo(0.0),
                when {
                    stackScore > 0 -> "Price EMA gula-r upore, short-term trend upor dike."
                    stackScore < 0 -> "Price EMA gula-r niche, short-term trend niche dike."
                    else -> "EMA gula mixed, clear trend nai."
                }
            )
        )
        // Long-term EMA200 bias (v1.7: soman hole neutral — age soman
        // holeo -7 porto, flat market SELL dike jhukto)
        val ltScore = when {
            price > ema200 -> 4.0
            price < ema200 -> -4.0
            else -> 0.0
        }
        score += ltScore
        reasons.add(
            IndicatorReason(
                "EMA 200 (long term)", fmt(ema200, 1), ltScore.compareTo(0.0),
                when {
                    price > ema200 -> "Price EMA200-er upore — boro trend bullish."
                    price < ema200 -> "Price EMA200-er niche — boro trend bearish."
                    else -> "Price EMA200-er soman — boro trend neutral."
                }
            )
        )

        // SMA 50 (soman hole neutral)
        val sma50 = Indicators.smaSeries(closes, 50).last()
        val smaScore = when {
            price > sma50 -> 3.0
            price < sma50 -> -3.0
            else -> 0.0
        }
        score += smaScore
        reasons.add(
            IndicatorReason(
                "SMA 50", fmt(sma50, 1), smaScore.compareTo(0.0),
                when {
                    price > sma50 -> "Price SMA50-er upore ache."
                    price < sma50 -> "Price SMA50-er niche ache."
                    else -> "Price SMA50-er soman — neutral."
                }
            )
        )

        // RSI — v1.7 fix: age overbought (RSI>=70) hole hothat +4.6
        // theke -8-e neme jeto (cliff), tai shokto uptrend-eo BUY
        // atke SELL/WAIT asto; oversold-eo ulta-ta hoto. Ekhon
        // continuous taper: trend-er dike momentum score thake,
        // extreme-e aste aste kome — BUY/SELL dui dikei soman niyom.
        val rsi = Indicators.rsi(closes, config.rsiPeriod)
        val rsiBase = ((rsi - 50.0) / 50.0 * 12.0).coerceIn(-12.0, 12.0)
        val rsiScore = when {
            rsi > config.rsiOverbought ->
                rsiBase - (rsi - config.rsiOverbought) * 0.45
            rsi < config.rsiOversold ->
                rsiBase + (config.rsiOversold - rsi) * 0.45
            else -> rsiBase
        }.coerceIn(-12.0, 12.0)
        score += rsiScore
        reasons.add(
            IndicatorReason(
                "RSI(${config.rsiPeriod})", fmt(rsi, 1), rsiScore.compareTo(0.0),
                when {
                    rsi >= config.rsiOverbought ->
                        "RSI overbought zone-e — upor momentum shokto, tobuo " +
                            "ghure ashar risk ache bole score komano hoyeche."
                    rsi <= config.rsiOversold ->
                        "RSI oversold zone-e — niche momentum shokto, tobuo " +
                            "bounce-er risk ache bole score komano hoyeche."
                    rsi > 55 -> "RSI bullish zone-e, buyer-ra shokto."
                    rsi < 45 -> "RSI bearish zone-e, seller-ra shokto."
                    else -> "RSI majhamajhi, clear signal nai."
                }
            )
        )

        // MACD
        val macd = Indicators.macd(closes)
        val histNorm = if (price > 0) macd.histogram / price * 100.0 else 0.0
        val macdScore = (histNorm * 25).coerceIn(-15.0, 15.0)
        score += macdScore
        reasons.add(
            IndicatorReason(
                "MACD", "hist ${fmt(macd.histogram, 4)}", macdScore.compareTo(0.0),
                when {
                    macd.histogram > 0 -> "MACD histogram positive — upor momentum cholche."
                    macd.histogram < 0 -> "MACD histogram negative — niche momentum cholche."
                    else -> "MACD flat."
                }
            )
        )

        // Bollinger %B
        val bb = Indicators.bollinger(closes)
        val bbScore = ((bb.percentB - 0.5) * 16).coerceIn(-10.0, 10.0)
        score += bbScore
        reasons.add(
            IndicatorReason(
                "Bollinger %B", fmt(bb.percentB), bbScore.compareTo(0.0),
                when {
                    bb.percentB >= 0.9 -> "Price upper band-e — breakout ba exhaustion, sabdhan."
                    bb.percentB <= 0.1 -> "Price lower band-e — bounce ba breakdown, sabdhan."
                    bb.percentB > 0.5 -> "Price band-er uporer ordheke."
                    else -> "Price band-er nicher ordheke."
                }
            )
        )

        // Stochastic — v1.7: RSI-r motoi cliff sorano hoyeche.
        // Age K>=80 hole +5 theke hothat -6 hoto, uptrend-e BUY
        // atke jeto. Ekhon continuous: position + cross, extreme-e
        // aste aste taper. Dui dikei ek-i niyom.
        val (stochK, stochD) = Indicators.stochastic(candles)
        val stochBase = ((stochK - 50.0) / 50.0 * 6.0).coerceIn(-6.0, 6.0)
        val stochCross = when {
            stochK > stochD -> 1.5
            stochK < stochD -> -1.5
            else -> 0.0
        }
        val stochScore = (stochBase + stochCross + when {
            stochK > 85 -> -(stochK - 85) * 0.25
            stochK < 15 -> (15 - stochK) * 0.25
            else -> 0.0
        }).coerceIn(-7.5, 7.5)
        score += stochScore
        reasons.add(
            IndicatorReason(
                "Stochastic", "K ${fmt(stochK, 0)} / D ${fmt(stochD, 0)}",
                stochScore.compareTo(0.0),
                when {
                    stochK >= 80 -> "Stochastic overbought — upor momentum shokto, " +
                        "tobe ghure ashar risk-e score komano hoyeche."
                    stochK <= 20 -> "Stochastic oversold — niche momentum shokto, " +
                        "tobe bounce-er risk-e score komano hoyeche."
                    stochK > stochD -> "%K %D-er upore — short-term bullish."
                    stochK < stochD -> "%K %D-er niche — short-term bearish."
                    else -> "Stochastic majhamajhi — clear signal nai."
                }
            )
        )

        // ADX (trend strength, direction amplify kore)
        val adx = Indicators.adx(candles)
        reasons.add(
            IndicatorReason(
                "ADX(14)", fmt(adx, 1), 0,
                when {
                    adx >= 40 -> "ADX onek beshi — trend khub shokto, ulta trade risk beshi."
                    adx >= 25 -> "ADX bolche trend shokto ache."
                    adx >= 15 -> "ADX majhari — halka trend."
                    else -> "ADX kom — market sideways, signal durbol hote pare."
                }
            )
        )
        if (adx >= 25) score *= 1.12 else if (adx < 15) score *= 0.8

        // VWAP — v1.7 BORO fix: forex data-te volume thake na, tokhon
        // VWAP = sesh price hoto ar "price > VWAP" false hoye prottek
        // scan-e -6 (SELL dike) porto. Ekhon volume na thakle score 0
        // + honest karon; soman holeo neutral.
        val vwapWindow = candles.takeLast(100)
        val hasVolume = vwapWindow.any { it.volume > 0 }
        val vwap = Indicators.vwap(vwapWindow)
        val vwapScore = when {
            !hasVolume -> 0.0
            price > vwap -> 6.0
            price < vwap -> -6.0
            else -> 0.0
        }
        score += vwapScore
        reasons.add(
            IndicatorReason(
                "VWAP",
                if (hasVolume) fmt(vwap, 1) else "volume nai",
                vwapScore.compareTo(0.0),
                when {
                    !hasVolume -> "Ei data-te volume nai (forex) — VWAP hisab " +
                        "hoy na, tai score deya hoyni, fake VWAP banano hoyni."
                    price > vwap -> "Price VWAP-er upore — buyer-ra control-e."
                    price < vwap -> "Price VWAP-er niche — seller-ra control-e."
                    else -> "Price VWAP-er soman — neutral."
                }
            )
        )

        // OBV / volume trend
        val obv = Indicators.obvTrend(candles)
        val obvScore = obv * 8.0
        score += obvScore
        reasons.add(
            IndicatorReason(
                "OBV / Volume", fmt(obv), obvScore.compareTo(0.0),
                when {
                    !hasVolume -> "Ei data-te volume nai — OBV score deya hoyni."
                    obv > 0.15 -> "Volume upor dike jhukche — kena beshi hocche."
                    obv < -0.15 -> "Volume niche dike jhukche — becha beshi hocche."
                    else -> "Volume-e clear dik nai."
                }
            )
        )

        // Trend structure
        val structure = Indicators.trendStructure(candles)
        val structScore = when {
            structure.startsWith("UPTREND") -> 6.0
            structure.startsWith("DOWNTREND") -> -6.0
            else -> 0.0
        }
        score += structScore
        reasons.add(
            IndicatorReason(
                "Trend Structure", structure, structScore.compareTo(0.0),
                when {
                    structure.startsWith("UPTREND") ->
                        "Higher High / Higher Low — uptrend structure."
                    structure.startsWith("DOWNTREND") ->
                        "Lower High / Lower Low — downtrend structure."
                    else -> "Structure sideways — range market."
                }
            )
        )

        // Support / Resistance proximity
        val (support, resistance) = Indicators.supportResistance(candles)
        val distSupport = if (price > 0) (price - support) / price * 100 else 99.0
        val distResistance = if (price > 0) (resistance - price) / price * 100 else 99.0
        val srScore = when {
            distSupport < 0.6 && distResistance > 1.2 -> 5.0
            distResistance < 0.6 && distSupport > 1.2 -> -5.0
            else -> 0.0
        }
        score += srScore
        reasons.add(
            IndicatorReason(
                "Support / Resistance",
                "S ${fmt(support, 1)} · R ${fmt(resistance, 1)}",
                srScore.compareTo(0.0),
                when {
                    srScore > 0 -> "Price support-er kache — bounce-er jayga."
                    srScore < 0 -> "Price resistance-er kache — upor badha pete pare."
                    else -> "Price support-resistance-er majhkhane."
                }
            )
        )

        // Pro feature: candlestick pattern + RSI divergence + BB squeeze
        if (patterns) {
            val (patternScore, patternReasons) = ProFeatures.detectPatterns(candles)
            score += patternScore
            reasons.addAll(patternReasons)
        }
        if (divergence) {
            val (divScore, divReason) =
                ProFeatures.detectRsiDivergence(candles, config.rsiPeriod)
            score += divScore
            if (divReason != null) reasons.add(divReason)
        }
        if (squeeze) {
            val squeezeResult = ProFeatures.bollingerSqueeze(candles)
            score += squeezeResult.score
            if (squeezeResult.reason != null) reasons.add(squeezeResult.reason)
        }

        // v2.4 Recent Momentum: sesh 3 candle-er close change ATR
        // diye mapaa. Age lagging trend indicator (EMA stack/200/
        // SMA/structure) score atke rakhto — downtrend-e green
        // bounce shuru holeo SELL-i dite thakto, BUY asto na
        // (real data 2026-12-29: EUR/USD bounce window-e avg score
        // -18.8, BUY matro 4%). Recent momentum dui dikei soman
        // niyome kaj kore (mirror test), tai bounce-e score druto
        // ghore, pullback-eo ulta-ta hoy. Fake balancing na.
        val atrNow = Indicators.atr(candles).coerceAtLeast(1e-9)
        val recentChange = if (closes.size >= 4) {
            price - closes[closes.size - 4]
        } else 0.0
        // v2.8: sesh candle-er weight sobcheye beshi (x2), tar
        // ager-ta x1, tar ager x0.5 — candle ghure gelei score
        // ghore, SELL-e atke thake na. Real audit 2026-12-29
        // (8 pair, 23938 window): age avg dwell 4.87 candle,
        // recent-candle weight barale dwell ~3.6, transition
        // +35%, next-candle win ek-i (~49.7%). Threshold komale
        // ulta dwell barto bole threshold ±7-i rakha. Dui dike
        // soman niyom (mirror), fake direction na.
        val weightedChange = if (closes.size >= 4) {
            (closes[closes.size - 1] - closes[closes.size - 2]) * 2.0 +
                (closes[closes.size - 2] - closes[closes.size - 3]) * 1.0 +
                (closes[closes.size - 3] - closes[closes.size - 4]) * 0.5
        } else 0.0
        val momentumScore = (weightedChange / atrNow * 9.0).coerceIn(-26.0, 26.0)
        score += momentumScore
        reasons.add(
            IndicatorReason(
                "Recent Momentum (3 candle)", fmt(recentChange / atrNow),
                momentumScore.compareTo(0.0),
                when {
                    momentumScore > 0.4 ->
                        "Sesh 3 candle-e price uthche — recent momentum upor dike."
                    momentumScore < -0.4 ->
                        "Sesh 3 candle-e price namche — recent momentum niche dike."
                    else -> "Sesh 3 candle flat — recent momentum clear na."
                }
            )
        )

        // v2.4 Exhaustion dampen: price EMA21 theke onek dure +
        // RSI extreme eki dike hole trend score-er jor komano hoy —
        // overextended move-e ulta ghura-r risk beshi (real data:
        // EUR/USD strong SELL score<=-35 next-candle win matro
        // 33.8%, Gold 38.3%). Dui dikei ek-i niyom, direction
        // bodlay na, sudhu atirikto jor kome — CENTER/WAIT age ase,
        // bounce-e BUY atke thake na.
        val stretchAtr = abs(price - ema21) / atrNow
        val exhausted = stretchAtr > 1.8 &&
            ((score > 0 && rsi >= config.rsiOverbought) ||
                (score < 0 && rsi <= config.rsiOversold))
        if (exhausted) {
            score *= 0.78
            reasons.add(
                IndicatorReason(
                    "Exhaustion Check", "stretch ${fmt(stretchAtr)} ATR",
                    0,
                    "Price trend theke onek dure chole geche ar RSI " +
                        "extreme-e — ulta ghura-r risk beshi bole " +
                        "score-er jor komano hoyeche."
                )
            )
        }

        return score.toInt().coerceIn(-100, 100) to reasons
    }

    /** Legacy score ar v1.6 notun indicator score alada kore. */
    fun scoreParts(
        candles: List<Candle>,
        config: QuantConfig,
        patterns: Boolean = true,
        divergence: Boolean = true,
        squeeze: Boolean = true
    ): Pair<Int, Int> {
        val legacy = legacyScoreCandles(candles, config, patterns, divergence, squeeze).first
        val v16 = V16Indicators.evaluate(candles).score
        return legacy to v16
    }

    fun blendScore(legacyScore: Int, v16Score: Int, v16Weight: Double = 0.30): Int {
        val w = v16Weight.coerceIn(0.0, 1.0)
        return (legacyScore * (1.0 - w) + v16Score * w).toInt().coerceIn(-100, 100)
    }

    /**
     * Ekta timeframe-er final score (-100..100) ar shob karon:
     * legacy indicator 70% + v1.6 notun indicator 30% (v1.7: backtest
     * validation-e legacy profile valo chilo, tai legacy weight beshi;
     * walk-forward
     * tuning chaile weight bodlate pare). Dui dol ulta bolle score
     * kome jay — vul signal komanor jonno.
     */
    fun scoreCandles(
        candles: List<Candle>,
        config: QuantConfig,
        patterns: Boolean = true,
        divergence: Boolean = true,
        squeeze: Boolean = true,
        v16Weight: Double = 0.30
    ): Pair<Int, List<IndicatorReason>> {
        val (legacyScore, legacyReasons) =
            legacyScoreCandles(candles, config, patterns, divergence, squeeze)
        val v16 = V16Indicators.evaluate(candles)
        // v1.9: MFI/Aroon/Donchian/Keltner/Vortex/TRIX — notun
        // indicator-er mot weight-er ek-tritiyansho (default-e
        // mot score-er ~10%), jeno calibration/bias fix na vange.
        val v19 = V19Indicators.evaluate(candles)
        // v2.2: VWAP Band/Volume Delta/Squeeze/Hull/Fisher/Elder/
        // KST/Coppock/WaveTrend/TSI/DPO/Liquidity Sweep — v1.9-er
        // weight vag kore (default-e mot ~5%), calibration vange na.
        val v22 = V22Indicators.evaluate(candles)
        val w = v16Weight.coerceIn(0.0, 1.0)
        val finalScore = (legacyScore * (1.0 - w) +
            v16.score * (w * 2.0 / 3.0) +
            v19.score * (w / 6.0) +
            v22.score * (w / 6.0)).toInt().coerceIn(-100, 100)
        val reasons = legacyReasons + v16.reasons + v19.reasons +
            v22.reasons +
            IndicatorReason(
            "Score Hisab",
            "Ager $legacyScore · v1.6 ${v16.score} · " +
                "v1.9 ${v19.score} · v2.2 ${v22.score} · Final $finalScore",
            finalScore.compareTo(0),
            "Ager indicator ${((1.0 - w) * 100).toInt()}% + v1.6 " +
                "indicator ${(w * 2.0 / 3.0 * 100).toInt()}% + v1.9 " +
                "indicator ${(w / 6.0 * 100).toInt()}% + v2.2 " +
                "indicator ${(w / 6.0 * 100).toInt()}% miliye final " +
                "score. Dol gula ulta bolle score kome — Sure% " +
                "confidence, win guarantee na."
        )
        return finalScore to reasons
    }

    fun analyze(
        pair: TradingPair,
        timeframe: Timeframe,
        serverLabel: String,
        candles: List<Candle>,
        config: QuantConfig,
        mtfCandles: Map<Timeframe, List<Candle>> = emptyMap(),
        highSureMode: Boolean = false,
        highSureThreshold: Int = 62
    ): AdvancedAnalysis {
        val (mainScore, reasons) = scoreCandles(candles, config)
        val price = candles.lastOrNull()?.close ?: 0.0

        // Multi-timeframe confluence: main 60%, bakira 40%
        val mtfScores = mtfCandles.mapValues { (_, c) -> scoreCandles(c, config).first }
        val combined = if (mtfScores.isEmpty()) {
            mainScore
        } else {
            val mtfAvg = mtfScores.values.average()
            (mainScore * 0.6 + mtfAvg * 0.4).toInt().coerceIn(-100, 100)
        }

        // Auto Decision: indicator (MTF) 60% + chart structure 40%
        val chartStructure = ChartStructureAnalyzer.analyze(candles)
        val decision = autoDecision(
            combined, chartStructure.chartScore,
            highSureMode = highSureMode,
            highSureThreshold = highSureThreshold,
            recentFlipScore = RecentFlip.fromCandles(candles)
        )
        val finalScore = decision.finalScore
        // v2.5: direction score diye, take gate Sure threshold-e
        val direction = when (decision.directionSignal) {
            QuotexSignal.CALL -> Direction.UP
            QuotexSignal.PUT -> Direction.DOWN
            QuotexSignal.WAIT -> Direction.NEUTRAL
        }
        val confidence = decision.confidencePct
        val signal = when {
            finalScore >= 55 -> SignalType.STRONG_BUY
            finalScore >= 18 -> SignalType.BUY
            finalScore <= -55 -> SignalType.STRONG_SELL
            finalScore <= -18 -> SignalType.SELL
            else -> SignalType.NEUTRAL
        }

        val atr = Indicators.atr(candles)
        val (support, resistance) = Indicators.supportResistance(candles)
        val bullish = direction != Direction.DOWN

        val entryLow: Double
        val entryHigh: Double
        val stopLoss: Double
        val tp1: Double
        val tp2: Double
        val invalidation: Double
        if (bullish) {
            entryLow = price - 0.35 * atr
            entryHigh = price + 0.15 * atr
            stopLoss = minOf(price - 1.5 * atr, support - 0.2 * atr)
                .coerceAtMost(price - 0.8 * atr)
            tp1 = price + 2.0 * atr
            tp2 = maxOf(price + 3.5 * atr, resistance)
            invalidation = stopLoss
        } else {
            entryLow = price - 0.15 * atr
            entryHigh = price + 0.35 * atr
            stopLoss = maxOf(price + 1.5 * atr, resistance + 0.2 * atr)
                .coerceAtLeast(price + 0.8 * atr)
            tp1 = price - 2.0 * atr
            tp2 = minOf(price - 3.5 * atr, support)
            invalidation = stopLoss
        }
        val risk = abs(price - stopLoss).coerceAtLeast(1e-9)
        val reward = abs(tp1 - price)
        val rr = reward / risk

        val suggestedRisk = when {
            confidence >= 75 && rr >= 1.5 -> 1.5
            confidence >= 65 -> 1.0
            confidence >= 55 -> 0.5
            else -> 0.25
        }

        return AdvancedAnalysis(
            pair = pair,
            timeframe = timeframe,
            serverLabel = serverLabel,
            price = price,
            direction = direction,
            confidencePct = confidence,
            score = finalScore,
            signal = signal,
            entryLow = entryLow,
            entryHigh = entryHigh,
            stopLoss = stopLoss,
            takeProfit1 = tp1,
            takeProfit2 = tp2,
            riskReward = rr,
            invalidationLevel = invalidation,
            suggestedRiskPct = suggestedRisk,
            support = support,
            resistance = resistance,
            trendStructure = Indicators.trendStructure(candles),
            reasons = reasons,
            mtfScores = mtfScores,
            indicatorScore = combined,
            chartScore = chartStructure.chartScore,
            autoBreakdown = decision.breakdownBangla + " " + chartStructure.noteBangla,
            updatedAtMs = System.currentTimeMillis()
        )
    }
}
