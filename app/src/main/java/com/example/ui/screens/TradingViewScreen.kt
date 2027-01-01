package com.example.ui.screens

import android.graphics.Bitmap
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.QuotexAsset
import com.example.data.Timeframe
import com.example.data.TradingViewSymbols
import com.example.ui.QuantUiState
import com.example.ui.QuantViewModel
import com.example.ui.components.QuantCard
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

/**
 * TradingView chart — official TradingView widget embed (tv.js).
 * Chart dekhe nijer analysis + bot signal miliye trade neyar jonno.
 * Kono "sure trade" guarantee nai — probability disclaimer ache.
 */
@Composable
fun TradingViewScreen(state: QuantUiState, vm: QuantViewModel) {
    var asset by remember { mutableStateOf(state.settings.quotexAsset) }
    var timeframe by remember { mutableStateOf(Timeframe.M5) }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }
    val botAnalysis by vm.quotexAnalysis.collectAsStateWithLifecycle()

    val symbol = TradingViewSymbols.forQuotexAsset(asset)
    val interval = TradingViewSymbols.intervalFor(timeframe)

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "TradingView Chart",
            color = TextPrimary, fontSize = 22.sp,
            fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold
        )
        Text(
            "Official TradingView widget · $symbol · dark theme · RSI + MACD study",
            color = TextMuted, fontSize = 12.sp
        )
        Spacer(Modifier.height(10.dp))

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuotexAsset.entries.forEach { a ->
                FilterChip(
                    selected = asset == a,
                    onClick = {
                        asset = a
                        vm.setQuotexSelection(
                            a, state.settings.quotexExpiry, state.settings.quotexIsOtc
                        )
                    },
                    label = { Text(a.label) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Timeframe.M1, Timeframe.M5, Timeframe.M15,
                Timeframe.H1, Timeframe.H4, Timeframe.D1
            ).forEach { tf ->
                FilterChip(
                    selected = timeframe == tf,
                    onClick = { timeframe = tf },
                    label = { Text(tf.label) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        // Bot signal summary (thakle) — chart-er sathe miliye dekho
        val analysis = botAnalysis
        if (analysis != null && analysis.asset == asset) {
            QuantCard(Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        "Bot Signal: ${analysis.signal.label} · " +
                            "Confidence ${analysis.confidencePct}%",
                        color = EmeraldBull, fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "🤖 Auto Decision: ${analysis.autoBreakdown ?: ""}",
                        color = TextSecondary, fontSize = 12.sp
                    )
                    Text(
                        "Decision real server data hisab theke automatic ashe. " +
                            "TradingView chart dekhar jonno — widget theke " +
                            "programmatic indicator pora jay na, tai fake " +
                            "kore bola hoy na.",
                        color = TextMuted, fontSize = 11.sp
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val html = remember(symbol, interval, reloadKey) {
                tradingViewHtml(symbol, interval)
            }
            AndroidView(
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        setBackgroundColor(android.graphics.Color.parseColor("#0B1526"))
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(
                                view: WebView?, url: String?, favicon: Bitmap?
                            ) {
                                loading = true
                                loadError = null
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                loading = false
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                if (request?.isForMainFrame == true) {
                                    loading = false
                                    loadError =
                                        "TradingView chart load holo na. " +
                                            "Internet check kore abar try koro."
                                }
                            }
                        }
                        loadDataWithBaseURL(
                            "https://www.tradingview.com/", html,
                            "text/html", "UTF-8", null
                        )
                    }
                },
                update = { webView ->
                    val tag = "$symbol|$interval|$reloadKey"
                    if (webView.tag != tag) {
                        webView.tag = tag
                        webView.loadDataWithBaseURL(
                            "https://www.tradingview.com/", html,
                            "text/html", "UTF-8", null
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            if (loading && loadError == null) {
                Column(
                    Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = EmeraldBull)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "TradingView chart load hocche…",
                        color = TextSecondary, fontSize = 13.sp
                    )
                }
            }
            if (loadError != null) {
                Column(
                    Modifier
                        .align(Alignment.Center)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(loadError!!, color = AmberNeutral, fontSize = 14.sp)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { reloadKey++ }) {
                        Text("Abar Try Koro")
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "⚠ TradingView chart analysis-e help kore, kintu kono chart-i " +
                "\"sure trade\" guarantee dey na. Signal probability — " +
                "nijer analysis + bot signal miliye, demo-te practice kore trade nao.",
            color = AmberNeutral, fontSize = 11.sp
        )
    }
}

/** Official TradingView widget embed HTML (tv.js). */
private fun tradingViewHtml(symbol: String, interval: String): String = """
<!DOCTYPE html>
<html>
<head>
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<style>
  html, body { margin:0; padding:0; height:100%; background:#0B1526; }
  #tv_chart { width:100%; height:100%; }
</style>
</head>
<body>
<div id="tv_chart"></div>
<script type="text/javascript" src="https://s3.tradingview.com/tv.js"></script>
<script type="text/javascript">
new TradingView.widget({
  "autosize": true,
  "symbol": "$symbol",
  "interval": "$interval",
  "timezone": "Etc/UTC",
  "theme": "dark",
  "style": "1",
  "locale": "en",
  "backgroundColor": "rgba(11, 21, 38, 1)",
  "gridColor": "rgba(36, 54, 80, 0.6)",
  "hide_side_toolbar": false,
  "allow_symbol_change": true,
  "studies": ["STD;RSI", "STD;MACD"],
  "container_id": "tv_chart"
});
</script>
</body>
</html>
""".trimIndent()
