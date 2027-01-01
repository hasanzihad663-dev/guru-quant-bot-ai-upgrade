package com.example.data

/**
 * v7.9 Strong Filter — Zihad Sure 62% diye lose koreche, tai
 * "Ekhon nao" ekhon shudhu strong signal-ei asbe. Direction
 * (BUY/SELL/CENTER) lukano hoy na; strong na hole entry line
 * karon shoho "nio na" bole. 90% win guarantee na, fake na —
 * Sure% cap 65-i ache, eta shudhu vul/weak signal komano.
 *
 * Strong hote hole shob lagbe:
 *  - Sure >= user threshold
 *  - |score| >= 35 (score 35 ≈ Sure 62; er niche Sure threshold
 *    par holeo signal majhari)
 *  - Confirmation: kompokkhe 3 group mileche ar mot group-er
 *    60%+ direction-er dike (indicator group + chart + MTF)
 *  - Indicator vs chart ulta (conflict) na
 *  - News/flat/stale blocker nai (forceWaitReason diye ashe)
 */
object StrongFilter {
    const val MIN_SCORE = 35
    const val MIN_CONFIRMED = 3
    const val MIN_CONFIRM_RATIO = 0.6

    data class Confirmation(val confirmed: Int, val total: Int)

    /**
     * Reason group gula direction-er dike kina guna. Group:
     * Trend, Momentum, Candle Pattern, Support/Resistance,
     * Volatility, Volume/Smart Money, Chart, Multi-Timeframe.
     * Data na thaka group count-e ashe na (fake confirmation na).
     */
    fun confirmation(
        reasons: List<IndicatorReason>,
        dirSign: Int,
        chartScore: Int? = null,
        mtfAgree: Boolean? = null
    ): Confirmation {
        if (dirSign == 0) return Confirmation(0, 0)
        val groups = listOf(
            listOf("EMA", "Trend", "Structure", "Supertrend", "Ichimoku"),
            listOf("RSI", "MACD", "Stochastic", "Momentum", "CCI"),
            listOf("Pattern", "Confirmation", "Heikin"),
            listOf("Support", "Resistance", "Pivot", "Fibonacci"),
            listOf("Bollinger", "ATR", "Squeeze", "Volatility"),
            listOf("Volume", "OBV", "VWAP", "Smart", "Order Block")
        )
        var confirmed = 0
        var counted = 0
        for (keys in groups) {
            val rs = reasons.filter { r ->
                keys.any { r.name.contains(it, true) }
            }
            if (rs.isEmpty()) continue
            val net = rs.sumOf { it.bias }
            // Neutral group (net 0) confirmation-er biruddhe na —
            // clear trend-eo volatility/volume neutral thakte pare
            if (net == 0) continue
            counted++
            if (net * dirSign > 0) confirmed++
        }
        if (chartScore != null && chartScore != 0) {
            counted++
            if (chartScore * dirSign > 0) confirmed++
        }
        if (mtfAgree != null) {
            counted++
            if (mtfAgree) confirmed++
        }
        return Confirmation(confirmed, counted)
    }

    fun confirmationOk(c: Confirmation): Boolean =
        c.total > 0 && c.confirmed >= MIN_CONFIRMED &&
            c.confirmed.toDouble() / c.total >= MIN_CONFIRM_RATIO
}

/** v7.9 aro 5ta: Grade / Loss Cooldown / Daily Target Lock hisab.
 *  Shob journal-er asol mark kora result theke, fake na. */
object V79Extras {
    /** A = shobcheye strong, B = strong, C = durbol/CENTER. */
    fun grade(
        surePct: Int, score: Int,
        confirmation: StrongFilter.Confirmation,
        conflict: Boolean
    ): String {
        val mag = kotlin.math.abs(score)
        val ratio = if (confirmation.total > 0)
            confirmation.confirmed.toDouble() / confirmation.total else 0.0
        return when {
            conflict || mag < 7 -> "C"
            surePct >= 63 && mag >= 45 && ratio >= 0.75 &&
                confirmation.confirmed >= 4 -> "A"
            surePct >= 60 && mag >= StrongFilter.MIN_SCORE &&
                StrongFilter.confirmationOk(confirmation) -> "B"
            else -> "C"
        }
    }

    /** Porpor 3 loss hole sesh loss theke 30 minute cooldown. */
    fun lossCooldownReason(
        entries: List<JournalEntry>, enabled: Boolean, nowMs: Long
    ): String? {
        if (!enabled) return null
        val settled = entries.filter { it.result == "WIN" || it.result == "LOSS" }
            .sortedByDescending { it.timestampMs }
        if (settled.size < 3) return null
        if (settled.take(3).any { it.result != "LOSS" }) return null
        val lastLossMs = settled.first().timestampMs
        val leftMs = lastLossMs + 30 * 60_000L - nowMs
        if (leftMs <= 0) return null
        val leftMin = (leftMs + 59_999) / 60_000
        return "Loss Cooldown: porpor 3 loss hoyeche — aro " +
            "$leftMin minute trade nio na, matha thanda koro. " +
            "Revenge trade-e loss bare."
    }

    /**
     * v9.3 Pair Pause: ek-i pair + ek-i direction-e porpor
     * 2 loss hole sesh loss theke 15 minute oi pair+direction
     * "nio na" (direction card-e dekhabe, take gate atke).
     * Karon: Silver PUT Sure 65% porpor loss (2026-12-31
     * journal) + Kraken backtest-e take signal-e ei filter
     * 52.8% -> 54.8% (n=345, guarantee na).
     */
    fun pairPauseReason(
        entries: List<JournalEntry>, assetLabel: String,
        signalName: String, nowMs: Long
    ): String? {
        if (signalName != "CALL" && signalName != "PUT") return null
        val settled = entries.filter {
            it.assetLabel == assetLabel &&
                it.signalLabel == signalName &&
                (it.result == "WIN" || it.result == "LOSS")
        }.sortedByDescending { it.timestampMs }
        if (settled.size < 2) return null
        if (settled.take(2).any { it.result != "LOSS" }) return null
        val leftMs = settled.first().timestampMs + 15 * 60_000L - nowMs
        if (leftMs <= 0) return null
        val leftMin = (leftMs + 59_999) / 60_000
        return "Pair Pause: $assetLabel " +
            (if (signalName == "CALL") "BUY" else "SELL") +
            "-e porpor 2 loss — aro $leftMin minute ei pair-e " +
            "trade nio na, pair change koro."
    }

    /** Aajker journal net target-e pouchale lock note. */
    fun dailyTargetReason(
        entries: List<JournalEntry>, enabled: Boolean,
        targetAmount: Double, nowMs: Long
    ): String? {
        if (!enabled || targetAmount <= 0) return null
        val cal = java.util.Calendar.getInstance()
        cal.timeInMillis = nowMs
        val today = cal.get(java.util.Calendar.DAY_OF_YEAR) to
            cal.get(java.util.Calendar.YEAR)
        var net = 0.0
        for (e in entries) {
            cal.timeInMillis = e.timestampMs
            val day = cal.get(java.util.Calendar.DAY_OF_YEAR) to
                cal.get(java.util.Calendar.YEAR)
            if (day != today) continue
            net += when (e.result) {
                "WIN" -> e.stake * e.payoutPct / 100.0
                "LOSS" -> -e.stake
                else -> 0.0
            }
        }
        if (net < targetAmount) return null
        return "Daily Target Lock: aajker target " +
            "${"%.0f".format(targetAmount)} pura hoyeche " +
            "(journal net ${"%.0f".format(net)}) — aaj ar trade " +
            "nio na, profit dhore rakho."
    }
}
