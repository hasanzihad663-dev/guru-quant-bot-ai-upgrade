package com.guru.quantbot.ai_upgrade.data

import com.google.gson.Gson
import com.google.gson.JsonArray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.Instant
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

data class RawCandle(
    val timestamp: Long,
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double,
    val volume: Double,
)

/**
 * Real keyless HTTPS Crypto Market Data & Technical Analysis Engine.
 * Fetches REAL live OHLCV candles from Binance public endpoints (no API key needed)
 * so GURU Quant Bot delivers genuine live Crypto analysis, MTF checks, and backtests
 * immediately after APK install — even before a backend server is deployed.
 *
 * Strictly NEVER invents prices or signals and NEVER claims the backend server is online.
 */
object DirectCryptoEngine {

    private val gson = Gson()
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val endpoints = listOf(
        "https://data-api.binance.vision",
        "https://api.binance.com",
    )

    suspend fun fetchKlines(symbol: String, timeframe: String, limit: Int = 220): ApiResult<Pair<List<RawCandle>, String>> =
        withContext(Dispatchers.IO) {
            val clean = symbol.uppercase().replace("/", "").replace("-", "").replace("_", "").trim()
            var lastErr = "Network unreachable"
            for (base in endpoints) {
                val url = "$base/api/v3/klines?symbol=$clean&interval=$timeframe&limit=${limit.coerceIn(60, 500)}"
                val req = Request.Builder().url(url).get().build()
                try {
                    http.newCall(req).execute().use { resp ->
                        if (resp.code == 400) {
                            return@withContext ApiResult.Error("Invalid crypto symbol or timeframe: $clean ($timeframe)", 400)
                        }
                        if (!resp.isSuccessful) {
                            lastErr = "HTTP ${resp.code} from $base"
                            return@use
                        }
                        val body = resp.body?.string().orEmpty()
                        val arr = gson.fromJson(body, JsonArray::class.java)
                        if (arr == null || arr.size() == 0) {
                            lastErr = "Empty candles from $base"
                            return@use
                        }
                        val candles = ArrayList<RawCandle>(arr.size())
                        for (i in 0 until arr.size()) {
                            val row = arr[i].asJsonArray
                            candles.add(
                                RawCandle(
                                    timestamp = row[0].asLong,
                                    open = row[1].asString.toDouble(),
                                    high = row[2].asString.toDouble(),
                                    low = row[3].asString.toDouble(),
                                    close = row[4].asString.toDouble(),
                                    volume = row[5].asString.toDouble(),
                                )
                            )
                        }
                        return@withContext ApiResult.Success(Pair(candles, "binance_direct:$base"))
                    }
                } catch (e: Exception) {
                    lastErr = e.message ?: e.javaClass.simpleName
                }
            }
            ApiResult.Error("Could not reach live crypto market data for $clean ($lastErr).")
        }

    suspend fun analyzeLive(symbol: String, timeframe: String): ApiResult<SignalDto> {
        return when (val res = fetchKlines(symbol, timeframe, 220)) {
            is ApiResult.Success -> ApiResult.Success(analyzeCandles(res.data.first, symbol, timeframe, res.data.second))
            is ApiResult.Error -> res
        }
    }

    suspend fun analyzeMultiTimeframe(symbol: String): ApiResult<MultiTimeframeResponse> {
        val tfs = listOf("15m", "1h", "4h")
        val results = mutableListOf<SignalDto>()
        for (tf in tfs) {
            when (val r = analyzeLive(symbol, tf)) {
                is ApiResult.Success -> results.add(r.data)
                is ApiResult.Error -> return ApiResult.Error("[$tf] ${r.message}")
            }
        }
        val buys = results.filter { it.action == "BUY" }
        val sells = results.filter { it.action == "SELL" }
        val waits = results.filter { it.action == "WAIT" }
        val (action, conf, summary) = when {
            buys.size >= 2 && sells.isEmpty() -> Triple("BUY", buys.map { it.confidence }.average(), "Bullish alignment: ${buys.size}/3 timeframes signal BUY (${waits.size} WAIT).")
            sells.size >= 2 && buys.isEmpty() -> Triple("SELL", sells.map { it.confidence }.average(), "Bearish alignment: ${sells.size}/3 timeframes signal SELL (${waits.size} WAIT).")
            else -> Triple("WAIT", results.maxOf { it.confidence }, "Mixed timeframes: ${buys.size} BUY, ${sells.size} SELL, ${waits.size} WAIT.")
        }
        return ApiResult.Success(
            MultiTimeframeResponse(
                symbol = symbol.uppercase(),
                assetClass = "crypto",
                consensusAction = action,
                consensusConfidence = (conf * 10).roundToLong() / 10.0,
                alignmentSummary = summary,
                timeframeResults = results,
            )
        )
    }

    suspend fun runBacktestLive(symbol: String, timeframe: String, strategy: String, initialCapital: Double): ApiResult<BacktestResponse> {
        val klines = when (val res = fetchKlines(symbol, timeframe, 300)) {
            is ApiResult.Success -> res.data
            is ApiResult.Error -> return res
        }
        val candles = klines.first
        val provider = klines.second
        if (candles.size < 80) return ApiResult.Error("Not enough candles for backtest (${candles.size}).")

        val closes = candles.map { it.close }
        val e9 = ema(closes, 9)
        val e21 = ema(closes, 21)
        val e50 = ema(closes, 50)
        val rsi = rsi(closes, 14)
        val (_, _, macdHist) = macd(closes)
        val atr = atr(candles, 14)

        var equity = initialCapital
        var peak = initialCapital
        var maxDd = 0.0
        var wins = 0
        var losses = 0
        var grossProfit = 0.0
        var grossLoss = 0.0
        val feeRate = 0.0005

        var posDir: String? = null
        var posEntry = 0.0
        var posSl = 0.0
        var posTp = 0.0
        var posQty = 0.0

        for (i in 55 until candles.size) {
            val bar = candles[i]
            if (posDir != null) {
                var exitPrice: Double? = null
                if (posDir == "BUY") {
                    if (bar.low <= posSl) exitPrice = posSl
                    else if (bar.high >= posTp) exitPrice = posTp
                } else {
                    if (bar.high >= posSl) exitPrice = posSl
                    else if (bar.low <= posTp) exitPrice = posTp
                }
                if (exitPrice != null) {
                    val gross = if (posDir == "BUY") (exitPrice - posEntry) * posQty else (posEntry - exitPrice) * posQty
                    val fees = (posEntry * posQty + exitPrice * posQty) * feeRate
                    val net = gross - fees
                    equity += net
                    if (equity > peak) peak = equity
                    if (peak > 0) maxDd = max(maxDd, ((peak - equity) / peak) * 100.0)
                    if (net > 0) { wins++; grossProfit += net } else { losses++; grossLoss += abs(net) }
                    posDir = null
                }
                continue
            }

            val c9 = e9[i] ?: continue
            val c21 = e21[i] ?: continue
            val c50 = e50[i] ?: continue
            val p9 = e9[i - 1] ?: continue
            val p21 = e21[i - 1] ?: continue
            val a = atr[i] ?: continue
            if (a <= 0) continue

            val dir: String? = if (strategy == "ema_crossover") {
                when {
                    p9 <= p21 && c9 > c21 -> "BUY"
                    p9 >= p21 && c9 < c21 -> "SELL"
                    else -> null
                }
            } else {
                val r = rsi[i] ?: continue
                val mh = macdHist[i] ?: continue
                val mhp = macdHist[i - 1] ?: continue
                when {
                    c9 > c21 && c21 > c50 && r in 45.0..68.0 && mh > 0 && mh >= mhp -> "BUY"
                    c9 < c21 && c21 < c50 && r in 32.0..55.0 && mh < 0 && mh <= mhp -> "SELL"
                    else -> null
                }
            }
            if (dir != null && equity > 0) {
                posDir = dir
                posEntry = bar.close
                val slDist = 1.5 * a
                posQty = (equity * 0.01) / slDist
                if (dir == "BUY") { posSl = posEntry - slDist; posTp = posEntry + 2.2 * slDist }
                else { posSl = posEntry + slDist; posTp = posEntry - 2.2 * slDist }
            }
        }

        val totalTrades = wins + losses
        val pf = if (grossLoss > 0) grossProfit / grossLoss else if (grossProfit > 0) 99.9 else 0.0
        val winRate = if (totalTrades > 0) (wins.toDouble() / totalTrades) * 100.0 else 0.0
        val retPct = ((equity - initialCapital) / initialCapital) * 100.0

        return ApiResult.Success(
            BacktestResponse(
                id = UUID.randomUUID().toString(),
                symbol = symbol.uppercase(),
                assetClass = "crypto",
                timeframe = timeframe,
                strategy = strategy,
                provider = provider,
                barsTested = candles.size - 55,
                initialCapital = initialCapital,
                finalEquity = equity,
                totalReturnPct = retPct,
                winRatePct = winRate,
                totalTrades = totalTrades,
                winningTrades = wins,
                losingTrades = losses,
                maxDrawdownPct = maxDd,
                profitFactor = pf,
            )
        )
    }

    private fun roundTo(v: Double, decimals: Int): Double {
        var f = 1.0
        repeat(decimals) { f *= 10.0 }
        return (v * f).roundToLong() / f
    }

    private fun ema(values: List<Double>, period: Int): List<Double?> {
        val out = MutableList<Double?>(values.size) { null }
        if (values.size < period) return out
        val k = 2.0 / (period + 1.0)
        var prev = values.take(period).average()
        out[period - 1] = prev
        for (i in period until values.size) {
            prev = (values[i] - prev) * k + prev
            out[i] = prev
        }
        return out
    }

    private fun rsi(closes: List<Double>, period: Int): List<Double?> {
        val out = MutableList<Double?>(closes.size) { null }
        if (closes.size <= period) return out
        var gSum = 0.0
        var lSum = 0.0
        for (i in 1..period) {
            val d = closes[i] - closes[i - 1]
            if (d > 0) gSum += d else lSum += -d
        }
        var avgG = gSum / period
        var avgL = lSum / period
        out[period] = if (avgL == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgG / avgL))
        for (i in period + 1 until closes.size) {
            val d = closes[i] - closes[i - 1]
            avgG = (avgG * (period - 1) + max(d, 0.0)) / period
            avgL = (avgL * (period - 1) + max(-d, 0.0)) / period
            out[i] = if (avgL == 0.0) 100.0 else 100.0 - (100.0 / (1.0 + avgG / avgL))
        }
        return out
    }

    private fun macd(closes: List<Double>): Triple<List<Double?>, List<Double?>, List<Double?>> {
        val f = ema(closes, 12)
        val s = ema(closes, 26)
        val line = MutableList<Double?>(closes.size) { null }
        val vals = mutableListOf<Double>()
        val idxs = mutableListOf<Int>()
        for (i in closes.indices) {
            if (f[i] != null && s[i] != null) {
                val v = f[i]!! - s[i]!!
                line[i] = v; vals.add(v); idxs.add(i)
            }
        }
        val sig = MutableList<Double?>(closes.size) { null }
        val hist = MutableList<Double?>(closes.size) { null }
        val sigCompact = ema(vals, 9)
        for (p in idxs.indices) {
            val sv = sigCompact[p]
            val oi = idxs[p]
            if (sv != null && line[oi] != null) {
                sig[oi] = sv
                hist[oi] = line[oi]!! - sv
            }
        }
        return Triple(line, sig, hist)
    }

    private fun atr(candles: List<RawCandle>, period: Int): List<Double?> {
        val out = MutableList<Double?>(candles.size) { null }
        if (candles.size <= period) return out
        val trs = ArrayList<Double>(candles.size - 1)
        for (i in 1 until candles.size) {
            val c = candles[i]
            val pc = candles[i - 1].close
            trs.add(max(c.high - c.low, max(abs(c.high - pc), abs(c.low - pc))))
        }
        var prev = trs.take(period).average()
        out[period] = prev
        for (i in period until trs.size) {
            prev = (prev * (period - 1) + trs[i]) / period
            out[i + 1] = prev
        }
        return out
    }

    private fun detectPatterns(candles: List<RawCandle>): List<String> {
        if (candles.size < 3) return emptyList()
        val c3 = candles[candles.size - 3]
        val c2 = candles[candles.size - 2]
        val c1 = candles[candles.size - 1]
        fun body(c: RawCandle) = abs(c.close - c.open)
        fun rng(c: RawCandle) = max(c.high - c.low, 1e-12)
        val out = mutableListOf<String>()
        if (body(c1) / rng(c1) <= 0.1) out.add("Doji")
        if (min(c1.open, c1.close) - c1.low >= 2 * max(body(c1), rng(c1) * 0.05) && c1.high - max(c1.open, c1.close) <= 0.25 * rng(c1)) {
            out.add("Hammer (Bullish Pin Bar)")
        }
        if (c1.high - max(c1.open, c1.close) >= 2 * max(body(c1), rng(c1) * 0.05) && min(c1.open, c1.close) - c1.low <= 0.25 * rng(c1)) {
            out.add("Shooting Star (Bearish Pin Bar)")
        }
        if (c2.close < c2.open && c1.close > c1.open && c1.open <= c2.close && c1.close >= c2.open && body(c1) > body(c2)) out.add("Bullish Engulfing")
        if (c2.close > c2.open && c1.close < c1.open && c1.open >= c2.close && c1.close <= c2.open && body(c1) > body(c2)) out.add("Bearish Engulfing")
        if (c1.high < c2.high && c1.low > c2.low) out.add("Inside Bar")
        if (c3.close < c3.open && body(c2) / rng(c2) <= 0.35 && c1.close > c1.open && c1.close >= (c3.open + c3.close) / 2.0) out.add("Morning Star")
        if (c3.close > c3.open && body(c2) / rng(c2) <= 0.35 && c1.close < c1.open && c1.close <= (c3.open + c3.close) / 2.0) out.add("Evening Star")
        return out
    }

    private fun analyzeCandles(candles: List<RawCandle>, symbol: String, timeframe: String, provider: String): SignalDto {
        val nowIso = Instant.now().toString()
        if (candles.size < 60) {
            return SignalDto(
                id = UUID.randomUUID().toString(),
                source = "direct_live",
                assetClass = "crypto",
                symbol = symbol.uppercase(),
                timeframe = timeframe,
                action = "WAIT",
                confidence = 0.0,
                trend = "UNKNOWN",
                reasons = listOf("Insufficient live candles (${candles.size}; minimum 60 required)."),
                explanation = "Signal withheld (WAIT) due to insufficient history.",
                dataProvider = provider,
                signalTimestamp = nowIso,
            )
        }

        val closes = candles.map { it.close }
        val price = closes.last()
        val prec = when { price < 5 -> 6; price < 100 -> 4; else -> 2 }
        val e9 = ema(closes, 9).last()
        val e21 = ema(closes, 21).last()
        val e50 = ema(closes, 50).last()
        val e200 = ema(closes, 200).last()
        val rsiVal = rsi(closes, 14).last()
        val (_, _, histLine) = macd(closes)
        val mh = histLine.last()
        val mhp = histLine[histLine.size - 2]
        val atrVal = atr(candles, 14).last() ?: (price * 0.008)
        val patterns = detectPatterns(candles)

        // Swing S/R
        val subset = candles.takeLast(120)
        val lows = mutableListOf<Double>()
        val highs = mutableListOf<Double>()
        for (i in 3 until subset.size - 3) {
            if ((i - 3..i + 3).all { j -> j == i || subset[i].low <= subset[j].low }) lows.add(subset[i].low)
            if ((i - 3..i + 3).all { j -> j == i || subset[i].high >= subset[j].high }) highs.add(subset[i].high)
        }
        val supports = lows.filter { it < price }.sortedDescending().take(3).map { roundTo(it, prec) }
        val resistances = highs.filter { it > price }.sorted().take(3).map { roundTo(it, prec) }

        val trend = when {
            e9 != null && e21 != null && e50 != null && e200 != null && price > e9 && e9 > e21 && e21 > e50 && e50 > e200 -> "STRONG_UPTREND"
            e9 != null && e21 != null && e50 != null && e200 != null && price < e9 && e9 < e21 && e21 < e50 && e50 < e200 -> "STRONG_DOWNTREND"
            e9 != null && e21 != null && e50 != null && e9 > e21 && e21 > e50 -> "UPTREND"
            e9 != null && e21 != null && e50 != null && e9 < e21 && e21 < e50 -> "DOWNTREND"
            else -> "SIDEWAYS"
        }

        var bull = 0.0
        var bear = 0.0
        val reasons = mutableListOf<String>()

        when (trend) {
            "STRONG_UPTREND" -> { bull += 30; reasons.add("Strong Uptrend (Price > EMA9 > EMA21 > EMA50 > EMA200).") }
            "UPTREND" -> { bull += 22; reasons.add("Bullish EMA alignment (EMA9 > EMA21 > EMA50).") }
            "STRONG_DOWNTREND" -> { bear += 30; reasons.add("Strong Downtrend (Price < EMA9 < EMA21 < EMA50 < EMA200).") }
            "DOWNTREND" -> { bear += 22; reasons.add("Bearish EMA alignment (EMA9 < EMA21 < EMA50).") }
            else -> reasons.add("Mixed/sideways EMA structure.")
        }

        if (rsiVal != null) {
            when {
                rsiVal <= 30 -> { bull += 20; reasons.add("RSI(14) oversold at ${"%.2f".format(rsiVal)}.") }
                rsiVal in 45.0..65.0 -> { bull += 12; reasons.add("RSI(14) healthy bullish at ${"%.2f".format(rsiVal)}.") }
                rsiVal >= 70 -> { bear += 20; reasons.add("RSI(14) overbought at ${"%.2f".format(rsiVal)}.") }
                rsiVal in 35.0..55.0 -> { bear += 8; reasons.add("RSI(14) leans neutral/bearish at ${"%.2f".format(rsiVal)}.") }
            }
        }

        if (mh != null && mhp != null) {
            when {
                mh > 0 && mhp <= 0 -> { bull += 24; reasons.add("MACD bullish crossover above signal line.") }
                mh > 0 && mh > mhp -> { bull += 16; reasons.add("MACD histogram positive and expanding.") }
                mh < 0 && mhp >= 0 -> { bear += 24; reasons.add("MACD bearish crossover below signal line.") }
                mh < 0 && mh < mhp -> { bear += 16; reasons.add("MACD histogram negative and expanding.") }
            }
        }

        if (supports.isNotEmpty() && (price - supports[0]) / price in 0.0..0.012) {
            bull += 14; reasons.add("Price testing support zone near ${supports[0]}.")
        }
        if (resistances.isNotEmpty() && (resistances[0] - price) / price in 0.0..0.012) {
            bear += 14; reasons.add("Price approaching resistance zone near ${resistances[0]}.")
        }

        val bullPats = setOf("Hammer (Bullish Pin Bar)", "Bullish Engulfing", "Morning Star")
        val bearPats = setOf("Shooting Star (Bearish Pin Bar)", "Bearish Engulfing", "Evening Star")
        for (p in patterns) {
            when (p) {
                in bullPats -> { bull += 15; reasons.add("Bullish pattern: $p.") }
                in bearPats -> { bear += 15; reasons.add("Bearish pattern: $p.") }
                else -> reasons.add("Neutral pattern: $p.")
            }
        }

        val total = max(bull + bear, 1.0)
        val rawBull = min(95.0, (bull / total) * 100.0 * min(1.0, bull / 55.0))
        val rawBear = min(95.0, (bear / total) * 100.0 * min(1.0, bear / 55.0))
        val diff = bull - bear

        val action: String
        val confidence: Double
        val entry = roundTo(price, prec)
        var sl: Double? = null
        var tp: Double? = null
        val explanation: String

        if (diff >= 18 && rawBull >= 60.0) {
            action = "BUY"
            confidence = roundTo(rawBull, 1)
            sl = roundTo(price - 1.5 * atrVal, prec)
            tp = roundTo(entry + 2.2 * max(entry - sl, atrVal * 0.5), prec)
            explanation = "LIVE BUY setup on ${symbol.uppercase()} ($timeframe) — $confidence% confluence (R:R ~1:2.2)."
        } else if (diff <= -18 && rawBear >= 60.0) {
            action = "SELL"
            confidence = roundTo(rawBear, 1)
            sl = roundTo(price + 1.5 * atrVal, prec)
            tp = roundTo(entry - 2.2 * max(sl - entry, atrVal * 0.5), prec)
            explanation = "LIVE SELL setup on ${symbol.uppercase()} ($timeframe) — $confidence% confluence (R:R ~1:2.2)."
        } else {
            action = "WAIT"
            confidence = roundTo(max(rawBull, rawBear), 1)
            reasons.add("Confluence below 60% threshold or conflicting signals (bull=${bull.toInt()}, bear=${bear.toInt()}).")
            explanation = "WAIT on ${symbol.uppercase()} ($timeframe). Signals are mixed — avoid forcing an entry."
        }

        return SignalDto(
            id = UUID.randomUUID().toString(),
            source = "direct_live",
            assetClass = "crypto",
            symbol = symbol.uppercase(),
            timeframe = timeframe,
            action = action,
            confidence = confidence,
            entryPrice = entry,
            stopLoss = sl,
            takeProfit = tp,
            trend = trend,
            indicators = mapOf(
                "price" to entry,
                "rsi_14" to rsiVal?.let { roundTo(it, 2) },
                "macd_hist" to mh?.let { roundTo(it, max(prec, 4)) },
                "ema_9" to e9?.let { roundTo(it, prec) },
                "ema_21" to e21?.let { roundTo(it, prec) },
                "ema_50" to e50?.let { roundTo(it, prec) },
                "ema_200" to e200?.let { roundTo(it, prec) },
            ),
            patterns = patterns,
            supportLevels = supports,
            resistanceLevels = resistances,
            reasons = reasons,
            explanation = explanation,
            dataProvider = provider,
            signalTimestamp = nowIso,
        )
    }
}
