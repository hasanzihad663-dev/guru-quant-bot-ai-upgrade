package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * v1.5 notun feature logic — sob real hisab, fake kichu na:
 * Best Pair ranking, Daily Loss Lock, Pair Accuracy, Weekly Report,
 * Strategy Preset, OTC Weekend Mode, News Alert (ForexFactory public
 * calendar), Telegram signal, Admin Panel code record.
 */

// ---------- Strategy Preset ----------
enum class StrategyPreset(
    val label: String,
    val noteBangla: String,
    val threshold: Int,
    val minPayoutPct: Double,
    val payoutFilter: Boolean,
    val streakLimit: Int
) {
    SAFE(
        "Safe", "Sure 65% (calibrated cap) holei signal, payout kom hole skip, " +
            "por por 2 loss-e break. Signal kom, kintu sabdhan.",
        65, 80.0, true, 2
    ),
    NORMAL(
        "Normal", "Sure 62%+ hole signal. Majhari risk, beshirbhag " +
            "somoyer jonno thik ache.",
        62, 70.0, true, 3
    ),
    AGGRESSIVE(
        "Aggressive", "Sure 60%+ holei signal, payout filter off. " +
            "Signal onek beshi, vul howar chance-o beshi.",
        60, 60.0, false, 5
    );

    fun applyTo(settings: OverlaySettings): OverlaySettings = settings.copy(
        strategyPreset = name,
        highSureMode = true,
        highSureThreshold = threshold,
        minPayoutPct = minPayoutPct,
        payoutFilterEnabled = payoutFilter,
        streakGuard = true,
        streakLossLimit = streakLimit
    )

    companion object {
        fun fromName(name: String): StrategyPreset =
            entries.firstOrNull { it.name == name } ?: NORMAL
    }
}

// ---------- Daily Loss Lock ----------
data class DailyLockState(
    val locked: Boolean,
    val todayLossAmount: Double,
    val todayLossCount: Int,
    val reasonBangla: String? = null
)

object DailyLossLock {
    /**
     * Journal-er aajker LOSS result theke hisab. Limit amount ba
     * loss-count par hole lock. Admin PIN diye aajker jonno unlock
     * korle (unlockedEpochDay == aaj) lock thakbe na. Porer din
     * nijei reset (aajker loss 0 theke shuru).
     */
    fun evaluate(
        journal: List<JournalEntry>,
        enabled: Boolean,
        limitAmount: Double,
        limitCount: Int,
        unlockedEpochDay: Long = 0L,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault()
    ): DailyLockState {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val todayLosses = journal.filter {
            it.result == "LOSS" &&
                Instant.ofEpochMilli(it.timestampMs).atZone(zone)
                    .toLocalDate() == today
        }
        val amount = todayLosses.sumOf { it.stake }
        val count = todayLosses.size
        if (!enabled || unlockedEpochDay == today.toEpochDay()) {
            return DailyLockState(false, amount, count)
        }
        val amountHit = limitAmount > 0 && amount >= limitAmount
        val countHit = limitCount > 0 && count >= limitCount
        if (!amountHit && !countHit) return DailyLockState(false, amount, count)
        val reason = buildString {
            append("🛑 Daily Loss Lock: aaj loss ")
            append("$${"%.2f".format(amount)} ($count ta trade)")
            when {
                amountHit && countHit ->
                    append(" — amount limit $${"%.2f".format(limitAmount)} " +
                        "ar $limitCount loss, dutoi sesh.")
                amountHit ->
                    append(" — daily limit $${"%.2f".format(limitAmount)} sesh.")
                else -> append(" — $limitCount ta loss-er limit sesh.")
            }
            append(" Aaj ar trade nio na, kal fresh mind-e asho. " +
                "Admin PIN diye unlock kora jabe (Quotex tab).")
        }
        return DailyLockState(true, amount, count, reason)
    }
}

// ---------- Pair Accuracy + Weekly Report ----------
data class PairAccuracy(
    val assetLabel: String,
    val wins: Int,
    val losses: Int
) {
    val decided: Int get() = wins + losses
    val winPct: Int? get() =
        if (decided == 0) null else (wins * 100.0 / decided).toInt()
    val noteBangla: String
        get() = if (decided < 5) "data kom ($decided trade)"
        else "Win $wins · Loss $losses · $winPct%"
}

data class WeeklyReport(
    val wins: Int,
    val losses: Int,
    val pending: Int,
    val bestPair: PairAccuracy?,
    val worstPair: PairAccuracy?,
    val netStakeResult: Double
) {
    val decided: Int get() = wins + losses
    val winPct: Int? get() =
        if (decided == 0) null else (wins * 100.0 / decided).toInt()

    fun textBangla(): String = buildString {
        append("📊 GURU Quant Bot — Weekly Report (shesh 7 din)\n")
        append("👑 Admin: Zihad\n")
        if (decided == 0) {
            append("Ekhono kono Win/Loss mark kora nai. Journal-e result " +
                "mark korle report ekhane asbe.\n")
        } else {
            append("Win $wins · Loss $losses · Win rate $winPct%\n")
            append(
                "Journal hisabe net: " +
                    (if (netStakeResult >= 0) "+" else "-") +
                    "$${"%.2f".format(abs(netStakeResult))}\n"
            )
            bestPair?.let {
                append("🏆 Best pair: ${it.assetLabel} " +
                    "(${it.wins}W/${it.losses}L, ${it.winPct}%)\n")
            }
            worstPair?.let {
                if (it.assetLabel != bestPair?.assetLabel) {
                    append("⚠ Worst pair: ${it.assetLabel} " +
                        "(${it.wins}W/${it.losses}L, ${it.winPct}%)\n")
                }
            }
        }
        if (pending > 0) append("Pending trade: $pending ta\n")
        append("Stats sudhu nijer mark kora journal result theke. " +
            "Past result future-er guarantee na.")
    }
}

object JournalStats {

    // v9.8 safe refactor: V41-V77-er hubhu ek helper gula ekhane
    // ek jaygay; oi file-gular private helper ekhane delegate kore,
    // hisab/behavior ager motoi, sudhu duplicate code komlo.
    fun decided(entries: List<JournalEntry>): List<JournalEntry> =
        entries.filter { it.result == "WIN" || it.result == "LOSS" }
            .sortedBy { it.timestampMs }

    fun netOf(e: JournalEntry): Double = when (e.result) {
        "WIN" -> e.stake * e.payoutPct / 100.0
        "LOSS" -> -e.stake
        else -> 0.0
    }

    fun signed(v: Double): String =
        (if (v >= 0) "+" else "-") + "%.2f".format(kotlin.math.abs(v))

    fun winPct(list: List<JournalEntry>): Int =
        if (list.isEmpty()) 0
        else list.count { it.result == "WIN" } * 100 / list.size

    fun cal(ts: Long): java.util.Calendar =
        java.util.Calendar.getInstance(
            java.util.TimeZone.getTimeZone("Asia/Dubai")
        ).apply { timeInMillis = ts }

    fun session(h: Int): String = when (h) {
        in 4..11 -> "Asia sokal"; in 12..16 -> "London dupur"
        in 17..23 -> "NY sondhya"; else -> "govir rat"
    }

    fun sureBand(c: Int): String = when {
        c >= 63 -> "Sure 63%+"; c >= 58 -> "Sure 58-62%"
        else -> "Sure 58%-er niche"
    }

    fun payoutBand(p: Double): String = when {
        p >= 85 -> "payout 85%+"; p >= 75 -> "payout 75-84%"
        else -> "payout 75%-er niche"
    }
    fun pairAccuracy(journal: List<JournalEntry>): List<PairAccuracy> =
        journal.filter { it.result == "WIN" || it.result == "LOSS" }
            .groupBy { it.assetLabel }
            .map { (label, entries) ->
                PairAccuracy(
                    assetLabel = label,
                    wins = entries.count { it.result == "WIN" },
                    losses = entries.count { it.result == "LOSS" }
                )
            }
            .sortedWith(
                compareByDescending<PairAccuracy> { it.decided }
                    .thenByDescending { it.winPct ?: 0 }
            )

    /** v2.4 Daily Profit/Loss Report: aajker journal hisab. */
    fun dailyReportText(
        journal: List<JournalEntry>,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        val dayStart = nowMs - (nowMs % (24L * 3600 * 1000))
        val today = journal.filter { it.timestampMs >= dayStart }
        val wins = today.count { it.result == "WIN" }
        val losses = today.count { it.result == "LOSS" }
        val pending = today.count { it.result == "PENDING" }
        val net = today.sumOf { e ->
            when (e.result) {
                "WIN" -> e.stake * e.payoutPct / 100.0
                "LOSS" -> -e.stake
                else -> 0.0
            }
        }
        val decided = wins + losses
        return buildString {
            append("📅 Daily Report (aaj): ")
            if (decided == 0 && pending == 0) {
                append("aaj ekhono kono trade journal-e nai.")
            } else {
                append("Win $wins · Loss $losses")
                if (decided > 0) {
                    append(" · Win rate ${wins * 100 / decided}%")
                }
                append(" · Net " + (if (net >= 0) "+" else "-") +
                    "$" + "%.2f".format(kotlin.math.abs(net)))
                if (pending > 0) append(" · Pending $pending")
                append(" (journal hisab, guarantee na)")
            }
        }
    }

    fun weeklyReport(
        journal: List<JournalEntry>,
        nowMs: Long = System.currentTimeMillis()
    ): WeeklyReport {
        val week = journal.filter { it.timestampMs >= nowMs - 7L * 24 * 3600 * 1000 }
        val wins = week.count { it.result == "WIN" }
        val losses = week.count { it.result == "LOSS" }
        val net = week.sumOf { e ->
            when (e.result) {
                "WIN" -> e.stake * e.payoutPct / 100.0
                "LOSS" -> -e.stake
                else -> 0.0
            }
        }
        val accuracy = pairAccuracy(week).filter { it.decided >= 2 }
        return WeeklyReport(
            wins = wins,
            losses = losses,
            pending = week.count { it.result == "PENDING" },
            bestPair = accuracy.maxByOrNull { it.winPct ?: 0 },
            worstPair = accuracy.minByOrNull { it.winPct ?: 100 },
            netStakeResult = net
        )
    }
}

// ---------- Best Pair Finder ranking ----------
object BestPairFinder {
    /**
     * Rank: age TAKE signal (CALL/PUT) Sure% diye, tarpor WAIT.
     * Sob result real scan theke — data na pele pair list-e ashe na.
     */
    fun rank(results: List<QuotexAnalysis>): List<QuotexAnalysis> =
        results.sortedWith(
            compareByDescending<QuotexAnalysis> {
                if (it.signal == QuotexSignal.WAIT) 0 else 1
            }.thenByDescending { it.confidencePct }
                .thenByDescending { abs(it.score) }
        )

    fun best(results: List<QuotexAnalysis>): QuotexAnalysis? =
        rank(results).firstOrNull()
}

// ---------- OTC Weekend Mode ----------
object WeekendMode {
    fun isWeekend(date: LocalDate = LocalDate.now()): Boolean =
        date.dayOfWeek == DayOfWeek.SATURDAY ||
            date.dayOfWeek == DayOfWeek.SUNDAY

    /** Weekend + OTC hole active: chart scan-e beshi weight (55%). */
    fun active(
        enabled: Boolean,
        isOtc: Boolean,
        date: LocalDate = LocalDate.now()
    ): Boolean = enabled && isOtc && isWeekend(date)

    const val NOTE: String =
        "🌙 OTC Weekend Mode ON: weekend-e real forex market bondho, " +
            "Quotex OTC price puropuri Quotex-er nijer — external data " +
            "theke onek alada hote pare. Tai chart scan-e beshi weight " +
            "deya hocche (55%). Aro sabdhane, chhoto stake-e trade koro."
}

// ---------- News Alert (ForexFactory public calendar) ----------
data class NewsEvent(
    val title: String,
    val currency: String,
    val impact: String,
    val timeMs: Long,
    val forecast: String = "",
    val previous: String = ""
) {
    val isHighImpact: Boolean get() = impact.equals("High", ignoreCase = true)
}

data class NewsState(
    val events: List<NewsEvent> = emptyList(),
    val lastUpdatedMs: Long = 0L,
    val errorBangla: String? = null,
    val fromCache: Boolean = false
) {
    val upcomingHigh: List<NewsEvent>
        get() = events.filter {
            it.isHighImpact && it.timeMs >= System.currentTimeMillis() - 15 * 60_000L
        }.sortedBy { it.timeMs }
}

object NewsCalendar {
    // ForexFactory-er public weekly calendar JSON (FairEconomy mirror),
    // key lage na. Source bondho hole honest error, fake news na.
    const val URL = "https://nfs.faireconomy.media/ff_calendar_thisweek.json"

    /** Flat JSON object list parse — org.json chara, test-eo chole. */
    fun parse(json: String): List<NewsEvent> {
        val events = mutableListOf<NewsEvent>()
        val objectRegex = Regex("\\{[^{}]*\\}")
        fun field(obj: String, name: String): String =
            Regex("\"$name\"\\s*:\\s*\"([^\"]*)\"")
                .find(obj)?.groupValues?.get(1)?.trim() ?: ""
        for (match in objectRegex.findAll(json)) {
            val obj = match.value
            val title = field(obj, "title")
            val dateText = field(obj, "date")
            if (title.isEmpty() || dateText.isEmpty()) continue
            val timeMs = runCatching {
                OffsetDateTime.parse(dateText).toInstant().toEpochMilli()
            }.getOrNull() ?: continue
            events.add(
                NewsEvent(
                    title = title,
                    currency = field(obj, "country").uppercase(),
                    impact = field(obj, "impact"),
                    timeMs = timeMs,
                    forecast = field(obj, "forecast"),
                    previous = field(obj, "previous")
                )
            )
        }
        return events.sortedBy { it.timeMs }
    }

    /** Asset-er currency gula (news match-er jonno). */
    fun currenciesFor(asset: QuotexAsset): Set<String> = when (asset) {
        QuotexAsset.GOLD, QuotexAsset.SILVER, QuotexAsset.OIL,
        QuotexAsset.US30, QuotexAsset.NAS100, QuotexAsset.SPX500,
        QuotexAsset.BTCUSD, QuotexAsset.ETHUSD,
        QuotexAsset.SOLUSD, QuotexAsset.XRPUSD -> setOf("USD")
        else -> asset.label.split("/").map { it.trim() }.toSet()
    }

    /**
     * High-impact news-er 30 minute age theke 15 minute por porjonto
     * oi currency-r pair-e WAIT warning. Na hole null.
     */
    fun blockingWarning(
        events: List<NewsEvent>,
        asset: QuotexAsset,
        nowMs: Long = System.currentTimeMillis()
    ): String? {
        val currencies = currenciesFor(asset)
        val hit = events.firstOrNull { e ->
            e.isHighImpact && e.currency in currencies &&
                nowMs >= e.timeMs - 30 * 60_000L &&
                nowMs <= e.timeMs + 15 * 60_000L
        } ?: return null
        val mins = ((hit.timeMs - nowMs) / 60_000L).toInt()
        val whenText = when {
            mins > 0 -> "$mins minute pore"
            mins == 0 -> "ekhon-i"
            else -> "${-mins} minute age hoyeche"
        }
        return "📰 News Alert: ${hit.currency} high-impact news " +
            "\"${hit.title}\" $whenText. News-er somoy price hothat " +
            "ulta-palta laf dey — ekhon trade nio na, news-er " +
            "15 minute por abar scan koro."
    }
}

class NewsRepository(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("news_cache", Context.MODE_PRIVATE)
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    fun cached(): NewsState? {
        val raw = prefs.getString(KEY_JSON, null) ?: return null
        val updated = prefs.getLong(KEY_UPDATED, 0L)
        val events = NewsCalendar.parse(raw)
        if (events.isEmpty()) return null
        return NewsState(events, updated, fromCache = true)
    }

    /** Cache 30 minute-er puran holei network fetch, na hole cache. */
    suspend fun load(forceRefresh: Boolean = false): NewsState =
        withContext(Dispatchers.IO) {
            val cache = cached()
            val fresh = cache != null &&
                System.currentTimeMillis() - cache.lastUpdatedMs < 30 * 60_000L
            if (fresh && !forceRefresh) return@withContext cache!!
            try {
                val request = Request.Builder()
                    .url(NewsCalendar.URL)
                    .header("User-Agent", "Mozilla/5.0 (Android) GURU-Quant-Bot/1.5")
                    .build()
                val body = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("HTTP ${response.code}")
                    }
                    response.body?.string()
                        ?: throw IllegalStateException("empty")
                }
                val events = NewsCalendar.parse(body)
                if (events.isEmpty()) throw IllegalStateException("parse empty")
                val now = System.currentTimeMillis()
                prefs.edit().putString(KEY_JSON, body)
                    .putLong(KEY_UPDATED, now).apply()
                NewsState(events, now)
            } catch (e: Exception) {
                // v8.3: biquote calendar 2nd source (free, key lage na)
                val bqEvents = runCatching {
                    val req = Request.Builder()
                        .url(V83Strong.BIQUOTE_CALENDAR_URL)
                        .header("User-Agent", "GURU-Quant-Bot/8.3")
                        .build()
                    val b = client.newCall(req).execute().use { r ->
                        if (!r.isSuccessful) throw IllegalStateException(
                            "biquote HTTP ${r.code}")
                        r.body?.string() ?: throw IllegalStateException("empty")
                    }
                    V83Strong.parseBiquoteCalendar(b)
                }.getOrNull()
                if (!bqEvents.isNullOrEmpty()) {
                    return@withContext NewsState(
                        bqEvents, System.currentTimeMillis())
                }
                cache?.copy(
                    errorBangla = "News server theke notun data ana gelo na " +
                        "(${e.message}). Purano cache dekhano hocche."
                ) ?: NewsState(
                    errorBangla = "News data pawa jacche na (${e.message}). " +
                        "Internet check kore abar try koro — fake news " +
                        "time dekhano hobe na."
                )
            }
        }

    companion object {
        private const val KEY_JSON = "calendar_json"
        private const val KEY_UPDATED = "updated_ms"
    }
}

// ---------- Telegram Signal ----------
object TelegramSignal {
    fun formatMessage(analysis: QuotexAnalysis): String {
        val dir = when (analysis.signal) {
            QuotexSignal.CALL -> "🟢 CALL ↑ (Upor / Buy)"
            QuotexSignal.PUT -> "🔴 PUT ↓ (Niche / Sell)"
            QuotexSignal.WAIT -> "🟡 WAIT (Ekhon nio na)"
        }
        return buildString {
            append("🤖 GURU Quant Bot Signal\n")
            append("👑 Admin: Zihad\n\n")
            append("${analysis.asset.label}")
            if (analysis.isOtc) append(" OTC")
            append(" · Expiry ${analysis.expiry.label}\n")
            append("$dir\n")
            append("Sure: ${analysis.confidencePct}% · Score: ${analysis.score}\n")
            analysis.suggestedExpiryLabel?.let {
                append("Suggested expiry: $it\n")
            }
            append("\n⚠ Sure% mane confidence, win guarantee na. " +
                "Nijer risk-e trade koro, demo-te practice koro.")
        }
    }

    fun formatTestMessage(): String =
        "✅ GURU Quant Bot — Telegram connect hoyeche!\n" +
            "👑 Admin: Zihad\n" +
            "Ekhon theke high-sure signal ekhane asbe. " +
            "Sure% confidence, guarantee na."

    /** Token URL-e lage (Telegram API-r niyom) — log/share kora hoy na. */
    suspend fun send(token: String, chatId: String, text: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val client = OkHttpClient.Builder()
                    .connectTimeout(8, TimeUnit.SECONDS)
                    .readTimeout(12, TimeUnit.SECONDS)
                    .build()
                val body = FormBody.Builder()
                    .add("chat_id", chatId.trim())
                    .add("text", text)
                    .build()
                val request = Request.Builder()
                    .url("https://api.telegram.org/bot${token.trim()}/sendMessage")
                    .post(body)
                    .build()
                client.newCall(request).execute().use { response ->
                    val respBody = response.body?.string() ?: ""
                    if (!response.isSuccessful ||
                        !respBody.contains("\"ok\":true")
                    ) {
                        // Token chara sudhu HTTP code — secret leak na
                        throw IllegalStateException(
                            "Telegram HTTP ${response.code} — token/chat ID " +
                                "check koro, bot-ke channel-e admin korecho kina dekho."
                        )
                    }
                }
            }
        }
}

// ---------- Admin Panel: code record (local) ----------
data class AdminCodeRecord(
    val id: String,
    val personName: String,
    val expiryLabel: String,
    val expiryEpochDay: Long, // 0 = unlimited
    val createdMs: Long,
    val codeHash: String,
    val referralName: String = ""
) {
    fun isActive(todayEpochDay: Long = LocalDate.now().toEpochDay()): Boolean =
        expiryEpochDay == 0L || expiryEpochDay >= todayEpochDay

    fun statusBangla(todayEpochDay: Long = LocalDate.now().toEpochDay()): String =
        if (isActive(todayEpochDay)) "🟢 Active" else "🔴 Meyad sesh"
}

/**
 * Admin Panel record — sudhu ei phone-e local. Code plain text-e
 * save hoy na, hash thake. Offline bole onno phone-e code use
 * hoyeche kina ekhan theke dekha jay na (UI-te bola ache).
 */
class AdminCodeStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("admin_panel", Context.MODE_PRIVATE)

    fun load(): List<AdminCodeRecord> {
        val raw = prefs.getString(KEY, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            AdminCodeRecord(
                id = o.optString("id"),
                personName = o.optString("name"),
                expiryLabel = o.optString("expiryLabel"),
                expiryEpochDay = o.optLong("expiryDay"),
                createdMs = o.optLong("createdMs"),
                codeHash = o.optString("codeHash"),
                referralName = o.optString("referral")
            )
        }.sortedByDescending { it.createdMs }
    }

    fun add(record: AdminCodeRecord) {
        save(listOf(record) + load())
    }

    fun delete(id: String) {
        save(load().filter { it.id != id })
    }

    fun saveAll(records: List<AdminCodeRecord>) = save(records)

    private fun save(records: List<AdminCodeRecord>) {
        val arr = JSONArray()
        records.take(100).forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id).put("name", r.personName)
                    .put("expiryLabel", r.expiryLabel)
                    .put("expiryDay", r.expiryEpochDay)
                    .put("createdMs", r.createdMs)
                    .put("codeHash", r.codeHash).put("referral", r.referralName)
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    companion object {
        private const val KEY = "code_records"

        fun hashCode(code: String): String =
            MessageDigest.getInstance("SHA-256")
                .digest(code.trim().uppercase().toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
                .take(16)

        fun expiryEpochDay(expiry: AccessExpiry): Long =
            if (expiry.days == 0L) 0L
            else LocalDate.now().toEpochDay() + expiry.days
    }
}

// ---------- AI Learning (local, journal theke) ----------
data class LearningBucket(
    val label: String,
    val wins: Int,
    val losses: Int
) {
    val decided: Int get() = wins + losses
    val winPct: Int? get() =
        if (decided == 0) null else (wins * 100.0 / decided).toInt()
}

data class LearningAdjustment(
    val scoreAdjustment: Int,
    val noteBangla: String?
)

/**
 * AI Learning — cloud AI na, local hisab: tomar journal win/loss
 * theke pair + din-er somoy (hour bucket) accuracy shikhe signal
 * score-e chhoto adjustment dey (max ±6). Data kom hole (pair-e
 * 5-er kom / somoy-e 8-er kom decided trade) kono adjustment na,
 * honest "data kom" label. Fake learning dekhano hoy na.
 */
object AiLearning {
    fun hourBucketLabel(hour: Int): String = when (hour) {
        in 0..5 -> "Rat 12–6"
        in 6..11 -> "Sokal 6–12"
        in 12..17 -> "Dupur 12–6"
        else -> "Sondha 6–12"
    }

    fun pairBuckets(journal: List<JournalEntry>): List<LearningBucket> =
        JournalStats.pairAccuracy(journal).map {
            LearningBucket(it.assetLabel, it.wins, it.losses)
        }

    fun hourBuckets(
        journal: List<JournalEntry>,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<LearningBucket> =
        journal.filter { it.result == "WIN" || it.result == "LOSS" }
            .groupBy {
                hourBucketLabel(
                    Instant.ofEpochMilli(it.timestampMs).atZone(zone).hour
                )
            }
            .map { (label, entries) ->
                LearningBucket(
                    label,
                    entries.count { it.result == "WIN" },
                    entries.count { it.result == "LOSS" }
                )
            }
            .sortedByDescending { it.decided }

    fun adjustment(
        journal: List<JournalEntry>,
        assetLabel: String,
        nowMs: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
        expiryLabel: String? = null
    ): LearningAdjustment {
        val pair = pairBuckets(journal)
            .firstOrNull { it.label == assetLabel }
        val hourLabel = hourBucketLabel(
            Instant.ofEpochMilli(nowMs).atZone(zone).hour
        )
        val hour = hourBuckets(journal, zone)
            .firstOrNull { it.label == hourLabel }
        var adj = 0
        val notes = mutableListOf<String>()
        if (pair != null && pair.decided >= 5 && pair.winPct != null) {
            val a = ((pair.winPct!! - 50) / 10).coerceIn(-4, 4)
            adj += a
            notes.add(
                "$assetLabel-e tomar win rate ${pair.winPct}% " +
                    "(${pair.decided} trade) tai signal-er jor " +
                    "${if (a >= 0) "+" else ""}$a (direction bodlay na)"
            )
        }
        if (hour != null && hour.decided >= 8 && hour.winPct != null) {
            val a = ((hour.winPct!! - 50) / 15).coerceIn(-2, 2)
            adj += a
            notes.add(
                "$hourLabel somoy-e win rate ${hour.winPct}% " +
                    "(${hour.decided} trade) tai signal-er jor " +
                    "${if (a >= 0) "+" else ""}$a"
            )
        }
        // v8.3: expiry onujayi journal weight (5+ decided hole)
        if (expiryLabel != null) {
            val exp = journal.filter {
                it.expiryLabel == expiryLabel &&
                    (it.result == "WIN" || it.result == "LOSS")
            }
            if (exp.size >= 5) {
                val wp = exp.count { it.result == "WIN" } * 100 / exp.size
                val a = ((wp - 50) / 15).coerceIn(-2, 2)
                adj += a
                notes.add(
                    "$expiryLabel expiry-te win rate $wp% " +
                        "(${exp.size} trade) tai jor " +
                        "${if (a >= 0) "+" else ""}$a")
            }
        }
        adj = adj.coerceIn(-6, 6)
        val note = if (notes.isEmpty()) {
            val decided = journal.count {
                it.result == "WIN" || it.result == "LOSS"
            }
            "🧠 AI Learning: data kom ($decided ta decided trade) — " +
                "journal-e Win/Loss mark korte thako, pair-e 5+ ar " +
                "somoy-e 8+ trade hole bot nije shikhe score adjust korbe."
        } else {
            "🧠 AI Learning: " + notes.joinToString("; ") +
                ". Mot adjustment ${if (adj >= 0) "+" else ""}$adj " +
                "(journal theke shikha, guarantee na)."
        }
        return LearningAdjustment(adj, note)
    }
}

// ---------- Auto Result Detect (OCR text theke) ----------
data class DetectedResult(
    val result: String?, // WIN / LOSS / null = sure na
    val amount: Double?,
    val noteBangla: String
)

/**
 * Quotex result screenshot-er OCR text theke win/loss detect.
 * Sure na hole result null — user-ke jiggesh korte hobe, fake
 * detect kore journal-e bosano hobe na.
 */
object ResultDetect {
    fun parse(ocrText: String): DetectedResult {
        val text = ocrText.lowercase()
        val amount = Regex("""[+\-]?\s*\$?\s*(\d+(?:\.\d{1,2})?)""")
            .findAll(ocrText)
            .mapNotNull { it.groupValues[1].toDoubleOrNull() }
            .filter { it in 0.1..100000.0 }
            .maxOrNull()
        val winWords = listOf(
            "win", "won", "profit", "successful", "payout"
        )
        val lossWords = listOf(
            "loss", "lost", "lose", "failed", "unsuccessful"
        )
        val hasWin = winWords.any { text.contains(it) }
        val hasLoss = lossWords.any { text.contains(it) }
        val plusAmount = Regex("""\+\s*\$?\s*\d""").containsMatchIn(ocrText)
        val minusAmount = Regex("""-\s*\$?\s*\d""").containsMatchIn(ocrText)
        return when {
            hasWin && !hasLoss -> DetectedResult(
                "WIN", amount,
                "Screenshot-e WIN/profit lekha pawa geche" +
                    (amount?.let { ", amount $$it" } ?: "") +
                    ". Thik thakle confirm koro."
            )
            hasLoss && !hasWin -> DetectedResult(
                "LOSS", amount,
                "Screenshot-e LOSS lekha pawa geche" +
                    (amount?.let { ", amount $$it" } ?: "") +
                    ". Thik thakle confirm koro."
            )
            plusAmount && !minusAmount -> DetectedResult(
                "WIN", amount,
                "Screenshot-e +amount dekha jacche, WIN hote pare. " +
                    "Sure hoye confirm koro."
            )
            minusAmount && !plusAmount -> DetectedResult(
                "LOSS", amount,
                "Screenshot-e -amount dekha jacche, LOSS hote pare. " +
                    "Sure hoye confirm koro."
            )
            else -> DetectedResult(
                null, amount,
                "Screenshot theke sure bujha gelo na. Nije Win ba " +
                    "Loss select kore journal-e add koro."
            )
        }
    }
}

// ---------- Voice Command parse ----------
object VoiceCommand {
    /** "scan koro" / "best pair" / "upor naki niche" -> action name. */
    fun parse(spoken: String): String? {
        val text = spoken.lowercase()
        return when {
            text.contains("best") || text.contains("valo pair") ||
                text.contains("bhalo pair") -> "BEST_PAIR"
            text.contains("scan") || text.contains("check") ||
                text.contains("upor") || text.contains("niche") ||
                text.contains("signal") -> "SCAN"
            else -> null
        }
    }
}

// ---------- Mentor Mode lessons ----------
data class MentorLesson(val title: String, val bodyBangla: String)

object MentorMode {
    val lessons = listOf(
        MentorLesson(
            "1. Scan Kivabe Korba",
            "Quotex khule floating SCAN button-e chap dao. Bot samner " +
                "chart + live data miliye BUY/SELL/WAIT bolbe. Candle " +
                "close-er age auto-scan-o hoy."
        ),
        MentorLesson(
            "2. CALL / PUT Mane Ki",
            "CALL (BUY ↑) mane price upor jabe bole bot mone kore. " +
                "PUT (SELL ↓) mane price niche jabe. WAIT mane ekhon " +
                "trade nio na — direction clear na."
        ),
        MentorLesson(
            "3. Sure% Ar Score",
            "Sure% holo bot-er confidence, win guarantee na. 70% sure " +
                "mane 100 bar-e pray 70 bar thik hote pare, 30 bar vul. " +
                "Score + hole upor, - hole niche jhukche."
        ),
        MentorLesson(
            "4. Kokhon Trade Niba Na",
            "News-er somoy, payout kom hole, por por loss hole, " +
                "Daily Loss Lock on hole — bot WAIT bolle trade nio na. " +
                "Karon card-e lekha thake."
        ),
        MentorLesson(
            "5. Risk Management",
            "Ek trade-e capital-er 1-2%-er beshi dio na. Daily loss " +
                "limit set koro. Loss hole revenge trade (boro amount " +
                "diye ferot ana) koro na."
        ),
        MentorLesson(
            "6. Age Demo, Pore Real",
            "Age demo account-e practice kore journal-e Win/Loss mark " +
                "koro. Bot tomar result theke shikhbe (AI Learning), " +
                "ar tumi bujhba kon pair-e tumi valo."
        ),
        MentorLesson(
            "7. OTC Sabdhanota",
            "Quotex OTC price Quotex-er nijer price, external data " +
                "theke alada hote pare — weekend-e aro beshi. Chart " +
                "scan result-er sathe miliye dekho."
        )
    )

    // ---- v1.7: video-style step guide (ekta kore step, Next/Back) ----
    data class MentorStep(
        val title: String,
        val bodyBangla: String,
        val tipBangla: String
    )

    val steps = listOf(
        MentorStep(
            "Step 1: Pair Bacho",
            "Quotex-e je pair trade korba, bot-eo sei pair select koro. " +
                "OTC hole OTC, Live hole Live select koro — vul pair-e " +
                "scan korle signal-o vul pair-er asbe.",
            "Tip: 🏆 Best button chaple bot sob pair scan kore " +
                "sobcheye strong pair-ta dekhiye dey."
        ),
        MentorStep(
            "Step 2: Scan Koro",
            "Quotex khule floating 🔍 SCAN button-e chap dao. Bot " +
                "screen-er chart + live market data miliye hisab kore " +
                "chhoto card-e verdict dekhabe.",
            "Tip: Auto-scan ON thakle candle close-er 5 second age nijei scan hoy."
        ),
        MentorStep(
            "Step 3: Verdict Poro",
            "BUY ↑ / CALL mane upor jete pare, SELL ↓ / PUT mane niche " +
                "jete pare, WAIT mane ekhon trade nio na. Card-e Sure% " +
                "ar Score-o thake — Score + hole upor, - hole niche.",
            "Tip: Details chaple prottek indicator-er karon dekhte parba."
        ),
        MentorStep(
            "Step 4: Sure% Miliye Dekho",
            "Sure% holo bot-er confidence, win guarantee na. Tomar " +
                "set kora threshold (jemon 70%) par holei bot trade " +
                "nite bolbe; na hole WAIT + karon card-e lekha thakbe.",
            "Tip: Threshold beshi dile signal kom asbe, kintu sabdhan."
        ),
        MentorStep(
            "Step 5: WAIT Hole Karon Poro",
            "WAIT asle card-e karon lekha thake — payout kom, news, " +
                "daily loss limit, chart-indicator ulta, ba Sure kom. " +
                "Karon na bujhe jor kore trade nio na.",
            "Tip: Next candle-e abar scan koro, market bodle jete pare."
        ),
        MentorStep(
            "Step 6: Expiry Ar Amount",
            "Bot-er suggested expiry dekhe Quotex-e sei expiry set koro. " +
                "Amount capital-er 1-2%-er beshi dio na — ek trade-e " +
                "boro amount mane ekbare boro loss-er risk.",
            "Tip: Payout 70%-er niche hole oi pair skip koro."
        ),
        MentorStep(
            "Step 7: Trade Sesh-e Journal",
            "Trade sesh hole journal-e Win/Loss mark koro. Bot tomar " +
                "result theke shikhbe (AI Learning), Pair Accuracy ar " +
                "Weekly Report-o journal thekei hisab hoy.",
            "Tip: Auto Screenshot Journal ON thakle scan-er screenshot " +
                "+ signal nijei journal-e save hoy."
        ),
        MentorStep(
            "Step 8: Age Demo, Pore Real",
            "Age demo account-e practice koro. Journal-e nijer win " +
                "rate dekhe bujho kon pair/somoy-e tumi valo, tarpor " +
                "chhoto amount-e real shuru koro.",
            "Tip: Por por loss hole break nao — revenge trade koro na."
        )
    )

    /** Trade neyar age checklist (shesh step-e tick dite hoy). */
    val preTradeChecklist = listOf(
        "Verdict BUY/SELL asche, WAIT na",
        "Sure% amar threshold par koreche",
        "Card-e kono WAIT karon / warning nai",
        "Payout 70% ba tar beshi",
        "Daily loss limit ekhono baki ache",
        "News-er somoy na (News Alert clear)",
        "Amount capital-er 1-2%-er moddhe",
        "Expiry bot-er suggestion-er sathe mileche"
    )
}
