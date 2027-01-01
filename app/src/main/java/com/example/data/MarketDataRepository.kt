package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Shob server-er public HTTPS market data — analysis-er jonno API key lage na.
 * Selected server prothome, fail hole automatic fallback onno server-e.
 */
class MarketDataRepository(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
) {
    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "GURU-Quant-Bot/1.0 (Android)")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string()
            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
            if (body.isNullOrBlank()) throw IllegalStateException("Empty response body")
            return body
        }
    }

    // ---------- Symbol / timeframe mapping ----------
    private fun usdtSymbol(pair: TradingPair) = "${pair.base}USDT"

    private fun binanceInterval(tf: Timeframe) = when (tf) {
        Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
        Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
    }

    private fun bybitInterval(tf: Timeframe) = when (tf) {
        Timeframe.M1 -> "1"; Timeframe.M5 -> "5"; Timeframe.M15 -> "15"
        Timeframe.H1 -> "60"; Timeframe.H4 -> "240"; Timeframe.D1 -> "D"
    }

    private fun okxBar(tf: Timeframe) = when (tf) {
        Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
        Timeframe.H1 -> "1H"; Timeframe.H4 -> "4H"; Timeframe.D1 -> "1D"
    }

    private fun kucoinType(tf: Timeframe) = when (tf) {
        Timeframe.M1 -> "1min"; Timeframe.M5 -> "5min"; Timeframe.M15 -> "15min"
        Timeframe.H1 -> "1hour"; Timeframe.H4 -> "4hour"; Timeframe.D1 -> "1day"
    }

    // ---------- Kraken ----------
    private fun fetchKrakenTickers(): Map<TradingPair, TickerQuote> {
        val pairs = TradingPair.entries.joinToString(",") { it.krakenPair }
        val root = JSONObject(
            executeGet("https://api.kraken.com/0/public/Ticker?pair=$pairs")
        )
        val errors = root.optJSONArray("error")
        if (errors != null && errors.length() > 0) {
            throw IllegalStateException("Kraken ticker error: ${errors.optString(0)}")
        }
        val result = root.optJSONObject("result")
            ?: throw IllegalStateException("Missing Kraken ticker result")
        val out = mutableMapOf<TradingPair, TickerQuote>()
        for (pair in TradingPair.entries) {
            val node = result.optJSONObject(pair.krakenTickerKey)
                ?: result.keys().asSequence()
                    .firstOrNull { it.contains(pair.base) || it.contains(pair.krakenPair) }
                    ?.let { result.optJSONObject(it) }
                ?: continue
            fun arr(key: String, idx: Int): Double =
                node.optJSONArray(key)?.optString(idx)?.toDoubleOrNull() ?: 0.0
            out[pair] = TickerQuote(
                lastPrice = arr("c", 0),
                open24h = node.optString("o").toDoubleOrNull() ?: 0.0,
                high24h = arr("h", 1),
                low24h = arr("l", 1),
                volume24h = arr("v", 1)
            )
        }
        if (out.isEmpty()) throw IllegalStateException("Missing Kraken ticker result")
        return out
    }

    private fun fetchKrakenCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val url = "https://api.kraken.com/0/public/OHLC?pair=${pair.krakenPair}" +
            "&interval=${tf.krakenMinutes}"
        val root = JSONObject(executeGet(url))
        val errors = root.optJSONArray("error")
        if (errors != null && errors.length() > 0) {
            throw IllegalStateException("Kraken OHLC error: ${errors.optString(0)}")
        }
        val result = root.optJSONObject("result")
            ?: throw IllegalStateException("Missing Kraken OHLC result")
        val key = result.keys().asSequence().firstOrNull { it != "last" }
            ?: throw IllegalStateException("Missing Kraken OHLC result")
        val arr = result.optJSONArray(key)
            ?: throw IllegalStateException("Empty Kraken OHLC array for ${pair.label}")
        val candles = ArrayList<Candle>(arr.length())
        for (i in 0 until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            candles.add(
                Candle(
                    timestampSec = row.optLong(0),
                    open = row.optString(1).toDoubleOrNull() ?: 0.0,
                    high = row.optString(2).toDoubleOrNull() ?: 0.0,
                    low = row.optString(3).toDoubleOrNull() ?: 0.0,
                    close = row.optString(4).toDoubleOrNull() ?: 0.0,
                    volume = row.optString(6).toDoubleOrNull() ?: 0.0
                )
            )
        }
        return candles
    }

    // ---------- Coinbase ----------
    private fun fetchCoinbaseCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val url = "https://api.exchange.coinbase.com/products/${pair.coinbaseProduct}" +
            "/candles?granularity=${tf.coinbaseGranularitySec}"
        val arr = JSONArray(executeGet(url))
        val candles = ArrayList<Candle>(arr.length())
        for (i in 0 until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            candles.add(
                Candle(
                    timestampSec = row.optLong(0),
                    open = row.optDouble(3),
                    high = row.optDouble(2),
                    low = row.optDouble(1),
                    close = row.optDouble(4),
                    volume = row.optDouble(5)
                )
            )
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchCoinbaseStats(pair: TradingPair): TickerQuote {
        val url = "https://api.exchange.coinbase.com/products/${pair.coinbaseProduct}/stats"
        val root = JSONObject(executeGet(url))
        val last = root.optString("last").toDoubleOrNull()
            ?: throw IllegalStateException("Missing Coinbase last")
        return TickerQuote(
            lastPrice = last,
            open24h = root.optString("open").toDoubleOrNull() ?: last,
            high24h = root.optString("high").toDoubleOrNull() ?: last,
            low24h = root.optString("low").toDoubleOrNull() ?: last,
            volume24h = root.optString("volume").toDoubleOrNull() ?: 0.0
        )
    }

    // ---------- Binance ----------
    private fun fetchBinanceCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val url = "https://data-api.binance.vision/api/v3/klines?symbol=${usdtSymbol(pair)}" +
            "&interval=${binanceInterval(tf)}&limit=200"
        val arr = JSONArray(executeGet(url))
        val candles = ArrayList<Candle>(arr.length())
        for (i in 0 until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            candles.add(
                Candle(
                    timestampSec = row.optLong(0) / 1000,
                    open = row.optString(1).toDoubleOrNull() ?: 0.0,
                    high = row.optString(2).toDoubleOrNull() ?: 0.0,
                    low = row.optString(3).toDoubleOrNull() ?: 0.0,
                    close = row.optString(4).toDoubleOrNull() ?: 0.0,
                    volume = row.optString(5).toDoubleOrNull() ?: 0.0
                )
            )
        }
        return candles
    }

    private fun fetchBinanceTicker(pair: TradingPair): TickerQuote {
        val url = "https://data-api.binance.vision/api/v3/ticker/24hr?symbol=${usdtSymbol(pair)}"
        val root = JSONObject(executeGet(url))
        return TickerQuote(
            lastPrice = root.optString("lastPrice").toDoubleOrNull() ?: 0.0,
            open24h = root.optString("openPrice").toDoubleOrNull() ?: 0.0,
            high24h = root.optString("highPrice").toDoubleOrNull() ?: 0.0,
            low24h = root.optString("lowPrice").toDoubleOrNull() ?: 0.0,
            volume24h = root.optString("volume").toDoubleOrNull() ?: 0.0
        )
    }

    // ---------- Bybit ----------
    private fun fetchBybitCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val url = "https://api.bybit.com/v5/market/kline?category=spot" +
            "&symbol=${usdtSymbol(pair)}&interval=${bybitInterval(tf)}&limit=200"
        val root = JSONObject(executeGet(url))
        val list = root.optJSONObject("result")?.optJSONArray("list")
            ?: throw IllegalStateException("Bybit kline error")
        val candles = ArrayList<Candle>(list.length())
        for (i in 0 until list.length()) {
            val row = list.optJSONArray(i) ?: continue
            candles.add(
                Candle(
                    timestampSec = (row.optString(0).toLongOrNull() ?: 0L) / 1000,
                    open = row.optString(1).toDoubleOrNull() ?: 0.0,
                    high = row.optString(2).toDoubleOrNull() ?: 0.0,
                    low = row.optString(3).toDoubleOrNull() ?: 0.0,
                    close = row.optString(4).toDoubleOrNull() ?: 0.0,
                    volume = row.optString(5).toDoubleOrNull() ?: 0.0
                )
            )
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchBybitTicker(pair: TradingPair): TickerQuote {
        val url = "https://api.bybit.com/v5/market/tickers?category=spot" +
            "&symbol=${usdtSymbol(pair)}"
        val root = JSONObject(executeGet(url))
        val node = root.optJSONObject("result")?.optJSONArray("list")?.optJSONObject(0)
            ?: throw IllegalStateException("Bybit ticker error")
        return TickerQuote(
            lastPrice = node.optString("lastPrice").toDoubleOrNull() ?: 0.0,
            open24h = node.optString("prevPrice24h").toDoubleOrNull() ?: 0.0,
            high24h = node.optString("highPrice24h").toDoubleOrNull() ?: 0.0,
            low24h = node.optString("lowPrice24h").toDoubleOrNull() ?: 0.0,
            volume24h = node.optString("volume24h").toDoubleOrNull() ?: 0.0
        )
    }

    // ---------- OKX ----------
    private fun fetchOkxCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val url = "https://www.okx.com/api/v5/market/candles" +
            "?instId=${pair.base}-USDT&bar=${okxBar(tf)}&limit=200"
        val root = JSONObject(executeGet(url))
        val data = root.optJSONArray("data")
            ?: throw IllegalStateException("OKX candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONArray(i) ?: continue
            candles.add(
                Candle(
                    timestampSec = (row.optString(0).toLongOrNull() ?: 0L) / 1000,
                    open = row.optString(1).toDoubleOrNull() ?: 0.0,
                    high = row.optString(2).toDoubleOrNull() ?: 0.0,
                    low = row.optString(3).toDoubleOrNull() ?: 0.0,
                    close = row.optString(4).toDoubleOrNull() ?: 0.0,
                    volume = row.optString(5).toDoubleOrNull() ?: 0.0
                )
            )
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchOkxTicker(pair: TradingPair): TickerQuote {
        val url = "https://www.okx.com/api/v5/market/ticker?instId=${pair.base}-USDT"
        val root = JSONObject(executeGet(url))
        val node = root.optJSONArray("data")?.optJSONObject(0)
            ?: throw IllegalStateException("OKX ticker error")
        return TickerQuote(
            lastPrice = node.optString("last").toDoubleOrNull() ?: 0.0,
            open24h = node.optString("open24h").toDoubleOrNull() ?: 0.0,
            high24h = node.optString("high24h").toDoubleOrNull() ?: 0.0,
            low24h = node.optString("low24h").toDoubleOrNull() ?: 0.0,
            volume24h = node.optString("vol24h").toDoubleOrNull() ?: 0.0
        )
    }

    // ---------- KuCoin ----------
    private fun fetchKucoinCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val url = "https://api.kucoin.com/api/v1/market/candles" +
            "?type=${kucoinType(tf)}&symbol=${pair.base}-USDT"
        val root = JSONObject(executeGet(url))
        if (root.optString("code") != "200000") {
            throw IllegalStateException(
                "KuCoin candle error: " + root.optString("msg", root.optString("code"))
            )
        }
        val data = root.optJSONArray("data")
            ?: throw IllegalStateException("KuCoin candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONArray(i) ?: continue
            // KuCoin row: [time, open, close, high, low, volume, turnover]
            candles.add(
                Candle(
                    timestampSec = row.optString(0).toLongOrNull() ?: 0L,
                    open = row.optString(1).toDoubleOrNull() ?: 0.0,
                    close = row.optString(2).toDoubleOrNull() ?: 0.0,
                    high = row.optString(3).toDoubleOrNull() ?: 0.0,
                    low = row.optString(4).toDoubleOrNull() ?: 0.0,
                    volume = row.optString(5).toDoubleOrNull() ?: 0.0
                )
            )
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchKucoinTicker(pair: TradingPair): TickerQuote {
        val url = "https://api.kucoin.com/api/v1/market/stats?symbol=${pair.base}-USDT"
        val root = JSONObject(executeGet(url))
        val node = root.optJSONObject("data")
            ?: throw IllegalStateException("KuCoin ticker error")
        val last = node.optString("last").toDoubleOrNull() ?: 0.0
        val changeRate = node.optString("changeRate").toDoubleOrNull() ?: 0.0
        return TickerQuote(
            lastPrice = last,
            open24h = if (changeRate != -1.0) last / (1.0 + changeRate) else last,
            high24h = node.optString("high").toDoubleOrNull() ?: last,
            low24h = node.optString("low").toDoubleOrNull() ?: last,
            volume24h = node.optString("vol").toDoubleOrNull() ?: 0.0
        )
    }


    // ---------- Gate.io ----------
    private fun gateInterval(tf: Timeframe) = when (tf) {
        Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
        Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
    }

    private fun fetchGateCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val url = "https://api.gateio.ws/api/v4/spot/candlesticks" +
            "?currency_pair=${pair.base}_USDT&interval=${gateInterval(tf)}&limit=200"
        val arr = JSONArray(executeGet(url))
        val candles = ArrayList<Candle>(arr.length())
        for (i in 0 until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            // Gate row: [time, quoteVolume, close, high, low, open, baseVolume, closed]
            candles.add(
                Candle(
                    timestampSec = row.optString(0).toLongOrNull() ?: 0L,
                    open = row.optString(5).toDoubleOrNull() ?: 0.0,
                    high = row.optString(3).toDoubleOrNull() ?: 0.0,
                    low = row.optString(4).toDoubleOrNull() ?: 0.0,
                    close = row.optString(2).toDoubleOrNull() ?: 0.0,
                    volume = row.optString(6).toDoubleOrNull() ?: 0.0
                )
            )
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchGateTicker(pair: TradingPair): TickerQuote {
        val url = "https://api.gateio.ws/api/v4/spot/tickers?currency_pair=${pair.base}_USDT"
        val node = JSONArray(executeGet(url)).optJSONObject(0)
            ?: throw IllegalStateException("Gate.io ticker error")
        val last = node.optString("last").toDoubleOrNull() ?: 0.0
        val changePct = node.optString("change_percentage").toDoubleOrNull() ?: 0.0
        return TickerQuote(
            lastPrice = last,
            open24h = if (changePct != -100.0) last / (1.0 + changePct / 100.0) else last,
            high24h = node.optString("high_24h").toDoubleOrNull() ?: last,
            low24h = node.optString("low_24h").toDoubleOrNull() ?: last,
            volume24h = node.optString("base_volume").toDoubleOrNull() ?: 0.0
        )
    }

    // ---------- MEXC ----------
    private fun mexcInterval(tf: Timeframe) = when (tf) {
        Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
        Timeframe.H1 -> "60m"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
    }

    private fun fetchMexcCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val url = "https://api.mexc.com/api/v3/klines?symbol=${usdtSymbol(pair)}" +
            "&interval=${mexcInterval(tf)}&limit=200"
        val arr = JSONArray(executeGet(url))
        val candles = ArrayList<Candle>(arr.length())
        for (i in 0 until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            candles.add(
                Candle(
                    timestampSec = row.optLong(0) / 1000,
                    open = row.optString(1).toDoubleOrNull() ?: 0.0,
                    high = row.optString(2).toDoubleOrNull() ?: 0.0,
                    low = row.optString(3).toDoubleOrNull() ?: 0.0,
                    close = row.optString(4).toDoubleOrNull() ?: 0.0,
                    volume = row.optString(5).toDoubleOrNull() ?: 0.0
                )
            )
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchMexcTicker(pair: TradingPair): TickerQuote {
        val url = "https://api.mexc.com/api/v3/ticker/24hr?symbol=${usdtSymbol(pair)}"
        val root = JSONObject(executeGet(url))
        return TickerQuote(
            lastPrice = root.optString("lastPrice").toDoubleOrNull() ?: 0.0,
            open24h = root.optString("openPrice").toDoubleOrNull() ?: 0.0,
            high24h = root.optString("highPrice").toDoubleOrNull() ?: 0.0,
            low24h = root.optString("lowPrice").toDoubleOrNull() ?: 0.0,
            volume24h = root.optString("volume").toDoubleOrNull() ?: 0.0
        )
    }

    // ---------- Bitget ----------
    private fun bitgetGranularity(tf: Timeframe) = when (tf) {
        Timeframe.M1 -> "1min"; Timeframe.M5 -> "5min"; Timeframe.M15 -> "15min"
        Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1day"
    }

    private fun fetchBitgetCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val url = "https://api.bitget.com/api/v2/spot/market/candles" +
            "?symbol=${usdtSymbol(pair)}&granularity=${bitgetGranularity(tf)}&limit=200"
        val root = JSONObject(executeGet(url))
        if (root.optString("code") != "00000") {
            throw IllegalStateException(
                "Bitget candle error: " + root.optString("msg", root.optString("code"))
            )
        }
        val data = root.optJSONArray("data")
            ?: throw IllegalStateException("Bitget candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONArray(i) ?: continue
            candles.add(
                Candle(
                    timestampSec = (row.optString(0).toLongOrNull() ?: 0L) / 1000,
                    open = row.optString(1).toDoubleOrNull() ?: 0.0,
                    high = row.optString(2).toDoubleOrNull() ?: 0.0,
                    low = row.optString(3).toDoubleOrNull() ?: 0.0,
                    close = row.optString(4).toDoubleOrNull() ?: 0.0,
                    volume = row.optString(5).toDoubleOrNull() ?: 0.0
                )
            )
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchBitgetTicker(pair: TradingPair): TickerQuote {
        val url = "https://api.bitget.com/api/v2/spot/market/tickers?symbol=${usdtSymbol(pair)}"
        val root = JSONObject(executeGet(url))
        val node = root.optJSONArray("data")?.optJSONObject(0)
            ?: throw IllegalStateException("Bitget ticker error")
        return TickerQuote(
            lastPrice = node.optString("lastPr").toDoubleOrNull() ?: 0.0,
            open24h = node.optString("open").toDoubleOrNull() ?: 0.0,
            high24h = node.optString("high24h").toDoubleOrNull() ?: 0.0,
            low24h = node.optString("low24h").toDoubleOrNull() ?: 0.0,
            volume24h = node.optString("baseVolume").toDoubleOrNull() ?: 0.0
        )
    }

    // ---------- HTX (Huobi) ----------
    private fun htxPeriod(tf: Timeframe) = when (tf) {
        Timeframe.M1 -> "1min"; Timeframe.M5 -> "5min"; Timeframe.M15 -> "15min"
        Timeframe.H1 -> "60min"; Timeframe.H4 -> "4hour"; Timeframe.D1 -> "1day"
    }

    private fun fetchHtxCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val url = "https://api.huobi.pro/market/history/kline" +
            "?symbol=${pair.base.lowercase()}usdt&period=${htxPeriod(tf)}&size=200"
        val root = JSONObject(executeGet(url))
        if (root.optString("status") != "ok") {
            throw IllegalStateException("HTX candle error: " + root.optString("err-msg"))
        }
        val data = root.optJSONArray("data")
            ?: throw IllegalStateException("HTX candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONObject(i) ?: continue
            candles.add(
                Candle(
                    timestampSec = row.optLong("id"),
                    open = row.optDouble("open"),
                    high = row.optDouble("high"),
                    low = row.optDouble("low"),
                    close = row.optDouble("close"),
                    volume = row.optDouble("amount")
                )
            )
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchHtxTicker(pair: TradingPair): TickerQuote {
        val url = "https://api.huobi.pro/market/detail/merged" +
            "?symbol=${pair.base.lowercase()}usdt"
        val root = JSONObject(executeGet(url))
        val tick = root.optJSONObject("tick")
            ?: throw IllegalStateException("HTX ticker error")
        return TickerQuote(
            lastPrice = tick.optDouble("close"),
            open24h = tick.optDouble("open"),
            high24h = tick.optDouble("high"),
            low24h = tick.optDouble("low"),
            volume24h = tick.optDouble("amount")
        )
    }

    // ---------- Bitstamp ----------
    private fun bitstampStep(tf: Timeframe) = when (tf) {
        Timeframe.M1 -> 60; Timeframe.M5 -> 300; Timeframe.M15 -> 900
        Timeframe.H1 -> 3600; Timeframe.H4 -> 14400; Timeframe.D1 -> 86400
    }

    private fun fetchBitstampCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val url = "https://www.bitstamp.net/api/v2/ohlc/${pair.base.lowercase()}usd/" +
            "?step=${bitstampStep(tf)}&limit=200"
        val root = JSONObject(executeGet(url))
        val ohlc = root.optJSONObject("data")?.optJSONArray("ohlc")
            ?: throw IllegalStateException("Bitstamp candle error")
        val candles = ArrayList<Candle>(ohlc.length())
        for (i in 0 until ohlc.length()) {
            val row = ohlc.optJSONObject(i) ?: continue
            candles.add(
                Candle(
                    timestampSec = row.optString("timestamp").toLongOrNull() ?: 0L,
                    open = row.optString("open").toDoubleOrNull() ?: 0.0,
                    high = row.optString("high").toDoubleOrNull() ?: 0.0,
                    low = row.optString("low").toDoubleOrNull() ?: 0.0,
                    close = row.optString("close").toDoubleOrNull() ?: 0.0,
                    volume = row.optString("volume").toDoubleOrNull() ?: 0.0
                )
            )
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchBitstampTicker(pair: TradingPair): TickerQuote {
        val url = "https://www.bitstamp.net/api/v2/ticker/${pair.base.lowercase()}usd/"
        val root = JSONObject(executeGet(url))
        val last = root.optString("last").toDoubleOrNull() ?: 0.0
        return TickerQuote(
            lastPrice = last,
            open24h = root.optString("open_24").toDoubleOrNull()
                ?: root.optString("open").toDoubleOrNull() ?: last,
            high24h = root.optString("high").toDoubleOrNull() ?: last,
            low24h = root.optString("low").toDoubleOrNull() ?: last,
            volume24h = root.optString("volume").toDoubleOrNull() ?: 0.0
        )
    }


    // ---------- v2.0: aro live server (endpoint live test kora) ----------
    private fun fetchBitfinexCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val interval = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1D"
        }
        val url = "https://api-pub.bitfinex.com/v2/candles/trade:$interval" +
            ":t${pair.base}USD/hist?limit=200"
        val arr = JSONArray(executeGet(url))
        val candles = ArrayList<Candle>(arr.length())
        for (i in 0 until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            // Bitfinex order: [mts, open, close, high, low, volume]
            candles.add(Candle(
                timestampSec = row.optLong(0) / 1000,
                open = row.optDouble(1), close = row.optDouble(2),
                high = row.optDouble(3), low = row.optDouble(4),
                volume = row.optDouble(5)
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchBitfinexTicker(pair: TradingPair): TickerQuote {
        val arr = JSONArray(executeGet(
            "https://api-pub.bitfinex.com/v2/ticker/t${pair.base}USD"))
        val last = arr.optDouble(6)
        return TickerQuote(last, last - arr.optDouble(4),
            arr.optDouble(8), arr.optDouble(9), arr.optDouble(7))
    }

    private fun fetchGeminiCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val interval = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "1hr"; Timeframe.H4 -> "6hr"; Timeframe.D1 -> "1day"
        }
        val url = "https://api.gemini.com/v2/candles/" +
            "${pair.base.lowercase()}usd/$interval"
        val arr = JSONArray(executeGet(url))
        val candles = ArrayList<Candle>(arr.length())
        for (i in 0 until arr.length()) {
            val row = arr.optJSONArray(i) ?: continue
            candles.add(Candle(
                timestampSec = row.optLong(0) / 1000,
                open = row.optDouble(1), high = row.optDouble(2),
                low = row.optDouble(3), close = row.optDouble(4),
                volume = row.optDouble(5)
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchGeminiTicker(pair: TradingPair): TickerQuote {
        val root = JSONObject(executeGet(
            "https://api.gemini.com/v1/pubticker/${pair.base.lowercase()}usd"))
        val last = root.optString("last").toDoubleOrNull() ?: 0.0
        val vol = root.optJSONObject("volume")
            ?.optString(pair.base)?.toDoubleOrNull() ?: 0.0
        return TickerQuote(last, last, last, last, vol)
    }

    private fun fetchCryptoComCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val interval = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1D"
        }
        val url = "https://api.crypto.com/exchange/v1/public/get-candlestick" +
            "?instrument_name=${pair.base}_USDT&timeframe=$interval&count=200"
        val root = JSONObject(executeGet(url))
        if (root.optInt("code", -1) != 0) {
            throw IllegalStateException("Crypto.com candle error")
        }
        val data = root.optJSONObject("result")?.optJSONArray("data")
            ?: throw IllegalStateException("Crypto.com candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONObject(i) ?: continue
            candles.add(Candle(
                timestampSec = row.optLong("t") / 1000,
                open = row.optString("o").toDoubleOrNull() ?: 0.0,
                high = row.optString("h").toDoubleOrNull() ?: 0.0,
                low = row.optString("l").toDoubleOrNull() ?: 0.0,
                close = row.optString("c").toDoubleOrNull() ?: 0.0,
                volume = row.optString("v").toDoubleOrNull() ?: 0.0
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchCryptoComTicker(pair: TradingPair): TickerQuote {
        val root = JSONObject(executeGet(
            "https://api.crypto.com/exchange/v1/public/get-tickers" +
                "?instrument_name=${pair.base}_USDT"))
        val row = root.optJSONObject("result")?.optJSONArray("data")
            ?.optJSONObject(0) ?: throw IllegalStateException("Crypto.com ticker error")
        val last = row.optString("a").toDoubleOrNull() ?: 0.0
        return TickerQuote(
            last,
            row.optString("o").toDoubleOrNull() ?: last,
            row.optString("h").toDoubleOrNull() ?: last,
            row.optString("l").toDoubleOrNull() ?: last,
            row.optString("v").toDoubleOrNull() ?: 0.0
        )
    }

    private fun fetchBingxCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val interval = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
        }
        val url = "https://open-api.bingx.com/openApi/spot/v2/market/kline" +
            "?symbol=${pair.base}-USDT&interval=$interval&limit=200"
        val root = JSONObject(executeGet(url))
        if (root.optInt("code", -1) != 0) {
            throw IllegalStateException("BingX candle error")
        }
        val data = root.optJSONArray("data")
            ?: throw IllegalStateException("BingX candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONArray(i) ?: continue
            candles.add(Candle(
                timestampSec = row.optLong(0) / 1000,
                open = row.optDouble(1), high = row.optDouble(2),
                low = row.optDouble(3), close = row.optDouble(4),
                volume = row.optDouble(5)
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchBingxTicker(pair: TradingPair): TickerQuote {
        val root = JSONObject(executeGet(
            "https://open-api.bingx.com/openApi/spot/v1/ticker/24hr" +
                "?symbol=${pair.base}-USDT"))
        val row = root.optJSONArray("data")?.optJSONObject(0)
            ?: throw IllegalStateException("BingX ticker error")
        return TickerQuote(
            row.optDouble("lastPrice"), row.optDouble("openPrice"),
            row.optDouble("highPrice"), row.optDouble("lowPrice"),
            row.optDouble("volume")
        )
    }

    private fun fetchWhitebitCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val interval = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
        }
        val url = "https://whitebit.com/api/v1/public/kline" +
            "?market=${pair.base}_USDT&interval=$interval&limit=200"
        val root = JSONObject(executeGet(url))
        val data = root.optJSONArray("result")
            ?: throw IllegalStateException("WhiteBIT candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONArray(i) ?: continue
            // WhiteBIT order: [tsSec, open, close, high, low, volume, quoteVolume]
            candles.add(Candle(
                timestampSec = row.optLong(0),
                open = row.optString(1).toDoubleOrNull() ?: 0.0,
                close = row.optString(2).toDoubleOrNull() ?: 0.0,
                high = row.optString(3).toDoubleOrNull() ?: 0.0,
                low = row.optString(4).toDoubleOrNull() ?: 0.0,
                volume = row.optString(5).toDoubleOrNull() ?: 0.0
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchDeribitCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val instrument = when (pair.base) {
            "BTC" -> "BTC-PERPETUAL"
            "ETH" -> "ETH-PERPETUAL"
            else -> "${pair.base}_USDC-PERPETUAL"
        }
        val resolution = when (tf) {
            Timeframe.M1 -> "1"; Timeframe.M5 -> "5"; Timeframe.M15 -> "15"
            Timeframe.H1 -> "60"; Timeframe.H4 -> "240"; Timeframe.D1 -> "1D"
        }
        val nowMs = System.currentTimeMillis()
        val startMs = nowMs - 220L * tf.krakenMinutes * 60_000L
        val url = "https://www.deribit.com/api/v2/public/" +
            "get_tradingview_chart_data?instrument_name=$instrument" +
            "&start_timestamp=$startMs&end_timestamp=$nowMs" +
            "&resolution=$resolution"
        val result = JSONObject(executeGet(url)).optJSONObject("result")
            ?: throw IllegalStateException("Deribit candle error")
        val ticks = result.optJSONArray("ticks")
            ?: throw IllegalStateException("Deribit candle error")
        val opens = result.optJSONArray("open")
        val highs = result.optJSONArray("high")
        val lows = result.optJSONArray("low")
        val closes = result.optJSONArray("close")
        val volumes = result.optJSONArray("volume")
        val candles = ArrayList<Candle>(ticks.length())
        for (i in 0 until ticks.length()) {
            candles.add(Candle(
                timestampSec = ticks.optLong(i) / 1000,
                open = opens?.optDouble(i) ?: 0.0,
                high = highs?.optDouble(i) ?: 0.0,
                low = lows?.optDouble(i) ?: 0.0,
                close = closes?.optDouble(i) ?: 0.0,
                volume = volumes?.optDouble(i) ?: 0.0
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }


    // v2.4 LBank public kline (live test 2026-12-29: BTC 1m 200 OK).
    // Order: [tsSec, open, high, low, close, volume]
    private fun fetchLbankCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val type = when (tf) {
            Timeframe.M1 -> "minute1"; Timeframe.M5 -> "minute5"
            Timeframe.M15 -> "minute15"; Timeframe.H1 -> "hour1"
            Timeframe.H4 -> "hour4"; Timeframe.D1 -> "day1"
        }
        val startSec = System.currentTimeMillis() / 1000 -
            220L * tf.krakenMinutes * 60L
        val url = "https://api.lbkex.com/v2/kline.do" +
            "?symbol=${pair.base.lowercase()}_usdt&type=$type" +
            "&size=200&time=$startSec"
        val data = JSONObject(executeGet(url)).optJSONArray("data")
            ?: throw IllegalStateException("LBank candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONArray(i) ?: continue
            candles.add(Candle(
                timestampSec = row.optLong(0),
                open = row.optDouble(1), high = row.optDouble(2),
                low = row.optDouble(3), close = row.optDouble(4),
                volume = row.optDouble(5)
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchLbankTicker(pair: TradingPair): TickerQuote {
        val url = "https://api.lbkex.com/v2/ticker/24hr.do" +
            "?symbol=${pair.base.lowercase()}_usdt"
        val data = JSONObject(executeGet(url)).optJSONArray("data")
        val ticker = data?.optJSONObject(0)?.optJSONObject("ticker")
            ?: throw IllegalStateException("LBank ticker error")
        val latest = ticker.optString("latest").toDoubleOrNull() ?: 0.0
        val changePct = ticker.optString("change").toDoubleOrNull() ?: 0.0
        return TickerQuote(
            lastPrice = latest,
            open24h = if (changePct != -100.0) {
                latest / (1.0 + changePct / 100.0)
            } else latest,
            high24h = ticker.optString("high").toDoubleOrNull() ?: latest,
            low24h = ticker.optString("low").toDoubleOrNull() ?: latest,
            volume24h = ticker.optString("vol").toDoubleOrNull() ?: 0.0
        )
    }

    // v2.4 XT.com public kline (live test 2026-12-29: BTC 1m 200 OK).
    private fun fetchXtCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val interval = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
        }
        val url = "https://sapi.xt.com/v4/public/kline" +
            "?symbol=${pair.base.lowercase()}_usdt&interval=$interval&limit=200"
        val data = JSONObject(executeGet(url)).optJSONArray("result")
            ?: throw IllegalStateException("XT candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONObject(i) ?: continue
            candles.add(Candle(
                timestampSec = row.optLong("t") / 1000,
                open = row.optString("o").toDoubleOrNull() ?: 0.0,
                high = row.optString("h").toDoubleOrNull() ?: 0.0,
                low = row.optString("l").toDoubleOrNull() ?: 0.0,
                close = row.optString("c").toDoubleOrNull() ?: 0.0,
                volume = row.optString("q").toDoubleOrNull() ?: 0.0
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchXtTicker(pair: TradingPair): TickerQuote {
        val url = "https://sapi.xt.com/v4/public/ticker/24h" +
            "?symbol=${pair.base.lowercase()}_usdt"
        val row = JSONObject(executeGet(url)).optJSONArray("result")
            ?.optJSONObject(0)
            ?: throw IllegalStateException("XT ticker error")
        return TickerQuote(
            lastPrice = row.optString("c").toDoubleOrNull() ?: 0.0,
            open24h = row.optString("o").toDoubleOrNull() ?: 0.0,
            high24h = row.optString("h").toDoubleOrNull() ?: 0.0,
            low24h = row.optString("l").toDoubleOrNull() ?: 0.0,
            volume24h = row.optString("q").toDoubleOrNull() ?: 0.0
        )
    }

    // v2.8 Poloniex public candle (live test 2026-12-29: sob
    // pair 1m 200 OK). Row: [low, high, open, close, amount,
    // quantity, ..., tradeCount, tsMs, ...]
    private fun fetchPoloniexCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val interval = when (tf) {
            Timeframe.M1 -> "MINUTE_1"; Timeframe.M5 -> "MINUTE_5"
            Timeframe.M15 -> "MINUTE_15"; Timeframe.H1 -> "HOUR_1"
            Timeframe.H4 -> "HOUR_4"; Timeframe.D1 -> "DAY_1"
        }
        val url = "https://api.poloniex.com/markets/${pair.base}_USDT" +
            "/candles?interval=$interval&limit=200"
        val data = org.json.JSONArray(executeGet(url))
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONArray(i) ?: continue
            candles.add(Candle(
                timestampSec = row.optLong(9) / 1000,
                open = row.optString(2).toDoubleOrNull() ?: 0.0,
                high = row.optString(1).toDoubleOrNull() ?: 0.0,
                low = row.optString(0).toDoubleOrNull() ?: 0.0,
                close = row.optString(3).toDoubleOrNull() ?: 0.0,
                volume = row.optString(5).toDoubleOrNull() ?: 0.0
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchPoloniexTicker(pair: TradingPair): TickerQuote {
        val url = "https://api.poloniex.com/markets/${pair.base}_USDT/ticker24h"
        val row = JSONObject(executeGet(url))
        return TickerQuote(
            lastPrice = row.optString("close").toDoubleOrNull() ?: 0.0,
            open24h = row.optString("open").toDoubleOrNull() ?: 0.0,
            high24h = row.optString("high").toDoubleOrNull() ?: 0.0,
            low24h = row.optString("low").toDoubleOrNull() ?: 0.0,
            volume24h = row.optString("quantity").toDoubleOrNull() ?: 0.0
        )
    }

    // v2.8 WOO X public kline (live test 2026-12-29: sob pair
    // 1m 200 OK, rows ulta order-e ase — sort kora hoy).
    private fun fetchWooxCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val type = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
        }
        val url = "https://api.woox.io/v1/public/kline" +
            "?symbol=SPOT_${pair.base}_USDT&type=$type&limit=200"
        val rows = JSONObject(executeGet(url)).optJSONArray("rows")
            ?: throw IllegalStateException("WOO X candle error")
        val candles = ArrayList<Candle>(rows.length())
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            candles.add(Candle(
                timestampSec = row.optLong("start_timestamp") / 1000,
                open = row.optDouble("open"), high = row.optDouble("high"),
                low = row.optDouble("low"), close = row.optDouble("close"),
                volume = row.optDouble("volume")
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    // v2.8 BloFin public candle (live test 2026-12-29: sob pair
    // 1m 200 OK; swap market data, spot-er kachakachi price).
    // Row: [tsMs, open, high, low, close, vol, volCcy, volQuote, confirm]
    private fun fetchBlofinCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val bar = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "1H"; Timeframe.H4 -> "4H"; Timeframe.D1 -> "1D"
        }
        val url = "https://openapi.blofin.com/api/v1/market/candles" +
            "?instId=${pair.base}-USDT&bar=$bar&limit=200"
        val data = JSONObject(executeGet(url)).optJSONArray("data")
            ?: throw IllegalStateException("BloFin candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONArray(i) ?: continue
            candles.add(Candle(
                timestampSec = row.optString(0).toLongOrNull()?.div(1000) ?: 0L,
                open = row.optString(1).toDoubleOrNull() ?: 0.0,
                high = row.optString(2).toDoubleOrNull() ?: 0.0,
                low = row.optString(3).toDoubleOrNull() ?: 0.0,
                close = row.optString(4).toDoubleOrNull() ?: 0.0,
                volume = row.optString(6).toDoubleOrNull() ?: 0.0
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchBlofinTicker(pair: TradingPair): TickerQuote {
        val url = "https://openapi.blofin.com/api/v1/market/tickers" +
            "?instId=${pair.base}-USDT"
        val row = JSONObject(executeGet(url)).optJSONArray("data")
            ?.optJSONObject(0)
            ?: throw IllegalStateException("BloFin ticker error")
        return TickerQuote(
            lastPrice = row.optString("last").toDoubleOrNull() ?: 0.0,
            open24h = row.optString("open24h").toDoubleOrNull() ?: 0.0,
            high24h = row.optString("high24h").toDoubleOrNull() ?: 0.0,
            low24h = row.optString("low24h").toDoubleOrNull() ?: 0.0,
            volume24h = row.optString("volCurrency24h").toDoubleOrNull() ?: 0.0
        )
    }


    // v3.7 Toobit public kline (live test 2026-12-30: sob pair
    // 1m 200 OK). Row: [tsMs, open, high, low, close, volume, ...]
    private fun fetchToobitCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val interval = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
        }
        val url = "https://api.toobit.com/quote/v1/klines" +
            "?symbol=${pair.base}USDT&interval=$interval&limit=200"
        val data = org.json.JSONArray(executeGet(url))
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONArray(i) ?: continue
            candles.add(Candle(
                timestampSec = row.optLong(0) / 1000,
                open = row.optString(1).toDoubleOrNull() ?: 0.0,
                high = row.optString(2).toDoubleOrNull() ?: 0.0,
                low = row.optString(3).toDoubleOrNull() ?: 0.0,
                close = row.optString(4).toDoubleOrNull() ?: 0.0,
                volume = row.optString(5).toDoubleOrNull() ?: 0.0
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchToobitTicker(pair: TradingPair): TickerQuote {
        val url = "https://api.toobit.com/quote/v1/ticker/24hr" +
            "?symbol=${pair.base}USDT"
        val row = org.json.JSONArray(executeGet(url)).optJSONObject(0)
            ?: throw IllegalStateException("Toobit ticker error")
        return TickerQuote(
            lastPrice = row.optString("c").toDoubleOrNull() ?: 0.0,
            open24h = row.optString("o").toDoubleOrNull() ?: 0.0,
            high24h = row.optString("h").toDoubleOrNull() ?: 0.0,
            low24h = row.optString("l").toDoubleOrNull() ?: 0.0,
            volume24h = row.optString("v").toDoubleOrNull() ?: 0.0
        )
    }

    // v3.7 Ourbit public kline (live test 2026-12-30: sob pair
    // 1m 200 OK; 1h interval nai, "60m" lage — test kore deya).
    // Row: [tsMs, open, high, low, close, volume, ...]
    private fun fetchOurbitCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val interval = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "60m"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
        }
        val url = "https://api.ourbit.com/api/v3/klines" +
            "?symbol=${pair.base}USDT&interval=$interval&limit=200"
        val data = org.json.JSONArray(executeGet(url))
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONArray(i) ?: continue
            candles.add(Candle(
                timestampSec = row.optLong(0) / 1000,
                open = row.optString(1).toDoubleOrNull() ?: 0.0,
                high = row.optString(2).toDoubleOrNull() ?: 0.0,
                low = row.optString(3).toDoubleOrNull() ?: 0.0,
                close = row.optString(4).toDoubleOrNull() ?: 0.0,
                volume = row.optString(5).toDoubleOrNull() ?: 0.0
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchOurbitTicker(pair: TradingPair): TickerQuote {
        val url = "https://api.ourbit.com/api/v3/ticker/24hr" +
            "?symbol=${pair.base}USDT"
        val row = JSONObject(executeGet(url))
        return TickerQuote(
            lastPrice = row.optString("lastPrice").toDoubleOrNull() ?: 0.0,
            open24h = row.optString("openPrice").toDoubleOrNull() ?: 0.0,
            high24h = row.optString("highPrice").toDoubleOrNull() ?: 0.0,
            low24h = row.optString("lowPrice").toDoubleOrNull() ?: 0.0,
            volume24h = row.optString("volume").toDoubleOrNull() ?: 0.0
        )
    }

    // v3.7 Bitunix public futures kline (live test 2026-12-30:
    // sob pair 1m 200 OK; swap/futures data, spot-er kachakachi
    // price; rows ulta order-e ase — sort kora hoy).
    private fun fetchBitunixCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val interval = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
        }
        val url = "https://fapi.bitunix.com/api/v1/futures/market/kline" +
            "?symbol=${pair.base}USDT&interval=$interval&limit=200"
        val data = JSONObject(executeGet(url)).optJSONArray("data")
            ?: throw IllegalStateException("Bitunix candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONObject(i) ?: continue
            candles.add(Candle(
                timestampSec = (row.optString("time").toLongOrNull() ?: 0L) / 1000,
                open = row.optString("open").toDoubleOrNull() ?: 0.0,
                high = row.optString("high").toDoubleOrNull() ?: 0.0,
                low = row.optString("low").toDoubleOrNull() ?: 0.0,
                close = row.optString("close").toDoubleOrNull() ?: 0.0,
                volume = row.optString("baseVol").toDoubleOrNull() ?: 0.0
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    private fun fetchBitunixTicker(pair: TradingPair): TickerQuote {
        val url = "https://fapi.bitunix.com/api/v1/futures/market/tickers" +
            "?symbols=${pair.base}USDT"
        val row = JSONObject(executeGet(url)).optJSONArray("data")
            ?.optJSONObject(0)
            ?: throw IllegalStateException("Bitunix ticker error")
        return TickerQuote(
            lastPrice = row.optString("lastPrice").toDoubleOrNull() ?: 0.0,
            open24h = row.optString("open").toDoubleOrNull() ?: 0.0,
            high24h = row.optString("high").toDoubleOrNull() ?: 0.0,
            low24h = row.optString("low").toDoubleOrNull() ?: 0.0,
            volume24h = row.optString("baseVol").toDoubleOrNull() ?: 0.0
        )
    }

    // v3.7 Deepcoin public swap candle (live test 2026-12-30:
    // sob pair 1m 200 OK; swap data, spot-er kachakachi price;
    // rows ulta order-e ase — sort kora hoy).
    // Row: [tsMs, open, high, low, close, vol, volQuote]
    private fun fetchDeepcoinCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val bar = when (tf) {
            Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
            Timeframe.H1 -> "1H"; Timeframe.H4 -> "4H"; Timeframe.D1 -> "1D"
        }
        val url = "https://api.deepcoin.com/deepcoin/market/candles" +
            "?instId=${pair.base}-USDT-SWAP&bar=$bar&limit=200"
        val data = JSONObject(executeGet(url)).optJSONArray("data")
            ?: throw IllegalStateException("Deepcoin candle error")
        val candles = ArrayList<Candle>(data.length())
        for (i in 0 until data.length()) {
            val row = data.optJSONArray(i) ?: continue
            val close = row.optString(4).toDoubleOrNull() ?: 0.0
            val quoteVol = row.optString(6).toDoubleOrNull() ?: 0.0
            candles.add(Candle(
                timestampSec = (row.optString(0).toLongOrNull() ?: 0L) / 1000,
                open = row.optString(1).toDoubleOrNull() ?: 0.0,
                high = row.optString(2).toDoubleOrNull() ?: 0.0,
                low = row.optString(3).toDoubleOrNull() ?: 0.0,
                close = close,
                // vol contract-e ase, quoteVol/close = base volume
                volume = if (close > 0.0) quoteVol / close else 0.0
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    // v3.7 Coinstore public kline (live test 2026-12-30: sob pair
    // 1m 200 OK; H1-te "60min", H4-te "4hour" lage — test kora).
    private fun fetchCoinstoreCandles(pair: TradingPair, tf: Timeframe): List<Candle> {
        val period = when (tf) {
            Timeframe.M1 -> "1min"; Timeframe.M5 -> "5min"
            Timeframe.M15 -> "15min"; Timeframe.H1 -> "60min"
            Timeframe.H4 -> "4hour"; Timeframe.D1 -> "1day"
        }
        val url = "https://api.coinstore.com/api/v1/market/kline/" +
            "${pair.base}USDT?period=$period&size=200"
        val items = JSONObject(executeGet(url)).optJSONObject("data")
            ?.optJSONArray("item")
            ?: throw IllegalStateException("Coinstore candle error")
        val candles = ArrayList<Candle>(items.length())
        for (i in 0 until items.length()) {
            val row = items.optJSONObject(i) ?: continue
            candles.add(Candle(
                timestampSec = row.optLong("startTime"),
                open = row.optString("open").toDoubleOrNull() ?: 0.0,
                high = row.optString("high").toDoubleOrNull() ?: 0.0,
                low = row.optString("low").toDoubleOrNull() ?: 0.0,
                close = row.optString("close").toDoubleOrNull() ?: 0.0,
                volume = row.optString("volume").toDoubleOrNull() ?: 0.0
            ))
        }
        return candles.sortedBy { it.timestampSec }
    }

    // ---------- Generic per-server fetch ----------
    private fun fetchCandlesFrom(
        server: ExchangeServer, pair: TradingPair, tf: Timeframe
    ): List<Candle> {
        val candles = when (server) {
            ExchangeServer.KRAKEN -> fetchKrakenCandles(pair, tf)
            ExchangeServer.COINBASE -> fetchCoinbaseCandles(pair, tf)
            ExchangeServer.BINANCE -> fetchBinanceCandles(pair, tf)
            ExchangeServer.BYBIT -> fetchBybitCandles(pair, tf)
            ExchangeServer.OKX -> fetchOkxCandles(pair, tf)
            ExchangeServer.KUCOIN -> fetchKucoinCandles(pair, tf)
            ExchangeServer.GATE -> fetchGateCandles(pair, tf)
            ExchangeServer.MEXC -> fetchMexcCandles(pair, tf)
            ExchangeServer.BITGET -> fetchBitgetCandles(pair, tf)
            ExchangeServer.HTX -> fetchHtxCandles(pair, tf)
            ExchangeServer.BITSTAMP -> fetchBitstampCandles(pair, tf)
            ExchangeServer.BITFINEX -> fetchBitfinexCandles(pair, tf)
            ExchangeServer.GEMINI -> fetchGeminiCandles(pair, tf)
            ExchangeServer.CRYPTOCOM -> fetchCryptoComCandles(pair, tf)
            ExchangeServer.BINGX -> fetchBingxCandles(pair, tf)
            ExchangeServer.WHITEBIT -> fetchWhitebitCandles(pair, tf)
            ExchangeServer.DERIBIT -> fetchDeribitCandles(pair, tf)
            ExchangeServer.LBANK -> fetchLbankCandles(pair, tf)
            ExchangeServer.XT -> fetchXtCandles(pair, tf)
            ExchangeServer.POLONIEX -> fetchPoloniexCandles(pair, tf)
            ExchangeServer.WOOX -> fetchWooxCandles(pair, tf)
            ExchangeServer.BLOFIN -> fetchBlofinCandles(pair, tf)
            ExchangeServer.TOOBIT -> fetchToobitCandles(pair, tf)
            ExchangeServer.OURBIT -> fetchOurbitCandles(pair, tf)
            ExchangeServer.BITUNIX -> fetchBitunixCandles(pair, tf)
            ExchangeServer.DEEPCOIN -> fetchDeepcoinCandles(pair, tf)
            ExchangeServer.COINSTORE -> fetchCoinstoreCandles(pair, tf)
        }
        if (candles.size < 30) {
            throw IllegalStateException(
                "Insufficient candles returned for ${pair.label} (${server.label})"
            )
        }
        // v2.0 live check: stale/invalid data hole ei server bad,
        // fallback onno live server-e jabe — purano price-e signal na.
        val lastCandle = candles.maxByOrNull { it.timestampSec }
        if (lastCandle == null || lastCandle.close <= 0.0) {
            throw IllegalStateException(
                "Invalid live data for ${pair.label} (${server.label})"
            )
        }
        val tfSec = tf.krakenMinutes * 60L
        val ageSec = System.currentTimeMillis() / 1000 - lastCandle.timestampSec
        val maxAgeSec = if (tf == Timeframe.D1) 3 * 86_400L
            else maxOf(3 * tfSec, 900L)
        if (ageSec > maxAgeSec) {
            throw IllegalStateException(
                "Stale data (${ageSec / 60} min purano) " +
                    "for ${pair.label} (${server.label})"
            )
        }
        return candles.takeLast(200)
    }

    private fun fetchTickerFrom(server: ExchangeServer, pair: TradingPair): TickerQuote? =
        runCatching {
            when (server) {
                ExchangeServer.KRAKEN -> fetchKrakenTickers()[pair]
                ExchangeServer.COINBASE -> fetchCoinbaseStats(pair)
                ExchangeServer.BINANCE -> fetchBinanceTicker(pair)
                ExchangeServer.BYBIT -> fetchBybitTicker(pair)
                ExchangeServer.OKX -> fetchOkxTicker(pair)
                ExchangeServer.KUCOIN -> fetchKucoinTicker(pair)
                ExchangeServer.GATE -> fetchGateTicker(pair)
                ExchangeServer.MEXC -> fetchMexcTicker(pair)
                ExchangeServer.BITGET -> fetchBitgetTicker(pair)
                ExchangeServer.HTX -> fetchHtxTicker(pair)
                ExchangeServer.BITSTAMP -> fetchBitstampTicker(pair)
                ExchangeServer.BITFINEX -> fetchBitfinexTicker(pair)
                ExchangeServer.GEMINI -> fetchGeminiTicker(pair)
                ExchangeServer.CRYPTOCOM -> fetchCryptoComTicker(pair)
                ExchangeServer.BINGX -> fetchBingxTicker(pair)
                // WhiteBIT/Deribit public ticker ekhane boro/unstable,
                // candle close-i price hisebe jothesto — fake ticker na.
                ExchangeServer.LBANK -> fetchLbankTicker(pair)
                ExchangeServer.XT -> fetchXtTicker(pair)
                ExchangeServer.POLONIEX -> fetchPoloniexTicker(pair)
                ExchangeServer.BLOFIN -> fetchBlofinTicker(pair)
                ExchangeServer.TOOBIT -> fetchToobitTicker(pair)
                ExchangeServer.OURBIT -> fetchOurbitTicker(pair)
                ExchangeServer.BITUNIX -> fetchBitunixTicker(pair)
                // WOO X public info-te price nai, Deepcoin/Coinstore
                // ticker sob pair ekshathe boro list-e ase — candle
                // close-i price, fake ticker na.
                ExchangeServer.WHITEBIT, ExchangeServer.DERIBIT,
                ExchangeServer.WOOX, ExchangeServer.DEEPCOIN,
                ExchangeServer.COINSTORE ->
                    throw IllegalStateException("Ticker nai, candle price use hobe")
            }
        }.getOrNull()

    private fun fallbackOrder(primary: ExchangeServer): List<ExchangeServer> =
        listOf(primary) + ExchangeServer.entries.filter { it != primary }

    /** v1.8: nirdishto ek server theke candle (cross-check-er jonno). */
    suspend fun fetchCandlesFromServer(
        server: ExchangeServer,
        pair: TradingPair,
        tf: Timeframe
    ): List<Candle> = withContext(Dispatchers.IO) {
        fetchCandlesFrom(server, pair, tf)
    }

    /** Selected server theke, fail hole porer server theke. */
    suspend fun fetchCandlesWithFallback(
        primary: ExchangeServer,
        pair: TradingPair,
        tf: Timeframe
    ): Pair<List<Candle>, ExchangeServer> = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (server in fallbackOrder(primary)) {
            try {
                return@withContext fetchCandlesFrom(server, pair, tf) to server
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Unable to load live market data")
    }

    suspend fun fetchPairSnapshot(
        pair: TradingPair,
        timeframe: Timeframe,
        config: QuantConfig,
        primaryServer: ExchangeServer = ExchangeServer.KRAKEN,
        ticker: TickerQuote? = null
    ): QuantSnapshot = withContext(Dispatchers.IO) {
        var lastError: Exception? = null
        for (server in fallbackOrder(primaryServer)) {
            try {
                val candles = fetchCandlesFrom(server, pair, timeframe)
                val quote = ticker ?: fetchTickerFrom(server, pair)
                return@withContext QuantEngine.analyze(
                    pair, timeframe, candles, quote, config,
                    "${server.label} Live HTTPS"
                )
            } catch (e: Exception) {
                lastError = e
            }
        }
        throw lastError ?: IllegalStateException("Unable to load live market data")
    }

    suspend fun fetchAllSnapshots(settings: OverlaySettings): FetchBatchResult {
        val started = System.currentTimeMillis()
        val snapshots = coroutineScope {
            TradingPair.entries.map { pair ->
                async {
                    pair to runCatching {
                        fetchPairSnapshot(
                            pair, settings.timeframe,
                            settings.quantConfig, settings.selectedServer
                        )
                    }.getOrNull()
                }
            }.awaitAll()
        }.mapNotNull { (pair, snap) -> snap?.let { pair to it } }.toMap()

        if (snapshots.isEmpty()) {
            throw IllegalStateException("Unable to load live market data")
        }
        val sources = snapshots.values.map { it.dataSource }.distinct()
        return FetchBatchResult(
            snapshots = snapshots,
            endpointUsed = sources.joinToString(" + "),
            latencyMs = System.currentTimeMillis() - started
        )
    }

    /** Prottek server-er ping/status check. */
    suspend fun pingServer(server: ExchangeServer): ServerStatus =
        withContext(Dispatchers.IO) {
            val started = System.currentTimeMillis()
            try {
                val url = when (server) {
                    ExchangeServer.KRAKEN ->
                        "https://api.kraken.com/0/public/Time"
                    ExchangeServer.COINBASE ->
                        "https://api.exchange.coinbase.com/time"
                    ExchangeServer.BINANCE ->
                        "https://data-api.binance.vision/api/v3/ping"
                    ExchangeServer.BYBIT ->
                        "https://api.bybit.com/v5/market/time"
                    ExchangeServer.OKX ->
                        "https://www.okx.com/api/v5/public/time"
                    ExchangeServer.KUCOIN ->
                        "https://api.kucoin.com/api/v1/timestamp"
                    ExchangeServer.GATE ->
                        "https://api.gateio.ws/api/v4/spot/time"
                    ExchangeServer.MEXC ->
                        "https://api.mexc.com/api/v3/ping"
                    ExchangeServer.BITGET ->
                        "https://api.bitget.com/api/v2/public/time"
                    ExchangeServer.HTX ->
                        "https://api.huobi.pro/v1/common/timestamp"
                    ExchangeServer.BITSTAMP ->
                        "https://www.bitstamp.net/api/v2/ticker/btcusd/"
                    ExchangeServer.BITFINEX ->
                        "https://api-pub.bitfinex.com/v2/platform/status"
                    ExchangeServer.GEMINI ->
                        "https://api.gemini.com/v1/symbols"
                    ExchangeServer.CRYPTOCOM ->
                        "https://api.crypto.com/exchange/v1/public/" +
                            "get-tickers?instrument_name=BTC_USDT"
                    ExchangeServer.BINGX ->
                        "https://open-api.bingx.com/openApi/spot/v1/" +
                            "ticker/24hr?symbol=BTC-USDT"
                    ExchangeServer.WHITEBIT ->
                        "https://whitebit.com/api/v1/public/kline" +
                            "?market=BTC_USDT&interval=1m&limit=1"
                    ExchangeServer.DERIBIT ->
                        "https://www.deribit.com/api/v2/public/get_time"
                    ExchangeServer.LBANK ->
                        "https://api.lbkex.com/v2/ticker/24hr.do" +
                            "?symbol=btc_usdt"
                    ExchangeServer.XT ->
                        "https://sapi.xt.com/v4/public/ticker/24h" +
                            "?symbol=btc_usdt"
                    ExchangeServer.POLONIEX ->
                        "https://api.poloniex.com/markets/BTC_USDT/ticker24h"
                    ExchangeServer.WOOX ->
                        "https://api.woox.io/v1/public/kline" +
                            "?symbol=SPOT_BTC_USDT&type=1m&limit=1"
                    ExchangeServer.BLOFIN ->
                        "https://openapi.blofin.com/api/v1/market/tickers" +
                            "?instId=BTC-USDT"
                    ExchangeServer.TOOBIT ->
                        "https://api.toobit.com/quote/v1/ticker/24hr" +
                            "?symbol=BTCUSDT"
                    ExchangeServer.OURBIT ->
                        "https://api.ourbit.com/api/v3/ticker/24hr" +
                            "?symbol=BTCUSDT"
                    ExchangeServer.BITUNIX ->
                        "https://fapi.bitunix.com/api/v1/futures/" +
                            "market/tickers?symbols=BTCUSDT"
                    ExchangeServer.DEEPCOIN ->
                        "https://api.deepcoin.com/deepcoin/market/" +
                            "candles?instId=BTC-USDT-SWAP&bar=1m&limit=1"
                    ExchangeServer.COINSTORE ->
                        "https://api.coinstore.com/api/v1/market/" +
                            "kline/BTCUSDT?period=1min&size=1"
                }
                executeGet(url)
                ServerStatus(
                    server = server,
                    online = true,
                    pingMs = System.currentTimeMillis() - started
                )
            } catch (e: Exception) {
                ServerStatus(
                    server = server,
                    online = false,
                    pingMs = -1,
                    lastError = e.message
                )
            }
        }

    suspend fun pingAllServers(): List<ServerStatus> = coroutineScope {
        ExchangeServer.entries.map { server ->
            async { pingServer(server) }
        }.awaitAll()
    }
}
