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
import com.example.data.V57
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v5.7 brain strong tools card — Brain Tools 19-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V57Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 20 (v5.7)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V57.weekdayPriceBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V57.weekdayHourBlockNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V57.sessionSureBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V57.hourBlockPayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V57.hourBlockSureBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V57.hourBlockExpiryNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V57.pairSureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V57.pairHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V57.afterSixWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V57.afterSixLosses(journal), color = TextMuted, fontSize = 12.sp)
        Text(V57.secondTradeOfDay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V57.monthHalfPayoutBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V57.currentWeekdaySessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle weekday+price, " +
            "session+Sure, hour-block combo, after-6-wins/losses, " +
            "din-er 2nd trade — sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v5.7 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
