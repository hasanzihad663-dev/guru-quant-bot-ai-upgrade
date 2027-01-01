package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * v9.1 free data full use — shob real, fake/shared key na:
 * 1) TwelveData free Basic ($0, 800 credit/day, 8/min): cache +
 *    rate guard (nijer cap 7/min, 750/day), 429 cooldown, usage
 *    estimate, fallback biquote/Alpha/Yahoo. US index (DJI/SPX/NDX)
 *    free Basic-e nai (Grow+) — tai index-e TwelveData call-i hoy
 *    na, Yahoo free data. Indicator server endpoint credit khay
 *    bole indicator local compute (candle theke, ager engine).
 *    News/economic calendar TwelveData free-te nai — ager biquote
 *    calendar + ForexFactory source-i thake, honest.
 * 2) Alpha Vantage optional nijer free key (25/day): candle
 *    fallback, nijer cap 20/day. Finnhub optional nijer free key:
 *    stock quote + market news headline. Key encrypted save.
 * 3) Keyless real: Frankfurter (ECB daily reference rate),
 *    CoinGecko public price. Stooq check-e JS bot-verify elo,
 *    exchangerate.host ekhon key lage — tai add kora hoyni.
 * 4) Binance + Kraken public (key lage na): bookTicker, aggTrades
 *    flow, avgPrice, exchangeInfo status, futures long/short +
 *    taker ratio (geo-block hole honest 0), Kraken Depth/Trades/
 *    Spread/AssetPairs. Cache 60s, Kraken spacing guard, mot
 *    adjustment cap ±3 — ek BUY/SELL/CENTER score-ei jay.
 * Quotex auto-trade na, Sure cap 65, win guarantee na.
 */

// ---------- Pure rate guard (test kora jay) ----------
class RateGuard(
    val maxPerMinute: Int,
    val maxPerDay: Int,
    val cooldownMs: Long = 60_000L
) {
    private val minuteHits = ArrayDeque<Long>()
    private var dayKey: Long = -1L
    var usedToday: Int = 0
        private set
    var cooldownUntilMs: Long = 0L
        private set
    var lastBlockReason: String? = null
        private set

    @Synchronized
    fun restore(day: Long, used: Int) {
        dayKey = day; usedToday = used
    }

    @Synchronized
    fun currentDayKey(nowMs: Long): Long = nowMs / 86_400_000L

    @Synchronized
    fun tryAcquire(nowMs: Long): Boolean {
        val day = currentDayKey(nowMs)
        if (day != dayKey) { dayKey = day; usedToday = 0 }
        if (nowMs < cooldownUntilMs) {
            lastBlockReason = "rate-limit cooldown cholche"
            return false
        }
        if (usedToday >= maxPerDay) {
            lastBlockReason = "ajker free quota sesh (nijer cap " +
                "$maxPerDay/day) — free server fallback"
            return false
        }
        while (minuteHits.isNotEmpty() &&
            nowMs - minuteHits.first() >= 60_000L) minuteHits.removeFirst()
        if (minuteHits.size >= maxPerMinute) {
            lastBlockReason = "minute limit (free cap rakha) — " +
                "free server fallback"
            return false
        }
        minuteHits.addLast(nowMs)
        usedToday++
        lastBlockReason = null
        return true
    }

    @Synchronized
    fun recordRateLimited(nowMs: Long) {
        cooldownUntilMs = nowMs + cooldownMs
        lastBlockReason = "server 429 rate-limit — cooldown, " +
            "free server fallback"
    }

    @Synchronized
    fun usedTodayAt(nowMs: Long): Int =
        if (currentDayKey(nowMs) != dayKey) 0 else usedToday
}

// ---------- TwelveData guard + cache + status ----------
object TwelveDataGuard {
    val guard = RateGuard(maxPerMinute = 7, maxPerDay = 750)
    private val cache = mutableMapOf<String, Pair<Long, List<Candle>>>()
    @Volatile var lastSuccessMs: Long = 0L
        private set
    @Volatile var lastFallbackReason: String? = null
        private set
    @Volatile private var prefs: android.content.SharedPreferences? = null

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext
            .getSharedPreferences("twelvedata_guard", Context.MODE_PRIVATE)
        prefs = p
        guard.restore(p.getLong("day", -1L), p.getInt("used", 0))
        lastSuccessMs = p.getLong("lastSuccess", 0L)
    }

    fun cacheTtlMs(tf: Timeframe): Long = when (tf) {
        Timeframe.M1 -> 20_000L
        Timeframe.M5 -> 60_000L
        Timeframe.M15 -> 120_000L
        Timeframe.H1 -> 300_000L
        Timeframe.H4 -> 600_000L
        Timeframe.D1 -> 1_800_000L
    }

    @Synchronized
    fun cached(symbol: String, tf: Timeframe, nowMs: Long): List<Candle>? {
        val hit = cache["$symbol|${tf.name}"] ?: return null
        return if (nowMs - hit.first < cacheTtlMs(tf)) hit.second else null
    }

    @Synchronized
    fun putCache(symbol: String, tf: Timeframe, candles: List<Candle>,
                 nowMs: Long) {
        cache["$symbol|${tf.name}"] = nowMs to candles
        lastSuccessMs = nowMs
        lastFallbackReason = null
        prefs?.edit()
            ?.putLong("day", guard.currentDayKey(nowMs))
            ?.putInt("used", guard.usedTodayAt(nowMs))
            ?.putLong("lastSuccess", nowMs)?.apply()
    }

    fun tryAcquire(nowMs: Long): Boolean {
        val ok = guard.tryAcquire(nowMs)
        if (!ok) lastFallbackReason = guard.lastBlockReason
        prefs?.edit()
            ?.putLong("day", guard.currentDayKey(nowMs))
            ?.putInt("used", guard.usedTodayAt(nowMs))?.apply()
        return ok
    }

    fun recordFailure(reason: String, rateLimited: Boolean, nowMs: Long) {
        if (rateLimited) guard.recordRateLimited(nowMs)
        lastFallbackReason = reason
    }

    fun statusLine(hasKey: Boolean, nowMs: Long): String {
        val used = guard.usedTodayAt(nowMs)
        val last = if (lastSuccessMs > 0L) {
            val mins = ((nowMs - lastSuccessMs) / 60_000L).coerceAtLeast(0)
            "sesh success ${mins} min age"
        } else "ekhono success nai"
        val fb = lastFallbackReason?.let { " · fallback karon: $it" } ?: ""
        return if (hasKey) {
            "TwelveData: key ache ✅ · ajke ~$used/800 credit " +
                "(app-er hisab, cache-e credit bache) · $last$fb · " +
                "quota sesh hole biquote/Yahoo fallback"
        } else {
            "TwelveData: key nai — free server (biquote/Yahoo/" +
                "exchange) cholche. Nijer free key bosale forex/" +
                "gold/crypto/stock candle TwelveData theke asbe."
        }
    }
}

// ---------- Alpha Vantage (optional nijer free key, 25/day) ----------
object AlphaVantage {
    val guard = RateGuard(maxPerMinute = 4, maxPerDay = 20)
    private val cache = mutableMapOf<String, Pair<Long, List<Candle>>>()

    fun symbol(yahooSymbol: String): String? = when (yahooSymbol) {
        "EURUSD=X" -> "EUR/USD"; "GBPUSD=X" -> "GBP/USD"
        "USDJPY=X" -> "USD/JPY"; "AUDUSD=X" -> "AUD/USD"
        "USDCAD=X" -> "USD/CAD"; "USDCHF=X" -> "USD/CHF"
        "NZDUSD=X" -> "NZD/USD"; "EURGBP=X" -> "EUR/GBP"
        "AAPL", "MSFT", "NVDA", "TSLA" -> yahooSymbol
        else -> null // gold/index/crypto Alpha free-te durbol, fake na
    }

    fun url(sym: String, tf: Timeframe, key: String): String {
        val enc = java.net.URLEncoder.encode(sym, "UTF-8")
        val k = java.net.URLEncoder.encode(key, "UTF-8")
        return if (sym.contains("/")) {
            val (from, to) = sym.split("/")
            val interval = when (tf) {
                Timeframe.M1 -> "1min"; Timeframe.M5 -> "5min"
                Timeframe.M15 -> "15min"; else -> "60min"
            }
            "https://www.alphavantage.co/query?function=FX_INTRADAY" +
                "&from_symbol=$from&to_symbol=$to&interval=$interval" +
                "&outputsize=full&apikey=$k"
        } else {
            val interval = when (tf) {
                Timeframe.M1 -> "1min"; Timeframe.M5 -> "5min"
                Timeframe.M15 -> "15min"; else -> "60min"
            }
            "https://www.alphavantage.co/query?" +
                "function=TIME_SERIES_INTRADAY&symbol=$enc" +
                "&interval=$interval&outputsize=full&apikey=$k"
        }
    }

    /** Alpha intraday JSON parse (regex). Limit note ele throw. */
    fun parse(json: String): List<Candle> {
        if (json.contains("\"Note\"") || json.contains("\"Information\"") ||
            json.contains("rate limit", ignoreCase = true)
        ) throw IllegalStateException(
            "Alpha Vantage free limit sesh — free server fallback")
        if (json.contains("\"Error Message\"")) throw IllegalStateException(
            "Alpha Vantage key/symbol kaj korche na")
        val re = Regex(
            "\"(\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2})\"\\s*:\\s*\\{" +
                "\\s*\"1\\. open\"\\s*:\\s*\"([0-9.eE+-]+)\"\\s*," +
                "\\s*\"2\\. high\"\\s*:\\s*\"([0-9.eE+-]+)\"\\s*," +
                "\\s*\"3\\. low\"\\s*:\\s*\"([0-9.eE+-]+)\"\\s*," +
                "\\s*\"4\\. close\"\\s*:\\s*\"([0-9.eE+-]+)\"" +
                "(?:\\s*,\\s*\"5\\. volume\"\\s*:\\s*\"([0-9.eE+-]+)\")?")
        val fmt = java.time.format.DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss")
        val candles = re.findAll(json).mapNotNull { m ->
            val ts = runCatching {
                java.time.LocalDateTime.parse(m.groupValues[1], fmt)
                    .toEpochSecond(java.time.ZoneOffset.UTC)
            }.getOrNull() ?: return@mapNotNull null
            val c = m.groupValues[5].toDoubleOrNull() ?: return@mapNotNull null
            if (c <= 0) null else Candle(ts,
                m.groupValues[2].toDouble(), m.groupValues[3].toDouble(),
                m.groupValues[4].toDouble(), c,
                m.groupValues[6].toDoubleOrNull() ?: 0.0)
        }.toList().sortedBy { it.timestampSec }
        if (candles.size < 30) throw IllegalStateException(
            "Alpha Vantage data porjapto nai (${candles.size} candle)")
        return candles.takeLast(200)
    }

    @Synchronized
    fun cached(sym: String, tf: Timeframe, nowMs: Long): List<Candle>? {
        val hit = cache["$sym|${tf.name}"] ?: return null
        return if (nowMs - hit.first < 300_000L) hit.second else null
    }

    @Synchronized
    fun putCache(sym: String, tf: Timeframe, candles: List<Candle>,
                 nowMs: Long) {
        cache["$sym|${tf.name}"] = nowMs to candles
    }
}

// ---------- Finnhub (optional nijer free key) + keyless checks ----------
object FreeDataCheck {
    fun parseFinnhubQuote(json: String): Double? =
        Regex("\"c\"\\s*:\\s*([0-9.eE+-]+)").find(json)
            ?.groupValues?.get(1)?.toDoubleOrNull()?.takeIf { it > 0 }

    /** Finnhub market news headline list (regex). */
    fun parseFinnhubNews(json: String): List<String> =
        Regex("\"headline\"\\s*:\\s*\"([^\"]{4,160})\"").findAll(json)
            .map { it.groupValues[1] }.take(10).toList()

    fun newsSentiment(headlines: List<String>): Int {
        val pos = listOf("surge", "rally", "gain", "rise", "beat",
            "growth", "record", "bull")
        val neg = listOf("fall", "drop", "loss", "crash", "miss",
            "decline", "bear", "cut")
        var score = 0
        for (h in headlines) {
            val low = h.lowercase(Locale.US)
            if (pos.any { low.contains(it) }) score++
            if (neg.any { low.contains(it) }) score--
        }
        return score.coerceIn(-5, 5)
    }

    fun parseFrankfurter(json: String, to: String): Double? =
        Regex("\"$to\"\\s*:\\s*([0-9.eE+-]+)").find(json)
            ?.groupValues?.get(1)?.toDoubleOrNull()?.takeIf { it > 0 }

    fun parseCoinGeckoPrice(json: String, id: String): Double? =
        Regex("\"$id\"\\s*:\\s*\\{\\s*\"usd\"\\s*:\\s*([0-9.eE+-]+)")
            .find(json)?.groupValues?.get(1)?.toDoubleOrNull()
            ?.takeIf { it > 0 }
}

// ---------- Binance + Kraken public pack ----------
data class PublicPackResult(
    val adjustment: Int,
    val reasons: List<IndicatorReason>,
    val lines: List<String>
)

object BinanceKrakenPublic {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()
    private val cache = mutableMapOf<String, Pair<Long, PublicPackResult>>()
    private val statusCache = mutableMapOf<String, Pair<Long, String>>()
    @Volatile private var lastKrakenMs: Long = 0L
    private const val CACHE_MS = 60_000L
    private const val STATUS_CACHE_MS = 6 * 60 * 60 * 1000L

    // ----- pure parsers (fixture test) -----
    data class BookTicker(val bid: Double, val bidQty: Double,
                          val ask: Double, val askQty: Double)

    fun parseBookTicker(json: String): BookTicker? {
        fun f(name: String) = Regex("\"$name\"\\s*:\\s*\"?([0-9.eE+-]+)\"?")
            .find(json)?.groupValues?.get(1)?.toDoubleOrNull()
        val bid = f("bidPrice") ?: return null
        val ask = f("askPrice") ?: return null
        if (bid <= 0 || ask <= 0) return null
        return BookTicker(bid, f("bidQty") ?: 0.0, ask, f("askQty") ?: 0.0)
    }

    /** aggTrades: m=true mane buyer maker (taker sell). Buy flow %. */
    fun parseAggTradeBuyPct(json: String): Double? {
        val re = Regex("\"q\"\\s*:\\s*\"([0-9.eE+-]+)\"[^}]*\"m\"\\s*:\\s*(true|false)")
        var buy = 0.0; var sell = 0.0
        for (m in re.findAll(json)) {
            val q = m.groupValues[1].toDoubleOrNull() ?: continue
            if (m.groupValues[2] == "false") buy += q else sell += q
        }
        val total = buy + sell
        return if (total <= 0) null else buy / total * 100.0
    }

    fun parseAvgPrice(json: String): Double? =
        Regex("\"price\"\\s*:\\s*\"?([0-9.eE+-]+)\"?").find(json)
            ?.groupValues?.get(1)?.toDoubleOrNull()?.takeIf { it > 0 }

    fun parseExchangeInfoStatus(json: String): String? =
        Regex("\"status\"\\s*:\\s*\"([A-Z_]+)\"").find(json)
            ?.groupValues?.get(1)

    fun parseLongShortRatio(json: String): Double? =
        Regex("\"longShortRatio\"\\s*:\\s*\"?([0-9.eE+-]+)\"?")
            .findAll(json).lastOrNull()?.groupValues?.get(1)
            ?.toDoubleOrNull()?.takeIf { it > 0 }

    fun parseTakerRatio(json: String): Double? =
        Regex("\"buySellRatio\"\\s*:\\s*\"?([0-9.eE+-]+)\"?")
            .findAll(json).lastOrNull()?.groupValues?.get(1)
            ?.toDoubleOrNull()?.takeIf { it > 0 }

    /** Kraken Depth: bid/ask volume imbalance % (+ = bid beshi). */
    fun parseKrakenDepthImbalance(json: String): Double? {
        fun section(name: String): Double {
            val start = json.indexOf("\"$name\"")
            if (start < 0) return 0.0
            val slice = json.substring(start).take(4000)
            val end = slice.indexOf("]]")
            val body = if (end > 0) slice.substring(0, end) else slice
            return Regex("\\[\"[0-9.]+\"\\s*,\\s*\"([0-9.eE+-]+)\"")
                .findAll(body)
                .sumOf { it.groupValues[1].toDoubleOrNull() ?: 0.0 }
        }
        val bidVol = section("bids")
        val askVol = section("asks")
        val total = bidVol + askVol
        return if (total <= 0) null else (bidVol - askVol) / total * 100.0
    }

    /** Kraken Trades: "b"/"s" volume diye buy %. */
    fun parseKrakenTradeBuyPct(json: String): Double? {
        val re = Regex(
            "\\[\"[0-9.]+\"\\s*,\\s*\"([0-9.eE+-]+)\"\\s*," +
                "\\s*[0-9.]+\\s*,\\s*\"([bs])\"")
        var buy = 0.0; var sell = 0.0
        for (m in re.findAll(json)) {
            val q = m.groupValues[1].toDoubleOrNull() ?: continue
            if (m.groupValues[2] == "b") buy += q else sell += q
        }
        val total = buy + sell
        return if (total <= 0) null else buy / total * 100.0
    }

    /** Kraken Spread sesh bid/ask diye spread %. */
    fun parseKrakenSpreadPct(json: String): Double? {
        val re = Regex(
            "\\[\\d+\\s*,\\s*\"([0-9.]+)\"\\s*,\\s*\"([0-9.]+)\"\\]")
        val last = re.findAll(json).lastOrNull() ?: return null
        val bid = last.groupValues[1].toDoubleOrNull() ?: return null
        val ask = last.groupValues[2].toDoubleOrNull() ?: return null
        if (bid <= 0 || ask <= bid) return null
        return (ask - bid) / bid * 100.0
    }

    fun parseKrakenPairStatus(json: String): String? =
        Regex("\"status\"\\s*:\\s*\"([a-z_]+)\"").find(json)
            ?.groupValues?.get(1)

    // ----- pure combine (cap ±3, symmetric) -----
    fun combine(
        book: BookTicker?, aggBuyPct: Double?, avgPrice: Double?,
        longShortRatio: Double?, takerRatio: Double?,
        krakenImbalance: Double?, krakenBuyPct: Double?,
        krakenSpreadPct: Double?,
        binanceStatus: String?, krakenStatus: String?
    ): PublicPackResult {
        val reasons = mutableListOf<IndicatorReason>()
        val lines = mutableListOf<String>()
        var total = 0.0
        fun bias(s: Double) = when { s > 0.25 -> 1; s < -0.25 -> -1; else -> 0 }
        fun fmt(v: Double, d: Int = 1) =
            String.format(Locale.US, "%.${d}f", v)

        // Binance aggTrades flow
        val aggScore = if (aggBuyPct == null) 0.0
            else ((aggBuyPct - 50.0) / 50.0 * 1.2).coerceIn(-1.2, 1.2)
        total += aggScore
        reasons.add(IndicatorReason(
            "Binance Trade Flow (aggTrades)",
            aggBuyPct?.let { "buy ${fmt(it)}%" } ?: "data nai",
            bias(aggScore),
            if (aggBuyPct == null)
                "Binance aggTrades data paoa jayni — score 0, fake na."
            else "Binance public aggTrades-e taker buy ${fmt(aggBuyPct)}% " +
                "— flow dik onujayi chhoto score."))
        // Binance bookTicker imbalance + spread
        val bookImb = if (book == null) null else {
            val t = book.bidQty + book.askQty
            if (t <= 0) null else (book.bidQty - book.askQty) / t * 100.0
        }
        val bookScore = if (bookImb == null) 0.0
            else (bookImb / 100.0 * 0.8).coerceIn(-0.8, 0.8)
        total += bookScore
        val spreadPct = if (book == null || book.bid <= 0) null
            else (book.ask - book.bid) / book.bid * 100.0
        reasons.add(IndicatorReason(
            "Binance Book (bookTicker)",
            bookImb?.let { "imb ${fmt(it)}%" } ?: "data nai",
            bias(bookScore),
            if (book == null)
                "Binance bookTicker data paoa jayni — score 0, fake na."
            else "Binance best bid/ask qty imbalance ${fmt(bookImb ?: 0.0)}%, " +
                "spread ${fmt(spreadPct ?: 0.0, 4)}% — chhoto score."))
        // Binance avgPrice vs mid (5min avg theke price koto upore)
        val mid = if (book == null) null else (book.bid + book.ask) / 2.0
        val avgDev = if (avgPrice == null || mid == null || avgPrice <= 0)
            null else (mid - avgPrice) / avgPrice * 100.0
        val avgScore = if (avgDev == null) 0.0
            else (avgDev / 0.2 * 0.5).coerceIn(-0.5, 0.5)
        total += avgScore
        reasons.add(IndicatorReason(
            "Binance Avg Price (5m)",
            avgDev?.let { "${fmt(it, 3)}%" } ?: "data nai",
            bias(avgScore),
            if (avgDev == null)
                "Binance avgPrice data paoa jayni — score 0, fake na."
            else "Price Binance 5min avg-er ${fmt(abs(avgDev), 3)}% " +
                (if (avgDev >= 0) "upore" else "niche") +
                " — momentum chhoto score."))
        // Binance futures long/short (contrarian) + taker (momentum)
        val lsScore = if (longShortRatio == null) 0.0
            else (-(longShortRatio - 1.0) * 0.8).coerceIn(-0.8, 0.8)
        total += lsScore
        reasons.add(IndicatorReason(
            "Binance Long/Short Ratio",
            longShortRatio?.let { fmt(it, 2) } ?: "data nai",
            bias(lsScore),
            if (longShortRatio == null)
                "Binance futures long/short data paoa jayni " +
                    "(geo-block hote pare) — score 0, fake na."
            else "Binance futures account long/short ${fmt(longShortRatio, 2)} " +
                "— crowded dik-e ulta chap, chhoto score."))
        val takerScore = if (takerRatio == null) 0.0
            else ((takerRatio - 1.0) * 0.8).coerceIn(-0.8, 0.8)
        total += takerScore
        reasons.add(IndicatorReason(
            "Binance Taker Buy/Sell",
            takerRatio?.let { fmt(it, 2) } ?: "data nai",
            bias(takerScore),
            if (takerRatio == null)
                "Binance futures taker data paoa jayni — score 0, fake na."
            else "Binance futures taker buy/sell ${fmt(takerRatio, 2)} " +
                "— flow dik-e chhoto score."))
        // Kraken depth + trades + spread
        val kDepthScore = if (krakenImbalance == null) 0.0
            else (krakenImbalance / 100.0 * 0.8).coerceIn(-0.8, 0.8)
        total += kDepthScore
        reasons.add(IndicatorReason(
            "Kraken Order Book (Depth)",
            krakenImbalance?.let { "imb ${fmt(it)}%" } ?: "data nai",
            bias(kDepthScore),
            if (krakenImbalance == null)
                "Kraken Depth data paoa jayni — score 0, fake na."
            else "Kraken order book bid/ask imbalance " +
                "${fmt(krakenImbalance)}% — chhoto score."))
        val kFlowScore = if (krakenBuyPct == null) 0.0
            else ((krakenBuyPct - 50.0) / 50.0 * 1.0).coerceIn(-1.0, 1.0)
        total += kFlowScore
        reasons.add(IndicatorReason(
            "Kraken Trade Flow",
            krakenBuyPct?.let { "buy ${fmt(it)}%" } ?: "data nai",
            bias(kFlowScore),
            if (krakenBuyPct == null)
                "Kraken Trades data paoa jayni — score 0, fake na."
            else "Kraken public trades-e buy volume ${fmt(krakenBuyPct)}% " +
                "— flow dik-e chhoto score."))
        reasons.add(IndicatorReason(
            "Kraken Spread",
            krakenSpreadPct?.let { "${fmt(it, 4)}%" } ?: "data nai",
            0,
            if (krakenSpreadPct == null)
                "Kraken Spread data paoa jayni — score 0, fake na."
            else "Kraken spread ${fmt(krakenSpreadPct, 4)}% — " +
                "spread beshi hole sabdhan, direction score na."))
        lines.add(
            "🏦 Binance/Kraken public: Binance symbol " +
                (binanceStatus ?: "jana nai") + " · Kraken pair " +
                (krakenStatus ?: "jana nai") +
                " (key lage na, private/auto-trade na)")
        return PublicPackResult(
            adjustment = total.coerceIn(-3.0, 3.0).toInt()
                .coerceIn(-3, 3),
            reasons = reasons, lines = lines)
    }

    // ----- fetch (cache + guard, fail hole honest 0) -----
    private fun get(url: String): String? = try {
        client.newCall(Request.Builder().url(url)
            .header("User-Agent", "GURUQuantBot/9.1").build()
        ).execute().use { r ->
            if (r.isSuccessful) r.body?.string() else null
        }
    } catch (_: Exception) { null }

    private fun getKraken(url: String): String? {
        // Kraken public ~1/sec — spacing guard
        synchronized(this) {
            val wait = 1_100L - (System.currentTimeMillis() - lastKrakenMs)
            if (wait > 0) Thread.sleep(wait)
            lastKrakenMs = System.currentTimeMillis()
        }
        return get(url)
    }

    private fun cachedStatus(key: String, fetch: () -> String?): String? {
        synchronized(statusCache) {
            statusCache[key]?.let { (ts, v) ->
                if (System.currentTimeMillis() - ts < STATUS_CACHE_MS)
                    return v
            }
        }
        val v = fetch() ?: return null
        synchronized(statusCache) {
            statusCache[key] = System.currentTimeMillis() to v
        }
        return v
    }

    suspend fun fetch(pair: TradingPair): PublicPackResult {
        synchronized(cache) {
            cache[pair.base]?.let { (ts, result) ->
                if (System.currentTimeMillis() - ts < CACHE_MS) return result
            }
        }
        val sym = pair.base + "USDT"
        val result = coroutineScope {
            val bookD = async(Dispatchers.IO) {
                get("https://data-api.binance.vision/api/v3/ticker/" +
                    "bookTicker?symbol=$sym")?.let { parseBookTicker(it) }
            }
            val aggD = async(Dispatchers.IO) {
                get("https://data-api.binance.vision/api/v3/aggTrades" +
                    "?symbol=$sym&limit=100")
                    ?.let { parseAggTradeBuyPct(it) }
            }
            val avgD = async(Dispatchers.IO) {
                get("https://data-api.binance.vision/api/v3/avgPrice" +
                    "?symbol=$sym")?.let { parseAvgPrice(it) }
            }
            val lsD = async(Dispatchers.IO) {
                get("https://fapi.binance.com/futures/data/" +
                    "globalLongShortAccountRatio?symbol=$sym" +
                    "&period=5m&limit=2")?.let { parseLongShortRatio(it) }
            }
            val takerD = async(Dispatchers.IO) {
                get("https://fapi.binance.com/futures/data/" +
                    "takerlongshortRatio?symbol=$sym&period=5m&limit=2")
                    ?.let { parseTakerRatio(it) }
            }
            val kDepthD = async(Dispatchers.IO) {
                getKraken("https://api.kraken.com/0/public/Depth" +
                    "?pair=${pair.krakenPair}&count=20")
                    ?.let { parseKrakenDepthImbalance(it) }
            }
            val kTradesD = async(Dispatchers.IO) {
                getKraken("https://api.kraken.com/0/public/Trades" +
                    "?pair=${pair.krakenPair}&count=100")
                    ?.let { parseKrakenTradeBuyPct(it) }
            }
            val kSpreadD = async(Dispatchers.IO) {
                getKraken("https://api.kraken.com/0/public/Spread" +
                    "?pair=${pair.krakenPair}")
                    ?.let { parseKrakenSpreadPct(it) }
            }
            val bStatusD = async(Dispatchers.IO) {
                cachedStatus("binance-$sym") {
                    get("https://data-api.binance.vision/api/v3/" +
                        "exchangeInfo?symbol=$sym")
                        ?.let { parseExchangeInfoStatus(it) }
                }
            }
            val kStatusD = async(Dispatchers.IO) {
                cachedStatus("kraken-${pair.krakenPair}") {
                    getKraken("https://api.kraken.com/0/public/" +
                        "AssetPairs?pair=${pair.krakenPair}")
                        ?.let { parseKrakenPairStatus(it) }
                }
            }
            combine(
                bookD.await(), aggD.await(), avgD.await(),
                lsD.await(), takerD.await(),
                kDepthD.await(), kTradesD.await(), kSpreadD.await(),
                bStatusD.await(), kStatusD.await())
        }
        synchronized(cache) {
            cache[pair.base] = System.currentTimeMillis() to result
        }
        return result
    }
}
