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
import com.example.data.V52
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v5.2 brain strong tools card — Brain Tools 14-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V52Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 15 (v5.2)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V52.tripleSetupNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V52.hourOtcNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V52.weekdayDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V52.payoutDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V52.sureDirectionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V52.sessionOtcNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V52.expiryOtcDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V52.stakeExpiryNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V52.priceDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V52.afterDirectionLossReturn(journal), color = TextMuted, fontSize = 12.sp)
        Text(V52.gapDirectionNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V52.monthHalfDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V52.currentTripleJournal(journal, result.asset.label,
            result.expiry.label, result.signal.name),
            color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle triple setup, hour+OTC, " +
            "weekday+direction, payout+direction, session+OTC " +
            "— sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v5.2 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
