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
import com.example.data.V68
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v6.8 brain strong tools card — Brain Tools 30-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V68Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 31 (v6.8)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V68.twentyPairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V68.twentySessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V68.twentyDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V68.twentyOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V68.twentyExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V68.twentyStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V68.twentySureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V68.twentyHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V68.twentyPayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V68.afterSeventeenWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V68.afterSeventeenLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V68.thirteenthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V68.currentTwentySessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle 20-minute bucket combo, " +
            "after-17-wins/losses, din-er 13th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v6.8 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
