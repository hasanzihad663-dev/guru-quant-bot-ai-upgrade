package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.JournalEntry
import com.example.data.QuotexAnalysis
import com.example.data.V35
import com.example.data.V38
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanVector
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * v3.8 brain-theke strong tools card — Notun Tools-er niche jog.
 * Purano feature delete na; shob number real journal/input theke.
 */
@Composable
fun V38Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    var balanceText by remember { mutableStateOf("1000") }
    var stakeText by remember { mutableStateOf("20") }
    var winPctText by remember { mutableStateOf("55") }
    var cooldownStart by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(1000) }
    }
    val balance = balanceText.toDoubleOrNull() ?: 0.0
    val stake = stakeText.toDoubleOrNull() ?: 0.0
    val winPct = winPctText.toDoubleOrNull() ?: 0.0
    val exp = remember(journal) { V38.expectancy(journal) }
    val vol = remember(journal) { V38.volumeStats(journal) }

    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools (v3.8)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    Text(V38.agreementText(result.indicatorScore, result.chartScore),
        color = CyanVector, fontSize = 12.sp)
    Text(V38.pendingReminder(journal, now),
        color = TextSecondary, fontSize = 12.sp)

    if (exp.decided > 0) {
        Text("📊 Expectancy: proti trade-e gar ${V38.fmtSigned(exp.perTrade)}" +
            " · Mot net ${V38.fmtSigned(exp.totalNet)}" +
            " (${exp.decided} decided trade, tomar journal)",
            color = if (exp.perTrade >= 0) EmeraldBull else CrimsonBear,
            fontSize = 12.sp)
        Text(V38.directionAccuracy(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V38.otcVsLiveAccuracy(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V38.expiryAccuracy(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V38.sessionAccuracy(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V38.weekdayAccuracy(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text("💼 Mot stake ${"%.2f".format(vol.totalStake)} · Gar stake " +
            "${"%.2f".format(vol.avgStake)} · Boro win " +
            "+${"%.2f".format(vol.biggestWin)} · Boro loss " +
            "-${"%.2f".format(vol.biggestLoss)}",
            color = TextSecondary, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle expectancy, BUY/SELL accuracy, " +
            "OTC/Live, session, bar — shob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text(V38.kellyText(journal, payout, balance),
        color = TextSecondary, fontSize = 12.sp)

    // Balance survival + 100-trade simulator (input theke)
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = balanceText,
            onValueChange = { balanceText = V35.sanitizeDecimal(it) },
            label = { Text("Balance") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(value = stakeText,
            onValueChange = { stakeText = V35.sanitizeDecimal(it) },
            label = { Text("Stake") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(value = winPctText,
            onValueChange = { winPctText = V35.sanitizeDecimal(it) },
            label = { Text("Win %") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f), singleLine = true)
    }
    Text(V38.survivalText(balance, stake),
        color = TextSecondary, fontSize = 12.sp)
    if (stake > 0 && payout > 0) {
        val sim = V38.hundredTradeSim(winPct, stake, payout)
        Text("🎲 100-trade hisab (hypothetical): win ${winPct.toInt()}%, " +
            "stake ${"%.0f".format(stake)}, payout ${payout.toInt()}% hole " +
            "net ${V38.fmtSigned(sim)} — asol result alada hobe, guarantee na",
            color = if (sim >= 0) EmeraldBull else AmberNeutral,
            fontSize = 12.sp)
    }

    // Cool-down timer (loss-er por matha thanda)
    Spacer(Modifier.height(6.dp))
    val left = V38.cooldownLeftSec(cooldownStart, now)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = { cooldownStart = System.currentTimeMillis() },
            modifier = Modifier.weight(1f)) {
            Text(if (left > 0) "🧊 Cool-down cholche: ${left / 60}:" +
                "${(left % 60).toString().padStart(2, '0')}"
                else "🧊 Loss-er por 5 min cool-down")
        }
        if (cooldownStart > 0 && left == 0) {
            Text("✅ Cool-down shesh, ekhon thanda mathay dekho",
                color = EmeraldBull, fontSize = 12.sp)
        }
    }
    if (left > 0) Text("Ei somoy trade nio na — chart dekho, pani khao, " +
        "tarpor demo-te signal milao.", color = AmberNeutral, fontSize = 11.sp)
    Text("Note: v3.8 number real journal/input theke; kono signal-i " +
        "100% sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
