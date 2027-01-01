package com.example.data

import kotlin.math.abs

/**
 * Auto Decision: Source 1 = live indicator engine (multi-timeframe),
 * Source 2 = chart structure (trend / support-resistance / candle pattern,
 * real candle data theke). Duto weighted miliye EKTA final decision.
 * Manual milano lage na. Conflict hole confidence kome / WAIT ase.
 */
data class ChartStructureResult(
    val chartScore: Int,
    val noteBangla: String
)

object ChartStructureAnalyzer {

    fun analyze(candles: List<Candle>): ChartStructureResult {
        if (candles.size < 30) {
            return ChartStructureResult(0, "Chart structure porar moto candle nai.")
        }
        val price = candles.last().close
        var score = 0.0
        val notes = mutableListOf<String>()

        // 1) Trend structure (HH/HL vs LH/LL)
        val structure = Indicators.trendStructure(candles)
        when {
            // v2.8: trend structure 30 -> 18 — HH/HL purano
            // swing diye hoy, direction atke rakhto.
            structure.startsWith("UPTREND") -> {
                score += 18; notes.add("trend upor (HH/HL)")
            }
            structure.startsWith("DOWNTREND") -> {
                score -= 18; notes.add("trend niche (LH/LL)")
            }
            else -> notes.add("trend sideways")
        }

        // 2) Support / Resistance position + breakout
        // v1.7: position weight komano (14 -> 8) — uptrend-e price
        // sobsomoy resistance-er kache thake bole age -14 diye BUY
        // atke jeto, downtrend-e ulta-ta. Trend structure-i main,
        // position sudhu halka sabdhanota. Flat range-e (range
        // ATR-er cheye chhoto) position hisab nirbhorjoggo na.
        val (support, resistance) = Indicators.supportResistance(candles)
        val range = (resistance - support).coerceAtLeast(1e-9)
        val atrForRange = Indicators.atr(candles).coerceAtLeast(1e-9)
        val posInRange = ((price - support) / range).coerceIn(0.0, 1.0)
        when {
            price > resistance -> {
                score += 22; notes.add("resistance break kore upore")
            }
            price < support -> {
                score -= 22; notes.add("support break kore niche")
            }
            range < 0.5 * atrForRange ->
                notes.add("range khub chhoto (flat) — position score na")
            posInRange < 0.18 -> {
                score += 8; notes.add("support-er kache (bounce zone)")
            }
            posInRange > 0.82 -> {
                score -= 8; notes.add("resistance-er kache (badha zone)")
            }
            posInRange > 0.55 -> {
                score += 4; notes.add("range-er upor ordheke")
            }
            posInRange < 0.45 -> {
                score -= 4; notes.add("range-er niche ordheke")
            }
        }

        // 3) Recent candle body dominance (shesh 5 candle)
        val recent = candles.takeLast(5)
        var bodyScore = 0.0
        // v2.9: sesh candle-er weight sobcheye beshi (2.0) —
        // buy candle ashle score druto ghore, sell candle-eo
        // ulta-ta. Weight jogfol 5.0-i ache, scale ek.
        // v9.9 last candle 40% -> 26% weight
        val bodyWeights = doubleArrayOf(0.7, 0.85, 1.0, 1.15, 1.3)
        recent.forEachIndexed { i, c ->
            val weight = bodyWeights.getOrElse(i) { 1.0 }
            val body = c.close - c.open
            val rangeC = (c.high - c.low).coerceAtLeast(1e-9)
            bodyScore += (body / rangeC) * weight
        }
        val bodyNorm = (bodyScore / 5.0 * 30).coerceIn(-30.0, 30.0)
        score += bodyNorm
        notes.add(
            when {
                bodyNorm >= 10 -> "recent candle green shokto"
                bodyNorm <= -10 -> "recent candle red shokto"
                else -> "recent candle mixed"
            }
        )

        // 4) Candle pattern: engulfing / pin bar (shesh candle)
        val last = candles.last()
        val prev = candles[candles.size - 2]
        val lastBody = abs(last.close - last.open)
        val prevBody = abs(prev.close - prev.open)
        val lastRange = (last.high - last.low).coerceAtLeast(1e-9)
        val lowerWick = minOf(last.open, last.close) - last.low
        val upperWick = last.high - maxOf(last.open, last.close)
        when {
            last.close > last.open && prev.close < prev.open &&
                lastBody > prevBody * 1.1 -> {
                score += 14; notes.add("bullish engulfing pattern")
            }
            last.close < last.open && prev.close > prev.open &&
                lastBody > prevBody * 1.1 -> {
                score -= 14; notes.add("bearish engulfing pattern")
            }
            lowerWick > lastBody * 2 && lowerWick / lastRange > 0.55 -> {
                score += 10; notes.add("niche lomba wick (buyer rejection)")
            }
            upperWick > lastBody * 2 && upperWick / lastRange > 0.55 -> {
                score -= 10; notes.add("upore lomba wick (seller rejection)")
            }
        }

        // 5) Slope: shesh 30 candle close regression, ATR diye normalize
        // v2.8: slope window 30 -> 15 candle, recent dik druto dhore
        val closes = candles.takeLast(15).map { it.close }
        val n = closes.size
        val meanX = (n - 1) / 2.0
        val meanY = closes.average()
        var num = 0.0
        var den = 0.0
        closes.forEachIndexed { i, v ->
            num += (i - meanX) * (v - meanY)
            den += (i - meanX) * (i - meanX)
        }
        val slopePerCandle = if (den > 0) num / den else 0.0
        val atr = Indicators.atr(candles).coerceAtLeast(1e-9)
        val slopeScore = (slopePerCandle * n / atr * 12).coerceIn(-20.0, 20.0)
        score += slopeScore

        val finalScore = score.toInt().coerceIn(-100, 100)
        return ChartStructureResult(
            chartScore = finalScore,
            noteBangla = "Chart structure: " + notes.joinToString(", ") + "।"
        )
    }
}

data class AutoDecision(
    val indicatorScore: Int,
    val chartScore: Int,
    val finalScore: Int,
    /** Take gate: Sure >= threshold + blocker na thaklei CALL/PUT. */
    val signal: QuotexSignal,
    val confidencePct: Int,
    val conflict: Boolean,
    val breakdownBangla: String,
    /** WAIT hole exact karon (Roman Bangla), na hole null. Silent baron nai. */
    val waitReasonBangla: String? = null,
    /**
     * v2.7 direction: score >= 7 BUY, <= -7 SELL, majhe CENTER.
     * Ek server-e candle by candle transition audit 2026-12-29
     * (9 pair, 9191 candle, app engine): ±10-e BUY 35.4%,
     * SELL 44.6%, CENTER 19.9%, transition 2117, avg dwell
     * 4.3 candle. ±7-e BUY 38.5%, SELL 47.5%, CENTER 13.9%,
     * transition 2028 — BUY/CENTER/SELL sob-i ek server-e
     * ashe, ekta asle onnota hariye jay na. Symmetric.
     * v2.6 direction: score >= 10 BUY, <= -10 SELL, majhe CENTER.
     * v2.5-e ±14 chilo — real data audit 2026-12-29 (8 pair,
     * 2381 window): CENTER 27.8%, uptrend-e BUY 68%. ±10-e
     * CENTER 19.3%, uptrend BUY 75%, downtrend SELL 79% —
     * upor gele BUY, niche SELL, flat CENTER, atke thake na.
     * Age card-e take gate-i BUY/SELL dekhaito — threshold 62 mane
     * score ~35 na hole BUY asto na (live distribution 2026-12-29:
     * 12 pair-e gate-e CENTER ~68%, uptrend-e BUY matro ~32%).
     * Ekhon direction score diyei dekhabe (upor gele BUY, niche
     * gele SELL, flat CENTER), ar trade neya jabe kina seta
     * Sure/threshold entry line-e bolbe. Fake BUY banano na —
     * score-i direction, symmetric dui dike.
     */
    val directionSignal: QuotexSignal = QuotexSignal.WAIT,
    /** v7.9 Signal Grade A/B/C. */
    val grade: String = "C"
) {
    val takeSignal: QuotexSignal get() = signal
    val indicatorLabel: String
        get() = when {
            indicatorScore >= 18 -> "Upor"
            indicatorScore <= -18 -> "Niche"
            else -> "Neutral"
        }
    val chartLabel: String
        get() = when {
            chartScore >= 18 -> "Upor"
            chartScore <= -18 -> "Niche"
            else -> "Neutral"
        }
    val finalLabel: String
        get() = when (directionSignal) {
            QuotexSignal.CALL -> "BUY $confidencePct%"
            QuotexSignal.PUT -> "SELL $confidencePct%"
            QuotexSignal.WAIT -> "CENTER"
        }
}

/**
 * v3.1 Recent Flip: sesh candle-er body ATR diye mapaa
 * (-70..+70). Green body boro hole +, red body boro hole -,
 * doji/chhoto body hole pray 0. Dui dike ek-i niyom (mirror).
 */
object RecentFlip {
    fun fromCandles(candles: List<Candle>): Int {
        if (candles.size < 15) return 0
        val last = candles.last()
        val atr = Indicators.atr(candles).coerceAtLeast(1e-9)
        val body = last.close - last.open
        return (body / atr * 70.0).toInt().coerceIn(-70, 70)
    }
}

/** Indicator 60% + Chart 40% weighted auto decision. */
fun autoDecision(
    indicatorScore: Int,
    chartScore: Int,
    forceWait: Boolean = false,
    forceWaitReason: String? = null,
    highSureMode: Boolean = false,
    highSureThreshold: Int = 62,
    chartWeight: Double = 0.4,
    recentFlipScore: Int = 0,
    // v7.9 Strong Signal Mode: ON hole "Ekhon nao" shudhu
    // Sure>=threshold + |score|>=35 + confirmation beshi +
    // conflict/blocker na thaklei. Direction lukano hoy na.
    strongSignalMode: Boolean = false,
    confirmation: StrongFilter.Confirmation =
        StrongFilter.Confirmation(0, 0)
): AutoDecision {
    val cw = chartWeight.coerceIn(0.0, 0.9)
    val baseScore = (indicatorScore * (1.0 - cw) + chartScore * cw)
        .toInt().coerceIn(-100, 100)
    // v3.1 strong-score lag fix: USD/CHF screenshot 2026-12-30
    // BUY Score +44 Sure 65%, porer candle lal asleo direction
    // ghurto na — lagging trend indicator (EMA stack/structure/
    // slope) score +44-e atke rakhto, sesh candle-er khobor
    // score-e pouchato na. Ekhon trend base-er obodan cap ±30,
    // ar sesh candle flip (±70) 0.55 weight-e soja jog hoy:
    // base +44 + shokto lal candle (-70) -> 30-38 = -8 SELL
    // direction (Sure kom, entry line "nio na" bolbe — take
    // gate alada), majhari lal (-35) -> +11 durbol BUY,
    // green cholle +68 shokto BUY. Mirror-e ulta-tao ek-i:
    // downtrend-e shokto green candle BUY direction ane.
    // Fake direction na — sesh candle-i flip, dui dike soman
    // niyom, Sure% cap 65-i ache, win guarantee na.
    val flip = recentFlipScore.coerceIn(-70, 70)
    // v3.4 audit fix — flip discontinuity: age flip 0 hole base
    // puro (+57), kintu chhoto flip -2 holei base cap ±30 hoye
    // score ek lafe +57 theke +29-e neme jeto — chhoto candle-e
    // signal hothat CENTER dike laf dito (asa-jawa unstable),
    // mirror-eo ek-i. Ekhon cap blend: flip joto shokto, base
    // cap toto beshi (flip 40+ hole puro cap) — score mosrin
    // bhabe ghore, shokto lal/green candle-e ager motoi flip hoy.
    // Cap sudhu ulta-diker flip-e: ek-i diker green candle-e
    // BUY score kombe na (v3.4 test-e dhora: flip +20 hole
    // score 57 theke 54 hoto), lal candle-eo SELL kombe na.
    val opposite = (baseScore > 0 && flip < 0) ||
        (baseScore < 0 && flip > 0)
    val blend = if (opposite) (abs(flip) / 40.0).coerceIn(0.0, 1.0)
        else 0.0
    val effectiveBase = baseScore * (1.0 - blend) +
        baseScore.coerceIn(-30, 30) * blend
    // v9.9 last-candle chasing fix: eki diker boro candle
    // (spike) score khub barabe na (0.55 -> 0.18, pullback
    // guard), kintu ulta diker shokto candle direction
    // ghuriye CENTER ante parbe (0.40) — sticking-o hobe na.
    val flipWeight = if (opposite) 0.40 else 0.18
    val rawFinalScore = (effectiveBase + flip * flipWeight)
        .toInt().coerceIn(-100, 100)
    val conflict = (indicatorScore >= 25 && chartScore <= -25) ||
        (indicatorScore <= -25 && chartScore >= 25)
    // v7.9 weak/conflicting filter: indicator ar chart ulta bolle
    // score 0.6x dampen — durbol ulta-palta signal CENTER dike
    // neme jabe, shokto holeo take gate-e atke karon dekhabe.
    // Dui dike soman niyom, fake direction na.
    val finalScore = if (conflict) (rawFinalScore * 0.6).toInt()
        else rawFinalScore
    // v1.7 Sure% calibration (real backtest 2026-12-29: BTC1m win
    // 45.8%, ETH5m 49.2%, EURUSD1m 45.2%, Gold5m 51.4%; Sure 65+
    // holeo win 41-57% — Sure barlei win barto na). Tai Sure%
    // ekhon cap 65%: score 35 -> ~62%, 43 -> ~65%, er beshi score
    // holeo 65%-er beshi dekhabe na, jeno Sure% asol somvabonar
    // kachakachi thake. Threshold 65-er beshi set korle signal
    // asbe na — WAIT karon-e seta clear bola hobe. Sure% mane
    // confidence score, win guarantee na.
    val a = abs(finalScore).toDouble()
    // v9.9 Sure mapping: cap 65-i, kintu score 45 ar 95 ek
    // dekhabe na (45->63, 95->65). Exponential curve, fake
    // barano na — Sure confidence, win probability na.
    var confidence = kotlin.math.round(
        50.0 + 15.0 * (1.0 - kotlin.math.exp(-a / 20.0))
    ).toInt().coerceIn(50, 65)
    if (conflict) confidence = (confidence - 10).coerceAtLeast(50)
    // High Sure Mode gate = sudhu displayed Sure% vs threshold.
    // v1.4 fix: age ekta lukano "strong confluence" second gate chilo
    // (indicator>=30 AND chart>=20) — tai Sure 71% + threshold 70%
    // holeo WAIT bolto, user bujhto na keno. Ekhon Sure >= threshold
    // ar direction clear holei TAKE, hard blocker thakle karon dekhabe.
    // Eta confidence score-er threshold, win guarantee na.
    val highSureBlocked = highSureMode && confidence < highSureThreshold
    val conflictBlocked = conflict && abs(finalScore) < 35
    // v2.7: direction sudhu score diye (symmetric ±7), take gate
    // alada — blocker/threshold direction lukabe na, sudhu
    // "ekhon nao / opekkha" bolbe.
    val directionSignal = when {
        finalScore >= 7 -> QuotexSignal.CALL
        finalScore <= -7 -> QuotexSignal.PUT
        else -> QuotexSignal.WAIT
    }
    // v7.9 Strong Signal Mode gate (direction alada, lukano na)
    val strongReason: String? = if (!strongSignalMode) null else when {
        directionSignal == QuotexSignal.WAIT -> null // CENTER karon niche
        conflict ->
            "Strong Signal Mode: indicator ar chart ulta bolche " +
                "(indicator $indicatorScore, chart $chartScore) — " +
                "strong na, ekhon nio na."
        confidence < highSureThreshold ->
            "Strong Signal Mode: Sure $confidence% threshold " +
                "$highSureThreshold%-er niche — Sure kom, ekhon nio na."
        abs(finalScore) < StrongFilter.MIN_SCORE ->
            "Strong Signal Mode: score $finalScore, strong hote " +
                "${StrongFilter.MIN_SCORE}+ lagbe — strong na, ekhon nio na."
        !StrongFilter.confirmationOk(confirmation) ->
            "Strong Signal Mode: confirmation " +
                "${confirmation.confirmed}/${confirmation.total} — " +
                "indicator/chart/MTF puropuri mile ni, ekhon nio na."
        else -> null
    }
    val strongBlocked = strongReason != null
    val signal = when {
        forceWait || forceWaitReason != null -> QuotexSignal.WAIT
        highSureBlocked -> QuotexSignal.WAIT
        conflictBlocked -> QuotexSignal.WAIT
        strongBlocked -> QuotexSignal.WAIT
        else -> directionSignal
    }
    val waitReason = if (signal != QuotexSignal.WAIT) null else when {
        forceWaitReason != null -> forceWaitReason
        forceWait -> "Ekta safety filter WAIT bolche — details-e karon dekho."
        strongReason != null -> strongReason
        conflictBlocked ->
            "Chart scan ar indicator ulta bolche (indicator $indicatorScore, " +
                "chart $chartScore), tai ekhon nio na."
        highSureBlocked && highSureThreshold > 65 ->
            "High Sure Mode: threshold $highSureThreshold%, kintu backtest " +
                "calibration-e Sure% cap 65% (Sure $confidence%) — ei " +
                "threshold-e signal asbe na. Threshold 65% ba kom rakho, " +
                "tahole strong signal-e trade nite bolbe. Sure% confidence, " +
                "win guarantee na."
        highSureBlocked ->
            "High Sure Mode: Sure $confidence% threshold $highSureThreshold%-er " +
                "niche, tai ekhon nio na. Threshold komale ba Sure barle " +
                "trade nite bolbe."
        else ->
            "Direction ekhono clear na (score $finalScore, Sure $confidence%), " +
                "tai ekhon nio na. Next candle-e abar scan koro."
    }
    val decision = AutoDecision(
        indicatorScore = indicatorScore,
        chartScore = chartScore,
        finalScore = finalScore,
        signal = signal,
        confidencePct = confidence,
        conflict = conflict,
        breakdownBangla = "",
        waitReasonBangla = waitReason,
        directionSignal = directionSignal,
        grade = V79Extras.grade(confidence, finalScore, confirmation, conflict)
    )
    return decision.copy(
        // Ek score, ek decision — duta score alada dekhano hoy na,
        // sudhu dik + milano final score
        breakdownBangla = "Chart: ${decision.chartLabel} · " +
            "Indicator: ${decision.indicatorLabel} · " +
            "Miliye ek decision: ${decision.finalLabel} " +
            "(Score ${if (finalScore >= 0) "+" else ""}$finalScore)" +
            (if (conflict) " ⚠ Duto ulta bolche, confidence kom." else "") +
            if (signal == QuotexSignal.WAIT && waitReason != null)
                " 🚫 Karon: $waitReason"
            else if (highSureMode)
                " 🎯 High Sure: Sure $confidence% >= threshold " +
                    "$highSureThreshold%, tai trade nite paro."
            else ""
    )
}

/**
 * v3.4 Signal Trail: ek chart/server-e signal asa-jawa
 * (BUY -> CENTER -> SELL) chokhe dekhar jonno sesh bodol
 * gula record. Sudhu direction bodlale ba pair bodlale
 * notun entry — ek-i direction bar bar scan hole duplicate
 * na. Memory-te thake (app bondho hole muche jay), fake
 * history banano na.
 */
data class SignalTrailEntry(
    val pairLabel: String,
    val direction: QuotexSignal,
    val score: Int,
    val surePct: Int,
    val atMs: Long
) {
    val directionLabel: String
        get() = when (direction) {
            QuotexSignal.CALL -> "BUY"
            QuotexSignal.PUT -> "SELL"
            QuotexSignal.WAIT -> "CENTER"
        }
}

object SignalTrailLogic {
    fun append(
        current: List<SignalTrailEntry>,
        entry: SignalTrailEntry,
        max: Int = 30
    ): List<SignalTrailEntry> {
        val last = current.lastOrNull()
        if (last != null && last.pairLabel == entry.pairLabel &&
            last.direction == entry.direction
        ) return current
        return (current + entry).takeLast(max.coerceAtLeast(1))
    }
}

/**
 * v9.9 Fade / Mean-Reversion mode (optional, default OFF).
 * Spike/exhaustion-e ulta direction SHUDHU strong evidence
 * (kompokkhe 3ta) hole; exhaustion ache kintu evidence kom
 * hole CENTER. Normal market-e fade kichu kore na.
 * Win guarantee na — 1m noise-e fade-o vul hote pare.
 */
object FadeMode {
    data class Result(
        val exhaustion: Boolean,
        val evidence: Int,
        /** Ulta direction sign (+1 BUY / -1 SELL), 0 = CENTER/nai */
        val directionSign: Int,
        val noteBangla: String
    )
    fun evaluate(candles: List<Candle>): Result {
        if (candles.size < 60) return Result(false, 0, 0,
            "Fade: candle kom, fade signal nai.")
        val closes = candles.map { it.close }
        val price = closes.last()
        val atr = Indicators.atr(candles).coerceAtLeast(1e-9)
        val ema21 = Indicators.emaSeries(closes, 21).last()
        val stretch = (price - ema21) / atr
        val rsi = Indicators.rsi(closes, 14)
        val bb = Indicators.bollinger(closes)
        val last = candles.last()
        val bodyAtr = (last.close - last.open) / atr
        val range = (last.high - last.low).coerceAtLeast(1e-9)
        val upperWick = (last.high - maxOf(last.open, last.close)) / range
        val lowerWick = (minOf(last.open, last.close) - last.low) / range
        val upExtreme = stretch > 1.5 || rsi >= 72 || bb.percentB >= 0.95
        val downExtreme = stretch < -1.5 || rsi <= 28 || bb.percentB <= 0.05
        if (!upExtreme && !downExtreme) return Result(false, 0, 0,
            "Fade: exhaustion nai, normal signal-i thakbe.")
        var evidence = 0
        if (upExtreme) {
            if (stretch > 1.8) evidence++
            if (rsi >= 72) evidence++
            if (bb.percentB >= 0.95) evidence++
            if (bodyAtr > 0.9) evidence++ // boro green spike
            if (upperWick > 0.45) evidence++ // upor rejection
        } else {
            if (stretch < -1.8) evidence++
            if (rsi <= 28) evidence++
            if (bb.percentB <= 0.05) evidence++
            if (bodyAtr < -0.9) evidence++
            if (lowerWick > 0.45) evidence++
        }
        val dir = when {
            evidence >= 3 && upExtreme -> -1
            evidence >= 3 && downExtreme -> 1
            else -> 0
        }
        val note = when {
            dir != 0 -> "Fade mode: exhaustion evidence $evidence/5 " +
                "shokto, tai ulta direction. Guarantee na."
            else -> "Fade mode: exhaustion ache kintu evidence " +
                "$evidence/5 kom, tai CENTER — ulta trade nio na."
        }
        return Result(true, evidence, dir, note)
    }
}
