package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AdvancedAnalysis
import com.example.data.Direction
import com.example.data.ExchangeServer
import com.example.data.Timeframe
import com.example.data.TradingPair
import com.example.ui.QuantUiState
import com.example.ui.QuantViewModel
import com.example.ui.components.QuantCard
import com.example.ui.components.SignalBadge
import com.example.ui.components.SignalGaugeArc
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
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

/**
 * One-tap Analyze: server + symbol + timeframe, ba screenshot diye.
 * Screenshot theke OCR diye symbol/timeframe dhorar chesta hoy, tarpor
 * live market data diye full indicator analysis — UI-te sheta clear bola ache.
 */
@Composable
fun AnalyzeScreen(state: QuantUiState, vm: QuantViewModel) {
    val context = LocalContext.current
    val analysis by vm.analysis.collectAsStateWithLifecycle()
    val isAnalyzing by vm.isAnalyzing.collectAsStateWithLifecycle()
    val analysisError by vm.analysisError.collectAsStateWithLifecycle()
    val screenshotUri by vm.screenshotUri.collectAsStateWithLifecycle()

    var selectedPair by remember { mutableStateOf(state.settings.selectedPair) }
    var selectedTimeframe by remember { mutableStateOf(state.settings.timeframe) }
    var ocrText by remember { mutableStateOf<String?>(null) }
    var ocrRunning by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) vm.setScreenshotUri(uri)
    }

    // Screenshot ashle OCR chalao, symbol/timeframe detect koro
    LaunchedEffect(screenshotUri) {
        val uri = screenshotUri ?: return@LaunchedEffect
        ocrRunning = true
        ocrText = null
        try {
            val image = InputImage.fromFilePath(context, uri)
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    val text = result.text
                    ocrText = text
                    val upper = text.uppercase()
                    TradingPair.entries.firstOrNull { pair ->
                        upper.contains(pair.base) &&
                            (upper.contains("USDT") || upper.contains("USD") ||
                                upper.contains(pair.displayName.uppercase()))
                    }?.let { selectedPair = it }
                    when {
                        upper.contains("15M") || upper.contains("15 MIN") ->
                            selectedTimeframe = Timeframe.M15
                        upper.contains("5M") || upper.contains("5 MIN") ->
                            selectedTimeframe = Timeframe.M5
                        upper.contains("1M") || upper.contains("1 MIN") ->
                            selectedTimeframe = Timeframe.M1
                        upper.contains("4H") -> selectedTimeframe = Timeframe.H4
                        upper.contains("1H") || upper.contains("60") ->
                            selectedTimeframe = Timeframe.H1
                        upper.contains("1D") || upper.contains("DAILY") ->
                            selectedTimeframe = Timeframe.D1
                    }
                    ocrRunning = false
                }
                .addOnFailureListener {
                    ocrText = ""
                    ocrRunning = false
                }
        } catch (e: Exception) {
            ocrText = ""
            ocrRunning = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            "Analyze — Upor Naki Niche?",
            color = TextPrimary, fontSize = 20.sp,
            fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold
        )
        Text(
            "Server, coin ar timeframe select kore ek tap-e full analysis nao. " +
                "Screenshot diyeo korte parba.",
            color = TextMuted, fontSize = 12.sp
        )
        Spacer(Modifier.height(14.dp))

        // ---- Server selector ----
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Server (Shob Exchange)",
                        color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp
                    )
                    Text(
                        "Ping Check", color = CyanVector, fontSize = 12.sp,
                        modifier = Modifier.clickable { vm.pingServers() }
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExchangeServer.entries.forEach { server ->
                        val status = state.serverStatuses
                            .firstOrNull { it.server == server }
                        val selected = state.settings.selectedServer == server
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) CardElevated
                                    else androidx.compose.ui.graphics.Color.Transparent
                                )
                                .border(
                                    1.dp,
                                    if (selected) CyanVector else BorderSubtle,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { vm.setServer(server) }
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                status == null -> TextMuted
                                                status.online -> EmeraldBull
                                                else -> CrimsonBear
                                            }
                                        )
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    server.label, color = TextPrimary,
                                    fontWeight = FontWeight.Bold, fontSize = 13.sp
                                )
                            }
                            Text(
                                when {
                                    status == null -> "check hocche…"
                                    status.online -> "${status.pingMs} ms"
                                    else -> "offline"
                                },
                                color = TextMuted, fontSize = 10.sp,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                    }
                }
                Text(
                    "Ekta server fail korle app nijei onno server theke data nibe.",
                    color = TextMuted, fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- Symbol + timeframe ----
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "Coin Select Koro", color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TradingPair.entries.forEach { pair ->
                        FilterChip(
                            selected = selectedPair == pair,
                            onClick = { selectedPair = pair },
                            label = { Text(pair.base) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Timeframe", color = TextSecondary, fontSize = 13.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Timeframe.entries.forEach { tf ->
                        FilterChip(
                            selected = selectedTimeframe == tf,
                            onClick = { selectedTimeframe = tf },
                            label = { Text(tf.label) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { vm.analyze(selectedPair, selectedTimeframe) },
                    enabled = !isAnalyzing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            Modifier.size(20.dp),
                            color = TextPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Analysis Cholche…")
                    } else {
                        Text(
                            "🔍  ANALYZE KORO",
                            fontWeight = FontWeight.Bold, fontSize = 16.sp
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- Screenshot analysis ----
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "📸 Screenshot Diye Analysis",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
                Text(
                    "Trading app theke chart-er screenshot niye ekhane dao. " +
                        "App screenshot theke coin/timeframe porar chesta korbe, " +
                        "tarpor live data diye full analysis dibe. " +
                        "Onno app theke Share → GURU Quant Bot diyeo pathate parba.",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))

                val uri = screenshotUri
                if (uri != null) {
                    val bitmap = remember(uri) {
                        runCatching {
                            context.contentResolver.openInputStream(uri)?.use {
                                BitmapFactory.decodeStream(it)
                            }
                        }.getOrNull()
                    }
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Chart screenshot",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, BorderSubtle, RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    when {
                        ocrRunning -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(16.dp), color = CyanVector)
                            Spacer(Modifier.width(8.dp))
                            Text("Screenshot pora hocche (OCR)…", color = TextSecondary, fontSize = 12.sp)
                        }
                        ocrText.isNullOrBlank() -> Text(
                            "Screenshot theke coin/timeframe bujha jayni — " +
                                "upore nije select kore Analyze chap dao.",
                            color = AmberNeutral, fontSize = 12.sp
                        )
                        else -> Text(
                            "Screenshot theke paoa: ${selectedPair.label} · " +
                                "${selectedTimeframe.label} (vul hole upore bodle nao)",
                            color = EmeraldBull, fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.analyze(selectedPair, selectedTimeframe) },
                            enabled = !isAnalyzing,
                            modifier = Modifier.weight(1f)
                        ) { Text("Screenshot Analysis Koro") }
                        OutlinedButton(
                            onClick = {
                                vm.setScreenshotUri(null)
                                ocrText = null
                            }
                        ) { Text("Bad Dao") }
                    }
                } else {
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Gallery Theke Screenshot Dao") }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (analysisError != null) {
            QuantCard(Modifier.fillMaxWidth()) {
                Text(
                    "Analysis holo na: $analysisError",
                    color = CrimsonBear, fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        analysis?.let { result ->
            AnalysisResultCard(result)
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun AnalysisResultCard(result: AdvancedAnalysis) {
    val directionColor = when (result.direction) {
        Direction.UP -> EmeraldBull
        Direction.DOWN -> CrimsonBear
        Direction.NEUTRAL -> AmberNeutral
    }
    QuantCard(Modifier.fillMaxWidth(), borderColor = directionColor) {
        Column {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${result.pair.label} · ${result.timeframe.label} · ${result.serverLabel}",
                        color = TextMuted, fontSize = 11.sp,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                    Text(
                        when (result.direction) {
                            Direction.UP -> "⬆ UPOR JETE PARE"
                            Direction.DOWN -> "⬇ NICHE JETE PARE"
                            Direction.NEUTRAL -> "➡ SIDEWAYS / NEUTRAL"
                        },
                        color = directionColor, fontSize = 24.sp,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Sure: ${result.confidencePct}%  ·  Score: " +
                            (if (result.score >= 0) "+" else "") + "${result.score}",
                        color = TextPrimary, fontSize = 20.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "(Sure mane confidence score, win guarantee na)",
                        color = TextMuted, fontSize = 10.sp
                    )
                    Text(
                        when (result.direction) {
                            Direction.UP ->
                                "✅ EKHON NAO — Upor dike CALL/Buy, " +
                                    "timeframe ${result.timeframe.label}"
                            Direction.DOWN ->
                                "✅ EKHON NAO — Niche dike PUT/Sell, " +
                                    "timeframe ${result.timeframe.label}"
                            Direction.NEUTRAL ->
                                "🚫 EKHON NIO NA — WAIT koro, signal strong na. " +
                                    "Next candle-e abar analysis koro."
                        },
                        color = directionColor, fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (result.autoBreakdown != null) {
                        Text(
                            "🤖 Auto Decision: ${result.autoBreakdown}",
                            color = CyanVector, fontSize = 12.sp
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SignalGaugeArc(
                        score = result.score,
                        modifier = Modifier
                            .width(120.dp)
                            .height(72.dp)
                    )
                    SignalBadge(result.signal)
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Price: ${result.pair.fmtPrice(result.price)} · " +
                    "Trend: ${result.trendStructure}",
                color = TextSecondary, fontSize = 12.sp,
                fontFamily = JetBrainsMonoFontFamily
            )

            if (result.mtfScores.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "Multi-Timeframe Confluence",
                    color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    result.mtfScores.forEach { (tf, score) ->
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardElevated)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(tf.label, color = TextMuted, fontSize = 10.sp)
                            Text(
                                score.toString(),
                                color = when {
                                    score >= 18 -> EmeraldBull
                                    score <= -18 -> CrimsonBear
                                    else -> AmberNeutral
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "Buy / Sell Nirdeshona",
                color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold, fontSize = 16.sp
            )
            Spacer(Modifier.height(6.dp))
            NirdeshonaRow(
                "Entry Zone",
                "${result.pair.fmtPrice(result.entryLow)} — " +
                    result.pair.fmtPrice(result.entryHigh),
                CyanVector
            )
            NirdeshonaRow(
                "Stop Loss", result.pair.fmtPrice(result.stopLoss), CrimsonBear
            )
            NirdeshonaRow(
                "Take Profit 1", result.pair.fmtPrice(result.takeProfit1), EmeraldBull
            )
            NirdeshonaRow(
                "Take Profit 2", result.pair.fmtPrice(result.takeProfit2), EmeraldBull
            )
            NirdeshonaRow(
                "Risk : Reward", "1 : ${"%.2f".format(result.riskReward)}", TextPrimary
            )
            NirdeshonaRow(
                "Invalidation Level",
                result.pair.fmtPrice(result.invalidationLevel), AmberNeutral
            )
            NirdeshonaRow(
                "Support / Resistance",
                "${result.pair.fmtPrice(result.support)} / " +
                    result.pair.fmtPrice(result.resistance),
                TextPrimary
            )
            NirdeshonaRow(
                "Suggested Risk",
                "Capital-er ${result.suggestedRiskPct}% er beshi risk nio na",
                AmberNeutral
            )

            Spacer(Modifier.height(12.dp))
            Text(
                "Keno Ei Signal? (Full Indicators)",
                color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold, fontSize = 16.sp
            )
            Spacer(Modifier.height(6.dp))
            result.reasons.forEach { reason ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                ) {
                    Text(
                        when (reason.bias) {
                            1 -> "🟢"
                            -1 -> "🔴"
                            else -> "🟡"
                        },
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            "${reason.name} · ${reason.valueText}",
                            color = TextPrimary, fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            reason.explanationBangla,
                            color = TextSecondary, fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AmberNeutral.copy(alpha = 0.12f))
                    .border(1.dp, AmberNeutral.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                    .padding(10.dp)
            ) {
                Text(
                    "⚠ Eta probability analysis, 100% guarantee na. Market " +
                        "jekono somoy ulta jete pare. Nijer risk bujhe trade koro, " +
                        "stop loss chara kokhono trade koro na. Eta financial advice na.",
                    color = AmberNeutral, fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun NirdeshonaRow(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label, color = TextMuted, fontSize = 13.sp,
            modifier = Modifier.weight(1f), maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(8.dp))
        Text(
            value, color = color, fontSize = 12.sp,
            fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis
        )
    }
}
