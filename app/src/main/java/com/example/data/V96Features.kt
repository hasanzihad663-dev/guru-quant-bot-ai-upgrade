package com.example.data

import android.content.Context
import kotlin.math.abs

/**
 * v9.6: "nao" kom ashe — fake nao na diye 4ta jinish:
 * 1) Card-e ek line karon, 2) Aaj nao koybar counter,
 * 3) Demo Practice mode (demo-te nao beshi, real rule kora),
 * 4) Pair-e loss beshi hole sabdhan note.
 * Sure cap 65%, win guarantee nai, card chhoto-i thake.
 */
object V96 {

    /** Card-er ek line karon: "Nio na — Strong na" ityadi. */
    fun shortReason(
        waitReason: String?,
        direction: QuotexSignal,
        surePct: Int,
        threshold: Int,
        score: Int,
        payoutPct: Double?
    ): String {
        if (payoutPct != null && payoutPct < 50.0) {
            return "Nio na — Payout kom"
        }
        if (direction == QuotexSignal.WAIT) return "Nio na — CENTER"
        val r = (waitReason ?: "").lowercase()
        return "Nio na — " + when {
            "pair pause" in r || "porpor" in r && "loss" in r ->
                "Pair-e loss, pause"
            "cooldown" in r -> "Loss cooldown"
            "lock" in r -> "Session lock"
            "news" in r -> "News time"
            "payout" in r -> "Payout kom"
            "ulta" in r -> "Chart/indicator ulta"
            "confirmation" in r || "mile ni" in r ->
                "Confirmation mile ni"
            "sure" in r && ("niche" in r || "kom" in r) -> "Sure kom"
            "score" in r && "strong" in r -> "Score kom"
            "strong" in r -> "Strong na"
            surePct < threshold -> "Sure kom"
            abs(score) < 35 -> "Score kom"
            else -> "Strong na"
        }
    }

    /**
     * Demo Practice gate: demo-te practice-er jonno nao beshi,
     * kintu hard blocker (pair pause/cooldown/lock/news/payout
     * kom) thakle practice-eo nao na. Real gate bodlay na —
     * eta shudhu "DEMO PRACTICE" lekha shoho dekhabe.
     */
    fun practiceTake(
        direction: QuotexSignal,
        surePct: Int,
        score: Int,
        waitReason: String?,
        payoutPct: Double?
    ): Boolean {
        if (direction == QuotexSignal.WAIT) return false
        if (payoutPct != null && payoutPct < 50.0) return false
        val r = (waitReason ?: "").lowercase()
        val hardBlock = listOf(
            "pair pause", "cooldown", "lock", "news", "payout"
        ).any { it in r }
        if (hardBlock) return false
        return surePct >= 55 && abs(score) >= 20
    }

    /** Pair-e aaj loss beshi hole sabdhan note, na hole null. */
    fun pairLossWarning(
        entries: List<JournalEntry>,
        pairLabel: String,
        nowMs: Long
    ): String? {
        val dayStart = nowMs - (nowMs % 86_400_000L)
        val today = entries.filter {
            it.assetLabel.equals(pairLabel, ignoreCase = true) &&
                it.timestampMs >= dayStart &&
                (it.result == "WIN" || it.result == "LOSS")
        }
        val losses = today.count { it.result == "LOSS" }
        val wins = today.count { it.result == "WIN" }
        if (losses >= 3 && losses > wins) {
            return "⚠ $pairLabel-e aaj loss $losses bar — sabdhan, pair bodlao"
        }
        return null
    }

    // ---- Aaj nao koybar counter (din onujayi, candle dedupe) ----
    data class NaoState(val dayKey: Long, val count: Int, val lastKey: String)

    fun recordNao(
        state: NaoState,
        dayKey: Long,
        candleKey: String
    ): NaoState = when {
        state.dayKey != dayKey -> NaoState(dayKey, 1, candleKey)
        state.lastKey == candleKey -> state
        else -> state.copy(count = state.count + 1, lastKey = candleKey)
    }

    fun todayCount(state: NaoState, dayKey: Long): Int =
        if (state.dayKey == dayKey) state.count else 0
}

/** Counter SharedPreferences-e thake, app bondho holeo thakbe. */
object NaoCounterStore {
    private fun prefs(context: Context) =
        context.applicationContext
            .getSharedPreferences("guru_nao_counter", Context.MODE_PRIVATE)

    fun load(context: Context): V96.NaoState {
        val p = prefs(context)
        return V96.NaoState(
            p.getLong("day", 0L),
            p.getInt("count", 0),
            p.getString("last_key", "") ?: ""
        )
    }

    fun record(context: Context, pairLabel: String, expirySec: Long) {
        val nowMs = System.currentTimeMillis()
        val dayKey = nowMs / 86_400_000L
        val candleKey = pairLabel + "|" +
            (nowMs / (expirySec.coerceAtLeast(1) * 1000L))
        val next = V96.recordNao(load(context), dayKey, candleKey)
        prefs(context).edit()
            .putLong("day", next.dayKey)
            .putInt("count", next.count)
            .putString("last_key", next.lastKey)
            .apply()
    }

    fun todayCount(context: Context): Int =
        V96.todayCount(
            load(context),
            System.currentTimeMillis() / 86_400_000L
        )
}
