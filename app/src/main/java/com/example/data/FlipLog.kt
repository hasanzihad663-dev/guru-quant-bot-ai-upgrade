package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** v9.4 Flip Log: ek chart/server-e candle by candle direction
 *  record. BUY=CALL, SELL=PUT, CENTER=WAIT. Proti candle-e ekta
 *  entry (expiry window dedupe), tai direction atke thakle
 *  sequence-e ek-i direction bar bar dekhabe — lukano jabe na. */
data class FlipEntry(
    val pair: String,
    val server: String,
    val direction: String, // BUY / SELL / CENTER
    val score: Int,
    val surePct: Int,
    val expiryLabel: String,
    val timestampMs: Long
)

object FlipLog {
    private const val PREFS = "flip_log"
    private const val KEY = "entries"
    const val MAX_ENTRIES = 300

    fun directionOf(signal: QuotexSignal): String = when (signal) {
        QuotexSignal.CALL -> "BUY"
        QuotexSignal.PUT -> "SELL"
        QuotexSignal.WAIT -> "CENTER"
    }

    /** Ek candle-e ek entry: sesh entry ek-i pair+server ar
     *  expiry window-r moddhe hole notun entry na. Pair/server
     *  bodle gele notun session, entry hobe. */
    fun shouldRecord(
        entries: List<FlipEntry>, pair: String, server: String,
        nowMs: Long, windowMs: Long
    ): Boolean {
        val last = entries.firstOrNull() ?: return true
        if (last.pair != pair || last.server != server) return true
        return nowMs - last.timestampMs >= windowMs.coerceAtLeast(5_000L)
    }

    /** Verdict sudhu recorded sequence theke. */
    fun verdict(entries: List<FlipEntry>): String {
        if (entries.size < 3) {
            return "Ekhono porjapto record nai (${entries.size} candle) — " +
                "aro scan lagbe, cycled/stuck bola jabe na."
        }
        val dirs = entries.map { it.direction }.toSet()
        val flips = entries.zipWithNext().count { (a, b) ->
            a.direction != b.direction
        }
        return when {
            dirs.size == 3 ->
                "CYCLED ✅ BUY, CENTER, SELL — tin-tai eseche, " +
                    "$flips bar direction bodleche (${entries.size} candle)."
            dirs.size == 1 ->
                "STUCK ⚠ ${entries.size} candle-e sudhu " +
                    "${entries.first().direction} — direction bodlayni."
            else ->
                "PARTIAL: ${dirs.joinToString("+")} eseche, " +
                    "$flips bar bodleche (${entries.size} candle) — " +
                    "tin-ta direction ekhono aseni."
        }
    }

    fun summaryText(entries: List<FlipEntry>): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val ordered = entries.reversed()
        val sb = StringBuilder()
        sb.appendLine("GURU Quant Bot v10.1 — Flip Log")
        sb.appendLine("Export: ${fmt.format(Date())}")
        if (ordered.isNotEmpty()) {
            sb.appendLine(
                "Pair: ${ordered.last().pair} · Server: " +
                    "${ordered.last().server} · Expiry: " +
                    ordered.last().expiryLabel
            )
        }
        sb.appendLine("Verdict: ${verdict(ordered)}")
        sb.appendLine("Sure% = confidence, win guarantee na (cap 65%).")
        sb.appendLine("---")
        ordered.forEachIndexed { i, e ->
            sb.appendLine(
                "${i + 1}. ${fmt.format(Date(e.timestampMs))} " +
                    "${e.pair} ${e.direction} Score ${e.score} " +
                    "Sure ${e.surePct.coerceAtMost(65)}% [${e.server}]"
            )
        }
        if (ordered.isEmpty()) sb.appendLine("Kono record nai ekhono.")
        return sb.toString()
    }

    fun record(
        context: Context, pair: String, server: String,
        signal: QuotexSignal, score: Int, surePct: Int,
        expiryLabel: String, expirySeconds: Int
    ) {
        runCatching {
            val store = FlipLogStore(context)
            val entries = store.load()
            val now = System.currentTimeMillis()
            val windowMs = (expirySeconds * 1000L).coerceIn(15_000L, 60_000L)
            if (!shouldRecord(entries, pair, server, now, windowMs)) return
            val entry = FlipEntry(
                pair, server, directionOf(signal), score,
                surePct.coerceAtMost(65), expiryLabel, now
            )
            store.save((listOf(entry) + entries).take(MAX_ENTRIES))
        }
    }

    /** Summary text file baniye share sheet khole. */
    fun shareSummary(context: Context): Boolean = runCatching {
        val text = summaryText(FlipLogStore(context).load())
        val dir = File(context.cacheDir, "signal_cards").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US)
            .format(Date())
        val file = File(dir, "GURU-Flip-Log-$stamp.txt")
        file.writeText(text)
        val uri = FileProvider.getUriForFile(
            context, "${context.packageName}.fileprovider", file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, "GURU Quant Bot Flip Log")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Flip Log share koro")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        true
    }.getOrDefault(false)
}

class FlipLogStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("flip_log", Context.MODE_PRIVATE)

    fun load(): List<FlipEntry> {
        val raw = prefs.getString("entries", "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrNull()
            ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            FlipEntry(
                pair = o.optString("pair"),
                server = o.optString("server"),
                direction = o.optString("dir"),
                score = o.optInt("score"),
                surePct = o.optInt("sure"),
                expiryLabel = o.optString("expiry"),
                timestampMs = o.optLong("ts")
            )
        }
    }

    fun save(entries: List<FlipEntry>) {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(JSONObject().apply {
                put("pair", e.pair); put("server", e.server)
                put("dir", e.direction); put("score", e.score)
                put("sure", e.surePct); put("expiry", e.expiryLabel)
                put("ts", e.timestampMs)
            })
        }
        prefs.edit().putString("entries", arr.toString()).apply()
    }

    fun clear() {
        prefs.edit().remove("entries").apply()
    }
}
