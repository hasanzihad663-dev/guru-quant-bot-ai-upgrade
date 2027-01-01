package com.example.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * v2.2 notun indicator: VWAP Band, Volume Delta (order-flow proxy),
 * Liquidity Sweep (equal high/low), Squeeze Momentum (TTM style),
 * Hull MA, Fisher Transform, Elder Ray, KST, Coppock, WaveTrend,
 * TSI, DPO. Shob real candle hisab, fake kichu na.
 * Volume na thakle volume indicator score 0 + honest karon.
 * Score-e chhoto weight (mot score-er ~5%) jeno calibration/bias
 * na vange. Prottek score BUY/SELL soman sujog rekhe sajano
 * (mirror test ache). Sure% confidence score, win guarantee na.
 * Market structure BOS/CHoCH + SMC liquidity sweep ager V16-tei
 * ache — ekhane equal high/low sweep diye aro shokto kora holo.
 */
data class V22Result(
    /** -100..100 normalized score. */
    val score: Int,
    val reasons: List<IndicatorReason>
)

object V22Indicators {

    private fun fmt(v: Double, d: Int = 2) =
        String.format(Locale.US, "%.${d}f", v)

    private fun biasOf(score: Double) = when {
        score > 0.4 -> 1
        score < -0.4 -> -1
        else -> 0
    }

    private fun hasVolume(candles: List<Candle>, n: Int = 30): Boolean =
        candles.takeLast(n).any { it.volume > 0.0 }

    // ---------- VWAP Band (volume-weighted, ±1 sigma band) ----------
    /** Return: (price - VWAP) / bandWidth. Volume na thakle null. */
    fun vwapBandPosition(candles: List<Candle>, window: Int = 100): Double? {
        val w = candles.takeLast(window)
        if (w.size < 20 || w.none { it.volume > 0.0 }) return null
        var pv = 0.0
        var vol = 0.0
        for (c in w) {
            if (c.volume <= 0.0) continue
            val tp = (c.high + c.low + c.close) / 3.0
            pv += tp * c.volume
            vol += c.volume
        }
        if (vol <= 0.0) return null
        val vwap = pv / vol
        var variance = 0.0
        for (c in w) {
            if (c.volume <= 0.0) continue
            val tp = (c.high + c.low + c.close) / 3.0
            variance += c.volume * (tp - vwap) * (tp - vwap)
        }
        val sigma = sqrt(variance / vol)
        if (sigma <= 0.0) return null
        return ((candles.last().close - vwap) / sigma).coerceIn(-2.0, 2.0)
    }

    // ---------- Volume Delta / Order-flow proxy ----------
    /**
     * Proti candle-e volume-ke body direction diye vag kore delta:
     * close>open hole +volume*body/range, ulta hole negative.
     * Return -1..1 (delta / mot volume). Volume na thakle null —
     * eta asol order book na, candle theke proxy, note-e bola ache.
     */
    fun volumeDeltaRatio(candles: List<Candle>, window: Int = 30): Double? {
        val w = candles.takeLast(window)
        if (w.size < 10 || w.none { it.volume > 0.0 }) return null
        var delta = 0.0
        var total = 0.0
        for (c in w) {
            if (c.volume <= 0.0) continue
            val range = (c.high - c.low).coerceAtLeast(1e-12)
            val bodyRatio = ((c.close - c.open) / range).coerceIn(-1.0, 1.0)
            delta += c.volume * bodyRatio
            total += c.volume
        }
        if (total <= 0.0) return null
        return (delta / total).coerceIn(-1.0, 1.0)
    }

    // ---------- Liquidity Sweep (equal high/low) ----------
    /**
     * Sesh 3 candle-e ager 30 candle-er high wick diye niye close
     * vitore fire ele bearish sweep (-1), low sweep hole bullish (+1).
     * Dui dik hole 0. Ager SMC sweep-er upore extra confirm.
     */
    fun liquiditySweep(candles: List<Candle>): Int {
        if (candles.size < 40) return 0
        val prior = candles.dropLast(3).takeLast(30)
        val recent = candles.takeLast(3)
        val priorHigh = prior.maxOf { it.high }
        val priorLow = prior.minOf { it.low }
        if (priorHigh <= priorLow) return 0
        val sweptHigh = recent.any { it.high > priorHigh && it.close < priorHigh }
        val sweptLow = recent.any { it.low < priorLow && it.close > priorLow }
        return when {
            sweptLow && !sweptHigh -> 1
            sweptHigh && !sweptLow -> -1
            else -> 0
        }
    }

    // ---------- Squeeze Momentum (TTM style) ----------
    data class SqueezeResult(val squeezeOn: Boolean, val momentumAtr: Double)

    /**
     * Bollinger Band Keltner Channel-er vitore dhukle squeeze ON.
     * Momentum = close - (Donchian mid + SMA20)/2 er linreg value,
     * ATR diye normalize. Positive = upor momentum.
     */
    fun squeezeMomentum(candles: List<Candle>): SqueezeResult? {
        if (candles.size < 45) return null
        val closes = candles.map { it.close }
        val bb = Indicators.bollinger(closes, 20, 2.0)
        val sma20 = Indicators.smaSeries(closes, 20).last()
        val atr = Indicators.atr(candles, 20)
        if (atr <= 0.0) return null
        val kcUpper = sma20 + 1.5 * atr
        val kcLower = sma20 - 1.5 * atr
        // Bollinger upper/lower ber kora: %B theke ulta hisab na kore
        // sd diye soja hisab (bollinger() sudhu %B dey kina nirvor na)
        val window = closes.takeLast(20)
        val mean = window.average()
        val sd = sqrt(window.sumOf { (it - mean) * (it - mean) } / window.size)
        val bbUpper = mean + 2.0 * sd
        val bbLower = mean - 2.0 * sd
        val squeezeOn = bbUpper < kcUpper && bbLower > kcLower
        // Momentum series: sesh 20 candle-er delta linreg endpoint
        val deltas = (0 until 20).map { k ->
            val idx = candles.size - 20 + k
            val sub = candles.subList(idx - 19, idx + 1)
            val donchMid = (sub.maxOf { it.high } + sub.minOf { it.low }) / 2.0
            val sma = sub.map { it.close }.average()
            candles[idx].close - (donchMid + sma) / 2.0
        }
        // Linear regression endpoint value
        val n = deltas.size
        val xMean = (n - 1) / 2.0
        val yMean = deltas.average()
        var num = 0.0
        var den = 0.0
        for (i in deltas.indices) {
            num += (i - xMean) * (deltas[i] - yMean)
            den += (i - xMean) * (i - xMean)
        }
        val slope = if (den > 0) num / den else 0.0
        val endpoint = yMean + slope * ((n - 1) - xMean)
        return SqueezeResult(squeezeOn, (endpoint / atr).coerceIn(-2.0, 2.0))
    }

    // ---------- Hull Moving Average ----------
    private fun wma(values: List<Double>, period: Int): Double {
        if (values.size < period) return values.lastOrNull() ?: 0.0
        val w = values.takeLast(period)
        var num = 0.0
        var den = 0.0
        for (i in w.indices) {
            val weight = (i + 1).toDouble()
            num += w[i] * weight
            den += weight
        }
        return num / den
    }

    /** Hull MA series-er sesh value + slope (ATR-normalized score input). */
    fun hullMa(candles: List<Candle>, period: Int = 16): Pair<Double, Double>? {
        val closes = candles.map { it.close }
        if (closes.size < period * 2) return null
        val half = period / 2
        val sqrtP = sqrt(period.toDouble()).toInt().coerceAtLeast(2)
        fun hmaAt(endExclusive: Int): Double {
            val sub = closes.subList(0, endExclusive)
            val raw = (0 until sqrtP).map { k ->
                val s = sub.subList(0, sub.size - k)
                2.0 * wma(s, half) - wma(s, period)
            }.reversed()
            return wma(raw, sqrtP)
        }
        val now = hmaAt(closes.size)
        val prev = hmaAt(closes.size - 1)
        return now to (now - prev)
    }

    // ---------- Fisher Transform ----------
    /** Return Fisher value (pray -2..2), positive = upor momentum. */
    fun fisherTransform(candles: List<Candle>, period: Int = 10): Double? {
        if (candles.size < period + 5) return null
        var fisher = 0.0
        var prevX = 0.0
        val start = maxOf(period - 1, candles.size - 40)
        for (i in start until candles.size) {
            val window = candles.subList(i - period + 1, i + 1)
            val hh = window.maxOf { it.high }
            val ll = window.minOf { it.low }
            if (hh <= ll) continue
            val mid = (candles[i].high + candles[i].low) / 2.0
            val rawX = 2.0 * ((mid - ll) / (hh - ll)) - 1.0
            val x = (0.33 * rawX + 0.67 * prevX).coerceIn(-0.999, 0.999)
            prevX = x
            fisher = 0.5 * ln((1.0 + x) / (1.0 - x)) + 0.5 * fisher
        }
        return fisher.coerceIn(-2.5, 2.5)
    }

    // ---------- Elder Ray ----------
    /** Return (bullPower, bearPower) ATR-normalized. */
    fun elderRay(candles: List<Candle>): Pair<Double, Double>? {
        if (candles.size < 30) return null
        val closes = candles.map { it.close }
        val ema13 = Indicators.emaSeries(closes, 13).last()
        val atr = Indicators.atr(candles, 14)
        if (atr <= 0.0) return null
        val last = candles.last()
        return ((last.high - ema13) / atr) to ((last.low - ema13) / atr)
    }

    // ---------- KST (Know Sure Thing) ----------
    /** Return (KST - signal) % point-e. */
    fun kstDiff(candles: List<Candle>): Double? {
        val closes = candles.map { it.close }
        if (closes.size < 60) return null
        fun rocSeries(period: Int): List<Double> =
            closes.indices.map { i ->
                if (i < period || closes[i - period] == 0.0) 0.0
                else (closes[i] - closes[i - period]) / closes[i - period] * 100.0
            }
        fun smaOf(values: List<Double>, period: Int): List<Double> =
            Indicators.smaSeries(values, period)
        val rcma1 = smaOf(rocSeries(10), 10)
        val rcma2 = smaOf(rocSeries(15), 10)
        val rcma3 = smaOf(rocSeries(20), 10)
        val rcma4 = smaOf(rocSeries(30), 15)
        val kst = closes.indices.map { i ->
            rcma1[i] + 2.0 * rcma2[i] + 3.0 * rcma3[i] + 4.0 * rcma4[i]
        }
        val signal = smaOf(kst, 9)
        return kst.last() - signal.last()
    }

    // ---------- Coppock Curve ----------
    /** WMA(10) of ROC(14)+ROC(11); return value + slope sign input. */
    fun coppock(candles: List<Candle>): Pair<Double, Double>? {
        val closes = candles.map { it.close }
        if (closes.size < 45) return null
        fun roc(i: Int, period: Int): Double =
            if (i < period || closes[i - period] == 0.0) 0.0
            else (closes[i] - closes[i - period]) / closes[i - period] * 100.0
        val sums = closes.indices.map { i -> roc(i, 14) + roc(i, 11) }
        val now = wma(sums, 10)
        val prev = wma(sums.dropLast(1), 10)
        return now to (now - prev)
    }

    // ---------- WaveTrend (LazyBear style) ----------
    /** Return WT1 value (pray -100..100). */
    fun waveTrend(candles: List<Candle>): Double? {
        if (candles.size < 60) return null
        val ap = candles.map { (it.high + it.low + it.close) / 3.0 }
        val esa = Indicators.emaSeries(ap, 10)
        val d = Indicators.emaSeries(
            ap.indices.map { abs(ap[it] - esa[it]) }, 10
        )
        val ci = ap.indices.map { i ->
            if (d[i] <= 0.0) 0.0 else (ap[i] - esa[i]) / (0.015 * d[i])
        }
        val wt1 = Indicators.emaSeries(ci, 21)
        return wt1.last().coerceIn(-120.0, 120.0)
    }

    // ---------- TSI (True Strength Index) ----------
    /** Return TSI -100..100. */
    fun tsi(candles: List<Candle>): Double? {
        val closes = candles.map { it.close }
        if (closes.size < 60) return null
        val momentum = closes.indices.map { i ->
            if (i == 0) 0.0 else closes[i] - closes[i - 1]
        }
        val absMomentum = momentum.map { abs(it) }
        val doubleSmoothed = Indicators.emaSeries(
            Indicators.emaSeries(momentum, 25), 13
        )
        val doubleSmoothedAbs = Indicators.emaSeries(
            Indicators.emaSeries(absMomentum, 25), 13
        )
        val denom = doubleSmoothedAbs.last()
        if (denom <= 0.0) return null
        return (100.0 * doubleSmoothed.last() / denom).coerceIn(-100.0, 100.0)
    }

    // ---------- DPO (Detrended Price Oscillator) ----------
    /** Return DPO ATR-normalized: price vs displaced SMA. */
    fun dpo(candles: List<Candle>, period: Int = 20): Double? {
        val closes = candles.map { it.close }
        if (closes.size < period + 15) return null
        val displacement = period / 2 + 1
        val sma = Indicators.smaSeries(closes, period)
        val atr = Indicators.atr(candles, 14)
        if (atr <= 0.0) return null
        val refSma = sma[sma.size - 1 - displacement]
        return ((closes.last() - refSma) / atr).coerceIn(-2.0, 2.0)
    }

    /**
     * Renko: brick size = ATR(14). Sesh diker por por ek-mukhi
     * brick count (+ upor / - niche), cap ±4. Flat hole 0.
     */
    fun renkoTrend(candles: List<Candle>): Int? {
        if (candles.size < 40) return null
        val brick = Indicators.atr(candles, 14)
        if (brick <= 0.0) return null
        var anchor = candles.first().close
        var streak = 0
        var lastDir = 0
        for (c in candles.drop(1)) {
            val diff = c.close - anchor
            if (diff >= brick) {
                val bricks = (diff / brick).toInt()
                anchor += bricks * brick
                streak = if (lastDir == 1) streak + bricks else bricks
                lastDir = 1
            } else if (diff <= -brick) {
                val bricks = (-diff / brick).toInt()
                anchor -= bricks * brick
                streak = if (lastDir == -1) streak + bricks else bricks
                lastDir = -1
            }
        }
        if (lastDir == 0) return 0
        return (lastDir * streak).coerceIn(-4, 4)
    }

    fun evaluate(candles: List<Candle>): V22Result {
        if (candles.size < 30) return V22Result(0, emptyList())
        // Boro candle list-eo druto: sesh 220 candle-i jothesto
        val c = if (candles.size > 220) candles.takeLast(220) else candles
        val price = c.last().close
        val reasons = mutableListOf<IndicatorReason>()
        var raw = 0.0
        fun add(name: String, value: String, score: Double, note: String) {
            raw += score
            reasons.add(IndicatorReason(name, value, biasOf(score), note, IndicatorGroups.of(name)))
        }

        // VWAP Band — volume thakle, na thakle score 0 honest
        val vwapPos = vwapBandPosition(c)
        if (vwapPos == null) {
            add("VWAP Band", "volume nai", 0.0,
                "Ei data-te volume nai — VWAP band hisab hoyni, " +
                    "fake volume banano hoyni, score-e jog hoyni.")
        } else {
            val score = (vwapPos * 4.0).coerceIn(-8.0, 8.0)
            add("VWAP Band", fmt(vwapPos), score, when {
                score > 0.4 -> "Price VWAP-er upore — buyer-ra control-e ache."
                score < -0.4 -> "Price VWAP-er niche — seller-ra control-e ache."
                else -> "Price VWAP-er kache — dik clear na."
            })
        }

        // Volume Delta (order-flow proxy)
        val delta = volumeDeltaRatio(c)
        if (delta == null) {
            add("Volume Delta", "volume nai", 0.0,
                "Volume nai bole order-flow proxy hisab hoyni — " +
                    "score 0, fake delta banano hoyni.")
        } else {
            val score = (delta * 16.0).coerceIn(-8.0, 8.0)
            add("Volume Delta", fmt(delta), score, when {
                score > 0.4 -> "Volume delta positive — kena chap beshi " +
                    "(candle theke proxy, asol order book na)."
                score < -0.4 -> "Volume delta negative — becha chap beshi " +
                    "(candle theke proxy, asol order book na)."
                else -> "Volume delta soman — kena-becha balance."
            })
        }

        // Liquidity Sweep (equal high/low)
        val sweep = liquiditySweep(c)
        val sweepScore = sweep * 6.0
        add("Liquidity Sweep", when (sweep) {
            1 -> "low sweep"; -1 -> "high sweep"; else -> "nai"
        }, sweepScore, when (sweep) {
            1 -> "Nicher liquidity niye price fireche — bounce setup."
            -1 -> "Uporer liquidity niye price fireche — niche namar setup."
            else -> "Sesh candle-e clear liquidity sweep nai."
        })

        // Squeeze Momentum
        val squeeze = squeezeMomentum(c)
        if (squeeze == null) {
            add("Squeeze Momentum", "—", 0.0,
                "Squeeze hisab-er moto data nai, score-e jog hoyni.")
        } else {
            var score = (squeeze.momentumAtr * 5.0).coerceIn(-8.0, 8.0)
            if (squeeze.squeezeOn) score *= 0.7
            add("Squeeze Momentum",
                (if (squeeze.squeezeOn) "ON " else "OFF ") + fmt(squeeze.momentumAtr),
                score, when {
                    squeeze.squeezeOn ->
                        "Squeeze ON — volatility chapa, boro move ashte pare, " +
                            "dik ekhono confirm na bole score komano."
                    score > 0.4 -> "Squeeze momentum positive — upor chap."
                    score < -0.4 -> "Squeeze momentum negative — niche chap."
                    else -> "Squeeze momentum flat."
                })
        }

        // Hull MA
        val hull = hullMa(c)
        val atr = Indicators.atr(c, 14).coerceAtLeast(1e-9)
        if (hull == null) {
            add("Hull MA (16)", "—", 0.0,
                "Hull MA hisab-er moto data nai, score-e jog hoyni.")
        } else {
            val posScore = ((price - hull.first) / atr * 3.0).coerceIn(-5.0, 5.0)
            val slopeScore = (hull.second / atr * 6.0).coerceIn(-3.0, 3.0)
            val score = (posScore + slopeScore).coerceIn(-8.0, 8.0)
            add("Hull MA (16)", fmt(hull.first, 4), score, when {
                score > 0.4 -> "Price Hull MA-r upore, line-o uthche — trend upor."
                score < -0.4 -> "Price Hull MA-r niche, line-o namche — trend niche."
                else -> "Price Hull MA-r kache — dik clear na."
            })
        }

        // Fisher Transform
        val fisher = fisherTransform(c)
        if (fisher == null) {
            add("Fisher Transform", "—", 0.0,
                "Fisher hisab-er moto data nai, score-e jog hoyni.")
        } else {
            val score = (fisher * 4.0).coerceIn(-8.0, 8.0)
            add("Fisher Transform", fmt(fisher), score, when {
                score > 0.4 -> "Fisher positive — upor momentum."
                score < -0.4 -> "Fisher negative — niche momentum."
                else -> "Fisher flat — dik clear na."
            })
        }

        // Elder Ray
        val elder = elderRay(c)
        if (elder == null) {
            add("Elder Ray", "—", 0.0,
                "Elder Ray hisab-er moto data nai, score-e jog hoyni.")
        } else {
            val score = ((elder.first + elder.second) * 4.0).coerceIn(-8.0, 8.0)
            add("Elder Ray",
                "Bull ${fmt(elder.first)} · Bear ${fmt(elder.second)}",
                score, when {
                    score > 0.4 -> "Bull power beshi — buyer-ra shokto."
                    score < -0.4 -> "Bear power beshi — seller-ra shokto."
                    else -> "Bull/Bear power balance — dik clear na."
                })
        }

        // KST
        val kst = kstDiff(c)
        if (kst == null) {
            add("KST", "—", 0.0,
                "KST hisab-er moto lomba data nai, score-e jog hoyni.")
        } else {
            val score = (kst * 2.0).coerceIn(-8.0, 8.0)
            add("KST", fmt(kst), score, when {
                score > 0.4 -> "KST signal-er upore — lomba momentum upor."
                score < -0.4 -> "KST signal-er niche — lomba momentum niche."
                else -> "KST signal-er kache — dik clear na."
            })
        }

        // Coppock
        val coppock = coppock(c)
        if (coppock == null) {
            add("Coppock", "—", 0.0,
                "Coppock hisab-er moto lomba data nai, score-e jog hoyni.")
        } else {
            val score = (coppock.first * 0.8 + coppock.second * 2.0)
                .coerceIn(-8.0, 8.0)
            add("Coppock", fmt(coppock.first), score, when {
                score > 0.4 -> "Coppock positive/uthche — lomba trend upor."
                score < -0.4 -> "Coppock negative/namche — lomba trend niche."
                else -> "Coppock flat — dik clear na."
            })
        }

        // WaveTrend
        val wt = waveTrend(c)
        if (wt == null) {
            add("WaveTrend", "—", 0.0,
                "WaveTrend hisab-er moto data nai, score-e jog hoyni.")
        } else {
            val score = (wt / 12.0).coerceIn(-8.0, 8.0)
            add("WaveTrend", fmt(wt, 1), score, when {
                score > 0.4 -> "WaveTrend positive — upor momentum."
                score < -0.4 -> "WaveTrend negative — niche momentum."
                else -> "WaveTrend majhkhane — dik clear na."
            })
        }

        // TSI
        val tsiValue = tsi(c)
        if (tsiValue == null) {
            add("TSI", "—", 0.0,
                "TSI hisab-er moto data nai, score-e jog hoyni.")
        } else {
            val score = (tsiValue / 12.0).coerceIn(-8.0, 8.0)
            add("TSI", fmt(tsiValue, 1), score, when {
                score > 0.4 -> "TSI positive — trend momentum upor."
                score < -0.4 -> "TSI negative — trend momentum niche."
                else -> "TSI flat — dik clear na."
            })
        }

        // DPO
        val dpoValue = dpo(c)
        if (dpoValue == null) {
            add("DPO (20)", "—", 0.0,
                "DPO hisab-er moto data nai, score-e jog hoyni.")
        } else {
            val score = (dpoValue * 4.0).coerceIn(-8.0, 8.0)
            add("DPO (20)", fmt(dpoValue), score, when {
                score > 0.4 -> "DPO positive — cycle upor dike."
                score < -0.4 -> "DPO negative — cycle niche dike."
                else -> "DPO flat — cycle clear na."
            })
        }

        // v2.4 Renko Trend: ATR size brick, sesh brick gula ek dike
        // por por hole trend score. Mirror-safe (up brick +, down -).
        val renko = renkoTrend(c)
        if (renko == null) {
            add("Renko Trend", "—", 0.0,
                "Renko hisab-er moto data nai, score-e jog hoyni.")
        } else {
            val score = (renko * 2.0).coerceIn(-8.0, 8.0)
            add("Renko Trend", "${if (renko >= 0) "+" else ""}$renko brick",
                score, when {
                    score > 0.4 -> "Renko brick upor dike por por — trend upor."
                    score < -0.4 -> "Renko brick niche dike por por — trend niche."
                    else -> "Renko brick mixed — trend clear na."
                })
        }

        // Normalize: 13 indicator, max raw ~100 (sweep 6, baki 8 kore).
        // Final score-e weight matro ~5%, calibration thik thake.
        val normalized = (raw / 1.0).toInt().coerceIn(-100, 100)
        return V22Result(normalized, reasons)
    }
}
