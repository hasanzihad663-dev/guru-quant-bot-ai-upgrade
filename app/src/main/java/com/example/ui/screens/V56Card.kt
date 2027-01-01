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
import com.example.data.V56
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v5.6 brain strong tools card — Brain Tools 18-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V56Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 19 (v5.6)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V56.weekdayPayoutBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V56.weekdaySureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V56.hourBlockStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V56.afterFiveWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V56.afterFiveLosses(journal), color = TextMuted, fontSize = 12.sp)
        Text(V56.firstTradeOfDay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V56.lastTradeOfDay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V56.pricePayoutBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V56.stakePayoutBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V56.sessionPriceBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V56.pairWeekendNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V56.expiryWeekendNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V56.currentHourBlockJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle weekday+payout, " +
            "hour-block+stake, after-5-wins/losses, din-er " +
            "prothom/sesh trade — sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v5.6 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
