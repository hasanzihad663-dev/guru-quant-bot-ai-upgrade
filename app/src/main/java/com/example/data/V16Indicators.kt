package com.example.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sqrt

/**
 * v1.6 notun indicator engine — shob real candle hisab, fake kichu na.
 * Prottek indicator score-e ongsho ney ar Roman Bangla karon dey.
 * Score normalize kora: onek indicator ek dike geleo Sure% akash
 * chhube na (68% sure vul howar por calibration kora hoyeche).
 * Sure% mane confidence, win guarantee na.
 */
data class V16Result(
    /** -100..100 normalized score. */
    val score: Int,
    val reasons: List<IndicatorReason>
)

object V16Indicators {

    private fun fmt(v: Double, d: Int = 2) = String.format(Locale.US, "%.${d}f", v)
    private fun biasOf(score: Double) = when {
        score > 0.4 -> 1
        score < -0.4 -> -1
        else -> 0
    }

    // ---------- Supertrend (ATR 10, multiplier 3) ----------
    /** Return: trend direction (+1/-1) to supertrend line value. */
    fun supertrend(candles: List<Candle>, period: Int = 10, mult: Double = 3.0): Pair<Int, Double> {
        if (candles.size < period + 2) return 0 to (candles.lastOrNull()?.close ?: 0.0)
        var atr = Indicators.atr(candles.take(period + 1), period)
        var upper = Double.MAX_VALUE
        var lower = -Double.MAX_VALUE
        var trend = 1
        var line = candles[period].close
        for (i in period + 1 until candles.size) {
            val c = candles[i]
            val pc = candles[i - 1].close
            val tr = max(c.high - c.low, max(abs(c.high - pc), abs(c.low - pc)))
            atr = (atr * (period - 1) + tr) / period
            val mid = (c.high + c.low) / 2.0
            val basicUpper = mid + mult * atr
            val basicLower = mid - mult * atr
            upper = if (basicUpper < upper || pc > upper) basicUpper else upper
            lower = if (basicLower > lower || pc < lower) basicLower else lower
            trend = when {
                c.close > upper -> 1
                c.close < lower -> -1
                else -> trend
            }
            line = if (trend == 1) lower else upper
        }
        return trend to line
    }

    // ---------- Ichimoku Cloud (9/26/52) ----------
    data class IchimokuResult(
        val tenkan: Double, val kijun: Double,
        val senkouA: Double, val senkouB: Double, val chikouAbove: Boolean
    )

    private fun midPoint(candles: List<Candle>, period: Int, endExclusive: Int = candles.size): Double {
        val from = max(0, endExclusive - period)
        val w = candles.subList(from, endExclusive)
        if (w.isEmpty()) return candles.lastOrNull()?.close ?: 0.0
        return (w.maxOf { it.high } + w.minOf { it.low }) / 2.0
    }

    fun ichimoku(candles: List<Candle>): IchimokuResult {
        val price = candles.lastOrNull()?.close ?: 0.0
        if (candles.size < 30) return IchimokuResult(price, price, price, price, false)
        val tenkan = midPoint(candles, 9)
        val kijun = midPoint(candles, 26)
        // Cloud ekhonkar jaygay = 26 candle age hisab kora Senkou
        val shiftEnd = max(27, candles.size - 26)
        val senkouA = (midPoint(candles, 9, shiftEnd) + midPoint(candles, 26, shiftEnd)) / 2.0
        val senkouB = midPoint(candles, 52, shiftEnd)
        val chikouRef = candles[max(0, candles.size - 27)].close
        return IchimokuResult(tenkan, kijun, senkouA, senkouB, price > chikouRef)
    }

    // ---------- Parabolic SAR ----------
    /** Return: direction (+1/-1) to SAR value. */
    fun parabolicSar(candles: List<Candle>): Pair<Int, Double> {
        if (candles.size < 5) return 0 to (candles.lastOrNull()?.close ?: 0.0)
        var up = candles[1].close >= candles[0].close
        var sar = if (up) candles[0].low else candles[0].high
        var ep = if (up) candles[0].high else candles[0].low
        var af = 0.02
        for (i in 1 until candles.size) {
            val c = candles[i]
            sar = sar + af * (ep - sar)
            if (up) {
                sar = min(sar, min(candles[i - 1].low, if (i > 1) candles[i - 2].low else candles[i - 1].low))
                if (c.high > ep) { ep = c.high; af = min(0.2, af + 0.02) }
                if (c.low < sar) { up = false; sar = ep; ep = c.low; af = 0.02 }
            } else {
                sar = max(sar, max(candles[i - 1].high, if (i > 1) candles[i - 2].high else candles[i - 1].high))
                if (c.low < ep) { ep = c.low; af = min(0.2, af + 0.02) }
                if (c.high > sar) { up = true; sar = ep; ep = c.high; af = 0.02 }
            }
        }
        return (if (up) 1 else -1) to sar
    }

    // ---------- CCI (20) ----------
    fun cci(candles: List<Candle>, period: Int = 20): Double {
        if (candles.size < period) return 0.0
        val tp = candles.takeLast(period).map { (it.high + it.low + it.close) / 3.0 }
        val mean = tp.average()
        val meanDev = tp.sumOf { abs(it - mean) } / period
        if (meanDev == 0.0) return 0.0
        return (tp.last() - mean) / (0.015 * meanDev)
    }

    // ---------- Williams %R (14) ----------
    fun williamsR(candles: List<Candle>, period: Int = 14): Double {
        if (candles.size < period) return -50.0
        val w = candles.takeLast(period)
        val hh = w.maxOf { it.high }
        val ll = w.minOf { it.low }
        if (hh <= ll) return -50.0
        return (hh - candles.last().close) / (hh - ll) * -100.0
    }

    // ---------- Fibonacci retracement (shesh boro swing) ----------
    data class FibResult(val level618: Double, val level500: Double, val level382: Double, val upSwing: Boolean)

    fun fibonacci(candles: List<Candle>, lookback: Int = 80): FibResult {
        val w = candles.takeLast(lookback)
        val hiIdx = w.indices.maxByOrNull { w[it].high } ?: 0
        val loIdx = w.indices.minByOrNull { w[it].low } ?: 0
        val hi = w[hiIdx].high
        val lo = w[loIdx].low
        val range = hi - lo
        val upSwing = loIdx < hiIdx // age low, pore high = up swing
        return if (upSwing) {
            FibResult(hi - 0.618 * range, hi - 0.5 * range, hi - 0.382 * range, true)
        } else {
            FibResult(lo + 0.618 * range, lo + 0.5 * range, lo + 0.382 * range, false)
        }
    }

    // ---------- Classic Pivot Points (ager din/period-er HLC) ----------
    data class PivotResult(val pivot: Double, val r1: Double, val s1: Double, val r2: Double, val s2: Double)

    fun pivotPoints(candles: List<Candle>): PivotResult {
        // Shesh 24 candle-ke ager period dhore pivot (intraday proxy,
        // note-e bola thake) — real H/L/C thekei hisab.
        val w = candles.dropLast(1).takeLast(24).ifEmpty { candles }
        val h = w.maxOf { it.high }
        val l = w.minOf { it.low }
        val c = w.last().close
        val p = (h + l + c) / 3.0
        return PivotResult(p, 2 * p - l, 2 * p - h, p + (h - l), p - (h - l))
    }

    // ---------- Heikin Ashi ----------
    fun heikinAshi(candles: List<Candle>): List<Candle> {
        val out = ArrayList<Candle>(candles.size)
        var prevOpen = 0.0
        var prevClose = 0.0
        candles.forEachIndexed { i, c ->
            val haClose = (c.open + c.high + c.low + c.close) / 4.0
            val haOpen = if (i == 0) (c.open + c.close) / 2.0 else (prevOpen + prevClose) / 2.0
            val haHigh = max(c.high, max(haOpen, haClose))
            val haLow = min(c.low, min(haOpen, haClose))
            out.add(Candle(c.timestampSec, haOpen, haHigh, haLow, haClose, c.volume))
            prevOpen = haOpen; prevClose = haClose
        }
        return out
    }

    // ---------- Swing point helper ----------
    data class Swing(val index: Int, val price: Double, val isHigh: Boolean)

    fun swings(candles: List<Candle>, leftRight: Int = 2): List<Swing> {
        val out = mutableListOf<Swing>()
        for (i in leftRight until candles.size - leftRight) {
            val c = candles[i]
            var isHigh = true
            var isLow = true
            for (j in 1..leftRight) {
                if (candles[i - j].high >= c.high || candles[i + j].high > c.high) isHigh = false
                if (candles[i - j].low <= c.low || candles[i + j].low < c.low) isLow = false
            }
            if (isHigh) out.add(Swing(i, c.high, true))
            if (isLow) out.add(Swing(i, c.low, false))
        }
        return out
    }

    // ---------- Market Structure BOS / CHoCH ----------
    data class StructureResult(val score: Double, val label: String, val noteBangla: String)

    fun marketStructure(candles: List<Candle>): StructureResult {
        val sw = swings(candles.takeLast(90))
        val highs = sw.filter { it.isHigh }
        val lows = sw.filter { !it.isHigh }
        val price = candles.last().close
        if (highs.size < 2 || lows.size < 2) {
            return StructureResult(0.0, "Structure clear na", "Swing kom, BOS/CHoCH clear na — ei karone score deya hoyni.")
        }
        val lastHigh = highs.last().price
        val prevHigh = highs[highs.size - 2].price
        val lastLow = lows.last().price
        val prevLow = lows[lows.size - 2].price
        val hh = lastHigh > prevHigh
        val hl = lastLow > prevLow
        val lh = lastHigh < prevHigh
        val ll = lastLow < prevLow
        return when {
            price > lastHigh && hh -> StructureResult(9.0, "Bullish BOS",
                "Price ager swing high break koreche (BOS) — uptrend structure confirm.")
            price < lastLow && ll -> StructureResult(-9.0, "Bearish BOS",
                "Price ager swing low break koreche (BOS) — downtrend structure confirm.")
            hh && hl -> StructureResult(6.0, "HH/HL uptrend",
                "Higher High + Higher Low — buyer-ra structure dhore rekheche.")
            lh && ll -> StructureResult(-6.0, "LH/LL downtrend",
                "Lower High + Lower Low — seller-ra structure dhore rekheche.")
            lh && hl -> StructureResult(0.0, "Range / CHoCH opekkha",
                "High niche, low upore — range hocche, CHoCH (structure bodol) ekhono confirm na.")
            hh && ll -> StructureResult(0.0, "Expansion / CHoCH opekkha",
                "Dui dikei boro swing — volatility beshi, structure bodol confirm na.")
            else -> StructureResult(0.0, "Structure mixed", "Structure mixed, clear BOS/CHoCH nai.")
        }
    }

    // ---------- Smart Money: Order Block, Fair Value Gap, Liquidity Sweep ----------
    data class SmcResult(
        val orderBlockScore: Double, val orderBlockNote: String,
        val fvgScore: Double, val fvgNote: String,
        val sweepScore: Double, val sweepNote: String
    )

    fun smartMoney(candles: List<Candle>): SmcResult {
        val price = candles.last().close
        val atr = Indicators.atr(candles).coerceAtLeast(1e-9)
        val w = candles.takeLast(60)
        // Order Block: boro displacement candle-er ager ulta candle zone
        var obScore = 0.0
        var obNote = "Kache fresh order block nai — score deya hoyni."
        for (i in w.size - 3 downTo 1) {
            val c = w[i]
            val body = abs(c.close - c.open)
            if (body < 1.4 * atr) continue
            val prev = w[i - 1]
            if (c.close > c.open && prev.close < prev.open) {
                // Bullish OB zone = prev candle range; price zone-e firle support
                if (price in prev.low..(prev.high + 0.5 * atr)) {
                    obScore = 7.0
                    obNote = "Price bullish order block zone-e fireche — ekhan theke bounce-er somvabona."
                } else if (price > prev.high) {
                    obScore = 3.0
                    obNote = "Bullish order block niche support hisabe ache."
                }
                break
            }
            if (c.close < c.open && prev.close > prev.open) {
                if (price in (prev.low - 0.5 * atr)..prev.high) {
                    obScore = -7.0
                    obNote = "Price bearish order block zone-e fireche — ekhan theke niche namar somvabona."
                } else if (price < prev.low) {
                    obScore = -3.0
                    obNote = "Bearish order block upore resistance hisabe ache."
                }
                break
            }
        }
        // Fair Value Gap: 3-candle imbalance, ekhono fill hoyni emon sesh-ta
        var fvgScore = 0.0
        var fvgNote = "Open fair value gap nai — score deya hoyni."
        for (i in w.size - 1 downTo 2) {
            val a = w[i - 2]; val b = w[i - 1]; val c = w[i]
            if (a.high < c.low && b.close > b.open) {
                val filled = w.drop(i + 1).any { it.low <= a.high }
                if (!filled) {
                    fvgScore = if (price <= c.low + 0.3 * atr) 5.0 else 2.5
                    fvgNote = "Bullish fair value gap open ache — imbalance upor dike tanchhe (fill hoteo pare, sure na)."
                }
                break
            }
            if (a.low > c.high && b.close < b.open) {
                val filled = w.drop(i + 1).any { it.high >= a.low }
                if (!filled) {
                    fvgScore = if (price >= c.high - 0.3 * atr) -5.0 else -2.5
                    fvgNote = "Bearish fair value gap open ache — imbalance niche dike tanchhe (fill hoteo pare, sure na)."
                }
                break
            }
        }
        // Liquidity Sweep: swing high/low wick diye niye close fire asha
        var sweepScore = 0.0
        var sweepNote = "Sesh candle-e liquidity sweep dekha jayni."
        val recent = candles.takeLast(6)
        val prior = candles.dropLast(6).takeLast(40)
        if (prior.isNotEmpty()) {
            val priorHigh = prior.maxOf { it.high }
            val priorLow = prior.minOf { it.low }
            val sweptHigh = recent.any { it.high > priorHigh && it.close < priorHigh }
            val sweptLow = recent.any { it.low < priorLow && it.close > priorLow }
            when {
                sweptLow && !sweptHigh -> {
                    sweepScore = 7.0
                    sweepNote = "Nicher liquidity sweep hoye price fireche — stop hunt-er por bounce-er setup."
                }
                sweptHigh && !sweptLow -> {
                    sweepScore = -7.0
                    sweepNote = "Uporer liquidity sweep hoye price fireche — stop hunt-er por niche namar setup."
                }
                sweptHigh && sweptLow -> sweepNote = "Dui dikei sweep hoyeche — market confused, score deya hoyni."
            }
        }
        return SmcResult(obScore, obNote, fvgScore, fvgNote, sweepScore, sweepNote)
    }

    // ---------- Supply / Demand Zone ----------
    fun supplyDemand(candles: List<Candle>): Pair<Double, String> {
        val price = candles.last().close
        val atr = Indicators.atr(candles).coerceAtLeast(1e-9)
        val w = candles.takeLast(70)
        // Base (chhoto range) theke boro move ber hole zone
        for (i in w.size - 2 downTo 4) {
            val base = w.subList(i - 3, i)
            val baseRange = base.maxOf { it.high } - base.minOf { it.low }
            if (baseRange > 1.2 * atr) continue
            val move = w[i]
            if (abs(move.close - move.open) < 1.5 * atr) continue
            val zoneHigh = base.maxOf { it.high }
            val zoneLow = base.minOf { it.low }
            return if (move.close > move.open) {
                when {
                    price in zoneLow..(zoneHigh + 0.4 * atr) ->
                        7.0 to "Price demand zone-e fireche — ekhan theke kena ashte pare."
                    price > zoneHigh -> 2.5 to "Demand zone niche support hisabe ache."
                    else -> 0.0 to "Demand zone bhenge geche — score deya hoyni."
                }
            } else {
                when {
                    price in (zoneLow - 0.4 * atr)..zoneHigh ->
                        -7.0 to "Price supply zone-e fireche — ekhan theke becha ashte pare."
                    price < zoneLow -> -2.5 to "Supply zone upore resistance hisabe ache."
                    else -> 0.0 to "Supply zone bhenge geche — score deya hoyni."
                }
            }
        }
        return 0.0 to "Clear supply/demand zone paoa jayni — score deya hoyni."
    }

    // ---------- Auto Trendline (swing regression) ----------
    fun autoTrendline(candles: List<Candle>): Pair<Double, String> {
        val w = candles.takeLast(80)
        val sw = swings(w)
        val highs = sw.filter { it.isHigh }.takeLast(4)
        val lows = sw.filter { !it.isHigh }.takeLast(4)
        val price = candles.last().close
        val atr = Indicators.atr(candles).coerceAtLeast(1e-9)
        fun lineAt(points: List<Swing>, atIndex: Int): Double? {
            if (points.size < 2) return null
            val n = points.size
            val mx = points.sumOf { it.index.toDouble() } / n
            val my = points.sumOf { it.price } / n
            var num = 0.0; var den = 0.0
            points.forEach { num += (it.index - mx) * (it.price - my); den += (it.index - mx) * (it.index - mx) }
            if (den == 0.0) return null
            val slope = num / den
            return my + slope * (atIndex - mx)
        }
        val supportLine = lineAt(lows, w.size - 1)
        val resistanceLine = lineAt(highs, w.size - 1)
        var score = 0.0
        val notes = mutableListOf<String>()
        if (supportLine != null) {
            when {
                price < supportLine - 0.3 * atr -> { score -= 6; notes.add("support trendline bhenge niche") }
                abs(price - supportLine) <= 0.5 * atr -> { score += 4; notes.add("support trendline-er kache (bounce zone)") }
                else -> notes.add("support trendline-er upore")
            }
        }
        if (resistanceLine != null) {
            when {
                price > resistanceLine + 0.3 * atr -> { score += 6; notes.add("resistance trendline break kore upore") }
                abs(price - resistanceLine) <= 0.5 * atr -> { score -= 4; notes.add("resistance trendline-er kache (badha zone)") }
                else -> notes.add("resistance trendline-er niche")
            }
        }
        if (notes.isEmpty()) return 0.0 to "Trendline ankar moto swing nai — score deya hoyni."
        return score.coerceIn(-6.0, 6.0) to ("Auto trendline: " + notes.joinToString(", ") + ".")
    }

    // ---------- Breakout + Retest ----------
    fun breakoutRetest(candles: List<Candle>): Pair<Double, String> {
        if (candles.size < 40) return 0.0 to "Breakout check-er candle kom."
        val atr = Indicators.atr(candles).coerceAtLeast(1e-9)
        val prior = candles.dropLast(8).takeLast(50)
        val rangeHigh = prior.maxOf { it.high }
        val rangeLow = prior.minOf { it.low }
        val recent = candles.takeLast(8)
        val price = candles.last().close
        val brokeUp = recent.any { it.close > rangeHigh + 0.2 * atr }
        val brokeDown = recent.any { it.close < rangeLow - 0.2 * atr }
        return when {
            brokeUp && price >= rangeHigh - 0.3 * atr ->
                7.0 to "Resistance breakout + retest dhore rekheche — upor jaoar setup shokto."
            brokeUp && price < rangeHigh - 0.3 * atr ->
                -4.0 to "Breakout fail kore range-e fireche (fake breakout) — sabdhan."
            brokeDown && price <= rangeLow + 0.3 * atr ->
                -7.0 to "Support breakdown + retest dhore rekheche — niche namar setup shokto."
            brokeDown && price > rangeLow + 0.3 * atr ->
                4.0 to "Breakdown fail kore range-e fireche (fake breakdown) — bounce hote pare."
            else -> 0.0 to "Sesh candle-e clear breakout/retest nai."
        }
    }

    // ---------- Volume Spike ----------
    fun volumeSpike(candles: List<Candle>): Pair<Double, String> {
        val vols = candles.map { it.volume }
        if (vols.all { it <= 0.0 }) {
            return 0.0 to "Ei data source-e volume nai (forex) — volume spike score deya hoyni, fake volume banano hoyni."
        }
        val recent = candles.takeLast(3)
        val baseline = candles.dropLast(3).takeLast(30).map { it.volume }.average()
        if (baseline <= 0) return 0.0 to "Volume baseline nai."
        val ratio = recent.maxOf { it.volume } / baseline
        val last = candles.last()
        val dir = sign(last.close - last.open)
        return when {
            ratio >= 2.0 && dir > 0 -> 6.0 to "Volume spike (${fmt(ratio, 1)}x) green candle-e — kena jore hocche."
            ratio >= 2.0 && dir < 0 -> -6.0 to "Volume spike (${fmt(ratio, 1)}x) red candle-e — becha jore hocche."
            ratio >= 1.4 -> (2.5 * dir) to "Volume halka beshi (${fmt(ratio, 1)}x) — movement-e ongshogrohon barche."
            else -> 0.0 to "Volume spike nai (${fmt(ratio, 1)}x) — score deya hoyni."
        }
    }

    // ---------- Harmonic Pattern (approx) ----------
    fun harmonicPattern(candles: List<Candle>): Pair<Double, String> {
        val sw = swings(candles.takeLast(120), 3)
        // Alternating swing sequence banano
        val alt = mutableListOf<Swing>()
        for (s in sw) {
            if (alt.isEmpty() || alt.last().isHigh != s.isHigh) alt.add(s)
            else if ((s.isHigh && s.price > alt.last().price) || (!s.isHigh && s.price < alt.last().price)) {
                alt[alt.size - 1] = s
            }
        }
        if (alt.size < 5) return 0.0 to "Harmonic pattern-er moto 5 swing nai — score deya hoyni."
        val (x, a, b, c, d) = alt.takeLast(5)
        val xa = abs(a.price - x.price)
        val ab = abs(b.price - a.price)
        val bc = abs(c.price - b.price)
        val cd = abs(d.price - c.price)
        if (xa == 0.0 || ab == 0.0 || bc == 0.0) return 0.0 to "Harmonic hisab clear na."
        val abXa = ab / xa
        val bcAb = bc / ab
        val cdBc = cd / bc
        val bullish = !d.isHigh // D niche = bullish reversal zone
        val name = when {
            abXa in 0.55..0.68 && bcAb in 0.35..0.95 && cdBc in 1.1..1.7 -> "Gartley (approx)"
            abXa in 0.42..0.58 && bcAb in 0.35..0.95 && cdBc in 1.5..2.4 -> "Bat (approx)"
            abXa in 0.75..0.85 && bcAb in 0.35..0.95 && cdBc in 1.4..2.2 -> "Butterfly (approx)"
            else -> null
        }
        return if (name == null) {
            0.0 to "Clear harmonic pattern mile ni (approx hisab) — score deya hoyni."
        } else if (bullish) {
            4.0 to "$name bullish zone-e (D point) — reversal hote pare, approx hisab, sure na."
        } else {
            -4.0 to "$name bearish zone-e (D point) — reversal hote pare, approx hisab, sure na."
        }
    }

    // ---------- Elliott Wave (approx) ----------
    fun elliottWave(candles: List<Candle>): Pair<Double, String> {
        val sw = swings(candles.takeLast(120), 3)
        val alt = mutableListOf<Swing>()
        for (s in sw) {
            if (alt.isEmpty() || alt.last().isHigh != s.isHigh) alt.add(s)
            else if ((s.isHigh && s.price > alt.last().price) || (!s.isHigh && s.price < alt.last().price)) {
                alt[alt.size - 1] = s
            }
        }
        if (alt.size < 6) return 0.0 to "Elliott wave gonar moto swing nai — score deya hoyni."
        val pts = alt.takeLast(6).map { it.price }
        val legs = (1 until pts.size).map { pts[it] - pts[it - 1] }
        val upImpulse = legs[0] > 0 && legs[1] < 0 && legs[2] > 0 && legs[3] < 0 && legs[4] > 0 &&
            abs(legs[2]) >= abs(legs[0]) * 0.8
        val downImpulse = legs[0] < 0 && legs[1] > 0 && legs[2] < 0 && legs[3] > 0 && legs[4] < 0 &&
            abs(legs[2]) >= abs(legs[0]) * 0.8
        return when {
            upImpulse -> 3.0 to "Elliott approx: upor impulse wave (1-2-3-4-5) mone hocche — 5 number wave sesh hole correction ashte pare, approx hisab."
            downImpulse -> -3.0 to "Elliott approx: niche impulse wave mone hocche — sesh hole bounce ashte pare, approx hisab."
            else -> 0.0 to "Elliott wave structure clear na (approx) — score deya hoyni."
        }
    }

    // ---------- Pullback Entry + Confirmation Candle ----------
    fun pullbackAndConfirmation(candles: List<Candle>): Pair<Double, String> {
        val closes = candles.map { it.close }
        val ema21 = Indicators.emaSeries(closes, 21).last()
        val price = closes.last()
        val atr = Indicators.atr(candles).coerceAtLeast(1e-9)
        // v1.7: price EMA50-er kache thakle trend neutral — age soman/
        // kache holeo "downtrend" dhore -4 porto (flat-e SELL bias)
        val ema50 = Indicators.emaSeries(closes, 50).last()
        val trendDir = when {
            price > ema50 + 0.2 * atr -> 1
            price < ema50 - 0.2 * atr -> -1
            else -> 0
        }
        val trendUp = trendDir > 0
        val last = candles.last()
        val prev = candles[candles.size - 2]
        val lastBody = abs(last.close - last.open)
        val range = (last.high - last.low).coerceAtLeast(1e-9)
        var score = 0.0
        val notes = mutableListOf<String>()
        // Pullback: trend dike, price EMA21-er kache fireche
        val distEma = abs(price - ema21) / atr
        if (trendDir == 0) {
            notes.add("trend neutral (price EMA50-er kache) — pullback score na")
        } else if (distEma <= 0.6) {
            score += if (trendUp) 4.0 else -4.0
            notes.add(if (trendUp) "uptrend-e EMA21 pullback zone-e entry jayga" else "downtrend-e EMA21 pullback zone-e entry jayga")
        } else if (distEma > 2.5) {
            score += if (trendUp) -3.0 else 3.0
            notes.add("price EMA theke onek dure (extended) — chase korle vul hote pare")
        }
        // Confirmation candle: boro body + ager candle cover
        when {
            last.close > last.open && lastBody / range > 0.65 && last.close > prev.high -> {
                score += 4.0; notes.add("bullish confirmation candle (boro green body)")
            }
            last.close < last.open && lastBody / range > 0.65 && last.close < prev.low -> {
                score -= 4.0; notes.add("bearish confirmation candle (boro red body)")
            }
            lastBody / range < 0.25 -> notes.add("sesh candle doji-type — confirmation nai, next candle dekho")
            else -> notes.add("confirmation candle majhari")
        }
        return score.coerceIn(-7.0, 7.0) to ("Pullback/Confirmation: " + notes.joinToString(", ") + ".")
    }

    // ---------- Session + Killzone (UTC hisab) ----------
    data class SessionInfo(
        val nameBangla: String,
        /** 0 = durbol, 1 = majhari, 2 = shokto (London/NY/overlap). */
        val strength: Int,
        val killzone: Boolean,
        val noteBangla: String
    )

    fun sessionInfo(epochSec: Long): SessionInfo {
        val utcHour = ((epochSec / 3600) % 24).toInt()
        val london = utcHour in 8..16
        val newYork = utcHour in 13..21
        val asia = utcHour in 0..8
        val killzone = utcHour in 8..10 || utcHour in 13..15
        val (name, strength, note) = when {
            london && newYork -> Triple("London + New York overlap", 2,
                "Dui boro session ek sathe — movement sobcheye beshi thake, signal kaj korar somvabona valo.")
            london -> Triple("London session", 2,
                "London session cholche — forex/gold-e valo movement thake.")
            newYork -> Triple("New York session", 2,
                "New York session cholche — USD pair-e movement beshi thake.")
            asia -> Triple("Asia session", 1,
                "Asia session — movement kom thakte pare, signal durbol hote pare.")
            else -> Triple("Session bondho / rollover", 0,
                "Boro session bondho — market flat/spread beshi hote pare, sabdhan.")
        }
        return SessionInfo(
            name, strength, killzone,
            note + if (killzone) " Ekhon Killzone time (London/NY open-er prothom ghonta) — boro move shuru hote pare, alert thako." else ""
        )
    }

    // ---------- Data Quality / Stale Price ----------
    data class DataQuality(
        val staleSec: Long,
        val gapCount: Int,
        /** Score penalty (0..-20 dike apply hobe direction-er ulta na, confidence kombe). */
        val qualityPct: Int,
        val blockerBangla: String?,
        val noteBangla: String
    )

    fun dataQuality(candles: List<Candle>, timeframeSec: Long, nowEpochSec: Long): DataQuality {
        if (candles.isEmpty()) {
            return DataQuality(0, 0, 0, "Data nai — signal deya jabe na.", "Candle data nai.")
        }
        val lastTs = candles.last().timestampSec
        // Last candle ekhono forming thakte pare: candle shesh howar somoy theke stale hisab
        val candleEnd = lastTs + timeframeSec
        val stale = max(0L, nowEpochSec - candleEnd)
        var gaps = 0
        for (i in 1 until candles.size) {
            val diff = candles[i].timestampSec - candles[i - 1].timestampSec
            if (diff > timeframeSec * 2 + 30) gaps++
        }
        val badOhlc = candles.count {
            it.high < max(it.open, it.close) || it.low > min(it.open, it.close) || it.close <= 0
        }
        var quality = 100
        if (stale > timeframeSec) quality -= 15
        if (stale > timeframeSec * 3) quality -= 25
        if (stale > timeframeSec * 8) quality -= 25
        quality -= min(20, gaps * 4)
        quality -= min(30, badOhlc * 10)
        quality = quality.coerceIn(0, 100)
        val blocker = when {
            stale > max(180L, timeframeSec * 3) ->
                "Data stale: sesh candle ${stale / 60} minute purano — purano price diye signal deya hobe na, market bondho ba data bondho thakte pare."
            badOhlc > candles.size / 4 ->
                "Data quality kharap (onek candle-er OHLC mile na) — signal deya hobe na."
            else -> null
        }
        val note = buildString {
            append("Data quality $quality% · sesh candle ")
            append(if (stale <= timeframeSec) "fresh" else "${stale / 60} min purano")
            if (gaps > 0) append(" · $gaps gap ache")
            append(".")
        }
        return DataQuality(stale, gaps, quality, blocker, note)
    }

    // ---------- DXY Correlation ----------
    data class DxyResult(val correlation: Double, val score: Double, val noteBangla: String)

    /**
     * DXY candle diye correlation + DXY trend bias.
     * USD-base pair (USD/JPY, USD/CAD, USD/CHF) DXY-r sathe ek dike,
     * baki USD pair ulta dike jay — eta real somporko, tobuo
     * correlation hisab korei score deya hoy.
     */
    fun dxyBias(assetLabel: String, assetCandles: List<Candle>, dxyCandles: List<Candle>): DxyResult {
        if (dxyCandles.size < 30 || assetCandles.size < 30) {
            return DxyResult(0.0, 0.0, "DXY data porjapto nai — DXY score deya hoyni.")
        }
        val dxyByTs = dxyCandles.associateBy { it.timestampSec }
        val pairs = assetCandles.mapNotNull { c ->
            dxyByTs[c.timestampSec]?.let { c.close to it.close }
        }
        var corr = 0.0
        if (pairs.size >= 25) {
            val aRet = (1 until pairs.size).map { pairs[it].first / pairs[it - 1].first - 1 }
            val dRet = (1 until pairs.size).map { pairs[it].second / pairs[it - 1].second - 1 }
            corr = pearson(aRet, dRet)
        }
        val dxyCloses = dxyCandles.map { it.close }
        val dxyEma = Indicators.emaSeries(dxyCloses, 21).last()
        val dxyTrend = sign(dxyCloses.last() - dxyEma) // +1 USD shokto
        val usdBase = assetLabel.startsWith("USD/")
        val expected = if (usdBase) dxyTrend else -dxyTrend
        // Correlation jodi expected somporko na dekhay, score kom
        val corrFactor = when {
            pairs.size < 25 -> 0.5
            usdBase && corr > 0.2 -> 1.0
            !usdBase && corr < -0.2 -> 1.0
            abs(corr) <= 0.2 -> 0.4
            else -> 0.15
        }
        // v2.4: age DXY EMA21-er je dikei thakuk ±5 constant porto
        // — USD shokto thakle EUR/USD-te prottek scan-e -5 chap,
        // bounce BUY atke jeto. Ekhon DXY EMA theke koto dure
        // (ATR diye mapaa) tar upor score — kache thakle chhoto,
        // dure thakle boro, cap ±5-i. Dui dikei soman.
        val dxyAtr = Indicators.atr(dxyCandles).coerceAtLeast(1e-9)
        val dxyStretch = (abs(dxyCloses.last() - dxyEma) / dxyAtr)
            .coerceIn(0.0, 1.0)
        val score = expected * 5.0 * corrFactor * dxyStretch
        val note = "DXY ${if (dxyTrend > 0) "shokto (EMA21-er upore)" else "durbol (EMA21-er niche)"}" +
            (if (pairs.size >= 25) ", correlation ${fmt(corr)}" else ", correlation hisab-er moto mile jawa candle kom") +
            " — " + when {
                score > 0.4 -> "USD-er dik ei pair-ke upor dike support dicche."
                score < -0.4 -> "USD-er dik ei pair-ke niche dike chap dicche."
                else -> "DXY theke clear dik paoa jayni."
            }
        return DxyResult(corr, score, note)
    }

    fun pearson(x: List<Double>, y: List<Double>): Double {
        val n = min(x.size, y.size)
        if (n < 3) return 0.0
        val mx = x.take(n).average()
        val my = y.take(n).average()
        var num = 0.0; var dx = 0.0; var dy = 0.0
        for (i in 0 until n) {
            num += (x[i] - mx) * (y[i] - my)
            dx += (x[i] - mx) * (x[i] - mx)
            dy += (y[i] - my) * (y[i] - my)
        }
        val den = sqrt(dx * dy)
        return if (den == 0.0) 0.0 else (num / den).coerceIn(-1.0, 1.0)
    }

    // ---------- Candle Close Confirm / Expiry Match ----------
    fun candleCloseNote(timeframeSec: Long, nowEpochSec: Long): Pair<Int, String> {
        val into = (nowEpochSec % timeframeSec).toInt()
        val left = (timeframeSec - into).toInt()
        return left to when {
            left <= 5 -> "Candle close hote $left second baki — close confirm hole next candle-e entry nao."
            into <= 5 -> "Notun candle matro shuru — ager candle close confirm hoyeche, ekhon entry-r somoy."
            else -> "Candle-er majhkhane ($left second baki) — close confirm chara entry risk beshi, next candle porjonto opekkha valo."
        }
    }

    /**
     * v2.4 card entry time: kun somoy-e trade nibe chhoto kore.
     * Candle close baki second + ekhon nao / opekkha. Signal WAIT
     * hole opekkha-i bolbe. Sure% confidence, win guarantee na.
     */
    /** Countdown clear format: 45s, 1:47, 11:13 — 673s na. */
    fun countdownText(leftSec: Int): String {
        val s = leftSec.coerceAtLeast(0)
        return if (s < 60) "${s}s"
        else "${s / 60}:${(s % 60).toString().padStart(2, '0')}"
    }

    fun entryTimeText(
        signal: QuotexSignal,
        timeframeSec: Long,
        nowEpochSec: Long,
        directionSignal: QuotexSignal = QuotexSignal.WAIT,
        grade: String = ""
    ): String {
        val tf = timeframeSec.coerceAtLeast(1)
        val into = (nowEpochSec % tf).toInt()
        val left = (tf - into).toInt()
        // v8.4: card-e time clear — "⏱ 1:47 baki" (673s na),
        // card boro na korei. Sob obosthay countdown thakbe.
        val cd = "⏱ ${countdownText(left)} baki"
        return when {
            // v2.5: direction BUY/SELL kintu Sure threshold-er niche
            // — direction dekhabe, kintu ekhon nite baron clear.
            signal == QuotexSignal.WAIT &&
                directionSignal != QuotexSignal.WAIT ->
                "Strong na${if (grade.isNotEmpty()) " · $grade" else ""} · nio na · $cd"
            signal == QuotexSignal.WAIT ->
                "Opekkha · $cd"
            into <= 10 -> "✅ Ekhon nao${if (grade.isNotEmpty()) " · Grade $grade" else ""} · $cd"
            left <= 5 -> "Ekhon nao · $cd"
            else -> "$cd · close-e nao"
        }
    }

    fun expiryMatchNote(chosenSec: Int, suggestedSec: Int, atrPct: Double): Pair<Double, String> {
        return when {
            chosenSec == suggestedSec ->
                2.0 to "Expiry match: tomar expiry volatility-r sathe mileche."
            chosenSec < suggestedSec && atrPct < 0.03 ->
                -4.0 to "Expiry match na: market aste, eto chhoto expiry-te movement nao aste pare — boro expiry valo hobe."
            chosenSec > suggestedSec * 3 ->
                -2.0 to "Expiry match na: expiry onek boro, trend ulta jaoar somoy beshi — chhoto expiry valo hobe."
            else -> 0.0 to "Expiry motamuti thik ache."
        }
    }

    /** Shob v1.6 indicator ek sathe evaluate kore normalized score + karon. */
    fun evaluate(candles: List<Candle>): V16Result {
        if (candles.size < 30) return V16Result(0, emptyList())
        val price = candles.last().close
        val reasons = mutableListOf<IndicatorReason>()
        var raw = 0.0
        fun add(name: String, value: String, score: Double, note: String) {
            raw += score
            reasons.add(IndicatorReason(name, value, biasOf(score), note, IndicatorGroups.of(name)))
        }

        // Supertrend — v1.7: price line-er soman/kache hole neutral
        // (flat market-e initial direction theke bias ashto)
        val (stDir, stLine) = supertrend(candles)
        val atrForDeadband = Indicators.atr(candles)
        val stScore = if (abs(price - stLine) <= 0.1 * atrForDeadband) {
            0.0
        } else {
            stDir * 10.0
        }
        add("Supertrend (10,3)", fmt(stLine, 4), stScore, when {
            stScore > 0 -> "Supertrend green — price line-er upore, trend upor dike."
            stScore < 0 -> "Supertrend red — price line-er niche, trend niche dike."
            else -> "Price Supertrend line-er kache — direction clear na."
        })

        // Ichimoku
        val ich = ichimoku(candles)
        val cloudTop = max(ich.senkouA, ich.senkouB)
        val cloudBottom = min(ich.senkouA, ich.senkouB)
        val ichScore = when {
            price > cloudTop && ich.tenkan > ich.kijun -> 10.0
            price < cloudBottom && ich.tenkan < ich.kijun -> -10.0
            price > cloudTop -> 5.0
            price < cloudBottom -> -5.0
            else -> 0.0
        }
        add("Ichimoku Cloud", "Tenkan ${fmt(ich.tenkan, 4)} · Kijun ${fmt(ich.kijun, 4)} · Chikou ${if (ich.chikouAbove) "upore" else "niche"}", ichScore,
            when {
                price > cloudTop -> "Price Ichimoku cloud-er upore — bullish zone, cloud support."
                price < cloudBottom -> "Price Ichimoku cloud-er niche — bearish zone, cloud resistance."
                else -> "Price cloud-er vitore — trend clear na, range hote pare."
            })

        // Parabolic SAR — price SAR-er soman/kache hole neutral
        val (sarDir, sarVal) = parabolicSar(candles)
        val sarScore = if (abs(price - sarVal) <= 0.05 * atrForDeadband) {
            0.0
        } else {
            sarDir * 6.0
        }
        add("Parabolic SAR", fmt(sarVal, 4), sarScore, when {
            sarScore > 0 -> "SAR price-er niche — uptrend cholche."
            sarScore < 0 -> "SAR price-er upore — downtrend cholche."
            else -> "Price SAR-er kache — direction clear na."
        })

        // CCI — v1.7: cliff sorano. Age CCI>=200 hole +7 theke hothat
        // -5 hoto (uptrend-e BUY atke jeto). Ekhon continuous taper:
        // momentum score thake, extreme-e aste aste kome.
        val cciVal = cci(candles)
        val cciBase = (cciVal / 100.0 * 5.0).coerceIn(-7.0, 7.0)
        val cciScore = (cciBase + when {
            cciVal > 150 -> -min(6.0, (cciVal - 150) / 50.0 * 3.0)
            cciVal < -150 -> min(6.0, (-150 - cciVal) / 50.0 * 3.0)
            else -> 0.0
        }).coerceIn(-7.0, 7.0)
        add("CCI (20)", fmt(cciVal, 0), cciScore, when {
            cciVal >= 200 -> "CCI onek beshi (overbought) — upor momentum shokto, tobe ghure ashar risk-e score komano hoyeche."
            cciVal <= -200 -> "CCI onek kom (oversold) — niche momentum shokto, tobe bounce-er risk-e score komano hoyeche."
            cciVal > 100 -> "CCI bullish momentum dekhacche."
            cciVal < -100 -> "CCI bearish momentum dekhacche."
            else -> "CCI majhamajhi — clear momentum nai."
        })

        // Williams %R — v1.7: cliff sorano, continuous taper
        val wr = williamsR(candles)
        val wrBase = ((wr + 50.0) / 50.0 * 5.0).coerceIn(-6.0, 6.0)
        val wrScore = (wrBase + when {
            wr > -15 -> -(wr + 15) * 0.2
            wr < -85 -> (-85 - wr) * 0.2
            else -> 0.0
        }).coerceIn(-6.0, 6.0)
        add("Williams %R (14)", fmt(wr, 0), wrScore, when {
            wr >= -10 -> "Williams %R overbought zone-e — upor momentum shokto, sabdhan."
            wr <= -90 -> "Williams %R oversold zone-e — niche momentum shokto, bounce hote pare."
            wr > -50 -> "Williams %R upor ordheke — buyer-ra egiye."
            else -> "Williams %R niche ordheke — seller-ra egiye."
        })

        // Fibonacci
        val fib = fibonacci(candles)
        val atr = Indicators.atr(candles).coerceAtLeast(1e-9)
        val near618 = abs(price - fib.level618) <= 0.6 * atr
        val near500 = abs(price - fib.level500) <= 0.6 * atr
        // v1.7: flat market-e swing range pray 0 hole Fib level price-er
        // soman hoye icchamoto dike ±5 porto — range chhoto hole score na
        val fibRange = abs(fib.level618 - fib.level382)
        val fibScore = when {
            fibRange <= 0.3 * atr -> 0.0
            fib.upSwing && (near618 || near500) -> 5.0
            !fib.upSwing && (near618 || near500) -> -5.0
            fib.upSwing && price > fib.level382 -> 2.0
            !fib.upSwing && price < fib.level382 -> -2.0
            else -> 0.0
        }
        add("Fibonacci", "61.8% ${fmt(fib.level618, 4)} · 50% ${fmt(fib.level500, 4)}", fibScore, when {
            fibScore >= 5 -> "Price Fibonacci 50/61.8% support-e — pullback bounce-er jayga."
            fibScore <= -5 -> "Price Fibonacci 50/61.8% resistance-e — niche namar jayga."
            fibScore > 0 -> "Price Fib 38.2%-er upore — up swing shokto."
            fibScore < 0 -> "Price Fib 38.2%-er niche — down swing shokto."
            else -> "Price Fib level theke dure — clear signal nai."
        })

        // Pivot Points
        val piv = pivotPoints(candles)
        // v1.7: price pivot-er soman hole neutral (age -2.5 porto)
        val pivScore = when {
            price > piv.r1 -> 5.0
            price < piv.s1 -> -5.0
            price > piv.pivot -> 2.5
            price < piv.pivot -> -2.5
            else -> 0.0
        }
        add("Pivot Points", "P ${fmt(piv.pivot, 4)} · R1 ${fmt(piv.r1, 4)} · S1 ${fmt(piv.s1, 4)}", pivScore, when {
            price > piv.r1 -> "Price R1 pivot-er upore — bullish bias shokto."
            price < piv.s1 -> "Price S1 pivot-er niche — bearish bias shokto."
            price > piv.pivot -> "Price pivot-er upore — halka bullish bias."
            price < piv.pivot -> "Price pivot-er niche — halka bearish bias."
            else -> "Price pivot-er soman — neutral bias."
        })

        // Heikin Ashi — v1.7: green/red alada gonona. Age flat candle
        // (close==open) green na bole haGreen 0 hoye -7 porto.
        val ha = heikinAshi(candles).takeLast(5)
        val haGreen = ha.count { it.close > it.open }
        val haRed = ha.count { it.close < it.open }
        val haNet = haGreen - haRed
        val haScore = when {
            haNet >= 3 -> 7.0
            haNet <= -3 -> -7.0
            haNet == 1 || haNet == 2 -> 3.0
            haNet == -1 || haNet == -2 -> -3.0
            else -> 0.0
        }
        add("Heikin Ashi", "sesh 5-e $haGreen green · $haRed red", haScore, when {
            haNet >= 3 -> "Heikin Ashi por por green — trend upor dike smooth."
            haNet <= -3 -> "Heikin Ashi por por red — trend niche dike smooth."
            haNet == 0 -> "Heikin Ashi flat/mixed — trend clear na."
            else -> "Heikin Ashi mixed — trend durbol."
        })

        // Smart Money Concept
        val smc = smartMoney(candles)
        add("Smart Money: Order Block", fmt(price, 4), smc.orderBlockScore, smc.orderBlockNote)
        add("Smart Money: Fair Value Gap", "", smc.fvgScore, smc.fvgNote)
        add("Smart Money: Liquidity Sweep", "", smc.sweepScore, smc.sweepNote)

        // Market Structure BOS/CHoCH
        val structure = marketStructure(candles)
        add("Market Structure BOS/CHoCH", structure.label, structure.score, structure.noteBangla)

        // Auto Trendline
        val (tlScore, tlNote) = autoTrendline(candles)
        add("Auto Trendline", "", tlScore, tlNote)

        // Breakout + Retest
        val (brScore, brNote) = breakoutRetest(candles)
        add("Breakout + Retest", "", brScore, brNote)

        // Volume Spike
        val (volScore, volNote) = volumeSpike(candles)
        add("Volume Spike", "", volScore, volNote)

        // Harmonic + Elliott (approx, chhoto weight)
        val (harmScore, harmNote) = harmonicPattern(candles)
        add("Harmonic Pattern (approx)", "", harmScore, harmNote)
        val (ellScore, ellNote) = elliottWave(candles)
        add("Elliott Wave (approx)", "", ellScore, ellNote)

        // Supply/Demand
        val (sdScore, sdNote) = supplyDemand(candles)
        add("Supply/Demand Zone", "", sdScore, sdNote)

        // Pullback + Confirmation
        val (pbScore, pbNote) = pullbackAndConfirmation(candles)
        add("Pullback Entry + Confirmation", "", pbScore, pbNote)

        // Normalize: max raw ~118, tai /1.18 diye -100..100
        val normalized = (raw / 1.18).toInt().coerceIn(-100, 100)
        return V16Result(normalized, reasons)
    }
}

/**
 * Walk-forward backtest tuning: ager candle-ke fold-e vag kore,
 * prothom fold-gulote candidate weight profile test kore, shesh
 * fold-e validate kore. Lookahead nai. Past result future-er
 * guarantee na — note-e bola thake.
 */
object WalkForwardTuning {

    data class Profile(val nameBangla: String, val v16Weight: Double, val scoreThreshold: Int)

    val PROFILES = listOf(
        Profile("Balanced (ager indicator beshi weight)", 0.30, 18),
        Profile("Notun indicator beshi", 0.50, 18),
        Profile("Ager indicator beshi", 0.15, 18),
        Profile("Balanced + strict (kom signal)", 0.30, 28),
        Profile("Balanced + easy (beshi signal)", 0.30, 12)
    )

    data class TuningResult(
        val profile: Profile,
        val trades: Int,
        val wins: Int,
        val winRatePct: Double,
        val noteBangla: String
    )

    // v9.9 overfitting guard: choto sample diye tune na.
    const val MIN_CANDLES = 360
    const val MIN_TRAIN_TRADES = 30
    const val MIN_VALID_TRADES = 20

    fun tune(
        candles: List<Candle>,
        config: QuantConfig,
        expiryCandles: Int = 1,
        patterns: Boolean = true,
        divergence: Boolean = true,
        squeeze: Boolean = true
    ): TuningResult {
        val step = expiryCandles.coerceAtLeast(1)
        if (candles.size < MIN_CANDLES) {
            val p = PROFILES[0]
            return TuningResult(p, 0, 0, 0.0,
                "Walk-forward tuning OFF: candle ${candles.size} " +
                "(kompokkhe $MIN_CANDLES lagbe) — choto sample-e " +
                "overfit hobe bole default Balanced profile. " +
                "Past result future-er guarantee na.")
        }
        // v9.9 true out-of-sample: profile bachai SHUDHU train
        // fold diye, validation fold selection-e use hoy na
        // (age train*0.6+valid*0.4 chilo = validation leakage).
        // Backtest path live-er kachakachi: scoreParts/blend +
        // ChartStructure + RecentFlip + autoDecision.
        // Limitation: HTF/DXY/ScreenChart/journal blocker ekhane
        // nai, tai live result alada hote pare.
        val start = 220
        val indices = (start until candles.size - step step 2).toList()
        val splitAt = indices.size * 2 / 3
        data class Stat(var trades: Int = 0, var wins: Int = 0)
        val trainStats = PROFILES.associateWith { Stat() }
        val validStats = PROFILES.associateWith { Stat() }
        indices.forEachIndexed { pos, i ->
            val window = candles.subList(i - 219, i + 1)
            val (legacy, v16) = AnalysisEngine.scoreParts(
                window, config, patterns, divergence, squeeze)
            val chart = ChartStructureAnalyzer.analyze(window).chartScore
            val flip = RecentFlip.fromCandles(window)
            PROFILES.forEach { profile ->
                val ind = AnalysisEngine.blendScore(legacy, v16, profile.v16Weight)
                val d = autoDecision(ind, chart, recentFlipScore = flip)
                if (kotlin.math.abs(d.finalScore) >= profile.scoreThreshold &&
                    d.directionSignal != QuotexSignal.WAIT) {
                    val win = if (d.finalScore > 0)
                        candles[i + step].close > candles[i].close
                    else candles[i + step].close < candles[i].close
                    val stat = if (pos < splitAt) trainStats[profile]!!
                        else validStats[profile]!!
                    stat.trades++
                    if (win) stat.wins++
                }
            }
        }
        fun quality(s: Stat): Double {
            if (s.trades < MIN_TRAIN_TRADES) return -1.0
            return (s.wins + 5.0) / (s.trades + 10.0)
        }
        val best = PROFILES.maxByOrNull { quality(trainStats[it]!!) }
            ?: PROFILES[0]
        val train = trainStats[best]!!
        val valid = validStats[best]!!
        if (train.trades < MIN_TRAIN_TRADES || valid.trades < MIN_VALID_TRADES) {
            val p = PROFILES[0]
            return TuningResult(p, valid.trades, valid.wins,
                if (valid.trades > 0) valid.wins * 100.0 / valid.trades else 0.0,
                "Walk-forward tuning OFF: sample kom " +
                "(train ${train.trades} trade, validation ${valid.trades}; " +
                "lagbe $MIN_TRAIN_TRADES/$MIN_VALID_TRADES) — overfit " +
                "erate default Balanced profile. Guarantee na.")
        }
        val rate = valid.wins * 100.0 / valid.trades
        val note = "Walk-forward (train diye bachai, validation " +
            "out-of-sample): \"${best.nameBangla}\" profile — " +
            "validation-e ${valid.trades} trade, ${valid.wins} win " +
            "(${"%.0f".format(rate)}%). HTF/DXY/screen-chart " +
            "backtest-e nai bole live alada hote pare. " +
            "Past result, future win guarantee na."
        return TuningResult(best, valid.trades, valid.wins, rate, note)
    }
}
