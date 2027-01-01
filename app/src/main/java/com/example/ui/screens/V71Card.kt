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
import com.example.data.V71
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v7.1 brain strong tools card — Brain Tools 34-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V71Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 34 (v7.1)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V71.mod7PairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V71.mod7SessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V71.mod7DirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V71.mod7OtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V71.mod7ExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V71.mod7StakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V71.mod7SureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V71.mod7HourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V71.mod7PayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V71.afterTwentyWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V71.afterTwentyLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V71.sixteenthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V71.currentMod7SessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle minute 7-bhag bucket combo, " +
            "after-20-wins/losses, din-er 16th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v7.1 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
