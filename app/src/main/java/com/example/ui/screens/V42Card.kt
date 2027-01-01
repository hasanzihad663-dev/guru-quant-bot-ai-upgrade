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
import com.example.data.V42
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v4.2 brain strong tools card — Brain Tools 4-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V42Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 5 (v4.2)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    Text(V42.exactSetupHistory(journal, result.asset.label,
        result.signal.name, result.expiry.label, result.isOtc),
        color = AmberNeutral, fontSize = 12.sp)
    Text(V42.nearSureHistory(journal, result.confidencePct),
        color = TextSecondary, fontSize = 12.sp)
    Text(V42.nearPayoutHistory(journal, payout),
        color = TextSecondary, fontSize = 12.sp)
    if (decidedCount > 0) {
        Text(V42.winUncertainty(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V42.roiOnStake(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V42.payoffRatio(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V42.outlierShare(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V42.stakeVariation(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V42.trimmedNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V42.equityPositiveShare(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V42.recoveryFactor(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V42.activeDayDensity(journal), color = TextSecondary, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle exact setup record, win% " +
            "uncertainty, ROI, payoff — sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v4.2 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
