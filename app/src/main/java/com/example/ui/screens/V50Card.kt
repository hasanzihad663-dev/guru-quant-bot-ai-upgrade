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
import com.example.data.V50
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v5.0 brain strong tools card — Brain Tools 12-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V50Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 13 (v5.0)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V50.directionOtcNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V50.highSureDirection(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V50.payoutExpiryRank(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V50.hourDirectionRank(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V50.newPairFirstTrade(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V50.returnToPairGap(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V50.expiryRunPosition(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V50.directionRunLength(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V50.expectancyByDirection(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V50.sureTrendHalves(journal), color = TextMuted, fontSize = 12.sp)
        Text(V50.payoutTrendHalves(journal), color = TextMuted, fontSize = 12.sp)
        Text(V50.blockFirstTrade(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V50.currentDirectionJournal(journal, result.signal.name),
            color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle direction+OTC net, " +
            "high-Sure direction, payout+expiry rank, new-pair first " +
            "trade, direction run — sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v5.0 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
