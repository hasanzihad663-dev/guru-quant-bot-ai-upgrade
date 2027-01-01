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
import com.example.data.V63
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v6.3 brain strong tools card — Brain Tools 26-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V63Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 26 (v6.3)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V63.threePairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V63.threeSessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V63.threeDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V63.threeOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V63.threeExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V63.threeStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V63.threeSureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V63.threeHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V63.threePayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V63.afterTwelveWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V63.afterTwelveLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V63.eighthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V63.currentThreeSessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle 3-minute bucket combo, " +
            "after-12-wins/losses, din-er 8th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v6.3 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
