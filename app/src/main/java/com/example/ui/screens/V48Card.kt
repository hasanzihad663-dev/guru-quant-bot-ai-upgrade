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
import com.example.data.V48
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v4.8 brain strong tools card — Brain Tools 10-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V48Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 11 (v4.8)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V48.greenDayShare(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V48.lossDayNextDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V48.tradesSincePeak(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V48.stakeAfterWin(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V48.expirySwitchAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V48.directionSwitchAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V48.payoutDropAccuracy(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V48.hourNetRank(journal), color = TextMuted, fontSize = 12.sp)
        Text(V48.weekdayNetRank(journal), color = TextMuted, fontSize = 12.sp)
        Text(V48.assetClassNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V48.breakAfterLossReplay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V48.capStakeReplay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V48.journalCompleteness(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle green-day, loss-day next, " +
            "peak distance, switch accuracy, asset-class net, replay — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v4.8 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
