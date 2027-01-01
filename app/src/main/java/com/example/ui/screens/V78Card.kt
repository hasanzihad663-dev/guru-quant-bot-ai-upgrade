package com.example.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.QuotexAnalysis
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * v7.8 Market Intel card — Brain Tools 40-er niche jog.
 * Asol Order Book, Long/Short Ratio, Whale Trade, Liquidation
 * (asol filled, fake map na), Pair Correlation, Volatility
 * Regime — shob real public API, key lage na. Data na pele
 * honest note, fake number na. Purano feature delete na.
 */
@Composable
fun V78Card(result: QuotexAnalysis) {
    Spacer(Modifier.height(12.dp))
    Text("🌐 Market Intel (v7.8)", color = TextPrimary, fontSize = 15.sp,
        fontWeight = FontWeight.Bold)
    // Mot analysis check: asol reasons list theke guna, banano na
    val motCheck = result.reasons.map { it.name }.distinct().size
    Text("Mot analysis check: ${motCheck}ta", color = TextPrimary,
        fontSize = 13.sp, fontWeight = FontWeight.Bold)
    if (result.marketIntelLines.isNotEmpty()) {
        result.marketIntelLines.forEach { line ->
            Text(line, color = TextSecondary, fontSize = 12.sp)
        }
    } else {
        Text("Scan korle order book, long/short, whale, liquidation, " +
            "correlation, volatility, taker, CVD, dominance, " +
            "breadth, basis, put/call, news, altseason — " +
            "real data ekhane dekhabe.",
            color = TextMuted, fontSize = 11.sp)
    }
    Text("Note: Quotex-er official API nai — eta external market " +
        "data, OTC price alada hote pare. Kono signal-i 100% sure " +
        "na, win guarantee na, age demo-te test koro.",
        color = EmeraldBull, fontSize = 11.sp)
}
