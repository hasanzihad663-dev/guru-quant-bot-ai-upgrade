package com.example.data

import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * v7.8 aro 30ta analysis check (25-54, mot notun 54ta).
 * Real candle / public data diye; data na pele score 0 + honest
 * note, fake na. ETF Flow ar Exchange Netflow public free source
 * kaj kore na (Farside 403, onno jaygay API key lage) — honest
 * nai bola hoy, fake number na. Social Sentiment HackerNews
 * public title keyword estimate (label shoho). Gamma/Skew
 * Deribit public options (BTC/ETH only). Weight khub chhoto,
 * mot intel cap ±6 ager motoi — direction atke na.
 * Sure% cap 65, win guarantee na.
 */
object V78Extra {

    data class ExtraResult(
        val adjustment: Double,
        val reasons: List<IndicatorReason>,
        val lines: List<String>
    )

    private fun bias(score: Double) = when {
        score > 0.3 -> 1; score < -0.3 -> -1; else -> 0
    }
    private fun fmt(v: Double, d: Int = 2) =
        String.format(Locale.US, "%.${d}f", v)
    private fun pct(v: Double) = String.format(Locale.US, "%+.2f%%", v)

    // ---------- Pure candle helpers ----------

    fun rangePosition(candles: List<Candle>, lookback: Int = 50): Double? {
        if (candles.size < 20) return null
        val w = candles.takeLast(lookback)
        val hi = w.maxOf { it.high }; val lo = w.minOf { it.low }
        if (hi <= lo) return null
        return ((candles.last().close - lo) / (hi - lo)).coerceIn(0.0, 1.0)
    }

    fun ema(values: List<Double>, period: Int): Double? {
        if (values.size < period) return null
        val k = 2.0 / (period + 1)
        var e = values.take(period).average()
        for (i in period until values.size) e = values[i] * k + e * (1 - k)
        return e
    }

    /** Stop hunt: sesh candle ager high/low wick diye par hoye fireche. */
    fun stopHunt(candles: List<Candle>): Int? {
        if (candles.size < 25) return null
        val prev = candles.dropLast(1).takeLast(20)
        val last = candles.last()
        val prevHi = prev.maxOf { it.high }
        val prevLo = prev.minOf { it.low }
        if (last.high > prevHi && last.close < prevHi) return -1
        if (last.low < prevLo && last.close > prevLo) return 1
        return null
    }

    /** Gap: sesh 20 candle-e boro gap, fill hoiche kina. */
    fun gapFill(candles: List<Candle>): Pair<Double, Boolean>? {
        if (candles.size < 22) return null
        var bestGap = 0.0; var gapIdx = -1; var gapUp = true
        for (i in candles.size - 20 until candles.size) {
            if (i <= 0) continue
            val prevClose = candles[i - 1].close
            if (prevClose <= 0) continue
            val gap = (candles[i].open - prevClose) / prevClose * 100
            if (abs(gap) > abs(bestGap)) {
                bestGap = gap; gapIdx = i; gapUp = gap > 0
            }
        }
        if (gapIdx < 0 || abs(bestGap) < 0.05) return null
        val gapLevel = candles[gapIdx - 1].close
        val filled = candles.drop(gapIdx).any {
            if (gapUp) it.low <= gapLevel else it.high >= gapLevel
        }
        return bestGap to filled
    }

    /** Dubai din-er prothom ghontar candle range (opening range). */
    fun openingRange(candles: List<Candle>): Pair<Double, Double>? {
        if (candles.isEmpty()) return null
        val tz = java.util.TimeZone.getTimeZone("Asia/Dubai")
        fun dayStart(tsSec: Long): Long {
            val cal = java.util.Calendar.getInstance(tz)
            cal.timeInMillis = tsSec * 1000
            cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
            cal.set(java.util.Calendar.MINUTE, 0)
            cal.set(java.util.Calendar.SECOND, 0)
            cal.set(java.util.Calendar.MILLISECOND, 0)
            return cal.timeInMillis / 1000
        }
        val start = dayStart(candles.last().timestampSec)
        val firstHour = candles.filter {
            it.timestampSec in start until start + 3600
        }
        if (firstHour.size < 3) return null
        return firstHour.maxOf { it.high } to firstHour.minOf { it.low }
    }

    /** TPO: price bucket-e kotokkhon (koyta candle) chilo, POC. */
    fun tpoPoc(candles: List<Candle>): Double? {
        if (candles.size < 30) return null
        val w = candles.takeLast(100)
        val minP = w.minOf { it.low }; val maxP = w.maxOf { it.high }
        if (maxP <= minP) return null
        val buckets = IntArray(24)
        w.forEach { c ->
            val idx = ((c.close - minP) / (maxP - minP) * 23)
                .toInt().coerceIn(0, 23)
            buckets[idx]++
        }
        val best = buckets.indices.maxByOrNull { buckets[it] } ?: return null
        return minP + (best + 0.5) / 24.0 * (maxP - minP)
    }

    /** Bollinger width percentile (volatility squeeze). */
    fun squeezePercentile(candles: List<Candle>): Int? {
        if (candles.size < 60) return null
        val closes = candles.map { it.close }
        val widths = mutableListOf<Double>()
        for (i in 19 until closes.size) {
            val w = closes.subList(i - 19, i + 1)
            val mean = w.average()
            if (mean <= 0) continue
            val sd = sqrt(w.sumOf { (it - mean) * (it - mean) } / w.size)
            widths.add(sd * 4 / mean * 100)
        }
        if (widths.size < 20) return null
        val latest = widths.last()
        return (widths.count { it <= latest }.toDouble() /
            widths.size * 100).toInt().coerceIn(0, 100)
    }

    // ---------- Parse helpers ----------

    /** Deribit mark_iv put avg - call avg = skew; OI spot-kache gamma proxy. */
    fun parseGammaSkew(json: String, spot: Double): Pair<Double, Double>? {
        var putIv = 0.0; var putN = 0; var callIv = 0.0; var callN = 0
        var nearOi = 0.0; var totalOi = 0.0
        Regex("""\{[^{}]*"instrument_name"\s*:\s*"[A-Z]+-[^-]+-([\d.]+)-([PC])"[^{}]*\}""")
            .findAll(json).forEach { m ->
                val strike = m.groupValues[1].toDoubleOrNull()
                    ?: return@forEach
                val iv = Regex(""""mark_iv"\s*:\s*([\d.]+)""")
                    .find(m.value)?.groupValues?.get(1)?.toDoubleOrNull()
                val oi = Regex(""""open_interest"\s*:\s*([\d.]+)""")
                    .find(m.value)?.groupValues?.get(1)?.toDoubleOrNull()
                    ?: 0.0
                if (iv != null && iv > 0) {
                    if (m.groupValues[2] == "P") { putIv += iv; putN++ }
                    else { callIv += iv; callN++ }
                }
                totalOi += oi
                if (spot > 0 && abs(strike - spot) / spot < 0.05) nearOi += oi
            }
        if (putN == 0 || callN == 0 || totalOi <= 0) return null
        val skew = putIv / putN - callIv / callN
        val gammaProxy = nearOi / totalOi * 100
        return skew to gammaProxy
    }

    /** OKX OI history [ts, oi, ...] % change (sesh vs 1h age). */
    fun parseOiChange(json: String): Double? {
        val values = Regex("""\[\s*"\d+"\s*,\s*"([\d.]+)"""")
            .findAll(json).mapNotNull { it.groupValues[1].toDoubleOrNull() }
            .toList()
        if (values.size < 6) return null
        val latest = values.first()
        val old = values[minOf(11, values.size - 1)]
        if (old <= 0) return null
        return (latest - old) / old * 100.0
    }

    fun parseFunding(json: String): Double? =
        Regex(""""fundingRate"\s*:\s*"(-?[\d.]+)"""").find(json)
            ?.groupValues?.get(1)?.toDoubleOrNull()

    /** HackerNews title keyword social sentiment estimate. */
    fun parseSocialSentiment(json: String): Pair<Double, Int>? {
        val titles = Regex(""""title"\s*:\s*"([^"]+)"""")
            .findAll(json).map { it.groupValues[1].lowercase() }
            .filter { it.contains("bitcoin") || it.contains("crypto") ||
                it.contains("ethereum") }.toList()
        if (titles.size < 5) return null
        val posWords = listOf("surge", "rally", "gain", "bullish",
            "approval", "adoption", "record", "rise", "growth", "win")
        val negWords = listOf("crash", "ban", "hack", "fraud", "drop",
            "fall", "collapse", "scam", "lawsuit", "warning")
        var pos = 0; var neg = 0
        titles.forEach { t ->
            if (posWords.any { t.contains(it) }) pos++
            if (negWords.any { t.contains(it) }) neg++
        }
        if (pos + neg == 0) return 0.0 to titles.size
        return ((pos - neg).toDouble() / (pos + neg)) to titles.size
    }

    // ---------- Combine 25-54 ----------

    fun combineExtra(
        candles: List<Candle>,
        isCrypto: Boolean,
        trades: List<V78MarketIntel.Trade>?,
        bidLevels: List<Pair<Double, Double>>?,
        askLevels: List<Pair<Double, Double>>?,
        fundingRate: Double?,
        oiChangePct: Double?,
        basisPct: Double?,
        cvdNorm: Double?,
        gammaSkew: Pair<Double, Double>?,
        optionsAvailable: Boolean,
        socialSentiment: Double?,
        socialCount: Int
    ): ExtraResult {
        val reasons = mutableListOf<IndicatorReason>()
        val lines = mutableListOf<String>()
        var total = 0.0
        fun add(name: String, value: String, score: Double,
                line: String, explain: String) {
            total += score
            lines.add(line)
            reasons.add(IndicatorReason(name, value, bias(score), explain))
        }
        val price = candles.lastOrNull()?.close ?: 0.0
        val closes = candles.map { it.close }
        val priceChg12 = if (candles.size > 13) {
            val ref = candles[candles.size - 13].close
            if (ref > 0) (price - ref) / ref * 100 else 0.0
        } else 0.0
        val pos = rangePosition(candles)

        // 25 Wyckoff: range position + volume phase estimate
        if (pos != null) {
            val volAvg = candles.takeLast(25).map { it.volume }
                .filter { it > 0 }.average()
            val volNow = candles.takeLast(5).map { it.volume }
                .filter { it > 0 }.average()
            val phase = when {
                pos < 0.3 && volNow > volAvg -> "accumulation (niche kena jomche)"
                pos > 0.7 && volNow > volAvg -> "distribution (upore becha jomche)"
                pos > 0.7 -> "markup (uptrend phase)"
                pos < 0.3 -> "markdown (downtrend phase)"
                else -> "range-er majhe"
            }
            val score = when {
                phase.startsWith("accumulation") -> 0.4
                phase.startsWith("distribution") -> -0.4
                else -> 0.0
            }
            add("Wyckoff", phase.substringBefore(" "), score,
                "🏗️ Wyckoff: $phase (range position ${(pos * 100).toInt()}%).",
                "Range position + volume diye Wyckoff phase estimate.")
        } else add("Wyckoff", "data kom", 0.0,
            "🏗️ Wyckoff: candle kom — score 0, fake na.",
            "Candle kom bole Wyckoff hisab hoyni.")

        // 26 Stop Hunt
        val hunt = stopHunt(candles)
        if (hunt != null) add("Stop Hunt",
            if (hunt > 0) "niche hunt" else "upore hunt", hunt * 0.5,
            "🎣 Stop Hunt: " + if (hunt > 0)
                "nicher stop hunt kore fireche, up chap."
            else "uporer stop hunt kore fireche, down chap.",
            "Wick diye ager high/low par hoye close fire asha.")
        else add("Stop Hunt", "nai", 0.0,
            "🎣 Stop Hunt: ekhon stop hunt dekha jayni — score 0.",
            "Stop hunt pattern nai — score 0 honest.")

        // 27 Premium/Discount
        if (pos != null) {
            val score = ((0.5 - pos) * 0.8).coerceIn(-0.4, 0.4)
            add("Premium/Discount",
                if (pos > 0.5) "premium" else "discount", score,
                "🏷️ Premium/Discount: price range-er " +
                    "${(pos * 100).toInt()}% jaygay — " +
                    if (pos > 0.5) "premium zone, kena sabdhane."
                    else "discount zone, becha sabdhane.",
                "50 candle range-er ordhek diye premium/discount.")
        } else add("Premium/Discount", "data kom", 0.0,
            "🏷️ Premium/Discount: candle kom — score 0, fake na.",
            "Candle kom bole hisab hoyni.")

        // 28 Opening Range + 42 Initial Balance (ek-i data, alada check:
        // opening range breakout, initial balance width)
        val or = openingRange(candles)
        if (or != null && price > 0) {
            val (orHi, orLo) = or
            val score = when {
                price > orHi -> 0.4; price < orLo -> -0.4; else -> 0.0
            }
            add("Opening Range",
                if (price > orHi) "breakout up" else if (price < orLo)
                    "breakout down" else "range-e", score,
                "🔔 Opening Range (Dubai din prothom ghonta): " +
                    "${fmt(orLo, 4)}–${fmt(orHi, 4)} — " +
                    if (price > orHi) "upore breakout."
                    else if (price < orLo) "niche breakout."
                    else "range-er bhitore.",
                "Dubai din-er prothom ghontar high/low breakout check.")
            val ibWidth = (orHi - orLo) / price * 100
            add("Initial Balance", fmt(ibWidth) + "%", 0.0,
                "⚖️ Initial Balance width: ${fmt(ibWidth)}% — " +
                    if (ibWidth > 1.0) "boro range, trend din hote pare."
                    else "chhoto range, breakout-e boro move hote pare.",
                "Prothom ghontar range width — note, score na.")
        } else {
            add("Opening Range", "data kom", 0.0,
                "🔔 Opening Range: ajker prothom ghontar candle kom — score 0.",
                "Opening range data kom — score 0 honest.")
            add("Initial Balance", "data kom", 0.0,
                "⚖️ Initial Balance: data kom — fake na.",
                "Initial balance data kom.")
        }

        // 29 Gap Fill
        val gap = gapFill(candles)
        if (gap != null) {
            val (gapPct, filled) = gap
            val score = if (filled) 0.0 else if (gapPct > 0) -0.3 else 0.3
            add("Gap Fill", pct(gapPct), score,
                "🕳️ Gap Fill: gap ${pct(gapPct)} — " +
                    if (filled) "fill hoye geche."
                    else "ekhono fill hoyni, oi dike tan thakte pare.",
                "Candle gap fill howar probonota — chhoto score.")
        } else add("Gap Fill", "nai", 0.0,
            "🕳️ Gap Fill: boro gap nai — score 0.",
            "Boro gap nai — score 0 honest.")

        // 30 Gamma/Skew (Deribit BTC/ETH)
        if (!optionsAvailable) add("Gamma/Skew", "nai", 0.0,
            "🎲 Gamma/Skew: shudhu BTC/ETH-e ache (Deribit) — ei pair-e nai.",
            "Deribit options shudhu BTC/ETH — honest nai.")
        else if (gammaSkew != null) {
            val (skew, gammaProxy) = gammaSkew
            val score = (skew / 10.0 * 0.4).coerceIn(-0.4, 0.4)
            add("Gamma/Skew", "skew ${fmt(skew, 1)}", score,
                "🎲 Gamma/Skew (Deribit, estimate): put-call IV skew " +
                    "${fmt(skew, 1)}, spot-kache OI ${fmt(gammaProxy, 0)}% — " +
                    if (skew > 3) "put IV beshi, bhoy beshi."
                    else if (skew < -3) "call IV beshi, asha beshi."
                    else "skew soman.",
                "Deribit mark_iv skew + spot-kacher OI gamma proxy estimate.")
        } else add("Gamma/Skew", "data nai", 0.0,
            "🎲 Gamma/Skew: data paoa jayni — score 0, fake na.",
            "Deribit data paoa jayni — score 0.")

        // 31 ETF Flow — public free source kaj kore na, honest nai
        add("ETF Flow", "nai", 0.0,
            "🏦 ETF Flow: public free source kaj kore na " +
                "(key/block lage) — score 0, fake number na.",
            "ETF flow-er bishwasjoggo public free data nai — honest nai.")

        // 32 Social Sentiment (HackerNews estimate)
        if (!isCrypto) add("Social Sentiment", "crypto", 0.0,
            "💬 Social Sentiment: crypto social, ei pair-e score 0.",
            "Crypto social sentiment forex/gold-e score 0.")
        else if (socialSentiment != null && socialCount > 0) {
            val score = (socialSentiment * 0.4).coerceIn(-0.4, 0.4)
            add("Social Sentiment", "$socialCount post", score,
                "💬 Social Sentiment (HackerNews $socialCount post, " +
                    "keyword estimate): " +
                    if (socialSentiment > 0.15) "positive beshi."
                    else if (socialSentiment < -0.15) "negative beshi."
                    else "majhari.",
                "Public social title keyword estimate — sure na, chhoto score.")
        } else add("Social Sentiment", "data nai", 0.0,
            "💬 Social Sentiment: data paoa jayni — score 0, fake na.",
            "Social data paoa jayni — score 0.")

        // 33 Footprint (candle delta proxy, label shoho)
        val footprint = footprintDelta(candles)
        if (footprint != null) {
            val score = (footprint * 0.6).coerceIn(-0.6, 0.6)
            add("Footprint", pct(footprint * 100), score,
                "👣 Footprint (candle volume delta proxy, estimate): " +
                    pct(footprint * 100) + " — " +
                    if (footprint > 0.1) "buy footprint beshi."
                    else if (footprint < -0.1) "sell footprint beshi."
                    else "soman.",
                "Candle body/volume diye footprint delta proxy estimate.")
        } else add("Footprint", "data nai", 0.0,
            "👣 Footprint: volume data nai — score 0, fake na.",
            "Volume nai bole footprint hoyni.")

        // 34 Iceberg + 43 Spoofing (order book estimate)
        if (!isCrypto || bidLevels.isNullOrEmpty() || askLevels.isNullOrEmpty()) {
            add("Iceberg Order", "data nai", 0.0,
                "🧊 Iceberg Order: order book data nai — score 0, fake na.",
                "Order book nai bole iceberg estimate hoyni.")
            add("Spoofing Detect", "data nai", 0.0,
                "🎭 Spoofing Detect: order book data nai — score 0, fake na.",
                "Order book nai bole spoofing estimate hoyni.")
        } else {
            val bidTotal = bidLevels.sumOf { it.second }
            val askTotal = askLevels.sumOf { it.second }
            val maxBid = bidLevels.maxOf { it.second }
            val maxAsk = askLevels.maxOf { it.second }
            val icebergSide = when {
                bidTotal > 0 && maxBid / bidTotal > 0.4 -> 1
                askTotal > 0 && maxAsk / askTotal > 0.4 -> -1
                else -> 0
            }
            add("Iceberg Order",
                if (icebergSide > 0) "bid wall" else if (icebergSide < 0)
                    "ask wall" else "nai", icebergSide * 0.3,
                "🧊 Iceberg Order (order book estimate): " +
                    if (icebergSide > 0) "boro bid wall ache, support hote pare."
                    else if (icebergSide < 0) "boro ask wall ache, resistance hote pare."
                    else "boro wall dekha jayni.",
                "Ek level-e aswabhabik boro order — iceberg estimate, sure na.")
            val farBid = bidLevels.drop(10).sumOf { it.second }
            val farAsk = askLevels.drop(10).sumOf { it.second }
            val nearBid = bidLevels.take(5).sumOf { it.second }
            val nearAsk = askLevels.take(5).sumOf { it.second }
            val spoof = (farBid > nearBid * 3 && nearBid > 0) ||
                (farAsk > nearAsk * 3 && nearAsk > 0)
            add("Spoofing Detect", if (spoof) "sombhabbo" else "nai", 0.0,
                "🎭 Spoofing Detect (estimate): " +
                    if (spoof) "dure boro order, kache kom — spoof hote pare, sabdhan."
                    else "spoofing-er lokkhon dekha jayni.",
                "Durer level-e boro order spoof estimate — note, score na.")
        }

        // 35 Breaker / 36 Mitigation / 37 Inducement / 38 Equilibrium /
        // 39 OTE — swing/range SMC check
        val swing = swingLevels(candles)
        if (swing != null && price > 0) {
            val (swingHi, swingLo) = swing
            val eq = (swingHi + swingLo) / 2
            // Breaker: ager support venge ekhon resistance (ba ulta)
            val breakerScore = when {
                price < swingLo -> -0.3
                price > swingHi -> 0.3
                else -> 0.0
            }
            add("Breaker Block",
                if (breakerScore > 0) "bullish" else if (breakerScore < 0)
                    "bearish" else "range-e", breakerScore,
                "🧱 Breaker Block: swing ${fmt(swingLo, 4)}–${fmt(swingHi, 4)} — " +
                    if (price > swingHi) "upore venge breaker support."
                    else if (price < swingLo) "niche venge breaker resistance."
                    else "range-er bhitore, breaker nai.",
                "Swing high/low vanga diye breaker block check.")
            val distEq = (price - eq) / eq * 100
            val mitigation = abs(distEq) < 0.3
            add("Mitigation Block", if (mitigation) "kache" else "dure", 0.0,
                "🔁 Mitigation Block: equilibrium theke ${pct(distEq)} — " +
                    if (mitigation) "mitigation zone-e ache, reaction hote pare."
                    else "mitigation zone theke dure.",
                "Equilibrium kache mitigation reaction check — note.")
            val inducement = stopHunt(candles) != null
            add("Inducement", if (inducement) "ache" else "nai",
                if (inducement) (stopHunt(candles) ?: 0) * 0.3 else 0.0,
                "🪤 Inducement: " +
                    if (inducement) "liquidity grab/inducement hoyeche, ulta move sabdhan."
                    else "inducement dekha jayni.",
                "Stop hunt diye inducement check.")
            add("Equilibrium", fmt(eq, 4), 0.0,
                "⚖️ Equilibrium (range majh): ${fmt(eq, 4)} — price " +
                    if (price > eq) "upore (premium dik)." else "niche (discount dik).",
                "Swing range-er majh equilibrium — note.")
            val oteLo = swingLo + (swingHi - swingLo) * 0.21
            val oteHi = swingLo + (swingHi - swingLo) * 0.38
            val inOte = price in oteLo..oteHi
            add("OTE Zone", if (inOte) "zone-e" else "baire",
                if (inOte) 0.3 else 0.0,
                "🎯 OTE Zone (62-79% retracement): " +
                    "${fmt(oteLo, 4)}–${fmt(oteHi, 4)} — " +
                    if (inOte) "price OTE zone-e, long setup jayga."
                    else "price OTE zone-er baire.",
                "Fibonacci OTE zone check — chhoto score zone-e thakle.")
        } else {
            listOf("Breaker Block", "Mitigation Block", "Inducement",
                "Equilibrium", "OTE Zone").forEach { name ->
                add(name, "data kom", 0.0,
                    "• $name: candle kom — score 0, fake na.",
                    "Candle kom bole $name hisab hoyni.")
            }
        }

        // 40 Auction Theory + 41 TPO Profile
        val tpo = tpoPoc(candles)
        if (tpo != null && price > 0) {
            val distPct = (price - tpo) / tpo * 100
            add("Auction Theory", pct(distPct),
                (distPct / 1.0 * 0.3).coerceIn(-0.3, 0.3),
                "🏛️ Auction Theory: value area (TPO POC) ${fmt(tpo, 4)} — " +
                    if (abs(distPct) < 0.3) "price value-r kache, balance."
                    else if (distPct > 0) "value-r upore, buyer accept koreche."
                    else "value-r niche, seller accept koreche.",
                "TPO value area diye auction balance/imbalance.")
            add("TPO Profile", fmt(tpo, 4), 0.0,
                "📊 TPO Profile POC: ${fmt(tpo, 4)} " +
                    "(price ${pct(distPct)}) — beshi somoy ei dame keteche.",
                "Price bucket-e candle count diye TPO POC — note.")
        } else {
            add("Auction Theory", "data kom", 0.0,
                "🏛️ Auction Theory: candle kom — score 0, fake na.",
                "Candle kom bole auction hisab hoyni.")
            add("TPO Profile", "data kom", 0.0,
                "📊 TPO Profile: candle kom — fake na.",
                "Candle kom bole TPO hoyni.")
        }

        // 44 Exchange Netflow — public free source nai, honest
        add("Exchange Netflow", "nai", 0.0,
            "🔄 Exchange Netflow: public free source nai " +
                "(API key lage) — score 0, fake number na.",
            "Exchange netflow-er public free data nai — honest nai.")

        // 45 Order Flow Imbalance (recent trade buy/sell)
        if (!isCrypto || trades.isNullOrEmpty()) add(
            "Order Flow Imbalance", "data nai", 0.0,
            "🌊 Order Flow Imbalance: trade data nai — score 0, fake na.",
            "Recent trade nai bole order flow hisab hoyni.")
        else {
            val buyUsd = trades.filter { it.isBuy }.sumOf { it.usd }
            val sellUsd = trades.filter { !it.isBuy }.sumOf { it.usd }
            val imb = if (buyUsd + sellUsd > 0)
                (buyUsd - sellUsd) / (buyUsd + sellUsd) else 0.0
            add("Order Flow Imbalance", pct(imb * 100),
                (imb * 0.6).coerceIn(-0.6, 0.6),
                "🌊 Order Flow Imbalance (recent trade): ${pct(imb * 100)} — " +
                    if (imb > 0.15) "buy flow beshi."
                    else if (imb < -0.15) "sell flow beshi."
                    else "flow soman.",
                "OKX recent trade buy/sell USD imbalance — chhoto score.")
        }

        // 46 Trade Size Filter (boro vs chhoto trade)
        if (!isCrypto || trades.isNullOrEmpty()) add(
            "Trade Size Filter", "data nai", 0.0,
            "🔍 Trade Size Filter: trade data nai — score 0, fake na.",
            "Trade data nai bole size filter hoyni.")
        else {
            val sorted = trades.map { it.usd }.sorted()
            val median = sorted[sorted.size / 2]
            val big = trades.filter { it.usd >= median * 10 && it.usd >= 5000 }
            val bigBuy = big.filter { it.isBuy }.sumOf { it.usd }
            val bigSell = big.filter { !it.isBuy }.sumOf { it.usd }
            val score = if (bigBuy + bigSell > 0)
                ((bigBuy - bigSell) / (bigBuy + bigSell) * 0.4)
                    .coerceIn(-0.4, 0.4) else 0.0
            add("Trade Size Filter", "${big.size} boro", score,
                "🔍 Trade Size Filter: ${big.size}ta boro trade " +
                    "(median-er 10x+) — " +
                    if (big.isEmpty()) "boro trade nai."
                    else if (bigBuy > bigSell) "boro buy beshi."
                    else if (bigSell > bigBuy) "boro sell beshi."
                    else "soman.",
                "Median-er 10x boro trade alada kore dik — chhoto score.")
        }

        // 47 Spread Check + 48 Depth Slope
        if (!isCrypto || bidLevels.isNullOrEmpty() || askLevels.isNullOrEmpty()) {
            add("Spread Check", "data nai", 0.0,
                "↔️ Spread Check: order book data nai — fake na.",
                "Order book nai bole spread hisab hoyni.")
            add("Depth Slope", "data nai", 0.0,
                "📐 Depth Slope: order book data nai — score 0, fake na.",
                "Order book nai bole depth slope hoyni.")
        } else {
            val bestBid = bidLevels.maxOf { it.first }
            val bestAsk = askLevels.minOf { it.first }
            val mid = (bestBid + bestAsk) / 2
            val spreadPct = if (mid > 0) (bestAsk - bestBid) / mid * 100 else 0.0
            add("Spread Check", fmt(spreadPct, 3) + "%", 0.0,
                "↔️ Spread Check: ${fmt(spreadPct, 3)}% — " +
                    if (spreadPct > 0.05) "spread boro, liquidity kom, sabdhan."
                    else "spread chhoto, liquidity valo.",
                "Best bid/ask spread — sabdhan note, score na.")
            val nearBid = bidLevels.take(5).sumOf { it.second }
            val farBid = bidLevels.drop(5).sumOf { it.second }
            val nearAsk = askLevels.take(5).sumOf { it.second }
            val farAsk = askLevels.drop(5).sumOf { it.second }
            val slopeScore = when {
                farBid > nearBid && farAsk <= nearAsk -> 0.3
                farAsk > nearAsk && farBid <= nearBid -> -0.3
                else -> 0.0
            }
            add("Depth Slope",
                if (slopeScore > 0) "bid govir" else if (slopeScore < 0)
                    "ask govir" else "soman", slopeScore,
                "📐 Depth Slope: " +
                    if (slopeScore > 0) "bid depth dure govir, support shokto."
                    else if (slopeScore < 0) "ask depth dure govir, resistance shokto."
                    else "dui dik depth soman.",
                "Order book near vs far depth slope — chhoto score.")
        }

        // 49 Funding Divergence
        if (!isCrypto || fundingRate == null) add(
            "Funding Divergence", "data nai", 0.0,
            "💸 Funding Divergence: funding data nai — score 0, fake na.",
            "Funding data nai bole divergence hoyni.")
        else {
            val div = (priceChg12 > 0.1 && fundingRate < 0) ||
                (priceChg12 < -0.1 && fundingRate > 0.0005)
            val score = if (!div) 0.0 else if (priceChg12 > 0) 0.4 else -0.4
            add("Funding Divergence",
                String.format(Locale.US, "%.4f%%", fundingRate * 100), score,
                "💸 Funding Divergence: funding " +
                    String.format(Locale.US, "%.4f%%", fundingRate * 100) +
                    ", price ${pct(priceChg12)} — " +
                    if (div) "divergence ache, trend shokto hote pare."
                    else "divergence nai.",
                "Price move vs funding rate divergence — chhoto score.")
        }

        // 50 OI Divergence
        if (!isCrypto || oiChangePct == null) add(
            "OI Divergence", "data nai", 0.0,
            "📦 OI Divergence: OI data nai — score 0, fake na.",
            "OI data nai bole divergence hoyni.")
        else {
            val div = (priceChg12 > 0.1 && oiChangePct < -0.5) ||
                (priceChg12 < -0.1 && oiChangePct < -0.5)
            val score = if (!div) 0.0 else if (priceChg12 > 0) -0.4 else 0.4
            add("OI Divergence", pct(oiChangePct), score,
                "📦 OI Divergence: OI ${pct(oiChangePct)} (1h), " +
                    "price ${pct(priceChg12)} — " +
                    if (div) "OI kome price noreche, move durbol hote pare."
                    else "divergence nai.",
                "Price vs open interest change divergence — chhoto score.")
        }

        // 51 Basis Divergence
        if (!isCrypto || basisPct == null) add(
            "Basis Divergence", "data nai", 0.0,
            "🔀 Basis Divergence: basis data nai — score 0, fake na.",
            "Basis data nai bole divergence hoyni.")
        else {
            val div = (priceChg12 > 0.1 && basisPct < -0.03) ||
                (priceChg12 < -0.1 && basisPct > 0.03)
            val score = if (!div) 0.0 else if (priceChg12 > 0) -0.3 else 0.3
            add("Basis Divergence", pct(basisPct), score,
                "🔀 Basis Divergence: basis ${pct(basisPct)}, " +
                    "price ${pct(priceChg12)} — " +
                    if (div) "divergence ache, sabdhan."
                    else "divergence nai.",
                "Price vs futures basis divergence — chhoto score.")
        }

        // 52 Volatility Squeeze
        val squeeze = squeezePercentile(candles)
        if (squeeze != null) add("Volatility Squeeze", "$squeeze/100", 0.0,
            "🤏 Volatility Squeeze: BB width percentile $squeeze — " +
                if (squeeze <= 20) "squeeze ache, boro move ashte pare, dik sure na."
                else if (squeeze >= 80) "volatility beshi, move boro."
                else "majhari.",
            "Bollinger width percentile squeeze — sabdhan note, score na.")
        else add("Volatility Squeeze", "data kom", 0.0,
            "🤏 Volatility Squeeze: candle kom — fake na.",
            "Candle kom bole squeeze hisab hoyni.")

        // 53 Trend Exhaustion (momentum decay + lomba move)
        val exhaustion = trendExhaustion(candles)
        if (exhaustion != null) {
            val score = -exhaustion * 0.4
            add("Trend Exhaustion",
                if (exhaustion > 0) "up klanto" else if (exhaustion < 0)
                    "down klanto" else "nai", score,
                "🥵 Trend Exhaustion: " +
                    if (exhaustion > 0) "uptrend klanto, ulta ghura sabdhan."
                    else if (exhaustion < 0) "downtrend klanto, bounce sabdhan."
                    else "exhaustion dekha jayni.",
                "Lomba move-e momentum kome jawa diye exhaustion.")
        } else add("Trend Exhaustion", "data kom", 0.0,
            "🥵 Trend Exhaustion: candle kom — score 0, fake na.",
            "Candle kom bole exhaustion hisab hoyni.")

        // 54 Mean Reversion (EMA20 theke distance z-score)
        val meanRev = meanReversionZ(candles)
        if (meanRev != null) {
            val score = (-meanRev / 2.0 * 0.5).coerceIn(-0.5, 0.5)
            add("Mean Reversion", "z ${fmt(meanRev)}", score,
                "🧲 Mean Reversion: EMA theke z-score ${fmt(meanRev)} — " +
                    if (meanRev > 1.5) "price onek upore, niche tan hote pare."
                    else if (meanRev < -1.5) "price onek niche, upore tan hote pare."
                    else "price gar-er kache.",
                "EMA20 distance z-score mean reversion — chhoto score.")
        } else add("Mean Reversion", "data kom", 0.0,
            "🧲 Mean Reversion: candle kom — score 0, fake na.",
            "Candle kom bole mean reversion hoyni.")

        return ExtraResult(total, reasons, lines)
    }

    fun footprintDelta(candles: List<Candle>): Double? {
        val w = candles.takeLast(20).filter { it.volume > 0 }
        if (w.size < 10) return null
        var buyVol = 0.0; var sellVol = 0.0
        w.forEach { c ->
            val range = c.high - c.low
            if (range <= 0) return@forEach
            val buyShare = ((c.close - c.low) / range).coerceIn(0.0, 1.0)
            buyVol += c.volume * buyShare
            sellVol += c.volume * (1 - buyShare)
        }
        if (buyVol + sellVol <= 0) return null
        return (buyVol - sellVol) / (buyVol + sellVol)
    }

    fun swingLevels(candles: List<Candle>): Pair<Double, Double>? {
        if (candles.size < 30) return null
        val w = candles.dropLast(1).takeLast(50)
        return w.maxOf { it.high } to w.minOf { it.low }
    }

    /** +1 uptrend klanto, -1 downtrend klanto, 0 nai. */
    fun trendExhaustion(candles: List<Candle>): Int? {
        if (candles.size < 40) return null
        val closes = candles.map { it.close }
        val move20 = (closes.last() - closes[closes.size - 21]) /
            closes[closes.size - 21] * 100
        val recent = closes.takeLast(5)
        val momentumRecent = (recent.last() - recent.first()) /
            recent.first() * 100
        val prior = closes.subList(closes.size - 15, closes.size - 5)
        val momentumPrior = (prior.last() - prior.first()) /
            prior.first() * 100
        return when {
            move20 > 1.0 && momentumRecent < momentumPrior * 0.4 -> 1
            move20 < -1.0 && momentumRecent > momentumPrior * 0.4 -> -1
            else -> 0
        }
    }

    fun meanReversionZ(candles: List<Candle>): Double? {
        if (candles.size < 40) return null
        val closes = candles.map { it.close }
        val mean = ema(closes, 20) ?: return null
        val w = closes.takeLast(20)
        val sd = sqrt(w.sumOf { (it - mean) * (it - mean) } / w.size)
        if (sd <= 0) return null
        return (closes.last() - mean) / sd
    }
}
