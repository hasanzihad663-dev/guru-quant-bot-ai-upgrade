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
import com.example.data.V70
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v7.0 brain strong tools card — Brain Tools 33-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V70Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 33 (v7.0)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V70.parityPairNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V70.paritySessionNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V70.parityDirectionNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V70.parityOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V70.parityExpiryNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V70.parityStakeBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V70.paritySureBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V70.parityHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V70.parityPayoutBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V70.afterNineteenWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V70.afterNineteenLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V70.fifteenthTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V70.currentParitySessionJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle jor/bijor minute bucket combo, " +
            "after-19-wins/losses, din-er 15th trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v7.0 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
