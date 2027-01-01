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
import com.example.data.V66
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v6.6 brain strong tools card — Brain Tools 29-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V66Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 29 (v6.6)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V66.twelvePairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V66.twelveSessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V66.twelveDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V66.twelveOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V66.twelveExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V66.twelveStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V66.twelveSureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V66.twelveHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V66.twelvePayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V66.afterFifteenWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V66.afterFifteenLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V66.eleventhTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V66.currentTwelveSessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle 12-minute bucket combo, " +
            "after-15-wins/losses, din-er 11th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v6.6 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
