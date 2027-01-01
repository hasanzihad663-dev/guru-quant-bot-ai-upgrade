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
import com.example.data.V44
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v4.4 brain strong tools card — Brain Tools 6-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V44Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 7 (v4.4)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    Text(V44.winsNeededNext10(journal, payout), color = AmberNeutral, fontSize = 12.sp)
    if (decidedCount > 0) {
        Text(V44.equitySlope(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V44.pairSwitchAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V44.directionRepeatAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V44.minuteBucket(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V44.stakeSizeSplit(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V44.confidenceSpread(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V44.worstRunNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V44.stakeChangeAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V44.gapBucketAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V44.volumeWinCorrelation(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V44.drawdownNow(journal), color = AmberNeutral, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle equity slope, pair switch, " +
            "stake split, drawdown — sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v4.4 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
