package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BotStateHolder
import com.example.data.JournalEntry
import com.example.data.PriceAlert
import com.example.data.PriceAlertStore
import com.example.data.QuotexAnalysis
import com.example.data.QuotexAsset
import com.example.data.QuotexSignal
import com.example.data.SignalQualityEngine
import com.example.data.V33
import com.example.data.WatchlistStore
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanVector
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun shareText(context: Context, title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, title)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

private fun notifyAlert(context: Context, title: String, body: String) {
    runCatching {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as android.app.NotificationManager
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            nm.createNotificationChannel(android.app.NotificationChannel(
                "price_alert", "Price Alert",
                android.app.NotificationManager.IMPORTANCE_HIGH))
        }
        val notif = androidx.core.app.NotificationCompat
            .Builder(context, "price_alert")
            .setSmallIcon(com.example.R.mipmap.ic_launcher)
            .setContentTitle(title).setContentText(body)
            .setAutoCancel(true).build()
        nm.notify((System.currentTimeMillis() % 100000).toInt(), notif)
    }
}

/**
 * v3.3 Strong Tools card — 500 list theke feasible subset, purano feature
 * delete na kore Quotex tab-e jog. Shob number real data/journal theke.
 */
@Composable
fun V33StrongCard(
    result: QuotexAnalysis,
    journal: List<JournalEntry>,
    payout: Double,
    onSelectAsset: (QuotexAsset) -> Unit
) {
    val context = LocalContext.current
    val watchStore = remember { WatchlistStore(context) }
    val alertStore = remember { PriceAlertStore(context) }
    var tick by remember { mutableIntStateOf(0) }
    var showHelp by remember { mutableStateOf(false) }
    var alertTarget by remember(result.asset) {
        mutableStateOf(result.price.toString())
    }
    var alertAbove by remember { mutableStateOf(true) }

    LaunchedEffect(result.asset) { watchStore.pushRecent(result.asset.label); tick++ }

    // Price alert check: notun analysis ele target hit hole notify + history
    LaunchedEffect(result.updatedAtMs) {
        val hit = alertStore.alerts().filter {
            it.assetLabel == result.asset.label &&
                V33.priceAlertHit(it.target, it.above, result.price)
        }
        if (hit.isNotEmpty()) {
            val fmt = SimpleDateFormat("HH:mm", Locale.US)
            hit.forEach { a ->
                alertStore.remove(a)
                alertStore.pushHistory(
                    "${fmt.format(Date())} ${a.assetLabel} price " +
                    "${if (a.above) "upore" else "niche"} ${a.target} hit " +
                    "(ekhon ${result.price})")
                notifyAlert(context, "Price Alert: ${a.assetLabel}",
                    "Price ${a.target} ${if (a.above) "par koreche" else "niche geche"}")
            }
            tick++
        }
    }

    // v3.6: session clock/freshness age theme jeto — result na
    // bodlaleo "fresh" dekhiye jeto. Ekhon proti second-e tick,
    // data purano hole warning nijei asbe.
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(1000) }
    }
    val ageMs = now - result.updatedAtMs
    val quality = remember(result.updatedAtMs) {
        SignalQualityEngine.evaluate(result)
    }
    val dir = when (result.directionSignal) {
        QuotexSignal.CALL -> 1; QuotexSignal.PUT -> -1; QuotexSignal.WAIT -> 0
    }
    val stats = remember(journal, tick) { V33.journalStats(journal, now) }
    val favorites = remember(tick) { watchStore.favorites() }
    val recent = remember(tick) { watchStore.recent() }
    val alerts = remember(tick) { alertStore.alerts() }
    val history = remember(tick) { alertStore.history() }
    val isFav = favorites.contains(result.asset.label)
    val duplicate = V33.isDuplicate(journal, result.asset.label,
        result.directionSignal.label, now, result.expiry.seconds * 1000L)

    Spacer(Modifier.height(12.dp))
    Text("💪 Strong Tools (v3.3)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    // Market condition + session + freshness + expiry warning
    Text(V33.sessionClock(now), color = TextSecondary, fontSize = 12.sp)
    Text(V33.freshness(ageMs),
        color = if (ageMs > 90_000) CrimsonBear else TextSecondary,
        fontSize = 12.sp)
    if (V33.signalExpired(ageMs, result.expiry.seconds)) {
        Text("⏰ Signal expiry par hoye geche — notun SCAN kore nao",
            color = AmberNeutral, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
    Text("🎯 Signal Quality Score: " +
        "${V33.qualityScore(result.confidencePct, quality.confirmations,
            quality.confirmationsTotal, quality.filterPassed,
            kotlin.math.abs(result.score))}/100 (estimate, guarantee na)",
        color = CyanVector, fontSize = 12.sp)
    val conflicts = V33.conflictCount(result.reasons, dir)
    if (dir != 0 && conflicts > 0) {
        Text("⚠ $conflicts-ta indicator ulta bolche (conflicting) — sabdhane",
            color = AmberNeutral, fontSize = 12.sp)
    }
    Text("📍 ${V33.srZone(result.price, result.support, result.resistance)}",
        color = TextSecondary, fontSize = 12.sp)
    Text(V33.abnormalMove(result.recentFlipScore),
        color = TextSecondary, fontSize = 12.sp)
    if (payout > 0) {
        Text("🧮 Payout ${payout.toInt()}% hole break-even win-rate lagbe " +
            "${"%.1f".format(V33.breakevenWinRate(payout))}% " +
            "(er niche win hole overall loss)",
            color = TextSecondary, fontSize = 12.sp)
    }
    if (duplicate) {
        Text("🔁 Ek-i pair/direction-e pending journal ache — duplicate signal, " +
            "abar trade na neyai valo", color = AmberNeutral, fontSize = 12.sp)
    }

    // Watchlist / favorite / recent
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = {
            watchStore.toggle(result.asset.label); tick++
        }, modifier = Modifier.weight(1f)) {
            Text(if (isFav) "★ Favorite theke bad" else "☆ Favorite-e rakho")
        }
    }
    if (favorites.isNotEmpty()) {
        Text("⭐ Watchlist (tap korle pair bodlabe):",
            color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Row(Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            favorites.forEach { label ->
                val a = QuotexAsset.entries.firstOrNull { it.label == label }
                if (a != null) FilterChip(selected = a == result.asset,
                    onClick = { onSelectAsset(a) }, label = { Text(label) })
            }
        }
    }
    if (recent.size > 1) {
        Text("🕘 Recent pair:", color = TextMuted, fontSize = 11.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            recent.forEach { label ->
                val a = QuotexAsset.entries.firstOrNull { it.label == label }
                if (a != null) FilterChip(selected = a == result.asset,
                    onClick = { onSelectAsset(a) }, label = { Text(label) })
            }
        }
    }

    // Custom price alert
    Spacer(Modifier.height(6.dp))
    Text("🔔 Price Alert (${result.asset.label}, ekhon ${result.price}):",
        color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = alertTarget,
            onValueChange = { alertTarget = com.example.data.V35.sanitizeDecimal(it) },
            label = { Text("Target price") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1.4f), singleLine = true)
        FilterChip(selected = alertAbove, onClick = { alertAbove = true },
            label = { Text("Upore gele") })
        FilterChip(selected = !alertAbove, onClick = { alertAbove = false },
            label = { Text("Niche gele") })
    }
    OutlinedButton(onClick = {
        alertTarget.toDoubleOrNull()?.takeIf { it > 0 }?.let { t ->
            alertStore.add(PriceAlert(result.asset.label, t, alertAbove, now))
            tick++
        }
    }, modifier = Modifier.fillMaxWidth()) { Text("Price Alert Set Koro") }
    Text("Note: price alert tokhoni check hobe jokhon oi pair-er " +
        "notun scan result asbe (Quotex tab/floating scan).",
        color = TextMuted, fontSize = 11.sp)
    alerts.forEach { a ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("🔔 ${a.assetLabel} ${if (a.above) "≥" else "≤"} ${a.target}",
                color = TextSecondary, fontSize = 12.sp,
                modifier = Modifier.weight(1f))
            OutlinedButton(onClick = { alertStore.remove(a); tick++ }) {
                Text("Bad")
            }
        }
    }
    if (history.isNotEmpty()) {
        Text("🗂 Alert history:", color = TextMuted, fontSize = 11.sp)
        history.take(3).forEach {
            Text("• $it", color = TextMuted, fontSize = 11.sp)
        }
    }

    // Daily/weekly summary + drawdown + overtrading (journal theke real)
    Spacer(Modifier.height(6.dp))
    Text("📅 Aaj: ${stats.todayCount} trade · Win ${stats.todayWin} · " +
        "Loss ${stats.todayLoss} · Net ${"%.2f".format(stats.todayNet)}",
        color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Text("📆 7 din: ${stats.weekCount} trade · Win ${stats.weekWin} · " +
        "Loss ${stats.weekLoss} · Net ${"%.2f".format(stats.weekNet)} · " +
        "Max drawdown ${"%.2f".format(stats.maxDrawdown)}",
        color = TextSecondary, fontSize = 12.sp)
    if (stats.consecLoss >= 2) {
        Text("⚠ Porpor ${stats.consecLoss} loss — break nao, revenge trade nio na",
            color = CrimsonBear, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
    if (stats.overtrading) {
        Text("🛑 Aaj ${stats.todayCount} trade hoye geche (overtrading) — " +
            "ekhon bondho rakha valo", color = CrimsonBear, fontSize = 12.sp,
            fontWeight = FontWeight.Bold)
    }

    // Export CSV/JSON
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = {
            shareText(context, "GURU Journal CSV", V33.journalCsv(journal))
        }, modifier = Modifier.weight(1f)) { Text("📄 CSV Export") }
        OutlinedButton(onClick = {
            shareText(context, "GURU Journal JSON", V33.journalJson(journal))
        }, modifier = Modifier.weight(1f)) { Text("🧾 JSON Export") }
    }

    // Diagnostics + cache clear + help/version/bug report
    val cacheKb = remember(tick) { V33.dirSizeBytes(context.cacheDir) / 1024 }
    Text("🩺 Diagnostics: journal ${journal.size} entry · favorite " +
        "${favorites.size} · alert ${alerts.size} · cache ${cacheKb}KB · " +
        "source ${result.dataSource}",
        color = TextMuted, fontSize = 11.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = {
            runCatching {
                // v3.6: cache folder nije na muche bhetorer file
                context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
            }; tick++
        }, modifier = Modifier.weight(1f)) { Text("🧹 Cache Clear") }
        OutlinedButton(onClick = { showHelp = !showHelp },
            modifier = Modifier.weight(1f)) {
            Text(if (showHelp) "Help Bondho" else "❓ Help / Guide")
        }
    }
    if (showHelp) {
        Column {
            Text("Guide: 1) Chart-e SCAN chap dao, Allow dao. " +
                "2) BUY=upor, SELL=niche, CENTER=majkhane. " +
                "3) Sure% confidence estimate, guarantee na. " +
                "4) Filter PASS + Sure threshold par holei demo-te test koro. " +
                "5) Quotex-er official API nai — chart scan + live external data, " +
                "OTC price alada hote pare.",
                color = TextSecondary, fontSize = 12.sp)
            Text("Version history: v4.4 brain tools 7 · v4.3 brain tools 6 · v4.2 brain tools 5 · v4.1 brain tools 4 · v4.0 brain tools 3 · v3.9 brain tools 2 · v3.8 brain tools · v3.7-v3.6 server/full check · v3.6 full check fix · v3.5 notun tools · v3.4 signal audit+trail · v3.3 Strong Tools · v3.2 Signal Quality+Demo · " +
                "v3.1 Recent Flip · v3.0 server pin fix · v2.9 chart permission fix",
                color = TextMuted, fontSize = 11.sp)
            OutlinedButton(onClick = {
                shareText(context, "GURU Quant Bot Bug Report",
                    "GURU Quant Bot v4.4 bug report\n" +
                    "Pair: ${result.asset.label}\nScore: ${result.score}\n" +
                    "Sure: ${result.confidencePct}%\nSource: ${result.dataSource}\n" +
                    "Problem (ekhane likho): ")
            }, modifier = Modifier.fillMaxWidth()) {
                Text("🐞 Bug Report Pathao (share)")
            }
        }
    }
    // v3.4 Signal Trail: ek chart-e BUY/CENTER/SELL asa-jawa
    val trail by BotStateHolder.signalTrail.collectAsState()
    if (trail.isNotEmpty()) {
        Spacer(Modifier.height(6.dp))
        Text("🧭 Signal asa-jawa (sesh bodol gula):",
            color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        val tfmt = SimpleDateFormat("HH:mm:ss", Locale.US)
        trail.takeLast(8).reversed().forEach { e ->
            Text("• ${tfmt.format(Date(e.atMs))} ${e.pairLabel} " +
                "${e.directionLabel} Score ${if (e.score >= 0) "+" else ""}${e.score} " +
                "Sure ${e.surePct}%",
                color = when (e.direction) {
                    QuotexSignal.CALL -> EmeraldBull
                    QuotexSignal.PUT -> CrimsonBear
                    QuotexSignal.WAIT -> AmberNeutral
                }, fontSize = 12.sp)
        }
    }
    Text("Note: Strong Tools-er number real data/journal theke; " +
        "kono signal-i 100% sure na.", color = EmeraldBull, fontSize = 11.sp)
}
