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
import com.example.data.V76
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v7.6 brain strong tools card — Brain Tools 38-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V76Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 39 (v7.6)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V76.mod23PairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V76.mod23SessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V76.mod23DirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V76.mod23OtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V76.mod23ExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V76.mod23StakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V76.mod23SureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V76.mod23HourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V76.mod23PayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V76.afterTwentyFiveWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V76.afterTwentyFiveLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V76.twentyFirstTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V76.currentMod23SessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle minute 23-bhag bucket combo, " +
            "after-25-wins/losses, din-er 21st trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v7.6 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
