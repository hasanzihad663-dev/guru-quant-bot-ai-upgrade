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
import com.example.data.V60
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v6.0 brain strong tools card — Brain Tools 22-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V60Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 23 (v6.0)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V60.minutePairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V60.minuteSessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V60.minuteDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V60.minuteOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V60.minuteExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V60.minuteStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V60.minuteSureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V60.minuteHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V60.minutePayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V60.afterNineWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V60.afterNineLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V60.fifthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V60.currentMinuteSessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle minute-quarter combo, " +
            "after-9-wins/losses, din-er 5th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v6.0 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
