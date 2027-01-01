package com.example.data

import java.util.Locale
import kotlin.math.abs

enum class TradingPair(
    val id: String,
    val base: String,
    val quote: String,
    val displayName: String,
    val krakenPair: String,
    val krakenTickerKey: String,
    val coinbaseProduct: String,
    val decimals: Int
) {
    BTC("BTC", "BTC", "USD", "Bitcoin", "XBTUSD", "XXBTZUSD", "BTC-USD", 1),
    ETH("ETH", "ETH", "USD", "Ethereum", "ETHUSD", "XETHZUSD", "ETH-USD", 2),
    SOL("SOL", "SOL", "USD", "Solana", "SOLUSD", "SOLUSD", "SOL-USD", 2),
    XRP("XRP", "XRP", "USD", "Ripple", "XRPUSD", "XXRPZUSD", "XRP-USD", 4),
    ADA("ADA", "ADA", "USD", "Cardano", "ADAUSD", "ADAUSD", "ADA-USD", 4),
    DOGE("DOGE", "DOGE", "USD", "Dogecoin", "DOGEUSD", "XDGUSD", "DOGE-USD", 5);

    val label: String get() = "$base/$quote"
    fun fmtPrice(v: Double): String =
        if (v == 0.0) "--" else String.format(Locale.US, "%,.${decimals}f", v)
}

enum class Timeframe(val label: String, val krakenMinutes: Int, val coinbaseGranularitySec: Int) {
    M1("1m", 1, 60),
    M5("5m", 5, 300),
    M15("15m", 15, 900),
    H1("1h", 60, 3600),
    H4("4h", 240, 21600), // Coinbase-e 4h granularity nai, fallback-e 6h
    D1("1d", 1440, 86400)
}

enum class SignalType(val label: String, val shortLabel: String) {
    STRONG_BUY("STRONG BUY", "S.BUY"),
    BUY("BUY", "BUY"),
    NEUTRAL("NEUTRAL", "HOLD"),
    SELL("SELL", "SELL"),
    STRONG_SELL("STRONG SELL", "S.SELL");

    val isBullish: Boolean get() = this == BUY || this == STRONG_BUY
    val isBearish: Boolean get() = this == SELL || this == STRONG_SELL
}

enum class ConnectionStatus { CONNECTING, LIVE, DEGRADED, ERROR }

/** Shob market-data server — public API, analysis-er jonno key lage na. */
enum class ExchangeServer(val label: String, val host: String) {
    KRAKEN("Kraken", "api.kraken.com"),
    COINBASE("Coinbase", "api.exchange.coinbase.com"),
    BINANCE("Binance", "api.binance.com"),
    BYBIT("Bybit", "api.bybit.com"),
    OKX("OKX", "www.okx.com"),
    KUCOIN("KuCoin", "api.kucoin.com"),
    GATE("Gate.io", "api.gateio.ws"),
    MEXC("MEXC", "api.mexc.com"),
    BITGET("Bitget", "api.bitget.com"),
    HTX("HTX", "api.huobi.pro"),
    BITSTAMP("Bitstamp", "www.bitstamp.net"),
    // v2.0: aro live server (endpoint live test kore add kora)
    BITFINEX("Bitfinex", "api-pub.bitfinex.com"),
    GEMINI("Gemini", "api.gemini.com"),
    CRYPTOCOM("Crypto.com", "api.crypto.com"),
    BINGX("BingX", "open-api.bingx.com"),
    WHITEBIT("WhiteBIT", "whitebit.com"),
    DERIBIT("Deribit", "www.deribit.com"),
    // v2.4: aro 2 live server (endpoint live test kore add;
    // CoinEx/Phemex/BitMart test-e fail bole add kora hoyni)
    LBANK("LBank", "api.lbkex.com"),
    XT("XT.com", "sapi.xt.com"),
    // v2.8: aro 3 live server (2026-12-29 live test: BTC/ETH/SOL/
    // XRP/ADA/DOGE 1m candle 200 OK; CoinEx/BitMart connection
    // fail, Phemex 500, AscendEX 403, Bitrue 302 — add kora hoyni)
    POLONIEX("Poloniex", "api.poloniex.com"),
    WOOX("WOO X", "api.woox.io"),
    BLOFIN("BloFin", "openapi.blofin.com"),
    // v3.7: aro 5 live server (2026-12-30 live test: BTC/ETH/SOL/
    // XRP/ADA/DOGE 1m candle 200 OK, sob timeframe check kora;
    // CoinEx/BitMart/ProBit/Tapbit/CoinCatch connection fail,
    // Phemex 500, AscendEX/KCEX 403, Bitrue 302, WEEX 521,
    // Hotcoin API bondho — add kora hoyni, fake server na)
    TOOBIT("Toobit", "api.toobit.com"),
    OURBIT("Ourbit", "api.ourbit.com"),
    BITUNIX("Bitunix", "fapi.bitunix.com"),
    DEEPCOIN("Deepcoin", "api.deepcoin.com"),
    COINSTORE("Coinstore", "api.coinstore.com")
}

data class ServerStatus(
    val server: ExchangeServer,
    val online: Boolean = false,
    val pingMs: Long = -1,
    val lastError: String? = null
)

enum class OverlayDisplayMode(val label: String) {
    BUBBLE("Bubble"), PILL("Pill"), EXPANDED("Mini Card")
}

data class Candle(
    val timestampSec: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double
)

data class TickerQuote(
    val lastPrice: Double,
    val open24h: Double,
    val high24h: Double,
    val low24h: Double,
    val volume24h: Double
)

data class QuantConfig(
    val emaFastPeriod: Int = 9,
    val emaSlowPeriod: Int = 21,
    val rsiPeriod: Int = 14,
    val rsiOverbought: Float = 70f,
    val rsiOversold: Float = 30f
)

data class OverlaySettings(
    val selectedPair: TradingPair = TradingPair.BTC,
    val timeframe: Timeframe = Timeframe.M15,
    val refreshSeconds: Int = 15,
    val displayMode: OverlayDisplayMode = OverlayDisplayMode.BUBBLE,
    val bubbleOpacity: Float = 0.95f,
    val bubbleScale: Float = 1.0f,
    val autoSnapToEdge: Boolean = true,
    val showDeltaOnPill: Boolean = true,
    val showEmaOverlay: Boolean = true,
    val showBollingerOverlay: Boolean = true,
    val signalAlertsEnabled: Boolean = true,
    val selectedServer: ExchangeServer = ExchangeServer.KRAKEN,
    val quantConfig: QuantConfig = QuantConfig(),
    // Floating scan icon kon Quotex pair/expiry scan korbe (Quotex tab-er sathe sync)
    val quotexAsset: QuotexAsset = QuotexAsset.EURUSD,
    val quotexExpiry: QuotexExpiry = QuotexExpiry.M1,
    val quotexIsOtc: Boolean = true,
    val vibrationAlert: Boolean = true,
    val voiceAnnouncement: Boolean = false,
    // v9.2: Robot sorano — auto scan ager moto sobsomoy ON.
    // Kono toggle diye auto scan bondho hobe na; candle
    // close-er 5s age nije scan + signal lock hobe.
    val autoScan: Boolean = true,
    val highSureMode: Boolean = true,
    val highSureThreshold: Int = 62,
    // v7.9 Strong Signal Mode default ON — 'Ekhon nao' shudhu strong-e
    val strongSignalMode: Boolean = true,
    // v8.0 Signal Lock default ON — ek candle-e ek signal lock
    val signalLockEnabled: Boolean = true,
    val lossCooldownEnabled: Boolean = true,
    val dailyTargetLockEnabled: Boolean = true,
    val dailyTargetAmount: Double = 0.0,
    // Pro feature toggle/settings (v1.2)
    val candlestickPatterns: Boolean = true,
    val rsiDivergence: Boolean = true,
    val bollingerSqueezeAlert: Boolean = true,
    val payoutPct: Double = 80.0,
    val minPayoutPct: Double = 80.0,
    val payoutFilterEnabled: Boolean = true,
    val streakGuard: Boolean = true,
    val streakLossLimit: Int = 3,
    // v1.5 feature settings
    val strategyPreset: String = "NORMAL",
    val dailyLossLockEnabled: Boolean = true,
    val dailyLossLimitAmount: Double = 0.0, // 0 = amount limit nai
    val dailyLossLimitCount: Int = 0,       // 0 = count limit nai
    val dailyLockUnlockedDay: Long = 0L,    // admin PIN unlock-er din
    val newsAlertEnabled: Boolean = true,
    val otcWeekendModeEnabled: Boolean = true,
    val telegramEnabled: Boolean = false,
    val telegramChatId: String = "",
    val whatsappAlertEnabled: Boolean = false,
    val appLanguage: String = "BN", // BN = Roman Bangla, EN = English
    val darkTheme: Boolean = true,
    val autoScreenshotJournal: Boolean = false,
    // v1.9: floating card theke user nije server bachai korle pin —
    // scan-er auto cross-check tokhon bachai ultabe na
    val manualServerPin: Boolean = false,
    // v8.9 GOLDX Tools: Money Management / session Profit
    // Lock + Trailing. v9.2 robot sorano bole autoPilotEnabled
    // purano saved value jai hok sobsomoy true (auto scan ON).
    // Auto trade na — scan+alert+journal, Buy/Sell nije.
    val autoPilotEnabled: Boolean = true,
    val copyModeEnabled: Boolean = false,
    val moneyBalance: Double = 100.0,
    val riskPctPerTrade: Double = 1.0,
    val maxTradesPerDay: Int = 10,
    val antiMartingaleEnabled: Boolean = true,
    // v9.0 default safe: trailing/profit lock default OFF —
    // chaile GOLDX card theke ON koro. ON thakleo minimum
    // 4 settled + 2 unit peak chara lock hobe na.
    val profitLockEnabled: Boolean = false,
    val profitGivebackPct: Double = 30.0,
    val trailingStopEnabled: Boolean = false,
    val trailingReversePct: Double = 0.10,
    // Session manual reset-er somoy; er ager aajker entry lock
    // hisabe dhora hobe na. Porer din nijei reset.
    val sessionResetAtMs: Long = 0L,
    // v9.6 Demo Practice: demo-te nao beshi dekhabe,
    // real-er niyom ager motoi kora. Default OFF.
    val demoPracticeMode: Boolean = false,
    // v9.9 Fade/Mean-Reversion optional, default OFF
    val fadeMode: Boolean = false
    // Telegram bot token settings-e nai — Keystore-encrypted alada store-e
)

data class QuantSnapshot(
    val pair: TradingPair,
    val timeframe: Timeframe,
    val price: Double,
    val change24hPct: Double,
    val high24h: Double,
    val low24h: Double,
    val volume24h: Double,
    val candles: List<Candle>,
    val emaFast: Double,
    val emaSlow: Double,
    val emaFastSeries: List<Double>,
    val emaSlowSeries: List<Double>,
    val emaSpreadPct: Double,
    val emaCrossState: String,
    val rsi14: Double,
    val macdLine: Double,
    val macdSignal: Double,
    val macdHistogram: Double,
    val macdHistogramSeries: List<Double>,
    val bollingerPercentB: Double,
    val bbUpperSeries: List<Double>,
    val bbMiddleSeries: List<Double>,
    val bbLowerSeries: List<Double>,
    val atr14: Double,
    val atrPct: Double,
    val score: Int,
    val signal: SignalType,
    val reasons: List<String>,
    val suggestedStopLoss: Double,
    val suggestedTakeProfit1: Double,
    val suggestedTakeProfit2: Double,
    val dataSource: String,
    val updatedAtMs: Long
) {
    val isBullish: Boolean get() = signal.isBullish
    val isBearish: Boolean get() = signal.isBearish
    val formattedDelta: String
        get() = (if (change24hPct >= 0) "+" else "-") +
            String.format(Locale.US, "%.2f%%", abs(change24hPct))
}

data class FeedDiagnostics(
    val activeEndpoint: String = "—",
    val lastLatencyMs: Long = 0,
    val lastSuccessMs: Long = 0,
    val successfulPolls: Int = 0,
    val failedPolls: Int = 0,
    val lastError: String? = null
)

data class SignalAlertEvent(
    val id: String,
    val pair: TradingPair,
    val previousSignal: SignalType,
    val newSignal: SignalType,
    val price: Double,
    val score: Int,
    val reason: String,
    val timestampMs: Long
)

data class FetchBatchResult(
    val snapshots: Map<TradingPair, QuantSnapshot>,
    val endpointUsed: String,
    val latencyMs: Long
)
