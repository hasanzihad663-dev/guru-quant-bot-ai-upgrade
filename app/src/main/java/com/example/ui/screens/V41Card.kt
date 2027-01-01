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
import com.example.data.V41
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v4.1 brain strong tools card — Brain Tools 3-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V41Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }

    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 4 (v4.1)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)

    // Ekhonkar signal-er ager record sobsomoy dekhao
    Text(V41.currentSignalHistory(journal, result.asset.label,
        result.signal.name),
        color = AmberNeutral, fontSize = 12.sp)

    if (decidedCount > 0) {
        Text(V41.sureCalibration(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V41.pairConcentration(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V41.pairNetRank(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V41.stakeAfterLoss(journal),
            color = AmberNeutral, fontSize = 12.sp)
        Text(V41.halfSplitForm(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V41.alternationRate(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V41.drawdownRecovery(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V41.busyDayAccuracy(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V41.jointQuality(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V41.perTradeSharpe(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V41.threeHourBlock(journal),
            color = TextSecondary, fontSize = 12.sp)
        Text(V41.todayVsAverage(journal, System.currentTimeMillis()),
            color = TextSecondary, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle Sure% calibration, pair " +
            "concentration, revenge-stake check — sob real hisab ekhane " +
            "dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }

    Text("Note: v4.1 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
