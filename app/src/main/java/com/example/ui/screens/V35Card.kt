package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GoalStore
import com.example.data.JournalEntry
import com.example.data.QuotexAnalysis
import com.example.data.QuotexSignal
import com.example.data.V33
import com.example.data.V35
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

/**
 * v3.5 notun tools card — Quotex tab-e Strong Tools-er niche jog.
 * Purano feature delete na; shob number real journal/input theke.
 */
@Composable
fun V35Card(
    result: QuotexAnalysis,
    journal: List<JournalEntry>,
    payout: Double,
    onMark: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val goalStore = remember { GoalStore(context) }
    var tick by remember { mutableIntStateOf(0) }
    var balanceText by remember { mutableStateOf("1000") }
    var riskText by remember { mutableStateOf("2") }
    var goalText by remember { mutableStateOf(
        goalStore.goal().takeIf { it > 0 }?.toInt()?.toString() ?: "") }
    var journalFilter by remember { mutableStateOf("ALL") }

    // v3.6: clock/entry/overlap text age theme jeto (recomposition
    // na hole purano somoy dekhato) — ekhon proti second-e tick.
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(1000) }
    }
    val balance = balanceText.toDoubleOrNull() ?: 0.0
    val riskPct = riskText.toDoubleOrNull() ?: 0.0
    val stake = V35.stakeForRisk(balance, riskPct)
    val stats = remember(journal) { V33.journalStats(journal, now) }
    val profit = remember(journal) { V35.profitStats(journal) }
    val streak = remember(journal) { V35.streakStats(journal) }
    val goal = goalText.toDoubleOrNull() ?: 0.0
    val dirLabel = when (result.directionSignal) {
        QuotexSignal.CALL -> "BUY"; QuotexSignal.PUT -> "SELL"
        QuotexSignal.WAIT -> "CENTER"
    }

    Spacer(Modifier.height(12.dp))
    Text("🚀 Notun Tools (v3.5)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    Text(V35.overlapCountdown(now), color = TextSecondary, fontSize = 12.sp)
    Text(V35.entryGrade(V35.secondsLeftInMinute(now), 60),
        color = TextSecondary, fontSize = 12.sp)
    if (stake > 0 && payout > 0) {
        Text(V35.tradePlan(dirLabel, result.expiry.label, payout, stake,
            result.confidencePct), color = CyanVector, fontSize = 12.sp)
    }

    // Stake / risk calculator
    Spacer(Modifier.height(6.dp))
    Text("🧮 Stake Calculator (balance × risk%):", color = TextPrimary,
        fontSize = 12.sp, fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = balanceText,
            onValueChange = { balanceText = V35.sanitizeDecimal(it) },
            label = { Text("Balance") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(value = riskText,
            onValueChange = { riskText = V35.sanitizeDecimal(it) },
            label = { Text("Risk %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f), singleLine = true)
    }
    Text("Stake hobe: ${"%.2f".format(stake)} · ${V35.riskWarning(riskPct)}",
        color = if (riskPct > 5) CrimsonBear else TextSecondary, fontSize = 12.sp)
    if (balance > 0) {
        Text("📈 Compound hisab (hypothetical, guarantee na): protidin 2% " +
            "hole 30 dine ${"%.0f".format(V35.compoundSim(balance, 2.0, 30))} " +
            "hote pare — loss-o hote pare, demo-te age test koro",
            color = TextMuted, fontSize = 11.sp)
    }

    // Daily goal tracker
    Spacer(Modifier.height(6.dp))
    Text("🎯 Daily Profit Goal:", color = TextPrimary, fontSize = 12.sp,
        fontWeight = FontWeight.Bold)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = goalText,
            onValueChange = { goalText = V35.sanitizeDecimal(it) },
            label = { Text("Aajker goal") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f), singleLine = true)
        OutlinedButton(onClick = {
            goalText.toDoubleOrNull()?.let { goalStore.setGoal(it); tick++ }
        }) { Text("Save") }
    }
    if (goal > 0) {
        val pct = V35.goalProgressPct(stats.todayNet, goal)
        Text("Aaj net ${"%.2f".format(stats.todayNet)} / goal " +
            "${"%.0f".format(goal)} = $pct%" +
            if (pct >= 100) " ✅ Goal puron — ekhon bondho rakha valo" else "",
            color = if (pct >= 100) EmeraldBull else TextSecondary,
            fontSize = 12.sp)
    }

    // Journal theke real stats
    Spacer(Modifier.height(6.dp))
    if (profit.decided > 0) {
        Text("💰 Profit Factor: " +
            (if (profit.profitFactor.isInfinite())
                "∞ (ekhono loss nai)"
             else "${"%.2f".format(profit.profitFactor)} " +
                "(1-er upore hole overall profit)") + " · Avg Win " +
            "${"%.2f".format(profit.avgWin)} · Avg Loss " +
            "${"%.2f".format(profit.avgLoss)}",
            color = TextSecondary, fontSize = 12.sp)
        Text("🔥 Best win streak: ${streak.bestWinStreak} · Ekhon streak: " +
            "${streak.currentStreak} ${if (streak.currentIsWin) "win" else "loss"}",
            color = TextSecondary, fontSize = 12.sp)
        Text(V35.bestHour(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V35.sureBandAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle Profit Factor, streak, best hour, " +
            "Sure band accuracy ekhane dekhabe (real hisab).",
            color = TextMuted, fontSize = 11.sp)
    }
    // Loss recovery (warning shoho)
    if (stats.todayNet < 0 && stake > 0 && payout > 0) {
        val need = V35.winsToRecover(-stats.todayNet, stake, payout)
        if (need > 0) Text("⚠ Aaj loss ${V35.absFmt(stats.todayNet)} recover " +
            "korte ek-i stake-e aro $need-ta win lagbe — stake bariye " +
            "recover korte jeo na (martingale bipod)",
            color = AmberNeutral, fontSize = 12.sp)
    }

    // Journal filter
    Spacer(Modifier.height(6.dp))
    val counts = V35.filterCounts(journal)
    Text("🗂 Journal Filter:", color = TextPrimary, fontSize = 12.sp,
        fontWeight = FontWeight.Bold)
    Row(Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("ALL", "WIN", "LOSS", "PENDING").forEach { f ->
            FilterChip(selected = journalFilter == f,
                onClick = { journalFilter = f },
                label = { Text("$f (${counts[f] ?: 0})") })
        }
    }
    val fmt = SimpleDateFormat("HH:mm", Locale.US)
    journal.filter { journalFilter == "ALL" || it.result == journalFilter }
        .sortedByDescending { it.timestampMs }.take(5).forEach { e ->
            Text("• ${fmt.format(Date(e.timestampMs))} ${e.assetLabel} " +
                "${e.signalLabel} Sure ${e.confidencePct}% — ${e.result}",
                color = when (e.result) {
                    "WIN" -> EmeraldBull; "LOSS" -> CrimsonBear
                    else -> TextMuted
                }, fontSize = 12.sp)
            // v8.8: bot nije auto Win/Loss mark korle entry →
            // exit price shoho ekhanei show hobe
            com.example.data.JournalAutoResult.resultLine(e)
                ?.let { line ->
                    Text(
                        line,
                        color = if (e.result == "WIN") {
                            EmeraldBull
                        } else {
                            CrimsonBear
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    val note = com.example.data.JournalAutoResult
                        .otcNote(e)
                    if (note.isNotBlank()) {
                        Text(
                            note, color = AmberNeutral,
                            fontSize = 11.sp
                        )
                    }
                    // OTC diff-e vul hole manual correction
                    val opposite = if (e.result == "WIN") {
                        "LOSS"
                    } else {
                        "WIN"
                    }
                    OutlinedButton(
                        onClick = { onMark(e.id, opposite) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "↩ Vul hole $opposite koro",
                            fontSize = 12.sp
                        )
                    }
                }
            // v8.7: screenshot-er ei card thekei clear Win/Loss mark
            if (e.result == "PENDING") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onMark(e.id, "WIN") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldBull
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("✅ Win", color = Color.Black,
                            fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                    Button(
                        onClick = { onMark(e.id, "LOSS") },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonBear
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("❌ Loss", color = Color.White,
                            fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        }
    Text("Note: v3.5 number real journal/input theke; kono signal-i " +
        "100% sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
