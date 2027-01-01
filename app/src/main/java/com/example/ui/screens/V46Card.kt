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
import com.example.data.V46
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v4.6 brain strong tools card — Brain Tools 8-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V46Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 9 (v4.6)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V46.currentDrought(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V46.rollingFiveNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V46.intradayDrawdown(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V46.profitLockReplay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V46.dailyStopLossReplay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V46.skipFirstReplay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V46.onlyAfterWinReplay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V46.pairDiversity(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V46.sureMedianWinLoss(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V46.payoutMedianWinLoss(journal), color = TextMuted, fontSize = 12.sp)
        Text(V46.gapRegularity(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V46.roundStakeBias(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle drought, rolling net, " +
            "profit-lock/stop-loss replay, pair diversity — sob real " +
            "hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v4.6 replay past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
