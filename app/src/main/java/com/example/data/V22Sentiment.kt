package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * v2.2 crypto sentiment: Funding Rate + Open Interest change +
 * Fear & Greed Index — shob public API, key lage na.
 *  - Fear & Greed: api.alternative.me/fng
 *  - Funding/OI: Binance futures public; fail hole Bybit public
 *    ticker theke funding (OI history na thakle OI score 0 honest).
 * Network fail/timeout hole score 0 + honest karon, fake number
 * banano hoy na. Cache 5 minute, timeout chhoto — scan slow hoy na.
 * Mot adjustment cap ±4, jeno calibration/bias na vange.
 * Sure% confidence score, win guarantee na.
 */
data class CryptoSentimentResult(
    /** Score adjustment -4..4. */
    val adjustment: Int,
    val reasons: List<IndicatorReason>,
    val fearGreed: Int? = null,
    val fundingRate: Double? = null,
    val oiChangePct: Double? = null
)

object V22Sentiment {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(2, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var fearGreedCache: Pair<Long, Int?> = 0L to null

    private val cache = mutableMapOf<String, Pair<Long, CryptoSentimentResult>>()
    private const val CACHE_MS = 5 * 60 * 1000L

    // ---------- Pure scoring (test kora jay, network lage na) ----------

    /** Fear & Greed contrarian chhoto score: extreme fear-e bounce chap. */
    fun fearGreedScore(value: Int?): Double {
        if (value == null) return 0.0
        return ((50.0 - value) / 50.0 * 2.0).coerceIn(-2.0, 2.0)
    }

    /** Funding beshi positive = long crowded, ulta chap (contrarian). */
    fun fundingScore(rate: Double?): Double {
        if (rate == null) return 0.0
        return (-rate / 0.0005 * 1.5).coerceIn(-2.0, 2.0)
    }

    /**
     * OI barle price-er diker trend confirm, OI komle durbol.
     * priceChangePct = eki somoy-e price koto % bodleche.
     */
    fun oiScore(oiChangePct: Double?, priceChangePct: Double): Double {
        if (oiChangePct == null || priceChangePct == 0.0) return 0.0
        val dir = if (priceChangePct > 0) 1.0 else -1.0
        val magnitude = (oiChangePct / 2.0).coerceIn(-1.5, 1.5)
        return dir * magnitude
    }

    fun combine(
        fearGreed: Int?,
        fundingRate: Double?,
        oiChangePct: Double?,
        priceChangePct: Double,
        sourceNote: String
    ): CryptoSentimentResult {
        val reasons = mutableListOf<IndicatorReason>()
        fun bias(score: Double) = when {
            score > 0.4 -> 1; score < -0.4 -> -1; else -> 0
        }
        val fgScore = fearGreedScore(fearGreed)
        reasons.add(IndicatorReason(
            "Fear & Greed",
            fearGreed?.toString() ?: "data nai",
            bias(fgScore),
            if (fearGreed == null)
                "Fear & Greed data paoa jayni — score 0, fake number banano hoyni."
            else "Fear & Greed $fearGreed/100 (alternative.me) — " +
                "extreme-e ulta ghura-r chap hisabe chhoto score."
        ))
        val fundScore = fundingScore(fundingRate)
        reasons.add(IndicatorReason(
            "Funding Rate",
            if (fundingRate == null) "data nai"
            else String.format(java.util.Locale.US, "%.4f%%", fundingRate * 100),
            bias(fundScore),
            if (fundingRate == null)
                "Funding rate data paoa jayni ($sourceNote) — score 0, fake na."
            else "Funding rate public futures data ($sourceNote) — " +
                "long/short crowded hole ulta chap hisabe chhoto score."
        ))
        val oi = oiScore(oiChangePct, priceChangePct)
        reasons.add(IndicatorReason(
            "Open Interest",
            if (oiChangePct == null) "data nai"
            else String.format(java.util.Locale.US, "%+.2f%%", oiChangePct),
            bias(oi),
            if (oiChangePct == null)
                "Open Interest change data paoa jayni — score 0, fake na."
            else "Open Interest change public futures data theke — " +
                "OI barle price-er dik confirm, komle durbol."
        ))
        val total = (fgScore + fundScore + oi).coerceIn(-4.0, 4.0)
        return CryptoSentimentResult(
            adjustment = total.toInt().coerceIn(-4, 4),
            reasons = reasons,
            fearGreed = fearGreed,
            fundingRate = fundingRate,
            oiChangePct = oiChangePct
        )
    }

    // ---------- Pure parse (regex, org.json lage na) ----------

    fun parseFearGreed(json: String): Int? =
        Regex(""""value"\s*:\s*"?(\d{1,3})"?""").find(json)
            ?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(0, 100)

    fun parseBinanceFunding(json: String): Double? =
        Regex(""""lastFundingRate"\s*:\s*"?(-?[\d.]+(?:[eE]-?\d+)?)"?""")
            .find(json)?.groupValues?.get(1)?.toDoubleOrNull()

    fun parseBybitFunding(json: String): Double? =
        Regex(""""fundingRate"\s*:\s*"?(-?[\d.]+(?:[eE]-?\d+)?)"?""")
            .find(json)?.groupValues?.get(1)?.toDoubleOrNull()

    /** OI history JSON theke prothom o sesh sumOpenInterest diye % change. */
    fun parseOiChangePct(json: String): Double? {
        val values = Regex(""""sumOpenInterest"\s*:\s*"?([\d.]+)"?""")
            .findAll(json).mapNotNull { it.groupValues[1].toDoubleOrNull() }
            .toList()
        if (values.size < 2 || values.first() <= 0.0) return null
        return (values.last() - values.first()) / values.first() * 100.0
    }

    // ---------- Fetch (cache + chhoto timeout, fail hole honest) ----------

    private fun get(url: String): String? = try {
        client.newCall(
            Request.Builder().url(url)
                .header("User-Agent", "GURUQuantBot/2.2")
                .build()
        ).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    } catch (_: Exception) {
        null
    }

    private suspend fun fetchFearGreed(): Int? {
        val (ts, cached) = fearGreedCache
        if (System.currentTimeMillis() - ts < CACHE_MS) return cached
        val value = withContext(Dispatchers.IO) {
            get("https://api.alternative.me/fng/?limit=1")
                ?.let { parseFearGreed(it) }
        }
        fearGreedCache = System.currentTimeMillis() to value
        return value
    }

    /**
     * Crypto pair-er sentiment. priceChangePct caller candle theke dey.
     * Shob fetch parallel, prottekta 2s timeout — scan atke thakbe na.
     */
    suspend fun fetch(
        pair: TradingPair,
        priceChangePct: Double
    ): CryptoSentimentResult {
        val symbol = pair.base + "USDT"
        synchronized(cache) {
            cache[symbol]?.let { (ts, result) ->
                if (System.currentTimeMillis() - ts < CACHE_MS) return result
            }
        }
        val result = coroutineScope {
            val fgDeferred = async { fetchFearGreed() }
            val fundingDeferred = async(Dispatchers.IO) {
                val binance = get(
                    "https://fapi.binance.com/fapi/v1/premiumIndex?symbol=$symbol"
                )?.let { parseBinanceFunding(it) }
                if (binance != null) {
                    binance to "Binance futures"
                } else {
                    val bybit = get(
                        "https://api.bybit.com/v5/market/tickers" +
                            "?category=linear&symbol=$symbol"
                    )?.let { parseBybitFunding(it) }
                    bybit to "Bybit futures"
                }
            }
            val oiDeferred = async(Dispatchers.IO) {
                get(
                    "https://fapi.binance.com/futures/data/openInterestHist" +
                        "?symbol=$symbol&period=5m&limit=12"
                )?.let { parseOiChangePct(it) }
            }
            val (funding, source) = fundingDeferred.await()
            combine(
                fearGreed = fgDeferred.await(),
                fundingRate = funding,
                oiChangePct = oiDeferred.await(),
                priceChangePct = priceChangePct,
                sourceNote = source
            )
        }
        synchronized(cache) {
            cache[symbol] = System.currentTimeMillis() to result
        }
        return result
    }
}
