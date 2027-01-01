package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QuantSnapshot
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanVector
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun Sparkline(
    values: List<Double>,
    emaValues: List<Double> = emptyList(),
    lineColor: Color = CyanVector,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val minV = values.min()
        val maxV = values.max()
        val range = max(maxV - minV, 1e-9)
        fun x(i: Int) = size.width * i / (values.size - 1)
        fun y(v: Double) = (size.height - ((v - minV) / range * size.height).toFloat())
            .coerceIn(2f, size.height - 2f)

        // fill
        val fillPath = Path().apply {
            moveTo(0f, size.height)
            values.forEachIndexed { i, v -> lineTo(x(i), y(v)) }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(fillPath, lineColor.copy(alpha = 0.14f))
        // EMA
        if (emaValues.size == values.size) {
            val emaPath = Path().apply {
                emaValues.forEachIndexed { i, v ->
                    if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v))
                }
            }
            drawPath(emaPath, AmberNeutral.copy(alpha = 0.8f), style = Stroke(1.5f))
        }
        val linePath = Path().apply {
            values.forEachIndexed { i, v ->
                if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v))
            }
        }
        drawPath(linePath, lineColor, style = Stroke(2.5f))
        drawCircle(lineColor, radius = 4f, center = Offset(size.width - 2f, y(values.last())))
    }
}

@Composable
fun InteractiveCandleChart(
    snapshot: QuantSnapshot,
    showCandles: Boolean,
    showEma: Boolean,
    showBollinger: Boolean,
    modifier: Modifier = Modifier
) {
    var scrubIndex by remember(snapshot.pair, snapshot.timeframe) {
        mutableStateOf(snapshot.candles.lastIndex)
    }
    val candles = snapshot.candles
    val active = candles.getOrNull(scrubIndex.coerceIn(0, max(0, candles.lastIndex)))

    Column(modifier = modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(240.dp)
                .pointerInput(candles.size) {
                    detectTapGestures { offset ->
                        if (candles.isNotEmpty()) {
                            scrubIndex = (offset.x / size.width * candles.size)
                                .toInt().coerceIn(0, candles.lastIndex)
                        }
                    }
                }
                .pointerInput(candles.size) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        if (candles.isNotEmpty()) {
                            scrubIndex = (change.position.x / size.width * candles.size)
                                .toInt().coerceIn(0, candles.lastIndex)
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                if (candles.size < 2) return@Canvas
                var minV = candles.minOf { it.low }
                var maxV = candles.maxOf { it.high }
                if (showBollinger) {
                    minV = min(minV, snapshot.bbLowerSeries.minOrNull() ?: minV)
                    maxV = max(maxV, snapshot.bbUpperSeries.maxOrNull() ?: maxV)
                }
                val pad = (maxV - minV) * 0.06 + 1e-9
                minV -= pad; maxV += pad
                val range = maxV - minV
                fun y(v: Double) = (size.height - ((v - minV) / range * size.height).toFloat())
                fun x(i: Int) = size.width * (i + 0.5f) / candles.size

                // grid
                repeat(4) { g ->
                    val gy = size.height * (g + 1) / 5f
                    drawLine(BorderSubtle.copy(alpha = 0.5f), Offset(0f, gy), Offset(size.width, gy), 1f)
                }

                if (showCandles) {
                    val bodyW = max(2f, size.width / candles.size * 0.62f)
                    candles.forEachIndexed { i, c ->
                        val up = c.close >= c.open
                        val color = if (up) EmeraldBull else CrimsonBear
                        drawLine(color, Offset(x(i), y(c.high)), Offset(x(i), y(c.low)), 1.4f)
                        val top = y(max(c.open, c.close))
                        val bottom = y(min(c.open, c.close))
                        drawRect(
                            color,
                            topLeft = Offset(x(i) - bodyW / 2, top),
                            size = Size(bodyW, max(1.5f, bottom - top))
                        )
                    }
                } else {
                    val closes = candles.map { it.close }
                    val path = Path().apply {
                        closes.forEachIndexed { i, v ->
                            if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v))
                        }
                    }
                    drawPath(path, CyanVector, style = Stroke(2.5f))
                }

                if (showBollinger) {
                    listOf(snapshot.bbUpperSeries, snapshot.bbLowerSeries).forEach { series ->
                        if (series.size == candles.size) {
                            val path = Path().apply {
                                series.forEachIndexed { i, v ->
                                    if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v))
                                }
                            }
                            drawPath(path, CyanVector.copy(alpha = 0.45f), style = Stroke(1.4f))
                        }
                    }
                }
                if (showEma) {
                    listOf(
                        snapshot.emaFastSeries to AmberNeutral,
                        snapshot.emaSlowSeries to Color(0xFFB388FF)
                    ).forEach { (series, color) ->
                        if (series.size == candles.size) {
                            val path = Path().apply {
                                series.forEachIndexed { i, v ->
                                    if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v))
                                }
                            }
                            drawPath(path, color, style = Stroke(1.8f))
                        }
                    }
                }
                // Buy/Sell markers: EMA fast/slow cross point-e triangle
                if (snapshot.emaFastSeries.size == candles.size &&
                    snapshot.emaSlowSeries.size == candles.size
                ) {
                    for (i in 1 until candles.size) {
                        val prevDiff = snapshot.emaFastSeries[i - 1] -
                            snapshot.emaSlowSeries[i - 1]
                        val diff = snapshot.emaFastSeries[i] - snapshot.emaSlowSeries[i]
                        val buyCross = prevDiff <= 0 && diff > 0
                        val sellCross = prevDiff >= 0 && diff < 0
                        if (buyCross) {
                            val cx = x(i)
                            val cy = y(candles[i].low) + 14f
                            val tri = Path().apply {
                                moveTo(cx, cy - 8f)
                                lineTo(cx - 6f, cy + 4f)
                                lineTo(cx + 6f, cy + 4f)
                                close()
                            }
                            drawPath(tri, EmeraldBull)
                        } else if (sellCross) {
                            val cx = x(i)
                            val cy = y(candles[i].high) - 14f
                            val tri = Path().apply {
                                moveTo(cx, cy + 8f)
                                lineTo(cx - 6f, cy - 4f)
                                lineTo(cx + 6f, cy - 4f)
                                close()
                            }
                            drawPath(tri, CrimsonBear)
                        }
                    }
                }
                // Live price line (last candle close)
                val liveY = y(candles.last().close)
                var dashX = 0f
                while (dashX < size.width) {
                    drawLine(
                        CyanVector.copy(alpha = 0.65f),
                        Offset(dashX, liveY),
                        Offset(minOf(dashX + 10f, size.width), liveY),
                        1.2f
                    )
                    dashX += 18f
                }
                // scrub line
                val sx = x(scrubIndex.coerceIn(0, candles.lastIndex))
                drawLine(
                    TextPrimary.copy(alpha = 0.55f),
                    Offset(sx, 0f), Offset(sx, size.height), 1.2f
                )
            }
        }
        if (active != null) {
            val timeFmt = remember { SimpleDateFormat("MMM d HH:mm", Locale.US) }
            Text(
                text = "${timeFmt.format(Date(active.timestampSec * 1000))}  " +
                    "O ${snapshot.pair.fmtPrice(active.open)}  " +
                    "H ${snapshot.pair.fmtPrice(active.high)}  " +
                    "L ${snapshot.pair.fmtPrice(active.low)}  " +
                    "C ${snapshot.pair.fmtPrice(active.close)}",
                color = TextMuted,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
fun SignalGaugeArc(score: Int, modifier: Modifier = Modifier) {
    val color = when {
        score >= 20 -> EmeraldBull
        score <= -20 -> CrimsonBear
        else -> AmberNeutral
    }
    Box(modifier = modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 14f
            val arcSize = Size(size.width - stroke, size.height * 2 - stroke)
            val topLeft = Offset(stroke / 2, stroke / 2)
            drawArc(
                color = BorderSubtle,
                startAngle = 180f, sweepAngle = 180f, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(stroke)
            )
            val fraction = ((score + 100) / 200f).coerceIn(0f, 1f)
            drawArc(
                color = color,
                startAngle = 180f, sweepAngle = 180f * fraction, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(stroke)
            )
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(top = 26.dp),
            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
        ) {
            Text(
                score.toString(), color = color, fontSize = 30.sp,
                fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold
            )
            Text("SCORE", color = TextMuted, fontSize = 10.sp, fontFamily = JetBrainsMonoFontFamily)
        }
    }
}

@Composable
fun RsiMeterBar(
    rsi: Double,
    oversold: Float,
    overbought: Float,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val h = size.height
            drawRect(CyanVector.copy(alpha = 0.5f), size = Size(size.width * oversold / 100f, h))
            drawRect(
                BorderSubtle,
                topLeft = Offset(size.width * oversold / 100f, 0f),
                size = Size(size.width * (overbought - oversold) / 100f, h)
            )
            drawRect(
                CrimsonBear.copy(alpha = 0.55f),
                topLeft = Offset(size.width * overbought / 100f, 0f),
                size = Size(size.width * (100f - overbought) / 100f, h)
            )
            val mx = (size.width * (rsi / 100.0)).toFloat().coerceIn(2f, size.width - 2f)
            drawLine(TextPrimary, Offset(mx, -2f), Offset(mx, h + 2f), 3f)
        }
        Text(
            "RSI ${"%.1f".format(rsi)}" + when {
                rsi >= overbought -> " · OVERBOUGHT"
                rsi <= oversold -> " · OVERSOLD"
                else -> " · NEUTRAL ZONE"
            },
            color = TextMuted, fontSize = 11.sp,
            fontFamily = JetBrainsMonoFontFamily,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
fun MacdHistogramChart(values: List<Double>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        if (values.isEmpty()) return@Canvas
        val shown = values.takeLast(60)
        val maxAbs = max(shown.maxOf { abs(it) }, 1e-9)
        val barW = size.width / shown.size
        val midY = size.height / 2f
        drawLine(BorderSubtle, Offset(0f, midY), Offset(size.width, midY), 1f)
        shown.forEachIndexed { i, v ->
            val h = (abs(v) / maxAbs * (size.height / 2f - 2f)).toFloat()
            val color = if (v >= 0) EmeraldBull else CrimsonBear
            drawRect(
                color.copy(alpha = 0.85f),
                topLeft = Offset(i * barW + 0.5f, if (v >= 0) midY - h else midY),
                size = Size(max(1f, barW - 1f), max(1f, h))
            )
        }
    }
}
