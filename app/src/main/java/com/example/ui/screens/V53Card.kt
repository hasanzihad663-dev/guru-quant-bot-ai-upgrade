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
import com.example.data.V53
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v5.3 brain strong tools card — Brain Tools 15-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V53Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 16 (v5.3)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V53.pairOtcNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V53.pairSessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V53.pairWeekdayNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V53.expiryWeekdayNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V53.sureOtcNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V53.stakeOtcNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V53.payoutOtcNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V53.priceOtcNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V53.weekendDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V53.directionShareTrend(journal), color = TextMuted, fontSize = 12.sp)
        Text(V53.afterThreeLosses(journal), color = TextMuted, fontSize = 12.sp)
        Text(V53.afterDirectionRun(journal), color = TextMuted, fontSize = 12.sp)
        Text(V53.currentPairOtcJournal(journal, result.asset.label,
            result.isOtc), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle pair+OTC, pair+session, " +
            "pair+weekday, expiry+weekday, Sure+OTC " +
            "— sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v5.3 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
