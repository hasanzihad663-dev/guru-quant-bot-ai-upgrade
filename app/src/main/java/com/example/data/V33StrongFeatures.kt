package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * v3.3 Strong Tools — 500 feature list theke feasible, duplicate-na subset.
 * Shob hisab real data/journal theke; fake number nai, notun hidden gate nai,
 * direction BUY/SELL/CENTER ager motoi. Server/account lagbe emon gula ekhane nai.
 */
object V33 {
    // 301/322 Data freshness + delay warning
    fun freshness(ageMs: Long): String = when {
        ageMs < 0 -> "Data time bujha jayni"
        ageMs <= 20_000 -> "🟢 Data fresh (${ageMs / 1000}s age)"
        ageMs <= 90_000 -> "🟡 Data ektu purano (${ageMs / 1000}s age) — SCAN chap dao"
        else -> "🔴 Data purano (${ageMs / 1000}s age) — notun SCAN chara trade nio na"
    }

    // 109 Signal expiration warning
    fun signalExpired(ageMs: Long, expirySec: Int): Boolean =
        ageMs > expirySec * 1000L

    // 122 Signal quality score 0..100 (estimate, guarantee na)
    fun qualityScore(confidencePct: Int, confirmations: Int, total: Int,
                     filterPassed: Boolean, scoreMag: Int): Int {
        var s = confidencePct * 0.55 +
            (if (total > 0) confirmations * 25.0 / total else 0.0) +
            minOf(scoreMag, 50) * 0.2 + (if (filterPassed) 10.0 else 0.0)
        return s.toInt().coerceIn(0, 100)
    }

    // 115 Conflicting indicator count
    fun conflictCount(reasons: List<IndicatorReason>, dir: Int): Int =
        if (dir == 0) 0 else reasons.count { it.bias == -dir }

    // 168/170/172 Price zone + breakout/false-breakout label, S/R distance %
    fun srZone(price: Double, support: Double, resistance: Double): String {
        if (price <= 0 || support <= 0 || resistance <= 0 || resistance <= support)
            return "S/R zone bujha jayni (data kom)"
        val toRes = (resistance - price) / price * 100
        val toSup = (price - support) / price * 100
        return when {
            price > resistance ->
                "🚀 Resistance breakout zone (resistance-er upore) — false breakout sabdhan"
            price < support ->
                "⬇ Support breakdown zone (support-er niche) — false breakdown sabdhan"
            toRes < 0.05 -> "Resistance-er khub kache (${"%.3f".format(toRes)}% dure) — reject hote pare"
            toSup < 0.05 -> "Support-er khub kache (${"%.3f".format(toSup)}% dure) — bounce hote pare"
            else -> "Majher zone · Support ${"%.3f".format(toSup)}% niche · " +
                "Resistance ${"%.3f".format(toRes)}% upore"
        }
    }

    // 18/212 Abnormal / sudden movement label (recent flip theke)
    fun abnormalMove(flip: Int): String = when {
        abs(flip) >= 55 -> "⚡ Hothat boro movement (flip $flip) — sabdhane, candle close porjonto wait koro"
        abs(flip) >= 35 -> "Movement shokto (flip $flip)"
        else -> "Movement normal (flip $flip)"
    }

    // 252 Risk-reward: payout onujayi break-even win-rate
    fun breakevenWinRate(payoutPct: Double): Double =
        if (payoutPct <= 0) 100.0 else 100.0 / (1.0 + payoutPct / 100.0)

    data class JournalStats(
        val todayCount: Int, val todayWin: Int, val todayLoss: Int,
        val todayNet: Double, val weekCount: Int, val weekWin: Int,
        val weekLoss: Int, val weekNet: Double,
        val maxDrawdown: Double, val consecLoss: Int, val overtrading: Boolean
    )

    private fun netOf(e: JournalEntry): Double = when (e.result) {
        "WIN" -> e.stake * e.payoutPct / 100.0
        "LOSS" -> -e.stake
        else -> 0.0
    }

    // 20/21/255/256/257/265/269 daily-weekly summary, drawdown, overtrading
    fun journalStats(entries: List<JournalEntry>, nowMs: Long): JournalStats {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMs
        cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0)
        val dayStart = cal.timeInMillis
        val weekStart = dayStart - 6L * 24 * 3600 * 1000
        val today = entries.filter { it.timestampMs >= dayStart }
        val week = entries.filter { it.timestampMs >= weekStart }
        // Equity curve (purano theke notun) max drawdown
        var equity = 0.0; var peak = 0.0; var maxDd = 0.0
        for (e in entries.sortedBy { it.timestampMs }) {
            equity += netOf(e)
            if (equity > peak) peak = equity
            if (peak - equity > maxDd) maxDd = peak - equity
        }
        var consec = 0
        for (e in entries.sortedByDescending { it.timestampMs }) {
            if (e.result == "LOSS") consec++ else if (e.result == "WIN") break
        }
        return JournalStats(
            today.size, today.count { it.result == "WIN" },
            today.count { it.result == "LOSS" }, today.sumOf { netOf(it) },
            week.size, week.count { it.result == "WIN" },
            week.count { it.result == "LOSS" }, week.sumOf { netOf(it) },
            maxDd, consec, today.size >= 10
        )
    }

    // 113 Duplicate signal prevention check
    fun isDuplicate(entries: List<JournalEntry>, assetLabel: String,
                    signalLabel: String, nowMs: Long, windowMs: Long): Boolean =
        entries.any {
            it.assetLabel == assetLabel && it.signalLabel == signalLabel &&
                it.result == "PENDING" && nowMs - it.timestampMs in 0..windowMs
        }

    // 363 Custom price alert trigger check
    fun priceAlertHit(target: Double, above: Boolean, price: Double): Boolean =
        target > 0 && price > 0 && if (above) price >= target else price <= target

    // 233 Market session clock (Dubai time + session naam, UTC hour theke)
    fun sessionClock(nowMs: Long): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("Asia/Dubai")
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        utc.timeInMillis = nowMs
        val h = utc.get(Calendar.HOUR_OF_DAY)
        val session = when (h) {
            in 0..6 -> "Asia session"
            in 7..11 -> "London session"
            in 12..15 -> "London + New York overlap (shokto movement)"
            in 16..20 -> "New York session"
            else -> "Market slow somoy"
        }
        return "🕐 Dubai ${fmt.format(Date(nowMs))} · $session"
    }

    // 310/493 CSV export (journal/signal history)
    fun journalCsv(entries: List<JournalEntry>): String {
        val sb = StringBuilder(
            "time,asset,signal,expiry,otc,sure_pct,price,payout_pct,stake,result\n")
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        for (e in entries.sortedBy { it.timestampMs }) {
            sb.append("${fmt.format(Date(e.timestampMs))},${e.assetLabel}," +
                "${e.signalLabel},${e.expiryLabel},${e.isOtc},${e.confidencePct}," +
                "${e.price},${e.payoutPct},${e.stake},${e.result}\n")
        }
        return sb.toString()
    }

    // 311 JSON export
    fun journalJson(entries: List<JournalEntry>): String {
        val arr = JSONArray()
        for (e in entries.sortedBy { it.timestampMs }) {
            arr.put(JSONObject()
                .put("time", e.timestampMs).put("asset", e.assetLabel)
                .put("signal", e.signalLabel).put("expiry", e.expiryLabel)
                .put("otc", e.isOtc).put("surePct", e.confidencePct)
                .put("price", e.price).put("payoutPct", e.payoutPct)
                .put("stake", e.stake).put("result", e.result))
        }
        return arr.toString(2)
    }

    // 440/449 Storage diagnostics
    fun dirSizeBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0
        return dir.walkTopDown().filter { it.isFile }
            .sumOf { runCatching { it.length() }.getOrDefault(0L) }
    }
}

/** 377/378 Watchlist + favorite markets (phone-e save). */
class WatchlistStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("v33_watchlist", Context.MODE_PRIVATE)
    fun favorites(): List<String> =
        (prefs.getString("fav", "") ?: "").split(",").filter { it.isNotBlank() }
    fun isFavorite(label: String) = favorites().contains(label)
    fun toggle(label: String): Boolean {
        val cur = favorites().toMutableList()
        val added = if (cur.contains(label)) { cur.remove(label); false }
            else { cur.add(label); true }
        prefs.edit().putString("fav", cur.joinToString(",")).apply()
        return added
    }
    // 381 Recently viewed markets (sesher 6ta, duplicate na)
    fun recent(): List<String> =
        (prefs.getString("recent", "") ?: "").split(",").filter { it.isNotBlank() }
    fun pushRecent(label: String) {
        val cur = recent().toMutableList()
        cur.remove(label); cur.add(0, label)
        prefs.edit().putString("recent", cur.take(6).joinToString(",")).apply()
    }
}

data class PriceAlert(val assetLabel: String, val target: Double,
                      val above: Boolean, val createdMs: Long)

/** 363/367 Price alert + alert history (phone-e save). */
class PriceAlertStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("v33_price_alerts", Context.MODE_PRIVATE)
    fun alerts(): List<PriceAlert> {
        val arr = runCatching {
            JSONArray(prefs.getString("alerts", "[]") ?: "[]")
        }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            PriceAlert(o.optString("asset"), o.optDouble("target"),
                o.optBoolean("above"), o.optLong("ts"))
        }
    }
    private fun save(list: List<PriceAlert>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("asset", it.assetLabel)
                .put("target", it.target).put("above", it.above)
                .put("ts", it.createdMs))
        }
        prefs.edit().putString("alerts", arr.toString()).apply()
    }
    fun add(a: PriceAlert) = save(alerts() + a)
    fun remove(a: PriceAlert) = save(alerts() - a)
    fun history(): List<String> =
        (prefs.getString("history", "") ?: "").split("\n").filter { it.isNotBlank() }
    fun pushHistory(line: String) {
        val cur = (listOf(line) + history()).take(20)
        prefs.edit().putString("history", cur.joinToString("\n")).apply()
    }
}
