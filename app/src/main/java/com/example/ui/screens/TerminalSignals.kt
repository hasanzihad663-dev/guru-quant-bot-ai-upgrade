package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QuantSnapshot
import com.example.data.Timeframe
import com.example.data.TradingPair
import com.example.ui.QuantUiState
import com.example.ui.QuantViewModel
import com.example.ui.components.InteractiveCandleChart
import com.example.ui.components.LivePulseDot
import com.example.ui.components.MacdHistogramChart
import com.example.ui.components.QuantCard
import com.example.ui.components.RsiMeterBar
import com.example.ui.components.SignalBadge
import com.example.ui.components.SignalGaugeArc
import com.example.ui.components.Sparkline
import com.example.ui.components.signalColor
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanVector
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
private fun SectionTitle(title: String, subtitle: String? = null) {
    Column {
        Text(
            title, color = TextPrimary, fontSize = 20.sp,
            fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold
        )
        if (subtitle != null) {
            Text(subtitle, color = TextMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    QuantCard(modifier = modifier) {
        Column {
            Text(
                label, color = TextMuted, fontSize = 10.sp,
                fontFamily = JetBrainsMonoFontFamily,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                value, color = color, fontSize = 12.sp,
                fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold,
                maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PairTickerChip(
    pair: TradingPair,
    snapshot: QuantSnapshot?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val border = if (selected) CyanVector else BorderSubtle
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) CardElevated else Color.Transparent)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            pair.label, color = TextPrimary, fontWeight = FontWeight.Bold,
            fontFamily = SpaceGroteskFontFamily, fontSize = 13.sp
        )
        Text(
            snapshot?.let { pair.fmtPrice(it.price) } ?: "--",
            color = TextSecondary, fontSize = 11.sp, fontFamily = JetBrainsMonoFontFamily
        )
        Text(
            snapshot?.formattedDelta ?: "--",
            color = when {
                snapshot == null -> TextMuted
                snapshot.change24hPct >= 0 -> EmeraldBull
                else -> CrimsonBear
            },
            fontSize = 11.sp, fontFamily = JetBrainsMonoFontFamily
        )
    }
}

@Composable
fun TerminalScreen(state: QuantUiState, vm: QuantViewModel) {
    val settings = state.settings
    val snapshot = state.selectedSnapshot
    var showCandles by remember { mutableStateOf(true) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("Terminal", "Live quant analytics · ${settings.timeframe.label} · ${settings.selectedServer.label} ${state.liveStatus.label}")
            Row(verticalAlignment = Alignment.CenterVertically) {
                LivePulseDot(state.connectionStatus)
                IconButton(onClick = { vm.refreshNow() }) {
                    if (state.isRefreshing) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = CyanVector)
                    } else {
                        Icon(
                            Icons.Filled.Refresh, contentDescription = "Refresh market",
                            tint = CyanVector
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TradingPair.entries.forEach { pair ->
                PairTickerChip(
                    pair = pair,
                    snapshot = state.snapshots[pair],
                    selected = pair == settings.selectedPair,
                    onClick = { vm.selectPair(pair) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Timeframe.entries.forEach { tf ->
                FilterChip(
                    selected = tf == settings.timeframe,
                    onClick = { vm.setTimeframe(tf) },
                    label = { Text(tf.label) }
                )
            }
        }
        Spacer(Modifier.height(14.dp))

        if (snapshot == null) {
            QuantCard(Modifier.fillMaxWidth()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (state.connectionStatus.name == "ERROR") {
                        Text(
                            "Unable to reach live market feeds. Check internet connectivity.",
                            color = CrimsonBear
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(onClick = { vm.refreshNow() }) { Text("Retry Feed") }
                    } else {
                        CircularProgressIndicator(color = CyanVector)
                        Spacer(Modifier.height(8.dp))
                        Text("Scanning live pairs…", color = TextMuted)
                    }
                }
            }
            return@Column
        }

        // Price header
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${settings.selectedPair.displayName} · ${settings.selectedPair.label}",
                            color = TextMuted, fontSize = 12.sp
                        )
                        Text(
                            settings.selectedPair.fmtPrice(snapshot.price),
                            color = TextPrimary, fontSize = 32.sp,
                            fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${snapshot.formattedDelta} (24h) · ${snapshot.dataSource}",
                            color = if (snapshot.change24hPct >= 0) EmeraldBull else CrimsonBear,
                            fontSize = 12.sp, fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        SignalGaugeArc(
                            score = snapshot.score,
                            modifier = Modifier
                                .width(130.dp)
                                .height(78.dp)
                        )
                        SignalBadge(snapshot.signal)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox(
                        "24H HIGH", settings.selectedPair.fmtPrice(snapshot.high24h),
                        EmeraldBull, Modifier.weight(1f)
                    )
                    StatBox(
                        "24H LOW", settings.selectedPair.fmtPrice(snapshot.low24h),
                        CrimsonBear, Modifier.weight(1f)
                    )
                    StatBox(
                        "VOLUME 24H", "%,.0f".format(snapshot.volume24h),
                        TextPrimary, Modifier.weight(1f)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // v1.7 Sentiment Meter live: snapshot candle theke hisab,
        // notun candle ele nijei update hoy (polling/live feed)
        QuantCard(Modifier.fillMaxWidth()) {
            val sentiment = com.example.data.SentimentMeter
                .compute(snapshot.candles)
            com.example.ui.components.SentimentMeterBar(
                buyPct = sentiment.buyPct,
                noteBangla = sentiment.noteBangla +
                    " Live data update hole meter-o update hobe."
            )
        }
        Spacer(Modifier.height(12.dp))

        // Chart
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "INTERACTIVE STAGE · DRAG OR TAP",
                        color = TextMuted, fontSize = 10.sp,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = showCandles,
                            onClick = { showCandles = true },
                            label = { Text("Candles", fontSize = 11.sp) }
                        )
                        FilterChip(
                            selected = !showCandles,
                            onClick = { showCandles = false },
                            label = { Text("Line", fontSize = 11.sp) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = settings.showEmaOverlay,
                        onClick = { vm.toggleEmaOverlay(!settings.showEmaOverlay) },
                        label = { Text("EMA", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = settings.showBollingerOverlay,
                        onClick = { vm.toggleBollingerOverlay(!settings.showBollingerOverlay) },
                        label = { Text("BB(20)", fontSize = 11.sp) }
                    )
                }
                InteractiveCandleChart(
                    snapshot = snapshot,
                    showCandles = showCandles,
                    showEma = settings.showEmaOverlay,
                    showBollinger = settings.showBollingerOverlay
                )
                Text(
                    "Drag chart to inspect OHLC · Source: ${snapshot.dataSource}",
                    color = TextMuted, fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // Indicators
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "Quant Engine Rationale", color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox(
                        "EMA CROSS", snapshot.emaCrossState,
                        signalColor(snapshot.signal), Modifier.weight(1.4f)
                    )
                    StatBox(
                        "EMA Δ", "%+.2f%%".format(snapshot.emaSpreadPct),
                        TextPrimary, Modifier.weight(1f)
                    )
                    StatBox(
                        "BB %B", "%.2f".format(snapshot.bollingerPercentB),
                        CyanVector, Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(10.dp))
                RsiMeterBar(
                    rsi = snapshot.rsi14,
                    oversold = settings.quantConfig.rsiOversold,
                    overbought = settings.quantConfig.rsiOverbought
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "MACD HIST ${"%+.4f".format(snapshot.macdHistogram)} · " +
                        "MACD ${"%+.4f".format(snapshot.macdLine)} · " +
                        "Signal ${"%+.4f".format(snapshot.macdSignal)}",
                    color = TextSecondary, fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFontFamily
                )
                MacdHistogramChart(
                    values = snapshot.macdHistogramSeries,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                )
                Spacer(Modifier.height(8.dp))
                snapshot.reasons.forEach { reason ->
                    Text("• $reason", color = TextSecondary, fontSize = 13.sp)
                    Spacer(Modifier.height(3.dp))
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ATR levels
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "ATR Reference Levels (Educational)",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "VOLATILITY (ATR 14) ${settings.selectedPair.fmtPrice(snapshot.atr14)}" +
                        " · ATR % ${"%.2f".format(snapshot.atrPct)}%",
                    color = TextMuted, fontSize = 12.sp, fontFamily = JetBrainsMonoFontFamily
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatBox(
                        "Stop (1.5× ATR)",
                        settings.selectedPair.fmtPrice(snapshot.suggestedStopLoss),
                        CrimsonBear, Modifier.weight(1f)
                    )
                    StatBox(
                        "TP1 (2× ATR)",
                        settings.selectedPair.fmtPrice(snapshot.suggestedTakeProfit1),
                        EmeraldBull, Modifier.weight(1f)
                    )
                    StatBox(
                        "TP2 (3.5× ATR)",
                        settings.selectedPair.fmtPrice(snapshot.suggestedTakeProfit2),
                        EmeraldBull, Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Egula shudhu reference level, financial advice na. " +
                        "App theke kono order place hoy na.",
                    color = AmberNeutral, fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------------- Signals ----------------

enum class SignalFilter(val label: String) {
    ALL("All"), BULLISH("Bullish"), BEARISH("Bearish"), STRONG("Strong")
}

@Composable
private fun SummaryCounterCard(label: String, count: Int, accent: Color, modifier: Modifier = Modifier) {
    QuantCard(modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                count.toString(), color = accent, fontSize = 24.sp,
                fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold
            )
            Text(label, color = TextMuted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun ScannerPairCard(snapshot: QuantSnapshot, onClick: () -> Unit) {
    QuantCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        snapshot.pair.label, color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold, fontSize = 17.sp
                    )
                    Text(
                        snapshot.pair.displayName, color = TextMuted, fontSize = 11.sp
                    )
                }
                SignalBadge(snapshot.signal)
            }
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        snapshot.pair.fmtPrice(snapshot.price),
                        color = TextPrimary, fontSize = 18.sp,
                        fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold
                    )
                    Text(
                        snapshot.formattedDelta,
                        color = if (snapshot.change24hPct >= 0) EmeraldBull else CrimsonBear,
                        fontSize = 12.sp, fontFamily = JetBrainsMonoFontFamily
                    )
                }
                Sparkline(
                    values = snapshot.candles.map { it.close },
                    emaValues = snapshot.emaFastSeries,
                    lineColor = signalColor(snapshot.signal),
                    modifier = Modifier
                        .width(110.dp)
                        .height(40.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                RiskCol("SCORE", snapshot.score.toString(), signalColor(snapshot.signal))
                RiskCol("RSI", "%.1f".format(snapshot.rsi14), TextPrimary)
                RiskCol("EMA Δ", "%+.2f%%".format(snapshot.emaSpreadPct), TextPrimary)
                RiskCol("ATR %", "%.2f%%".format(snapshot.atrPct), AmberNeutral)
                RiskCol(
                    "RISK",
                    when {
                        snapshot.atrPct > 2.5 -> "HIGH"
                        snapshot.atrPct > 1.0 -> "MED"
                        else -> "LOW"
                    },
                    when {
                        snapshot.atrPct > 2.5 -> CrimsonBear
                        snapshot.atrPct > 1.0 -> AmberNeutral
                        else -> EmeraldBull
                    }
                )
            }
        }
    }
}

@Composable
private fun RiskCol(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = TextMuted, fontSize = 9.sp, fontFamily = JetBrainsMonoFontFamily)
        Text(
            value, color = color, fontSize = 12.sp,
            fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun SignalsScreen(
    state: QuantUiState,
    vm: QuantViewModel,
    onSelectPairForTerminal: (TradingPair) -> Unit
) {
    var filter by remember { mutableStateOf(SignalFilter.ALL) }
    val allSnaps = state.snapshots.values.sortedByDescending { it.score }
    val bullishCount = allSnaps.count { it.signal.isBullish }
    val bearishCount = allSnaps.count { it.signal.isBearish }
    val neutralCount = allSnaps.size - bullishCount - bearishCount
    val filtered = when (filter) {
        SignalFilter.ALL -> allSnaps
        SignalFilter.BULLISH -> allSnaps.filter { it.signal.isBullish }
        SignalFilter.BEARISH -> allSnaps.filter { it.signal.isBearish }
        SignalFilter.STRONG -> allSnaps.filter {
            it.signal.name.startsWith("STRONG")
        }
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }

    LazyColumn(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle("Quant Signal Scanner", "Shob pair ekshathe scan hocche")
                Row {
                    IconButton(onClick = { vm.logCurrentSnapshot() }) {
                        Icon(
                            Icons.Filled.Notifications,
                            contentDescription = "Log snapshot",
                            tint = AmberNeutral
                        )
                    }
                    IconButton(onClick = { vm.refreshNow() }) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = "Refresh market",
                            tint = CyanVector
                        )
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryCounterCard("Bullish", bullishCount, EmeraldBull, Modifier.weight(1f))
                SummaryCounterCard("Neutral", neutralCount, AmberNeutral, Modifier.weight(1f))
                SummaryCounterCard("Bearish", bearishCount, CrimsonBear, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SignalFilter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) }
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                QuantCard(Modifier.fillMaxWidth()) {
                    Text(
                        if (allSnaps.isEmpty()) "Scanning live pairs…"
                        else "Ei filter-e kono pair nai.",
                        color = TextMuted
                    )
                }
            }
        }
        items(filtered, key = { it.pair.name }) { snapshot ->
            ScannerPairCard(snapshot) { onSelectPairForTerminal(snapshot.pair) }
        }
        item {
            Spacer(Modifier.height(4.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Signal Shift Log", color = TextPrimary, fontSize = 17.sp,
                    fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold
                )
                if (state.alerts.isNotEmpty()) {
                    Text(
                        "Clear", color = CrimsonBear, fontSize = 13.sp,
                        modifier = Modifier.clickable { vm.clearAlerts() }
                    )
                }
            }
        }
        if (state.alerts.isEmpty()) {
            item {
                QuantCard(Modifier.fillMaxWidth()) {
                    Text(
                        "No signal transitions logged yet. When a pair flips bias or " +
                            "you tap the bell icon above, timestamped entries appear here.",
                        color = TextMuted, fontSize = 13.sp
                    )
                }
            }
        }
        items(state.alerts, key = { it.id }) { alert ->
            QuantCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "${alert.pair.label} · ${alert.reason}",
                            color = TextPrimary, fontSize = 13.sp
                        )
                        Text(
                            "${timeFmt.format(Date(alert.timestampMs))} · " +
                                "${alert.pair.fmtPrice(alert.price)} · Score ${alert.score}",
                            color = TextMuted, fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                    SignalBadge(alert.newSignal, compact = true)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
