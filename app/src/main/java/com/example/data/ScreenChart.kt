package com.example.data

import kotlin.math.abs

/**
 * Screen-er chart theke on-device analysis (MediaProjection frame).
 * Screenshot save/upload hoy na — memory-te pixel hisab kore fele deya hoy.
 * Eta Quotex-er vitorer data na, screen-e dekha candle-er rong/trend pora.
 */
data class ScreenChartAnalysis(
    val chartScore: Int, // -100 (niche) .. +100 (upor)
    val greenSharePct: Int,
    val redSharePct: Int,
    val recentBias: Int, // dan diker (recent) candle bias -100..100
    val slopeScore: Int,
    val detectedAsset: QuotexAsset?,
    val detectedTimeframe: String?,
    val detectedPriceText: String?,
    val noteBangla: String,
    // v1.8: screen theke expiry + OTC/Live detect (auto-switch-er jonno)
    val detectedExpiry: QuotexExpiry? = null,
    val detectedIsOtc: Boolean? = null,
    // v8.0: screen-e payout % pora gele (Silver 20% screenshot)
    val detectedPayoutPct: Double? = null
)

object ChartPixelAnalyzer {

    /**
     * Chart region-e green/red candle dominance + recent candle bias +
     * trend slope estimate. Pure function — pixel array diye test kora jay.
     */
    fun analyzePixels(pixels: IntArray, width: Int, height: Int): ScreenChartAnalysis {
        if (width < 40 || height < 40 || pixels.size < width * height) {
            return ScreenChartAnalysis(
                0, 0, 0, 0, 0, null, null, null,
                "Chart region pora gelo na."
            )
        }
        // Majher chart ongsho: upor-er header ar niche Buy/Sell button bad.
        // v2.4: age y1=0.84 chilo — Quotex-er niche RSI strip, lal
        // RESULT box ar Sell button-er ongsho dhuke jeto, chart
        // bounce korleo red pixel beshi dekhe SELL dike jhukto.
        // Ekhon sudhu candle chart ongsho (pray 12%-64%).
        val x0 = (width * 0.04).toInt()
        val x1 = (width * 0.96).toInt()
        val y0 = (height * 0.12).toInt()
        val y1 = (height * 0.64).toInt()
        val step = maxOf(2, width / 360)

        var green = 0L
        var red = 0L
        var recentGreen = 0L
        var recentRed = 0L
        // v2.8: recent ongsho dan diker sesh 1/4 — sesh candle gula-i main
        val recentX = x0 + (x1 - x0) * 3 / 4
        // Slope: 8 ta column bin-e rongin pixel-er garh y (chhoto y = upore price)
        // v2.9: 24 column — sesh candle alada column-e vote pay
        val bins = 24
        val binYSum = DoubleArray(bins)
        val binCount = LongArray(bins)
        // v2.9: column (bin) hisebe green/red — boro purano candle-er
        // pixel area chhoto notun buy/sell candle-ke dhake felto bole
        // buy candle holeo SELL-i thakto (GBP/USD screenshot
        // 2026-12-29). Ekhon prottek column soman vote, sesh
        // column-er weight sobcheye beshi. Dui dike soman niyom.
        val binGreen = LongArray(bins)
        val binRed = LongArray(bins)

        var y = y0
        while (y < y1) {
            var x = x0
            while (x < x1) {
                val px = pixels[y * width + x]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val isGreen = g > 90 && g > r + 28 && g > b + 14
                val isRed = r > 90 && r > g + 28 && r > b + 14
                if (isGreen || isRed) {
                    if (isGreen) {
                        green++
                        if (x >= recentX) recentGreen++
                    } else {
                        red++
                        if (x >= recentX) recentRed++
                    }
                    val bin = ((x - x0) * bins / maxOf(1, x1 - x0)).coerceIn(0, bins - 1)
                    binYSum[bin] += y.toDouble()
                    binCount[bin]++
                    if (isGreen) binGreen[bin]++ else binRed[bin]++
                }
                x += step
            }
            y += step
        }

        val total = green + red
        if (total < 120) {
            return ScreenChartAnalysis(
                0, 0, 0, 0, 0, null, null, null,
                "Screen-e chart candle clear dekha gelo na " +
                    "(Quotex chart khule abar scan koro)."
            )
        }
        val greenShare = (green * 100 / total).toInt()
        val redShare = 100 - greenShare
        val dominance = ((green - red).toDouble() / total * 100).toInt()
        // v2.9 recent bias: sesh 2 column-er bias, sesh column x2 —
        // pixel area na, column vote (boro candle dhakbe na)
        fun binBias(bin: Int): Double? {
            val t = binGreen[bin] + binRed[bin]
            // v3.0: cliff fix — age t<=20 hole bin bad porto,
            // chhoto sesh candle invisible hoye purano direction
            // atke thakto. Ekhon chhoto bin kom weight-e vote dey.
            return if (t > 0) {
                (binGreen[bin] - binRed[bin]).toDouble() / t * 100 *
                    (t.toDouble() / (t + 15.0))
            } else null
        }
        val recentBias = run {
            // v3.1: sesh 3 column, weight 0.5/1/6 — age 1/2/4
            // chilo bole uptrend-er 2ta green column-er por lal
            // candle asleo bias matro -12 hoto, direction ghurto
            // na (USD/CHF BUY +44 screenshot). Ekhon sesh
            // candle-i main: green,green,lal -> bias pray -54,
            // score CENTER/SELL dike ghore. Mirror-e ulta ek-i.
            var sum = 0.0; var wsum = 0.0
            val weights = doubleArrayOf(0.5, 1.0, 6.0)
            for (i in 0..2) {
                val bias = binBias(21 + i) ?: continue
                sum += bias * weights[i]; wsum += weights[i]
            }
            if (wsum > 0) (sum / wsum).toInt() else 0
        }

        // Slope: prothom diker garh y vs shesh diker garh y
        fun avgY(range: IntRange): Double? {
            var sum = 0.0
            var count = 0L
            for (i in range) {
                sum += binYSum[i]
                count += binCount[i]
            }
            return if (count > 20) sum / count else null
        }
        val firstY = avgY(0..2)
        val lastY = avgY(21..23)
        val slopeScore = if (firstY != null && lastY != null) {
            // lastY chhoto mane price upore uthche
            (((firstY - lastY) / (y1 - y0)) * 260).toInt().coerceIn(-100, 100)
        } else 0

        // v2.7: purano visible candle dominance direction atke
        // rakhto (downtrend chart-e green bounce uthleo red beshi
        // bole SELL-i thakto, BUY asto na; ulta-tao). Ekhon recent
        // candle-i main: dominance 0.10, recent 0.60, slope 0.30 —
        // porer candle upor gele BUY dike, niche gele SELL dike
        // druto ghore, majhe CENTER. Dui dike soman niyom.
        // v2.9: column-weighted score — bam dik purano candle kom
        // weight, dan dik sesh candle beshi weight; pixel area
        // dominance ar score-e nai (boro red body chhoto green
        // buy candle-ke dhake SELL atke rakhto, ulta-tao hoto).
        // Dan dike weight bare (0.70^dure) — sesh column 1.0,
        // bam diker purano column pray 0.02. Dui dike soman.
        val binWeights = DoubleArray(bins) { bin ->
            Math.pow(0.70, (bins - 1 - bin).toDouble())
        }
        var binWeighted = 0.0
        var binWeightSum = 0.0
        for (bin in 0 until bins) {
            val bias = binBias(bin) ?: continue
            binWeighted += bias * binWeights[bin]
            binWeightSum += binWeights[bin]
        }
        val columnScore = if (binWeightSum > 0) {
            binWeighted / binWeightSum
        } else dominance.toDouble()
        // v3.0: recentBias ekhon score-eo (age sudhu note-e chilo)
        val chartScore = (columnScore * 0.55 + recentBias * 0.30 +
            slopeScore * 0.15)
            .toInt().coerceIn(-100, 100)

        val note = buildString {
            append(
                when {
                    greenShare >= 58 -> "Chart: green candle beshi ($greenShare%)"
                    redShare >= 58 -> "Chart: red candle beshi ($redShare%)"
                    else -> "Chart: green/red pray soman (green $greenShare%)"
                }
            )
            append(
                when {
                    recentBias >= 25 -> ", recent candle upor dike"
                    recentBias <= -25 -> ", recent candle niche dike"
                    else -> ", recent candle clear na"
                }
            )
            append(
                when {
                    slopeScore >= 25 -> ", trend slope upor"
                    slopeScore <= -25 -> ", trend slope niche"
                    else -> ", trend flat"
                }
            )
            append("।")
        }
        return ScreenChartAnalysis(
            chartScore = chartScore,
            greenSharePct = greenShare,
            redSharePct = redShare,
            recentBias = recentBias,
            slopeScore = slopeScore,
            detectedAsset = null,
            detectedTimeframe = null,
            detectedPriceText = null,
            noteBangla = note
        )
    }

    /**
     * OCR text theke pair/timeframe/OTC/price khuje ber kora (v1.8).
     * EUR/USD, EURUSD OTC, BTCUSDT, XAU/USD — sob format normalize hoy.
     */
    fun parseOcr(
        text: String,
        base: ScreenChartAnalysis
    ): ScreenChartAnalysis {
        val detection = OcrPairParser.parse(text)
        val asset = detection.asset
        val timeframe = detection.expiry?.label?.uppercase()
        val price = detection.priceText
        val extra = buildString {
            if (asset != null) append(" Screen-e pair: ${asset.label}।")
            if (detection.isOtc != null) {
                append(if (detection.isOtc) " OTC।" else " Live।")
            }
            if (timeframe != null) append(" Timeframe: $timeframe।")
            if (price != null) append(" Price text: $price।")
            if (asset == null) {
                append(" Screen-e pair pora jayni — ager select kora pair diye scan hobe।")
            }
        }
        return base.copy(
            detectedAsset = asset,
            detectedTimeframe = timeframe,
            detectedPriceText = price,
            noteBangla = base.noteBangla + extra,
            detectedExpiry = detection.expiry,
            detectedIsOtc = detection.isOtc,
            detectedPayoutPct = parsePayoutPct(text)
        )
    }

    /** OCR text theke payout %: bonus/deposit line bad diye
     *  sesher plausible % (5..98) - Quotex-e payout asset-er
     *  pashe niche thake. Na mille null (fake na). */
    fun parsePayoutPct(text: String): Double? {
        val re = Regex("(\\d{1,3}(?:\\.\\d+)?)\\s*%")
        var found: Double? = null
        for (line in text.lines()) {
            val low = line.lowercase()
            if ("bonus" in low || "deposit" in low) continue
            for (m in re.findAll(line)) {
                val v = m.groupValues[1].toDoubleOrNull() ?: continue
                if (v in 5.0..98.0) found = v
            }
        }
        return found
    }
}

data class CombinedVerdict(
    /** Take gate signal (Sure >= threshold holei CALL/PUT). */
    val signal: QuotexSignal,
    val confidencePct: Int,
    val combinedScore: Int,
    val noteBangla: String,
    val waitReasonBangla: String? = null,
    /** v2.5 direction: score diye BUY/SELL/CENTER (card-e eta). */
    val directionSignal: QuotexSignal = QuotexSignal.WAIT,
    val grade: String = "C"
)

/**
 * Floating scan Auto Decision: indicator engine + chart
 * (screen scan thakle seta, na thakle candle chart structure).
 * TradingView widget theke programmatic indicator pora jay na —
 * decision real server data hisab thekei ase, fake na.
 */
fun combineVerdict(
    analysis: QuotexAnalysis,
    chart: ScreenChartAnalysis?,
    highSureMode: Boolean = false,
    highSureThreshold: Int = 62,
    strongSignalMode: Boolean = true
): CombinedVerdict {
    // v2.6 BORO fix: screen chart pora na gele (chat/other screen,
    // candle clear na) chartScore 0 hoto, ar seta 40-50% weight-e
    // indicator score-ke CENTER-er dike tene namato — BUY/SELL
    // hariye jeto (real audit: zero-chart-e CENTER 939/2381,
    // asol chart score-e 661). Ekhon unreadable screen chart hole
    // candle chart structure score-i use hobe, 0 diye dilution na.
    val screenReadable = chart != null &&
        (chart.greenSharePct + chart.redSharePct) > 0
    val chartScore = if (screenReadable) chart!!.chartScore
        else analysis.chartScore
    val decision = autoDecision(
        indicatorScore = analysis.indicatorScore,
        chartScore = chartScore,
        forceWaitReason = analysis.dailyLockReason
            ?: analysis.dailyTargetReason
            ?: analysis.newsWarning
            ?: analysis.lossCooldownReason
            ?: analysis.pairPauseReason
            ?: analysis.dataBlockerReason
            ?: analysis.htfBlockerReason
            ?: analysis.streakGuardReason
            ?: analysis.payoutWarning
            ?: analysis.noTradeReason,
        highSureMode = highSureMode,
        highSureThreshold = highSureThreshold,
        // OTC-te chart scan-e beshi weight (Quotex-er nijer price
        // chart-ei dekha jay, external data alada hote pare)
        // v2.9: screen chart pora gele seta samner asol chart —
        // Live holeo kompokkhe 0.5 weight, na hole external data
        // (Yahoo) purano direction-e atke thake ar Quotex chart-e
        // buy candle holeo BUY ase na. Dui dike soman.
        chartWeight = when {
            analysis.weekendModeActive -> 0.55
            analysis.isOtc -> 0.5
            screenReadable -> 0.5
            else -> 0.4
        },
        // v3.1: screen chart pora gele samner sesh candle-i flip
        // (lal candle = SELL dike, green = BUY dike); na pora
        // gele live candle-er flip. Strong score atke thakbe na.
        recentFlipScore = if (screenReadable) chart!!.recentBias
            else analysis.recentFlipScore,
        strongSignalMode = strongSignalMode,
        confirmation = StrongFilter.confirmation(
            analysis.reasons,
            when {
                analysis.indicatorScore > 0 -> 1
                analysis.indicatorScore < 0 -> -1
                else -> 0
            },
            chartScore = chartScore,
            mtfAgree = analysis.mtfNote?.let {
                it.contains("confluence ache") ||
                    it.contains("ek dike")
            }
        )
    )
    val note = when {
        chart == null ->
            "Auto Decision: indicator + chart structure miliye. " +
                decision.breakdownBangla
        decision.conflict ->
            "⚠ Screen chart ar indicator ulta bolche — confidence kom. " +
                decision.breakdownBangla
        else ->
            "Auto Decision: screen chart + live indicator (TradingView " +
                "chart-er underlying market data diye hisab; widget theke " +
                "data pora jay na) miliye ek decision. " +
                decision.breakdownBangla
    }
    return CombinedVerdict(
        signal = decision.signal,
        confidencePct = decision.confidencePct,
        combinedScore = decision.finalScore,
        noteBangla = note,
        waitReasonBangla = decision.waitReasonBangla,
        directionSignal = decision.directionSignal,
        grade = decision.grade
    )
}
