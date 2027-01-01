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
import com.example.data.V73
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v7.3 brain strong tools card — Brain Tools 36-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V73Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 36 (v7.3)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V73.mod13PairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V73.mod13SessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V73.mod13DirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V73.mod13OtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V73.mod13ExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V73.mod13StakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V73.mod13SureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V73.mod13HourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V73.mod13PayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V73.afterTwentyTwoWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V73.afterTwentyTwoLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V73.eighteenthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V73.currentMod13SessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle minute 13-bhag bucket combo, " +
            "after-22-wins/losses, din-er 18th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v7.3 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
