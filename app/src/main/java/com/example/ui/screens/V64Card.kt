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
import com.example.data.V64
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v6.4 brain strong tools card — Brain Tools 27-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V64Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 27 (v6.4)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V64.fourPairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V64.fourSessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V64.fourDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V64.fourOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V64.fourExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V64.fourStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V64.fourSureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V64.fourHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V64.fourPayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V64.afterThirteenWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V64.afterThirteenLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V64.ninthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V64.currentFourSessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle 4-minute bucket combo, " +
            "after-13-wins/losses, din-er 9th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v6.4 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
