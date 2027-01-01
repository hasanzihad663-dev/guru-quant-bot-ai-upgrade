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
import com.example.data.V77
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v7.7 brain strong tools card — Brain Tools 39-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V77Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 40 (v7.7)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V77.mod29PairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V77.mod29SessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V77.mod29DirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V77.mod29OtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V77.mod29ExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V77.mod29StakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V77.mod29SureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V77.mod29HourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V77.mod29PayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V77.afterTwentySixWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V77.afterTwentySixLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V77.twentySecondTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V77.currentMod29SessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle minute 29-bhag bucket combo, " +
            "after-26-wins/losses, din-er 22nd trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v7.7 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
