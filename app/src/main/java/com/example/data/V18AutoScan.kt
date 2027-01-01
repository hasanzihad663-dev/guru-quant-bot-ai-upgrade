package com.example.data

import kotlin.math.abs

/**
 * v1.8 — SCAN chaple screen-er chart theke pair/timeframe/OTC bujhe
 * bot-er pair + data server auto change, tarpor oi server-er live
 * data + chart scan miliye signal.
 *
 * Honest note: Quotex-er official API nai, tai "Quotex server" bole
 * fake claim hoy na. Card-e dekhabe: Quotex chart scan + asol external
 * live server-er naam (Yahoo Finance / Binance / Kraken ityadi).
 * Quotex OTC price external data theke alada hote pare.
 */
data class ScreenDetection(
    val asset: QuotexAsset?,
    val expiry: QuotexExpiry?,
    val isOtc: Boolean?,
    val priceText: String?
)

object OcrPairParser {

    // Pair alias: OCR text-e jemon vabe ashte pare sob normalize kora.
    // Order joruri: lomba/specific alias age, jeno EURGBP-te EUR/USD
    // vul kore na dhore, XAUUSD-te BTC/USD na dhore.
    private val aliases: List<Pair<QuotexAsset, List<String>>> = listOf(
        QuotexAsset.GOLD to listOf("XAUUSD", "XAU/USD", "XAUUSO", "GOLD", "XAU"),
        QuotexAsset.SILVER to listOf("XAGUSD", "XAG/USD", "XAGUSO", "SILVER", "XAG"),
        QuotexAsset.OIL to listOf("WTIUSD", "USOIL", "WTI", "CRUDEOIL"),
        QuotexAsset.NAS100 to listOf("NAS100", "NASDAQ100", "NASDAQ", "US100"),
        QuotexAsset.US30 to listOf("US30", "DOWJONES", "DJ30"),
        QuotexAsset.SPX500 to listOf("SPX500", "US500", "SP500"),
        QuotexAsset.BTCUSD to listOf("BTCUSD", "BTCUSDT", "BTCUSO", "BITCOIN"),
        QuotexAsset.ETHUSD to listOf("ETHUSD", "ETHUSDT", "ETHUSO", "ETHEREUM"),
        QuotexAsset.SOLUSD to listOf("SOLUSD", "SOLUSDT", "SOLANA"),
        QuotexAsset.XRPUSD to listOf("XRPUSD", "XRPUSDT", "RIPPLE"),
        QuotexAsset.EURUSD to listOf("EURUSD", "EURUSO"),
        QuotexAsset.GBPUSD to listOf("GBPUSD", "GBPUSO"),
        QuotexAsset.USDJPY to listOf("USDJPY", "USDJPO"),
        QuotexAsset.AUDUSD to listOf("AUDUSD", "AUDUSO"),
        QuotexAsset.USDCAD to listOf("USDCAD", "USDCAO"),
        QuotexAsset.USDCHF to listOf("USDCHF", "USDCHO"),
        QuotexAsset.NZDUSD to listOf("NZDUSD", "NZDUSO"),
        QuotexAsset.EURGBP to listOf("EURGBP", "EURGBO"),
        QuotexAsset.AAPL to listOf("AAPL", "APPLE"),
        QuotexAsset.MSFT to listOf("MSFT", "MICROSOFT"),
        QuotexAsset.NVDA to listOf("NVDA", "NVIDIA"),
        QuotexAsset.TSLA to listOf("TSLA", "TESLA")
    )

    /**
     * OCR text normalize: boro hater, space/dash/underscore/pipe bad,
     * slash rekhe deya (XAU/USD alias-er jonno), 0/O vul sohoj na bole
     * pair code-e O->0 bodlano hoy na (vul pair dhorar risk).
     */
    fun normalize(text: String): String =
        text.uppercase()
            .replace("⁄", "/").replace("∕", "/")
            .replace("\\", "/").replace("|", "/")
            .replace(Regex("[\\s\\-_.·•]+"), "")
            .replace("（", "(").replace("）", ")")

    fun detectAsset(text: String): QuotexAsset? {
        val norm = normalize(text)
        if (norm.isBlank()) return null
        // Slash shoho + slash chara duitai check
        val noSlash = norm.replace("/", "")
        for ((asset, names) in aliases) {
            for (name in names) {
                if (norm.contains(name) || noSlash.contains(name.replace("/", ""))) {
                    return asset
                }
            }
        }
        return null
    }

    /** Screen-e "OTC" lekha thakle true, "LIVE" thakle false, na hole null. */
    fun detectOtc(text: String): Boolean? {
        val upper = text.uppercase()
        return when {
            Regex("""\b[O0]TC\b""").containsMatchIn(upper) -> true
            Regex("""\bLIVE\b""").containsMatchIn(upper) -> false
            else -> null
        }
    }

    /**
     * Timeframe/expiry detect: "1m", "M1", "1 min", "5 minute",
     * "30s", "30 sec", "15m" ityadi. Quotex expiry option-e map:
     * 5s->S5, 15s->S15, 30s->S30, 1m->M1, 2m->M2, 3m->M3,
     * 5m->M5, 15m->M15, 30m->M30.
     * Timer field hh:mm (00:03=3m), hh:mm:ss (00:00:30=30s),
     * picker mm:ss (03:00=3m) — minute/second ulta hobe na.
     * Bare countdown (00:17) expiry bole dhora hoy na.
     */
    /** Mot second theke expiry — Timer parse-er jonno. */
    fun expiryForSeconds(totalSec: Int): QuotexExpiry? =
        QuotexExpiry.entries.firstOrNull { it.seconds == totalSec }

    fun detectExpiry(text: String): QuotexExpiry? {
        val upper = text.uppercase()
        // v8.1: Quotex Timer field format hh:mm — "Timer 00:03"
        // mane 3 MINUTE (3 second na). Second hole hh:mm:ss —
        // "Timer 00:00:30" = 30 second. Picker grid-e "03:00"
        // (mm:ss) = 3 minute. Age 00:03 ke 3 second dhore fail
        // kore ager 15m setting dekhaito (Zihad screenshot).
        // Timer label thakle etai priority, onno lekha/ager
        // setting dhora hobe na. Countdown (00:17) Timer label
        // chara expiry bole dhora hoy na.
        // v8.4 (Zihad screenshot 2026-12-31): Gold OTC Timer field
        // "00:02:00" (2 minute), kintu card-e 15m aschilo. Karon OCR
        // text-e "Timer" label ar value pasapasi nao thakte pare —
        // majhe "Investment 100" ityadi onno lekha dhuke jay, ba
        // label-tai OCR-e miss hoy. Tai ekhon:
        // 1) Timer label-er kache (80 char-er modhye) prothom
        //    time value — etai sobcheye boro priority.
        // 2) Label na pele screen-er jekono hh:mm:ss value jeta
        //    hubehu ekta expiry (00:02:00=2m, 00:03:00=3m,
        //    00:05:00=5m, 00:00:30=30s) — countdown 00:03:47
        //    expiry na bole bad pore. Ekadhik thakle sesher ta
        //    (Timer field screen-er niche thake).
        // OCR-e 0 ke O, space shoho "00 : 02 : 00" — duitai cholbe.
        val timeRegex = Regex(
            """(?<![0-9O])([0-9O]{1,2})\s*[:;.]\s*([0-9O]{2})""" +
                """(?:\s*[:;.]\s*([0-9O]{2}))?(?![0-9O])"""
        )
        fun parseTime(m: MatchResult): Int {
            val a = m.groupValues[1].replace('O', '0').toInt()
            val b = m.groupValues[2].replace('O', '0').toInt()
            val c = m.groupValues[3].takeIf { it.isNotEmpty() }
                ?.replace('O', '0')?.toIntOrNull()
            return if (c != null) {
                // hh:mm:ss — 00:02:00 = 2m, 00:00:30 = 30s,
                // 01:00:00 = 1h
                a * 3600 + b * 60 + c
            } else if (a == 0) {
                // hh:mm field — 00:03 = 3m, 00:30 = 30m
                b * 60
            } else if (b == 0 && a <= 45) {
                // Picker mm:ss — 03:00 = 3m, 15:00 = 15m
                a * 60
            } else {
                // hh:mm — 01:00 = 1h
                a * 3600 + b * 60
            }
        }
        val timerLabel = Regex("""T[I1]M?ER\b""").find(upper)
        if (timerLabel != null) {
            val windowEnd = minOf(upper.length, timerLabel.range.last + 81)
            // Picker khola thakle grid-e 01:00/02:00 onek value
            // thake; Timer field hh:mm:ss (00:01:00=1m) age jitbe
            val nearAll = timeRegex.findAll(upper)
                .filter {
                    it.range.first >= timerLabel.range.first &&
                        it.range.first < windowEnd
                }.toList()
            val near = nearAll.firstOrNull {
                it.groupValues[3].isNotEmpty()
            } ?: nearAll.firstOrNull()
            if (near != null) {
                expiryForSeconds(parseTime(near))?.let { return it }
            }
        }
        // Label chara hh:mm:ss expiry value (3 ongsho lagbei —
        // 2 ongsho bare countdown/axis time expiry bole dhora na)
        val bare = timeRegex.findAll(upper)
            .filter { it.groupValues[3].isNotEmpty() }
            .mapNotNull { expiryForSeconds(parseTime(it)) }
            .toList()
        if (bare.isNotEmpty()) return bare.last()
        val patterns: List<Pair<Regex, QuotexExpiry>> = listOf(
            Regex("""\b5\s?(S|SEC|SECONDS?)\b""") to QuotexExpiry.S5,
            Regex("""\b15\s?(S|SEC|SECONDS?)\b""") to QuotexExpiry.S15,
            Regex("""\b30\s?(S|SEC|SECONDS?)\b""") to QuotexExpiry.S30,
            Regex("""\b45\s?(M|MIN|MINUTES?)\b|\bM45\b""") to QuotexExpiry.M45,
            Regex("""\b30\s?(M|MIN|MINUTES?)\b|\bM30\b""") to QuotexExpiry.M30,
            Regex("""\b15\s?(M|MIN|MINUTES?)\b|\bM15\b""") to QuotexExpiry.M15,
            Regex("""\b5\s?(M|MIN|MINUTES?)\b|\bM5\b""") to QuotexExpiry.M5,
            Regex("""\b3\s?(M|MIN|MINUTES?)\b|\bM3\b""") to QuotexExpiry.M3,
            Regex("""\b2\s?(M|MIN|MINUTES?)\b|\bM2\b""") to QuotexExpiry.M2,
            Regex("""\b1\s?(M|MIN|MINUTES?)\b|\bM1\b|\b60\s?(S|SEC|SECONDS?)\b""") to QuotexExpiry.M1,
            Regex("""\b1\s?(H|HR|HOURS?)\b|\bH1\b""") to QuotexExpiry.H1
        )
        // Sobcheye age (screen-e prothom) jeta ashe seta — header-er
        // timeframe sadharonoto age thake.
        var best: Pair<Int, QuotexExpiry>? = null
        for ((regex, expiry) in patterns) {
            val m = regex.find(upper) ?: continue
            if (best == null || m.range.first < best.first) {
                best = m.range.first to expiry
            }
        }
        return best?.second
    }

    fun parse(text: String): ScreenDetection {
        val price = Regex("""\b\d{1,6}[.,]\d{2,5}\b""")
            .findAll(text).map { it.value }.firstOrNull()
        return ScreenDetection(
            asset = detectAsset(text),
            expiry = detectExpiry(text),
            isOtc = detectOtc(text),
            priceText = price
        )
    }
}

/**
 * Asset onujayi best live server bachai.
 * Crypto: online server gula ping onujayi sajano, na thakle default
 * order (Binance/Kraken/OKX/Coinbase age — 1m candle valo pawa jay).
 * Forex/gold/indices: Yahoo Finance public data (server naam card-e).
 */
object ServerAutoSelector {

    val cryptoDefaultOrder: List<ExchangeServer> = listOf(
        ExchangeServer.BINANCE, ExchangeServer.KRAKEN, ExchangeServer.OKX,
        ExchangeServer.COINBASE, ExchangeServer.BYBIT, ExchangeServer.KUCOIN,
        ExchangeServer.GATE, ExchangeServer.MEXC, ExchangeServer.BITGET,
        ExchangeServer.HTX, ExchangeServer.BITSTAMP,
        ExchangeServer.BITFINEX, ExchangeServer.GEMINI,
        ExchangeServer.CRYPTOCOM, ExchangeServer.BINGX,
        ExchangeServer.WHITEBIT, ExchangeServer.DERIBIT,
        ExchangeServer.LBANK, ExchangeServer.XT,
        ExchangeServer.POLONIEX, ExchangeServer.WOOX,
        ExchangeServer.BLOFIN, ExchangeServer.TOOBIT,
        ExchangeServer.OURBIT, ExchangeServer.BITUNIX,
        ExchangeServer.DEEPCOIN, ExchangeServer.COINSTORE
    )

    /** Crypto asset-er jonno candidate server order (best age). */
    fun cryptoCandidates(
        statuses: List<ServerStatus>,
        preferred: ExchangeServer? = null
    ): List<ExchangeServer> {
        val online = statuses.filter { it.online }
            .sortedBy { if (it.pingMs < 0) Long.MAX_VALUE else it.pingMs }
            .map { it.server }
        val ordered = (online + cryptoDefaultOrder).distinct()
        // User-er select kora server online thakle seta age somman,
        // kintu offline hole auto best server-e change hobe.
        return if (preferred != null && preferred in online) {
            listOf(preferred) + ordered.filter { it != preferred }
        } else ordered
    }

    /**
     * Analysis-er dataSource theke chhoto asol source naam:
     * "Server: TwelveData Live (external…)" -> "TwelveData Live".
     */
    fun actualSourceLabel(dataSource: String?): String? =
        dataSource?.trim()
            ?.removePrefix("Server:")?.trim()
            ?.substringBefore(" (")?.trim()
            ?.takeIf { it.isNotBlank() }

    /**
     * Card-e dekhano server naam (honest label). v8.6: scan-e je
     * source asole data diyeche (TwelveData/biquote.io/Yahoo/
     * exchange) sei naam-i dekhabe — age biquote/TwelveData data
     * eleo "Yahoo Finance Live" dekhaito. Scan-er age (actual
     * jana nai) forex/gold-e somvabbo source gula bola hoy,
     * index-e sudhu Yahoo-i ache bole setai.
     */
    fun serverLabelFor(
        asset: QuotexAsset,
        cryptoServer: ExchangeServer?,
        actualDataSource: String? = null
    ): String {
        actualSourceLabel(actualDataSource)?.let { return it }
        return if (asset.cryptoPair != null) {
            (cryptoServer?.label ?: "Auto") + " Live"
        } else if (asset.yahooSymbol != null &&
            V83Strong.biquoteSymbol(asset.yahooSymbol) == null &&
            V83Strong.twelveDataSymbol(asset.yahooSymbol) == null
        ) {
            "Yahoo Finance Live"
        } else {
            "Biquote/Yahoo Live"
        }
    }

    /**
     * Cross-check: koyek server-er sesh price theke median ber kore
     * median-er sobcheye kacher server bachai — ekta server vul/stale
     * price dile seta bad pore.
     */
    fun pickMedianServer(
        prices: List<Pair<ExchangeServer, Double>>
    ): ExchangeServer? {
        val valid = prices.filter { it.second > 0 }
        if (valid.isEmpty()) return null
        if (valid.size == 1) return valid.first().first
        val sorted = valid.map { it.second }.sorted()
        val median = if (sorted.size % 2 == 1) {
            sorted[sorted.size / 2]
        } else {
            (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        }
        return valid.minByOrNull { abs(it.second - median) }?.first
    }

    fun medianPrice(prices: List<Double>): Double? {
        val valid = prices.filter { it > 0 }.sorted()
        if (valid.isEmpty()) return null
        return if (valid.size % 2 == 1) valid[valid.size / 2]
        else (valid[valid.size / 2 - 1] + valid[valid.size / 2]) / 2.0
    }
}

/**
 * Screen detection diye settings auto-switch-er pure hisab —
 * ki bodlabe, card-e ki note dekhabe. Test kora jay.
 */
data class AutoSwitchResult(
    val asset: QuotexAsset,
    val expiry: QuotexExpiry,
    val isOtc: Boolean,
    val changed: Boolean,
    val pairDetected: Boolean,
    val noteBangla: String
)

object AutoSwitch {
    fun apply(
        currentAsset: QuotexAsset,
        currentExpiry: QuotexExpiry,
        currentIsOtc: Boolean,
        detection: ScreenDetection
    ): AutoSwitchResult {
        val asset = detection.asset ?: currentAsset
        val expiry = detection.expiry ?: currentExpiry
        val isOtc = detection.isOtc ?: currentIsOtc
        val changed = asset != currentAsset || expiry != currentExpiry ||
            isOtc != currentIsOtc
        val note = when {
            detection.asset != null && changed ->
                "🔄 Screen theke ${asset.label}" +
                    (if (isOtc) " OTC" else " Live") +
                    " · ${expiry.label} — pair+server auto change"
            detection.asset != null && detection.expiry == null ->
                "✅ Screen pair milche: ${asset.label}" +
                    (if (isOtc) " OTC" else " Live") +
                    " · timeframe pora jayni, ager ${expiry.label}"
            detection.asset != null ->
                "✅ Screen pair milche: ${asset.label}" +
                    (if (isOtc) " OTC" else " Live") + " · ${expiry.label}"
            else ->
                "⚠ Screen-e pair pora jayni — ager ${currentAsset.label} " +
                    "diye scan holo"
        }
        return AutoSwitchResult(
            asset = asset, expiry = expiry, isOtc = isOtc,
            changed = changed, pairDetected = detection.asset != null,
            noteBangla = note
        )
    }
}
