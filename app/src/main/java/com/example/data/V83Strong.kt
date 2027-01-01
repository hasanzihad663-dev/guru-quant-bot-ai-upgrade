package com.example.data

import java.time.Instant

/**
 * v8.3 strong item:
 * 1) biquote.io free API (key/signup lage na) — forex/gold/silver
 *    OHLC live test 2026-12-30: EURUSD/XAUUSD/XAGUSD HTTP 200.
 *    Yahoo fail holeo data asbe; Quotex OTC price alada hote pare.
 * 2) Pair onujayi setting (threshold adj + min payout).
 * 3) Payout 80%+ na hole nio na note.
 * Journal learning weight + news block ager thekei ache
 * (AiLearning / NewsCalendar), ekhane aro strong kora.
 */
object V83Strong {

    // ---------- biquote ----------
    fun biquoteSymbol(yahooSymbol: String): String? = when (yahooSymbol) {
        "EURUSD=X" -> "EURUSD"; "GBPUSD=X" -> "GBPUSD"
        "USDJPY=X" -> "USDJPY"; "AUDUSD=X" -> "AUDUSD"
        "USDCAD=X" -> "USDCAD"; "USDCHF=X" -> "USDCHF"
        "NZDUSD=X" -> "NZDUSD"; "EURGBP=X" -> "EURGBP"
        "GC=F", "XAUUSD=X" -> "XAUUSD"
        "SI=F", "XAGUSD=X" -> "XAGUSD"
        "CL=F" -> "USOIL"
        else -> null
    }

    fun biquoteInterval(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"
        Timeframe.M15 -> "15m"; Timeframe.H1 -> "1h"
        Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
    }

    fun biquoteUrl(symbol: String, tf: Timeframe): String =
        "https://biquote.io/api/$symbol/ohlc" +
            "?interval=${biquoteInterval(tf)}&limit=200"

    /** biquote OHLC JSON parse (regex — unit test-eo chole).
     *  Bars newest-first ashe, oldest-first kore return. */
    fun parseBiquoteOhlc(json: String): List<Candle> {
        val barRegex = Regex(
            "\"openTime\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*" +
                "\"open\"\\s*:\\s*([0-9.eE+-]+)\\s*,\\s*" +
                "\"high\"\\s*:\\s*([0-9.eE+-]+)\\s*,\\s*" +
                "\"low\"\\s*:\\s*([0-9.eE+-]+)\\s*,\\s*" +
                "\"close\"\\s*:\\s*([0-9.eE+-]+)"
        )
        val candles = barRegex.findAll(json).mapNotNull { m ->
            val ts = runCatching {
                Instant.parse(m.groupValues[1]).epochSecond
            }.getOrNull() ?: return@mapNotNull null
            val o = m.groupValues[2].toDoubleOrNull() ?: return@mapNotNull null
            val h = m.groupValues[3].toDoubleOrNull() ?: return@mapNotNull null
            val l = m.groupValues[4].toDoubleOrNull() ?: return@mapNotNull null
            val c = m.groupValues[5].toDoubleOrNull() ?: return@mapNotNull null
            if (c <= 0) null else Candle(ts, o, h, l, c, 0.0)
        }.toList().sortedBy { it.timestampSec }
        if (candles.size < 30) throw IllegalStateException(
            "biquote data porjapto nai (${candles.size} candle)")
        return candles.takeLast(200)
    }

    /** biquote economic calendar -> NewsEvent (news block-er 2nd source). */
    fun parseBiquoteCalendar(json: String): List<NewsEvent> {
        val events = mutableListOf<NewsEvent>()
        for (obj in Regex("\\{[^{}]*\\}").findAll(json)) {
            val s = obj.value
            fun f(name: String) = Regex("\"$name\"\\s*:\\s*\"([^\"]*)\"")
                .find(s)?.groupValues?.get(1)?.trim() ?: ""
            val time = f("time"); val name = f("name")
            if (time.isEmpty() || name.isEmpty()) continue
            val ms = runCatching {
                Instant.parse(time).toEpochMilli()
            }.getOrNull() ?: continue
            events.add(NewsEvent(
                title = name,
                currency = f("currency").uppercase(),
                impact = if (f("importance") == "high") "High" else "Medium",
                timeMs = ms, forecast = "", previous = ""))
        }
        return events.sortedBy { it.timeMs }
    }

    const val BIQUOTE_CALENDAR_URL =
        "https://biquote.io/api/calendar/upcoming?importance=high&limit=50"

    // ---------- Pair onujayi setting ----------
    data class PairSetting(
        val thresholdAdj: Int,
        val minPayoutPct: Double,
        val noteBangla: String
    )

    fun pairSetting(asset: QuotexAsset): PairSetting = when (asset.category) {
        QuotexCategory.FOREX -> PairSetting(0, 80.0,
            "Forex pair: Sure threshold normal, payout 80%+ lagbe.")
        QuotexCategory.METALS -> PairSetting(2, 80.0,
            "Gold/Silver/Oil: laf beshi, tai Sure threshold +2, " +
                "payout 80%+ lagbe.")
        QuotexCategory.CRYPTO -> PairSetting(1, 80.0,
            "Crypto: volatility beshi, Sure threshold +1, " +
                "payout 80%+ lagbe.")
        QuotexCategory.INDICES -> PairSetting(2, 80.0,
            "Index: news-e laf dey, Sure threshold +2, " +
                "payout 80%+ lagbe.")
        QuotexCategory.STOCKS -> PairSetting(2, 80.0,
            "Stock: market time-ei chole, news-e laf dey, Sure " +
                "threshold +2, payout 80%+ lagbe.")
    }

    /** Pair setting shoho effective threshold (50..65 cap). */
    fun effectiveThreshold(base: Int, asset: QuotexAsset): Int =
        (base + pairSetting(asset).thresholdAdj).coerceIn(50, 65)

    /** Payout 80%+ na hole nio na — min kokhono 80-er niche na. */
    fun effectiveMinPayout(userMin: Double, asset: QuotexAsset): Double =
        maxOf(80.0, userMin, pairSetting(asset).minPayoutPct)

    // ---------- TwelveData (user-er nijer key, encrypted save) ----------
    fun twelveDataSymbol(yahooSymbol: String): String? = when (yahooSymbol) {
        "EURUSD=X" -> "EUR/USD"; "GBPUSD=X" -> "GBP/USD"
        "USDJPY=X" -> "USD/JPY"; "AUDUSD=X" -> "AUD/USD"
        "USDCAD=X" -> "USD/CAD"; "USDCHF=X" -> "USD/CHF"
        "NZDUSD=X" -> "NZD/USD"; "EURGBP=X" -> "EUR/GBP"
        "GC=F", "XAUUSD=X" -> "XAU/USD"
        "SI=F", "XAGUSD=X" -> "XAG/USD"
        "CL=F" -> "WTI/USD"
        // v9.1: US stock free Basic-e real-time; crypto-o free.
        "AAPL", "MSFT", "NVDA", "TSLA" -> yahooSymbol
        "BTC-USD" -> "BTC/USD"; "ETH-USD" -> "ETH/USD"
        "SOL-USD" -> "SOL/USD"; "XRP-USD" -> "XRP/USD"
        // US index (DJI/SPX/NDX) free Basic-e nai (Grow+) —
        // call kore credit noshto na, Yahoo fallback honest.
        else -> null
    }

    fun twelveDataInterval(tf: Timeframe): String = when (tf) {
        Timeframe.M1 -> "1min"; Timeframe.M5 -> "5min"
        Timeframe.M15 -> "15min"; Timeframe.H1 -> "1h"
        Timeframe.H4 -> "4h"; Timeframe.D1 -> "1day"
    }

    /** Key URL-e boshe shudhu TwelveData server-e jay, log-e na. */
    fun twelveDataUrl(symbol: String, tf: Timeframe, key: String): String =
        "https://api.twelvedata.com/time_series?symbol=" +
            java.net.URLEncoder.encode(symbol, "UTF-8") +
            "&interval=${twelveDataInterval(tf)}&outputsize=200" +
            "&apikey=" + java.net.URLEncoder.encode(key, "UTF-8")

    fun parseTwelveData(json: String): List<Candle> {
        if (json.contains("\"code\":429")) throw IllegalStateException(
            "TwelveData rate-limit (429) — free server fallback")
        if (json.contains("\"status\":\"error\"") ||
            json.contains("\"code\":401") || json.contains("\"code\":403")
        ) throw IllegalStateException(
            "TwelveData key kaj korche na — key thik ache kina dekho")
        val re = Regex(
            "\"datetime\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*" +
                "\"open\"\\s*:\\s*\"([0-9.eE+-]+)\"\\s*,\\s*" +
                "\"high\"\\s*:\\s*\"([0-9.eE+-]+)\"\\s*,\\s*" +
                "\"low\"\\s*:\\s*\"([0-9.eE+-]+)\"\\s*,\\s*" +
                "\"close\"\\s*:\\s*\"([0-9.eE+-]+)\"" +
                "(?:\\s*,\\s*\"volume\"\\s*:\\s*\"([0-9.eE+-]+)\")?")
        val fmt = java.time.format.DateTimeFormatter
            .ofPattern("yyyy-MM-dd HH:mm:ss")
        val candles = re.findAll(json).mapNotNull { m ->
            val ts = runCatching {
                java.time.LocalDateTime.parse(m.groupValues[1], fmt)
                    .toEpochSecond(java.time.ZoneOffset.UTC)
            }.getOrNull() ?: runCatching {
                java.time.LocalDate.parse(m.groupValues[1])
                    .atStartOfDay().toEpochSecond(java.time.ZoneOffset.UTC)
            }.getOrNull() ?: return@mapNotNull null
            val c = m.groupValues[5].toDoubleOrNull() ?: return@mapNotNull null
            if (c <= 0) null else Candle(ts,
                m.groupValues[2].toDouble(), m.groupValues[3].toDouble(),
                m.groupValues[4].toDouble(), c,
                m.groupValues[6].toDoubleOrNull() ?: 0.0)
        }.toList().sortedBy { it.timestampSec }
        if (candles.size < 30) throw IllegalStateException(
            "TwelveData data porjapto nai (${candles.size} candle)")
        return candles.takeLast(200)
    }

    fun payoutNote(payoutPct: Double): String? =
        if (payoutPct < 80.0)
            "Payout ${payoutPct.toInt()}% — 80%+ na hole nio na, " +
                "kom payout-e jit leo labh kom."
        else null
}
