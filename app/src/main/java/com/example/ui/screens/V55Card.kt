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
import com.example.data.V55
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v5.5 brain strong tools card — Brain Tools 17-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V55Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 18 (v5.5)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V55.sessionStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V55.sessionPayoutBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V55.sureStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V55.surePayoutBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V55.expiryPriceBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V55.directionPayoutBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V55.weekdayStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V55.hourBlockWeekendNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V55.afterFourWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V55.afterFourLosses(journal), color = TextMuted, fontSize = 12.sp)
        Text(V55.lastTradeOfSession(journal), color = TextMuted, fontSize = 12.sp)
        Text(V55.payoutQuartileNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V55.currentWeekdayJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle session+stake, " +
            "sure+payout, weekday+stake, after-4-wins/losses " +
            "— sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v5.5 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
