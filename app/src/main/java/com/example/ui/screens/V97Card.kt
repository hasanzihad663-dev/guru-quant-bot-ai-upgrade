package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ChartPixelAnalyzer
import com.example.data.JournalEntry
import com.example.data.QuotexAnalysis
import com.example.data.QuotexAsset
import com.example.data.QuotexExpiry
import com.example.data.ScreenChartAnalysis
import com.example.data.V97
import com.example.ui.QuantViewModel
import com.example.ui.components.QuantCard
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * v9.7 Signal Center — BrainMax-moto option, honest version.
 * Screenshot Analysis (gallery upload + OCR pair/time + chart),
 * Live Signal, News Signal, Signal History. Future Signal nai:
 * porer candle estimate matro, guarantee na. Sure cap 65%.
 */
@Composable
fun V97SignalCenterCard(
    vm: QuantViewModel,
    analysis: QuotexAnalysis?,
    journal: List<JournalEntry>,
    asset: QuotexAsset,
    expiry: QuotexExpiry,
    isOtc: Boolean,
    isAnalyzing: Boolean,
    onSelectionApplied: (QuotexAsset, QuotexExpiry, Boolean) -> Unit
) {
    val context = LocalContext.current
    val newsState by vm.newsState.collectAsStateWithLifecycle()
    var shotBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var shotChart by remember { mutableStateOf<ScreenChartAnalysis?>(null) }
    var shotBusy by remember { mutableStateOf(false) }
    var shotError by remember { mutableStateOf<String?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        shotBusy = true
        shotError = null
        shotChart = null
        try {
            // Downsample kore poro — boro screenshot-e memory crash na
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            while (bounds.outWidth / sample > 1080) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
            if (bmp == null) {
                shotError = "Screenshot pora gelo na — onno chhobi dao."
                shotBusy = false
                return@rememberLauncherForActivityResult
            }
            shotBitmap = bmp
            val pixels = IntArray(bmp.width * bmp.height)
            bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
            val base = ChartPixelAnalyzer.analyzePixels(pixels, bmp.width, bmp.height)
            shotChart = base
            // OCR: pair/time/payout pora (ML Kit, on-device)
            val image = InputImage.fromBitmap(bmp, 0)
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(image)
                .addOnSuccessListener { result ->
                    shotChart = ChartPixelAnalyzer.parseOcr(result.text, base)
                    shotBusy = false
                }
                .addOnFailureListener { shotBusy = false }
        } catch (e: Exception) {
            shotError = "Screenshot pora gelo na (${e.message})."
            shotBusy = false
        }
    }

    QuantCard(Modifier.fillMaxWidth()) {
        Column {
            Text(
                "📡 Signal Center (v9.7)",
                color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold, fontSize = 16.sp
            )
            Text(
                "Screenshot Analysis · Live Signal · News Signal · " +
                    "Signal History. Future Signal nai — porer candle " +
                    "estimate matro, guarantee na.",
                color = TextMuted, fontSize = 11.sp
            )
            Spacer(Modifier.height(10.dp))

            // ---- 1. Screenshot Analysis ----
            Text(
                "📸 Screenshot Analysis",
                color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp
            )
            Text(
                "Gallery theke chart-er screenshot dao — pair/time OCR " +
                    "pore chart analysis kore BUY/SELL/CENTER bolbe.",
                color = TextMuted, fontSize = 11.sp
            )
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = { galleryLauncher.launch("image/*") },
                enabled = !shotBusy
            ) {
                Text(if (shotBusy) "Screenshot porchi…" else "📸 Screenshot dao (Gallery)")
            }
            shotError?.let {
                Text(it, color = CrimsonBear, fontSize = 12.sp)
            }
            shotBitmap?.let { bmp ->
                Spacer(Modifier.height(6.dp))
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Screenshot",
                    modifier = Modifier.fillMaxWidth().height(180.dp)
                )
            }
            shotChart?.let { chart ->
                val v = V97.screenshotVerdict(chart)
                val color = when (v.direction) {
                    "BUY" -> EmeraldBull
                    "SELL" -> CrimsonBear
                    else -> TextSecondary
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "${v.direction} · Score ${v.score} · Sure ${v.surePct}%",
                    color = color, fontWeight = FontWeight.Bold, fontSize = 20.sp
                )
                Text(v.takeText, color = TextPrimary, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold)
                val pairText = chart.detectedAsset?.label ?: "pair pora jayni"
                val timeText = chart.detectedTimeframe ?: "time pora jayni"
                val payoutText = chart.detectedPayoutPct?.let {
                    " · Payout ${it.toInt()}%"
                } ?: ""
                Text(
                    "OCR: $pairText · $timeText" +
                        (chart.detectedIsOtc?.let { if (it) " · OTC" else " · Live" } ?: "") +
                        payoutText,
                    color = TextSecondary, fontSize = 12.sp
                )
                Text(chart.noteBangla, color = TextMuted, fontSize = 11.sp)
                Text(v.noteBangla, color = TextMuted, fontSize = 11.sp)
                chart.detectedAsset?.let { detected ->
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(onClick = {
                        val exp = chart.detectedExpiry ?: expiry
                        val otc = chart.detectedIsOtc ?: isOtc
                        onSelectionApplied(detected, exp, otc)
                        vm.analyzeQuotex(detected, exp, otc)
                    }) {
                        Text("🔴 Live data diye ${detected.label} check koro")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---- 2. Live Signal ----
            Text(
                "🔴 Live Signal",
                color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp
            )
            Text(V97.liveLine(analysis), color = TextSecondary, fontSize = 12.sp)
            analysis?.let {
                Text(
                    "Source: ${it.dataSource} · Grade ${it.signalGrade}" +
                        (it.waitReasonBangla?.let { r -> " · $r" } ?: ""),
                    color = TextMuted, fontSize = 11.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = { vm.analyzeQuotex(asset, expiry, isOtc) },
                enabled = !isAnalyzing
            ) {
                Text(if (isAnalyzing) "Scan hocche…" else "🔴 Live scan koro (${asset.label})")
            }

            Spacer(Modifier.height(12.dp))

            // ---- 3. News Signal ----
            Row {
                Text(
                    "📰 News Signal",
                    color = TextPrimary, fontWeight = FontWeight.Bold,
                    fontSize = 14.sp, modifier = Modifier.weight(1f)
                )
                Text(
                    "Refresh", color = EmeraldBull, fontSize = 12.sp,
                    modifier = Modifier.width(60.dp).clickable { vm.refreshNews() }
                )
            }
            val ns = newsState
            if (ns.events.isEmpty() && ns.errorBangla == null) {
                Text(
                    "News calendar load hocche… na ashle Refresh chap dao.",
                    color = TextMuted, fontSize = 11.sp
                )
                OutlinedButton(onClick = { vm.refreshNews() }) {
                    Text("📰 News refresh koro")
                }
            } else {
                ns.errorBangla?.let {
                    Text(it, color = CrimsonBear, fontSize = 11.sp)
                }
                Text(
                    V97.newsLine(ns.events, asset),
                    color = TextSecondary, fontSize = 12.sp
                )
                val fmt = SimpleDateFormat("HH:mm", Locale.US)
                ns.upcomingHigh.take(3).forEach { e ->
                    Text(
                        "• ${fmt.format(Date(e.timeMs))} ${e.currency} — ${e.title}",
                        color = TextMuted, fontSize = 11.sp
                    )
                }
                OutlinedButton(onClick = { vm.refreshNews() }) {
                    Text("📰 News refresh koro")
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---- 4. Signal History ----
            Text(
                "🕘 Signal History",
                color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp
            )
            val summary = V97.historySummary(journal)
            Text(
                "${summary.winRateText} · Pending ${summary.pending}",
                color = TextSecondary, fontSize = 12.sp
            )
            if (journal.isEmpty()) {
                Text(
                    "Ekhono signal history nai — scan korlei ekhane asbe.",
                    color = TextMuted, fontSize = 11.sp
                )
            } else {
                val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.US)
                journal.take(8).forEach { e ->
                    val mark = when (e.result) {
                        "WIN" -> "✅ Win"
                        "LOSS" -> "❌ Loss"
                        else -> "⏳ Pending"
                    }
                    Text(
                        "• ${fmt.format(Date(e.timestampMs))} ${e.assetLabel} " +
                            "${e.signalLabel} ${e.expiryLabel} Sure ${e.confidencePct}% — $mark",
                        color = TextMuted, fontSize = 11.sp
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Sure cap 65% — beshi Sure mane win guarantee na. " +
                    "Age demo-te test koro.",
                color = TextMuted, fontSize = 11.sp
            )
        }
    }
}
