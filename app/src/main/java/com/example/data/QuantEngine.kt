package com.example.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Original QuantEngine-er input/output same rekhe recreate kora.
 * Exact score weight original source chara jana jay na — eta clean equivalent.
 */
object QuantEngine {

    fun calculateEmaSeries(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty() || period <= 0) return emptyList()
        val k = 2.0 / (period + 1)
        val out = ArrayList<Double>(values.size)
        var ema = values.first()
        for (v in values) {
            ema = v * k + ema * (1 - k)
            out.add(ema)
        }
        return out
    }

    fun calculateRsi(closes: List<Double>, period: Int): Double {
        if (closes.size <= period) return 50.0
        var gain = 0.0
        var loss = 0.0
        for (i in 1..period) {
            val d = closes[i] - closes[i - 1]
            if (d >= 0) gain += d else loss -= d
        }
        gain /= period; loss /= period
        for (i in period + 1 until closes.size) {
            val d = closes[i] - closes[i - 1]
            gain = (gain * (period - 1) + max(d, 0.0)) / period
            loss = (loss * (period - 1) + max(-d, 0.0)) / period
        }
        if (loss == 0.0) return 100.0
        val rs = gain / loss
        return 100.0 - 100.0 / (1.0 + rs)
    }

    /** Triple of (upper, middle, lower) series, 20 period, 2 sigma. */
    fun calculateBollingerBands(
        closes: List<Double>,
        period: Int = 20,
        mult: Double = 2.0
    ): Triple<List<Double>, List<Double>, List<Double>> {
        val upper = ArrayList<Double>(closes.size)
        val middle = ArrayList<Double>(closes.size)
        val lower = ArrayList<Double>(closes.size)
        for (i in closes.indices) {
            val from = max(0, i - period + 1)
            val window = closes.subList(from, i + 1)
            val mean = window.average()
            val variance = window.sumOf { (it - mean) * (it - mean) } / window.size
            val sd = sqrt(variance)
            middle.add(mean)
            upper.add(mean + mult * sd)
            lower.add(mean - mult * sd)
        }
        return Triple(upper, middle, lower)
    }

    fun calculateAtr(candles: List<Candle>, period: Int = 14): Double {
        if (candles.size < 2) return 0.0
        val trs = ArrayList<Double>()
        for (i in 1 until candles.size) {
            val c = candles[i]
            val prevClose = candles[i - 1].close
            trs.add(
                max(
                    c.high - c.low,
                    max(abs(c.high - prevClose), abs(c.low - prevClose))
                )
            )
        }
        if (trs.isEmpty()) return 0.0
        var atr = trs.take(min(period, trs.size)).average()
        for (i in min(period, trs.size) until trs.size) {
            atr = (atr * (period - 1) + trs[i]) / period
        }
        return atr
    }

    private fun fmt(v: Double, digits: Int = 2): String =
        String.format(Locale.US, "%.${digits}f", v)

    fun analyze(
        pair: TradingPair,
        timeframe: Timeframe,
        candles: List<Candle>,
        ticker: TickerQuote?,
        config: QuantConfig,
        dataSource: String
    ): QuantSnapshot {
        val closes = candles.map { it.close }
        val price = ticker?.lastPrice?.takeIf { it > 0 } ?: closes.lastOrNull() ?: 0.0
        val open24 = ticker?.open24h ?: closes.firstOrNull() ?: price
        val change24 = if (open24 > 0) (price - open24) / open24 * 100.0 else 0.0

        val emaFastSeries = calculateEmaSeries(closes, config.emaFastPeriod)
        val emaSlowSeries = calculateEmaSeries(closes, config.emaSlowPeriod)
        val emaFast = emaFastSeries.lastOrNull() ?: price
        val emaSlow = emaSlowSeries.lastOrNull() ?: price
        val spreadPct = if (emaSlow != 0.0) (emaFast - emaSlow) / emaSlow * 100.0 else 0.0

        val prevFast = emaFastSeries.getOrNull(emaFastSeries.size - 2) ?: emaFast
        val prevSlow = emaSlowSeries.getOrNull(emaSlowSeries.size - 2) ?: emaSlow
        val crossState = when {
            prevFast <= prevSlow && emaFast > emaSlow -> "GOLDEN CROSS"
            prevFast >= prevSlow && emaFast < emaSlow -> "DEATH CROSS"
            spreadPct > 0.05 -> "BULLISH ALIGNED"
            spreadPct < -0.05 -> "BEARISH ALIGNED"
            else -> "FLAT"
        }

        val rsi = calculateRsi(closes, config.rsiPeriod)

        val ema12 = calculateEmaSeries(closes, 12)
        val ema26 = calculateEmaSeries(closes, 26)
        val macdSeries = ema12.indices.map { ema12[it] - ema26[it] }
        val macdSignalSeries = calculateEmaSeries(macdSeries, 9)
        val histSeries = macdSeries.indices.map { macdSeries[it] - macdSignalSeries[it] }
        val macdLine = macdSeries.lastOrNull() ?: 0.0
        val macdSignal = macdSignalSeries.lastOrNull() ?: 0.0
        val macdHist = histSeries.lastOrNull() ?: 0.0
        val prevHist = histSeries.getOrNull(histSeries.size - 2) ?: macdHist

        val (bbUpper, bbMiddle, bbLower) = calculateBollingerBands(closes)
        val up = bbUpper.lastOrNull() ?: price
        val lo = bbLower.lastOrNull() ?: price
        val percentB = if (up > lo) (price - lo) / (up - lo) else 0.5

        val atr = calculateAtr(candles, 14)
        val atrPct = if (price > 0) atr / price * 100.0 else 0.0

        // ---- Score (-100..100) ----
        var score = 0.0
        val reasons = mutableListOf<String>()

        // EMA trend (max ~35)
        score += (spreadPct * 18).coerceIn(-35.0, 35.0)
        when {
            crossState == "GOLDEN CROSS" -> {
                score += 12
                reasons.add("Short-term EMA(${config.emaFastPeriod}) crossed above EMA(${config.emaSlowPeriod}) — bullish momentum trigger.")
            }
            crossState == "DEATH CROSS" -> {
                score -= 12
                reasons.add("Short-term EMA(${config.emaFastPeriod}) crossed below EMA(${config.emaSlowPeriod}) — bearish breakdown trigger.")
            }
            spreadPct > 0.05 -> reasons.add(
                "Trend structure bullish: EMA spread +${fmt(spreadPct)}%, EMA(${config.emaFastPeriod}) holding slightly above EMA(${config.emaSlowPeriod})."
            )
            spreadPct < -0.05 -> reasons.add(
                "Trend structure bearish: EMA spread ${fmt(spreadPct)}%, EMA(${config.emaFastPeriod}) trading below EMA(${config.emaSlowPeriod})."
            )
            else -> reasons.add("EMA(${config.emaFastPeriod}) inside neutral band.")
        }

        // RSI (max ~25)
        when {
            rsi >= config.rsiOverbought -> {
                score -= 10
                reasons.add("RSI(${config.rsiPeriod}) ${fmt(rsi, 1)} — overbought exhaustion zone.")
            }
            rsi <= config.rsiOversold -> {
                score += 10
                reasons.add("RSI(${config.rsiPeriod}) ${fmt(rsi, 1)} — oversold rebound zone.")
            }
            else -> score += ((rsi - 50.0) / 50.0 * 18.0)
        }

        // MACD histogram (max ~25)
        val histNorm = if (price > 0) macdHist / price * 100.0 else 0.0
        score += (histNorm * 30).coerceIn(-25.0, 25.0)
        when {
            macdHist > 0 && macdHist >= prevHist ->
                reasons.add("MACD histogram expanding positive — upside impulse strengthening.")
            macdHist > 0 ->
                reasons.add("MACD remains positive though histogram momentum is cooling.")
            macdHist < 0 && macdHist <= prevHist ->
                reasons.add("MACD histogram deepening negative — downside pressure active.")
            macdHist < 0 ->
                reasons.add("MACD negative but bearish momentum is decelerating.")
        }

        // Bollinger %B (max ~15)
        score += ((percentB - 0.5) * 24).coerceIn(-15.0, 15.0)
        when {
            percentB >= 0.9 -> reasons.add("Price testing upper Bollinger Band (%B ${fmt(percentB)}).")
            percentB <= 0.1 -> reasons.add("Price hugging lower Bollinger Band (%B ${fmt(percentB)}).")
        }

        val finalScore = score.toInt().coerceIn(-100, 100)
        val signal = when {
            finalScore >= 55 -> SignalType.STRONG_BUY
            finalScore >= 20 -> SignalType.BUY
            finalScore <= -55 -> SignalType.STRONG_SELL
            finalScore <= -20 -> SignalType.SELL
            else -> SignalType.NEUTRAL
        }

        val bullishBias = finalScore >= 0
        val sl = if (bullishBias) price - 1.5 * atr else price + 1.5 * atr
        val tp1 = if (bullishBias) price + 2.0 * atr else price - 2.0 * atr
        val tp2 = if (bullishBias) price + 3.5 * atr else price - 3.5 * atr

        return QuantSnapshot(
            pair = pair,
            timeframe = timeframe,
            price = price,
            change24hPct = change24,
            high24h = ticker?.high24h ?: candles.maxOfOrNull { it.high } ?: price,
            low24h = ticker?.low24h ?: candles.minOfOrNull { it.low } ?: price,
            volume24h = ticker?.volume24h ?: candles.sumOf { it.volume },
            candles = candles,
            emaFast = emaFast,
            emaSlow = emaSlow,
            emaFastSeries = emaFastSeries,
            emaSlowSeries = emaSlowSeries,
            emaSpreadPct = spreadPct,
            emaCrossState = crossState,
            rsi14 = rsi,
            macdLine = macdLine,
            macdSignal = macdSignal,
            macdHistogram = macdHist,
            macdHistogramSeries = histSeries,
            bollingerPercentB = percentB,
            bbUpperSeries = bbUpper,
            bbMiddleSeries = bbMiddle,
            bbLowerSeries = bbLower,
            atr14 = atr,
            atrPct = atrPct,
            score = finalScore,
            signal = signal,
            reasons = reasons,
            suggestedStopLoss = sl,
            suggestedTakeProfit1 = tp1,
            suggestedTakeProfit2 = tp2,
            dataSource = dataSource,
            updatedAtMs = System.currentTimeMillis()
        )
    }
}
