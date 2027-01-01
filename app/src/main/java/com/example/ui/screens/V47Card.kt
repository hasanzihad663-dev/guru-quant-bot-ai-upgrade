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
import com.example.data.V47
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v4.7 brain strong tools card — Brain Tools 9-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V47Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 10 (v4.7)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V47.dayOfMonthBand(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V47.tradeOrdinalBand(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V47.maxRunUp(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V47.profitConcentration(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V47.lossConcentration(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V47.skipLastReplay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V47.afterTwoWins(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V47.bestWorstWeek(journal), color = TextMuted, fontSize = 12.sp)
        Text(V47.busyDayNextDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V47.medianGapBeforeWinLoss(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V47.expiryNetRank(journal), color = TextMuted, fontSize = 12.sp)
        Text(V47.otcLiveNet(journal), color = TextSecondary, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle day band, ordinal, run-up, " +
            "concentration, skip-last replay, week hisab — sob real " +
            "hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v4.7 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
