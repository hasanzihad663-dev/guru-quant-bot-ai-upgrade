package com.example.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.min

enum class LiveStatus(val label: String) {
    LIVE("LIVE"), RECONNECTING("RECONNECTING"), OFFLINE("OFFLINE")
}

data class LiveTick(
    val pair: TradingPair,
    val price: Double,
    val candle: Candle? = null,
    val timeframe: Timeframe? = null,
    val server: ExchangeServer,
    val timestampMs: Long = System.currentTimeMillis()
)

/**
 * Real-time WebSocket live server feed.
 * Binance / Bybit / OKX / Kraken: ticker + kline stream.
 * Coinbase: ticker stream (kline REST theke refresh hoy).
 * KuCoin: WebSocket-e token lage bole REST polling fallback.
 * Auto-reconnect exponential backoff shoho; fail hole REST polling choltei thake.
 */
class LiveFeed {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var pingJob: Job? = null
    private var attempt = 0
    private var currentServer: ExchangeServer? = null
    private var currentPair: TradingPair? = null
    private var currentTimeframe: Timeframe? = null
    @Volatile private var stopped = true

    private val _status = MutableStateFlow(LiveStatus.OFFLINE)
    val status: StateFlow<LiveStatus> = _status.asStateFlow()

    private val _ticks = MutableStateFlow<LiveTick?>(null)
    val ticks: StateFlow<LiveTick?> = _ticks.asStateFlow()

    private val _livePrices = MutableStateFlow<Map<TradingPair, Double>>(emptyMap())
    val livePrices: StateFlow<Map<TradingPair, Double>> = _livePrices.asStateFlow()

    fun start(server: ExchangeServer, pair: TradingPair, timeframe: Timeframe) {
        if (!stopped && server == currentServer && pair == currentPair &&
            timeframe == currentTimeframe && _status.value == LiveStatus.LIVE
        ) return
        stopInternal()
        stopped = false
        currentServer = server
        currentPair = pair
        currentTimeframe = timeframe
        attempt = 0
        connect()
    }

    fun stop() {
        stopped = true
        stopInternal()
        _status.value = LiveStatus.OFFLINE
    }

    private fun stopInternal() {
        reconnectJob?.cancel()
        pingJob?.cancel()
        webSocket?.close(1000, "restart")
        webSocket = null
    }

    private fun wsUrl(server: ExchangeServer, pair: TradingPair, tf: Timeframe): String? =
        when (server) {
            ExchangeServer.BINANCE -> {
                val interval = when (tf) {
                    Timeframe.M1 -> "1m"; Timeframe.M5 -> "5m"; Timeframe.M15 -> "15m"
                    Timeframe.H1 -> "1h"; Timeframe.H4 -> "4h"; Timeframe.D1 -> "1d"
                }
                val streams = mutableListOf(
                    "${pair.base.lowercase()}usdt@kline_$interval"
                )
                TradingPair.entries.forEach {
                    streams.add("${it.base.lowercase()}usdt@miniTicker")
                }
                "wss://data-stream.binance.vision/stream?streams=" +
                    streams.joinToString("/")
            }
            ExchangeServer.BYBIT -> "wss://stream.bybit.com/v5/public/spot"
            ExchangeServer.OKX -> "wss://ws.okx.com:8443/ws/v5/public"
            ExchangeServer.KRAKEN -> "wss://ws.kraken.com/v2"
            ExchangeServer.COINBASE -> "wss://ws-feed.exchange.coinbase.com"
            // REST-only server: WebSocket wired na, REST refresh + fallback chole
            ExchangeServer.KUCOIN, ExchangeServer.GATE, ExchangeServer.MEXC,
            ExchangeServer.BITGET, ExchangeServer.HTX,
            ExchangeServer.BITSTAMP, ExchangeServer.BITFINEX,
            ExchangeServer.GEMINI, ExchangeServer.CRYPTOCOM,
            ExchangeServer.BINGX, ExchangeServer.WHITEBIT,
            ExchangeServer.DERIBIT, ExchangeServer.LBANK,
            ExchangeServer.XT, ExchangeServer.POLONIEX,
            ExchangeServer.WOOX, ExchangeServer.BLOFIN,
            ExchangeServer.TOOBIT, ExchangeServer.OURBIT,
            ExchangeServer.BITUNIX, ExchangeServer.DEEPCOIN,
            ExchangeServer.COINSTORE -> null
        }

    private fun subscribeMessage(
        server: ExchangeServer, pair: TradingPair, tf: Timeframe
    ): String? = when (server) {
        ExchangeServer.BINANCE -> null // URL-ei stream deya
        ExchangeServer.BYBIT -> {
            val interval = when (tf) {
                Timeframe.M1 -> "1"; Timeframe.M5 -> "5"; Timeframe.M15 -> "15"
                Timeframe.H1 -> "60"; Timeframe.H4 -> "240"; Timeframe.D1 -> "D"
            }
            val args = JSONArray()
            args.put("kline.$interval.${pair.base}USDT")
            TradingPair.entries.forEach { args.put("tickers.${it.base}USDT") }
            JSONObject().put("op", "subscribe").put("args", args).toString()
        }
        ExchangeServer.OKX -> {
            val bar = when (tf) {
                Timeframe.M1 -> "candle1m"; Timeframe.M5 -> "candle5m"
                Timeframe.M15 -> "candle15m"; Timeframe.H1 -> "candle1H"
                Timeframe.H4 -> "candle4H"; Timeframe.D1 -> "candle1D"
            }
            val args = JSONArray()
            args.put(
                JSONObject().put("channel", bar)
                    .put("instId", "${pair.base}-USDT")
            )
            TradingPair.entries.forEach {
                args.put(
                    JSONObject().put("channel", "tickers")
                        .put("instId", "${it.base}-USDT")
                )
            }
            JSONObject().put("op", "subscribe").put("args", args).toString()
        }
        ExchangeServer.KRAKEN -> {
            val interval = tf.krakenMinutes
            val symbols = JSONArray()
            TradingPair.entries.forEach { symbols.put("${it.base}/USD") }
            // duto subscribe message lagbe; prothomta ticker, ditiyota ohlc
            JSONObject()
                .put("method", "subscribe")
                .put(
                    "params", JSONObject()
                        .put("channel", "ticker")
                        .put("symbol", symbols)
                ).toString() + "\n" + JSONObject()
                .put("method", "subscribe")
                .put(
                    "params", JSONObject()
                        .put("channel", "ohlc")
                        .put("symbol", JSONArray().put("${pair.base}/USD"))
                        .put("interval", interval)
                ).toString()
        }
        ExchangeServer.COINBASE -> {
            val products = JSONArray()
            TradingPair.entries.forEach { products.put(it.coinbaseProduct) }
            JSONObject()
                .put("type", "subscribe")
                .put("product_ids", products)
                .put("channels", JSONArray().put("ticker"))
                .toString()
        }
        ExchangeServer.KUCOIN, ExchangeServer.GATE, ExchangeServer.MEXC,
        ExchangeServer.BITGET, ExchangeServer.HTX,
        ExchangeServer.BITSTAMP, ExchangeServer.BITFINEX,
            ExchangeServer.GEMINI, ExchangeServer.CRYPTOCOM,
            ExchangeServer.BINGX, ExchangeServer.WHITEBIT,
            ExchangeServer.DERIBIT, ExchangeServer.LBANK,
            ExchangeServer.XT, ExchangeServer.POLONIEX,
            ExchangeServer.WOOX, ExchangeServer.BLOFIN,
            ExchangeServer.TOOBIT, ExchangeServer.OURBIT,
            ExchangeServer.BITUNIX, ExchangeServer.DEEPCOIN,
            ExchangeServer.COINSTORE -> null
    }

    private fun connect() {
        val server = currentServer ?: return
        val pair = currentPair ?: return
        val tf = currentTimeframe ?: return
        val url = wsUrl(server, pair, tf)
        if (url == null) {
            _status.value = LiveStatus.OFFLINE
            return
        }
        _status.value = LiveStatus.RECONNECTING
        val request = Request.Builder().url(url).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                attempt = 0
                _status.value = LiveStatus.LIVE
                subscribeMessage(server, pair, tf)?.split("\n")?.forEach {
                    webSocket.send(it)
                }
                if (server == ExchangeServer.OKX) {
                    pingJob?.cancel()
                    pingJob = scope.launch {
                        while (isActive) {
                            delay(25_000)
                            webSocket.send("ping")
                        }
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text == "pong") return
                runCatching { parseMessage(server, pair, tf, text) }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                scheduleReconnect()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                if (!stopped) scheduleReconnect()
            }
        })
    }

    private fun scheduleReconnect() {
        if (stopped) return
        _status.value = LiveStatus.RECONNECTING
        pingJob?.cancel()
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val backoffSec = min(30, 2 shl min(attempt, 4))
            attempt++
            delay(backoffSec * 1000L)
            if (!stopped && isActive) connect()
        }
    }

    private fun emit(pair: TradingPair, price: Double, candle: Candle?, tf: Timeframe?) {
        if (price <= 0) return
        _livePrices.value = _livePrices.value + (pair to price)
        _ticks.value = LiveTick(
            pair = pair,
            price = price,
            candle = candle,
            timeframe = tf,
            server = currentServer ?: ExchangeServer.BINANCE
        )
    }

    private fun pairFromSymbol(symbol: String): TradingPair? {
        val clean = symbol.uppercase()
            .replace("USDT", "").replace("USD", "")
            .replace("-", "").replace("/", "")
            .replace("XBT", "BTC")
        return TradingPair.entries.firstOrNull { it.base == clean }
    }

    private fun parseMessage(
        server: ExchangeServer, selectedPair: TradingPair,
        tf: Timeframe, text: String
    ) {
        val root = JSONObject(text)
        when (server) {
            ExchangeServer.BINANCE -> {
                val stream = root.optString("stream")
                val data = root.optJSONObject("data") ?: return
                if (stream.contains("@kline")) {
                    val k = data.optJSONObject("k") ?: return
                    val candle = Candle(
                        timestampSec = k.optLong("t") / 1000,
                        open = k.optString("o").toDoubleOrNull() ?: 0.0,
                        high = k.optString("h").toDoubleOrNull() ?: 0.0,
                        low = k.optString("l").toDoubleOrNull() ?: 0.0,
                        close = k.optString("c").toDoubleOrNull() ?: 0.0,
                        volume = k.optString("v").toDoubleOrNull() ?: 0.0
                    )
                    emit(selectedPair, candle.close, candle, tf)
                } else if (stream.contains("@miniTicker")) {
                    val pair = pairFromSymbol(data.optString("s")) ?: return
                    val price = data.optString("c").toDoubleOrNull() ?: return
                    emit(pair, price, null, null)
                }
            }
            ExchangeServer.BYBIT -> {
                val topic = root.optString("topic")
                val data = root.optJSONArray("data") ?: return
                if (topic.startsWith("kline")) {
                    val row = data.optJSONObject(0) ?: return
                    val candle = Candle(
                        timestampSec = (row.optString("start").toLongOrNull() ?: 0L) / 1000,
                        open = row.optString("open").toDoubleOrNull() ?: 0.0,
                        high = row.optString("high").toDoubleOrNull() ?: 0.0,
                        low = row.optString("low").toDoubleOrNull() ?: 0.0,
                        close = row.optString("close").toDoubleOrNull() ?: 0.0,
                        volume = row.optString("volume").toDoubleOrNull() ?: 0.0
                    )
                    emit(selectedPair, candle.close, candle, tf)
                } else if (topic.startsWith("tickers")) {
                    val row = data.optJSONObject(0) ?: return
                    val pair = pairFromSymbol(row.optString("symbol")) ?: return
                    val price = row.optString("lastPrice").toDoubleOrNull() ?: return
                    emit(pair, price, null, null)
                }
            }
            ExchangeServer.OKX -> {
                val arg = root.optJSONObject("arg") ?: return
                val channel = arg.optString("channel")
                val instId = arg.optString("instId")
                val pair = pairFromSymbol(instId) ?: return
                val data = root.optJSONArray("data") ?: return
                if (channel.startsWith("candle")) {
                    val row = data.optJSONArray(0) ?: return
                    val candle = Candle(
                        timestampSec = (row.optString(0).toLongOrNull() ?: 0L) / 1000,
                        open = row.optString(1).toDoubleOrNull() ?: 0.0,
                        high = row.optString(2).toDoubleOrNull() ?: 0.0,
                        low = row.optString(3).toDoubleOrNull() ?: 0.0,
                        close = row.optString(4).toDoubleOrNull() ?: 0.0,
                        volume = row.optString(5).toDoubleOrNull() ?: 0.0
                    )
                    emit(pair, candle.close, candle, tf)
                } else if (channel == "tickers") {
                    val row = data.optJSONObject(0) ?: return
                    val price = row.optString("last").toDoubleOrNull() ?: return
                    emit(pair, price, null, null)
                }
            }
            ExchangeServer.KRAKEN -> {
                val channel = root.optString("channel")
                val data = root.optJSONArray("data") ?: return
                for (i in 0 until data.length()) {
                    val row = data.optJSONObject(i) ?: continue
                    val pair = pairFromSymbol(row.optString("symbol")) ?: continue
                    if (channel == "ticker") {
                        val price = row.optDouble("last")
                        if (price > 0) emit(pair, price, null, null)
                    } else if (channel == "ohlc") {
                        val candle = Candle(
                            timestampSec = parseIsoToEpochSec(
                                row.optString("interval_begin")
                            ),
                            open = row.optDouble("open"),
                            high = row.optDouble("high"),
                            low = row.optDouble("low"),
                            close = row.optDouble("close"),
                            volume = row.optDouble("volume")
                        )
                        emit(pair, candle.close, candle, tf)
                    }
                }
            }
            ExchangeServer.COINBASE -> {
                if (root.optString("type") == "ticker") {
                    val pair = pairFromSymbol(root.optString("product_id")) ?: return
                    val price = root.optString("price").toDoubleOrNull() ?: return
                    emit(pair, price, null, null)
                }
            }
            ExchangeServer.KUCOIN, ExchangeServer.GATE, ExchangeServer.MEXC,
            ExchangeServer.BITGET, ExchangeServer.HTX,
            ExchangeServer.BITSTAMP, ExchangeServer.BITFINEX,
            ExchangeServer.GEMINI, ExchangeServer.CRYPTOCOM,
            ExchangeServer.BINGX, ExchangeServer.WHITEBIT,
            ExchangeServer.DERIBIT, ExchangeServer.LBANK,
            ExchangeServer.XT, ExchangeServer.POLONIEX,
            ExchangeServer.WOOX, ExchangeServer.BLOFIN,
            ExchangeServer.TOOBIT, ExchangeServer.OURBIT,
            ExchangeServer.BITUNIX, ExchangeServer.DEEPCOIN,
            ExchangeServer.COINSTORE -> Unit
        }
    }

    private fun parseIsoToEpochSec(iso: String): Long {
        return runCatching {
            java.time.Instant.parse(iso).epochSecond
        }.getOrDefault(System.currentTimeMillis() / 1000)
    }
}
