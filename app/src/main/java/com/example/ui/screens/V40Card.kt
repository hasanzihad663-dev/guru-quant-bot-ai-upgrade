package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.V40
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v4.0 brain strong tools card — Brain Tools 2-er niche jog.
 * Purano feature delete na; journal replay hisab real purano
 * trade theke, future guarantee na.
 */
@Composable
fun V40Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    var balanceText by remember { mutableStateOf("1000") }
    var stakeText by remember { mutableStateOf("10") }
    val balance = balanceText.toDoubleOrNull() ?: 0.0
    val stake = stakeText.toDoubleOrNull() ?: 0.0
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }

    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 3 (v4.0)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)

    if (decidedCount > 0) {
        Text(V40.equityPeakDrawdown(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V40.firstTradeAccuracy(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V40.tradeCountBand(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V40.weekendAccuracy(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V40.stopAfterLossReplay(journal),
            color = AmberNeutral, fontSize = 12.sp)
        Text(V40.stopAfterWinReplay(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V40.maxTradesReplay(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V40.payoutOnlyReplay(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V40.sureOnlyReplay(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V40.flatStakeSim(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V40.profitPerHour(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V40.dailyStability(journal),
            color = TextSecondary, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle equity drawdown, stop-rule " +
            "replay, Sure/payout rule replay — sob real hisab ekhane " +
            "dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }

    // Risk of ruin (input theke)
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
    }
    Text(V40.riskOfRuin(journal, balance, stake),
        color = AmberNeutral, fontSize = 12.sp)
    Text("Note: v4.0 replay past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
