package com.example.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * v8.3 Pattern Library — trade course + public pattern list research
 * theke 40ta candlestick pattern, real candle formula diye.
 * Bullish 20 + Bearish 20. Pic copy na, shudhu formula.
 * Ager 6ta (Bull/Bear Engulfing, Hammer, Shooting Star,
 * Morning/Evening Star) ekhanei ache, duplicate na.
 * Pattern ekai signal na: score capped (-18..18), baki analysis-er
 * sathe jog hoy. Win guarantee na.
 */
object V83PatternLibrary {

    val BULLISH = listOf(
        "Bullish Engulfing", "Hammer", "Morning Star", "Piercing",
        "Bullish Harami", "Tweezer Bottom", "Three White Soldiers",
        "Dragonfly Doji", "Inverted Hammer", "Bullish Marubozu",
        "Bullish Kicker", "Bullish Abandoned Baby", "Three Inside Up",
        "Three Outside Up", "Bullish Belt Hold", "Bullish Breakaway",
        "Ladder Bottom", "Matching Low", "Rising Three Methods",
        "Bullish Tasuki Gap"
    )
    val BEARISH = listOf(
        "Bearish Engulfing", "Shooting Star", "Evening Star", "Dark Cloud",
        "Bearish Harami", "Tweezer Top", "Three Black Crows",
        "Gravestone Doji", "Hanging Man", "Bearish Marubozu",
        "Bearish Kicker", "Bearish Abandoned Baby", "Three Inside Down",
        "Three Outside Down", "Bearish Belt Hold", "Bearish Breakaway",
        "Ladder Top", "Matching High", "Falling Three Methods",
        "Bearish Tasuki Gap"
    )
    const val TOTAL = 40
    const val SCORE_CAP = 18

    private fun body(c: Candle) = abs(c.close - c.open)
    private fun range(c: Candle) = max(c.high - c.low, 1e-12)
    private fun upper(c: Candle) = c.high - max(c.open, c.close)
    private fun lower(c: Candle) = min(c.open, c.close) - c.low
    private fun bull(c: Candle) = c.close > c.open
    private fun bear(c: Candle) = c.close < c.open
    private fun mid(c: Candle) = (c.open + c.close) / 2.0

    fun detect(candles: List<Candle>): Pair<Int, List<IndicatorReason>> {
        if (candles.size < 3) return 0 to emptyList()
        val reasons = mutableListOf<IndicatorReason>()
        var score = 0
        val last = candles.last()
        val prev = candles[candles.size - 2]
        val prev2 = candles[candles.size - 3]
        val avgBody = candles.takeLast(14).map { body(it) }.average()
            .coerceAtLeast(1e-12)
        val avgRange = candles.takeLast(14).map { range(it) }.average()
            .coerceAtLeast(1e-12)
        // Ager trend (pattern context): sesh 3 candle-er age close kothay chilo
        val priorDown = candles.size >= 6 &&
            candles[candles.size - 4].close < candles[candles.size - 6].close
        val priorUp = candles.size >= 6 &&
            candles[candles.size - 4].close > candles[candles.size - 6].close

        fun add(name: String, bias: Int, weight: Int, where: String, why: String) {
            score += bias * weight
            val dir = if (bias > 0) "BUY dike" else "SELL dike"
            reasons.add(IndicatorReason(
                "Pattern: $name", "$dir · $where", bias, why))
        }

        // ---- Bullish Engulfing / Bearish Engulfing ----
        if (bear(prev) && bull(last) && last.open <= prev.close &&
            last.close >= prev.open && body(last) > body(prev)
        ) add("Bullish Engulfing", 1, 10, "sesh candle",
            "Sesh sobuj candle ager lal candle-ke pura dheke felse — " +
                "buyer-ra jor kore dhukeche, upor jawar somvabona bare.")
        else if (bull(prev) && bear(last) && last.open >= prev.close &&
            last.close <= prev.open && body(last) > body(prev)
        ) add("Bearish Engulfing", -1, 10, "sesh candle",
            "Sesh lal candle ager sobuj candle-ke pura dheke felse — " +
                "seller-ra jor kore dhukeche, niche jawar somvabona bare.")

        // ---- Hammer / Hanging Man (same shape, context alada) ----
        val hammerShape = lower(last) >= 2.0 * body(last) &&
            upper(last) <= 0.6 * body(last) &&
            body(last) >= 0.15 * avgBody && body(last) > 0.1 * range(last)
        if (hammerShape && priorUp && bull(prev))
            add("Hanging Man", -1, 6, "sesh candle",
                "Up trend-er upore lomba niche wick — buyer-ra dhore rakhte " +
                    "parche na, niche ghurar sabdhan ingit.")
        else if (hammerShape)
            add("Hammer", 1, 7, "sesh candle",
                "Niche lomba wick — niche theke buyer-ra price tule eneche, " +
                    "bounce/upor jawar ingit.")

        // ---- Shooting Star / Inverted Hammer ----
        val starShape = upper(last) >= 2.0 * body(last) &&
            lower(last) <= 0.6 * body(last) &&
            body(last) >= 0.15 * avgBody && body(last) > 0.1 * range(last)
        if (starShape && priorDown && bear(prev))
            add("Inverted Hammer", 1, 6, "sesh candle",
                "Down trend-er niche upore lomba wick — buyer-ra upor " +
                    "test korche, ghure jawar ingit.")
        else if (starShape)
            add("Shooting Star", -1, 7, "sesh candle",
                "Upore lomba wick — upor theke seller-ra price namiye " +
                    "eneche, niche jawar ingit.")

        // ---- Morning / Evening Star ----
        if (bear(prev2) && body(prev2) >= avgBody &&
            body(prev) <= 0.4 * body(prev2) &&
            bull(last) && last.close >= mid(prev2)
        ) add("Morning Star", 1, 11, "sesh 3 candle",
            "Morning Star — niche theke ghure upor jawar shokto pattern.")
        if (bull(prev2) && body(prev2) >= avgBody &&
            body(prev) <= 0.4 * body(prev2) &&
            bear(last) && last.close <= mid(prev2)
        ) add("Evening Star", -1, 11, "sesh 3 candle",
            "Evening Star — upor theke ghure niche jawar shokto pattern.")

        // ---- Piercing / Dark Cloud ----
        if (bear(prev) && body(prev) >= avgBody && bull(last) &&
            last.open <= prev.close && last.close > mid(prev) &&
            last.close < prev.open
        ) add("Piercing", 1, 8, "sesh candle",
            "Piercing — lal candle-er majhkhaner upore sobuj close, " +
                "buyer-ra fire asche.")
        if (bull(prev) && body(prev) >= avgBody && bear(last) &&
            last.open >= prev.close && last.close < mid(prev) &&
            last.close > prev.open
        ) add("Dark Cloud", -1, 8, "sesh candle",
            "Dark Cloud — sobuj candle-er majhkhaner niche lal close, " +
                "seller-ra fire asche.")

        // ---- Bullish / Bearish Harami ----
        if (bear(prev) && body(prev) >= avgBody &&
            body(last) <= 0.5 * body(prev) &&
            max(last.open, last.close) <= prev.open &&
            min(last.open, last.close) >= prev.close
        ) add("Bullish Harami", 1, 6, "sesh candle",
            "Bullish Harami — boro lal-er bhitore chhoto candle, " +
                "seller-der jor komche.")
        if (bull(prev) && body(prev) >= avgBody &&
            body(last) <= 0.5 * body(prev) &&
            max(last.open, last.close) <= prev.close &&
            min(last.open, last.close) >= prev.open
        ) add("Bearish Harami", -1, 6, "sesh candle",
            "Bearish Harami — boro sobuj-er bhitore chhoto candle, " +
                "buyer-der jor komche.")

        // ---- Tweezer Bottom / Top ----
        if (bear(prev) && bull(last) &&
            abs(prev.low - last.low) <= 0.08 * avgRange &&
            lower(prev) + lower(last) >= 0.3 * avgRange
        ) add("Tweezer Bottom", 1, 7, "sesh 2 candle",
            "Tweezer Bottom — duibar ek-i niche theke ghureche, " +
                "support shokto.")
        if (bull(prev) && bear(last) &&
            abs(prev.high - last.high) <= 0.08 * avgRange &&
            upper(prev) + upper(last) >= 0.3 * avgRange
        ) add("Tweezer Top", -1, 7, "sesh 2 candle",
            "Tweezer Top — duibar ek-i upore atke geche, " +
                "resistance shokto.")

        // ---- Three White Soldiers / Three Black Crows ----
        if (bull(prev2) && bull(prev) && bull(last) &&
            prev.close > prev2.close && last.close > prev.close &&
            prev.open > prev2.open && prev.open < prev2.close &&
            last.open > prev.open && last.open < prev.close &&
            upper(last) <= 0.3 * body(last) &&
            body(last) >= 0.5 * avgBody
        ) add("Three White Soldiers", 1, 9, "sesh 3 candle",
            "Three White Soldiers — por por 3 sobuj, buyer-ra " +
                "step by step upore uthche.")
        if (bear(prev2) && bear(prev) && bear(last) &&
            prev.close < prev2.close && last.close < prev.close &&
            prev.open < prev2.open && prev.open > prev2.close &&
            last.open < prev.open && last.open > prev.close &&
            lower(last) <= 0.3 * body(last) &&
            body(last) >= 0.5 * avgBody
        ) add("Three Black Crows", -1, 9, "sesh 3 candle",
            "Three Black Crows — por por 3 lal, seller-ra " +
                "step by step niche namche.")

        // ---- Dragonfly / Gravestone Doji ----
        if (body(last) <= 0.1 * range(last) &&
            lower(last) >= 0.7 * range(last) &&
            upper(last) <= 0.1 * range(last) &&
            range(last) >= 0.5 * avgRange
        ) add("Dragonfly Doji", 1, 7, "sesh candle",
            "Dragonfly Doji — niche giyeo close upore, buyer-ra " +
                "niche theke tule eneche.")
        if (body(last) <= 0.1 * range(last) &&
            upper(last) >= 0.7 * range(last) &&
            lower(last) <= 0.1 * range(last) &&
            range(last) >= 0.5 * avgRange
        ) add("Gravestone Doji", -1, 7, "sesh candle",
            "Gravestone Doji — upore giyeo close niche, seller-ra " +
                "upor theke namiye eneche.")

        // ---- Bullish / Bearish Marubozu ----
        if (bull(last) && body(last) >= 0.9 * range(last) &&
            body(last) >= avgBody
        ) add("Bullish Marubozu", 1, 8, "sesh candle",
            "Bullish Marubozu — wick pray nai, puro candle buyer-der " +
                "dokhole, jor shokto.")
        if (bear(last) && body(last) >= 0.9 * range(last) &&
            body(last) >= avgBody
        ) add("Bearish Marubozu", -1, 8, "sesh candle",
            "Bearish Marubozu — wick pray nai, puro candle seller-der " +
                "dokhole, jor shokto.")

        // ---- Extra 20 (public pattern list research, formula) ----
        // Kicker: gap diye ulta dike shokto candle, body overlap nai
        if (bear(prev) && bull(last) && last.open >= prev.open &&
            body(last) >= avgBody && body(prev) >= 0.5 * avgBody
        ) add("Bullish Kicker", 1, 11, "sesh candle",
            "Bullish Kicker — gap diye sobuj, mon bodle geche, " +
                "upor jawar shokto ingit.")
        if (bull(prev) && bear(last) && last.open <= prev.open &&
            body(last) >= avgBody && body(prev) >= 0.5 * avgBody
        ) add("Bearish Kicker", -1, 11, "sesh candle",
            "Bearish Kicker — gap diye lal, mon bodle geche, " +
                "niche jawar shokto ingit.")

        // Abandoned Baby: majhe doji, dui dike gap
        if (bear(prev2) && body(prev) <= 0.1 * range(prev) &&
            prev.high < prev2.low && bull(last) && last.low > prev.high &&
            last.close >= mid(prev2)
        ) add("Bullish Abandoned Baby", 1, 12, "sesh 3 candle",
            "Bullish Abandoned Baby — doji alada gap-e, niche theke " +
                "shokto ghura.")
        if (bull(prev2) && body(prev) <= 0.1 * range(prev) &&
            prev.low > prev2.high && bear(last) && last.high < prev.low &&
            last.close <= mid(prev2)
        ) add("Bearish Abandoned Baby", -1, 12, "sesh 3 candle",
            "Bearish Abandoned Baby — doji alada gap-e, upor theke " +
                "shokto ghura.")

        // Three Inside Up/Down: harami + confirmation
        if (bear(prev2) && body(prev2) >= avgBody &&
            body(prev) <= 0.5 * body(prev2) &&
            max(prev.open, prev.close) <= prev2.open &&
            min(prev.open, prev.close) >= prev2.close &&
            bull(last) && last.close > prev2.open
        ) add("Three Inside Up", 1, 10, "sesh 3 candle",
            "Three Inside Up — harami confirm holo, buyer-ra jitche.")
        if (bull(prev2) && body(prev2) >= avgBody &&
            body(prev) <= 0.5 * body(prev2) &&
            max(prev.open, prev.close) <= prev2.close &&
            min(prev.open, prev.close) >= prev2.open &&
            bear(last) && last.close < prev2.open
        ) add("Three Inside Down", -1, 10, "sesh 3 candle",
            "Three Inside Down — harami confirm holo, seller-ra jitche.")

        // Three Outside Up/Down: engulfing + confirmation
        if (candles.size >= 4) {
            val p3 = candles[candles.size - 4]
            if (bear(p3) && bull(prev2) && prev2.open <= p3.close &&
                prev2.close >= p3.open && bull(last) &&
                last.close > prev2.close
            ) add("Three Outside Up", 1, 10, "sesh 3 candle",
                "Three Outside Up — engulfing confirm holo, upor jor.")
            if (bull(p3) && bear(prev2) && prev2.open >= p3.close &&
                prev2.close <= p3.open && bear(last) &&
                last.close < prev2.close
            ) add("Three Outside Down", -1, 10, "sesh 3 candle",
                "Three Outside Down — engulfing confirm holo, niche jor.")
        }

        // Belt Hold: open ek prante, lomba body ulta dike
        if (bull(last) && lower(last) <= 0.05 * range(last) &&
            body(last) >= 0.75 * range(last) && body(last) >= avgBody &&
            upper(last) > 0.05 * range(last)
        ) add("Bullish Belt Hold", 1, 7, "sesh candle",
            "Bullish Belt Hold — niche theke shuru kore shokto sobuj.")
        if (bear(last) && upper(last) <= 0.05 * range(last) &&
            body(last) >= 0.75 * range(last) && body(last) >= avgBody &&
            lower(last) > 0.05 * range(last)
        ) add("Bearish Belt Hold", -1, 7, "sesh candle",
            "Bearish Belt Hold — upor theke shuru kore shokto lal.")

        // Breakaway (5 candle): gap, 3ta slide, gap-e fire close
        if (candles.size >= 5) {
            val c = candles.takeLast(5)
            if (bear(c[0]) && c[1].high < c[0].low &&
                c[2].close < c[1].close && c[3].close < c[2].close &&
                bull(c[4]) && c[4].close > c[1].high
            ) add("Bullish Breakaway", 1, 10, "sesh 5 candle",
                "Bullish Breakaway — niche neme gap-e fire elo, ghura.")
            if (bull(c[0]) && c[1].low > c[0].high &&
                c[2].close > c[1].close && c[3].close > c[2].close &&
                bear(c[4]) && c[4].close < c[1].low
            ) add("Bearish Breakaway", -1, 10, "sesh 5 candle",
                "Bearish Breakaway — upore uthe gap-e fire elo, ghura.")

            // Rising/Falling Three Methods (5 candle continuation)
            if (bull(c[0]) && body(c[0]) >= avgBody &&
                c[1].close < c[0].close && c[2].close < c[0].close &&
                c[3].close < c[0].close &&
                minOf(c[1].low, c[2].low, c[3].low) > c[0].open &&
                bull(c[4]) && c[4].close > c[0].close
            ) add("Rising Three Methods", 1, 9, "sesh 5 candle",
                "Rising Three Methods — birotir por upor trend abar shuru.")
            if (bear(c[0]) && body(c[0]) >= avgBody &&
                c[1].close > c[0].close && c[2].close > c[0].close &&
                c[3].close > c[0].close &&
                maxOf(c[1].high, c[2].high, c[3].high) < c[0].open &&
                bear(c[4]) && c[4].close < c[0].close
            ) add("Falling Three Methods", -1, 9, "sesh 5 candle",
                "Falling Three Methods — birotir por niche trend abar shuru.")
        }

        // Ladder Bottom/Top: 3ta ek dike, chhoto, ulta shokto
        if (candles.size >= 5) {
            val c = candles.takeLast(5)
            if (bear(c[0]) && bear(c[1]) && bear(c[2]) &&
                c[1].close < c[0].close && c[2].close < c[1].close &&
                body(c[3]) <= 0.4 * avgBody && bull(c[4]) &&
                c[4].close > c[3].high && c[4].open > c[3].close
            ) add("Ladder Bottom", 1, 9, "sesh 5 candle",
                "Ladder Bottom — namte namte sheshe sobuj ghura.")
            if (bull(c[0]) && bull(c[1]) && bull(c[2]) &&
                c[1].close > c[0].close && c[2].close > c[1].close &&
                body(c[3]) <= 0.4 * avgBody && bear(c[4]) &&
                c[4].close < c[3].low && c[4].open < c[3].close
            ) add("Ladder Top", -1, 9, "sesh 5 candle",
                "Ladder Top — uthte uthte sheshe lal ghura.")
        }

        // Matching Low/High: ek-i close-e duibar theme
        if (bear(prev) && bear(last) &&
            abs(prev.close - last.close) <= 0.05 * avgRange &&
            body(prev) >= 0.5 * avgBody
        ) add("Matching Low", 1, 6, "sesh 2 candle",
            "Matching Low — ek-i niche duibar atke, support.")
        if (bull(prev) && bull(last) &&
            abs(prev.close - last.close) <= 0.05 * avgRange &&
            body(prev) >= 0.5 * avgBody
        ) add("Matching High", -1, 6, "sesh 2 candle",
            "Matching High — ek-i upore duibar atke, resistance.")

        // Tasuki Gap: gap, ulta candle gap-e dhuke kintu bhore na
        if (bull(prev) && prev.low > prev2.high && bear(last) &&
            last.close < prev.open && last.close > prev2.high
        ) add("Bullish Tasuki Gap", 1, 7, "sesh 3 candle",
            "Bullish Tasuki Gap — gap bhoreni, upor trend thakbe.")
        if (bear(prev) && prev.high < prev2.low && bull(last) &&
            last.close > prev.open && last.close < prev2.low
        ) add("Bearish Tasuki Gap", -1, 7, "sesh 3 candle",
            "Bearish Tasuki Gap — gap bhoreni, niche trend thakbe.")


        return score.coerceIn(-SCORE_CAP, SCORE_CAP) to reasons
    }
}
