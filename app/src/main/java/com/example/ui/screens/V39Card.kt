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
import com.example.data.V39
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v3.9 brain-theke strong tools card — Brain Tools-er niche jog.
 * Purano feature delete na; shob number real journal/input theke.
 */
@Composable
fun V39Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    var targetText by remember { mutableStateOf("3000") }
    var daysText by remember { mutableStateOf("30") }
    val target = targetText.toDoubleOrNull() ?: 0.0
    val days = daysText.toDoubleOrNull() ?: 0.0
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }

    Spacer(Modifier.height(12.dp))
    Text("🚀 Brain Tools 2 (v3.9)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    Text(V39.dataReliability(journal), color = TextSecondary, fontSize = 12.sp)

    if (decidedCount > 0) {
        Text(V39.pairAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V39.recentForm(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V39.payoutBandAccuracy(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V39.stakeSizeAccuracy(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V39.afterResultAccuracy(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V39.tradeGap(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V39.consistency(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V39.bestWorstDay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V39.breakevenGap(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V39.consecLossText(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V39.stakeJump(journal), color = TextSecondary, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle pair accuracy, recent form, " +
            "payout/stake accuracy, break-even gap — shob real hisab " +
            "ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }

    // Monthly target planner (input theke)
    Spacer(Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value = targetText,
            onValueChange = { targetText = V35.sanitizeDecimal(it) },
            label = { Text("Monthly target") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f), singleLine = true)
        OutlinedTextField(value = daysText,
            onValueChange = { daysText = V35.sanitizeDecimal(it) },
            label = { Text("Din baki") },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal),
            modifier = Modifier.weight(1f), singleLine = true)
    }
    Text(V39.monthlyPlan(target, days), color = TextSecondary, fontSize = 12.sp)
    Text("Note: v3.9 number real journal/input theke; kono signal-i " +
        "100% sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
