package com.example.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.JournalEntry
import com.example.data.QuotexAnalysis
import com.example.data.V43
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v4.3 brain strong tools card — Brain Tools 5-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V43Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    val nowMs = remember(journal) { System.currentTimeMillis() }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 6 (v4.3)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    Text(V43.pendingAge(journal, nowMs), color = AmberNeutral, fontSize = 12.sp)
    if (decidedCount > 0) {
        Text(V43.rollingWindow(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V43.medianNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V43.profitPairShare(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V43.postLossSpeed(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V43.sureCorrelation(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V43.stakeWeightedWin(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V43.comboRecord(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V43.fourHourBlock(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V43.underwaterLength(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V43.afterTwoLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V43.monthlyTrend(journal, nowMs), color = TextSecondary, fontSize = 12.sp)
        Text(V43.signalMix(journal), color = TextSecondary, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle rolling window, median net, " +
            "Sure correlation, combo record — sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v4.3 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
