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
import com.example.data.V65
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v6.5 brain strong tools card — Brain Tools 28-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V65Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 28 (v6.5)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V65.sixPairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V65.sixSessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V65.sixDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V65.sixOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V65.sixExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V65.sixStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V65.sixSureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V65.sixHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V65.sixPayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V65.afterFourteenWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V65.afterFourteenLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V65.tenthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V65.currentSixSessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle 6-minute bucket combo, " +
            "after-14-wins/losses, din-er 10th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v6.5 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
