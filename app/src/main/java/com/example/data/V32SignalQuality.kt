package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/**
 * v3.2 Signal Quality — user-er 20 feature list audit theke missing ongsho:
 * Signal Strength, Risk Level, False Signal Filter (unified status),
 * Signal Confirmation count, Smart (AI-style) summary, Demo Testing Mode.
 * Shob real hisab existing analysis theke; notun hidden gate nai —
 * direction BUY/SELL/CENTER ager motoi, filter sudhu take-advice clear kore.
 */
data class SignalQuality(
    val strengthLabel: String,
    val strengthFraction: Float,
    val riskLabel: String,
    val riskReason: String,
    val confirmations: Int,
    val confirmationsTotal: Int,
    val confirmationNote: String,
    val filterPassed: Boolean,
    val filterChecks: List<Pair<String, Boolean>>,
    val smartSummary: String
)

object SignalQualityEngine {
    fun evaluate(a: QuotexAnalysis): SignalQuality {
        val dir = when (a.directionSignal) {
            QuotexSignal.CALL -> 1; QuotexSignal.PUT -> -1; QuotexSignal.WAIT -> 0
        }
        val mag = abs(a.score)
        val strength = when {
            dir == 0 -> "CENTER — direction nai"
            mag >= 45 -> "Khub Shokto"
            mag >= 30 -> "Shokto"
            mag >= 16 -> "Majhari"
            else -> "Durbol"
        }
        val fraction = (mag / 60f).coerceIn(0f, 1f)

        // Confirmation: key reason group gula direction-er dike kina
        val groups = listOf(
            "Trend" to listOf("EMA", "Trend", "Structure", "Supertrend", "Ichimoku"),
            "Momentum" to listOf("RSI", "MACD", "Stochastic", "Momentum", "CCI"),
            "Candle Pattern" to listOf("Pattern", "Confirmation", "Heikin"),
            "Support/Resistance" to listOf("Support", "Resistance", "Pivot", "Fibonacci"),
            "Volatility" to listOf("Bollinger", "ATR", "Squeeze", "Volatility"),
            "Volume/Smart Money" to listOf("Volume", "OBV", "VWAP", "Smart", "Order Block")
        )
        var confirmed = 0; var counted = 0
        val confirmedNames = mutableListOf<String>()
        if (dir != 0) {
            for ((label, keys) in groups) {
                val rs = a.reasons.filter { r -> keys.any { r.name.contains(it, true) } }
                if (rs.isEmpty()) continue
                counted++
                val net = rs.sumOf { it.bias }
                if (net * dir > 0) { confirmed++; confirmedNames.add(label) }
            }
            // MTF agree hole extra confirmation
            if (a.mtfNote?.contains("agree", true) == true ||
                a.mtfNote?.contains("mileche", true) == true) {
                counted++; confirmed++; confirmedNames.add("Multi-Timeframe")
            }
        }
        val total = maxOf(counted, 1)

        // False signal filter — existing blocker gula ek jaygay clear status
        val checks = listOf(
            "Direction clear (CENTER na)" to (dir != 0),
            "Sure threshold par" to (a.signal != QuotexSignal.WAIT),
            "News blocker nai" to (a.newsWarning == null),
            "HTF ulta blocker nai" to (a.htfBlockerReason == null),
            "Data fresh/live" to (a.dataBlockerReason == null),
            "No-trade/flat blocker nai" to (a.noTradeReason == null),
            "Payout thik ache" to (a.payoutWarning == null),
            "Daily lock/streak guard nai" to
                (a.dailyLockReason == null && a.streakGuardReason == null)
        )
        val passed = checks.all { it.second }

        // Risk level: sure kom + confirmation kom + blocker thakle risk beshi
        var riskPts = 0
        if (a.confidencePct < 55) riskPts += 2 else if (a.confidencePct < 62) riskPts++
        if (dir != 0 && confirmed * 2 < total) riskPts++
        if (!passed) riskPts++
        if (a.newsWarning != null) riskPts++
        if (a.isOtc) riskPts++
        val risk = when {
            dir == 0 -> "Beshi (WAIT)"
            riskPts >= 4 -> "Beshi"
            riskPts >= 2 -> "Majhari"
            else -> "Kom"
        }
        val riskReason = "Sure ${a.confidencePct}%, confirmation $confirmed/$total" +
            (if (a.isOtc) ", OTC price alada hote pare" else "") +
            (if (a.newsWarning != null) ", news somoy" else "") + "."

        val topReasons = a.reasons.filter { it.bias == dir && dir != 0 }
            .take(3).joinToString(", ") { it.name }
        val conflict = a.reasons.count { it.bias == -dir && dir != 0 }
        val dirWord = when (dir) { 1 -> "BUY (upor)"; -1 -> "SELL (niche)"; else -> "CENTER (majkhane)" }
        val summary = buildString {
            append("Smart Summary: ${a.asset.label} ekhon $dirWord dike, ")
            append("strength $strength, Sure ${a.confidencePct}% (confidence estimate, guarantee na). ")
            if (topReasons.isNotEmpty()) append("Main karon: $topReasons. ")
            if (conflict > 0) append("$conflict-ta indicator ulta bolche — sabdhane. ")
            append(if (passed) "False-signal filter pass — tobu demo-te test kore nao."
                   else "False-signal filter-e kichu check fail — ekhon trade na neyai valo.")
        }
        return SignalQuality(strength, fraction, risk, riskReason, confirmed, total,
            if (confirmedNames.isEmpty()) "Confirmation ekhono kom"
            else "Mileche: ${confirmedNames.joinToString(", ")}",
            passed, checks, summary)
    }
}

/** Demo Testing Mode — virtual balance, real taka na. Expiry pore latest
 *  external price diye auto settle; Quotex OTC result theke alada hote pare. */
data class DemoTrade(
    val assetLabel: String, val direction: String, val entryPrice: Double,
    val stake: Double, val payoutPct: Double, val expiryAtMs: Long,
    val result: String = "PENDING", val exitPrice: Double = 0.0
)

class DemoStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("demo_mode", Context.MODE_PRIVATE)
    fun balance(): Double = prefs.getFloat("balance", 10000f).toDouble()
    fun trades(): List<DemoTrade> {
        val arr = runCatching { JSONArray(prefs.getString("trades", "[]")) }
            .getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            DemoTrade(o.optString("asset"), o.optString("dir"), o.optDouble("entry"),
                o.optDouble("stake"), o.optDouble("payout"), o.optLong("expiry"),
                o.optString("result", "PENDING"), o.optDouble("exit"))
        }
    }
    private fun save(balance: Double, trades: List<DemoTrade>) {
        val arr = JSONArray()
        trades.take(100).forEach { t -> arr.put(JSONObject()
            .put("asset", t.assetLabel).put("dir", t.direction)
            .put("entry", t.entryPrice).put("stake", t.stake)
            .put("payout", t.payoutPct).put("expiry", t.expiryAtMs)
            .put("result", t.result).put("exit", t.exitPrice)) }
        prefs.edit().putFloat("balance", balance.toFloat())
            .putString("trades", arr.toString()).apply()
    }
    fun open(t: DemoTrade): Boolean {
        val b = balance()
        // v3.6: entry price/expiry thik na thakle demo trade khulbe na
        if (t.stake <= 0 || t.stake > b || t.entryPrice <= 0 ||
            !t.entryPrice.isFinite() ||
            t.expiryAtMs <= System.currentTimeMillis()) return false
        save(b - t.stake, listOf(t) + trades()); return true
    }
    /** Expiry par hole same asset-er latest price diye settle. */
    fun settle(assetLabel: String, price: Double, nowMs: Long): Int {
        var b = balance(); var settled = 0
        val updated = trades().map { t ->
            if (t.result == "PENDING" && t.assetLabel == assetLabel &&
                nowMs >= t.expiryAtMs && price > 0) {
                settled++
                val win = (t.direction == "BUY" && price > t.entryPrice) ||
                    (t.direction == "SELL" && price < t.entryPrice)
                if (win) { b += t.stake * (1 + t.payoutPct / 100.0)
                    t.copy(result = "WIN", exitPrice = price) }
                else if (price == t.entryPrice) { b += t.stake
                    t.copy(result = "DRAW", exitPrice = price) }
                else t.copy(result = "LOSS", exitPrice = price)
            } else t
        }
        if (settled > 0) save(b, updated)
        return settled
    }
    fun reset() = save(10000.0, emptyList())
}
