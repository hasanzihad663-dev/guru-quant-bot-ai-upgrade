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
import com.example.data.V67
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v6.7 brain strong tools card — Brain Tools 30-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V67Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 30 (v6.7)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V67.fifteenPairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V67.fifteenSessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V67.fifteenDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V67.fifteenOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V67.fifteenExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V67.fifteenStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V67.fifteenSureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V67.fifteenHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V67.fifteenPayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V67.afterSixteenWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V67.afterSixteenLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V67.twelfthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V67.currentFifteenSessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle 15-minute bucket combo, " +
            "after-16-wins/losses, din-er 12th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v6.7 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
