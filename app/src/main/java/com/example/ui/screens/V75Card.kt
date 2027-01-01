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
import com.example.data.V75
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v7.5 brain strong tools card — Brain Tools 37-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V75Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 38 (v7.5)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V75.mod19PairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V75.mod19SessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V75.mod19DirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V75.mod19OtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V75.mod19ExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V75.mod19StakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V75.mod19SureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V75.mod19HourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V75.mod19PayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V75.afterTwentyFourWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V75.afterTwentyFourLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V75.twentiethTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V75.currentMod19SessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle minute 19-bhag bucket combo, " +
            "after-24-wins/losses, din-er 20th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v7.5 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
