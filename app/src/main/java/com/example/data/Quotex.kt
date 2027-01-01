package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * Quotex mode — HONEST design:
 * Quotex-er official public API nai, tai app Quotex-e login/connect kore na,
 * kono fake "Quotex server" dekhay na. Analysis hoy real external market
 * data diye (crypto: exchange API, forex/metals/indices: Yahoo Finance
 * public chart data). Quotex OTC price Quotex-er nijer price, external
 * data theke alada hote pare — UI-te clear bola ache.
 */
enum class QuotexCategory(val label: String) {
    FOREX("Forex"), CRYPTO("Crypto"), METALS("Gold/Oil"),
    INDICES("Indices"), STOCKS("Stock")
}

enum class QuotexAsset(
    val label: String,
    val category: QuotexCategory,
    val yahooSymbol: String?,
    val cryptoPair: TradingPair?,
    val decimals: Int
) {
    EURUSD("EUR/USD", QuotexCategory.FOREX, "EURUSD=X", null, 5),
    GBPUSD("GBP/USD", QuotexCategory.FOREX, "GBPUSD=X", null, 5),
    USDJPY("USD/JPY", QuotexCategory.FOREX, "USDJPY=X", null, 3),
    AUDUSD("AUD/USD", QuotexCategory.FOREX, "AUDUSD=X", null, 5),
    USDCAD("USD/CAD", QuotexCategory.FOREX, "USDCAD=X", null, 5),
    USDCHF("USD/CHF", QuotexCategory.FOREX, "USDCHF=X", null, 5),
    NZDUSD("NZD/USD", QuotexCategory.FOREX, "NZDUSD=X", null, 5),
    EURGBP("EUR/GBP", QuotexCategory.FOREX, "EURGBP=X", null, 5),
    BTCUSD("BTC/USD", QuotexCategory.CRYPTO, null, TradingPair.BTC, 1),
    ETHUSD("ETH/USD", QuotexCategory.CRYPTO, null, TradingPair.ETH, 2),
    SOLUSD("SOL/USD", QuotexCategory.CRYPTO, null, TradingPair.SOL, 2),
    XRPUSD("XRP/USD", QuotexCategory.CRYPTO, null, TradingPair.XRP, 4),
    GOLD("Gold (XAU/USD)", QuotexCategory.METALS, "GC=F", null, 2),
    SILVER("Silver (XAG/USD)", QuotexCategory.METALS, "SI=F", null, 3),
    OIL("Oil (WTI)", QuotexCategory.METALS, "CL=F", null, 2),
    US30("US30 (Dow)", QuotexCategory.INDICES, "^DJI", null, 1),
    NAS100("NAS100", QuotexCategory.INDICES, "^NDX", null, 1),
    SPX500("SPX500", QuotexCategory.INDICES, "^GSPC", null, 1),
    // v9.1 stock: TwelveData free US stock / Alpha / Yahoo real data.
    // Market bondho thakle candle purano hobe — stale check honest.
    AAPL("AAPL (Apple)", QuotexCategory.STOCKS, "AAPL", null, 2),
    MSFT("MSFT (Microsoft)", QuotexCategory.STOCKS, "MSFT", null, 2),
    NVDA("NVDA (Nvidia)", QuotexCategory.STOCKS, "NVDA", null, 2),
    TSLA("TSLA (Tesla)", QuotexCategory.STOCKS, "TSLA", null, 2);

    fun fmtPrice(v: Double): String =
        if (v == 0.0) "--" else "%,.${decimals}f".format(v)
}

enum class QuotexExpiry(val label: String, val seconds: Int, val candleTf: Timeframe) {
    // v8.0: 5s/15s — candle data 1m theke, chart scan main,
    // honest note analysis-e thake
    S5("5s", 5, Timeframe.M1),
    S15("15s", 15, Timeframe.M1),
    S30("30s", 30, Timeframe.M1),
    M1("1m", 60, Timeframe.M1),
    M2("2m", 120, Timeframe.M1),
    // v8.1: Quotex Timer 00:03 = 3 minute — age M3 chilo na bole
    // detect fail kore ager 15m dekhaito
    M3("3m", 180, Timeframe.M1),
    M5("5m", 300, Timeframe.M5),
    M15("15m", 900, Timeframe.M15),
    M30("30m", 1800, Timeframe.M15),
    M45("45m", 2700, Timeframe.M15),
    H1("1h", 3600, Timeframe.H1)
}

enum class QuotexSignal(val label: String) {
    CALL("CALL — Upor (Buy)"),
    PUT("PUT — Niche (Sell)"),
    WAIT("WAIT — Ekhon Trade Nio Na")
}

data class QuotexAnalysis(
    val asset: QuotexAsset,
    val expiry: QuotexExpiry,
    val isOtc: Boolean,
    val price: Double,
    val signal: QuotexSignal,
    val confidencePct: Int,
    val score: Int,
    val dataSource: String,
    val reasons: List<IndicatorReason>,
    val support: Double,
    val resistance: Double,
    val noTradeReason: String? = null,
    val mtfNote: String? = null,
    /** v9.9 structured MTF agreement (string-contains na). */
    val mtfAgree: Boolean? = null,
    val indicatorScore: Int = 0,
    val chartScore: Int = 0,
    val chartNote: String? = null,
    val autoBreakdown: String? = null,
    // Pro feature (v1.2)
    val payoutWarning: String? = null,
    val suggestedExpiryLabel: String? = null,
    val expirySuggestionNote: String? = null,
    val backtestNote: String? = null,
    val streakGuardReason: String? = null,
    /** WAIT hole exact karon, compact card-eo dekhabe. */
    val waitReasonBangla: String? = null,
    // v1.5
    val dailyLockReason: String? = null,
    val newsWarning: String? = null,
    val weekendNote: String? = null,
    val weekendModeActive: Boolean = false,
    val learningNote: String? = null,
    /** Buyer pressure %; data na thakle null (fake 50% dekhano hoy na). */
    val sentimentBuyPct: Int? = null,
    val sentimentNote: String? = null,
    val smartMoneyNote: String? = null,
    // v1.6
    val sessionNote: String? = null,
    val killzoneAlert: Boolean = false,
    val dataQualityNote: String? = null,
    val dataBlockerReason: String? = null,
    val htfBlockerReason: String? = null,
    val dxyNote: String? = null,
    /** v2.5 direction score diye; signal = take gate. */
    val directionSignal: QuotexSignal = QuotexSignal.WAIT,
    /** v3.1 sesh candle flip -70..+70 (screen scan na thakle eta). */
    val recentFlipScore: Int = 0,
    /** v7.8 Market Intel card line (order book/long-short/whale/
     *  liquidation/correlation/volatility; data na pele honest). */
    val marketIntelLines: List<String> = emptyList(),
    val signalGrade: String = "C",
    // v9.3: floating card-eo ei blocker gula pouchabe (age
    // combineVerdict-e loss cooldown/daily target hariye jeto)
    val lossCooldownReason: String? = null,
    val dailyTargetReason: String? = null,
    val pairPauseReason: String? = null,
    val updatedAtMs: Long
)

data class JournalEntry(
    val id: String,
    val assetLabel: String,
    val signalLabel: String,
    val expiryLabel: String,
    val isOtc: Boolean,
    val confidencePct: Int,
    val price: Double,
    val payoutPct: Double,
    val stake: Double,
    val result: String, // PENDING / WIN / LOSS
    val timestampMs: Long,
    val screenshotPath: String = "",
    // v8.8 auto Win/Loss: expiry-r por external real exit price
    // diye bot nije mark kore. Purano entry-te default-i thakbe.
    val exitPrice: Double = 0.0,
    val autoResult: Boolean = false,
    val resultNote: String = ""
)

/** Trade journal — stats shudhu nijer mark kora result theke, fake win-rate nai. */
class JournalStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("quotex_journal", Context.MODE_PRIVATE)

    fun load(): List<JournalEntry> {
        val raw = prefs.getString(KEY, "[]") ?: "[]"
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            JournalEntry(
                id = o.optString("id"),
                assetLabel = o.optString("asset"),
                signalLabel = o.optString("signal"),
                expiryLabel = o.optString("expiry"),
                isOtc = o.optBoolean("otc"),
                confidencePct = o.optInt("confidence"),
                price = o.optDouble("price"),
                payoutPct = o.optDouble("payout"),
                stake = o.optDouble("stake"),
                result = o.optString("result", "PENDING"),
                timestampMs = o.optLong("ts"),
                screenshotPath = o.optString("shot"),
                // v8.8: purano entry-te ei field nai — default bosbe,
                // load crash hobe na
                exitPrice = o.optDouble("exitPrice"),
                autoResult = o.optBoolean("autoResult"),
                resultNote = o.optString("resultNote")
            )
        }
    }

    fun save(entries: List<JournalEntry>) {
        val arr = JSONArray()
        entries.take(200).forEach { e ->
            arr.put(
                JSONObject()
                    .put("id", e.id).put("asset", e.assetLabel)
                    .put("signal", e.signalLabel).put("expiry", e.expiryLabel)
                    .put("otc", e.isOtc).put("confidence", e.confidencePct)
                    .put("price", e.price).put("payout", e.payoutPct)
                    .put("stake", e.stake).put("result", e.result)
                    .put("ts", e.timestampMs).put("shot", e.screenshotPath)
                    .put("exitPrice", e.exitPrice)
                    .put("autoResult", e.autoResult)
                    .put("resultNote", e.resultNote)
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    companion object { private const val KEY = "entries" }
}

/** Yahoo Finance public chart data — forex/metals/indices-er real external data.
 * v8.0: Silver screenshot-e "Yahoo timestamp nai" diye scan fail hoto.
 * Ekhon ekadhik real attempt: query1/query2 host, alternate symbol
 * (SI=F <-> XAGUSD=X, GC=F <-> XAUUSD=X), coarser interval. Timestamp
 * array na thakle meta regularMarketTime theke pichone hisab kore
 * candle time bosano hoy (price/candle real, time estimate — stale
 * check oi time diyei hobe, fake fresh bola hoy na). */
class YahooDataSource(
    private val twelveDataKey: () -> String? = { null },
    private val alphaVantageKey: () -> String? = { null },
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
) {
    suspend fun fetchCandles(symbol: String, tf: Timeframe): List<Candle> =
        fetchCandlesWithSource(symbol, tf).first

    /**
     * v8.6: candle shoho asol source naam — TwelveData key diye
     * ele "TwelveData Live", biquote theke ele "biquote.io Live",
     * Yahoo fallback hole "Yahoo Finance Live". Card-e ei naam-i
     * dekhabe, age sob khetre Yahoo bola hoto (vul label).
     */
    suspend fun fetchCandlesWithSource(
        symbol: String, tf: Timeframe
    ): Pair<List<Candle>, String> =
        withContext(Dispatchers.IO) {
            // v8.3: TwelveData key thakle setai prothome (user-er
            // nijer key), na thakle free server (biquote/Yahoo)
            val tdKey = runCatching { twelveDataKey() }.getOrNull()
            val tdSym = V83Strong.twelveDataSymbol(symbol)
            if (!tdKey.isNullOrBlank() && tdSym != null) {
                // v9.1 cache: ek-i symbol/tf olpo somoye abar scan
                // hole credit khabe na
                TwelveDataGuard.cached(tdSym, tf,
                    System.currentTimeMillis())?.let {
                    return@withContext it to "TwelveData Live (cache)"
                }
                // v9.1 rate guard: free 8/min + 800/day, nijer cap
                // 7/min + 750/day — par hole free fallback
                if (TwelveDataGuard.tryAcquire(
                        System.currentTimeMillis())) {
                    try {
                        val request = Request.Builder()
                            .url(V83Strong.twelveDataUrl(
                                tdSym, tf, tdKey.trim()))
                            .header("User-Agent", "GURU-Quant-Bot/9.1")
                            .build()
                        val body = client.newCall(request).execute()
                            .use { r ->
                                if (!r.isSuccessful)
                                    throw IllegalStateException(
                                        "TwelveData HTTP ${r.code}")
                                r.body?.string()
                                    ?: throw IllegalStateException(
                                        "TwelveData empty")
                            }
                        val candles = V83Strong.parseTwelveData(body)
                        TwelveDataGuard.putCache(tdSym, tf, candles,
                            System.currentTimeMillis())
                        return@withContext candles to "TwelveData Live"
                    } catch (e: Exception) {
                        // free fallback, key log-e jabe na
                        TwelveDataGuard.recordFailure(
                            e.message ?: "TwelveData fail",
                            (e.message ?: "").contains("429"),
                            System.currentTimeMillis())
                    }
                }
            }
            // v8.3: biquote.io free API prothome (forex/gold/silver,
            // key lage na, live test 200), fail hole Yahoo fallback
            val bq = V83Strong.biquoteSymbol(symbol)
            if (bq != null) {
                try {
                    val request = Request.Builder()
                        .url(V83Strong.biquoteUrl(bq, tf))
                        .header("User-Agent", "GURU-Quant-Bot/8.3")
                        .build()
                    val body = client.newCall(request).execute().use { r ->
                        if (!r.isSuccessful) throw IllegalStateException(
                            "biquote HTTP ${r.code}")
                        r.body?.string()
                            ?: throw IllegalStateException("biquote empty")
                    }
                    return@withContext V83Strong.parseBiquoteOhlc(body) to
                        "biquote.io Live"
                } catch (e: Exception) {
                    // Yahoo fallback-e jabe
                }
            }
            // v9.1 Alpha Vantage optional nijer free key (25/day,
            // nijer cap 20/day + 5min cache) — TwelveData/biquote
            // fail hole, Yahoo-r age
            val avKey = runCatching { alphaVantageKey() }.getOrNull()
            val avSym = AlphaVantage.symbol(symbol)
            if (!avKey.isNullOrBlank() && avSym != null) {
                AlphaVantage.cached(avSym, tf,
                    System.currentTimeMillis())?.let {
                    return@withContext it to "Alpha Vantage Live (cache)"
                }
                if (AlphaVantage.guard.tryAcquire(
                        System.currentTimeMillis())) {
                    try {
                        val request = Request.Builder()
                            .url(AlphaVantage.url(avSym, tf, avKey.trim()))
                            .header("User-Agent", "GURU-Quant-Bot/9.1")
                            .build()
                        val body = client.newCall(request).execute()
                            .use { r ->
                                if (!r.isSuccessful)
                                    throw IllegalStateException(
                                        "Alpha Vantage HTTP ${r.code}")
                                r.body?.string()
                                    ?: throw IllegalStateException(
                                        "Alpha Vantage empty")
                            }
                        val candles = AlphaVantage.parse(body)
                        AlphaVantage.putCache(avSym, tf, candles,
                            System.currentTimeMillis())
                        return@withContext candles to "Alpha Vantage Live"
                    } catch (e: Exception) {
                        if ((e.message ?: "").contains("limit"))
                            AlphaVantage.guard.recordRateLimited(
                                System.currentTimeMillis())
                        // Yahoo fallback-e jabe, key log-e na
                    }
                }
            }
            var lastError: Exception? = null
            for ((sym, interval, range) in attempts(symbol, tf)) {
                try {
                    return@withContext fetchOnce(sym, interval, range) to
                        "Yahoo Finance Live"
                } catch (e: Exception) {
                    lastError = e
                }
            }
            throw IllegalStateException(
                lastError?.message ?: "Yahoo data paoa gelo na"
            )
        }

    private fun attempts(
        symbol: String, tf: Timeframe
    ): List<Triple<String, String, String>> {
        val (interval, range) = when (tf) {
            Timeframe.M1 -> "1m" to "2d"
            Timeframe.M5 -> "5m" to "5d"
            Timeframe.M15 -> "15m" to "1mo"
            Timeframe.H1 -> "60m" to "3mo"
            Timeframe.H4 -> "60m" to "6mo"
            Timeframe.D1 -> "1d" to "1y"
        }
        val alt = alternateSymbol(symbol)
        val coarse = when (interval) {
            "1m" -> "5m" to "5d"
            "5m" -> "15m" to "1mo"
            "15m" -> "60m" to "3mo"
            else -> null
        }
        val list = mutableListOf(Triple(symbol, interval, range))
        if (alt != null) list.add(Triple(alt, interval, range))
        if (coarse != null) {
            list.add(Triple(symbol, coarse.first, coarse.second))
            if (alt != null) list.add(Triple(alt, coarse.first, coarse.second))
        }
        return list
    }

    private fun fetchOnce(
        symbol: String, interval: String, range: String
    ): List<Candle> {
        var lastError: Exception? = null
        for (host in listOf("query1", "query2")) {
            try {
                val encoded = java.net.URLEncoder.encode(symbol, "UTF-8")
                val url = "https://$host.finance.yahoo.com/v8/finance/chart/" +
                    "$encoded?interval=$interval&range=$range"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Android) GURU-Quant-Bot/1.0")
                    .build()
                val body = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Yahoo data HTTP ${response.code}")
                    }
                    response.body?.string()
                        ?: throw IllegalStateException("Yahoo data empty")
                }
                return parseChart(body, interval)
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw IllegalStateException(lastError?.message ?: "Yahoo data paoa gelo na")
    }

    companion object {
        fun alternateSymbol(symbol: String): String? = when (symbol) {
            "SI=F" -> "XAGUSD=X"
            "XAGUSD=X" -> "SI=F"
            "GC=F" -> "XAUUSD=X"
            "XAUUSD=X" -> "GC=F"
            else -> null
        }

        fun intervalSec(interval: String): Long = when (interval) {
            "1m" -> 60L; "5m" -> 300L; "15m" -> 900L
            "60m" -> 3600L; "1d" -> 86400L; else -> 60L
        }

        /** Yahoo chart JSON parse. Timestamp na thakle meta
         *  regularMarketTime theke pichiye time bosay; setao na
         *  thakle fail (fake fresh time banano hoy na). */
        fun parseChart(body: String, interval: String): List<Candle> {
            val result = JSONObject(body)
                .optJSONObject("chart")
                ?.optJSONArray("result")?.optJSONObject(0)
                ?: throw IllegalStateException("Yahoo data paoa gelo na")
            val quote = result.optJSONObject("indicators")
                ?.optJSONArray("quote")?.optJSONObject(0)
                ?: throw IllegalStateException("Yahoo quote nai")
            val opens = quote.optJSONArray("open")
            val highs = quote.optJSONArray("high")
            val lows = quote.optJSONArray("low")
            val closes = quote.optJSONArray("close")
                ?: throw IllegalStateException("Yahoo quote nai")
            val volumes = quote.optJSONArray("volume")
            val timestamps = result.optJSONArray("timestamp")
            val metaTime = result.optJSONObject("meta")
                ?.optLong("regularMarketTime", 0L) ?: 0L
            val n = closes.length()
            if (timestamps == null && metaTime <= 0L) {
                throw IllegalStateException("Yahoo timestamp nai")
            }
            val step = intervalSec(interval)
            val candles = ArrayList<Candle>()
            for (i in 0 until n) {
                val close = closes.optDouble(i, Double.NaN)
                if (close.isNaN() || close <= 0) continue
                val ts = timestamps?.optLong(i, 0L)?.takeIf { it > 0 }
                    ?: (metaTime - (n - 1 - i) * step)
                candles.add(
                    Candle(
                        timestampSec = ts,
                        open = opens?.optDouble(i, close) ?: close,
                        high = highs?.optDouble(i, close) ?: close,
                        low = lows?.optDouble(i, close) ?: close,
                        close = close,
                        volume = volumes?.optDouble(i, 0.0)
                            ?.takeIf { !it.isNaN() } ?: 0.0
                    )
                )
            }
            if (candles.size < 30) {
                throw IllegalStateException(
                    "Ei asset-er jonno ekhon porjapto live data nai " +
                        "(market bondho thakte pare)"
                )
            }
            return candles.takeLast(200)
        }
    }
}

object QuotexAnalyzer {
    fun analyze(
        asset: QuotexAsset,
        expiry: QuotexExpiry,
        isOtc: Boolean,
        candles: List<Candle>,
        config: QuantConfig,
        dataSource: String,
        higherTfScore: Int? = null,
        highSureMode: Boolean = false,
        highSureThreshold: Int = 62,
        strongSignalMode: Boolean = true,
        lossCooldownEnabled: Boolean = true,
        dailyTargetLockEnabled: Boolean = true,
        dailyTargetAmount: Double = 0.0,
        patterns: Boolean = true,
        divergence: Boolean = true,
        squeeze: Boolean = true,
        payoutPct: Double = 80.0,
        minPayoutPct: Double = 70.0,
        payoutFilterEnabled: Boolean = true,
        journalEntries: List<JournalEntry> = emptyList(),
        streakGuard: Boolean = true,
        streakLossLimit: Int = 3,
        dailyLockReason: String? = null,
        newsWarning: String? = null,
        weekendModeActive: Boolean = false,
        learningAdjustment: Int = 0,
        learningNote: String? = null,
        // v1.6: boro timeframe (15m/1h) score, DXY candle, tuning
        higherTf15Score: Int? = null,
        higherTf1hScore: Int? = null,
        dxyCandles: List<Candle> = emptyList(),
        // v2.2 crypto sentiment (funding/OI/fear-greed, cap ±4)
        sentimentAdjustment: Int = 0,
        sentimentReasons: List<IndicatorReason> = emptyList(),
        // v7.8 market intel (order book/long-short/whale/liquidation,
        // cap ±6; correlation/volatility note only)
        intelAdjustment: Int = 0,
        intelReasons: List<IndicatorReason> = emptyList(),
        intelLines: List<String> = emptyList(),
        // v9.1 Binance/Kraken public pack (cap ±3)
        publicPackAdjustment: Int = 0,
        publicPackReasons: List<IndicatorReason> = emptyList(),
        tuneWeights: Boolean = true,
        fadeMode: Boolean = false,
        nowEpochSec: Long = System.currentTimeMillis() / 1000
    ): QuotexAnalysis {
        val expiryStepsEarly = when (expiry) {
            QuotexExpiry.S5, QuotexExpiry.S15,
            QuotexExpiry.S30, QuotexExpiry.M1 -> 1
            QuotexExpiry.M2 -> 2
            QuotexExpiry.M3 -> 3
            QuotexExpiry.M5, QuotexExpiry.M15 -> 1
            QuotexExpiry.M30 -> 2
            QuotexExpiry.M45 -> 3
            QuotexExpiry.H1 -> 1
        }
        // Walk-forward tuning: ager candle diye weight profile bachai
        val tuning = if (tuneWeights) {
            WalkForwardTuning.tune(
                candles, config, expiryStepsEarly, patterns, divergence, squeeze
            )
        } else null
        val (rawScore, baseReasons) = AnalysisEngine.scoreCandles(
            candles, config, patterns, divergence, squeeze,
            v16Weight = tuning?.profile?.v16Weight ?: 0.30
        )
        val reasons = baseReasons.toMutableList()
        // Multi-timeframe confluence: boro timeframe ulta hole score komao
        var score = rawScore
        var mtfNote: String? = null
        var mtfAgreeStructured: Boolean? = null
        if (higherTfScore != null) {
            // v9.9 zero neutral: 0-ke bullish dhora hobe na.
            val agree = rawScore != 0 && higherTfScore != 0 &&
                (rawScore > 0) == (higherTfScore > 0)
            val neutral = rawScore == 0 || higherTfScore == 0
            mtfAgreeStructured = if (neutral) null else agree
            score = if (neutral) {
                mtfNote = "Boro timeframe neutral (score $higherTfScore) — confluence nai, CENTER dike sabdhan."
                rawScore
            } else if (agree) {
                mtfNote = "Boro timeframe-o ek dike (score $higherTfScore) — confluence ache."
                (rawScore * 1.1).toInt().coerceIn(-100, 100)
            } else {
                mtfNote = "Boro timeframe ulta dike (score $higherTfScore) — sabdhan, confidence kom."
                (rawScore * 0.6).toInt()
            }
        }
        // AI Learning adjustment (journal theke shikha, max ±6)
        // v1.7 fix: age adjustment soja score-e jog hoto — pair-e loss
        // beshi hole score niche (SELL dike) namto, win beshi hole
        // upore (BUY dike) uthto, signal-er direction jai hok na keno.
        // Ekhon adjustment signal-er direction-e kaj kore: win rate
        // valo hole oi diker jor bare, kharap hole jor kome (0-r dike).
        if (learningAdjustment != 0 && score != 0) {
            val dirSign = if (score > 0) 1 else -1
            score = (score + dirSign * learningAdjustment)
                .coerceIn(-100, 100)
        }
        // v2.2 sentiment adjustment (crypto; data na thakle 0)
        if (sentimentReasons.isNotEmpty()) {
            reasons.addAll(sentimentReasons)
            if (sentimentAdjustment != 0) {
                score = (score + sentimentAdjustment.coerceIn(-4, 4))
                    .coerceIn(-100, 100)
            }
        }
        // v7.8 market intel adjustment (crypto; data na thakle 0,
        // forex/gold-e 0 honest; cap ±6, direction ek dike atke na —
        // bid/ask, long/short, whale, liquidation shob symmetric)
        if (intelReasons.isNotEmpty()) {
            reasons.addAll(intelReasons)
            if (intelAdjustment != 0) {
                score = (score + intelAdjustment.coerceIn(-6, 6))
                    .coerceIn(-100, 100)
            }
        }
        // v9.1 Binance/Kraken public (book/flow/depth/long-short,
        // cap ±3, symmetric, data na pele 0 honest)
        if (publicPackReasons.isNotEmpty()) {
            reasons.addAll(publicPackReasons)
            if (publicPackAdjustment != 0) {
                score = (score + publicPackAdjustment.coerceIn(-3, 3))
                    .coerceIn(-100, 100)
            }
        }
        // Boro timeframe trend bias (15m/1h): dui-tai ulta bolle
        // ulta signal deya hobe na — score kombe, tobuo ulta thakle WAIT.
        var htfBlockerReason: String? = null
        val htfScores = listOfNotNull(higherTf15Score, higherTf1hScore)
        if (htfScores.isNotEmpty() && score != 0) {
            val dir = if (score > 0) 1 else -1
            val oppositeStrong = htfScores.count { it * dir <= -18 }
            val agreeStrong = htfScores.count { it * dir >= 18 }
            when {
                oppositeStrong == htfScores.size && htfScores.size >= 2 -> {
                    // v2.4: age score 0.4x kore tarporo |score|>=14
                    // hole hard WAIT blocker porto — 1m-e shokto
                    // bounce BUY holeo boro timeframe down bole BUY
                    // kokhonoi asto na ("sell dile sell-i dite
                    // thake, buy dei na"). Ekhon 0.55x komano hoy,
                    // ar blocker sudhu durbol countertrend-e
                    // (|score| < 38 age): shokto reversal reduced
                    // score niye ashte pare, durbol-ta WAIT-i thake.
                    // Dui dikei ek-i niyom.
                    val preHtfScore = score
                    score = (score * 0.55).toInt()
                    reasons.add(IndicatorReason(
                        "Boro Timeframe Bias (15m/1h)",
                        htfScores.joinToString(" · "),
                        -dir,
                        "15m ar 1h dui-tai ulta dike — boro trend-er ulta signal " +
                            "deya hobe na, score komano hoyeche."
                    ))
                    if (kotlin.math.abs(preHtfScore) < 38 &&
                        kotlin.math.abs(score) >= 14) {
                        htfBlockerReason = "Boro timeframe (15m/1h) trend ulta dike — " +
                            "boro trend-er ulta trade nio na, WAIT koro."
                    }
                }
                oppositeStrong > 0 -> {
                    score = (score * 0.7).toInt()
                    reasons.add(IndicatorReason(
                        "Boro Timeframe Bias (15m/1h)",
                        htfScores.joinToString(" · "),
                        -dir,
                        "Ekta boro timeframe ulta bolche — score komano hoyeche, sabdhan."
                    ))
                }
                agreeStrong > 0 -> {
                    score = (score * 1.08).toInt().coerceIn(-100, 100)
                    reasons.add(IndicatorReason(
                        "Boro Timeframe Bias (15m/1h)",
                        htfScores.joinToString(" · "),
                        dir,
                        "Boro timeframe-o ek dike — trend bias signal-er pokkhe."
                    ))
                }
                else -> reasons.add(IndicatorReason(
                    "Boro Timeframe Bias (15m/1h)",
                    htfScores.joinToString(" · "), 0,
                    "Boro timeframe neutral — bias nai."
                ))
            }
        } else if (htfScores.isEmpty()) {
            reasons.add(IndicatorReason(
                "Boro Timeframe Bias (15m/1h)", "data nai", 0,
                "15m/1h data paoa jayni — bias score deya hoyni, fake bola hoyni."
            ))
        }
        // Session Time + Killzone (UTC hisab)
        val session = V16Indicators.sessionInfo(nowEpochSec)
        score = when (session.strength) {
            2 -> (score * 1.05).toInt().coerceIn(-100, 100)
            0 -> (score * 0.85).toInt()
            else -> score
        }
        reasons.add(IndicatorReason(
            "Session Time" + if (session.killzone) " + Killzone" else "",
            session.nameBangla,
            if (session.strength == 2 && score != 0) (if (score > 0) 1 else -1) else 0,
            session.noteBangla
        ))
        // DXY correlation (forex/metals/indices; crypto-te score na)
        // v1.7: EUR/GBP-r moto USD-chara pair-e DXY score deya hoy na —
        // age DXY-r dik diye oi pair-eo BUY/SELL chap porto, jeta
        // asol somporko na.
        var dxyNote: String? = null
        if (asset.category == QuotexCategory.FOREX &&
            !asset.label.contains("USD")
        ) {
            dxyNote = "Ei pair-e USD nai — DXY correlation score deya hoyni."
            reasons.add(IndicatorReason("DXY Correlation", "USD nai", 0, dxyNote))
        } else if (asset.category != QuotexCategory.CRYPTO) {
            val dxy = V16Indicators.dxyBias(asset.label, candles, dxyCandles)
            score = (score + dxy.score).toInt().coerceIn(-100, 100)
            dxyNote = dxy.noteBangla
            reasons.add(IndicatorReason(
                "DXY Correlation",
                if (dxyCandles.size >= 30) "corr ${"%.2f".format(dxy.correlation)}" else "data nai",
                when { dxy.score > 0.4 -> 1; dxy.score < -0.4 -> -1; else -> 0 },
                dxy.noteBangla
            ))
        } else {
            dxyNote = "Crypto-te DXY correlation durbol — DXY score deya hoyni."
            reasons.add(IndicatorReason("DXY Correlation", "crypto", 0, dxyNote))
        }
        // Data quality / stale price check
        val tfSec = expiry.candleTf.krakenMinutes * 60L
        val quality = V16Indicators.dataQuality(candles, tfSec, nowEpochSec)
        // v9.9 stale/cached data hole score dampen (entry sync
        // na mille take gate-eo atke, blocker note thake).
        if (quality.qualityPct < 85) {
            score = (score * quality.qualityPct / 100.0).toInt()
        }
        reasons.add(IndicatorReason(
            "Market Reality", "break-even 55.6%", 0,
            "1m candle-e noise onek beshi. 80% payout-e loss na " +
                "korte 55.6% win lagbe, seta kothin — Sure% " +
                "confidence, win guarantee na. External candle " +
                "Quotex OTC price-er sathe nao milte pare, entry " +
                "sync na hole nio na."
        ))
        reasons.add(IndicatorReason(
            "Data Quality / Stale Check",
            "${quality.qualityPct}%",
            0,
            quality.noteBangla + (quality.blockerBangla?.let { " $it" } ?: "")
        ))
        // Candle Close Confirm + Expiry Match
        val (_, closeNote) = V16Indicators.candleCloseNote(tfSec, nowEpochSec)
        reasons.add(IndicatorReason("Candle Close Confirm", "", 0, closeNote))
        // No-Trade filter: conflict / volatility problem hole WAIT
        val bullishCount = reasons.count { it.bias == 1 }
        val bearishCount = reasons.count { it.bias == -1 }
        val atrPct = if (candles.isNotEmpty() && candles.last().close > 0) {
            Indicators.atr(candles) / candles.last().close * 100.0
        } else 0.0
        val (minVol, maxVol) = when (asset.category) {
            QuotexCategory.FOREX -> 0.008 to 0.20
            QuotexCategory.CRYPTO -> 0.04 to 1.80
            QuotexCategory.METALS -> 0.02 to 0.80
            QuotexCategory.INDICES -> 0.02 to 0.80
            QuotexCategory.STOCKS -> 0.02 to 0.80
        }
        val noTradeReason = when {
            bullishCount >= 8 && bearishCount >= 8 && kotlin.math.abs(score) < 25 ->
                "Indicator gula nijeder moddhe conflict korche " +
                    "($bullishCount bullish vs $bearishCount bearish) — ekhon trade nio na."
            atrPct < minVol ->
                "Market ekdom flat (volatility khub kom) — ekhon trade nio na, " +
                    "movement ashle signal nao."
            atrPct > maxVol ->
                "Volatility onek beshi (news/spike hote pare) — ekhon trade nio na, " +
                    "market shanto hole signal nao."
            else -> null
        }
        val price = candles.lastOrNull()?.close ?: 0.0
        // Auto Decision: indicator (MTF shoho) 60% + chart structure 40%
        val chartStructure = ChartStructureAnalyzer.analyze(candles)
        // Payout jana na thakle (0/unknown) ba filter off thakle
        // silently signal block hobe na.
        val payoutWarning = if (payoutFilterEnabled && payoutPct > 0)
            ProFeatures.payoutWarning(payoutPct, minPayoutPct) else null
        val streakReason = ProFeatures.streakGuardReason(
            journalEntries, streakGuard, streakLossLimit
        )
        val atrPctForExpiry = if (candles.isNotEmpty() && candles.last().close > 0) {
            Indicators.atr(candles) / candles.last().close * 100.0
        } else 0.0
        val expirySuggestionEarly = ProFeatures.suggestExpiry(
            atrPctForExpiry, Indicators.adx(candles), asset.category
        )
        val (expiryMatchScore, expiryMatchNote) = V16Indicators.expiryMatchNote(
            expiry.seconds, expirySuggestionEarly.first.seconds, atrPctForExpiry
        )
        // v1.7 BORO fix: age expiry match score soja jog hoto — match
        // hole +2 (BUY dike), mismatch hole -4/-2 (SELL dike), signal
        // jai hok. User 1m expiry nile suggested pray-i 2m/5m hoto,
        // tai pray prottek scan-e score niche namto — "sudhu niche
        // jawar signal" ashar ekta boro karon chilo eta. Ekhon expiry
        // match signal-er jor baray/komay, direction bodlay na.
        val expiryDirSign = when {
            score > 0 -> 1
            score < 0 -> -1
            else -> 0
        }
        score = (score + expiryDirSign * expiryMatchScore)
            .toInt().coerceIn(-100, 100)
        reasons.add(IndicatorReason(
            "Expiry Match", expiry.label,
            when {
                expiryMatchScore == 0.0 || expiryDirSign == 0 -> 0
                expiryMatchScore > 0 -> expiryDirSign
                else -> -expiryDirSign
            },
            expiryMatchNote
        ))
        // v9.9 Fade mode (default OFF): exhaustion-e strong
        // evidence hole ulta, na hole CENTER. OFF thakle ager
        // behavior hubhu ek.
        if (fadeMode) {
            val fade = FadeMode.evaluate(candles)
            if (fade.exhaustion) {
                score = if (fade.directionSign != 0)
                    fade.directionSign * 38
                else score.coerceIn(-6, 6)
                reasons.add(IndicatorReason(
                    "Fade Mode", "evidence ${fade.evidence}/5",
                    fade.directionSign, fade.noteBangla))
            }
        }
        // v7.9 confirmation: indicator group + chart + MTF mile kina
        val provisionalDir = when {
            score > 0 -> 1; score < 0 -> -1; else -> 0
        }
        val mtfAgree = higherTfScore?.let {
            it != 0 && provisionalDir != 0 &&
                (it > 0) == (provisionalDir > 0)
        }
        val confirmation = StrongFilter.confirmation(
            reasons, provisionalDir,
            chartScore = chartStructure.chartScore,
            mtfAgree = mtfAgree
        )
        val nowMs = System.currentTimeMillis()
        val dailyTargetR = V79Extras.dailyTargetReason(
            journalEntries, dailyTargetLockEnabled,
            dailyTargetAmount, nowMs)
        val lossCooldownR = V79Extras.lossCooldownReason(
            journalEntries, lossCooldownEnabled, nowMs)
        val pairPauseR = V79Extras.pairPauseReason(
            journalEntries, asset.label,
            when { provisionalDir > 0 -> "CALL"
                provisionalDir < 0 -> "PUT"; else -> "" }, nowMs)
        val decision = autoDecision(
            indicatorScore = score,
            chartScore = chartStructure.chartScore,
            // Priority: Daily Loss Lock > News > Data/HTF > Streak > Payout > No-Trade
            forceWaitReason = dailyLockReason
                ?: dailyTargetR
                ?: newsWarning
                ?: lossCooldownR
                ?: pairPauseR
                ?: quality.blockerBangla ?: htfBlockerReason
                ?: streakReason ?: payoutWarning ?: noTradeReason,
            highSureMode = highSureMode,
            highSureThreshold = highSureThreshold,
            // OTC-te chart scan-e beshi weight, weekend-e aro beshi
            chartWeight = when {
                weekendModeActive -> 0.55
                isOtc -> 0.5
                else -> 0.4
            },
            // v3.1: sesh candle flip — lal candle asle strong
            // BUY score-o ghure CENTER/SELL dike jabe
            recentFlipScore = RecentFlip.fromCandles(candles),
            strongSignalMode = strongSignalMode,
            confirmation = confirmation
        )
        val signal = decision.signal
        val confidence = decision.confidencePct
        val (support, resistance) = Indicators.supportResistance(candles)
        val expirySuggestion = ProFeatures.suggestExpiry(
            atrPct, Indicators.adx(candles), asset.category
        )
        val expirySteps = when (expiry) {
            QuotexExpiry.S5, QuotexExpiry.S15,
            QuotexExpiry.S30, QuotexExpiry.M1 -> 1
            QuotexExpiry.M2 -> 2
            QuotexExpiry.M3 -> 3
            QuotexExpiry.M5, QuotexExpiry.M15 -> 1
            QuotexExpiry.M30 -> 2
            QuotexExpiry.M45 -> 3
            QuotexExpiry.H1 -> 1
        }
        val backtest = ProFeatures.backtest(
            candles, config, expirySteps,
            patterns = patterns, divergence = divergence, squeeze = squeeze
        )
        // Sentiment Meter (v1.7): real candle body + close location +
        // relative volume; data na thakle null, fake 50% na
        val sentiment = SentimentMeter.compute(candles)
        val sentimentBuyPct = sentiment.buyPct
        // Smart Money Tracker proxy: OBV trend + VWAP position
        // (volume na thakle VWAP/OBV niye fake kotha bola hoy na)
        val hasVolume = candles.any { it.volume > 0 }
        val obv = Indicators.obvTrend(candles)
        val vwap = Indicators.vwap(candles)
        val smartMoneyNote = buildString {
            append("🐋 Smart Money (proxy): ")
            append(
                when {
                    !hasVolume -> "ei data-te volume nai, volume flow pora jay na"
                    obv > 0.15 -> "volume flow upor dike (OBV +)"
                    obv < -0.15 -> "volume flow niche dike (OBV -)"
                    else -> "volume flow flat"
                }
            )
            if (hasVolume && vwap > 0) {
                append(
                    when {
                        price > vwap -> ", price VWAP-er upore — buyer control"
                        price < vwap -> ", price VWAP-er niche — seller control"
                        else -> ", price VWAP-er soman"
                    }
                )
            }
            append(". Eta volume proxy, boro trader-der asol order " +
                "dekha jay na — sure signal na.")
        }
        return QuotexAnalysis(
            asset = asset,
            expiry = expiry,
            isOtc = isOtc,
            price = price,
            signal = signal,
            confidencePct = confidence,
            score = decision.finalScore,
            indicatorScore = score,
            chartScore = chartStructure.chartScore,
            chartNote = chartStructure.noteBangla,
            autoBreakdown = decision.breakdownBangla,
            dataSource = dataSource,
            reasons = reasons,
            support = support,
            resistance = resistance,
            noTradeReason = noTradeReason,
            mtfNote = mtfNote,
            mtfAgree = mtfAgreeStructured,
            payoutWarning = payoutWarning,
            suggestedExpiryLabel = expirySuggestion.first.label,
            expirySuggestionNote = expirySuggestion.second,
            backtestNote = listOfNotNull(tuning?.noteBangla, backtest.noteBangla).joinToString(" "),
            streakGuardReason = streakReason,
            waitReasonBangla = decision.waitReasonBangla,
            dailyLockReason = dailyLockReason,
            newsWarning = newsWarning,
            weekendNote = if (weekendModeActive) WeekendMode.NOTE else null,
            weekendModeActive = weekendModeActive,
            learningNote = learningNote,
            sentimentBuyPct = sentimentBuyPct,
            sentimentNote = sentiment.noteBangla,
            smartMoneyNote = smartMoneyNote,
            sessionNote = "${session.nameBangla}: ${session.noteBangla}",
            killzoneAlert = session.killzone,
            dataQualityNote = if (expiry.seconds < 30) {
                quality.noteBangla +
                    " ${expiry.label} candle data source nai — " +
                    "1m data + chart scan diye estimate, sabdhane."
            } else quality.noteBangla,
            dataBlockerReason = quality.blockerBangla,
            htfBlockerReason = htfBlockerReason,
            dxyNote = dxyNote,
            directionSignal = decision.directionSignal,
            recentFlipScore = RecentFlip.fromCandles(candles),
            marketIntelLines = intelLines,
            signalGrade = decision.grade,
            lossCooldownReason = lossCooldownR,
            dailyTargetReason = dailyTargetR,
            pairPauseReason = pairPauseR,
            updatedAtMs = System.currentTimeMillis()
        )
    }
}
