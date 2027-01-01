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
import com.example.data.V54
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v5.4 brain strong tools card — Brain Tools 16-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V54Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 17 (v5.4)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V54.sessionWeekdayNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V54.sessionExpiryNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V54.pairPriceBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V54.pairStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V54.pairPayoutBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V54.expiryStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V54.directionStakeOtcNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V54.afterThreeWins(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V54.firstTradeOfSession(journal), color = TextMuted, fontSize = 12.sp)
        Text(V54.beforeLongBreak(journal), color = TextMuted, fontSize = 12.sp)
        Text(V54.currentSessionJournal(journal), color = TextMuted, fontSize = 12.sp)
        Text(V54.currentExpiryOtcJournal(journal, result.expiry.label,
            result.isOtc), color = TextMuted, fontSize = 12.sp)
        Text(V54.stakeQuartileNet(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle session+weekday, " +
            "session+expiry, pair+price, pair+stake, after-3-wins " +
            "— sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v5.4 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
