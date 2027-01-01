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
import com.example.data.V69
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v6.9 brain strong tools card — Brain Tools 32-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V69Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 32 (v6.9)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V69.thirtyPairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V69.thirtySessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V69.thirtyDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V69.thirtyOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V69.thirtyExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V69.thirtyStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V69.thirtySureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V69.thirtyHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V69.thirtyPayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V69.afterEighteenWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V69.afterEighteenLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V69.fourteenthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V69.currentThirtySessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle 30-minute bucket combo, " +
            "after-18-wins/losses, din-er 14th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v6.9 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
