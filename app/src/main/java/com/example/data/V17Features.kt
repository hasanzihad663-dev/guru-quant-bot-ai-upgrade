package com.example.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

/**
 * v1.7 feature logic — shob pure function, real data diye hisab,
 * unit test kora jay. Fake number nai: data na thakle null / honest
 * note ashe, banano percentage dekhano hoy na.
 */

// ---------- Sentiment Meter (live, real candle theke) ----------
data class SentimentResult(
    /** Buyer pressure % (0..100), data na thakle null. */
    val buyPct: Int?,
    val candleCount: Int,
    val noteBangla: String
) {
    val sellPct: Int? get() = buyPct?.let { 100 - it }
}

object SentimentMeter {

    /**
     * Sesh [lookback] candle-er body direction + close location
     * (candle-er range-er kothay close holo) + relative volume diye
     * buy/sell pressure. Volume na thakle (forex) sudhu body+close
     * location diye hisab — fake volume banano hoy na.
     * Candle kom ba shob flat hole buyPct null ("data nai").
     */
    fun compute(candles: List<Candle>, lookback: Int = 20): SentimentResult {
        val recent = candles.takeLast(lookback)
        if (recent.size < 10) {
            return SentimentResult(
                null, recent.size,
                "Sentiment data nai — candle kom (${recent.size} ta), " +
                    "fake percentage dekhano hobe na."
            )
        }
        val avgVolume = recent.map { it.volume }.filter { it > 0 }
            .average().takeIf { !it.isNaN() && it > 0 }
        var buyPressure = 0.0
        var totalPressure = 0.0
        var movement = 0.0
        recent.forEachIndexed { i, c ->
            val range = (c.high - c.low).coerceAtLeast(1e-12)
            val bodyRatio = ((c.close - c.open) / range).coerceIn(-1.0, 1.0)
            // Close range-er upore hole buyer, niche hole seller jite
            val closeLocation = (((c.close - c.low) / range) * 2.0 - 1.0)
                .coerceIn(-1.0, 1.0)
            val pressure = bodyRatio * 0.65 + closeLocation * 0.35
            // Recent candle-e ektu beshi weight, volume thakle relative
            // volume diye weight (absolute volume na — pair vede alada)
            val recency = 0.7 + 0.6 * (i + 1).toDouble() / recent.size
            val volumeWeight = if (avgVolume != null && c.volume > 0) {
                0.75 + 0.5 * (c.volume / avgVolume).coerceIn(0.0, 2.0) / 2.0
            } else 1.0
            val weight = recency * volumeWeight
            buyPressure += (pressure * 0.5 + 0.5) * weight
            totalPressure += weight
            movement += abs(c.close - c.open)
        }
        if (totalPressure <= 0 || movement <= 0.0) {
            return SentimentResult(
                null, recent.size,
                "Sentiment data nai — market ekdom flat, buyer/seller " +
                    "pressure bujha jacche na. Fake number dekhano hobe na."
            )
        }
        val buyPct = (buyPressure / totalPressure * 100.0)
            .toInt().coerceIn(1, 99)
        val volumeNote = if (avgVolume != null) {
            "body + close location + relative volume"
        } else {
            "body + close location (ei data-te volume nai)"
        }
        return SentimentResult(
            buyPct, recent.size,
            "Sesh ${recent.size} candle-er $volumeNote diye hisab. " +
                "Eta onno trader-der asol order na — candle pressure " +
                "estimate, sure signal na."
        )
    }
}

// ---------- Tournament Weekly Prize Card (nijer record) ----------
data class TournamentWeekly(
    val weekStart: LocalDate,
    val weekEnd: LocalDate,
    val wins: Int,
    val losses: Int,
    val pending: Int,
    val points: Int,
    val currentStreak: Int,
    val bestStreak: Int,
    val daysLeftInWeek: Int,
    val levelBangla: String,
    val noteBangla: String
) {
    val decided: Int get() = wins + losses
    val winPct: Int? get() =
        if (decided == 0) null else (wins * 100.0 / decided).toInt()

    fun weekLabelBangla(): String {
        val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.US)
        return "${weekStart.format(fmt)} – ${weekEnd.format(fmt)}"
    }
}

object Tournament {
    const val WIN_POINTS = 10
    const val LOSS_POINTS = -5
    const val STREAK_BONUS_PER = 2

    /**
     * Ei soptaho (Sombar–Robibar) nijer journal result diye weekly
     * score/streak. Server nai, tai onno player-er leaderboard ba
     * prize banano hoy na — card-e clear bola thake eta nijer
     * weekly record, asol prize/admin server ashle hobe.
     */
    fun weekly(
        journal: List<JournalEntry>,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): TournamentWeekly {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        // Sombar theke soptaho shuru (Robibar hole ager Sombar)
        val weekStart = today.minusDays(
            (today.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong()
        )
        val weekEnd = weekStart.plusDays(6)
        val thisWeek = journal.filter {
            val day = Instant.ofEpochMilli(it.timestampMs)
                .atZone(zone).toLocalDate()
            !day.isBefore(weekStart) && !day.isAfter(weekEnd)
        }.sortedBy { it.timestampMs }
        val wins = thisWeek.count { it.result == "WIN" }
        val losses = thisWeek.count { it.result == "LOSS" }
        val pending = thisWeek.count { it.result == "PENDING" }
        // Streak: por por WIN (chronological), best + current
        var streak = 0
        var bestStreak = 0
        thisWeek.filter { it.result == "WIN" || it.result == "LOSS" }
            .forEach { entry ->
                if (entry.result == "WIN") {
                    streak++
                    if (streak > bestStreak) bestStreak = streak
                } else streak = 0
            }
        val currentStreak = streak
        // Point: win +10, loss -5, 3+ win streak-e proti extra win-e
        // bonus +2 (best streak diye hisab, real journal thekei)
        val streakBonus = if (bestStreak >= 3) {
            (bestStreak - 2) * STREAK_BONUS_PER
        } else 0
        val points = wins * WIN_POINTS + losses * LOSS_POINTS + streakBonus
        val level = when {
            points >= 150 -> "🏆 Legend"
            points >= 80 -> "🥇 Pro"
            points >= 40 -> "🥈 Rising"
            points > 0 -> "🥉 Beginner"
            else -> "🌱 Notun"
        }
        val daysLeft = (weekEnd.toEpochDay() - today.toEpochDay())
            .toInt().coerceAtLeast(0)
        val note = if (wins + losses == 0) {
            "Ei soptaho ekhono Win/Loss mark kora nai — journal-e " +
                "result mark korle weekly score ekhane uthbe. " +
                "Eta nijer weekly record; asol prize/leaderboard " +
                "admin server ashle hobe, ekhon prize nai."
        } else {
            "Eta sudhu nijer weekly record (journal result theke). " +
                "Onno player-er fake leaderboard banano hoy na — " +
                "asol tournament prize admin server ashle hobe."
        }
        return TournamentWeekly(
            weekStart = weekStart,
            weekEnd = weekEnd,
            wins = wins,
            losses = losses,
            pending = pending,
            points = points,
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            daysLeftInWeek = daysLeft,
            levelBangla = level,
            noteBangla = note
        )
    }
}

// ---------- Auto Screenshot Journal dedupe ----------
object JournalAutoSave {

    /**
     * Floating scan theke auto journal entry save hobe kina.
     * Sudhu TAKE signal (CALL/PUT) save hoy — WAIT journal-e dhuke
     * flood korbe na. Ek-i pair + ek-i signal [windowMs]-er vitore
     * abar ele duplicate save hoy na (minute auto-scan-er jonno).
     */
    fun shouldSave(
        journal: List<JournalEntry>,
        assetLabel: String,
        signal: QuotexSignal,
        nowMs: Long,
        windowMs: Long = 5 * 60_000L
    ): Boolean {
        if (signal == QuotexSignal.WAIT) return false
        // v9.3 audit fix: ek candle-e ek pair-er ekta-i journal
        // entry. Age dedupe matro 3s + sudhu PENDING chilo bole
        // ek minute-e 3ta ek-i NZD PUT PENDING dhuke journal
        // win-rate ulta-palta kore dito (2026-12-31 screenshot).
        // Ekhon direction/result jai hok, window-er vitore ek-i
        // pair abar dhukbe na; porer candle-e notun entry hobe.
        val duplicate = journal.any {
            it.assetLabel == assetLabel &&
                (it.signalLabel == "CALL" || it.signalLabel == "PUT") &&
                nowMs - it.timestampMs in 0 until windowMs
        }
        return !duplicate
    }

    /**
     * v8.7: demo-te jotogula trade nibe shob journal-e add hobe —
     * tai dedupe window matro 3 second, sudhu ek-i scan-er
     * double-fire (floating + app) atkanor jonno. Porer trade/
     * scan atke thakbe na (age 5 minute atke journal 0 thakto).
     */
    fun windowMsForExpiry(expirySeconds: Int): Long =
        (expirySeconds * 1000L).coerceIn(15_000L, 60_000L)
}
