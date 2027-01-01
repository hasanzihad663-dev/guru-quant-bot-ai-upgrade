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
import com.example.data.V49
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v4.9 brain strong tools card — Brain Tools 11-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V49Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 12 (v4.9)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V49.revengeStakeReplay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V49.onlyBestPairReplay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V49.skipWorstHourReplay(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V49.restDayAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V49.recoveryDaysAvg(journal), color = TextMuted, fontSize = 12.sp)
        Text(V49.hourDensityAccuracy(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V49.pairExpiryNetRank(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V49.otcWeekendNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V49.stakeEscalationRun(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V49.samePairFlipAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V49.quickAfterWinAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V49.confidenceNowVsJournal(journal, result.confidencePct),
            color = TextMuted, fontSize = 12.sp)
        Text(V49.payoutNowVsJournal(journal, payout),
            color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle revenge-stake replay, " +
            "best-pair replay, rest-day, recovery days, hour-density, " +
            "OTC-weekend net — sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v4.9 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
