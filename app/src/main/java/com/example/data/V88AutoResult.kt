package com.example.data

import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * v8.8 Auto Win/Loss: PENDING journal entry-r expiry sesh hole
 * bot nijei external real price diye Win/Loss mark kore journal-e
 * add kore dibe — user-ke manual chap dite hobe na.
 *
 * Honest niyom:
 * - Entry price = scan-er somoy-er external price (JournalEntry.price),
 *   exit price = expiry-r por external real market-er sesh close.
 *   Quotex OTC price alada hote pare — note dekhano hoy, manual
 *   correction-er option thake.
 * - Exit price entry-r soman hole / entry price 0 hole / asset
 *   na mille / data fetch fail hole PENDING-i thakbe, fake
 *   Win/Loss bosano hobe na. Pore abar try hobe.
 * - Manual mark kora entry auto kokhonoi overwrite korbe na
 *   (sudhu still-PENDING entry update hoy, fresh load kore).
 */
object JournalAutoResult {

    /** Expiry label theke second: "5s"/"15s"/"30s"/"1m"/"2m"/"3m"/
     *  "5m"/"15m"/"30m"/"45m"/"1h". Na mille null. */
    fun expirySeconds(label: String): Long? {
        val clean = label.trim().lowercase()
        QuotexExpiry.entries.firstOrNull { it.label == clean }
            ?.let { return it.seconds.toLong() }
        val m = Regex("^(\\d+)\\s*(s|m|h)$").matchEntire(clean)
            ?: return null
        val n = m.groupValues[1].toLongOrNull() ?: return null
        if (n <= 0) return null
        return when (m.groupValues[2]) {
            "s" -> n
            "m" -> n * 60
            else -> n * 3600
        }
    }

    /** Entry-r expiry sesh hoyeche kina (PENDING holei). */
    fun isDue(entry: JournalEntry, nowMs: Long): Boolean {
        if (entry.result != "PENDING") return false
        val sec = expirySeconds(entry.expiryLabel) ?: return false
        return nowMs >= entry.timestampMs + sec * 1000L
    }

    /** Due howar somoy (ms), expiry parse na hole null. */
    fun dueAtMs(entry: JournalEntry): Long? {
        val sec = expirySeconds(entry.expiryLabel) ?: return null
        return entry.timestampMs + sec * 1000L
    }

    /** CALL/BUY = +1 (upor), PUT/SELL = -1 (niche), onno = 0. */
    fun direction(signalLabel: String): Int {
        val s = signalLabel.trim().uppercase()
        return when {
            s.startsWith("CALL") || s.startsWith("BUY") -> 1
            s.startsWith("PUT") || s.startsWith("SELL") -> -1
            else -> 0
        }
    }

    /**
     * Exit price diye result: "WIN"/"LOSS", na hole null
     * (PENDING thakbe). CALL: exit > entry = WIN, exit < entry =
     * LOSS. PUT ulta. Soman price / price 0 / direction ajana
     * hole null — fake mark na.
     */
    fun decide(entry: JournalEntry, exitPrice: Double): String? {
        if (entry.result != "PENDING") return null
        if (entry.price <= 0.0 || entry.price.isNaN()) return null
        if (exitPrice <= 0.0 || exitPrice.isNaN()) return null
        val dir = direction(entry.signalLabel)
        if (dir == 0) return null
        if (exitPrice == entry.price) return null
        val wentUp = exitPrice > entry.price
        return if ((dir > 0) == wentUp) "WIN" else "LOSS"
    }

    /**
     * Asset label theke QuotexAsset: "SOL/USD OTC", "EUR/USD (OTC)",
     * "Gold (XAU/USD)" — OTC suffix bad diye label match.
     * Na mille null (PENDING thakbe, fake price na).
     */
    fun assetForLabel(label: String): QuotexAsset? {
        val clean = stripOtc(label)
        if (clean.isBlank()) return null
        QuotexAsset.entries.firstOrNull {
            it.label.equals(clean, ignoreCase = true)
        }?.let { return it }
        // "XAU/USD" / "XAG/USD" / "WTI" alias
        return when (clean.uppercase()) {
            "XAU/USD", "GOLD" -> QuotexAsset.GOLD
            "XAG/USD", "SILVER" -> QuotexAsset.SILVER
            "WTI", "OIL" -> QuotexAsset.OIL
            else -> QuotexAsset.entries.firstOrNull {
                stripOtc(it.label).equals(clean, ignoreCase = true)
            }
        }
    }

    /** Label theke OTC suffix bad: "SOL/USD OTC" -> "SOL/USD". */
    fun stripOtc(label: String): String = label.trim()
        .replace(Regex("(?i)\\s*\\(?\\bOTC\\b\\)?\\s*$"), "")
        .trim()

    /** OTC hole honest note, na hole faka. */
    fun otcNote(entry: JournalEntry): String =
        if (entry.isOtc) {
            "OTC price alada hote pare, vul hole manual Win/Loss chap daw"
        } else {
            ""
        }

    private fun fmt(entry: JournalEntry, v: Double): String {
        val asset = assetForLabel(entry.assetLabel)
        return asset?.fmtPrice(v)
            ?: if (v == 0.0) "--" else "%,.5f".format(v)
                .trimEnd('0').trimEnd('.')
    }

    /**
     * Journal card-er auto result line:
     * "✅ Auto Win — entry 123.45 → exit 124.10".
     * Auto mark na hole null.
     */
    fun resultLine(entry: JournalEntry): String? {
        if (!entry.autoResult) return null
        val mark = when (entry.result) {
            "WIN" -> "✅ Auto Win"
            "LOSS" -> "❌ Auto Loss"
            else -> return null
        }
        return "$mark — entry ${fmt(entry, entry.price)}" +
            " → exit ${fmt(entry, entry.exitPrice)}"
    }

    /**
     * Floating card-er chhoto line: "Sesh: ✅ Win SOL/USD".
     * Auto result na thakle null (card-e line asbe na).
     */
    fun cardLine(entry: JournalEntry?): String? {
        if (entry == null || !entry.autoResult) return null
        val mark = when (entry.result) {
            "WIN" -> "✅ Win"
            "LOSS" -> "❌ Loss"
            else -> return null
        }
        return "Sesh: $mark ${stripOtc(entry.assetLabel)}"
    }

    /** Sesh auto-mark kora entry (journal theke). */
    fun lastAutoEntry(entries: List<JournalEntry>): JournalEntry? =
        entries.filter {
            it.autoResult && (it.result == "WIN" || it.result == "LOSS")
        }.maxByOrNull { it.timestampMs }

    /**
     * v9.8 fix (Claude review): exit price = expiry muhurter
     * sobcheye kacher 1m candle-er CLOSE, ekhonkar sesh candle na.
     * Candle close time (open + 60s) expiry theke 30 second-er
     * beshi dure hole null — entry PENDING thakbe, vul dam diye
     * Win/Loss bosbe na. Ekhono sesh na howa candle (close time
     * future-e) neya hoy na, karon tar "close" ekhonkar dam.
     * App onek pore khulleo expiry-r candle-i hisab hobe.
     */
    fun exitPriceFromCandles(
        candles: List<Candle>, dueAtMs: Long, nowMs: Long
    ): Double? {
        val dueSec = dueAtMs / 1000L
        return candles
            .filter { it.close > 0.0 && !it.close.isNaN() }
            .map { it to (it.timestampSec + 60L) }
            .filter { (_, closeSec) ->
                closeSec * 1000L <= nowMs + 5_000L &&
                    kotlin.math.abs(closeSec - dueSec) <= 30L
            }
            .minByOrNull { (_, closeSec) ->
                kotlin.math.abs(closeSec - dueSec)
            }?.first?.close
    }

    /**
     * Exit price diye auto-mark kora entry banay; decide na hole
     * null (PENDING-i thakbe).
     */
    fun applyResult(entry: JournalEntry, exitPrice: Double): JournalEntry? {
        val result = decide(entry, exitPrice) ?: return null
        return entry.copy(
            result = result,
            exitPrice = exitPrice,
            autoResult = true,
            resultNote = otcNote(entry).ifBlank {
                "Expiry-r candle-er external price diye auto mark (30s porjonto edik-odik hote pare)"
            }
        )
    }

    /**
     * Manual Win/Loss mark (correction shoho): auto result
     * bodlale seta manual hoye jay, auto line ar dekhabe na.
     */
    fun manualMark(entry: JournalEntry, result: String): JournalEntry =
        entry.copy(
            result = result,
            autoResult = false,
            resultNote = if (entry.autoResult) {
                "Manual-e thik kora (auto result bodlano)"
            } else {
                entry.resultNote
            }
        )
}

/**
 * Due PENDING entry gula external real price diye resolve kore.
 * Crypto: selected server theke (fallback shoho) 1m candle-er
 * sesh close. Forex/metals/indices: YahooDataSource (TwelveData
 * key thakle seta diye, na hole biquote/Yahoo) 1m sesh close.
 *
 * Race-safe: prottek entry-r jonno fetch-er por store theke fresh
 * load kore sudhu still-PENDING holei update — manual mark ba
 * onno scan-er notun entry muche/overwrite hobe na. Ekbare ekta
 * resolve run-i cholbe (mutex), floating service ar app dui
 * jayga theke dakleo double hobe na.
 */
object JournalAutoResolver {
    private val mutex = Mutex()

    /** Ekbare sorboccho koyta due entry try hobe (battery/API sane). */
    const val MAX_PER_RUN = 10

    /**
     * Due pending gula resolve try kore; jeta auto-mark holo
     * segula return kore. Fetch fail / soman price / price 0 /
     * asset na mille entry PENDING-i thake.
     */
    suspend fun resolveDue(
        context: Context,
        nowMs: Long = System.currentTimeMillis()
    ): List<JournalEntry> {
        if (!mutex.tryLock()) return emptyList()
        try {
            val store = JournalStore(context)
            // v9.8: notun entry age — purano atke thaka (data na
            // pawa) entry notun gula-ke block korbe na. Asset/price
            // na thaka entry slot-i nibe na.
            val due = store.load()
                .filter { JournalAutoResult.isDue(it, nowMs) }
                .filter {
                    it.price > 0.0 &&
                        JournalAutoResult.assetForLabel(it.assetLabel) != null
                }
                .sortedByDescending { it.timestampMs }
                .take(MAX_PER_RUN)
            if (due.isEmpty()) return emptyList()
            val resolved = mutableListOf<JournalEntry>()
            for (entry in due) {
                val exitPrice = runCatching {
                    fetchExitPrice(context, entry, nowMs)
                }.getOrNull() ?: continue
                // Fetch-er por fresh load: majhe manual mark hoye
                // gele ba entry muche gele overwrite hobe na
                val fresh = store.load()
                val current = fresh.firstOrNull { it.id == entry.id }
                    ?: continue
                if (current.result != "PENDING") continue
                val marked = JournalAutoResult
                    .applyResult(current, exitPrice) ?: continue
                store.save(fresh.map {
                    if (it.id == marked.id) marked else it
                })
                resolved.add(marked)
            }
            return resolved
        } finally {
            mutex.unlock()
        }
    }

    /** Expiry-r candle-er external real exit price; na pele null. */
    private suspend fun fetchExitPrice(
        context: Context,
        entry: JournalEntry,
        nowMs: Long
    ): Double? {
        if (entry.price <= 0.0) return null
        val dueAt = JournalAutoResult.dueAtMs(entry) ?: return null
        val asset = JournalAutoResult.assetForLabel(entry.assetLabel)
            ?: return null
        val candles = if (asset.cryptoPair != null) {
            MarketDataRepository().fetchCandlesWithFallback(
                BotStateHolder.settings.value.selectedServer,
                asset.cryptoPair, Timeframe.M1
            ).first
        } else {
            val symbol = asset.yahooSymbol ?: return null
            YahooDataSource(
                twelveDataKey = {
                    SecureKeyStore(context.applicationContext)
                        .loadSecret(SecureKeyStore.TWELVEDATA_KEY)
                },
                alphaVantageKey = {
                    SecureKeyStore(context.applicationContext)
                        .loadSecret(SecureKeyStore.ALPHAVANTAGE_KEY)
                }).fetchCandlesWithSource(symbol, Timeframe.M1).first
        }
        return JournalAutoResult.exitPriceFromCandles(candles, dueAt, nowMs)
    }
}
