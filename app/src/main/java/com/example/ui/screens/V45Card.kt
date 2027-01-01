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
import com.example.data.V45
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v4.5 brain strong tools card — Brain Tools 7-er niche jog.
 * Purano feature delete na; journal hisab real purano trade theke,
 * future guarantee na.
 */
@Composable
fun V45Card(result: QuotexAnalysis, journal: List<JournalEntry>,
            payout: Double) {
    val decidedCount = remember(journal) {
        journal.count { it.result == "WIN" || it.result == "LOSS" }
    }
    Spacer(Modifier.height(12.dp))
    Text("🧠 Brain Tools 8 (v4.5)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    if (decidedCount > 0) {
        Text(V45.exactHour(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V45.pairRunPosition(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V45.afterLongBreak(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V45.callPutNet(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V45.priceBand(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V45.screenshotAccuracy(journal), color = TextMuted, fontSize = 12.sp)
        Text(V45.morningEvening(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V45.streakLengths(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V45.lossClustering(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V45.drawdownRecoverTrades(journal), color = AmberNeutral, fontSize = 12.sp)
        Text(V45.activeDayStreak(journal), color = TextSecondary, fontSize = 12.sp)
        Text(V45.stakeTrend(journal), color = TextSecondary, fontSize = 12.sp)
    } else {
        Text("Journal-e Win/Loss mark korle exact hour, pair-run, " +
            "CALL/PUT net, streak length — sob real hisab ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: v4.5 hisab past journal diye; kono signal-i 100% " +
        "sure na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
