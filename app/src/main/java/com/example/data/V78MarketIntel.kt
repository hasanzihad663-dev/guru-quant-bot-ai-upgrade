package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * v7.8 Market Intel — Zihad-er chaowa 6ta jinish, shob real public
 * API diye (key lage na), 2026-12-30 live test kora:
 *  1. Asol Order Book — OKX books (200 OK), fallback Binance
 *     public-data depth (data-api.binance.vision 200 OK).
 *     Binance main/Bybit build network-e geo-block (451/403),
 *     tai ogula primary na. Bid/ask imbalance score-e chhoto weight.
 *  2. Long/Short Ratio — OKX rubik long-short-account-ratio (200).
 *     Crowded hole contrarian chhoto score.
 *  3. Whale Trade — OKX recent trades (200) theke boro trade.
 *  4. Liquidation — OKX public liquidation-orders (200), asol
 *     filled liquidation. Fake map na; long/short liquidation
 *     share dekhano hoy (contract size pair-e pair-e alada bole
 *     USD dabi kora hoy na).
 *  5. Pair Correlation — BTC/ETH/SOL real 1m candle (OKX) diye
 *     return correlation.
 *  6. Volatility Regime — ATR percentile diye Shanto/Majhari/
 *     Osthir, sabdhan note; hidden gate na, score bodlay na.
 * Forex/gold-e order book/long-short/whale/liquidation nai —
 * honest bola hoy, score 0. Data na pele score 0 + honest note,
 * fake number banano hoy na. Mot adjustment cap ±6.
 * Direction BUY/SELL/CENTER, Sure% cap 65, win guarantee na.
 * Quotex-er official API nai — eta external market data,
 * Quotex OTC price alada hote pare.
 */
data class MarketIntelResult(
    /** Score adjustment -6..6. */
    val adjustment: Int,
    val reasons: List<IndicatorReason>,
    /** Quotex tab card-er line gula. */
    val lines: List<String>
)

object V78MarketIntel {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(2, TimeUnit.SECONDS)
        .readTimeout(3, TimeUnit.SECONDS)
        .build()

    private val cache = mutableMapOf<String, Pair<Long, MarketIntelResult>>()
    private const val CACHE_MS = 30 * 1000L

    // Slow global data (dominance/breadth/news/options) 10 min cache —
    // boro response, prottek scan-e ana lage na.
    private val slowCache = mutableMapOf<String, Pair<Long, Any?>>()
    private const val SLOW_CACHE_MS = 10 * 60 * 1000L

    @Suppress("UNCHECKED_CAST")
    private fun <T> slowCached(key: String, fetch: () -> T?): T? {
        synchronized(slowCache) {
            slowCache[key]?.let { (ts, v) ->
                if (System.currentTimeMillis() - ts < SLOW_CACHE_MS)
                    return v as T?
            }
        }
        val value = fetch()
        synchronized(slowCache) {
            slowCache[key] = System.currentTimeMillis() to value
        }
        return value
    }

    // ---------- Pure scoring (test kora jay, network lage na) ----------

    /** Bid total vs ask total imbalance -1..1. Bid beshi = up chap. */
    fun orderBookImbalance(bidQty: Double, askQty: Double): Double {
        val total = bidQty + askQty
        if (total <= 0.0) return 0.0
        return ((bidQty - askQty) / total).coerceIn(-1.0, 1.0)
    }

    /** Imbalance theke score ±2. Mirror: bid/ask ultale sign ultay. */
    fun orderBookScore(imbalance: Double): Double =
        (imbalance * 2.5).coerceIn(-2.0, 2.0)

    /**
     * Long/Short ratio: 1 = soman. Beshi long crowded hole ulta
     * (niche) chap, beshi short crowded hole upore chap. ±1.5.
     */
    fun longShortScore(ratio: Double?): Double {
        if (ratio == null || ratio <= 0.0) return 0.0
        val longShare = ratio / (1.0 + ratio) // 0.5 = soman
        return ((0.5 - longShare) * 6.0).coerceIn(-1.5, 1.5)
    }

    /** Whale net flow (buy USD - sell USD) theke score ±1.5. */
    fun whaleScore(whaleBuyUsd: Double, whaleSellUsd: Double): Double {
        val total = whaleBuyUsd + whaleSellUsd
        if (total <= 0.0) return 0.0
        return ((whaleBuyUsd - whaleSellUsd) / total * 1.5)
            .coerceIn(-1.5, 1.5)
    }

    /**
     * Liquidation share: short liquidation beshi = short-ra jor kore
     * kinche (up chap/squeeze), long liquidation beshi = long-ra
     * jor kore bechche (down chap). Score ±1.
     */
    fun liquidationScore(longShare: Double?, shortShare: Double?): Double {
        if (longShare == null || shortShare == null) return 0.0
        return ((shortShare - longShare) * 1.2).coerceIn(-1.0, 1.0)
    }

    /** Dui close series-er return correlation -1..1, data kom hole null. */
    fun correlation(closesA: List<Double>, closesB: List<Double>): Double? {
        val n = minOf(closesA.size, closesB.size)
        if (n < 20) return null
        val a = closesA.takeLast(n); val b = closesB.takeLast(n)
        val ra = mutableListOf<Double>(); val rb = mutableListOf<Double>()
        for (i in 1 until n) {
            if (a[i - 1] > 0 && b[i - 1] > 0) {
                ra.add((a[i] - a[i - 1]) / a[i - 1])
                rb.add((b[i] - b[i - 1]) / b[i - 1])
            }
        }
        if (ra.size < 15) return null
        val ma = ra.average(); val mb = rb.average()
        var cov = 0.0; var va = 0.0; var vb = 0.0
        for (i in ra.indices) {
            cov += (ra[i] - ma) * (rb[i] - mb)
            va += (ra[i] - ma) * (ra[i] - ma)
            vb += (rb[i] - mb) * (rb[i] - mb)
        }
        if (va <= 0.0 || vb <= 0.0) return null
        return (cov / sqrt(va * vb)).coerceIn(-1.0, 1.0)
    }

    /**
     * Volatility regime: sesh ATR ager ATR-gular koto percentile-e.
     * Return (label, percentile) — candle kom hole null.
     */
    fun volatilityRegime(candles: List<Candle>): Pair<String, Int>? {
        if (candles.size < 40) return null
        val trs = mutableListOf<Double>()
        for (i in 1 until candles.size) {
            val c = candles[i]; val prevClose = candles[i - 1].close
            val tr = maxOf(
                c.high - c.low,
                abs(c.high - prevClose),
                abs(c.low - prevClose)
            )
            if (prevClose > 0) trs.add(tr / prevClose * 100.0)
        }
        if (trs.size < 30) return null
        val window = 14
        val atrs = mutableListOf<Double>()
        for (i in window - 1 until trs.size) {
            atrs.add(trs.subList(i - window + 1, i + 1).average())
        }
        if (atrs.size < 15) return null
        val latest = atrs.last()
        val pct = (atrs.count { it <= latest }.toDouble() / atrs.size * 100)
            .toInt().coerceIn(0, 100)
        val label = when {
            pct < 33 -> "Shanto"
            pct < 66 -> "Majhari"
            else -> "Osthir"
        }
        return label to pct
    }

    // ---------- Pure parse (regex, org.json lage na) ----------

    /** "bids":[[px,qty],...] section theke qty total. */
    fun parseBookSide(json: String, side: String): Double? {
        val levels = parseBookLevels(json, side)
        return if (levels.isEmpty()) null else levels.sumOf { it.second }
    }

    /** Order book level list (price to qty). */
    fun parseBookLevels(json: String, side: String): List<Pair<Double, Double>> {
        val key = "\"" + side + "\""
        val startIdx = json.indexOf(key)
        if (startIdx < 0) return emptyList()
        val other = if (side == "bids") "\"asks\"" else "\"bids\""
        val otherIdx = json.indexOf(other, startIdx + key.length)
        val section = if (otherIdx > startIdx)
            json.substring(startIdx, otherIdx)
        else json.substring(startIdx)
        return Regex("""\[\s*"([\d.]+)"\s*,\s*"([\d.]+)"""")
            .findAll(section).mapNotNull { m ->
                val px = m.groupValues[1].toDoubleOrNull()
                val qty = m.groupValues[2].toDoubleOrNull()
                if (px != null && qty != null) px to qty else null
            }.toList()
    }

    /** OKX long-short: data [[ts,"1.94"],...] prothom ratio. */
    fun parseLongShortRatio(json: String): Double? =
        Regex("""\[\s*"\d+"\s*,\s*"([\d.]+)"""").find(json)
            ?.groupValues?.get(1)?.toDoubleOrNull()

    data class Trade(val price: Double, val qty: Double, val isBuy: Boolean) {
        val usd: Double get() = price * qty
    }

    /** OKX trades: {"px":"..","sz":"..","side":"buy/sell"}. */
    fun parseOkxTrades(json: String): List<Trade> =
        Regex("""\{[^{}]*\}""").findAll(json).mapNotNull { m ->
            val obj = m.value
            val px = Regex(""""px"\s*:\s*"([\d.]+)"""").find(obj)
                ?.groupValues?.get(1)?.toDoubleOrNull()
            val sz = Regex(""""sz"\s*:\s*"([\d.]+)"""").find(obj)
                ?.groupValues?.get(1)?.toDoubleOrNull()
            val side = Regex(""""side"\s*:\s*"(buy|sell)"""").find(obj)
                ?.groupValues?.get(1)
            if (px != null && sz != null && side != null && px > 0 && sz > 0)
                Trade(px, sz, side == "buy") else null
        }.toList()

    /** Whale = $50k+ trade (recent 100 trade-er moddhe). */
    const val WHALE_USD = 50_000.0

    fun whaleFlow(trades: List<Trade>): Triple<Double, Double, Double> {
        val whales = trades.filter { it.usd >= WHALE_USD }
        val buy = whales.filter { it.isBuy }.sumOf { it.usd }
        val sell = whales.filter { !it.isBuy }.sumOf { it.usd }
        val largest = trades.maxOfOrNull { it.usd } ?: 0.0
        return Triple(buy, sell, largest)
    }

    /**
     * OKX liquidation details theke (longShare, shortShare).
     * posSide long = long position liquidation (jor kore sell),
     * short = short liquidation (jor kore buy). Weight sz*bkPx
     * (share hisab, USD dabi na — contract size alada bole).
     */
    fun parseLiquidationShares(json: String): Pair<Double, Double>? {
        var longW = 0.0; var shortW = 0.0; var count = 0
        Regex("""\{[^{}]*"posSide"[^{}]*\}""").findAll(json).forEach { m ->
            val obj = m.value
            val pos = Regex(""""posSide"\s*:\s*"(long|short)"""").find(obj)
                ?.groupValues?.get(1)
            val sz = Regex(""""sz"\s*:\s*"([\d.]+)"""").find(obj)
                ?.groupValues?.get(1)?.toDoubleOrNull()
            val px = Regex(""""bkPx"\s*:\s*"([\d.]+)"""").find(obj)
                ?.groupValues?.get(1)?.toDoubleOrNull()
            if (pos != null && sz != null && px != null && sz > 0 && px > 0) {
                if (pos == "long") longW += sz * px else shortW += sz * px
                count++
            }
        }
        val total = longW + shortW
        if (count == 0 || total <= 0.0) return null
        return (longW / total) to (shortW / total)
    }

    /** OKX candles [[ts,o,h,l,c,...],...] newest first -> close purano->notun. */
    fun parseOkxCloses(json: String): List<Double> =
        Regex("""\[\s*"\d+"\s*,\s*"[\d.]+"\s*,\s*"[\d.]+"\s*,\s*"[\d.]+"\s*,\s*"([\d.]+)"""")
            .findAll(json).mapNotNull { it.groupValues[1].toDoubleOrNull() }
            .toList().reversed()

    // ---------- Combine (pure, test kora jay) ----------

    fun combine(
        pairLabel: String,
        isCrypto: Boolean,
        bidQty: Double?,
        askQty: Double?,
        bookSource: String,
        longShortRatio: Double?,
        trades: List<Trade>?,
        liquidation: Pair<Double, Double>?,
        correlationLine: String?,
        candles: List<Candle>,
        // v7.8 aro 8ta (Zihad bolche shob jeno hoi)
        takerBuyVol: Double? = null,
        takerSellVol: Double? = null,
        cvdNorm: Double? = null,
        btcDominancePct: Double? = null,
        breadthUpPct: Int? = null,
        breadthCount: Int = 0,
        basisPct: Double? = null,
        putCallRatio: Double? = null,
        putCallAvailable: Boolean = false,
        newsSentiment: Double? = null,
        newsCount: Int = 0,
        // v7.8 aro 10ta (mot notun 24ta)
        maxPainPrice: Double? = null,
        ivRankPct: Int? = null,
        ivLevel: Double? = null,
        stableDominancePct: Double? = null,
        riskOnOff: Double? = null,
        riskDetail: String? = null,
        journalEntries: List<JournalEntry> = emptyList(),
        nowMs: Long = System.currentTimeMillis(),
        // v7.8 aro 30ta (25-54)
        bidLevels: List<Pair<Double, Double>>? = null,
        askLevels: List<Pair<Double, Double>>? = null,
        fundingRate: Double? = null,
        oiChangePct: Double? = null,
        gammaSkew: Pair<Double, Double>? = null,
        socialSentiment: Double? = null,
        socialCount: Int = 0
    ): MarketIntelResult {
        val reasons = mutableListOf<IndicatorReason>()
        val lines = mutableListOf<String>()
        fun bias(score: Double) = when {
            score > 0.4 -> 1; score < -0.4 -> -1; else -> 0
        }
        fun fmt(v: Double) = String.format(Locale.US, "%.2f", v)

        // 1) Order Book
        var obScore = 0.0
        if (!isCrypto) {
            lines.add("📖 Order Book: forex/gold-e order book nai — " +
                "score 0, fake na.")
            reasons.add(IndicatorReason("Order Book", "nai", 0,
                "Forex/gold-e public order book nai — score 0 honest."))
        } else if (bidQty != null && askQty != null) {
            val imb = orderBookImbalance(bidQty, askQty)
            obScore = orderBookScore(imb)
            val bidPct = ((imb + 1) / 2 * 100).toInt()
            lines.add("📖 Order Book ($bookSource): bid $bidPct% / " +
                "ask ${100 - bidPct}% — " +
                if (imb > 0.1) "buy order beshi, up chap."
                else if (imb < -0.1) "sell order beshi, down chap."
                else "dui dik soman.")
            reasons.add(IndicatorReason("Order Book",
                "bid $bidPct%", bias(obScore),
                "Asol order book ($bookSource) bid/ask imbalance " +
                    "theke chhoto score. Order bodle jete pare, " +
                    "sure na."))
        } else {
            lines.add("📖 Order Book: data paoa jayni — score 0, fake na.")
            reasons.add(IndicatorReason("Order Book", "data nai", 0,
                "Order book data paoa jayni — score 0, fake number na."))
        }

        // 2) Long/Short Ratio
        var lsScore = 0.0
        if (!isCrypto) {
            lines.add("⚖️ Long/Short: forex/gold-e nai — score 0.")
            reasons.add(IndicatorReason("Long/Short Ratio", "nai", 0,
                "Forex/gold-e long/short ratio nai — score 0 honest."))
        } else if (longShortRatio != null) {
            lsScore = longShortScore(longShortRatio)
            val longPct = (longShortRatio / (1 + longShortRatio) * 100).toInt()
            lines.add("⚖️ Long/Short (OKX): long $longPct% / " +
                "short ${100 - longPct}% (ratio ${fmt(longShortRatio)}) — " +
                if (longPct >= 60) "long crowded, ulta chap sabdhan."
                else if (longPct <= 40) "short crowded, ulta chap sabdhan."
                else "crowd soman.")
            reasons.add(IndicatorReason("Long/Short Ratio",
                "long $longPct%", bias(lsScore),
                "OKX futures account ratio — ek dik crowded hole " +
                    "ulta ghura-r chap hisabe chhoto contrarian score."))
        } else {
            lines.add("⚖️ Long/Short: data paoa jayni — score 0, fake na.")
            reasons.add(IndicatorReason("Long/Short Ratio", "data nai", 0,
                "Long/short data paoa jayni — score 0, fake na."))
        }

        // 3) Whale Trade
        var whScore = 0.0
        if (!isCrypto) {
            lines.add("🐋 Whale: forex/gold-e whale trade data nai.")
            reasons.add(IndicatorReason("Whale Trade", "nai", 0,
                "Forex/gold-e public whale trade nai — score 0 honest."))
        } else if (!trades.isNullOrEmpty()) {
            val (buyUsd, sellUsd, largest) = whaleFlow(trades)
            whScore = whaleScore(buyUsd, sellUsd)
            lines.add(
                if (buyUsd + sellUsd > 0)
                    "🐋 Whale (OKX recent): buy \$${(buyUsd / 1000).toInt()}k / " +
                        "sell \$${(sellUsd / 1000).toInt()}k — " +
                        if (buyUsd > sellUsd) "boro buy beshi."
                        else if (sellUsd > buyUsd) "boro sell beshi."
                        else "soman."
                else "🐋 Whale: recent trade-e \$50k+ boro trade nai " +
                    "(sorboccho \$${(largest / 1000).toInt()}k) — score 0."
            )
            reasons.add(IndicatorReason("Whale Trade",
                if (buyUsd + sellUsd > 0)
                    "buy \$${(buyUsd / 1000).toInt()}k/sell \$${(sellUsd / 1000).toInt()}k"
                else "boro trade nai",
                bias(whScore),
                "OKX recent trade theke \$50k+ whale flow — chhoto score, " +
                    "ekta boro trade-e dik bodle jete pare."))
        } else {
            lines.add("🐋 Whale: trade data paoa jayni — score 0, fake na.")
            reasons.add(IndicatorReason("Whale Trade", "data nai", 0,
                "Recent trade data paoa jayni — score 0, fake na."))
        }

        // 4) Liquidation (asol filled, fake map na)
        var liqScore = 0.0
        if (!isCrypto) {
            lines.add("💥 Liquidation: forex/gold-e nai — score 0.")
            reasons.add(IndicatorReason("Liquidation", "nai", 0,
                "Forex/gold-e liquidation data nai — score 0 honest."))
        } else if (liquidation != null) {
            val (longShare, shortShare) = liquidation
            liqScore = liquidationScore(longShare, shortShare)
            lines.add("💥 Liquidation (OKX asol filled): long " +
                "${(longShare * 100).toInt()}% / short " +
                "${(shortShare * 100).toInt()}% — " +
                if (shortShare > 0.6) "short squeeze chap, upore tan."
                else if (longShare > 0.6) "long liquidation chap, niche tan."
                else "dui dik soman. (Fake map na, asol data.)")
            reasons.add(IndicatorReason("Liquidation",
                "long ${(longShare * 100).toInt()}%", bias(liqScore),
                "OKX public liquidation-orders asol filled data — " +
                    "share hisab, fake liquidation map banano hoyni."))
        } else {
            lines.add("💥 Liquidation: data paoa jayni — score 0, " +
                "fake map banano hoyni.")
            reasons.add(IndicatorReason("Liquidation", "data nai", 0,
                "Liquidation data paoa jayni — score 0, fake map na."))
        }

        // 5) Pair Correlation (note only, score na)
        lines.add(correlationLine
            ?: "🔗 Correlation: data paoa jayni — fake number na.")
        reasons.add(IndicatorReason("Pair Correlation",
            if (correlationLine != null) "real candle" else "data nai", 0,
            "BTC/ETH/SOL real 1m candle return correlation — " +
                "note hisabe, score bodlay na."))

        // 6) Volatility Regime (note only, hidden gate na)
        val regime = volatilityRegime(candles)
        if (regime != null) {
            val (label, pct) = regime
            lines.add("🌊 Volatility: $label (ATR percentile $pct) — " +
                when (label) {
                    "Osthir" -> "market osthir, signal-e sabdhan, " +
                        "chhoto stake/demo valo."
                    "Shanto" -> "market shanto, move chhoto hote pare."
                    else -> "market majhari."
                })
            reasons.add(IndicatorReason("Volatility Regime",
                "$label $pct", 0,
                "ATR percentile diye regime — sabdhan note, " +
                    "hidden gate na, direction atkay na."))
        } else {
            lines.add("🌊 Volatility: candle kom, hisab hobe na — fake na.")
            reasons.add(IndicatorReason("Volatility Regime", "data kom", 0,
                "Candle kom bole volatility regime hisab hoyni."))
        }


        // 7) Taker Buy/Sell Volume (OKX rubik, sell first column)
        var takerScore = 0.0
        if (!isCrypto) {
            lines.add("⚡ Taker Volume: forex/gold-e nai — score 0.")
            reasons.add(IndicatorReason("Taker Buy/Sell", "nai", 0,
                "Forex/gold-e taker volume nai — score 0 honest."))
        } else if (takerBuyVol != null && takerSellVol != null &&
            takerBuyVol + takerSellVol > 0) {
            val buyPct = (takerBuyVol / (takerBuyVol + takerSellVol) * 100).toInt()
            takerScore = ((buyPct - 50) / 50.0 * 1.5).coerceIn(-1.5, 1.5)
            lines.add("⚡ Taker Volume (OKX 5m): buy $buyPct% / " +
                "sell ${100 - buyPct}% — " +
                if (buyPct > 55) "aggressive buy beshi."
                else if (buyPct < 45) "aggressive sell beshi."
                else "soman.")
            reasons.add(IndicatorReason("Taker Buy/Sell",
                "buy $buyPct%", bias(takerScore),
                "OKX taker-volume real data — market order-e ke " +
                    "aggressive, chhoto score."))
        } else {
            lines.add("⚡ Taker Volume: data paoa jayni — score 0, fake na.")
            reasons.add(IndicatorReason("Taker Buy/Sell", "data nai", 0,
                "Taker volume data paoa jayni — score 0, fake na."))
        }

        // 8) CVD (cumulative volume delta, taker delta 1 ghonta)
        var cvdScore = 0.0
        if (!isCrypto) {
            lines.add("📈 CVD: forex/gold-e nai — score 0.")
            reasons.add(IndicatorReason("CVD", "nai", 0,
                "Forex/gold-e CVD nai — score 0 honest."))
        } else if (cvdNorm != null) {
            cvdScore = (cvdNorm * 1.2).coerceIn(-1.0, 1.0)
            lines.add("📈 CVD (1h taker delta): " +
                String.format(Locale.US, "%+.0f%%", cvdNorm * 100) +
                " — " + if (cvdNorm > 0.1) "buy delta jomche."
                else if (cvdNorm < -0.1) "sell delta jomche."
                else "delta soman.")
            reasons.add(IndicatorReason("CVD",
                String.format(Locale.US, "%+.0f%%", cvdNorm * 100),
                bias(cvdScore),
                "OKX taker buy-sell delta jog kore CVD — chhoto score."))
        } else {
            lines.add("📈 CVD: data paoa jayni — score 0, fake na.")
            reasons.add(IndicatorReason("CVD", "data nai", 0,
                "CVD data paoa jayni — score 0, fake na."))
        }

        // 9) BTC Dominance (note only, pair onujayi ortho alada)
        if (btcDominancePct != null) {
            lines.add("👑 BTC Dominance: " +
                String.format(Locale.US, "%.1f%%", btcDominancePct) +
                " — dominance barle alt durbol, komle alt shokto hoy.")
            reasons.add(IndicatorReason("BTC Dominance",
                String.format(Locale.US, "%.1f%%", btcDominancePct), 0,
                "Public global market data — note hisabe, score na."))
        } else {
            lines.add("👑 BTC Dominance: data paoa jayni — fake na.")
            reasons.add(IndicatorReason("BTC Dominance", "data nai", 0,
                "Dominance data paoa jayni — fake number na."))
        }

        // 10) Market Breadth (top coin koyta up)
        var breadthScore = 0.0
        if (!isCrypto) {
            lines.add("🌐 Market Breadth: crypto market-er hisab, " +
                "ei pair-e score 0.")
            reasons.add(IndicatorReason("Market Breadth", "crypto", 0,
                "Breadth crypto market-er, forex/gold-e score 0."))
        } else if (breadthUpPct != null && breadthCount > 0) {
            breadthScore = ((breadthUpPct - 50) / 50.0)
                .coerceIn(-1.0, 1.0)
            lines.add("🌐 Market Breadth (OKX top $breadthCount coin, 24h): " +
                "$breadthUpPct% upore — " +
                if (breadthUpPct >= 60) "market shokto."
                else if (breadthUpPct <= 40) "market durbol."
                else "market majhari.")
            reasons.add(IndicatorReason("Market Breadth",
                "$breadthUpPct% up", bias(breadthScore),
                "OKX spot ticker top coin 24h up/down — chhoto score."))
        } else {
            lines.add("🌐 Market Breadth: data paoa jayni — score 0, fake na.")
            reasons.add(IndicatorReason("Market Breadth", "data nai", 0,
                "Breadth data paoa jayni — score 0, fake na."))
        }

        // 11) Futures Basis (swap vs spot)
        var basisScore = 0.0
        if (!isCrypto) {
            lines.add("🔀 Futures Basis: forex/gold-e nai — score 0.")
            reasons.add(IndicatorReason("Futures Basis", "nai", 0,
                "Forex/gold-e futures basis nai — score 0 honest."))
        } else if (basisPct != null) {
            // Extreme premium/discount crowded — ulta chap chhoto
            basisScore = (-basisPct / 0.1 * 0.5).coerceIn(-0.5, 0.5)
            lines.add("🔀 Futures Basis (OKX swap-spot): " +
                String.format(Locale.US, "%+.3f%%", basisPct) + " — " +
                if (basisPct > 0.05) "futures premium, long demand beshi."
                else if (basisPct < -0.05) "futures discount, short chap beshi."
                else "spot-futures soman.")
            reasons.add(IndicatorReason("Futures Basis",
                String.format(Locale.US, "%+.3f%%", basisPct),
                bias(basisScore),
                "OKX swap ar spot price difference — extreme hole " +
                    "crowded ulta chap, khub chhoto score."))
        } else {
            lines.add("🔀 Futures Basis: data paoa jayni — score 0, fake na.")
            reasons.add(IndicatorReason("Futures Basis", "data nai", 0,
                "Basis data paoa jayni — score 0, fake na."))
        }

        // 12) Options Put/Call (Deribit, BTC/ETH only)
        var pcScore = 0.0
        if (!putCallAvailable) {
            lines.add("🎯 Options Put/Call: shudhu BTC/ETH-e ache " +
                "(Deribit) — ei pair-e nai, score 0.")
            reasons.add(IndicatorReason("Options Put/Call", "nai", 0,
                "Deribit options shudhu BTC/ETH — onno pair-e honest nai."))
        } else if (putCallRatio != null) {
            pcScore = ((putCallRatio - 1.0) * 0.8).coerceIn(-1.0, 1.0)
            lines.add("🎯 Options Put/Call (Deribit OI): " +
                String.format(Locale.US, "%.2f", putCallRatio) + " — " +
                if (putCallRatio > 1.1) "put beshi, bhoy beshi (contrarian chap)."
                else if (putCallRatio < 0.8) "call beshi, asha beshi (sabdhane)."
                else "soman.")
            reasons.add(IndicatorReason("Options Put/Call",
                String.format(Locale.US, "%.2f", putCallRatio),
                bias(pcScore),
                "Deribit public options open interest put/call — " +
                    "contrarian chhoto score."))
        } else {
            lines.add("🎯 Options Put/Call: data paoa jayni — score 0, fake na.")
            reasons.add(IndicatorReason("Options Put/Call", "data nai", 0,
                "Deribit data paoa jayni — score 0, fake na."))
        }

        // 13) News Sentiment (RSS headline keyword estimate)
        var newsScore = 0.0
        if (!isCrypto) {
            lines.add("📰 News Sentiment: crypto news, ei pair-e score 0.")
            reasons.add(IndicatorReason("News Sentiment", "crypto", 0,
                "Crypto news sentiment forex/gold-e score 0."))
        } else if (newsSentiment != null && newsCount > 0) {
            newsScore = (newsSentiment * 0.5).coerceIn(-0.5, 0.5)
            lines.add("📰 News Sentiment (Cointelegraph $newsCount headline, " +
                "keyword estimate): " +
                if (newsSentiment > 0.15) "positive beshi."
                else if (newsSentiment < -0.15) "negative beshi, sabdhan."
                else "majhari.")
            reasons.add(IndicatorReason("News Sentiment",
                "$newsCount headline", bias(newsScore),
                "RSS headline keyword estimate — sure na, khub chhoto score."))
        } else {
            lines.add("📰 News Sentiment: feed paoa jayni — score 0, " +
                "fake sentiment na.")
            reasons.add(IndicatorReason("News Sentiment", "data nai", 0,
                "News feed paoa jayni — score 0, fake sentiment na."))
        }

        // 14) Altseason Meter (estimate label shoho, note only)
        val altseason = altseasonMeter(btcDominancePct, breadthUpPct)
        if (altseason != null) {
            lines.add("🚀 Altseason Meter (estimate): $altseason/100 — " +
                if (altseason >= 65) "alt season-er dikhe."
                else if (altseason <= 35) "BTC season-er dikhe."
                else "majhamajhi.")
            reasons.add(IndicatorReason("Altseason Meter",
                "$altseason/100", 0,
                "BTC dominance + alt breadth diye estimate — " +
                    "note hisabe, score na, sure na."))
        } else {
            lines.add("🚀 Altseason Meter: data kom, estimate hobe na — fake na.")
            reasons.add(IndicatorReason("Altseason Meter", "data kom", 0,
                "Dominance/breadth data kom bole estimate hoyni."))
        }


        // 15) Volume Profile POC (real candle volume)
        var pocScore = 0.0
        val poc = volumeProfilePoc(candles)
        if (poc != null && candles.isNotEmpty()) {
            val price = candles.last().close
            val distPct = (price - poc) / poc * 100.0
            pocScore = (distPct / 1.0 * 0.5).coerceIn(-0.5, 0.5)
            lines.add("🎯 Volume Profile POC: " +
                String.format(Locale.US, "%.4f", poc) +
                " (price " + String.format(Locale.US, "%+.2f%%", distPct) +
                ") — " + if (distPct > 0.2) "POC-r upore, support niche."
                else if (distPct < -0.2) "POC-r niche, resistance upore."
                else "price POC-r kache, lorai hote pare.")
            reasons.add(IndicatorReason("Volume Profile POC",
                String.format(Locale.US, "%+.2f%%", distPct),
                bias(pocScore),
                "Real candle volume price bucket theke POC — chhoto score."))
        } else {
            lines.add("🎯 Volume Profile POC: volume data nai — score 0, fake na.")
            reasons.add(IndicatorReason("Volume Profile POC", "data nai", 0,
                "Candle volume nai bole POC hisab hoyni — score 0."))
        }

        // 16) Anchored VWAP (sorboccho volume candle theke anchor)
        var avwapScore = 0.0
        val avwap = anchoredVwap(candles)
        if (avwap != null && candles.isNotEmpty()) {
            val price = candles.last().close
            val distPct = (price - avwap) / avwap * 100.0
            avwapScore = (distPct / 1.0 * 0.5).coerceIn(-0.5, 0.5)
            lines.add("⚓ Anchored VWAP: " +
                String.format(Locale.US, "%.4f", avwap) +
                " (price " + String.format(Locale.US, "%+.2f%%", distPct) +
                ") — " + if (distPct > 0) "VWAP-r upore, buyer control."
                else "VWAP-r niche, seller control.")
            reasons.add(IndicatorReason("Anchored VWAP",
                String.format(Locale.US, "%+.2f%%", distPct),
                bias(avwapScore),
                "Boro volume candle theke anchored VWAP — chhoto score."))
        } else {
            lines.add("⚓ Anchored VWAP: volume data nai — score 0, fake na.")
            reasons.add(IndicatorReason("Anchored VWAP", "data nai", 0,
                "Volume nai bole anchored VWAP hoyni — score 0."))
        }

        // 17) Delta Divergence (price vs CVD)
        var deltaDivScore = 0.0
        val priceChg12 = if (candles.size > 13) {
            val ref = candles[candles.size - 13].close
            if (ref > 0) (candles.last().close - ref) / ref * 100.0 else 0.0
        } else 0.0
        if (!isCrypto || cvdNorm == null) {
            lines.add("🔀 Delta Divergence: " +
                if (!isCrypto) "forex/gold-e delta nai — score 0."
                else "delta data paoa jayni — score 0, fake na.")
            reasons.add(IndicatorReason("Delta Divergence", "data nai", 0,
                "Delta data nai bole divergence hisab hoyni."))
        } else {
            val divergence = (priceChg12 > 0.05 && cvdNorm < -0.1) ||
                (priceChg12 < -0.05 && cvdNorm > 0.1)
            deltaDivScore = if (!divergence) 0.0
                else if (priceChg12 > 0) -0.75 else 0.75
            lines.add("🔀 Delta Divergence: price " +
                String.format(Locale.US, "%+.2f%%", priceChg12) +
                ", CVD " + String.format(Locale.US, "%+.0f%%", cvdNorm * 100) +
                " — " + if (divergence)
                    "divergence ache, ulta ghura-r sabdhan."
                else "divergence nai, price-delta ek dike.")
            reasons.add(IndicatorReason("Delta Divergence",
                if (divergence) "ache" else "nai", bias(deltaDivScore),
                "Price move vs taker delta CVD — divergence hole " +
                    "ulta chap chhoto score."))
        }

        // 18) Absorption (boro volume, chhoto body)
        var absorptionScore = 0.0
        val absorption = detectAbsorption(candles)
        if (absorption != null) {
            absorptionScore = absorption * 0.75
            lines.add("🧽 Absorption: boro volume-e price atkeche — " +
                if (absorption > 0) "niche sell absorb hocche, up chap."
                else "upore buy absorb hocche, down chap.")
            reasons.add(IndicatorReason("Absorption",
                if (absorption > 0) "buy absorb" else "sell absorb",
                bias(absorptionScore),
                "Real candle volume/body theke absorption — chhoto score."))
        } else {
            lines.add("🧽 Absorption: ekhon absorption dekha jayni — score 0.")
            reasons.add(IndicatorReason("Absorption", "nai", 0,
                "Boro volume chhoto body candle nai — score 0 honest."))
        }

        // 19) Max Pain (Deribit BTC/ETH)
        var maxPainScore = 0.0
        if (!putCallAvailable) {
            lines.add("🧲 Max Pain: shudhu BTC/ETH-e ache (Deribit) — " +
                "ei pair-e nai, score 0.")
            reasons.add(IndicatorReason("Max Pain", "nai", 0,
                "Deribit options shudhu BTC/ETH — onno pair-e honest nai."))
        } else if (maxPainPrice != null && candles.isNotEmpty()) {
            val price = candles.last().close
            val distPct = (maxPainPrice - price) / price * 100.0
            maxPainScore = (distPct / 5.0 * 0.5).coerceIn(-0.5, 0.5)
            lines.add("🧲 Max Pain (Deribit): " +
                String.format(Locale.US, "%.0f", maxPainPrice) +
                " (price theke " +
                String.format(Locale.US, "%+.1f%%", distPct) +
                ") — expiry-r kache price edike tante pare.")
            reasons.add(IndicatorReason("Max Pain",
                String.format(Locale.US, "%.0f", maxPainPrice),
                bias(maxPainScore),
                "Deribit options OI diye max pain hisab — chhoto score, sure na."))
        } else {
            lines.add("🧲 Max Pain: data paoa jayni — score 0, fake na.")
            reasons.add(IndicatorReason("Max Pain", "data nai", 0,
                "Deribit data paoa jayni — score 0, fake na."))
        }

        // 20) IV Rank (Deribit volatility index)
        if (!putCallAvailable) {
            lines.add("📊 IV Rank: shudhu BTC/ETH-e ache (Deribit) — " +
                "ei pair-e nai.")
            reasons.add(IndicatorReason("IV Rank", "nai", 0,
                "Deribit IV shudhu BTC/ETH — onno pair-e honest nai."))
        } else if (ivRankPct != null) {
            lines.add("📊 IV Rank (Deribit): $ivRankPct/100" +
                (ivLevel?.let { " (IV " +
                    String.format(Locale.US, "%.0f", it) + ")" } ?: "") +
                " — " + if (ivRankPct >= 70) "IV beshi, boro move-er bhoy, sabdhan."
                else if (ivRankPct <= 30) "IV kom, market shanto."
                else "IV majhari.")
            reasons.add(IndicatorReason("IV Rank", "$ivRankPct/100", 0,
                "Deribit volatility index rank — sabdhan note, score na."))
        } else {
            lines.add("📊 IV Rank: data paoa jayni — fake na.")
            reasons.add(IndicatorReason("IV Rank", "data nai", 0,
                "IV data paoa jayni — fake number na."))
        }

        // 21) Stablecoin Dominance (note only)
        if (stableDominancePct != null) {
            lines.add("💵 Stablecoin Dominance (USDT+USDC): " +
                String.format(Locale.US, "%.1f%%", stableDominancePct) +
                " — beshi mane taka side-e boshe ache, komle market-e dhuke.")
            reasons.add(IndicatorReason("Stablecoin Dominance",
                String.format(Locale.US, "%.1f%%", stableDominancePct), 0,
                "Public global data — note hisabe, score na."))
        } else {
            lines.add("💵 Stablecoin Dominance: data paoa jayni — fake na.")
            reasons.add(IndicatorReason("Stablecoin Dominance", "data nai", 0,
                "Stablecoin dominance data paoa jayni — fake na."))
        }

        // 22) Risk On/Off estimate (SPX/gold/DXY real data)
        var riskScore = 0.0
        if (riskOnOff != null) {
            if (isCrypto) riskScore = (riskOnOff * 0.5).coerceIn(-0.5, 0.5)
            lines.add("🌍 Risk On/Off (estimate" +
                (riskDetail?.let { ", $it" } ?: "") + "): " +
                if (riskOnOff > 0.2) "Risk ON — share market shokto."
                else if (riskOnOff < -0.2) "Risk OFF — bhoy beshi, sabdhan."
                else "majhari.")
            reasons.add(IndicatorReason("Risk On/Off",
                if (riskOnOff > 0.2) "ON" else if (riskOnOff < -0.2) "OFF"
                else "majhari", bias(riskScore),
                "SPX/gold/DXY real price move mile estimate — chhoto score."))
        } else {
            lines.add("🌍 Risk On/Off: data paoa jayni — score 0, fake na.")
            reasons.add(IndicatorReason("Risk On/Off", "data nai", 0,
                "Risk data paoa jayni — score 0, fake na."))
        }

        // 23) Seasonality (journal din/ghonta, Dubai time)
        var seasonScore = 0.0
        val season = seasonality(journalEntries, nowMs)
        if (season != null) {
            val (winPct, sample) = season
            seasonScore = ((winPct - 50) / 50.0 * 0.5).coerceIn(-0.5, 0.5)
            lines.add("🗓️ Seasonality (journal, ajker din+ghonta): " +
                "win $winPct% ($sample trade) — " +
                if (winPct >= 60) "ei somoy valo geche age."
                else if (winPct <= 40) "ei somoy kharap geche age, sabdhan."
                else "majhari.")
            reasons.add(IndicatorReason("Seasonality",
                "win $winPct%", bias(seasonScore),
                "Nijer journal din/ghonta hisab — chhoto score, future guarantee na."))
        } else {
            lines.add("🗓️ Seasonality: journal data kom " +
                "(ei din/ghontay 5+ trade lagbe) — score 0, fake na.")
            reasons.add(IndicatorReason("Seasonality", "data kom", 0,
                "Journal sample kom bole seasonality score 0."))
        }

        // 24) Auto Weight Tuning (journal theke intel weight scale)
        val weightFactor = autoWeightFactor(journalEntries)
        val decided = journalEntries.count {
            it.result == "WIN" || it.result == "LOSS" }
        lines.add("🎛️ Auto Weight Tuning: factor " +
            String.format(Locale.US, "%.2f", weightFactor) +
            " (journal $decided trade) — " +
            if (decided < 10) "data kom, weight bodlano hoyni."
            else "journal result diye intel weight sajano, cap ±6.")
        reasons.add(IndicatorReason("Auto Weight Tuning",
            String.format(Locale.US, "x%.2f", weightFactor), 0,
            "Journal win rate diye market intel weight scale — " +
                "direction banay na, cap ±6, fake na."))

        // 25-54 aro 30ta check (V78Extra)
        val extra = V78Extra.combineExtra(
            candles = candles, isCrypto = isCrypto, trades = trades,
            bidLevels = bidLevels, askLevels = askLevels,
            fundingRate = fundingRate, oiChangePct = oiChangePct,
            basisPct = basisPct, cvdNorm = cvdNorm,
            gammaSkew = gammaSkew, optionsAvailable = putCallAvailable,
            socialSentiment = socialSentiment, socialCount = socialCount
        )
        lines.addAll(extra.lines)
        reasons.addAll(extra.reasons)

        val total = ((obScore + lsScore + whScore + liqScore +
            takerScore + cvdScore + breadthScore + basisScore +
            pcScore + newsScore + pocScore + avwapScore +
            deltaDivScore + absorptionScore + maxPainScore +
            riskScore + seasonScore + extra.adjustment) * weightFactor)
            .coerceIn(-6.0, 6.0)
        return MarketIntelResult(
            adjustment = total.toInt().coerceIn(-6, 6),
            reasons = reasons,
            lines = lines
        )
    }


    /** Altseason estimate 0..100: alt breadth + kom dominance. */
    fun altseasonMeter(dominancePct: Double?, breadthUpPct: Int?): Int? {
        if (dominancePct == null && breadthUpPct == null) return null
        val breadthPart = (breadthUpPct ?: 50).toDouble()
        val domPart = if (dominancePct != null)
            ((65.0 - dominancePct) / 25.0 * 100).coerceIn(0.0, 100.0)
        else 50.0
        return (breadthPart * 0.6 + domPart * 0.4).toInt().coerceIn(0, 100)
    }

    /** OKX taker-volume rows [ts, sellVol, buyVol] newest first. */
    fun parseTakerRows(json: String): List<Pair<Double, Double>> =
        Regex("""\[\s*"\d+"\s*,\s*"([\d.]+)"\s*,\s*"([\d.]+)"""")
            .findAll(json).mapNotNull { m ->
                val sell = m.groupValues[1].toDoubleOrNull()
                val buy = m.groupValues[2].toDoubleOrNull()
                if (sell != null && buy != null) sell to buy else null
            }.toList()

    /** CoinGecko market_cap_percentage btc / Coinpaprika dominance. */
    fun parseBtcDominance(json: String): Double? =
        Regex(""""bitcoin_dominance_percentage"\s*:\s*([\d.]+)""")
            .find(json)?.groupValues?.get(1)?.toDoubleOrNull()
            ?: Regex(""""market_cap_percentage"\s*:\s*\{[^}]*"btc"\s*:\s*([\d.]+)""")
                .find(json)?.groupValues?.get(1)?.toDoubleOrNull()

    /** OKX spot tickers theke top coin 24h up % (last vs open24h). */
    fun parseBreadth(json: String): Pair<Int, Int>? {
        val top = setOf("BTC", "ETH", "SOL", "XRP", "ADA", "DOGE",
            "BNB", "LTC", "LINK", "DOT", "AVAX", "TRX")
        var up = 0; var count = 0
        Regex("""\{[^{}]*"instId"\s*:\s*"([A-Z]+)-USDT"[^{}]*\}""")
            .findAll(json).forEach { m ->
                if (m.groupValues[1] !in top) return@forEach
                val obj = m.value
                val last = Regex(""""last"\s*:\s*"([\d.]+)"""")
                    .find(obj)?.groupValues?.get(1)?.toDoubleOrNull()
                val open = Regex(""""open24h"\s*:\s*"([\d.]+)"""")
                    .find(obj)?.groupValues?.get(1)?.toDoubleOrNull()
                if (last != null && open != null && open > 0) {
                    count++; if (last >= open) up++
                }
            }
        if (count < 5) return null
        return (up * 100 / count) to count
    }

    /** OKX ticker last price. */
    fun parseTickerLast(json: String): Double? =
        Regex(""""last"\s*:\s*"([\d.]+)"""").find(json)
            ?.groupValues?.get(1)?.toDoubleOrNull()

    /** Deribit options OI put/call ratio (instrument_name -P/-C). */
    fun parsePutCallRatio(json: String): Double? {
        var putOi = 0.0; var callOi = 0.0
        Regex("""\{[^{}]*"instrument_name"\s*:\s*"[^"]*-([PC])"[^{}]*\}""")
            .findAll(json).forEach { m ->
                val oi = Regex(""""open_interest"\s*:\s*([\d.]+)""")
                    .find(m.value)?.groupValues?.get(1)?.toDoubleOrNull()
                    ?: return@forEach
                if (m.groupValues[1] == "P") putOi += oi else callOi += oi
            }
        if (callOi <= 0.0) return null
        return putOi / callOi
    }

    private val POS_WORDS = listOf("surge", "rally", "soar", "gain",
        "bullish", "record high", "approval", "approve", "adoption",
        "breakout", "jump", "rise", "rises", "growth", "win", "launch")
    private val NEG_WORDS = listOf("crash", "plunge", "drop", "fall",
        "bearish", "hack", "ban", "lawsuit", "fraud", "collapse",
        "sell-off", "selloff", "decline", "warning", "scam", "loss")

    /** RSS title keyword sentiment -1..1 + headline count. Estimate. */
    fun parseNewsSentiment(xml: String): Pair<Double, Int>? {
        val titles = Regex("""<title>(?:<!\[CDATA\[)?(.*?)(?:\]\]>)?</title>""",
            RegexOption.DOT_MATCHES_ALL).findAll(xml)
            .map { it.groupValues[1].lowercase() }.toList()
            .drop(1) // prothomta channel title
        if (titles.size < 5) return null
        var pos = 0; var neg = 0
        titles.forEach { t ->
            if (POS_WORDS.any { t.contains(it) }) pos++
            if (NEG_WORDS.any { t.contains(it) }) neg++
        }
        val total = pos + neg
        if (total == 0) return 0.0 to titles.size
        return ((pos - neg).toDouble() / total) to titles.size
    }


    /** Volume Profile POC: price bucket-e sorboccho volume-er dam. */
    fun volumeProfilePoc(candles: List<Candle>): Double? {
        val withVol = candles.filter { it.volume > 0 }
        if (withVol.size < 20) return null
        val minP = withVol.minOf { it.low }
        val maxP = withVol.maxOf { it.high }
        if (maxP <= minP) return null
        val buckets = DoubleArray(24)
        withVol.forEach { c ->
            val typical = (c.high + c.low + c.close) / 3.0
            val idx = ((typical - minP) / (maxP - minP) * 23)
                .toInt().coerceIn(0, 23)
            buckets[idx] += c.volume
        }
        val best = buckets.indices.maxByOrNull { buckets[it] } ?: return null
        return minP + (best + 0.5) / 24.0 * (maxP - minP)
    }

    /** Anchored VWAP: sorboccho volume candle theke shesh porjonto. */
    fun anchoredVwap(candles: List<Candle>): Double? {
        val withVol = candles.withIndex().filter { it.value.volume > 0 }
        if (withVol.size < 20) return null
        val anchor = withVol.maxByOrNull { it.value.volume }?.index ?: 0
        var pv = 0.0; var vol = 0.0
        for (i in anchor until candles.size) {
            val c = candles[i]
            if (c.volume <= 0) continue
            pv += (c.high + c.low + c.close) / 3.0 * c.volume
            vol += c.volume
        }
        return if (vol > 0) pv / vol else null
    }

    /**
     * Absorption: sesh 5 candle-e volume gar-er 1.8x+, body range-er
     * 30%-er kom. Close range-er uporer dike hole sell absorb (+1),
     * nicher dike hole buy absorb (-1). Na thakle null.
     */
    fun detectAbsorption(candles: List<Candle>): Int? {
        if (candles.size < 25) return null
        val avgVol = candles.takeLast(25).map { it.volume }
            .filter { it > 0 }.average()
        if (avgVol.isNaN() || avgVol <= 0) return null
        for (c in candles.takeLast(5).reversed()) {
            val range = c.high - c.low
            if (range <= 0 || c.volume < avgVol * 1.8) continue
            val body = kotlin.math.abs(c.close - c.open)
            if (body / range > 0.3) continue
            val closePos = (c.close - c.low) / range
            return if (closePos >= 0.5) 1 else -1
        }
        return null
    }

    /** Deribit options theke max pain strike. */
    fun parseMaxPain(json: String): Double? {
        val calls = mutableMapOf<Double, Double>()
        val puts = mutableMapOf<Double, Double>()
        Regex("""\{[^{}]*"instrument_name"\s*:\s*"[A-Z]+-[^-]+-([\d.]+)-([PC])"[^{}]*\}""")
            .findAll(json).forEach { m ->
                val strike = m.groupValues[1].toDoubleOrNull()
                    ?: return@forEach
                val oi = Regex(""""open_interest"\s*:\s*([\d.]+)""")
                    .find(m.value)?.groupValues?.get(1)?.toDoubleOrNull()
                    ?: return@forEach
                if (m.groupValues[2] == "C")
                    calls[strike] = (calls[strike] ?: 0.0) + oi
                else puts[strike] = (puts[strike] ?: 0.0) + oi
            }
        val strikes = (calls.keys + puts.keys).sorted()
        if (strikes.size < 3) return null
        var bestStrike: Double? = null; var bestPain = Double.MAX_VALUE
        strikes.forEach { s ->
            var pain = 0.0
            calls.forEach { (k, oi) -> if (s > k) pain += (s - k) * oi }
            puts.forEach { (k, oi) -> if (s < k) pain += (k - s) * oi }
            if (pain < bestPain) { bestPain = pain; bestStrike = s }
        }
        return bestStrike
    }

    /** Deribit volatility index data [[ts,o,h,l,c],...] rank+level. */
    fun parseIvRank(json: String): Pair<Int, Double>? {
        val closes = Regex("""\[\s*\d+\s*,\s*[\d.]+\s*,\s*[\d.]+\s*,\s*[\d.]+\s*,\s*([\d.]+)\s*\]""")
            .findAll(json).mapNotNull { it.groupValues[1].toDoubleOrNull() }
            .toList()
        if (closes.size < 10) return null
        val latest = closes.last()
        val rank = (closes.count { it <= latest }.toDouble() /
            closes.size * 100).toInt().coerceIn(0, 100)
        return rank to latest
    }

    /** CoinGecko stablecoin dominance USDT+USDC %. */
    fun parseStableDominance(json: String): Double? {
        val section = Regex(""""market_cap_percentage"\s*:\s*\{([^}]*)\}""")
            .find(json)?.groupValues?.get(1) ?: return null
        fun pct(sym: String) = Regex(""""$sym"\s*:\s*([\d.]+)""")
            .find(section)?.groupValues?.get(1)?.toDoubleOrNull()
        val usdt = pct("usdt"); val usdc = pct("usdc")
        if (usdt == null && usdc == null) return null
        return (usdt ?: 0.0) + (usdc ?: 0.0)
    }

    /** Yahoo chart meta theke din-er % change. */
    fun parseYahooChangePct(json: String): Double? {
        val price = Regex(""""regularMarketPrice"\s*:\s*([\d.]+)""")
            .find(json)?.groupValues?.get(1)?.toDoubleOrNull()
        val prev = Regex(""""chartPreviousClose"\s*:\s*([\d.]+)""")
            .find(json)?.groupValues?.get(1)?.toDoubleOrNull()
            ?: Regex(""""previousClose"\s*:\s*([\d.]+)""")
                .find(json)?.groupValues?.get(1)?.toDoubleOrNull()
        if (price == null || prev == null || prev <= 0) return null
        return (price - prev) / prev * 100.0
    }

    /** Journal seasonality: ajker Dubai din+ghonta block win%. */
    fun seasonality(
        entries: List<JournalEntry>, nowMs: Long
    ): Pair<Int, Int>? {
        val tz = java.util.TimeZone.getTimeZone("Asia/Dubai")
        fun dayHour(ts: Long): Pair<Int, Int> {
            val cal = java.util.Calendar.getInstance(tz)
            cal.timeInMillis = ts
            return cal.get(java.util.Calendar.DAY_OF_WEEK) to
                (cal.get(java.util.Calendar.HOUR_OF_DAY) / 4)
        }
        val today = dayHour(nowMs)
        val same = entries.filter {
            (it.result == "WIN" || it.result == "LOSS") &&
                dayHour(it.timestampMs) == today
        }
        if (same.size < 5) return null
        val wins = same.count { it.result == "WIN" }
        return (wins * 100 / same.size) to same.size
    }

    /**
     * Auto weight: journal win rate valo hole intel weight ektu
     * bare (max 1.3), kharap hole kome (min 0.6). Data kom hole 1.0.
     * Direction banay na, sudhu intel adjustment scale kore.
     */
    fun autoWeightFactor(entries: List<JournalEntry>): Double {
        val decided = entries.filter {
            it.result == "WIN" || it.result == "LOSS" }
        if (decided.size < 10) return 1.0
        val winRate = decided.count { it.result == "WIN" }
            .toDouble() / decided.size
        return (0.6 + winRate * 0.8).coerceIn(0.6, 1.3)
    }

    // ---------- Fetch (cache + chhoto timeout, fail hole honest) ----------

    private fun get(url: String): String? = try {
        client.newCall(
            Request.Builder().url(url)
                .header("User-Agent", "GURUQuantBot/7.8")
                .build()
        ).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
        }
    } catch (_: Exception) {
        null
    }

    /**
     * Crypto hole 6tai real fetch parallel; forex/gold hole
     * volatility + honest nai note. candles = current pair candle.
     */
    suspend fun fetch(
        pair: TradingPair?,
        pairLabel: String,
        candles: List<Candle>,
        journalEntries: List<JournalEntry> = emptyList()
    ): MarketIntelResult {
        if (pair == null) {
            // Forex/gold: volatility/POC/AVWAP/absorption/seasonality/
            // auto-weight candle+journal theke; baki honest nai.
            // Dominance/stable/risk market-wide note network diye ana
            // hoy na ei pair-e — score 0, fake na.
            return combine(pairLabel, false, null, null, "",
                null, null, null,
                "🔗 Correlation: crypto pair-e BTC/ETH/SOL correlation " +
                    "dekhabe; ei pair-e DXY correlation age thekei ache.",
                candles, journalEntries = journalEntries)
        }
        val base = pair.base
        synchronized(cache) {
            cache[base]?.let { (ts, result) ->
                if (System.currentTimeMillis() - ts < CACHE_MS) return result
            }
        }
        val result = coroutineScope {
            val bookD = async(Dispatchers.IO) {
                val okx = get(
                    "https://www.okx.com/api/v5/market/books" +
                        "?instId=$base-USDT&sz=25"
                )
                val bid = okx?.let { parseBookSide(it, "bids") }
                val ask = okx?.let { parseBookSide(it, "asks") }
                if (bid != null && ask != null) {
                    Triple(bid, ask, "OKX") to
                        (okx?.let { parseBookLevels(it, "bids") } to
                            okx?.let { parseBookLevels(it, "asks") })
                } else {
                    val bin = get(
                        "https://data-api.binance.vision/api/v3/depth" +
                            "?symbol=${base}USDT&limit=25"
                    )
                    Triple(
                        bin?.let { parseBookSide(it, "bids") },
                        bin?.let { parseBookSide(it, "asks") },
                        "Binance public-data"
                    ) to (bin?.let { parseBookLevels(it, "bids") } to
                        bin?.let { parseBookLevels(it, "asks") })
                }
            }
            val lsD = async(Dispatchers.IO) {
                get(
                    "https://www.okx.com/api/v5/rubik/stat/contracts/" +
                        "long-short-account-ratio?ccy=$base&period=5m"
                )?.let { parseLongShortRatio(it) }
            }
            val tradesD = async(Dispatchers.IO) {
                get(
                    "https://www.okx.com/api/v5/market/trades" +
                        "?instId=$base-USDT&limit=100"
                )?.let { parseOkxTrades(it) }
            }
            val liqD = async(Dispatchers.IO) {
                get(
                    "https://www.okx.com/api/v5/public/liquidation-orders" +
                        "?instType=SWAP&uly=$base-USDT&state=filled&limit=100"
                )?.let { parseLiquidationShares(it) }
            }
            val corrD = async(Dispatchers.IO) {
                fun closes(sym: String) = get(
                    "https://www.okx.com/api/v5/market/candles" +
                        "?instId=$sym-USDT&bar=1m&limit=60"
                )?.let { parseOkxCloses(it) } ?: emptyList()
                val btc = closes("BTC"); val eth = closes("ETH")
                val sol = closes("SOL")
                fun line(a: String, b: String,
                         ca: List<Double>, cb: List<Double>): String? {
                    val c = correlation(ca, cb) ?: return null
                    return "$a-$b ${String.format(Locale.US, "%.2f", c)}"
                }
                val parts = listOfNotNull(
                    line("BTC", "ETH", btc, eth),
                    line("BTC", "SOL", btc, sol),
                    line("ETH", "SOL", eth, sol)
                )
                if (parts.isEmpty()) null
                else "🔗 Correlation (1m real candle): " +
                    parts.joinToString(" · ") +
                    " — 1-er kache mane eksathe nore."
            }
            val takerD = async(Dispatchers.IO) {
                get(
                    "https://www.okx.com/api/v5/rubik/stat/taker-volume" +
                        "?ccy=$base&instType=SPOT&period=5m"
                )?.let { parseTakerRows(it) }
            }
            val domD = async(Dispatchers.IO) {
                slowCached("dominance") {
                    val gecko = get("https://api.coingecko.com/api/v3/global")
                    val dom = gecko?.let { parseBtcDominance(it) }
                        ?: get("https://api.coinpaprika.com/v1/global")
                            ?.let { parseBtcDominance(it) }
                    dom to gecko?.let { parseStableDominance(it) }
                }
            }
            val breadthD = async(Dispatchers.IO) {
                slowCached("breadth") {
                    get("https://www.okx.com/api/v5/market/tickers" +
                        "?instType=SPOT")?.let { parseBreadth(it) }
                }
            }
            val basisD = async(Dispatchers.IO) {
                val spot = get(
                    "https://www.okx.com/api/v5/market/ticker" +
                        "?instId=$base-USDT"
                )?.let { parseTickerLast(it) }
                val swap = get(
                    "https://www.okx.com/api/v5/market/ticker" +
                        "?instId=$base-USDT-SWAP"
                )?.let { parseTickerLast(it) }
                if (spot != null && swap != null && spot > 0)
                    (swap - spot) / spot * 100.0 else null
            }
            val pcD = async(Dispatchers.IO) {
                if (base != "BTC" && base != "ETH") null
                else slowCached("options-$base") {
                    val json = get(
                        "https://www.deribit.com/api/v2/public/" +
                            "get_book_summary_by_currency" +
                            "?currency=$base&kind=option"
                    )
                    json?.let {
                        Triple(parsePutCallRatio(it), parseMaxPain(it),
                            V78Extra.parseGammaSkew(
                                it, candles.lastOrNull()?.close ?: 0.0))
                    }
                }
            }
            val ivD = async(Dispatchers.IO) {
                if (base != "BTC" && base != "ETH") null
                else slowCached("iv-$base") {
                    val end = System.currentTimeMillis()
                    val start = end - 180L * 24 * 3600 * 1000
                    get(
                        "https://www.deribit.com/api/v2/public/" +
                            "get_volatility_index_data?currency=$base" +
                            "&start_timestamp=$start&end_timestamp=$end" +
                            "&resolution=86400"
                    )?.let { parseIvRank(it) }
                }
            }
            val riskD = async(Dispatchers.IO) {
                slowCached("risk") {
                    fun chg(sym: String) = get(
                        "https://query1.finance.yahoo.com/v8/finance/" +
                            "chart/$sym?range=5d&interval=1d"
                    )?.let { parseYahooChangePct(it) }
                    val spx = chg("%5EGSPC")
                    val gold = chg("GC%3DF")
                    val dxy = chg("DX-Y.NYB")
                    val parts = mutableListOf<Double>()
                    spx?.let { parts.add((it / 1.0).coerceIn(-1.0, 1.0)) }
                    gold?.let { parts.add((-it / 1.0).coerceIn(-1.0, 1.0)) }
                    dxy?.let { parts.add((-it / 0.5).coerceIn(-1.0, 1.0)) }
                    if (parts.size < 2) null
                    else {
                        val detail = listOfNotNull(
                            spx?.let { "SPX " + String.format(
                                Locale.US, "%+.1f%%", it) },
                            gold?.let { "Gold " + String.format(
                                Locale.US, "%+.1f%%", it) },
                            dxy?.let { "DXY " + String.format(
                                Locale.US, "%+.1f%%", it) }
                        ).joinToString(" ")
                        parts.average() to detail
                    }
                }
            }
            val newsD = async(Dispatchers.IO) {
                slowCached("news") {
                    get("https://cointelegraph.com/rss")
                        ?.let { parseNewsSentiment(it) }
                }
            }
            val fundingD = async(Dispatchers.IO) {
                get(
                    "https://www.okx.com/api/v5/public/funding-rate" +
                        "?instId=$base-USDT-SWAP"
                )?.let { V78Extra.parseFunding(it) }
            }
            val oiD = async(Dispatchers.IO) {
                get(
                    "https://www.okx.com/api/v5/rubik/stat/contracts/" +
                        "open-interest-history?instId=$base-USDT-SWAP&period=5m"
                )?.let { V78Extra.parseOiChange(it) }
            }
            val socialD = async(Dispatchers.IO) {
                slowCached("social") {
                    get(
                        "https://hn.algolia.com/api/v1/search_by_date" +
                            "?query=bitcoin&tags=story&hitsPerPage=30"
                    )?.let { V78Extra.parseSocialSentiment(it) }
                }
            }
            val (bookTriple, bookLevels) = bookD.await()
            val (bid, ask, source) = bookTriple
            val takerRows = takerD.await()
            val takerBuy = takerRows?.take(3)?.sumOf { it.second }
            val takerSell = takerRows?.take(3)?.sumOf { it.first }
            val cvdNorm = takerRows?.take(12)?.let { rows ->
                val buy = rows.sumOf { it.second }
                val sell = rows.sumOf { it.first }
                if (buy + sell > 0) (buy - sell) / (buy + sell) else null
            }
            val breadth = breadthD.await()
            val news = newsD.await()
            combine(
                pairLabel = pairLabel,
                isCrypto = true,
                bidQty = bid, askQty = ask, bookSource = source,
                longShortRatio = lsD.await(),
                trades = tradesD.await(),
                liquidation = liqD.await(),
                correlationLine = corrD.await(),
                candles = candles,
                takerBuyVol = takerBuy,
                takerSellVol = takerSell,
                cvdNorm = cvdNorm,
                btcDominancePct = domD.await()?.first,
                breadthUpPct = breadth?.first,
                breadthCount = breadth?.second ?: 0,
                basisPct = basisD.await(),
                putCallRatio = pcD.await()?.first,
                putCallAvailable = base == "BTC" || base == "ETH",
                newsSentiment = news?.first,
                newsCount = news?.second ?: 0,
                maxPainPrice = pcD.await()?.second,
                ivRankPct = ivD.await()?.first,
                ivLevel = ivD.await()?.second,
                stableDominancePct = domD.await()?.second,
                riskOnOff = riskD.await()?.first,
                riskDetail = riskD.await()?.second,
                journalEntries = journalEntries,
                bidLevels = bookLevels.first,
                askLevels = bookLevels.second,
                fundingRate = fundingD.await(),
                oiChangePct = oiD.await(),
                gammaSkew = pcD.await()?.third,
                socialSentiment = socialD.await()?.first,
                socialCount = socialD.await()?.second ?: 0
            )
        }
        synchronized(cache) {
            cache[base] = System.currentTimeMillis() to result
        }
        return result
    }
}
