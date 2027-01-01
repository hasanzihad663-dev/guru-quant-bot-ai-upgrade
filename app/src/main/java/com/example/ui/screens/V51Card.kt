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
import com.example.data.V51
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v5.1 brain strong tools card — Brain Tools 13-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V51Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 14 (v5.1)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V51.pairDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V51.expiryDirectionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V51.otcExpiryNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V51.sureExpiryRank(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V51.stakeDirectionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V51.priceBandAccuracy(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V51.exactSureRank(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V51.weekdayOtcNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V51.sessionDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V51.pairSwitchDirection(journal), color = TextMuted, fontSize = 12.sp)
        Text(V51.densityTrendHalves(journal), color = TextMuted, fontSize = 12.sp)
        Text(V51.afterPairLossReturn(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V51.currentPairDirectionJournal(journal, result.asset.label,
            result.signal.name), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle pair+direction net, " +
            "expiry+direction, OTC+expiry, price band, session+direction " +
            "— sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v5.1 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
