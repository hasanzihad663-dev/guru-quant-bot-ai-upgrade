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
import com.example.data.V74
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v7.4 brain strong tools card — Brain Tools 36-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V74Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 37 (v7.4)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V74.mod17PairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V74.mod17SessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V74.mod17DirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V74.mod17OtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V74.mod17ExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V74.mod17StakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V74.mod17SureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V74.mod17HourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V74.mod17PayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V74.afterTwentyThreeWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V74.afterTwentyThreeLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V74.nineteenthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V74.currentMod17SessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle minute 17-bhag bucket combo, " +
            "after-23-wins/losses, din-er 19th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v7.4 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
