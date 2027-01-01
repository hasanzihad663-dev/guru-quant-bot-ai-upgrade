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
import com.example.data.V62
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v6.2 brain strong tools card — Brain Tools 24-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V62Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 25 (v6.2)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V62.fivePairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V62.fiveSessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V62.fiveDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V62.fiveOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V62.fiveExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V62.fiveStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V62.fiveSureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V62.fiveHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V62.fivePayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V62.afterElevenWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V62.afterElevenLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V62.seventhTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V62.currentFiveSessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle 5-minute bucket combo, " +
            "after-11-wins/losses, din-er 7th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v6.2 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
