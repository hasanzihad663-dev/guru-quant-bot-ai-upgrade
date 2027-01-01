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
import com.example.data.V59
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v5.9 brain strong tools card — Brain Tools 21-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V59Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 22 (v5.9)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V59.weekPairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V59.weekSessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V59.weekDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V59.weekOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V59.weekExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V59.weekStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V59.weekSureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V59.weekHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V59.weekPayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V59.afterEightWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V59.afterEightLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V59.fourthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V59.currentWeekSessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle week-of-month combo, " +
            "after-8-wins/losses, din-er 4th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v5.9 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
