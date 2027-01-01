package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.JournalAutoResult
import com.example.data.JournalEntry
import com.example.data.QuotexAnalysis
import com.example.data.QuotexAsset
import com.example.data.QuotexExpiry
import com.example.data.QuotexSignal
import com.example.data.V35
import com.example.data.V89
import com.example.ui.QuantUiState
import com.example.ui.QuantViewModel
import com.example.ui.components.QuantCard
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanVector
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

/**
 * v8.9 GOLDX Tools card — Quotex tab-er uporei, lukano na.
 * v9.2 robot sorano: auto scan sobsomoy ON (toggle nai),
 * Copy Trading, Signal Sync, AI Money Management, R:R 1:3,
 * session SL/TP + Profit Lock + Trailing, Bot Check.
 * Honest: Quotex-e auto trade/copy/sync server chara hobe na.
 */
@Composable
fun V89GoldxCard(
    state: QuantUiState,
    vm: QuantViewModel,
    analysis: QuotexAnalysis?,
    journal: List<JournalEntry>,
    asset: QuotexAsset,
    expiry: QuotexExpiry,
    isOtc: Boolean,
    payout: Double,
    isAnalyzing: Boolean,
    onSelectionApplied: (QuotexAsset, QuotexExpiry, Boolean) -> Unit
) {
    val context = LocalContext.current
    val settings = state.settings
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            nowMs = System.currentTimeMillis()
        }
    }

    val money = V89.moneyPlan(
        balance = settings.moneyBalance,
        riskPct = settings.riskPctPerTrade,
        entries = journal,
        maxTradesPerDay = settings.maxTradesPerDay,
        antiMartingale = settings.antiMartingaleEnabled,
        nowMs = nowMs
    )
    val session = V89.sessionState(
        entries = journal,
        profitTarget = settings.dailyTargetAmount,
        profitTargetEnabled = settings.dailyTargetLockEnabled,
        lossLimitAmount = settings.dailyLossLimitAmount,
        lossLimitCount = settings.dailyLossLimitCount,
        lossLockEnabled = settings.dailyLossLockEnabled,
        trailingEnabled = settings.profitLockEnabled &&
            settings.trailingStopEnabled,
        givebackPct = settings.profitGivebackPct,
        maxTradesPerDay = settings.maxTradesPerDay,
        resetAtMs = settings.sessionResetAtMs,
        nowMs = nowMs
    )

    // ---- Auto scan: candle close-er 5s age nije scan ----
    // v9.2 robot sorano, sobsomoy ON. Session lock holeo
    // scan cholbe (lock sudhu banner note, trade user-er).
    LaunchedEffect(asset, expiry, isOtc) {
        var lastDueCandle = -1L
        while (true) {
            val nowSec = System.currentTimeMillis() / 1000
            val due = com.example.data.SignalLock.autoScanDueCandle(
                nowSec, expiry.seconds.toLong(), lastDueCandle
            )
            if (due != null && !isAnalyzing) {
                lastDueCandle = due
                vm.analyzeQuotex(asset, expiry, isOtc)
            }
            delay(500)
        }
    }

    // Auto scan alert: notun strong signal ele vibration +
    // notification + voice (voice setting ON thakle).
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            tts?.stop()
            tts?.shutdown()
        }
    }
    LaunchedEffect(analysis?.updatedAtMs) {
        val a = analysis ?: return@LaunchedEffect
        if (a.signal == QuotexSignal.WAIT) return@LaunchedEffect
        if (System.currentTimeMillis() - a.updatedAtMs > 30_000) {
            return@LaunchedEffect
        }
        val dir = V89.directionLabel(a.signal)
        if (settings.vibrationAlert) {
            runCatching {
                val vibrator = if (Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.S
                ) {
                    context.getSystemService(VibratorManager::class.java)
                        ?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Vibrator::class.java)
                }
                val pattern = if (a.signal == QuotexSignal.CALL) {
                    longArrayOf(0, 120, 80, 120)
                } else {
                    longArrayOf(0, 300, 100, 300, 100, 300)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(
                        VibrationEffect.createWaveform(pattern, -1)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, -1)
                }
            }
        }
        runCatching {
            val nm = context.getSystemService(
                Context.NOTIFICATION_SERVICE
            ) as android.app.NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    android.app.NotificationChannel(
                        "autopilot_signal", "Auto Scan Signal",
                        android.app.NotificationManager.IMPORTANCE_HIGH
                    )
                )
            }
            val notif = androidx.core.app.NotificationCompat
                .Builder(context, "autopilot_signal")
                .setSmallIcon(com.example.R.mipmap.ic_launcher)
                .setContentTitle(
                    "📡 Auto Scan: ${a.asset.label} $dir"
                )
                .setContentText(
                    "Sure ${a.confidencePct}% · Score ${a.score} · " +
                        "Expiry ${a.expiry.label} — Buy/Sell nije " +
                        "chap dao, auto trade hobe na."
                )
                .setAutoCancel(true)
                .build()
            nm.notify(8901, notif)
        }
        if (settings.voiceAnnouncement) {
            val text = "Auto scan signal. ${a.asset.label.replace("/", " ")} " +
                "$dir. Sure ${a.confidencePct} percent. " +
                "Buy Sell nije chap dao."
            val existing = tts
            if (existing != null) {
                existing.speak(text, TextToSpeech.QUEUE_FLUSH, null, "v89")
            } else {
                tts = TextToSpeech(context) { status ->
                    if (status == TextToSpeech.SUCCESS) {
                        val t = tts ?: return@TextToSpeech
                        val bn = t.setLanguage(Locale("bn", "BD"))
                        if (bn == TextToSpeech.LANG_MISSING_DATA ||
                            bn == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            t.setLanguage(Locale.US)
                        }
                        t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "v89")
                    }
                }
            }
        }
    }

    QuantCard(
        Modifier.fillMaxWidth(),
        borderColor = if (session.locked) CrimsonBear else CyanVector
    ) {
        Column {
            Text(
                "🛠 GOLDX Tools · v9.3",
                color = TextPrimary, fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "GOLDX-er feature gula Quotex-e jeta sotti hoy " +
                    "shudhu setai. Fake auto-trade claim nai.",
                color = TextMuted, fontSize = 11.sp
            )

            // Session lock banner (sudhu note — auto scan
            // cholche, trade neya na neya user-er siddhanto)
            if (session.locked) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "🔒 SESSION LOCK NOTE — ${session.reasonBangla}",
                    color = CrimsonBear, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.height(10.dp))
            // v9.2 robot sorano: toggle nai, auto scan ager
            // moto sobsomoy ON — confusion hobe na.
            Text(
                "🔄 Auto Scan: sobsomoy ON",
                color = TextPrimary, fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Candle close-er 5s age nije nije scan, " +
                    "BUY/SELL/CENTER signal lock, vibration/" +
                    "voice/notification alert, journal-e auto " +
                    "pending + expiry seshe auto Win/Loss hobe. " +
                    "Session lock holeo auto scan cholbe — lock " +
                    "sudhu note, trade neya na neya tomar " +
                    "siddhanto. Quotex-e auto trade click hobe " +
                    "na — official API nai, Buy/Sell chap nije " +
                    "dite hobe. Auto-click diye account ban-er " +
                    "risk neya hobe na.",
                color = TextMuted, fontSize = 11.sp
            )
            Text(
                when {
                    session.locked ->
                        "🔒 Session lock note ache — tobuo auto " +
                            "scan cholche (${asset.label}" +
                            "${if (isOtc) " OTC" else " Live"}, " +
                            "porer scan candle close-er 5s age, " +
                            "aro ~${V89.autoPilotWaitSec(nowMs / 1000, expiry.seconds.toLong())}s). " +
                            "Trade neya na neya tomar siddhanto."
                    !state.isOverlayRunning ->
                        "⚠ Floating service cholche NA — " +
                            "Quotex-er upore card/auto scan hobe " +
                            "na. Engine/Overlay tab theke " +
                            "floating icon ON koro. App khola " +
                            "thakle ekhane ${asset.label} " +
                            "candle-close scan cholbe (porer " +
                            "scan ~${V89.autoPilotWaitSec(nowMs / 1000, expiry.seconds.toLong())}s pore)."
                    else ->
                        "✅ Auto scan cholche: ${asset.label}" +
                            "${if (isOtc) " OTC" else " Live"} · " +
                            "expiry ${expiry.label} · floating " +
                            "service cholche · porer scan " +
                            "candle close-er 5s age (aro ~" +
                            "${V89.autoPilotWaitSec(nowMs / 1000, expiry.seconds.toLong())}s). " +
                            "Signal lock hobe, Buy/Sell nije " +
                            "chap dao — auto trade click hobe na."
                },
                color = when {
                    session.locked -> CrimsonBear
                    !state.isOverlayRunning -> AmberNeutral
                    else -> EmeraldBull
                },
                fontSize = 12.sp
            )

            Spacer(Modifier.height(12.dp))
            Text(
                "💰 AI Money Management",
                color = TextPrimary, fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Balance x risk% = stake. Default risk 1% " +
                    "(1-2% safe). Martingale (loss-e stake " +
                    "dwigun) OFF rakho — account sesh kore dey. " +
                    "Anti-martingale ON thakle loss streak-e " +
                    "stake kome, win streak-e cap-er moddhe " +
                    "ektu bare.",
                color = TextMuted, fontSize = 11.sp
            )
            var balanceText by remember(settings.moneyBalance) {
                mutableStateOf(
                    if (settings.moneyBalance > 0) {
                        trimNum(settings.moneyBalance)
                    } else {
                        ""
                    }
                )
            }
            Row(Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = balanceText,
                    onValueChange = { v ->
                        balanceText = V35.sanitizeDecimal(v)
                        vm.setMoneyBalance(
                            balanceText.toDoubleOrNull() ?: 0.0
                        )
                    },
                    label = { Text("Balance ($)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                var maxText by remember(settings.maxTradesPerDay) {
                    mutableStateOf(settings.maxTradesPerDay.toString())
                }
                OutlinedTextField(
                    value = maxText,
                    onValueChange = { v ->
                        maxText = v.filter { it.isDigit() }.take(3)
                        maxText.toIntOrNull()?.let {
                            vm.setMaxTradesPerDay(it)
                        }
                    },
                    label = { Text("Max trade/day") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "Risk/trade: ${"%.1f".format(settings.riskPctPerTrade)}% " +
                    "· ${V35.riskWarning(settings.riskPctPerTrade)}",
                color = TextSecondary, fontSize = 12.sp
            )
            Slider(
                value = settings.riskPctPerTrade.toFloat(),
                onValueChange = { vm.setRiskPctPerTrade(it.toDouble()) },
                valueRange = 0.5f..5f, steps = 8
            )
            ToggleRow(
                title = "🛡 Anti-Martingale",
                note = "Loss-e stake kombe, win-e cap porjonto " +
                    "barbe. Martingale ekhane nai-i.",
                checked = settings.antiMartingaleEnabled,
                onChange = { vm.setAntiMartingale(it) }
            )
            Text(
                "💵 Suggested stake: " +
                    "$${"%.2f".format(money.suggestedStake)} " +
                    "(base $${"%.2f".format(money.baseStake)}" +
                    when {
                        money.streak < 0 ->
                            ", porpor ${-money.streak} loss"
                        money.streak > 0 ->
                            ", porpor ${money.streak} win"
                        else -> ""
                    } + ")",
                color = EmeraldBull, fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(money.noteBangla, color = TextSecondary, fontSize = 12.sp)

            Spacer(Modifier.height(12.dp))
            Text(
                "🎯 R:R 1:3 Calculator",
                color = TextPrimary, fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            val reqWin = V89.requiredWinPct(payout)
            val ev = V89.expectedValuePerUnit(
                (analysis?.confidencePct ?: 0).toDouble(), payout
            )
            Text(
                "Binary-te R:R payout diye hoy: payout " +
                    "${"%.0f".format(payout)}% mane R:R 1:" +
                    "${"%.2f".format(V89.binaryRrReward(payout))}, " +
                    "break-even win lagbe ${"%.1f".format(reqWin)}%. " +
                    "1:3 R:R binary-te sombhob na (300% payout " +
                    "lagto) — ota forex/crypto style, niche plan.",
                color = TextSecondary, fontSize = 12.sp
            )
            if (analysis != null) {
                Text(
                    "Ekhonkar signal Sure ${analysis.confidencePct}% " +
                        "(estimate) diye EV: proti $1 stake-e " +
                        "${if (ev >= 0) "+" else ""}" +
                        "$${"%.3f".format(ev)} — EV positive manei " +
                        "profit guarantee na.",
                    color = if (ev >= 0) EmeraldBull else CrimsonBear,
                    fontSize = 12.sp
                )
            }
            var rrDistText by remember { mutableStateOf("") }
            OutlinedTextField(
                value = rrDistText,
                onValueChange = { rrDistText = V35.sanitizeDecimal(it) },
                label = {
                    Text("Risk distance (price-e, khali = price-er 0.1%)")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                modifier = Modifier.fillMaxWidth()
            )
            val rrEntry = analysis?.price ?: 0.0
            val rrDist = rrDistText.toDoubleOrNull()?.takeIf { it > 0 }
                ?: if (rrEntry > 0) rrEntry * 0.001 else 0.0
            val rrIsBuy = analysis?.directionSignal != QuotexSignal.PUT
            val rr = V89.rrPlan(rrEntry, rrIsBuy, rrDist)
            Text(
                if (rr == null) {
                    "Classic SL/TP plan dekhte age SIGNAL NAO — " +
                        "current real price lagbe, fake price na."
                } else {
                    "📐 ${if (rrIsBuy) "BUY" else "SELL"} plan " +
                        "(forex/crypto style): Entry " +
                        "${asset.fmtPrice(rr.entry)} · SL " +
                        "${asset.fmtPrice(rr.stopLoss)} · TP1 (1:1) " +
                        "${asset.fmtPrice(rr.tp1)} · TP2 (1:2) " +
                        "${asset.fmtPrice(rr.tp2)} · TP3 (1:3) " +
                        "${asset.fmtPrice(rr.tp3)}. Binary-te SL/TP " +
                        "bosano jay na, expiry-tei result."
                },
                color = CyanVector, fontSize = 12.sp
            )

            Spacer(Modifier.height(12.dp))
            Text(
                "🔒 Auto SL/TP + Profit Lock + Trailing (Session)",
                color = TextPrimary, fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Aajker journal hisab: net " +
                    "${if (session.netToday >= 0) "+" else ""}" +
                    "${"%.2f".format(session.netToday)}" +
                    "${if (session.usingAmounts) "$" else " unit " +
                        "(stake set nai bole unit hisab)"} · " +
                    "peak ${"%.2f".format(session.peakNet)} · " +
                    "Win ${session.winsToday} · Loss " +
                    "${session.lossesToday} · Settled trade " +
                    "${session.tradesToday}/${settings.maxTradesPerDay} " +
                    "(pending ${session.pendingToday} ta, lock " +
                    "hisabe na). " +
                    "Profit target ar daily loss limit ager " +
                    "Daily Target/Loss Lock thekei ashe (niche " +
                    "Quotex setting-e bosao).",
                color = TextSecondary, fontSize = 12.sp
            )
            ToggleRow(
                title = "🔒 Trailing Profit Lock",
                note = "Default OFF (safe). ON korle peak profit " +
                    "theke giveback% neme ele session lock note " +
                    "asbe (auto scan cholbe, trade tomar) " +
                    "— kintu kompokkhe 4 settled trade + peak " +
                    "2 unit na hole lock hobe na, tai 1 Win + " +
                    "1 Loss-e lock atkabe na.",
                checked = settings.profitLockEnabled &&
                    settings.trailingStopEnabled,
                onChange = {
                    vm.setProfitLock(it)
                    vm.setTrailingStop(it)
                }
            )
            Text(
                "Giveback limit: " +
                    "${"%.0f".format(settings.profitGivebackPct)}% " +
                    "(peak theke eto namlei lock)",
                color = TextSecondary, fontSize = 12.sp
            )
            Slider(
                value = settings.profitGivebackPct.toFloat(),
                onValueChange = { vm.setProfitGivebackPct(it.toDouble()) },
                valueRange = 10f..80f, steps = 13
            )
            // Per-signal trailing note (live price scan-e update)
            val pending = journal.firstOrNull {
                it.result == "PENDING" && it.price > 0 &&
                    V89.assetForLabel(it.assetLabel) == asset
            }
            var peakPrice by remember(pending?.id) {
                mutableStateOf(pending?.price ?: 0.0)
            }
            val livePrice = analysis?.takeIf { it.asset == asset }?.price
                ?: asset.cryptoPair?.let { state.livePrices[it] }
                ?: 0.0
            LaunchedEffect(livePrice, pending?.id) {
                val p = pending ?: return@LaunchedEffect
                if (livePrice <= 0) return@LaunchedEffect
                val isBuy = p.signalLabel == "CALL" ||
                    p.signalLabel == "BUY"
                peakPrice = when {
                    peakPrice <= 0 -> livePrice
                    isBuy -> maxOf(peakPrice, livePrice)
                    else -> minOf(peakPrice, livePrice)
                }
            }
            if (pending != null && livePrice > 0) {
                val note = V89.trailingNote(
                    isBuy = pending.signalLabel == "CALL" ||
                        pending.signalLabel == "BUY",
                    entryPrice = pending.price,
                    peakPrice = peakPrice,
                    currentPrice = livePrice,
                    reversePct = settings.trailingReversePct
                )
                if (note != null) {
                    Text(
                        note.textBangla,
                        color = if (note.exitSuggested) {
                            AmberNeutral
                        } else {
                            TextSecondary
                        },
                        fontSize = 12.sp
                    )
                }
            } else {
                Text(
                    "📉 Per-signal trailing: pending trade thakle " +
                        "entry theke best price track kore ulta " +
                        "${"%.2f".format(settings.trailingReversePct)}% " +
                        "ghure gele exit suggestion dibe. Auto " +
                        "exit hobe na, nije chap dao.",
                    color = TextMuted, fontSize = 11.sp
                )
            }
            OutlinedButton(
                onClick = {
                    vm.resetSession()
                    Toast.makeText(
                        context,
                        "Session reset — aajker lock hisab notun " +
                            "theke shuru. Sabdhane trade koro.",
                        Toast.LENGTH_LONG
                    ).show()
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("🔄 Session Reset (lock kholo)")
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "👥 Copy Trading (real version)",
                color = TextPrimary, fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Signal text/code copy ba share koro — onno " +
                    "phone-e app-e paste korle same pair/expiry " +
                    "bosbe. Onno Quotex account-e auto copy hobe " +
                    "na, server/API lagbe (Quotex-er API nai).",
                color = TextMuted, fontSize = 11.sp
            )
            ToggleRow(
                title = "👥 Copy Mode",
                note = "ON thakle paste kora signal-er setting " +
                    "niche theke bosano jabe.",
                checked = settings.copyModeEnabled,
                onChange = { vm.setCopyMode(it) }
            )
            val signalText = analysis?.let { a ->
                V89.signalText(
                    assetLabel = a.asset.label,
                    direction = V89.directionLabel(a.directionSignal),
                    expiryLabel = a.expiry.label,
                    isOtc = a.isOtc,
                    surePct = a.confidencePct,
                    score = a.score,
                    stake = money.suggestedStake,
                    payoutPct = payout,
                    timeMs = a.updatedAtMs
                )
            }
            Row(Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (signalText == null) {
                            Toast.makeText(
                                context,
                                "Age SIGNAL NAO — signal chara copy " +
                                    "hobe na, fake signal na.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            copyToClipboard(context, signalText)
                            Toast.makeText(
                                context, "Signal copy hoyeche ✅",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("📋 Signal Copy") }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        if (signalText == null) {
                            Toast.makeText(
                                context,
                                "Age SIGNAL NAO — signal chara share " +
                                    "hobe na, fake signal na.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else {
                            shareText(context, signalText)
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("📤 Signal Share") }
            }
            if (settings.copyModeEnabled) {
                var pasteText by remember { mutableStateOf("") }
                var pasteMsg by remember { mutableStateOf<String?>(null) }
                OutlinedTextField(
                    value = pasteText,
                    onValueChange = { pasteText = it },
                    label = { Text("Signal code/text paste koro") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val parsed = V89.parseSignal(pasteText)
                        pasteMsg = when {
                            parsed == null ->
                                "⚠ Code bujha gelo na — GURU1 code " +
                                    "ba pair+BUY/SELL+expiry shoho " +
                                    "text dao. Fake setting bosbe na."
                            vm.applyCopiedSignal(parsed) -> {
                                val a = V89.assetForLabel(
                                    parsed.assetLabel
                                )!!
                                val e = V89.expiryForLabel(
                                    parsed.expiryLabel
                                ) ?: expiry
                                onSelectionApplied(a, e, parsed.isOtc)
                                "✅ Copy bosche: ${a.label} " +
                                    "${parsed.direction} · expiry " +
                                    "${e.label}. Auto scan cholche, " +
                                    "SIGNAL NAO-o chap dite paro — " +
                                    "trade nije chap dite hobe."
                            }
                            else ->
                                "⚠ Pair app-e nai: " +
                                    "${parsed.assetLabel} — setting " +
                                    "boslo na."
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("👥 Copy Setting Bosao") }
                pasteMsg?.let {
                    Text(it, color = CyanVector, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "🔄 Signal Sync (local)",
                color = TextPrimary, fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                V89.syncStatusLine(
                    lastSignalMs = analysis?.updatedAtMs ?: 0L,
                    assetLabel = analysis?.asset?.label,
                    direction = analysis?.let {
                        V89.directionLabel(it.directionSignal)
                    },
                    pendingCount = journal.count {
                        it.result == "PENDING"
                    },
                    nowMs = nowMs
                ),
                color = TextSecondary, fontSize = 12.sp
            )
            Row(Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val code = V89.settingsCode(
                            assetLabel = asset.label,
                            expiryLabel = expiry.label,
                            isOtc = isOtc,
                            threshold = settings.highSureThreshold,
                            riskPct = settings.riskPctPerTrade,
                            balance = settings.moneyBalance,
                            maxTradesPerDay = settings.maxTradesPerDay
                        )
                        copyToClipboard(context, code)
                        Toast.makeText(
                            context,
                            "Settings code copy hoyeche ✅ Onno " +
                                "phone-e paste kore import koro.",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("📋 Settings Code Copy") }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(
                    onClick = {
                        val code = V89.settingsCode(
                            assetLabel = asset.label,
                            expiryLabel = expiry.label,
                            isOtc = isOtc,
                            threshold = settings.highSureThreshold,
                            riskPct = settings.riskPctPerTrade,
                            balance = settings.moneyBalance,
                            maxTradesPerDay = settings.maxTradesPerDay
                        )
                        shareText(context, code)
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("📤 Code Share") }
            }
            var importText by remember { mutableStateOf("") }
            var importMsg by remember { mutableStateOf<String?>(null) }
            OutlinedTextField(
                value = importText,
                onValueChange = { importText = it },
                label = { Text("Settings code paste koro (import)") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val parsed = V89.parseSettingsCode(importText)
                    importMsg = when {
                        parsed == null ->
                            "⚠ Settings code bujha gelo na — " +
                                "GURU-SET1 code dao."
                        vm.applySettingsCode(parsed) -> {
                            val a = V89.assetForLabel(
                                parsed.assetLabel
                            )!!
                            val e = V89.expiryForLabel(
                                parsed.expiryLabel
                            ) ?: expiry
                            onSelectionApplied(a, e, parsed.isOtc)
                            "✅ Settings import hoyeche: ${a.label} " +
                                "· expiry ${e.label} · threshold " +
                                "${parsed.threshold}% · risk " +
                                "${parsed.riskPct}%."
                        }
                        else ->
                            "⚠ Pair app-e nai: ${parsed.assetLabel}."
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("🔄 Settings Import Koro") }
            importMsg?.let {
                Text(it, color = CyanVector, fontSize = 12.sp)
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "🩺 Bot Check",
                color = TextPrimary, fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Bot check kore problem dekhay, kichu auto " +
                    "thik kore (server ping, stale pending " +
                    "resolve try, purano hole re-scan). Bot " +
                    "nije feature add kore na, code fix kore na.",
                color = TextMuted, fontSize = 11.sp
            )
            var robotLines by remember {
                mutableStateOf<List<V89.RobotLine>?>(null)
            }
            var robotMsg by remember { mutableStateOf<String?>(null) }
            Button(
                onClick = {
                    vm.robotAutoFix()
                    val stale = journal.count {
                        it.result == "PENDING" &&
                            JournalAutoResult.isDue(
                                it, System.currentTimeMillis()
                            )
                    }
                    val lastScan = analysis?.updatedAtMs ?: 0L
                    val ageSec = if (lastScan > 0) {
                        (System.currentTimeMillis() - lastScan) / 1000
                    } else {
                        -1L
                    }
                    robotMsg = if (ageSec < 0 || ageSec > 180) {
                        // v9.2 session lock thakleo re-scan hobe
                        vm.analyzeQuotex(asset, expiry, isOtc)
                        "Purano/no scan — re-scan chalano " +
                            "hoyeche. Server ping + pending " +
                            "resolve-o try hocche, ektu pore " +
                            "abar Bot Check chap dao."
                    } else {
                        "Server ping + pending resolve try " +
                            "hocche, ektu pore abar Bot Check " +
                            "chap dile fresh status dekhabe."
                    }
                    robotLines = V89.robotCheck(
                        serverOnline = state.serverStatuses.count {
                            it.online
                        },
                        serverTotal = state.serverStatuses.size,
                        pendingCount = journal.count {
                            it.result == "PENDING"
                        },
                        stalePendingCount = stale,
                        overlayPermission =
                            state.permissions.hasOverlayPermission,
                        notificationPermission =
                            state.permissions.hasNotificationPermission,
                        lastScanMs = lastScan,
                        overlayRunning = state.isOverlayRunning
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("🩺 Bot Check Chalao") }
            robotLines?.forEach { line ->
                Text(
                    (if (line.ok) "✅ " else "⚠ ") + line.textBangla,
                    color = if (line.ok) EmeraldBull else AmberNeutral,
                    fontSize = 12.sp
                )
            }
            robotMsg?.let {
                Text(it, color = CyanVector, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    note: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title, color = TextPrimary, fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(note, color = TextMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private fun trimNum(v: Double): String =
    if (v == v.toLong().toDouble()) v.toLong().toString()
    else "%.2f".format(Locale.US, v)

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(
        Context.CLIPBOARD_SERVICE
    ) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("GURU Quant Bot", text))
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(
        Intent.createChooser(intent, "Signal share koro")
    )
}
