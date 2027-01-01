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
import com.example.data.V58
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v5.8 brain strong tools card — Brain Tools 20-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V58Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 21 (v5.8)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V58.monthHalfWeekdayNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V58.monthHalfPairNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V58.monthHalfExpiryNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V58.monthHalfOtcNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V58.monthHalfStakeBandNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V58.monthHalfSureBandNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V58.monthHalfPriceBandNet(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V58.monthHalfHourBlockNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V58.monthHalfSessionNet(journal), color = TextMuted, fontSize = 12.sp)
        Text(V58.afterSevenWins(journal), color = TextMuted, fontSize = 12.sp)
        Text(V58.afterSevenLosses(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V58.thirdTradeOfDay(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V58.currentHourBlockMonthHalfJournal(journal), color = TextMuted, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle month-half combo, " +
            "after-7-wins/losses, din-er 3rd trade — " +
            "sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v5.8 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
