package com.example.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Pure indicator functions — unit test kora jay, Android dependency nai. */
object Indicators {

    fun emaSeries(values: List<Double>, period: Int): List<Double> {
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

    fun smaSeries(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty() || period <= 0) return emptyList()
        val out = ArrayList<Double>(values.size)
        var sum = 0.0
        for (i in values.indices) {
            sum += values[i]
            if (i >= period) sum -= values[i - period]
            out.add(sum / min(i + 1, period))
        }
        return out
    }

    fun rsi(closes: List<Double>, period: Int = 14): Double {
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
        // v1.7 fix: flat market-e gain=loss=0 hole RSI 100 (overbought)
        // dhora hoto — sideways market-eo SELL dike score namto.
        if (gain == 0.0 && loss == 0.0) return 50.0
        if (loss == 0.0) return 100.0
        if (gain == 0.0) return 0.0
        return 100.0 - 100.0 / (1.0 + gain / loss)
    }

    data class MacdResult(
        val line: Double, val signal: Double, val histogram: Double,
        val histogramSeries: List<Double>
    )

    fun macd(closes: List<Double>): MacdResult {
        val ema12 = emaSeries(closes, 12)
        val ema26 = emaSeries(closes, 26)
        val lineSeries = ema12.indices.map { ema12[it] - ema26[it] }
        val signalSeries = emaSeries(lineSeries, 9)
        val hist = lineSeries.indices.map { lineSeries[it] - signalSeries[it] }
        return MacdResult(
            lineSeries.lastOrNull() ?: 0.0,
            signalSeries.lastOrNull() ?: 0.0,
            hist.lastOrNull() ?: 0.0,
            hist
        )
    }

    data class BollingerResult(
        val upper: List<Double>, val middle: List<Double>,
        val lower: List<Double>, val percentB: Double
    )

    fun bollinger(closes: List<Double>, period: Int = 20, mult: Double = 2.0): BollingerResult {
        val upper = ArrayList<Double>(closes.size)
        val middle = ArrayList<Double>(closes.size)
        val lower = ArrayList<Double>(closes.size)
        for (i in closes.indices) {
            val from = max(0, i - period + 1)
            val window = closes.subList(from, i + 1)
            val mean = window.average()
            val sd = sqrt(window.sumOf { (it - mean) * (it - mean) } / window.size)
            middle.add(mean); upper.add(mean + mult * sd); lower.add(mean - mult * sd)
        }
        val price = closes.lastOrNull() ?: 0.0
        val up = upper.lastOrNull() ?: price
        val lo = lower.lastOrNull() ?: price
        val percentB = if (up > lo) (price - lo) / (up - lo) else 0.5
        return BollingerResult(upper, middle, lower, percentB)
    }

    /** Stochastic %K (14) ar %D (3-period SMA of %K). */
    fun stochastic(candles: List<Candle>, period: Int = 14): Pair<Double, Double> {
        if (candles.size < period) return 50.0 to 50.0
        val ks = ArrayList<Double>()
        for (i in period - 1 until candles.size) {
            val window = candles.subList(i - period + 1, i + 1)
            val hh = window.maxOf { it.high }
            val ll = window.minOf { it.low }
            ks.add(if (hh > ll) (candles[i].close - ll) / (hh - ll) * 100.0 else 50.0)
        }
        val k = ks.last()
        val d = ks.takeLast(3).average()
        return k to d
    }

    fun atr(candles: List<Candle>, period: Int = 14): Double {
        if (candles.size < 2) return 0.0
        val trs = ArrayList<Double>()
        for (i in 1 until candles.size) {
            val c = candles[i]
            val pc = candles[i - 1].close
            trs.add(max(c.high - c.low, max(abs(c.high - pc), abs(c.low - pc))))
        }
        var atr = trs.take(min(period, trs.size)).average()
        for (i in min(period, trs.size) until trs.size) {
            atr = (atr * (period - 1) + trs[i]) / period
        }
        return atr
    }

    /** ADX (14) — trend koto shokto, direction na. */
    fun adx(candles: List<Candle>, period: Int = 14): Double {
        if (candles.size < period * 2) return 0.0
        val trs = ArrayList<Double>()
        val plusDm = ArrayList<Double>()
        val minusDm = ArrayList<Double>()
        for (i in 1 until candles.size) {
            val c = candles[i]
            val p = candles[i - 1]
            trs.add(max(c.high - c.low, max(abs(c.high - p.close), abs(c.low - p.close))))
            val upMove = c.high - p.high
            val downMove = p.low - c.low
            plusDm.add(if (upMove > downMove && upMove > 0) upMove else 0.0)
            minusDm.add(if (downMove > upMove && downMove > 0) downMove else 0.0)
        }
        fun wilder(values: List<Double>): List<Double> {
            val out = ArrayList<Double>()
            var sum = values.take(period).sum()
            out.add(sum)
            for (i in period until values.size) {
                sum = sum - sum / period + values[i]
                out.add(sum)
            }
            return out
        }
        val trS = wilder(trs)
        val plusS = wilder(plusDm)
        val minusS = wilder(minusDm)
        val dx = ArrayList<Double>()
        for (i in trS.indices) {
            if (trS[i] == 0.0) continue
            val plusDi = 100.0 * plusS[i] / trS[i]
            val minusDi = 100.0 * minusS[i] / trS[i]
            val denom = plusDi + minusDi
            if (denom > 0) dx.add(100.0 * abs(plusDi - minusDi) / denom)
        }
        if (dx.size < period) return dx.lastOrNull() ?: 0.0
        var adx = dx.take(period).average()
        for (i in period until dx.size) {
            adx = (adx * (period - 1) + dx[i]) / period
        }
        return adx
    }

    fun vwap(candles: List<Candle>): Double {
        var pv = 0.0
        var vol = 0.0
        for (c in candles) {
            val typical = (c.high + c.low + c.close) / 3.0
            pv += typical * c.volume
            vol += c.volume
        }
        return if (vol > 0) pv / vol else candles.lastOrNull()?.close ?: 0.0
    }

    /** OBV trend: sesh 20 candle-e OBV barche naki komche (-1..1 scaled). */
    fun obvTrend(candles: List<Candle>): Double {
        if (candles.size < 3) return 0.0
        val obv = ArrayList<Double>()
        var total = 0.0
        for (i in candles.indices) {
            if (i > 0) {
                total += when {
                    candles[i].close > candles[i - 1].close -> candles[i].volume
                    candles[i].close < candles[i - 1].close -> -candles[i].volume
                    else -> 0.0
                }
            }
            obv.add(total)
        }
        val window = obv.takeLast(20)
        val change = window.last() - window.first()
        val scale = candles.takeLast(20).sumOf { it.volume }.coerceAtLeast(1.0)
        return (change / scale).coerceIn(-1.0, 1.0)
    }

    /** Swing high/low theke nearest support ar resistance. */
    fun supportResistance(candles: List<Candle>, lookback: Int = 60): Pair<Double, Double> {
        val price = candles.lastOrNull()?.close ?: 0.0
        val window = candles.takeLast(lookback)
        val swingHighs = ArrayList<Double>()
        val swingLows = ArrayList<Double>()
        for (i in 2 until window.size - 2) {
            val c = window[i]
            if (c.high > window[i - 1].high && c.high > window[i - 2].high &&
                c.high > window[i + 1].high && c.high > window[i + 2].high
            ) swingHighs.add(c.high)
            if (c.low < window[i - 1].low && c.low < window[i - 2].low &&
                c.low < window[i + 1].low && c.low < window[i + 2].low
            ) swingLows.add(c.low)
        }
        val resistance = swingHighs.filter { it > price }.minOrNull()
            ?: window.maxOfOrNull { it.high } ?: price
        val support = swingLows.filter { it < price }.maxOrNull()
            ?: window.minOfOrNull { it.low } ?: price
        return support to resistance
    }

    /** HH/HL = uptrend, LH/LL = downtrend, na hole sideways. */
    fun trendStructure(candles: List<Candle>): String {
        val window = candles.takeLast(100)
        val highs = ArrayList<Double>()
        val lows = ArrayList<Double>()
        for (i in 2 until window.size - 2) {
            val c = window[i]
            if (c.high >= window[i - 1].high && c.high >= window[i + 1].high) highs.add(c.high)
            if (c.low <= window[i - 1].low && c.low <= window[i + 1].low) lows.add(c.low)
        }
        if (highs.size < 2 || lows.size < 2) return "SIDEWAYS"
        // Window-er prothom ordhek swing vs shesh ordhek swing average —
        // ekta candle-er noise-e structure ulta hobe na
        fun firstHalfAvg(list: List<Double>) =
            list.take((list.size / 2).coerceAtLeast(1)).average()
        fun lastHalfAvg(list: List<Double>) =
            list.takeLast((list.size / 2).coerceAtLeast(1)).average()
        val hh = lastHalfAvg(highs) > firstHalfAvg(highs)
        val hl = lastHalfAvg(lows) > firstHalfAvg(lows)
        val lh = lastHalfAvg(highs) < firstHalfAvg(highs)
        val ll = lastHalfAvg(lows) < firstHalfAvg(lows)
        return when {
            hh && hl -> "UPTREND (HH/HL)"
            lh && ll -> "DOWNTREND (LH/LL)"
            else -> "SIDEWAYS"
        }
    }
}
