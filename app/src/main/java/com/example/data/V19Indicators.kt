package com.example.data

import java.util.Locale
import kotlin.math.abs

/**
 * v1.9 notun indicator: MFI, Aroon, Donchian, Keltner, Vortex, TRIX.
 * Shob real candle hisab, fake kichu na. Score-e chhoto weight
 * (mot score-er ~10%) jeno ager calibration/bias fix na vange.
 * Prottek score BUY/SELL soman sujog rekhe sajano (mirror test ache):
 * upore jawar jor jemon, niche jawar jor-o temon — ek dike jhuke na.
 * Sure% confidence score, win guarantee na.
 */
data class V19Result(
    /** -100..100 normalized score. */
    val score: Int,
    val reasons: List<IndicatorReason>
)

object V19Indicators {

    private fun fmt(v: Double, d: Int = 2) =
        String.format(Locale.US, "%.${d}f", v)

    private fun biasOf(score: Double) = when {
        score > 0.4 -> 1
        score < -0.4 -> -1
        else -> 0
    }

    // ---------- MFI (Money Flow Index, 14) ----------
    /** Volume na thakle null — fake volume banano hoy na. */
    fun mfi(candles: List<Candle>, period: Int = 14): Double? {
        if (candles.size < period + 1) return null
        val window = candles.takeLast(period + 1)
        if (window.any { it.volume <= 0.0 }) return null
        var posFlow = 0.0
        var negFlow = 0.0
        for (i in 1 until window.size) {
            val tp = (window[i].high + window[i].low + window[i].close) / 3.0
            val prevTp =
                (window[i - 1].high + window[i - 1].low +
                    window[i - 1].close) / 3.0
            val flow = tp * window[i].volume
            when {
                tp > prevTp -> posFlow += flow
                tp < prevTp -> negFlow += flow
            }
        }
        if (posFlow + negFlow == 0.0) return 50.0
        if (negFlow == 0.0) return 100.0
        if (posFlow == 0.0) return 0.0
        return 100.0 - 100.0 / (1.0 + posFlow / negFlow)
    }

    // ---------- Aroon (25) ----------
    /** Return: Aroon Up to Aroon Down (0..100). */
    fun aroon(candles: List<Candle>, period: Int = 25): Pair<Double, Double> {
        if (candles.size < period + 1) return 50.0 to 50.0
        val window = candles.takeLast(period + 1)
        var highIdx = 0
        var lowIdx = 0
        for (i in window.indices) {
            if (window[i].high >= window[highIdx].high) highIdx = i
            if (window[i].low <= window[lowIdx].low) lowIdx = i
        }
        val daysSinceHigh = (window.size - 1 - highIdx).toDouble()
        val daysSinceLow = (window.size - 1 - lowIdx).toDouble()
        val up = (period - daysSinceHigh) / period * 100.0
        val down = (period - daysSinceLow) / period * 100.0
        return up to down
    }

    // ---------- Donchian Channel (20) ----------
    /** Channel-e price-er obosthan 0..1 (1 = uporer kinara). */
    fun donchianPosition(candles: List<Candle>, period: Int = 20): Double? {
        if (candles.size < period) return null
        val window = candles.takeLast(period)
        val high = window.maxOf { it.high }
        val low = window.minOf { it.low }
        if (high <= low) return null
        return ((candles.last().close - low) / (high - low))
            .coerceIn(0.0, 1.0)
    }

    // ---------- Keltner Channel (EMA20, ATR10 x2) ----------
    /** Mid theke price koto band dure: +1 = uporer band, -1 = nicher. */
    fun keltnerPosition(candles: List<Candle>): Double? {
        if (candles.size < 25) return null
        val closes = candles.map { it.close }
        val mid = Indicators.emaSeries(closes, 20).last()
        val atr = Indicators.atr(candles, 10)
        if (atr <= 0.0) return null
        return ((candles.last().close - mid) / (2.0 * atr))
            .coerceIn(-1.5, 1.5)
    }

    // ---------- Vortex (14) ----------
    /** Return: VI+ to VI-. */
    fun vortex(candles: List<Candle>, period: Int = 14): Pair<Double, Double> {
        if (candles.size < period + 1) return 1.0 to 1.0
        val window = candles.takeLast(period + 1)
        var vmPlus = 0.0
        var vmMinus = 0.0
        var trSum = 0.0
        for (i in 1 until window.size) {
            val c = window[i]
            val pc = window[i - 1]
            vmPlus += abs(c.high - pc.low)
            vmMinus += abs(c.low - pc.high)
            trSum += maxOf(
                c.high - c.low,
                abs(c.high - pc.close),
                abs(c.low - pc.close)
            )
        }
        if (trSum <= 0.0) return 1.0 to 1.0
        return (vmPlus / trSum) to (vmMinus / trSum)
    }

    // ---------- TRIX (15, triple EMA slope) ----------
    /** TRIX % change, ATR diye normalize kora score input. */
    fun trix(candles: List<Candle>, period: Int = 15): Double? {
        if (candles.size < period * 3) return null
        val closes = candles.map { it.close }
        val e1 = Indicators.emaSeries(closes, period)
        val e2 = Indicators.emaSeries(e1, period)
        val e3 = Indicators.emaSeries(e2, period)
        if (e3.size < 2 || e3[e3.size - 2] == 0.0) return null
        return (e3.last() - e3[e3.size - 2]) / e3[e3.size - 2] * 100.0
    }

    fun evaluate(candles: List<Candle>): V19Result {
        if (candles.size < 30) return V19Result(0, emptyList())
        val reasons = mutableListOf<IndicatorReason>()
        var raw = 0.0
        fun add(name: String, value: String, score: Double, note: String) {
            raw += score
            reasons.add(IndicatorReason(name, value, biasOf(score), note, IndicatorGroups.of(name)))
        }

        // MFI — volume thakle money flow, na thakle score 0 + sotyo note
        val mfiValue = mfi(candles)
        if (mfiValue == null) {
            add(
                "MFI (14)", "volume nai", 0.0,
                "Ei server-e volume nai, tai MFI hisab hoyni — " +
                    "fake volume banano hoyni, score-e jog hoyni."
            )
        } else {
            val score = ((mfiValue - 50.0) / 5.0).coerceIn(-10.0, 10.0)
            add("MFI (14)", fmt(mfiValue, 1), score, when {
                score > 0.4 ->
                    "MFI ${fmt(mfiValue, 0)} — kena takar jor beshi, " +
                        "upor dike chap ache."
                score < -0.4 ->
                    "MFI ${fmt(mfiValue, 0)} — becha takar jor beshi, " +
                        "niche dike chap ache."
                else -> "MFI majhkhane — money flow clear na."
            })
        }

        // Aroon — notun high/low kotodin age
        val (aroonUp, aroonDown) = aroon(candles)
        val aroonScore = ((aroonUp - aroonDown) / 10.0)
            .coerceIn(-10.0, 10.0)
        add(
            "Aroon (25)",
            "Up ${fmt(aroonUp, 0)} · Down ${fmt(aroonDown, 0)}",
            aroonScore, when {
                aroonScore > 0.4 ->
                    "Aroon Up beshi — notun high kache, trend upor dike."
                aroonScore < -0.4 ->
                    "Aroon Down beshi — notun low kache, trend niche dike."
                else -> "Aroon duita kachakachi — trend clear na."
            }
        )

        // Donchian — channel-er kon dike price
        val donchian = donchianPosition(candles)
        if (donchian == null) {
            add("Donchian (20)", "flat", 0.0,
                "Channel flat — Donchian diye dik bojha jay na.")
        } else {
            val score = ((donchian - 0.5) * 16.0).coerceIn(-8.0, 8.0)
            add(
                "Donchian (20)", "${fmt(donchian * 100, 0)}%",
                score, when {
                    score > 0.4 ->
                        "Price Donchian channel-er uporer dike — " +
                            "kenar jor beshi."
                    score < -0.4 ->
                        "Price Donchian channel-er nicher dike — " +
                            "bechar jor beshi."
                    else -> "Price channel-er majhkhane — dik clear na."
                }
            )
        }

        // Keltner — EMA band theke price koto dure
        val keltner = keltnerPosition(candles)
        if (keltner == null) {
            add("Keltner (20,2)", "—", 0.0,
                "Keltner hisab-er moto data nai, score-e jog hoyni.")
        } else {
            val score = (keltner * 8.0).coerceIn(-8.0, 8.0)
            add(
                "Keltner (20,2)", fmt(keltner),
                score, when {
                    score > 0.4 ->
                        "Price Keltner mid-er upore — trend upor dike, " +
                            "tobe band chhule ulta ghura-o hote pare."
                    score < -0.4 ->
                        "Price Keltner mid-er niche — trend niche dike, " +
                            "tobe band chhule ulta ghura-o hote pare."
                    else -> "Price Keltner mid-er kache — dik clear na."
                }
            )
        }

        // Vortex — upor/niche movement-er jor
        val (viPlus, viMinus) = vortex(candles)
        val vortexScore = ((viPlus - viMinus) * 40.0).coerceIn(-8.0, 8.0)
        add(
            "Vortex (14)",
            "VI+ ${fmt(viPlus)} · VI- ${fmt(viMinus)}",
            vortexScore, when {
                vortexScore > 0.4 ->
                    "Vortex VI+ beshi — upor movement-er jor beshi."
                vortexScore < -0.4 ->
                    "Vortex VI- beshi — niche movement-er jor beshi."
                else -> "Vortex duita soman — dik clear na."
            }
        )

        // TRIX — triple EMA slope, volatility diye mapkora
        val trixValue = trix(candles)
        val price = candles.last().close
        val atrPct = if (price > 0) {
            Indicators.atr(candles, 14) / price * 100.0
        } else 0.0
        if (trixValue == null || atrPct <= 0.0) {
            add("TRIX (15)", "—", 0.0,
                "TRIX hisab-er moto lomba data nai, score-e jog hoyni.")
        } else {
            val score = (trixValue / atrPct * 4.0).coerceIn(-8.0, 8.0)
            add(
                "TRIX (15)", "${fmt(trixValue, 4)}%",
                score, when {
                    score > 0.4 ->
                        "TRIX upore uthche — lomba trend upor dike."
                    score < -0.4 ->
                        "TRIX niche namche — lomba trend niche dike."
                    else -> "TRIX flat — lomba trend clear na."
                }
            )
        }

        // Normalize: max raw ~52, tai /0.52 diye -100..100.
        // Final score-e er weight matro ~10%, calibration thik thake.
        val normalized = (raw / 0.52).toInt().coerceIn(-100, 100)
        return V19Result(normalized, reasons)
    }
}
