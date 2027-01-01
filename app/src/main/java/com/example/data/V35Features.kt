package com.example.data

import android.content.Context
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.pow

/**
 * v3.5 notun strong feature — purano delete na, duplicate na.
 * Shob hisab real journal/input theke; fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65.
 */
object V35 {
    // v3.6 full-check fix: input-e ekadhik dot ("1.2.3") thakle
    // toDoubleOrNull null hoto, button chupchap kaj korto na.
    // Ekhon prothom dot rekhe baki bad — number sobsomoy pora jabe.
    fun sanitizeDecimal(input: String): String {
        val sb = StringBuilder(); var dotSeen = false
        for (c in input) when {
            c.isDigit() -> sb.append(c)
            c == '.' && !dotSeen -> { sb.append(c); dotSeen = true }
        }
        return sb.toString()
    }

    // 1) Stake / risk calculator: balance-er risk% = stake
    fun stakeForRisk(balance: Double, riskPct: Double): Double =
        if (!balance.isFinite() || !riskPct.isFinite() ||
            balance <= 0 || riskPct <= 0) 0.0
        else balance * riskPct.coerceAtMost(100.0) / 100.0

    fun riskWarning(riskPct: Double): String = when {
        riskPct <= 0 -> "Risk % dao (1-2% safe)"
        riskPct <= 2.0 -> "🟢 Risk kom — safe range"
        riskPct <= 5.0 -> "🟡 Risk majhari — sabdhane"
        else -> "🔴 Risk beshi — 5%-er upore ek trade-e neya uchit na"
    }

    // 2) Daily profit goal progress (journal net theke)
    fun goalProgressPct(todayNet: Double, goal: Double): Int =
        if (!goal.isFinite() || !todayNet.isFinite() || goal <= 0) 0
        else (todayNet / goal * 100).toInt().coerceIn(-999, 999)

    // 3) Profit factor + average win/loss (journal)
    data class ProfitStats(val profitFactor: Double, val avgWin: Double,
                           val avgLoss: Double, val decided: Int)
    fun profitStats(entries: List<JournalEntry>): ProfitStats {
        var grossWin = 0.0; var grossLoss = 0.0
        var winCount = 0; var lossCount = 0
        for (e in entries) when (e.result) {
            "WIN" -> { grossWin += e.stake * e.payoutPct / 100.0; winCount++ }
            "LOSS" -> { grossLoss += e.stake; lossCount++ }
        }
        return ProfitStats(
            // v3.6: win ache kintu loss ekhono nai hole age 0.00
            // dekhato (mone hoto kharap) — ekhon infinity, UI-te
            // "loss ekhono nai" lekha hobe.
            profitFactor = when {
                grossLoss > 0 -> grossWin / grossLoss
                grossWin > 0 -> Double.POSITIVE_INFINITY
                else -> 0.0
            },
            avgWin = if (winCount > 0) grossWin / winCount else 0.0,
            avgLoss = if (lossCount > 0) grossLoss / lossCount else 0.0,
            decided = winCount + lossCount)
    }

    // 4) Best win streak + current streak (journal, somoy onujayi)
    data class StreakStats(val bestWinStreak: Int, val currentStreak: Int,
                           val currentIsWin: Boolean)
    fun streakStats(entries: List<JournalEntry>): StreakStats {
        val decided = entries.filter { it.result == "WIN" || it.result == "LOSS" }
            .sortedBy { it.timestampMs }
        var best = 0; var run = 0
        for (e in decided) {
            if (e.result == "WIN") { run++; if (run > best) best = run } else run = 0
        }
        var cur = 0; var curWin = false
        if (decided.isNotEmpty()) {
            curWin = decided.last().result == "WIN"
            for (e in decided.asReversed()) {
                if ((e.result == "WIN") == curWin) cur++ else break
            }
        }
        return StreakStats(best, cur, curWin)
    }

    // 5) Best trading hour (Dubai time, journal win% — kompokkhe 3 trade)
    fun bestHour(entries: List<JournalEntry>): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dubai"))
        val byHour = mutableMapOf<Int, IntArray>() // hour -> [win, decided]
        for (e in entries) {
            if (e.result != "WIN" && e.result != "LOSS") continue
            cal.timeInMillis = e.timestampMs
            val h = cal.get(Calendar.HOUR_OF_DAY)
            val a = byHour.getOrPut(h) { intArrayOf(0, 0) }
            a[1]++; if (e.result == "WIN") a[0]++
        }
        val best = byHour.entries.filter { it.value[1] >= 3 }
            .maxByOrNull { it.value[0].toDouble() / it.value[1] }
            ?: return "Best hour bujhte aro journal data lagbe (ek ghontay kompokkhe 3 trade)"
        val pct = best.value[0] * 100 / best.value[1]
        return "🕐 Tomar best hour (Dubai): ${best.key}:00 — " +
            "${best.value[0]}/${best.value[1]} win ($pct%)"
    }

    // 6) Sure% band accuracy (journal theke)
    fun sureBandAccuracy(entries: List<JournalEntry>): String {
        fun band(lo: Int, hi: Int): String {
            val inBand = entries.filter {
                it.confidencePct in lo..hi &&
                    (it.result == "WIN" || it.result == "LOSS")
            }
            if (inBand.isEmpty()) return "$lo-$hi%: data nai"
            val w = inBand.count { it.result == "WIN" }
            return "$lo-$hi%: $w/${inBand.size} win (${w * 100 / inBand.size}%)"
        }
        return "🎯 Sure band accuracy (tomar journal): " +
            band(50, 59) + " · " + band(60, 65)
    }

    // 7) Entry timing grade: candle close-e koto second baki
    fun entryGrade(secondsLeftInCandle: Int, expirySec: Int): String {
        if (expirySec <= 0) return "Entry time bujha jayni"
        val frac = secondsLeftInCandle.toDouble() / expirySec
        return when {
            secondsLeftInCandle <= 5 ->
                "⏳ Candle close ekdom kache (${secondsLeftInCandle}s) — " +
                "next candle-e entry valo"
            frac >= 0.5 -> "🟢 Entry time valo (candle-e ${secondsLeftInCandle}s baki)"
            else -> "🟡 Candle majhkhane (${secondsLeftInCandle}s baki) — " +
                "close confirm dekhe nao"
        }
    }

    fun secondsLeftInMinute(nowMs: Long): Int =
        60 - ((nowMs / 1000) % 60).toInt()

    // 8) Next London+NY overlap countdown (UTC 12:00-16:00 overlap)
    fun overlapCountdown(nowMs: Long): String {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.timeInMillis = nowMs
        val mins = utc.get(Calendar.HOUR_OF_DAY) * 60 + utc.get(Calendar.MINUTE)
        return when {
            mins in 720 until 960 ->
                "🔥 London+NY overlap cholche — movement shokto, signal sabdhane nao"
            mins < 720 -> {
                val left = 720 - mins
                "⏰ London+NY overlap aste ${left / 60}h ${left % 60}m baki"
            }
            else -> {
                val left = 1440 - mins + 720
                "⏰ London+NY overlap aste ${left / 60}h ${left % 60}m baki"
            }
        }
    }

    // 9) Journal filter count
    fun filterCounts(entries: List<JournalEntry>): Map<String, Int> = mapOf(
        "ALL" to entries.size,
        "WIN" to entries.count { it.result == "WIN" },
        "LOSS" to entries.count { it.result == "LOSS" },
        "PENDING" to entries.count { it.result == "PENDING" })

    // 10) Loss recovery: koto win lagbe (warning shoho, martingale na)
    fun winsToRecover(lossAmount: Double, stake: Double, payoutPct: Double): Int {
        if (lossAmount <= 0) return 0
        val profitPerWin = stake * payoutPct / 100.0
        if (!profitPerWin.isFinite() || profitPerWin <= 0) return -1
        return ceil(lossAmount / profitPerWin).toInt().coerceAtMost(9999)
    }

    // 11) Compound simulator (hypothetical hisab, guarantee na)
    fun compoundSim(balance: Double, dailyPct: Double, days: Int): Double =
        if (!balance.isFinite() || !dailyPct.isFinite() ||
            balance <= 0 || days <= 0) balance
        // -100% ba tar niche gele balance shunno — negative/NaN na
        else if (dailyPct <= -100.0) 0.0
        else balance * (1.0 + dailyPct / 100.0).pow(days)

    // 12) Trade plan summary line
    fun tradePlan(directionLabel: String, expiryLabel: String, payoutPct: Double,
                  stake: Double, surePct: Int): String {
        val profit = stake * payoutPct / 100.0
        return "📋 Plan: $directionLabel · Expiry $expiryLabel · " +
            "Stake ${"%.2f".format(stake)} · Win hole +${"%.2f".format(profit)} · " +
            "Loss hole -${"%.2f".format(stake)} · Sure $surePct% (estimate)"
    }

    fun absFmt(v: Double): String = "%.2f".format(abs(v))
}

/** Daily goal save (phone-e). */
class GoalStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("v35_goal", Context.MODE_PRIVATE)
    fun goal(): Double = prefs.getFloat("goal", 0f).toDouble()
    fun setGoal(v: Double) = prefs.edit().putFloat("goal", v.toFloat()).apply()
}
