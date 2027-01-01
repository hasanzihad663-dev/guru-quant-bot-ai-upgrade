package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ConnectionStatus
import com.example.data.OverlayDisplayMode
import com.example.data.OverlaySettings
import com.example.data.QuantSnapshot
import com.example.data.SignalType
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CardSurface
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanVector
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

fun signalColor(signal: SignalType): Color = when (signal) {
    SignalType.STRONG_BUY, SignalType.BUY -> EmeraldBull
    SignalType.STRONG_SELL, SignalType.SELL -> CrimsonBear
    SignalType.NEUTRAL -> AmberNeutral
}

@Composable
fun QuantCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderSubtle,
    backgroundColor: Color = CardSurface,
    content: @Composable () -> Unit
) {
    // v1.7 premium polish: ager dark emerald/cyan design rekhei
    // gradient card + halka glow shadow + gradient border.
    val topColor = if (backgroundColor == CardSurface) CardElevated
    else backgroundColor
    Box(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(20.dp), clip = false, ambientColor = EmeraldBull.copy(alpha = 0.18f), spotColor = CyanVector.copy(alpha = 0.22f))
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(listOf(topColor, backgroundColor))
            )
            .border(
                1.dp,
                Brush.horizontalGradient(
                    listOf(
                        borderColor,
                        EmeraldBull.copy(alpha = 0.42f),
                        CyanVector.copy(alpha = 0.42f),
                        borderColor
                    )
                ),
                RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
    ) { content() }
}

@Composable
fun SignalBadge(signal: SignalType, compact: Boolean = false, modifier: Modifier = Modifier) {
    val color = signalColor(signal)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(color.copy(alpha = 0.22f), color.copy(alpha = 0.10f))
                )
            )
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
            .padding(horizontal = if (compact) 6.dp else 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = if (compact) signal.shortLabel else signal.label,
            color = color,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 10.sp else 12.sp,
            maxLines = 1, softWrap = false
        )
    }
}

@Composable
fun LivePulseDot(status: ConnectionStatus, modifier: Modifier = Modifier) {
    val color = when (status) {
        ConnectionStatus.LIVE -> EmeraldBull
        ConnectionStatus.CONNECTING -> CyanVector
        ConnectionStatus.DEGRADED -> AmberNeutral
        ConnectionStatus.ERROR -> CrimsonBear
    }
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(9.dp)
                .alpha(alpha)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = when (status) {
                ConnectionStatus.LIVE -> "LIVE"
                ConnectionStatus.CONNECTING -> "CONNECTING FEED"
                ConnectionStatus.DEGRADED -> "DEGRADED FEED"
                ConnectionStatus.ERROR -> "OFFLINE · RETRY"
            },
            color = color,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun OverlayMiniStat(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            label, color = TextMuted, fontSize = 10.sp,
            fontFamily = JetBrainsMonoFontFamily, maxLines = 1, softWrap = false
        )
        Text(
            value, color = valueColor, fontSize = 12.sp,
            fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis
        )
    }
}

/** In-app draggable floating preview — original FloatingOverlayPreviewWidget-er equivalent. */
@Composable
fun FloatingOverlayPreviewWidget(
    settings: OverlaySettings,
    snapshot: QuantSnapshot?,
    mode: OverlayDisplayMode,
    draggable: Boolean,
    onToggleExpand: () -> Unit,
    onCyclePair: (Int) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var expanded by remember { mutableStateOf(mode == OverlayDisplayMode.EXPANDED) }
    val density = LocalDensity.current
    val scale = settings.bubbleScale.coerceIn(0.7f, 1.5f)

    val dragModifier = if (draggable) {
        Modifier.pointerInput(Unit) {
            detectDragGestures { change, drag ->
                change.consume()
                offsetX += drag.x
                offsetY += drag.y
            }
        }
    } else Modifier

    Box(
        modifier = modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .alpha(settings.bubbleOpacity.coerceIn(0.35f, 1f))
            .then(dragModifier)
    ) {
        if (!expanded && mode == OverlayDisplayMode.BUBBLE) {
            val color = snapshot?.let { signalColor(it.signal) } ?: CyanVector
            Box(
                modifier = Modifier
                    .size((64 * scale).dp)
                    .clip(CircleShape)
                    .background(CardElevated)
                    .border(2.dp, color, CircleShape)
                    .clickable { expanded = true; onToggleExpand() },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        settings.selectedPair.base,
                        color = TextPrimary, fontWeight = FontWeight.Bold,
                        fontFamily = SpaceGroteskFontFamily, fontSize = 13.sp
                    )
                    Text(
                        snapshot?.let { "Score ${it.score}" } ?: "Score --",
                        color = color, fontSize = 10.sp,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
            }
        } else {
            QuantCard(
                modifier = Modifier.width((250 * scale).dp),
                backgroundColor = CardElevated
            ) {
                Column {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "GURU Quant Bot · ${settings.timeframe.label}",
                                color = TextMuted, fontSize = 10.sp,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                            Text(
                                settings.selectedPair.label,
                                color = TextPrimary, fontWeight = FontWeight.Bold,
                                fontFamily = SpaceGroteskFontFamily, fontSize = 17.sp
                            )
                        }
                        Row {
                            IconButton(onClick = onRefresh, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Filled.Refresh, contentDescription = "Refresh preview",
                                    tint = CyanVector, modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Filled.Close, contentDescription = "Close overlay preview",
                                    tint = TextSecondary, modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            snapshot?.let { settings.selectedPair.fmtPrice(it.price) } ?: "--",
                            color = TextPrimary, fontSize = 20.sp,
                            fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold
                        )
                        if (settings.showDeltaOnPill) {
                            val delta = snapshot?.change24hPct ?: 0.0
                            Text(
                                snapshot?.formattedDelta ?: "--",
                                color = if (delta >= 0) EmeraldBull else CrimsonBear,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    if (snapshot != null) {
                        Sparkline(
                            values = snapshot.candles.map { it.close },
                            emaValues = snapshot.emaFastSeries,
                            lineColor = signalColor(snapshot.signal),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SignalBadge(snapshot.signal, compact = true)
                            OverlayMiniStat(
                                "SCORE", snapshot.score.toString(),
                                signalColor(snapshot.signal)
                            )
                            OverlayMiniStat(
                                "RSI", "%.1f".format(snapshot.rsi14),
                                if (snapshot.rsi14 >= 70 || snapshot.rsi14 <= 30)
                                    AmberNeutral else TextPrimary
                            )
                        }
                    } else {
                        Text("Syncing live feed…", color = TextMuted, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "‹ Prev", color = CyanVector, fontSize = 12.sp,
                            modifier = Modifier.clickable { onCyclePair(-1) }
                        )
                        Text(
                            if (expanded) "Minimize" else "Expand",
                            color = CyanVector, fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                expanded = !expanded; onToggleExpand()
                            }
                        )
                        Text(
                            "Next ›", color = CyanVector, fontSize = 12.sp,
                            modifier = Modifier.clickable { onCyclePair(1) }
                        )
                    }
                }
            }
        }
    }
    // density reference rakha holo future dp conversion-er jonno
    @Suppress("UNUSED_EXPRESSION") density
}

/**
 * v1.7 Sentiment Meter bar: buyer (sobuj) / seller (lal) pressure
 * real candle hisab theke. buyPct null hole "data nai" — fake
 * 50/50 bar dekhano hoy na.
 */
@Composable
fun SentimentMeterBar(
    buyPct: Int?,
    noteBangla: String?,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        Text(
            "🌡 Sentiment Meter (live candle hisab)",
            color = TextPrimary, fontSize = 13.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        if (buyPct == null) {
            Text(
                "Sentiment data nai — candle kom ba market flat, " +
                    "fake percentage dekhano hobe na.",
                color = AmberNeutral, fontSize = 12.sp
            )
        } else {
            val sellPct = 100 - buyPct
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
            ) {
                Box(
                    Modifier
                        .weight(buyPct.coerceAtLeast(1).toFloat())
                        .height(14.dp)
                        .background(EmeraldBull)
                )
                Box(
                    Modifier
                        .weight(sellPct.coerceAtLeast(1).toFloat())
                        .height(14.dp)
                        .background(CrimsonBear)
                )
            }
            Spacer(Modifier.height(3.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "🟢 Buyer $buyPct%",
                    color = EmeraldBull, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Seller $sellPct% 🔴",
                    color = CrimsonBear, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (noteBangla != null) {
            Spacer(Modifier.height(2.dp))
            Text(noteBangla, color = TextMuted, fontSize = 11.sp)
        }
    }
}
