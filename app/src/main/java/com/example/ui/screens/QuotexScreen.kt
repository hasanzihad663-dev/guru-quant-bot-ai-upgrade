package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.QuotexAsset
import com.example.data.QuotexCategory
import com.example.data.QuotexExpiry
import com.example.data.QuotexSignal
import com.example.ui.QuantUiState
import com.example.ui.QuantViewModel
import com.example.ui.components.QuantCard
import com.example.ui.components.SignalGaugeArc
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardElevated
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanVector
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun QuotexScreen(state: QuantUiState, vm: QuantViewModel) {
    val analysis by vm.quotexAnalysis.collectAsStateWithLifecycle()
    val isAnalyzing by vm.isQuotexAnalyzing.collectAsStateWithLifecycle()
    val error by vm.quotexError.collectAsStateWithLifecycle()
    val journal by vm.journal.collectAsStateWithLifecycle()

    // Floating scan icon-er sathe sync: selection settings theke ashe, bodlale save hoy
    var category by remember { mutableStateOf(state.settings.quotexAsset.category) }
    var asset by remember { mutableStateOf(state.settings.quotexAsset) }
    var expiry by remember { mutableStateOf(state.settings.quotexExpiry) }
    var isOtc by remember { mutableStateOf(state.settings.quotexIsOtc) }
    var payoutText by remember {
        mutableStateOf(state.settings.payoutPct.toInt().toString())
    }
    var stakeText by remember { mutableStateOf("10") }
    var countdownSec by remember { mutableIntStateOf(0) }
    var capitalText by remember { mutableStateOf("100") }
    var dailyLimitText by remember { mutableStateOf("10") }
    var entryAlert by remember { mutableStateOf(false) }
    val scanResults by vm.quotexScan.collectAsStateWithLifecycle()
    val isScanning by vm.isScanning.collectAsStateWithLifecycle()
    val context2 = androidx.compose.ui.platform.LocalContext.current
    // v1.8: floating scan-e pair+server auto change hole Quotex tab-o
    // sathe sathe update hobe (settings theke sync)
    val autoSwitchNote by com.example.data.BotStateHolder.autoSwitchNote
        .collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(
        state.settings.quotexAsset, state.settings.quotexExpiry,
        state.settings.quotexIsOtc
    ) {
        asset = state.settings.quotexAsset
        category = state.settings.quotexAsset.category
        expiry = state.settings.quotexExpiry
        isOtc = state.settings.quotexIsOtc
    }

    // v8.7: floating scan theke auto journal save hole screen
    // kholar somoy + Quotex theke app-e fire ele (ON_RESUME)
    // notun pending entry gula sathe sathe dekhabe
    LaunchedEffect(Unit) { vm.reloadJournal() }
    val lifecycleOwner =
        androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver {
                _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                vm.reloadJournal()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Entry alert: notun candle shuru hole notification
    LaunchedEffect(countdownSec) {
        val result = analysis
        if (entryAlert && result != null &&
            result.signal != QuotexSignal.WAIT &&
            countdownSec >= expiry.candleTf.krakenMinutes * 60 - 1
        ) {
            val nm = context2.getSystemService(
                android.content.Context.NOTIFICATION_SERVICE
            ) as android.app.NotificationManager
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    android.app.NotificationChannel(
                        "entry_alert", "Entry Alert",
                        android.app.NotificationManager.IMPORTANCE_HIGH
                    )
                )
            }
            val notif = androidx.core.app.NotificationCompat.Builder(context2, "entry_alert")
                .setSmallIcon(com.example.R.mipmap.ic_launcher)
                .setContentTitle("Entry Time: ${result.asset.label} ${result.signal.name}")
                .setContentText("Notun candle shuru — confidence ${result.confidencePct}%")
                .setAutoCancel(true)
                .build()
            runCatching { nm.notify(7701, notif) }
        }
    }

    // Next candle countdown (expiry timeframe onujayi)
    LaunchedEffect(expiry) {
        while (true) {
            val nowSec = System.currentTimeMillis() / 1000
            val tfSec = expiry.candleTf.krakenMinutes * 60L
            countdownSec = (tfSec - (nowSec % tfSec)).toInt()
            delay(500)
        }
    }

    val payout = payoutText.toDoubleOrNull() ?: 0.0
    val stake = stakeText.toDoubleOrNull() ?: 0.0

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            "Quotex Mode · v9.3",
            color = TextPrimary, fontSize = 22.sp,
            fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold
        )
        Text(
            "CALL (Upor) / PUT (Niche) signal — real market data diye analysis",
            color = TextMuted, fontSize = 12.sp
        )
        Text(
            vm.twelveDataStatusLine(),
            color = AmberNeutral, fontSize = 11.sp
        )
        Spacer(Modifier.height(10.dp))

        // Honesty banner — chhoto, tap korle bistarito khulbe
        var warningExpanded by remember { mutableStateOf(false) }
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AmberNeutral.copy(alpha = 0.12f))
                .border(1.dp, AmberNeutral.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                .clickable { warningExpanded = !warningExpanded }
                .padding(12.dp)
        ) {
            Text(
                if (warningExpanded) {
                    "⚠ Sotyi kotha: Quotex-er official API nai, tai app Quotex-e " +
                        "login/connect kore na. Analysis hoy real external market " +
                        "data diye. Quotex OTC price Quotex-er nijer price — external " +
                        "data theke alada hote pare, bishesh kore weekend-e. Signal " +
                        "probability, guarantee na. Binary option high risk — age " +
                        "demo account-e practice koro. (Chhoto korte tap koro)"
                } else {
                    "⚠ Quotex-er official API nai — real external data diye " +
                        "analysis, OTC price alada hote pare. Signal guarantee na, " +
                        "demo-te practice koro. Bist... tap koro"
                },
                color = AmberNeutral, fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(12.dp))

        // v8.9 GOLDX Tools — uporei, lukano na. Auto Pilot
        // v9.2 robot sorano, auto scan sobsomoy ON.
        V89GoldxCard(
            state = state,
            vm = vm,
            analysis = analysis,
            journal = journal,
            asset = asset,
            expiry = expiry,
            isOtc = isOtc,
            payout = payout,
            isAnalyzing = isAnalyzing,
            onSelectionApplied = { a, e, otc ->
                asset = a
                category = a.category
                expiry = e
                isOtc = otc
            }
        )
        Spacer(Modifier.height(12.dp))

        // v9.7 Signal Center: Screenshot/Live/News/History
        V97SignalCenterCard(
            vm = vm,
            analysis = analysis,
            journal = journal,
            asset = asset,
            expiry = expiry,
            isOtc = isOtc,
            isAnalyzing = isAnalyzing,
            onSelectionApplied = { a, e, otc ->
                asset = a
                category = a.category
                expiry = e
                isOtc = otc
            }
        )
        Spacer(Modifier.height(12.dp))

        // Market session (UTC time diye real hisab)
        QuantCard(Modifier.fillMaxWidth()) {
            val utcHour = java.time.ZonedDateTime.now(java.time.ZoneOffset.UTC).hour
            val asia = utcHour in 0..8
            val london = utcHour in 8..16
            val newYork = utcHour in 13..21
            Column {
                Text(
                    "⏰ Best Time Alert · Market Session (UTC ${utcHour}:00)",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
                Text(
                    "Asia ${if (asia) "🟢 Open" else "⚪ Closed"} · " +
                        "London ${if (london) "🟢 Open" else "⚪ Closed"} · " +
                        "New York ${if (newYork) "🟢 Open" else "⚪ Closed"}",
                    color = TextSecondary, fontSize = 13.sp
                )
                Text(
                    when {
                        london && newYork ->
                            "London + New York overlap — market sobcheye active, " +
                                "forex/gold-e valo movement hoy."
                        london || newYork ->
                            "Ekta boro session open ache — movement thakar kotha."
                        asia ->
                            "Asia session — movement kom thakte pare, sabdhane trade koro."
                        else ->
                            "Boro session bondho — market flat thakte pare, " +
                                "OTC-te aro sabdhan."
                    },
                    color = TextMuted, fontSize = 12.sp
                )
                // v2.4 Best Time Alert: porer valo window kokhon
                Text(
                    when {
                        london && newYork ->
                            "🔥 Ekhon-i best time (London+NY overlap) — " +
                                "valo signal ashar somoy."
                        utcHour < 8 ->
                            "⏳ Best time London open (UTC 8:00) — " +
                                "${8 - utcHour} ghonta baki."
                        utcHour < 13 ->
                            "⏳ Best time London+NY overlap (UTC 13:00) — " +
                                "${13 - utcHour} ghonta baki."
                        utcHour < 21 ->
                            "🕐 New York session cholche — movement thakbe."
                        else ->
                            "⏳ Best time kal London open (UTC 8:00)."
                    },
                    color = EmeraldBull, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuotexCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                asset = QuotexAsset.entries.first { it.category == cat }
                                vm.setQuotexSelection(asset, expiry, isOtc)
                            },
                            label = { Text(cat.label) }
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
                    QuotexAsset.entries.filter { it.category == category }
                        .forEach { a ->
                            FilterChip(
                                selected = asset == a,
                                onClick = {
                                    asset = a
                                    vm.setQuotexSelection(a, expiry, isOtc)
                                },
                                label = { Text(a.label) }
                            )
                        }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isOtc,
                        onClick = {
                            isOtc = true
                            vm.setQuotexSelection(asset, expiry, true)
                        },
                        label = { Text("OTC") }
                    )
                    FilterChip(
                        selected = !isOtc,
                        onClick = {
                            isOtc = false
                            vm.setQuotexSelection(asset, expiry, false)
                        },
                        label = { Text("Live Market") }
                    )
                }
                Text(
                    if (isOtc) {
                        "OTC mode: Quotex OTC price external data theke alada " +
                            "hote pare, signal sabdhane nao."
                    } else {
                        "Live mode: external real market data-r sathe mil thakar " +
                            "somvabona beshi."
                    },
                    color = TextMuted, fontSize = 11.sp
                )
                Spacer(Modifier.height(12.dp))
                Text("Expiry Time", color = TextSecondary, fontSize = 13.sp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuotexExpiry.entries.forEach { exp ->
                        FilterChip(
                            selected = expiry == exp,
                            onClick = {
                                expiry = exp
                                vm.setQuotexSelection(asset, exp, isOtc)
                            },
                            label = { Text(exp.label) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = payoutText,
                        onValueChange = {
                            payoutText = com.example.data.V35.sanitizeDecimal(it)
                            payoutText.toDoubleOrNull()?.let { v -> vm.setPayoutPct(v) }
                        },
                        label = { Text("Payout %") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stakeText,
                        onValueChange = { stakeText = com.example.data.V35.sanitizeDecimal(it) },
                        label = { Text("Trade Amount ($)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (payout > 0 && stake > 0) {
                    Text(
                        "Jitle profit: $${"%.2f".format(stake * payout / 100)} · " +
                            "Harle loss: $${"%.2f".format(stake)}",
                        color = TextSecondary, fontSize = 12.sp,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "🎯 High Sure Mode (${state.settings.highSureThreshold}%)",
                            color = TextPrimary, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Strong confluence na hole WAIT. Confidence score, " +
                                "win guarantee na. Backtest calibration-e Sure% cap 65%.",
                            color = TextMuted, fontSize = 11.sp
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = state.settings.highSureMode,
                        onCheckedChange = { vm.setHighSureMode(it) }
                    )
                }
                if (state.settings.highSureMode) {
                    Text(
                        "Threshold: ${state.settings.highSureThreshold}% (50–100) — " +
                            "Sure ei % ba beshi holei trade nite bolbe " +
                            "(blocker thakle karon dekhabe). Sure% calibrated cap 65%, " +
                            "tai threshold 66%+ dile signal asbe na. 62-65 valo range.",
                        color = TextSecondary, fontSize = 12.sp
                    )
                    Slider(
                        value = state.settings.highSureThreshold.toFloat(),
                        onValueChange = {
                            vm.setHighSureThreshold(it.toInt())
                        },
                        valueRange = 50f..100f, steps = 49
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "💪 Strong Signal Mode (v7.9)",
                            color = TextPrimary, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "ON thakle 'Ekhon nao' shudhu strong signal-e: " +
                                "Sure threshold par + score 35+ + " +
                                "confirmation beshi + news/flat nai. " +
                                "Direction dekhabe, strong na hole karon " +
                                "shoho 'nio na' bolbe. Win guarantee na.",
                            color = TextMuted, fontSize = 11.sp
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = state.settings.strongSignalMode,
                        onCheckedChange = { vm.setStrongSignalMode(it) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "🧪 Demo Practice Mode (v9.6)",
                            color = TextPrimary, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "ON thakle card-e DEMO PRACTICE lekha shoho " +
                                "demo-te practice-er jonno nao ektu beshi " +
                                "dekhabe. Real trade-er niyom ager motoi " +
                                "kora thakbe — real-e eta diye trade nio na. " +
                                "Win guarantee na.",
                            color = TextMuted, fontSize = 11.sp
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = state.settings.demoPracticeMode,
                        onCheckedChange = { vm.setDemoPracticeMode(it) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "↩️ Fade / Mean-Reversion Mode (v9.9)",
                            color = TextPrimary, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Default OFF. ON thakle boro spike/" +
                                "exhaustion-e strong evidence hole " +
                                "ulta direction, evidence kom hole " +
                                "CENTER. Normal market-e ager motoi. " +
                                "Win guarantee na, demo-te test koro.",
                            color = TextMuted, fontSize = 11.sp
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = state.settings.fadeMode,
                        onCheckedChange = { vm.setFadeMode(it) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "🔒 Signal Lock (v8.0)",
                            color = TextPrimary, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "ON thakle ek candle-e ekbar strong signal " +
                                "lock hobe, candle shesh na hole card-e " +
                                "lock kora signal-i thakbe, majhe bodlabe " +
                                "na. Notun candle-e notun signal.",
                            color = TextMuted, fontSize = 11.sp
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = state.settings.signalLockEnabled,
                        onCheckedChange = { vm.setSignalLock(it) }
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "🧊 Loss Cooldown (v7.9)",
                            color = TextPrimary, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Journal-e porpor 3 loss hole 30 minute " +
                                "'nio na' bolbe.",
                            color = TextMuted, fontSize = 11.sp
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = state.settings.lossCooldownEnabled,
                        onCheckedChange = { vm.setLossCooldown(it) }
                    )
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "🎯 Daily Target Lock (v7.9)",
                            color = TextPrimary, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Diner target profit hole lock note dibe. " +
                                "Target 0 = off.",
                            color = TextMuted, fontSize = 11.sp
                        )
                    }
                    androidx.compose.material3.Switch(
                        checked = state.settings.dailyTargetLockEnabled,
                        onCheckedChange = { vm.setDailyTargetLock(it) }
                    )
                }
                var targetText by remember(state.settings.dailyTargetAmount) {
                    mutableStateOf(
                        if (state.settings.dailyTargetAmount > 0)
                            state.settings.dailyTargetAmount.toInt().toString()
                        else ""
                    )
                }
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { v ->
                        targetText = v.filter { it.isDigit() || it == '.' }
                        vm.setDailyTargetAmount(
                            targetText.toDoubleOrNull() ?: 0.0
                        )
                    },
                    label = { Text("Daily target profit (taka/$)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "⚡ Pro Feature",
                    color = TextPrimary, fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "40ta pattern (bullish 20 + bearish 20), divergence, squeeze — " +
                        "shob real candle hisab, " +
                        "signal karon-e dekhabe.",
                    color = TextMuted, fontSize = 11.sp
                )
                @Composable
                fun ProToggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(title, color = TextSecondary, fontSize = 13.sp,
                            modifier = Modifier.weight(1f))
                        androidx.compose.material3.Switch(
                            checked = checked, onCheckedChange = onChange
                        )
                    }
                }
                ProToggle("🕯 Candlestick Pattern Library (40ta pattern)",
                    state.settings.candlestickPatterns) { vm.setCandlestickPatterns(it) }
                ProToggle("📐 RSI Divergence",
                    state.settings.rsiDivergence) { vm.setRsiDivergence(it) }
                ProToggle("🎈 Bollinger Squeeze / Breakout Alert",
                    state.settings.bollingerSqueezeAlert) { vm.setBollingerSqueezeAlert(it) }
                ProToggle("🛡 Streak Guard (por por loss-e WAIT)",
                    state.settings.streakGuard) { vm.setStreakGuard(it) }
                if (state.settings.streakGuard) {
                    Text(
                        "Por por ${state.settings.streakLossLimit} loss hole WAIT mode",
                        color = TextSecondary, fontSize = 12.sp
                    )
                    Slider(
                        value = state.settings.streakLossLimit.toFloat(),
                        onValueChange = { vm.setStreakLossLimit(it.toInt()) },
                        valueRange = 2f..6f, steps = 3
                    )
                }
                ProToggle(
                    "💸 Payout Filter (payout kom hole WAIT + karon)",
                    state.settings.payoutFilterEnabled
                ) { vm.setPayoutFilterEnabled(it) }
                if (state.settings.payoutFilterEnabled) {
                    Text(
                        "Payout ${state.settings.minPayoutPct.toInt()}% er " +
                            "niche hole signal WAIT, karon card-e dekhabe. " +
                            "Uporer Payout % ghore Quotex-er payout bosao " +
                            "(default 80%).",
                        color = TextSecondary, fontSize = 12.sp
                    )
                    Slider(
                        value = state.settings.minPayoutPct.toFloat(),
                        onValueChange = { vm.setMinPayoutPct(it.toDouble()) },
                        valueRange = 50f..95f
                    )
                }
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { vm.analyzeQuotex(asset, expiry, isOtc) },
                    enabled = !isAnalyzing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = TextPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Analysis Cholche…")
                    } else {
                        Text(
                            "📊  SIGNAL NAO",
                            fontWeight = FontWeight.Bold, fontSize = 16.sp
                        )
                    }
                }
                Text(
                    "Next candle shuru hote baki: ${countdownSec}s — " +
                        "notun candle-er shurute entry nile valo hoy.",
                    color = CyanVector, fontSize = 12.sp,
                    fontFamily = JetBrainsMonoFontFamily
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Entry Alert Notification",
                        color = TextSecondary, fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    androidx.compose.material3.Switch(
                        checked = entryAlert,
                        onCheckedChange = { entryAlert = it }
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (error != null) {
            QuantCard(Modifier.fillMaxWidth()) {
                Text("Data paoa gelo na: $error", color = CrimsonBear, fontSize = 13.sp)
                Text(
                    "Fake signal dekhano hobe na. Internet/server check kore abar try koro, " +
                        "ba onno asset select koro.",
                    color = TextMuted, fontSize = 12.sp
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        analysis?.let { result ->
            // v2.5: boro label direction score diye (BUY/SELL/CENTER),
            // trade neya jabe kina niche instruction-e (take gate)
            val color = when (result.directionSignal) {
                QuotexSignal.CALL -> EmeraldBull
                QuotexSignal.PUT -> CrimsonBear
                QuotexSignal.WAIT -> AmberNeutral
            }
            QuantCard(Modifier.fillMaxWidth(), borderColor = color) {
                Column {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${result.asset.label}${if (result.isOtc) " (OTC)" else ""}" +
                                    " · Expiry ${result.expiry.label}",
                                color = TextMuted, fontSize = 11.sp,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                            Text(
                                when (result.directionSignal) {
                                    QuotexSignal.CALL -> "⬆ BUY"
                                    QuotexSignal.PUT -> "⬇ SELL"
                                    QuotexSignal.WAIT -> "⏸ CENTER"
                                },
                                color = color, fontSize = 36.sp,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                when {
                                    result.signal != QuotexSignal.WAIT ->
                                        result.signal.label
                                    result.directionSignal !=
                                        QuotexSignal.WAIT ->
                                        "Direction ache, kintu strong signal na — " +
                                            "ekhon trade nio na"
                                    else -> result.signal.label
                                },
                                color = TextSecondary, fontSize = 14.sp
                            )
                            Text(
                                "Sure: ${result.confidencePct}%  ·  Score: " +
                                    (if (result.score >= 0) "+" else "") +
                                    "${result.score}",
                                color = TextPrimary, fontSize = 20.sp,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Signal Grade: ${result.signalGrade}" +
                                    when (result.signalGrade) {
                                        "A" -> " (shobcheye strong)"
                                        "B" -> " (strong)"
                                        else -> " (durbol — sabdhan)"
                                    },
                                color = when (result.signalGrade) {
                                    "A" -> EmeraldBull
                                    "B" -> CyanVector
                                    else -> AmberNeutral
                                },
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "(Sure mane confidence score, win guarantee na)",
                                color = TextMuted, fontSize = 10.sp
                            )
                            Text(
                                com.example.data.ProFeatures.tradeInstruction(
                                    result.signal, result.confidencePct,
                                    result.score, result.expiry.label,
                                    result.waitReasonBangla
                                        ?: if (state.settings.highSureMode &&
                                            result.confidencePct <
                                            state.settings.highSureThreshold
                                        ) {
                                            "High Sure Mode-e Sure " +
                                                "${result.confidencePct}% threshold " +
                                                "${state.settings.highSureThreshold}%-er " +
                                                "niche — strong signal na ele nio na."
                                        } else null
                                ),
                                color = color, fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "External price: ${result.asset.fmtPrice(result.price)}" +
                                    " · ${result.dataSource}",
                                color = TextMuted, fontSize = 11.sp,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                            if (autoSwitchNote != null) {
                                Text(
                                    autoSwitchNote!!,
                                    color = CyanVector, fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        SignalGaugeArc(
                            score = result.score,
                            modifier = Modifier
                                .width(110.dp)
                                .height(68.dp)
                        )
                    }
                    if (result.autoBreakdown != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "🤖 Auto Decision (indicator + chart miliye):",
                            color = TextPrimary, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            result.autoBreakdown,
                            color = CyanVector, fontSize = 13.sp
                        )
                        if (result.chartNote != null) {
                            Text(
                                result.chartNote,
                                color = TextSecondary, fontSize = 12.sp
                            )
                        }
                    }
                    if (result.noTradeReason != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "🚫 NO-TRADE: ${result.noTradeReason}",
                            color = CrimsonBear, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (result.mtfNote != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(result.mtfNote, color = CyanVector, fontSize = 12.sp)
                    }
                    if (result.payoutWarning != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "💸 PAYOUT FILTER: ${result.payoutWarning}",
                            color = CrimsonBear, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (result.streakGuardReason != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "🛡 ${result.streakGuardReason}",
                            color = CrimsonBear, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (result.dailyLockReason != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            result.dailyLockReason,
                            color = CrimsonBear, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (result.newsWarning != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            result.newsWarning,
                            color = AmberNeutral, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (result.weekendNote != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            result.weekendNote,
                            color = AmberNeutral, fontSize = 12.sp
                        )
                    }
                    if (result.learningNote != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            result.learningNote,
                            color = CyanVector, fontSize = 12.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    com.example.ui.components.SentimentMeterBar(
                        buyPct = result.sentimentBuyPct,
                        noteBangla = result.sentimentNote
                    )
                    if (result.smartMoneyNote != null) {
                        Text(
                            result.smartMoneyNote,
                            color = TextSecondary, fontSize = 12.sp
                        )
                    }
                    if (result.expirySuggestionNote != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "⏱ Expiry suggestion: ${result.suggestedExpiryLabel} — " +
                                result.expirySuggestionNote,
                            color = CyanVector, fontSize = 12.sp
                        )
                    }
                    if (result.sessionNote != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            (if (result.killzoneAlert) "⏰ KILLZONE: " else "🕐 ") +
                                result.sessionNote,
                            color = if (result.killzoneAlert) AmberNeutral
                            else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (result.killzoneAlert)
                                FontWeight.Bold else FontWeight.Normal
                        )
                    }
                    if (result.dataQualityNote != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "📶 ${result.dataQualityNote}",
                            color = TextMuted, fontSize = 11.sp
                        )
                    }
                    if (result.dxyNote != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "💵 DXY: ${result.dxyNote}",
                            color = TextSecondary, fontSize = 12.sp
                        )
                    }
                    if (result.backtestNote != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "🧪 ${result.backtestNote}",
                            color = TextSecondary, fontSize = 12.sp
                        )
                    }
                    // v3.2 Signal Quality: strength/risk/filter/confirmation/demo
                    Spacer(Modifier.height(10.dp))
                    val quality = remember(result.updatedAtMs) {
                        com.example.data.SignalQualityEngine.evaluate(result)
                    }
                    Text("📊 Signal Strength: ${quality.strengthLabel}",
                        color = TextPrimary, fontSize = 14.sp,
                        fontWeight = FontWeight.Bold)
                    Box(Modifier.fillMaxWidth().height(8.dp)
                        .clip(RoundedCornerShape(4.dp)).background(CardElevated)) {
                        Box(Modifier.fillMaxWidth(quality.strengthFraction)
                            .height(8.dp).clip(RoundedCornerShape(4.dp))
                            .background(color))
                    }
                    Text("⚠ Risk Level: ${quality.riskLabel} — ${quality.riskReason}",
                        color = if (quality.riskLabel.startsWith("Kom"))
                            EmeraldBull else AmberNeutral, fontSize = 12.sp)
                    Text("✅ Confirmation: ${quality.confirmations}/" +
                        "${quality.confirmationsTotal} — ${quality.confirmationNote}",
                        color = CyanVector, fontSize = 12.sp)
                    Text(if (quality.filterPassed)
                            "🛡 False Signal Filter: PASS"
                        else "🛡 False Signal Filter: SABDHAN — " +
                            quality.filterChecks.filter { !it.second }
                                .joinToString(", ") { it.first },
                        color = if (quality.filterPassed) EmeraldBull
                            else CrimsonBear,
                        fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("🤖 ${quality.smartSummary}",
                        color = TextSecondary, fontSize = 12.sp)
                    // Demo Testing Mode (virtual taka, real na)
                    val demoStore = remember {
                        com.example.data.DemoStore(context2) }
                    var demoTick by remember { mutableIntStateOf(0) }
                    LaunchedEffect(result.updatedAtMs) {
                        if (demoStore.settle(result.asset.label, result.price,
                                System.currentTimeMillis()) > 0) demoTick++
                    }
                    val demoTrades = remember(demoTick) { demoStore.trades() }
                    val demoWins = demoTrades.count { it.result == "WIN" }
                    val demoLoss = demoTrades.count { it.result == "LOSS" }
                    val demoPending = demoTrades.count { it.result == "PENDING" }
                    val demoDraw = demoTrades.count { it.result == "DRAW" }
                    Spacer(Modifier.height(8.dp))
                    Text("🧪 Demo Mode: virtual balance " +
                        "${"%.0f".format(demoStore.balance())} · " +
                        "Win $demoWins · Loss $demoLoss · Draw $demoDraw · Pending $demoPending" +
                        " (real taka na, age ekhane test koro)",
                        color = TextPrimary, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val dir = when (result.directionSignal) {
                                QuotexSignal.CALL -> "BUY"
                                QuotexSignal.PUT -> "SELL"
                                QuotexSignal.WAIT -> null
                            }
                            if (dir != null && demoStore.open(
                                    com.example.data.DemoTrade(
                                        result.asset.label, dir, result.price,
                                        if (stake > 0) stake else 10.0,
                                        if (payout > 0) payout else 80.0,
                                        System.currentTimeMillis() +
                                            result.expiry.seconds * 1000L)))
                                demoTick++
                        }, modifier = Modifier.weight(1f)) {
                            Text("Demo Trade Nao")
                        }
                        OutlinedButton(onClick = {
                            demoStore.reset(); demoTick++
                        }, modifier = Modifier.weight(1f)) {
                            Text("Demo Reset")
                        }
                    }
                    // v3.3 Strong Tools (500 list theke feasible subset)
                    V33StrongCard(result, journal, payout) { a ->
                        asset = a
                        category = a.category
                        vm.setQuotexSelection(a, expiry, isOtc)
                    }
                    // v3.5 notun tools (stake/goal/journal stats)
                    V35Card(result, journal, payout) { id, res ->
                                vm.markJournal(id, res)
                            }
                    // v3.8 brain tools (expectancy/accuracy/kelly/cooldown)
                    V38Card(result, journal, payout)
                    // v3.9 brain tools 2 (pair/form/breakeven/plan)
                    V39Card(result, journal, payout)
                    // v4.0 brain tools 3 (journal replay/equity/ruin)
                    V40Card(result, journal, payout)
                    // v4.1 brain tools 4 (calibration/signal record/pattern)
                    V41Card(result, journal, payout)
                    // v4.2 brain tools 5 (exact setup/uncertainty/ROI)
                    V42Card(result, journal, payout)
                    // v4.3 brain tools 6 (rolling/median/correlation/combo)
                    V43Card(result, journal, payout)
                    // v4.4 brain tools 7 (slope/switch/split/drawdown)
                    V44Card(result, journal, payout)
                    // v4.5 brain tools 8 (hour/run/net/streak/recover)
                    V45Card(result, journal, payout)
                    // v4.6 brain tools 9 (drought/rolling/replay/diversity)
                    V46Card(result, journal, payout)
                    // v4.7 brain tools 10 (band/ordinal/run-up/concentration)
                    V47Card(result, journal, payout)
                    // v4.8 brain tools 11 (green-day/switch/asset-class/replay)
                    V48Card(result, journal, payout)
                    // v4.9 brain tools 12 (replay/rest-day/density/vs-journal)
                    V49Card(result, journal, payout)
                    // v5.0 brain tools 13 (direction-combo/run/trend)
                    V50Card(result, journal, payout)
                    // v5.1 brain tools 14 (pair/expiry/session combo)
                    V51Card(result, journal, payout)
                    // v5.2 brain tools 15 (triple/hour/weekday combo)
                    V52Card(result, journal, payout)
                    // v5.3 brain tools 16 (pair/OTC/session combo)
                    V53Card(result, journal, payout)
                    // v5.4 brain tools 17 (session/pair-band/stake combo)
                    V54Card(result, journal, payout)
                    // v5.5 brain tools 18 (session/sure/weekday combo)
                    V55Card(result, journal, payout)
                    // v5.6 brain tools 19 (weekday/hour-block/day combo)
                    V56Card(result, journal, payout)
                    // v5.7 brain tools 20 (weekday/session/hour-block combo)
                    V57Card(result, journal, payout)
                    // v5.8 brain tools 21 (month-half combo)
                    V58Card(result, journal, payout)
                    // v5.9 brain tools 22 (week-of-month combo)
                    V59Card(result, journal, payout)
                    // v6.0 brain tools 23 (minute-quarter combo)
                    V60Card(result, journal, payout)
                    // v6.1 brain tools 24 (10-minute bucket combo)
                    V61Card(result, journal, payout)
                    // v6.2 brain tools 25 (5-minute bucket combo)
                    V62Card(result, journal, payout)
                    // v6.3 brain tools 26 (3-minute bucket combo)
                    V63Card(result, journal, payout)
                    // v6.4 brain tools 27 (4-minute bucket combo)
                    V64Card(result, journal, payout)
                    // v6.5 brain tools 28 (6-minute bucket combo)
                    V65Card(result, journal, payout)
                    // v6.6 brain tools 29 (12-minute bucket combo)
                    V66Card(result, journal, payout)
                    // v6.7 brain tools 30 (15-minute bucket combo)
                    V67Card(result, journal, payout)
                    // v6.8 brain tools 31 (20-minute bucket combo)
                    V68Card(result, journal, payout)
                    // v6.9 brain tools 32 (30-minute bucket combo)
                    V69Card(result, journal, payout)
                    // v7.0 brain tools 33 (jor/bijor minute combo)
                    V70Card(result, journal, payout)
                    // v7.1 brain tools 34 (minute 7-bhag combo)
                    V71Card(result, journal, payout)
                    // v7.2 brain tools 35 (minute 11-bhag combo)
                    V72Card(result, journal, payout)
                    // v7.3 brain tools 36 (minute 13-bhag combo)
                    V73Card(result, journal, payout)
                    // v7.4 brain tools 37 (minute 17-bhag combo)
                    V74Card(result, journal, payout)
                    // v7.5 brain tools 38 (minute 19-bhag combo)
                    V75Card(result, journal, payout)
                    // v7.6 brain tools 39 (minute 23-bhag combo)
                    V76Card(result, journal, payout)
                    // v7.7 brain tools 40 (minute 29-bhag combo)
                    V77Card(result, journal, payout)
                    // v7.8 market intel (order book/long-short/whale/
                    // liquidation/correlation/volatility, real API)
                    V78Card(result)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Support ${result.asset.fmtPrice(result.support)} · " +
                            "Resistance ${result.asset.fmtPrice(result.resistance)}",
                        color = TextSecondary, fontSize = 12.sp,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Keno Ei Signal?",
                        color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        fontFamily = SpaceGroteskFontFamily
                    )
                    result.reasons.forEach { reason ->
                        Row(Modifier.padding(vertical = 3.dp)) {
                            Text(
                                when (reason.bias) {
                                    1 -> "🟢"; -1 -> "🔴"; else -> "🟡"
                                },
                                fontSize = 12.sp
                            )
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    "${reason.name} · ${reason.valueText}",
                                    color = TextPrimary, fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    reason.explanationBangla,
                                    color = TextSecondary, fontSize = 12.sp
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    if (result.directionSignal != QuotexSignal.WAIT) {
                        Button(
                            onClick = {
                                vm.addJournalEntry(result, payout, stake)
                            },
                            Modifier.fillMaxWidth()
                        ) { Text("Journal-e Save Koro (Trade Nibo)") }
                    } else {
                        Text(
                            "Signal durbol — ekhon trade na neyai valo. " +
                                "Porer candle-e abar check koro.",
                            color = AmberNeutral, fontSize = 13.sp
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                com.example.util.SignalCardShare
                                    .share(context2, result)
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("🖼 Signal Card Share") }
                        OutlinedButton(
                            onClick = {
                                com.example.util.SignalCardShare
                                    .shareWhatsApp(context2, result)
                            },
                            enabled = state.settings.whatsappAlertEnabled,
                            modifier = Modifier.weight(1f)
                        ) { Text("💬 WhatsApp-e Pathao") }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            com.example.util.SignalCardShare
                                .shareContentCard(context2, result)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("🎬 Content Mode Card (TikTok/YouTube 9:16)")
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Text(
                            "WhatsApp Alert",
                            color = TextSecondary, fontSize = 13.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = state.settings.whatsappAlertEnabled,
                            onCheckedChange = { vm.setWhatsappAlertEnabled(it) }
                        )
                    }
                    Text(
                        "WhatsApp-e automatic pathano jay na (WhatsApp API " +
                            "lage) — button chaple WhatsApp khulbe, tumi " +
                            "send chapba.",
                        color = TextMuted, fontSize = 11.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }

        // ---- v1.5: Mentor Mode + Voice Command + Language ----
        var mentorExpanded by remember { mutableStateOf(false) }
        var voiceMessage by remember { mutableStateOf<String?>(null) }
        val voiceScope = androidx.compose.runtime.rememberCoroutineScope()
        fun startVoiceCommand() {
            val recognizerAvailable =
                android.speech.SpeechRecognizer
                    .isRecognitionAvailable(context2)
            if (!recognizerAvailable) {
                voiceMessage = "Ei phone-e voice recognition nai. " +
                    "SCAN button chap diye scan koro."
                return
            }
            voiceMessage = "🎙 Shunchi… bolo: \"Scan koro\" ba \"Best pair\""
            val recognizer =
                android.speech.SpeechRecognizer.createSpeechRecognizer(context2)
            recognizer.setRecognitionListener(
                object : android.speech.RecognitionListener {
                    override fun onResults(results: android.os.Bundle?) {
                        val spoken = results
                            ?.getStringArrayList(
                                android.speech.SpeechRecognizer
                                    .RESULTS_RECOGNITION
                            )?.firstOrNull() ?: ""
                        when (com.example.data.VoiceCommand.parse(spoken)) {
                            "SCAN" -> {
                                voiceMessage = "🎙 \"$spoken\" — scan cholche"
                                vm.analyzeQuotex(asset, expiry, isOtc)
                            }
                            "BEST_PAIR" -> {
                                voiceMessage =
                                    "🎙 \"$spoken\" — best pair khujchi"
                                vm.findBestPair(expiry, isOtc)
                            }
                            else -> voiceMessage =
                                "🎙 \"$spoken\" bujhlam na. Bolo: " +
                                    "\"Scan koro\" ba \"Best pair\""
                        }
                        recognizer.destroy()
                    }
                    override fun onError(error: Int) {
                        voiceMessage = "🎙 Voice shona gelo na " +
                            "(error $error). Abar try koro ba SCAN chap dao."
                        recognizer.destroy()
                    }
                    override fun onReadyForSpeech(params: android.os.Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onPartialResults(
                        partialResults: android.os.Bundle?
                    ) {}
                    override fun onEvent(
                        eventType: Int, params: android.os.Bundle?
                    ) {}
                }
            )
            val intent = android.content.Intent(
                android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            ).apply {
                putExtra(
                    android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(
                    android.speech.RecognizerIntent.EXTRA_LANGUAGE, "bn-BD"
                )
                putExtra(
                    android.speech.RecognizerIntent.EXTRA_PROMPT,
                    "Bolo: Scan koro"
                )
            }
            runCatching { recognizer.startListening(intent) }
                .onFailure {
                    voiceMessage = "Voice command shuru holo na: " +
                        (it.message ?: "unknown")
                }
        }
        val micPermissionLauncher =
            androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts
                    .RequestPermission()
            ) { granted ->
                if (granted) {
                    startVoiceCommand()
                } else {
                    voiceMessage = "Mic permission na dile voice command " +
                        "kaj korbe na. SCAN button use koro."
                }
            }
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (state.settings.appLanguage == "EN") {
                            "🎓 Mentor Mode"
                        } else {
                            "🎓 Mentor Mode — Shikho"
                        },
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = state.settings.appLanguage == "BN",
                        onClick = { vm.setAppLanguage("BN") },
                        label = { Text("Bangla") }
                    )
                    Spacer(Modifier.width(6.dp))
                    FilterChip(
                        selected = state.settings.appLanguage == "EN",
                        onClick = { vm.setAppLanguage("EN") },
                        label = { Text("English") }
                    )
                }
                Text(
                    if (state.settings.appLanguage == "EN") {
                        "Learn how to scan, CALL/PUT, Sure%, risk — " +
                            "demo first. Main labels switch language; " +
                            "full translation is coming gradually."
                    } else {
                        "Kivabe scan, CALL/PUT, Sure%, risk — sob sohoj " +
                            "Banglay shikho. Age demo, pore real."
                    },
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { mentorExpanded = !mentorExpanded },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            if (mentorExpanded) "Lesson Bondho Koro"
                            else "📚 Lesson Kholo"
                        )
                    }
                    Button(
                        onClick = {
                            val granted = androidx.core.content.ContextCompat
                                .checkSelfPermission(
                                    context2,
                                    android.Manifest.permission.RECORD_AUDIO
                                ) ==
                                android.content.pm.PackageManager
                                    .PERMISSION_GRANTED
                            if (granted) {
                                startVoiceCommand()
                            } else {
                                micPermissionLauncher.launch(
                                    android.Manifest.permission.RECORD_AUDIO
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("🎙 Voice Command") }
                }
                if (voiceMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(voiceMessage!!, color = CyanVector, fontSize = 12.sp)
                }
                if (mentorExpanded) {
                    // v1.7 video-style step guide: ekta kore step,
                    // Next/Back, progress bar, shesh-e checklist
                    val steps = com.example.data.MentorMode.steps
                    var mentorStep by remember { mutableIntStateOf(0) }
                    val checklist =
                        com.example.data.MentorMode.preTradeChecklist
                    var checkedItems by remember {
                        mutableStateOf(setOf<Int>())
                    }
                    val totalSteps = steps.size + 1 // + checklist step
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "🎬 Step Guide — Step ${mentorStep + 1}/$totalSteps",
                        color = CyanVector, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    ) {
                        Box(
                            Modifier
                                .weight((mentorStep + 1).toFloat())
                                .height(8.dp)
                                .background(EmeraldBull)
                        )
                        if (mentorStep + 1 < totalSteps) {
                            Box(
                                Modifier
                                    .weight(
                                        (totalSteps - mentorStep - 1)
                                            .toFloat()
                                    )
                                    .height(8.dp)
                                    .background(CardElevated)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (mentorStep < steps.size) {
                        val step = steps[mentorStep]
                        Text(
                            step.title, color = EmeraldBull,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = SpaceGroteskFontFamily
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            step.bodyBangla, color = TextPrimary,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            step.tipBangla, color = CyanVector,
                            fontSize = 12.sp
                        )
                    } else {
                        Text(
                            "✅ Trade Neyar Age Checklist",
                            color = EmeraldBull, fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = SpaceGroteskFontFamily
                        )
                        Text(
                            "Protekta tick dao — ekta-o bad thakle " +
                                "trade nio na, WAIT koro.",
                            color = TextMuted, fontSize = 12.sp
                        )
                        Spacer(Modifier.height(6.dp))
                        checklist.forEachIndexed { index, item ->
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        checkedItems =
                                            if (index in checkedItems) {
                                                checkedItems - index
                                            } else {
                                                checkedItems + index
                                            }
                                    }
                                    .padding(vertical = 3.dp)
                            ) {
                                Text(
                                    if (index in checkedItems) {
                                        "☑"
                                    } else {
                                        "☐"
                                    },
                                    color = if (index in checkedItems) {
                                        EmeraldBull
                                    } else {
                                        TextMuted
                                    },
                                    fontSize = 18.sp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    item, color = TextPrimary,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (checkedItems.size == checklist.size) {
                                "🎉 Shob tick hoyeche — ekhon nijer " +
                                    "siddhanto. Mone rekho, Sure% " +
                                    "confidence, win guarantee na."
                            } else {
                                "⏳ ${checkedItems.size}/" +
                                    "${checklist.size} tick hoyeche — " +
                                    "baki gula check kore nao."
                            },
                            color = if (
                                checkedItems.size == checklist.size
                            ) {
                                EmeraldBull
                            } else {
                                AmberNeutral
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (mentorStep > 0) mentorStep--
                            },
                            enabled = mentorStep > 0,
                            modifier = Modifier.weight(1f)
                        ) { Text("⬅ Back") }
                        Button(
                            onClick = {
                                if (mentorStep < totalSteps - 1) {
                                    mentorStep++
                                } else {
                                    mentorStep = 0
                                    checkedItems = emptySet()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                if (mentorStep < totalSteps - 1) {
                                    "Next ➡"
                                } else {
                                    "🔄 Abar Shuru"
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "📚 Shob Lesson (ekshathe)",
                        color = TextPrimary, fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    com.example.data.MentorMode.lessons.forEach { lesson ->
                        Spacer(Modifier.height(10.dp))
                        Text(
                            lesson.title, color = EmeraldBull,
                            fontSize = 14.sp, fontWeight = FontWeight.Bold
                        )
                        Text(
                            lesson.bodyBangla, color = TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- v1.5: Auto Result Detect ----
        var detectedResult by remember {
            mutableStateOf<com.example.data.DetectedResult?>(null)
        }
        var detectMessage by remember { mutableStateOf<String?>(null) }
        val resultImageLauncher =
            androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts
                    .GetContent()
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                detectMessage = "Screenshot porchi (OCR)…"
                voiceScope.launch {
                    val text = runCatching {
                        val image = com.google.mlkit.vision.common
                            .InputImage.fromFilePath(context2, uri)
                        val recognizer = com.google.mlkit.vision.text
                            .TextRecognition.getClient(
                                com.google.mlkit.vision.text.latin
                                    .TextRecognizerOptions
                                    .DEFAULT_OPTIONS
                            )
                        kotlinx.coroutines.suspendCancellableCoroutine<String> { cont ->
                            recognizer.process(image)
                                .addOnSuccessListener {
                                    cont.resume(it.text) {}
                                }
                                .addOnFailureListener { e ->
                                    cont.resume("") {}
                                }
                        }
                    }.getOrDefault("")
                    detectedResult =
                        com.example.data.ResultDetect.parse(text)
                    detectMessage = detectedResult?.noteBangla
                }
            }
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "📷 Auto Result Detect",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "Quotex result-er screenshot dao, bot OCR diye " +
                        "Win/Loss bujhe journal-e add korte chaibe. " +
                        "Sure na hole tomake jiggesh korbe — fake detect na.",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { resultImageLauncher.launch("image/*") },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("🖼 Result Screenshot Dao") }
                if (detectMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        detectMessage!!, color = AmberNeutral,
                        fontSize = 13.sp
                    )
                }
                if (detectedResult != null) {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                vm.addDetectedJournal(
                                    "WIN", detectedResult?.amount
                                )
                                detectMessage =
                                    "✅ WIN journal-e add hoyeche."
                                detectedResult = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("✅ WIN Confirm") }
                        OutlinedButton(
                            onClick = {
                                vm.addDetectedJournal(
                                    "LOSS", detectedResult?.amount
                                )
                                detectMessage =
                                    "✅ LOSS journal-e add hoyeche."
                                detectedResult = null
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("❌ LOSS Confirm") }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- v1.5: Best Pair Finder ----
        val bestResults by vm.bestPairResults.collectAsStateWithLifecycle()
        val isFindingBest by vm.isFindingBest.collectAsStateWithLifecycle()
        val bestError by vm.bestPairError.collectAsStateWithLifecycle()
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "🏆 Pair Ranking Live · Best Pair Finder",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "Sob pair (forex, crypto, gold, indices) real data diye " +
                        "scan kore konta te ekhon sobcheye strong signal, " +
                        "seta khuje dibe.",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { vm.findBestPair(expiry, isOtc) },
                    enabled = !isFindingBest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isFindingBest) {
                        CircularProgressIndicator(
                            Modifier.size(18.dp), color = TextPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Sob Pair Scan Cholche…")
                    } else {
                        Text("🏆  BEST PAIR KHUJO")
                    }
                }
                if (bestError != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(bestError!!, color = CrimsonBear, fontSize = 12.sp)
                }
                bestResults.take(8).forEachIndexed { index, r ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                asset = r.asset
                                category = r.asset.category
                                vm.analyzeQuotex(r.asset, expiry, isOtc)
                            }
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            (if (index == 0) "🏆 " else "${index + 1}. ") +
                                r.asset.label,
                            color = if (index == 0) EmeraldBull
                            else TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "${r.signal.name} · Sure ${r.confidencePct}% · " +
                                "Score ${r.score}",
                            color = when (r.signal) {
                                QuotexSignal.CALL -> EmeraldBull
                                QuotexSignal.PUT -> CrimsonBear
                                QuotexSignal.WAIT -> AmberNeutral
                            },
                            fontSize = 12.sp,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }
                if (bestResults.isNotEmpty()) {
                    Text(
                        "Auto-scan ON thakle 15 minute por por best pair khuje " +
                            "strong signal pele alert dibe. " +
                            "Pair-e tap korlei oi pair-e switch hoye scan hobe. " +
                            "Floating card-eo 🏆 Best button ache.",
                        color = TextMuted, fontSize = 11.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- v7.9: Pair Heatmap (best pair scan result theke) ----
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "🌡 Pair Heatmap (v7.9)",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    if (bestResults.isEmpty())
                        "Age upore BEST PAIR KHUJO chap dao — pair gula " +
                            "score-er rong diye ekhane dekhabe. Sobuj = BUY " +
                            "chap, lal = SELL chap, holud = CENTER."
                    else "Tap korle oi pair-e switch hoye scan hobe. " +
                        "Sobuj = BUY chap, lal = SELL chap, holud = CENTER.",
                    color = TextMuted, fontSize = 12.sp
                )
                if (bestResults.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    bestResults.chunked(3).forEach { rowItems ->
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowItems.forEach { r ->
                                val heat = when {
                                    r.score >= 35 -> EmeraldBull
                                    r.score <= -35 -> CrimsonBear
                                    r.score >= 7 -> EmeraldBull.copy(alpha = 0.55f)
                                    r.score <= -7 -> CrimsonBear.copy(alpha = 0.55f)
                                    else -> AmberNeutral
                                }
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(heat.copy(alpha = 0.18f))
                                        .border(1.dp, heat, RoundedCornerShape(10.dp))
                                        .clickable {
                                            asset = r.asset
                                            category = r.asset.category
                                            vm.analyzeQuotex(r.asset, expiry, isOtc)
                                        }
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(r.asset.label, color = TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(
                                        "${if (r.score >= 0) "+" else ""}${r.score} · ${r.signalGrade}",
                                        color = heat, fontSize = 12.sp,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- v1.5: Strategy Preset ----
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "🎯 Strategy Preset",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "Ek tap-e mode bodlao. Pore slider diye nijer moto " +
                        "bodlate parba. Ekhon: " +
                        com.example.data.StrategyPreset
                            .fromName(state.settings.strategyPreset).label +
                        " · Threshold ${state.settings.highSureThreshold}%",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.data.StrategyPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = state.settings.strategyPreset ==
                                preset.name,
                            onClick = { vm.applyStrategyPreset(preset) },
                            label = { Text(preset.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    com.example.data.StrategyPreset
                        .fromName(state.settings.strategyPreset).noteBangla,
                    color = TextSecondary, fontSize = 12.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- v1.5: News Alert ----
        val newsState by vm.newsState.collectAsStateWithLifecycle()
        LaunchedEffect(Unit) { vm.refreshNews() }
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "📰 News Alert",
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.settings.newsAlertEnabled,
                        onCheckedChange = { vm.setNewsAlertEnabled(it) }
                    )
                }
                Text(
                    "Boro (high-impact) news-er 30 minute age theke 15 " +
                        "minute por porjonto oi currency-r pair-e bot " +
                        "WAIT bolbe. Data: ForexFactory public calendar.",
                    color = TextMuted, fontSize = 12.sp
                )
                if (newsState.errorBangla != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "⚠ ${newsState.errorBangla}",
                        color = AmberNeutral, fontSize = 12.sp
                    )
                }
                val upcoming = newsState.upcomingHigh.take(4)
                if (upcoming.isEmpty() && newsState.errorBangla == null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (newsState.lastUpdatedMs == 0L) {
                            "News calendar load hocche…"
                        } else {
                            "Samne kono high-impact news nai (ei soptaho)."
                        },
                        color = TextSecondary, fontSize = 12.sp
                    )
                }
                val newsTimeFmt = remember {
                    SimpleDateFormat("EEE HH:mm", Locale.US)
                }
                upcoming.forEach { event ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "🔴 ${event.currency} · ${event.title} · " +
                            newsTimeFmt.format(Date(event.timeMs)),
                        color = TextPrimary, fontSize = 13.sp
                    )
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { vm.refreshNews() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("🔄 News Refresh Koro") }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- v1.5: Daily Loss Lock + OTC Weekend ----
        val dailyLock = com.example.data.DailyLossLock.evaluate(
            journal = journal,
            enabled = state.settings.dailyLossLockEnabled,
            limitAmount = state.settings.dailyLossLimitAmount,
            limitCount = state.settings.dailyLossLimitCount,
            unlockedEpochDay = state.settings.dailyLockUnlockedDay
        )
        var lockAmountText by remember(state.settings.dailyLossLimitAmount) {
            mutableStateOf(
                if (state.settings.dailyLossLimitAmount > 0) {
                    state.settings.dailyLossLimitAmount.toInt().toString()
                } else ""
            )
        }
        var lockCountText by remember(state.settings.dailyLossLimitCount) {
            mutableStateOf(
                if (state.settings.dailyLossLimitCount > 0) {
                    state.settings.dailyLossLimitCount.toString()
                } else ""
            )
        }
        var unlockPinText by remember { mutableStateOf("") }
        var unlockMessage by remember { mutableStateOf<String?>(null) }
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "🛑 Daily Loss Lock",
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.settings.dailyLossLockEnabled,
                        onCheckedChange = { vm.setDailyLossLockEnabled(it) }
                    )
                }
                Text(
                    "Din-e limit poriman loss hole bot nijei WAIT/lock " +
                        "mode-e jabe. Journal-er Loss result theke hisab. " +
                        "Porer din nijei reset hobe.",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = lockAmountText,
                        onValueChange = {
                            lockAmountText =
                                com.example.data.V35.sanitizeDecimal(it)
                            vm.setDailyLossLimitAmount(
                                lockAmountText.toDoubleOrNull() ?: 0.0
                            )
                        },
                        label = { Text("Loss Limit ($)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lockCountText,
                        onValueChange = {
                            lockCountText = it.filter { c -> c.isDigit() }
                            vm.setDailyLossLimitCount(
                                lockCountText.toIntOrNull() ?: 0
                            )
                        },
                        label = { Text("Loss Count") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    "Aajker loss: $${"%.2f".format(dailyLock.todayLossAmount)}" +
                        " (${dailyLock.todayLossCount} ta) · " +
                        "Khali rakhle oi limit off.",
                    color = TextSecondary, fontSize = 12.sp
                )
                if (dailyLock.locked) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        dailyLock.reasonBangla ?: "Daily lock on ache.",
                        color = CrimsonBear, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = unlockPinText,
                        onValueChange = {
                            unlockPinText =
                                it.filter { c -> c.isDigit() }.take(5)
                        },
                        label = { Text("Admin PIN diye unlock") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword
                        ),
                        visualTransformation =
                            androidx.compose.ui.text.input
                                .PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            val pinManager =
                                com.example.data.PinManager(context2)
                            if (pinManager.verify(unlockPinText)) {
                                vm.unlockDailyLockToday()
                                unlockPinText = ""
                                unlockMessage =
                                    "Unlock hoyeche — aajker jonno lock off. " +
                                        "Sabdhane trade koro."
                            } else {
                                unlockMessage = "PIN vul."
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("🔓 Aajker Jonno Unlock Koro") }
                }
                if (unlockMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(unlockMessage!!, color = AmberNeutral, fontSize = 12.sp)
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "🌙 OTC Weekend Mode",
                            color = TextPrimary, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Weekend-e OTC-te chart scan-e beshi weight " +
                                "(55%) + jore warning. " +
                                if (com.example.data.WeekendMode.isWeekend()) {
                                    "Ekhon weekend cholche."
                                } else {
                                    "Ekhon weekend na."
                                },
                            color = TextMuted, fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.settings.otcWeekendModeEnabled,
                        onCheckedChange = { vm.setOtcWeekendModeEnabled(it) }
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- v1.5: Pair Accuracy + Weekly Report + AI Learning ----
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "📊 Pair Accuracy + Weekly Report",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                val accuracy = com.example.data.JournalStats
                    .pairAccuracy(journal)
                if (accuracy.isEmpty()) {
                    Text(
                        "Journal-e Win/Loss mark korle kon pair-e bot " +
                            "beshi hit kore ekhane dekhabe. Fake stats na.",
                        color = TextMuted, fontSize = 12.sp
                    )
                } else {
                    accuracy.take(6).forEach { acc ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement =
                                Arrangement.SpaceBetween
                        ) {
                            Text(
                                acc.assetLabel, color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                acc.noteBangla,
                                color = if ((acc.winPct ?: 0) >= 55) {
                                    EmeraldBull
                                } else if (acc.decided < 5) {
                                    TextMuted
                                } else {
                                    CrimsonBear
                                },
                                fontSize = 12.sp,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                // v2.4 Daily Profit/Loss Report (aajker journal)
                Text(
                    com.example.data.JournalStats.dailyReportText(journal),
                    color = EmeraldBull, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                val weekly = com.example.data.JournalStats
                    .weeklyReport(journal)
                Text(
                    weekly.textBangla(),
                    color = TextSecondary, fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                // v1.7 Tournament Weekly Prize Card: ei soptaher nijer
                // record (journal theke), fake leaderboard/prize na
                val tournament = com.example.data.Tournament
                    .weekly(journal)
                val allTimeWins = journal.count { it.result == "WIN" }
                val allTimeLosses = journal.count { it.result == "LOSS" }
                val allTimePoints = allTimeWins * 10 - allTimeLosses * 5
                Text(
                    "🏆 Tournament — Weekly Prize Card",
                    color = TextPrimary, fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = SpaceGroteskFontFamily
                )
                Text(
                    "Ei soptaho (${tournament.weekLabelBangla()}): " +
                        "${tournament.points} point · " +
                        "Level ${tournament.levelBangla}",
                    color = AmberNeutral, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Win ${tournament.wins} (+10 kore) · " +
                        "Loss ${tournament.losses} (-5 kore)" +
                        (tournament.winPct?.let { " · Win rate $it%" }
                            ?: "") +
                        if (tournament.pending > 0) {
                            " · Pending ${tournament.pending} ta " +
                                "(result mark koro)"
                        } else {
                            ""
                        },
                    color = TextSecondary, fontSize = 12.sp
                )
                Text(
                    "🔥 Win streak: ekhon ${tournament.currentStreak} · " +
                        "ei soptaher best ${tournament.bestStreak}" +
                        if (tournament.bestStreak >= 3) {
                            " (streak bonus shoho point)"
                        } else {
                            " (3+ streak-e bonus point)"
                        } +
                        " · Soptaho sesh hote " +
                        "${tournament.daysLeftInWeek} din baki",
                    color = TextSecondary, fontSize = 12.sp
                )
                Text(
                    "Shob somoy miliye: $allTimePoints point " +
                        "($allTimeWins win / $allTimeLosses loss). " +
                        tournament.noteBangla,
                    color = TextMuted, fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        com.example.util.SignalCardShare.shareText(
                            context2, "Weekly report share koro",
                            weekly.textBangla()
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("📤 Weekly Report Share Koro") }
                Spacer(Modifier.height(12.dp))
                Text(
                    "🧠 Bot Ja Shikhlo (AI Learning)",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
                Text(
                    "Tomar journal win/loss theke pair + din-er somoy " +
                        "accuracy shikhe score-e chhoto adjustment dey " +
                        "(max ±6). Data kom hole adjustment na.",
                    color = TextMuted, fontSize = 12.sp
                )
                val pairBuckets = com.example.data.AiLearning
                    .pairBuckets(journal)
                val hourBuckets = com.example.data.AiLearning
                    .hourBuckets(journal)
                if (pairBuckets.isEmpty() && hourBuckets.isEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "🧠 Data kom — ekhono kichu shikhe nai. Journal-e " +
                            "Win/Loss mark korte thako.",
                        color = AmberNeutral, fontSize = 12.sp
                    )
                } else {
                    pairBuckets.take(4).forEach { bucket ->
                        Text(
                            "• ${bucket.label}: ${bucket.wins}W/" +
                                "${bucket.losses}L" +
                                (bucket.winPct?.let { " · $it%" } ?: "") +
                                if (bucket.decided < 5) " (data kom)" else "",
                            color = TextSecondary, fontSize = 12.sp
                        )
                    }
                    hourBuckets.forEach { bucket ->
                        Text(
                            "• ${bucket.label}: ${bucket.wins}W/" +
                                "${bucket.losses}L" +
                                (bucket.winPct?.let { " · $it%" } ?: "") +
                                if (bucket.decided < 8) " (data kom)" else "",
                            color = TextSecondary, fontSize = 12.sp
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // Pair scanner
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "Pair Scanner — Konta Sobcheye Strong?",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "${category.label} category-r shob asset real data diye " +
                        "scan kore rank kora hobe.",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = { vm.scanQuotex(category, expiry, isOtc) },
                    enabled = !isScanning,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = TextPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Scan Cholche…")
                    } else {
                        Text("🔎  SCAN KORO")
                    }
                }
                scanResults.forEachIndexed { index, r ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { asset = r.asset }
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${index + 1}. ${r.asset.label}",
                            color = TextPrimary, fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${r.signal.name} · ${r.confidencePct}% · Score ${r.score}",
                            color = when (r.signal) {
                                QuotexSignal.CALL -> EmeraldBull
                                QuotexSignal.PUT -> CrimsonBear
                                QuotexSignal.WAIT -> AmberNeutral
                            },
                            fontSize = 12.sp,
                            fontFamily = JetBrainsMonoFontFamily
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // Risk manager
        QuantCard(Modifier.fillMaxWidth()) {
            val capital = capitalText.toDoubleOrNull() ?: 0.0
            val dailyLimit = dailyLimitText.toDoubleOrNull() ?: 0.0
            val todayStart = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
            }.timeInMillis
            val todayLoss = journal
                .filter { it.result == "LOSS" && it.timestampMs >= todayStart }
                .sumOf { it.stake }
            var consecutiveLosses = 0
            for (entry in journal) {
                if (entry.result == "LOSS") consecutiveLosses++
                else if (entry.result == "WIN") break
            }
            Column {
                Text(
                    "Risk Manager",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = capitalText,
                        onValueChange = { capitalText = com.example.data.V35.sanitizeDecimal(it) },
                        label = { Text("Capital ($)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dailyLimitText,
                        onValueChange = { dailyLimitText = com.example.data.V35.sanitizeDecimal(it) },
                        label = { Text("Daily Limit ($)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (capital > 0) {
                    Text(
                        "Suggested trade amount: $${"%.2f".format(capital * 0.01)}" +
                            " – $${"%.2f".format(capital * 0.02)} (capital-er 1-2%)",
                        color = TextSecondary, fontSize = 12.sp
                    )
                }
                Text(
                    "Aajker loss (journal theke): $${"%.2f".format(todayLoss)}" +
                        if (dailyLimit > 0) " / limit $${"%.2f".format(dailyLimit)}" else "",
                    color = if (dailyLimit > 0 && todayLoss >= dailyLimit) CrimsonBear
                    else TextSecondary,
                    fontSize = 12.sp
                )
                if (dailyLimit > 0 && todayLoss >= dailyLimit) {
                    Text(
                        "🛑 Daily loss limit sesh — aaj ar trade koro na. " +
                            "Kal fresh mind-e asho.",
                        color = CrimsonBear, fontWeight = FontWeight.Bold, fontSize = 14.sp
                    )
                }
                if (consecutiveLosses >= 3) {
                    Text(
                        "⚠ Por por $consecutiveLosses ta loss — ekhon break nao, " +
                            "revenge trade koro na.",
                        color = AmberNeutral, fontWeight = FontWeight.Bold, fontSize = 13.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // Trade journal
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "📜 Signal History · Trade Journal",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                val wins = journal.count { it.result == "WIN" }
                val losses = journal.count { it.result == "LOSS" }
                val decided = wins + losses
                Text(
                    if (decided == 0) {
                        "Ekhono kono result mark kora nai. Trade sesh hole " +
                            "Win/Loss mark koro, stats ekhane dekhabe."
                    } else {
                        "Win $wins · Loss $losses · Win rate " +
                            "${"%.0f".format(wins * 100.0 / decided)}% " +
                            "(shudhu tomar mark kora result theke)"
                    },
                    color = TextSecondary, fontSize = 12.sp
                )
                val pendingCount =
                    journal.count { it.result == "PENDING" }
                if (pendingCount > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "⏳ $pendingCount ta trade-er result baki — " +
                            "Win/Loss mark korle stats thik hobe.",
                        color = AmberNeutral, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "✅ v8.8: scan-er BUY/SELL signal nijei ekhane " +
                        "PENDING add hoy, ar expiry sesh hole bot " +
                        "nijei external real price diye Win/Loss " +
                        "mark kore show korbe — tomake chap dite " +
                        "hobe na. OTC price alada hole vul hote " +
                        "pare, tokhon manual Win/Loss diye thik " +
                        "kore nio. Win guarantee na.",
                    color = TextMuted, fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                // v1.7 journal filter: Shob / Pending / Win / Loss
                var journalFilter by remember {
                    mutableStateOf("ALL")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "ALL" to "Shob",
                        "PENDING" to "Pending",
                        "WIN" to "Win",
                        "LOSS" to "Loss"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = journalFilter == key,
                            onClick = { journalFilter = key },
                            label = { Text(label, fontSize = 12.sp) }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                val timeFmt = remember {
                    SimpleDateFormat("d MMM HH:mm", Locale.US)
                }
                val visibleJournal = journal.filter {
                    journalFilter == "ALL" || it.result == journalFilter
                }
                if (visibleJournal.isEmpty()) {
                    Text(
                        "Ei filter-e kono entry nai.",
                        color = TextMuted, fontSize = 12.sp
                    )
                }
                visibleJournal.take(30).forEach { entry ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Screenshot thumbnail (thakle)
                        val shotBitmap = remember(entry.screenshotPath) {
                            if (entry.screenshotPath.isNotBlank()) {
                                runCatching {
                                    android.graphics.BitmapFactory
                                        .decodeFile(entry.screenshotPath)
                                }.getOrNull()
                            } else {
                                null
                            }
                        }
                        if (shotBitmap != null) {
                            androidx.compose.foundation.Image(
                                bitmap = shotBitmap.asImageBitmap(),
                                contentDescription =
                                    "Scan screenshot ${entry.assetLabel}",
                                contentScale =
                                    androidx.compose.ui.layout
                                        .ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 44.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(
                                        1.dp, BorderSubtle,
                                        RoundedCornerShape(8.dp)
                                    )
                            )
                            Spacer(Modifier.width(8.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${entry.assetLabel}" +
                                    (if (entry.isOtc) " OTC" else "") +
                                    " · ${entry.signalLabel} · " +
                                    entry.expiryLabel,
                                color = when (entry.signalLabel) {
                                    "CALL" -> EmeraldBull
                                    "PUT" -> CrimsonBear
                                    else -> TextPrimary
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                "${timeFmt.format(Date(entry.timestampMs))}" +
                                    " · Sure ${entry.confidencePct}% · " +
                                    (if (entry.stake > 0) {
                                        "$${entry.stake} @ " +
                                            "${entry.payoutPct}%"
                                    } else {
                                        "amount set nai (auto-save)"
                                    }),
                                color = TextMuted, fontSize = 11.sp,
                                fontFamily = JetBrainsMonoFontFamily
                            )
                            // v8.8: auto Win/Loss line — entry →
                            // exit price shoho show
                            com.example.data.JournalAutoResult
                                .resultLine(entry)?.let { line ->
                                    Text(
                                        line,
                                        color = if (
                                            entry.result == "WIN"
                                        ) EmeraldBull else CrimsonBear,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    val note = com.example.data
                                        .JournalAutoResult
                                        .otcNote(entry)
                                    if (note.isNotBlank()) {
                                        Text(
                                            note,
                                            color = AmberNeutral,
                                            fontSize = 11.sp
                                        )
                                    }
                                    // Manual correction: OTC diff-e
                                    // vul hole ulta-ta chap daw
                                    val opposite = if (
                                        entry.result == "WIN"
                                    ) "LOSS" else "WIN"
                                    Text(
                                        "↩ Vul hole ekhane chap diye " +
                                            "$opposite koro",
                                        color = TextMuted,
                                        fontSize = 11.sp,
                                        modifier = Modifier
                                            .clip(
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                vm.markJournal(
                                                    entry.id, opposite
                                                )
                                            }
                                            .padding(
                                                horizontal = 4.dp,
                                                vertical = 4.dp
                                            )
                                    )
                                }
                        }
                        when (entry.result) {
                            "WIN" -> Text(
                                "WIN ✅", color = EmeraldBull,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            "LOSS" -> Text(
                                "LOSS ❌", color = CrimsonBear,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            else -> Row(
                                horizontalArrangement =
                                    Arrangement.spacedBy(6.dp)
                            ) {
                                // v8.7: boro clear Win/Loss button
                                Button(
                                    onClick = {
                                        vm.markJournal(entry.id, "WIN")
                                    },
                                    colors = androidx.compose.material3
                                        .ButtonDefaults.buttonColors(
                                            containerColor = EmeraldBull
                                        ),
                                    contentPadding =
                                        androidx.compose.foundation
                                            .layout.PaddingValues(
                                                horizontal = 14.dp,
                                                vertical = 10.dp
                                            )
                                ) {
                                    Text(
                                        "✅ Win", color = Color.Black,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Button(
                                    onClick = {
                                        vm.markJournal(entry.id, "LOSS")
                                    },
                                    colors = androidx.compose.material3
                                        .ButtonDefaults.buttonColors(
                                            containerColor = CrimsonBear
                                        ),
                                    contentPadding =
                                        androidx.compose.foundation
                                            .layout.PaddingValues(
                                                horizontal = 14.dp,
                                                vertical = 10.dp
                                            )
                                ) {
                                    Text(
                                        "❌ Loss", color = Color.White,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "✕", color = TextMuted, fontSize = 14.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    vm.deleteJournalEntry(entry.id)
                                }
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                        )
                    }
                }
                if (journal.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { vm.clearJournal() },
                        Modifier.fillMaxWidth()
                    ) { Text("Journal Clear Koro") }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // Third-party Quotex data API placeholder — honest, connect kore na
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "Quotex Live Data API (Optional)",
                    color = TextPrimary, fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
                Text(
                    "Quotex-er nijer OTC price pete hole third-party data " +
                        "service-er paid API key lagbe (jemon OTCharts). Ekhon " +
                        "eta connect kora nai — key bosaleo ekhon kaj korbe na, " +
                        "fake connection dekhano hobe na. Chaile pore ei " +
                        "connector jog kore deya jabe.",
                    color = TextMuted, fontSize = 12.sp
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
