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
import com.example.data.V61
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v6.1 brain strong tools card — Brain Tools 23-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V61Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 24 (v6.1)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V61.tenPairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V61.tenSessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V61.tenDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V61.tenOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V61.tenExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V61.tenStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V61.tenSureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V61.tenHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V61.tenPayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V61.afterTenWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V61.afterTenLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V61.sixthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V61.currentTenSessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle 10-minute bucket combo, " +
            "after-10-wins/losses, din-er 6th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v6.1 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
