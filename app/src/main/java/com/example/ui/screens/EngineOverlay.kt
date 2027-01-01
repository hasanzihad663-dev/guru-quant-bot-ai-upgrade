package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.OverlayDisplayMode
import com.example.data.QuotexAsset
import com.example.data.QuotexExpiry
import com.example.data.PinManager
import com.example.data.AccessCode
import com.example.data.AccessExpiry
import com.example.data.AccessManager
import com.example.data.SecureKeyStore
import com.example.ui.QuantUiState
import com.example.ui.QuantViewModel
import com.example.ui.components.FloatingOverlayPreviewWidget
import com.example.ui.components.LivePulseDot
import com.example.ui.components.QuantCard
import com.example.ui.theme.AmberNeutral
import com.example.ui.theme.CrimsonBear
import com.example.ui.theme.CyanVector
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
private fun ScreenTitle(title: String, subtitle: String) {
    Column {
        Text(
            title, color = TextPrimary, fontSize = 20.sp,
            fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold
        )
        Text(subtitle, color = TextMuted, fontSize = 12.sp)
    }
}

@Composable
private fun ParamSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color = CyanVector,
    onValueChange: (Float) -> Unit
) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = TextSecondary, fontSize = 13.sp)
            Text(
                valueText, color = accent, fontSize = 13.sp,
                fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold
            )
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label, color = TextMuted, fontSize = 12.sp,
            modifier = Modifier.weight(1f), maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.width(8.dp))
        Text(
            value, color = TextPrimary, fontSize = 12.sp,
            fontFamily = JetBrainsMonoFontFamily,
            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EngineScreen(state: QuantUiState, vm: QuantViewModel) {
    val config = state.settings.quantConfig
    val diag = state.diagnostics
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.US) }
    val context = LocalContext.current
    val secureStore = remember { SecureKeyStore(context) }
    var hasKeys by remember { mutableStateOf(secureStore.hasApiCredentials()) }
    var apiKeyInput by remember { mutableStateOf("") }
    var apiSecretInput by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ScreenTitle(
                "Quant Engine & Feed",
                "Tune indicator math and inspect live HTTPS diagnostics"
            )
            LivePulseDot(state.connectionStatus)
        }
        Spacer(Modifier.height(14.dp))

        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "Indicator Parameters", color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                ParamSlider(
                    "EMA Fast Length", config.emaFastPeriod.toString(),
                    config.emaFastPeriod.toFloat(), 3f..30f, EmeraldBull
                ) { v -> vm.updateQuantParams { it.copy(emaFastPeriod = v.roundToInt()) } }
                ParamSlider(
                    "EMA Slow Length", config.emaSlowPeriod.toString(),
                    config.emaSlowPeriod.toFloat(), 10f..60f, CyanVector
                ) { v -> vm.updateQuantParams { it.copy(emaSlowPeriod = v.roundToInt()) } }
                ParamSlider(
                    "RSI Period", config.rsiPeriod.toString(),
                    config.rsiPeriod.toFloat(), 5f..30f, AmberNeutral
                ) { v -> vm.updateQuantParams { it.copy(rsiPeriod = v.roundToInt()) } }
                ParamSlider(
                    "RSI Overbought Threshold", config.rsiOverbought.roundToInt().toString(),
                    config.rsiOverbought, 55f..90f, CrimsonBear
                ) { v -> vm.updateQuantParams { it.copy(rsiOverbought = v) } }
                ParamSlider(
                    "RSI Oversold Threshold", config.rsiOversold.roundToInt().toString(),
                    config.rsiOversold, 10f..45f, EmeraldBull
                ) { v -> vm.updateQuantParams { it.copy(rsiOversold = v) } }
                Spacer(Modifier.height(8.dp))
                Button(onClick = { vm.refreshNow() }, Modifier.fillMaxWidth()) {
                    Text(if (state.isRefreshing) "Scanning…" else "Force Full Market Scan")
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "HTTPS Feed Diagnostics", color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Spacer(Modifier.height(6.dp))
                DiagRow("Active Endpoint", diag.activeEndpoint)
                DiagRow("Latency", "${diag.lastLatencyMs} ms")
                DiagRow(
                    "Last Success",
                    if (diag.lastSuccessMs == 0L) "Not synced"
                    else timeFmt.format(Date(diag.lastSuccessMs))
                )
                DiagRow("Successful Polls", diag.successfulPolls.toString())
                DiagRow("Failed Polls", diag.failedPolls.toString())
                DiagRow("Refresh Interval", "${state.settings.refreshSeconds}s")
                if (diag.lastError != null) {
                    DiagRow("Last Error", diag.lastError)
                }
                Spacer(Modifier.height(8.dp))
                ParamSlider(
                    "Refresh Seconds", "${state.settings.refreshSeconds}s",
                    state.settings.refreshSeconds.toFloat(), 5f..120f
                ) { v -> vm.setRefreshSeconds(v.roundToInt()) }
            }
        }
        Spacer(Modifier.height(12.dp))

        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "Transport Security", color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Spacer(Modifier.height(6.dp))
                Text("TLS / HTTPS Only (Cleartext Off)", color = EmeraldBull, fontSize = 13.sp)
                Text(
                    "Runs a user-initiated specialUse foreground service " +
                        "(FloatingBotService) solely while the overlay bubble is " +
                        "toggled on. No trading exchange keys are requested or stored.",
                    color = TextSecondary, fontSize = 12.sp
                )
                Text(
                    "Backup off (allowBackup=false), tai settings/API data " +
                        "cloud backup-e jay na.",
                    color = TextMuted, fontSize = 12.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // Optional future feature — original-e chilo na, paper mode-e bondho.
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "Optional API Key (Paper Mode)", color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "Original app-e eta chilo na. Future-e Futures/auto-trade " +
                        "lagle ekhane key rakha jabe — Android Keystore diye " +
                        "encrypted thakbe. Ekhon paper mode, kono live order hobe na.",
                    color = AmberNeutral, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                if (hasKeys) {
                    Text(
                        "API key secure vabe save ache (dekhano hobe na).",
                        color = EmeraldBull, fontSize = 13.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            secureStore.clearApiCredentials()
                            hasKeys = false
                        },
                        Modifier.fillMaxWidth()
                    ) { Text("Key Muche Dao") }
                } else {
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("API Key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = apiSecretInput,
                        onValueChange = { apiSecretInput = it },
                        label = { Text("API Secret") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (apiKeyInput.isNotBlank() && apiSecretInput.isNotBlank()) {
                                secureStore.saveApiCredentials(
                                    apiKeyInput.trim(), apiSecretInput.trim()
                                )
                                apiKeyInput = ""
                                apiSecretInput = ""
                                hasKeys = true
                            }
                        },
                        Modifier.fillMaxWidth()
                    ) { Text("Secure Vabe Save Koro") }
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // PIN bodlano
        val pinManager = remember { PinManager(context) }
        var currentPin by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var pinMessage by remember { mutableStateOf<String?>(null) }
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "🔐 PIN Lock", color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "App khulle PIN chaibe. PIN bodlate chaile ekhane notun PIN dao " +
                        "(5 digit). PIN encrypted hash hisebe save thake.",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { currentPin = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("Ekhonkar PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("Notun PIN (5 digit)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("Notun PIN abar dao") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        pinMessage = when {
                            !pinManager.verify(currentPin) ->
                                "Ekhonkar PIN vul."
                            newPin.length != 5 ->
                                "Notun PIN 5 digit hote hobe."
                            newPin != confirmPin ->
                                "Notun PIN duto mile nai."
                            else -> {
                                pinManager.changePin(newPin)
                                currentPin = ""; newPin = ""; confirmPin = ""
                                "PIN bodle geche. Porer bar notun PIN lagbe."
                            }
                        }
                    },
                    Modifier.fillMaxWidth()
                ) { Text("PIN Bodlao") }
                if (pinMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(pinMessage!!, color = AmberNeutral, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Onno mobile-er jonno access code (owner ekhan theke banabe)
        var shareExpiry by remember { mutableStateOf(AccessExpiry.SEVEN_DAYS) }
        var generatedCode by remember { mutableStateOf<String?>(null) }
        var shareMessage by remember { mutableStateOf<String?>(null) }
        val accessManager = remember { AccessManager(context) }
        val isAdminDevice = remember { accessManager.isAdminDevice(context) }
        var adminPinInput by remember { mutableStateOf("") }
        var sharePersonName by remember { mutableStateOf("") }
        var referralName by remember { mutableStateOf("") }
        val adminCodeStore = remember {
            com.example.data.AdminCodeStore(context)
        }
        var codeRecords by remember {
            mutableStateOf(adminCodeStore.load())
        }
        var adminUnlocked by remember { mutableStateOf(false) }
        var adminError by remember { mutableStateOf<String?>(null) }
        var redeemCodeInput by remember { mutableStateOf("") }
        var redeemMessage by remember { mutableStateOf<String?>(null) }
        var planStatus by remember {
            mutableStateOf(accessManager.planStatusBangla(context))
        }
        var adUnitInput by remember {
            mutableStateOf(
                com.example.data.RewardedAds.unitId(context)
            )
        }
        var adMessage by remember { mutableStateOf<String?>(null) }
        var adProgress by remember {
            mutableStateOf(accessManager.adProgressToday())
        }
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "📱 Onno Mobile / Share",
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                // v1.9: Admin-er masked chhobi + premium bot logo
                val adminPhoto = remember {
                    runCatching {
                        context.assets.open("admin_zihad_masked.webp")
                            .use {
                                android.graphics.BitmapFactory
                                    .decodeStream(it)
                            }
                    }.getOrNull()
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 6.dp)
                ) {
                    if (adminPhoto != null) {
                        Image(
                            bitmap = adminPhoto.asImageBitmap(),
                            contentDescription = "Admin Zihad",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .width(54.dp)
                                .height(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Image(
                        painter = painterResource(
                            R.drawable.ic_guru_quant_emblem
                        ),
                        contentDescription = "GURU Quant Bot logo",
                        modifier = Modifier
                            .width(44.dp)
                            .height(44.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "👑 Admin: Zihad",
                            color = EmeraldBull, fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "GURU Quant Bot v10.1",
                            color = TextMuted, fontSize = 12.sp
                        )
                        Text(
                            "Gol icon tap = chhoto page · SCAN-er pashe " +
                                "📸 screenshot scan · 30+ indicator",
                            color = TextMuted, fontSize = 10.sp
                        )
                    }
                }
                // v1.9: Support button — tap korle Admin-er
                // Telegram khulbe
                OutlinedButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(
                                        "https://t.me/Hihddbhajjanl99"
                                    )
                                )
                            )
                        }
                    },
                    Modifier.fillMaxWidth()
                ) {
                    Text("💬 Support (Telegram) — Admin Zihad")
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Plan: Free daily 6 scan · 7 din 200 taka · " +
                        "30 din 600 taka · Lifetime 1000 taka. " +
                        "Code thakle unlimited scan; meyad sesh hole " +
                        "abar daily 6ta free scan. Floating icon scan " +
                        "sob user-i korte parbe (free limit/code shoho).",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    planStatus,
                    color = EmeraldBull, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                if (!isAdminDevice) {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = redeemCodeInput,
                        onValueChange = {
                            redeemCodeInput = it.uppercase().take(60)
                            redeemMessage = null
                        },
                        label = { Text("Access Code Bosao (GURU-…)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val lockMs =
                                accessManager.codeLockoutRemainingMs()
                            redeemMessage = if (lockMs > 0) {
                                "Onekbar vul code! " +
                                    "${(lockMs / 1000) + 1} second por " +
                                    "try koro."
                            } else when (
                                val result =
                                    AccessCode.verify(redeemCodeInput)
                            ) {
                                is com.example.data.AccessCodeResult.Valid -> {
                                    if (accessManager.isCodeAlreadyUsed(
                                            redeemCodeInput
                                        )
                                    ) {
                                        "Ei code ei phone-e agei use " +
                                            "hoye geche. Notun code nao."
                                    } else {
                                        accessManager.markCodeUsed(
                                            redeemCodeInput
                                        )
                                        accessManager.resetCodeAttempts()
                                        accessManager.markActivated()
                                        accessManager.markUser()
                                        accessManager.setPlan(
                                            result.expiryEpochDay,
                                            if (result.expiryEpochDay == 0L) {
                                                "Lifetime plan"
                                            } else {
                                                "Code plan"
                                            }
                                        )
                                        redeemCodeInput = ""
                                        planStatus = accessManager
                                            .planStatusBangla(context)
                                        "✅ Code boseche — ekhon " +
                                            "unlimited scan!"
                                    }
                                }
                                is com.example.data.AccessCodeResult
                                    .Expired -> {
                                    accessManager
                                        .recordFailedCodeAttempt()
                                    "Code-er meyad sesh. Admin Zihad-er " +
                                        "kach theke notun code nao."
                                }
                                com.example.data.AccessCodeResult
                                    .Invalid -> {
                                    accessManager
                                        .recordFailedCodeAttempt()
                                    "Code vul. Thikmoto likhe abar " +
                                        "try koro."
                                }
                            }
                        },
                        Modifier.fillMaxWidth()
                    ) { Text("🔑 Code Bosiye Unlimited Koro") }
                    if (redeemMessage != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            redeemMessage!!,
                            color = AmberNeutral, fontSize = 12.sp
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Spacer(Modifier.height(12.dp))
                Text(
                    "📺 Ad Dekhe Free Scan",
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
                Text(
                    "2ta rewarded ad dekhle +2 free scan — jotobar dekhba " +
                        "totobar paba, daily cap nai (aaj ad " +
                        "$adProgress/2). Admin Zihad-er real AdMob ID " +
                        "bosano ache; app review pending thakle ad " +
                        "nao aste pare — fake ad dekhano hobe na.",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        val activity = context as? android.app.Activity
                        if (activity == null) {
                            adMessage = "Ad ekhan theke khola gelo na."
                        } else {
                            com.example.data.RewardedAds.showRewardedAd(
                                activity,
                                onReward = { granted ->
                                    adProgress = accessManager
                                        .adProgressToday()
                                    planStatus = accessManager
                                        .planStatusBangla(context)
                                    adMessage = if (granted > 0) {
                                        "🎉 +$granted free scan jog " +
                                            "holo! Aaj aro " +
                                            "${accessManager.freeScansLeftToday()}ta " +
                                            "scan baki."
                                    } else {
                                        "✅ 1ta ad sesh ($adProgress/2). " +
                                            "Aro 1ta ad dekhle +2 scan."
                                    }
                                },
                                onMessage = { adMessage = it }
                            )
                        }
                    },
                    Modifier.fillMaxWidth()
                ) { Text("📺 Ad Dekho — 2 Ad = +2 Scan") }
                if (adMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(adMessage!!, color = AmberNeutral, fontSize = 12.sp)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = adUnitInput,
                    onValueChange = { adUnitInput = it.take(80) },
                    label = { Text("AdMob Rewarded Ad Unit ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        com.example.data.RewardedAds.saveUnitId(
                            context, adUnitInput
                        )
                        adMessage = if (adUnitInput.isBlank()) {
                            "Ad unit ID khali — ad setup baki."
                        } else {
                            "Ad unit ID save holo ei phone-e. " +
                                "Shobar phone-e kaj korte porer " +
                                "version-e ID app-e bosiye dite hobe."
                        }
                    },
                    Modifier.fillMaxWidth()
                ) { Text("Ad Unit ID Save Koro") }
                if (!isAdminDevice) {
                    Text(
                        "🔒 Code banano sudhu Admin Zihad-er jonno. " +
                            "Tumi access code diye dhukecho, tai tumi " +
                            "nijer PIN use korte parba kintu notun code " +
                            "banate parba na.",
                        color = AmberNeutral, fontSize = 13.sp
                    )
                } else if (!adminUnlocked) {
                    Text(
                        "Code banate Admin PIN dao (tomar app kholar PIN).",
                        color = TextSecondary, fontSize = 13.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = adminPinInput,
                        onValueChange = {
                            adminPinInput = it.filter { c -> c.isDigit() }.take(5)
                            adminError = null
                        },
                        label = { Text("Admin PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (adminError != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(adminError!!, color = CrimsonBear, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (pinManager.verify(adminPinInput)) {
                                adminUnlocked = true
                                adminPinInput = ""
                                accessManager.markAdmin()
                            } else {
                                adminError = "Admin PIN vul."
                            }
                        },
                        Modifier.fillMaxWidth()
                    ) { Text("🔓 Admin Unlock Koro") }
                } else {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = referralName,
                        onValueChange = { referralName = it.take(40) },
                        label = {
                            Text("Referral naam/code (ke pathiyeche)")
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        "Referral system: ke kar maddhome eseche record " +
                            "thakbe. Free din/commission Admin Zihad nije " +
                            "manually dibe — automatic payment nai.",
                        color = TextMuted, fontSize = 11.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = sharePersonName,
                        onValueChange = { sharePersonName = it.take(40) },
                        label = { Text("Kar jonno code? (naam)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Plan bachai koro:", color = TextSecondary, fontSize = 13.sp)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AccessExpiry.entries.forEach { exp ->
                            FilterChip(
                                selected = shareExpiry == exp,
                                onClick = { shareExpiry = exp },
                                label = { Text(exp.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val code = AccessCode.generate(shareExpiry)
                            generatedCode = code
                            shareMessage = null
                            adminCodeStore.add(
                                com.example.data.AdminCodeRecord(
                                    id = "code-" +
                                        System.currentTimeMillis(),
                                    personName = sharePersonName
                                        .ifBlank { "Naam deya nai" },
                                    expiryLabel = shareExpiry.label,
                                    expiryEpochDay =
                                        com.example.data.AdminCodeStore
                                            .expiryEpochDay(shareExpiry),
                                    createdMs = System.currentTimeMillis(),
                                    codeHash =
                                        com.example.data.AdminCodeStore
                                            .hashCode(code),
                                    referralName = referralName.trim()
                                )
                            )
                            codeRecords = adminCodeStore.load()
                        },
                        Modifier.fillMaxWidth()
                    ) { Text("🔑 Notun Access Code Banao") }
                    if (generatedCode != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            generatedCode!!,
                            color = EmeraldBull, fontSize = 18.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Plan: ${shareExpiry.label}. Ei code ta jar phone-e " +
                                "app diba take dao. Code save thake na — hariye " +
                                "gele notun code banao.",
                            color = TextSecondary, fontSize = 12.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(
                                        android.content.Context.CLIPBOARD_SERVICE
                                    ) as android.content.ClipboardManager
                                    clipboard.setPrimaryClip(
                                        android.content.ClipData.newPlainText(
                                            "GURU Quant Bot Access Code",
                                            generatedCode!!
                                        )
                                    )
                                    shareMessage = "Code copy hoyeche."
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("📋 Copy") }
                            Button(
                                onClick = {
                                    val sendIntent = android.content.Intent(
                                        android.content.Intent.ACTION_SEND
                                    ).apply {
                                        type = "text/plain"
                                        putExtra(
                                            android.content.Intent.EXTRA_TEXT,
                                            "GURU Quant Bot access code: " +
                                                generatedCode!! +
                                                "\nApp khule 'Access Code Ache' " +
                                                "chap diye code ta bosao, tarpor " +
                                                "nijer PIN set koro."
                                        )
                                    }
                                    runCatching {
                                        context.startActivity(
                                            android.content.Intent.createChooser(
                                                sendIntent, "Access code pathao"
                                            )
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("📤 Share") }
                        }
                    }
                    if (shareMessage != null) {
                        Spacer(Modifier.height(6.dp))
                        Text(shareMessage!!, color = EmeraldBull, fontSize = 12.sp)
                    }
                }
                if (isAdminDevice && codeRecords.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "👑 Admin Panel — Kare Code Diso",
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp
                    )
                    Text(
                        "Record sudhu ei phone-e local. Offline bole onno " +
                            "phone-e code use hoyeche kina ekhan theke " +
                            "dekha jay na.",
                        color = TextMuted, fontSize = 11.sp
                    )
                    val recordFmt = remember {
                        SimpleDateFormat("dd MMM HH:mm", Locale.US)
                    }
                    codeRecords.take(20).forEach { record ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    record.personName,
                                    color = TextPrimary, fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    (if (record.referralName.isNotBlank()) {
                                        "Referral: ${record.referralName} · "
                                    } else "") +
                                        "Meyad: ${record.expiryLabel} · Banano: " +
                                        recordFmt.format(
                                            Date(record.createdMs)
                                        ) + " · " + record.statusBangla(),
                                    color = TextMuted, fontSize = 11.sp
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    adminCodeStore.delete(record.id)
                                    codeRecords = adminCodeStore.load()
                                }
                            ) { Text("Muche Dao") }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "⚠ Sotti kotha: offline system bole banano code batil " +
                        "(revoke) kora jay na — puran code meyad sesh na howa " +
                        "porjonto kaj korbe. Tai chhoto meyader code dao, ar " +
                        "code sudhu jar dorkar takei dao.",
                    color = AmberNeutral, fontSize = 11.sp
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- v8.3: TwelveData API key (user-er nijer account) ----
        val twelveStatus by vm.twelveDataStatus
            .collectAsStateWithLifecycle()
        var twelveKeyText by remember { mutableStateOf("") }
        var twelveSaved by remember { mutableStateOf(vm.hasTwelveDataKey()) }
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "🔑 TwelveData API Key",
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "TwelveData account-er key ekhane bosao. Key " +
                        "encrypted save thakbe, kauke dio na. Key thakle " +
                        "TwelveData server live hobe, na thakle free " +
                        "server (Biquote/Yahoo) cholbe. Free Basic: " +
                        "800 credit/day, 8/min — app cache + guard diye " +
                        "credit bachay, quota sesh hole free fallback. " +
                        "Forex/gold/silver/oil/crypto/stock candle asbe; " +
                        "US index free-te nai bole Yahoo data. Indicator " +
                        "candle theke local hisab (credit bache).",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    vm.twelveDataStatusLine(),
                    color = AmberNeutral, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = twelveKeyText,
                    onValueChange = { twelveKeyText = it },
                    label = {
                        Text(
                            if (twelveSaved) {
                                "API Key (save ache, bodlate notun dao)"
                            } else {
                                "TwelveData API Key"
                            }
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (twelveKeyText.isNotBlank()) {
                                vm.saveTwelveDataKey(twelveKeyText)
                                twelveKeyText = ""
                                twelveSaved = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("💾 Save Koro") }
                    OutlinedButton(
                        onClick = { vm.testTwelveDataKey() },
                        modifier = Modifier.weight(1f)
                    ) { Text("🔍 Test Koro") }
                }
                if (twelveSaved) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            vm.clearTwelveDataKey()
                            twelveSaved = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Key Muche Dao") }
                }
                if (twelveStatus != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        twelveStatus!!,
                        color = AmberNeutral, fontSize = 12.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- v9.1: onno free data (Alpha/Finnhub nijer key +
        // Frankfurter/CoinGecko keyless + Binance/Kraken public) ----
        val freeDataStatus by vm.freeDataStatus
            .collectAsStateWithLifecycle()
        var alphaKeyText by remember { mutableStateOf("") }
        var alphaSaved by remember {
            mutableStateOf(vm.hasOptionalKey("alpha")) }
        var finnKeyText by remember { mutableStateOf("") }
        var finnSaved by remember {
            mutableStateOf(vm.hasOptionalKey("finnhub")) }
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "🌐 Free Data Sources · v9.1",
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "Binance + Kraken public data (book/flow/depth/" +
                        "long-short) crypto scan-e nijei jog hoy, key " +
                        "lage na. Frankfurter (ECB daily rate) + " +
                        "CoinGecko (BTC price) keyless cross-check. " +
                        "Alpha Vantage (free 25/day) nijer key bosale " +
                        "forex/stock candle fallback hobe. Finnhub " +
                        "nijer free key bosale stock quote + market " +
                        "news asbe. Key encrypted save, kauke dio na. " +
                        "Shob ek BUY/SELL/CENTER score-e, Sure cap 65, " +
                        "win guarantee na, Quotex auto-trade na.",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = alphaKeyText,
                    onValueChange = { alphaKeyText = it },
                    label = {
                        Text(if (alphaSaved)
                            "Alpha Vantage Key (save ache)"
                        else "Alpha Vantage API Key (optional)")
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (alphaKeyText.isNotBlank()) {
                                vm.saveOptionalKey("alpha", alphaKeyText)
                                alphaKeyText = ""
                                alphaSaved = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("💾 Alpha Save") }
                    if (alphaSaved) {
                        OutlinedButton(
                            onClick = {
                                vm.clearOptionalKey("alpha")
                                alphaSaved = false
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Muche Dao") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = finnKeyText,
                    onValueChange = { finnKeyText = it },
                    label = {
                        Text(if (finnSaved)
                            "Finnhub Key (save ache)"
                        else "Finnhub API Key (optional)")
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (finnKeyText.isNotBlank()) {
                                vm.saveOptionalKey("finnhub", finnKeyText)
                                finnKeyText = ""
                                finnSaved = true
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("💾 Finnhub Save") }
                    if (finnSaved) {
                        OutlinedButton(
                            onClick = {
                                vm.clearOptionalKey("finnhub")
                                finnSaved = false
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Muche Dao") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { vm.checkFreeData() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("🔍 Free Data Check Koro") }
                if (freeDataStatus != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        freeDataStatus!!,
                        color = AmberNeutral, fontSize = 12.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        // ---- v1.5: Telegram Signal ----
        val telegramStatus by vm.telegramStatus
            .collectAsStateWithLifecycle()
        var telegramTokenText by remember { mutableStateOf("") }
        var telegramChatText by remember(state.settings.telegramChatId) {
            mutableStateOf(state.settings.telegramChatId)
        }
        var tokenSaved by remember { mutableStateOf(vm.hasTelegramToken()) }
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "✈️ Telegram Signal",
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.settings.telegramEnabled,
                        onCheckedChange = { vm.setTelegramEnabled(it) }
                    )
                }
                Text(
                    "High-sure signal ele tomar Telegram channel/group-e " +
                        "automatic post hobe. Token encrypted save thake, " +
                        "kauke dio na.",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Setup: 1) Telegram-e @BotFather theke bot banao, " +
                        "token nao. 2) Bot-ke tomar channel-e admin koro. " +
                        "3) Channel ID (@channelname ba -100... number) " +
                        "ekhane dao. 4) Test message pathiye dekho.",
                    color = TextSecondary, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = telegramTokenText,
                    onValueChange = { telegramTokenText = it },
                    label = {
                        Text(
                            if (tokenSaved) {
                                "Bot Token (save ache, bodlate notun dao)"
                            } else {
                                "Bot Token"
                            }
                        )
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = telegramChatText,
                    onValueChange = {
                        telegramChatText = it
                        vm.setTelegramChatId(it)
                    },
                    label = { Text("Channel / Chat ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (telegramTokenText.isNotBlank()) {
                                vm.saveTelegramToken(telegramTokenText)
                                telegramTokenText = ""
                                tokenSaved = true
                            }
                            vm.setTelegramChatId(telegramChatText)
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("💾 Save Koro") }
                    OutlinedButton(
                        onClick = { vm.sendTelegramTest() },
                        modifier = Modifier.weight(1f)
                    ) { Text("✈️ Test Message") }
                }
                if (tokenSaved) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            vm.clearTelegramToken()
                            tokenSaved = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Token Muche Dao") }
                }
                if (telegramStatus != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        telegramStatus!!,
                        color = AmberNeutral, fontSize = 12.sp
                    )
                }
                Text(
                    "Token na dile feature off thakbe, signal post hobe na.",
                    color = TextMuted, fontSize = 11.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // ---- v9.4: Flip Log ----
        var flipEntries by remember {
            mutableStateOf(
                com.example.data.FlipLogStore(context).load()
            )
        }
        var flipMessage by remember { mutableStateOf<String?>(null) }
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "🔄 Flip Log (BUY / CENTER / SELL)",
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "Ek chart/server-e candle by candle direction " +
                        "record hoy. Direction atke thakle ek-i " +
                        "direction bar bar dekhabe. Sure% confidence, " +
                        "win guarantee na (cap 65%).",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    com.example.data.FlipLog.verdict(
                        flipEntries.reversed()
                    ),
                    color = AmberNeutral, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                if (flipEntries.isEmpty()) {
                    Text(
                        "Ekhono record nai — chart-e scan korlei " +
                            "ekhane asbe.",
                        color = TextMuted, fontSize = 12.sp
                    )
                } else {
                    flipEntries.take(20).forEach { e ->
                        Text(
                            "${timeFmt.format(Date(e.timestampMs))} " +
                                "${e.pair} ${e.direction} " +
                                "Score ${e.score} Sure ${e.surePct}% " +
                                "[${e.server}]",
                            color = when (e.direction) {
                                "BUY" -> EmeraldBull
                                "SELL" -> CrimsonBear
                                else -> AmberNeutral
                            },
                            fontSize = 12.sp
                        )
                    }
                    if (flipEntries.size > 20) {
                        Text(
                            "... aro ${flipEntries.size - 20} ta " +
                                "record export-e paba.",
                            color = TextMuted, fontSize = 11.sp
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            flipMessage = if (
                                com.example.data.FlipLog
                                    .shareSummary(context)
                            ) {
                                "Flip Log file toiri — save/share koro."
                            } else {
                                "Export holo na."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("📤 Export / Share") }
                    OutlinedButton(
                        onClick = {
                            flipEntries =
                                com.example.data.FlipLogStore(context)
                                    .load()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("🔄 Refresh") }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        com.example.data.FlipLogStore(context).clear()
                        flipEntries = emptyList()
                        flipMessage = "Flip Log muche gelo — " +
                            "notun test shuru korte paro."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("🗑 Log Clear (notun test)") }
                if (flipMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        flipMessage!!, color = AmberNeutral,
                        fontSize = 12.sp
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // ---- v1.5: Backup / Restore ----
        var backupMessage by remember { mutableStateOf<String?>(null) }
        val restoreLauncher =
            androidx.activity.compose.rememberLauncherForActivityResult(
                androidx.activity.result.contract.ActivityResultContracts
                    .GetContent()
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                val json = runCatching {
                    context.contentResolver.openInputStream(uri)
                        ?.bufferedReader()?.readText()
                }.getOrNull()
                backupMessage = if (json.isNullOrBlank()) {
                    "Backup file pora gelo na."
                } else {
                    com.example.data.BackupManager
                        .restoreFromJson(context, json)
                        .fold(
                            onSuccess = { msg ->
                                vm.reloadJournal()
                                msg
                            },
                            onFailure = { e ->
                                "Restore fail: " +
                                    (e.message ?: "vul file")
                            }
                        )
                }
            }
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "💾 Backup / Restore",
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "Settings + journal + admin code list JSON file-e " +
                        "backup nao. Notun phone-e restore korle sob " +
                        "fire asbe. PIN ar Telegram token backup-e jay " +
                        "na (security).",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            backupMessage = if (
                                com.example.data.BackupManager
                                    .shareBackup(context)
                            ) {
                                "Backup file toiri — save/share koro."
                            } else {
                                "Backup toiri holo na."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("💾 Backup Nao") }
                    OutlinedButton(
                        onClick = {
                            restoreLauncher.launch("application/json")
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("♻️ Restore Koro") }
                }
                if (backupMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        backupMessage!!, color = AmberNeutral,
                        fontSize = 12.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

// ---------------- Overlay Studio ----------------

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp)
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 14.sp)
            Text(subtitle, color = TextMuted, fontSize = 11.sp)
        }
        if (granted) {
            Text("Granted", color = EmeraldBull, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        } else {
            Button(onClick = onAction) { Text("Grant") }
        }
    }
}

@Composable
fun OverlayStudioScreen(
    state: QuantUiState,
    vm: QuantViewModel,
    onGrantOverlay: () -> Unit,
    onRequestNotifications: () -> Unit,
    onStartOverlayWithCapture: () -> Unit = {},
    onRequestScreenCapture: () -> Unit = {}
) {
    val settings = state.settings
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        ScreenTitle(
            "Overlay Bot Studio",
            "Quotex-er upore floating scan icon — SCAN chaplei upor/niche bolbe"
        )
        Spacer(Modifier.height(14.dp))

        // ---- Floating Scan Icon ON/OFF ----
        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "🔍 Floating Scan Icon",
                            color = TextPrimary,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold, fontSize = 17.sp
                        )
                        Text(
                            if (state.isOverlayRunning)
                                "ON ache — Quotex khule icon-e SCAN chap dao"
                            else
                                "OFF ache — ON kore Quotex app kholo",
                            color = if (state.isOverlayRunning) EmeraldBull else TextMuted,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = state.isOverlayRunning,
                        onCheckedChange = { on ->
                            if (on) {
                                if (state.permissions.hasOverlayPermission) {
                                    onStartOverlayWithCapture()
                                } else {
                                    onGrantOverlay()
                                }
                            } else {
                                vm.stopOverlayService()
                            }
                        }
                    )
                }
                Spacer(Modifier.height(10.dp))
                // Permission status — ON/OFF clear, boro Allow button
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Uporer App Permission (icon vasbe)",
                            color = TextPrimary, fontSize = 13.sp
                        )
                        Text(
                            if (state.permissions.hasOverlayPermission) "ON ache ✅"
                            else "OFF ache ❌ — Allow na dile icon vasbe na",
                            color = if (state.permissions.hasOverlayPermission)
                                EmeraldBull else AmberNeutral,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    if (!state.permissions.hasOverlayPermission) {
                        Button(onClick = onGrantOverlay) { Text("Allow Dao") }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "📷 Chart Scan Permission (chart porbe)",
                            color = TextPrimary, fontSize = 13.sp
                        )
                        Text(
                            if (state.screenCaptureReady) "ON ache ✅ — SCAN chart porbe"
                            else "OFF ache ❌ — Allow na dile SCAN chart porte parbe na",
                            color = if (state.screenCaptureReady)
                                EmeraldBull else AmberNeutral,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = {
                            if (state.permissions.hasOverlayPermission) {
                                if (!state.isOverlayRunning) vm.startOverlayService()
                                onRequestScreenCapture()
                            } else {
                                onGrantOverlay()
                            }
                        }
                    ) {
                        Text(
                            if (state.screenCaptureReady) "Abar Allow Dao"
                            else "Allow Dao"
                        )
                    }
                }
                Text(
                    "Kichu phone-e (Android 14+) overlay bondho kore abar ON " +
                        "korle chart scan permission abar chaite pare — eta " +
                        "Android-er niyom, tokhon Allow diye dio.",
                    color = TextMuted, fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Kivabe kaj kore:\n" +
                        "1. Uporer switch ON koro (prothombar 'Display over other apps' " +
                        "permission chaile Allow dao)\n" +
                        "2. Quotex app kholo — GURU logo icon ta upore vasbe\n" +
                        "3. NEXT SIGNAL card-er boro SCAN lekha button-e chap dao — " +
                        "samner chart scan kore " +
                        "UPOR ↑ CALL / NICHE ↓ PUT / WAIT bolbe\n" +
                        "4. Bondho korte icon ta niche drag kore ✕ er upore chere dao, " +
                        "ba card-er ✕ chap dao",
                    color = TextSecondary, fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Scan kon pair korbe (Quotex tab-er sathe sync):",
                    color = TextSecondary, fontSize = 13.sp
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuotexAsset.entries.forEach { asset ->
                        FilterChip(
                            selected = settings.quotexAsset == asset,
                            onClick = {
                                vm.setQuotexSelection(
                                    asset, settings.quotexExpiry, settings.quotexIsOtc
                                )
                            },
                            label = { Text(asset.label) }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuotexExpiry.entries.forEach { expiry ->
                        FilterChip(
                            selected = settings.quotexExpiry == expiry,
                            onClick = {
                                vm.setQuotexSelection(
                                    settings.quotexAsset, expiry, settings.quotexIsOtc
                                )
                            },
                            label = { Text("Expiry ${expiry.label}") }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = settings.quotexIsOtc,
                        onClick = {
                            vm.setQuotexSelection(
                                settings.quotexAsset, settings.quotexExpiry, true
                            )
                        },
                        label = { Text("OTC") }
                    )
                    FilterChip(
                        selected = !settings.quotexIsOtc,
                        onClick = {
                            vm.setQuotexSelection(
                                settings.quotexAsset, settings.quotexExpiry, false
                            )
                        },
                        label = { Text("Live Market") }
                    )
                }
                Text(
                    "OTC price Quotex-er nijer price, external data theke alada " +
                        "hote pare — confidence probability, guarantee na.",
                    color = AmberNeutral, fontSize = 11.sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "📷 Pura Chart Scan",
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
                Text(
                    if (state.screenCaptureReady)
                        "Chart scan permission ON ache — SCAN chaple screen-er " +
                            "pura chart (candle rong, trend, pair lekha) pore " +
                            "indicator-er sathe miliye verdict dibe."
                    else
                        "Chart scan permission OFF — SCAN sudhu live market data " +
                            "diye hobe. Pura chart porte chaile permission dao.",
                    color = if (state.screenCaptureReady) EmeraldBull else AmberNeutral,
                    fontSize = 12.sp
                )
                Text(
                    "Privacy: screenshot sudhu SCAN chaplei neya hoy, phone-er " +
                        "vitorei analysis hoy — save hoy na, kothao upload hoy na.",
                    color = TextMuted, fontSize = 11.sp
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Scan Alert Option",
                    color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp
                )
                ToggleSettingRow(
                    "📳 Vibration Alert",
                    "Strong signal ele phone vibrate korbe",
                    settings.vibrationAlert
                ) { vm.setVibrationAlert(it) }
                ToggleSettingRow(
                    "🔊 Bangla Voice Announcement",
                    "Signal ele Banglay bolbe: Ekhon CALL nao, Sure koto percent (default off). Phone-e Bangla voice na thakle English-e bolbe.",
                    settings.voiceAnnouncement
                ) { vm.setVoiceAnnouncement(it) }
                ToggleSettingRow(
                    "🎯 High Sure Mode",
                    "Sudhu khub strong confluence holei CALL/PUT, na hole WAIT",
                    settings.highSureMode
                ) { vm.setHighSureMode(it) }
                if (settings.highSureMode) {
                    ParamSlider(
                        "High Sure Threshold",
                        "${settings.highSureThreshold}%",
                        settings.highSureThreshold.toFloat(), 50f..100f
                    ) { vm.setHighSureThreshold(it.roundToInt()) }
                    Text(
                        "⚠ Eta confidence score-er threshold, win guarantee na. " +
                            "Backtest calibration-e Sure% cap 65% — threshold 66%+ dile signal asbe na. " +
                            "Asol win-rate Journal-er nijer result theke dekhba. " +
                            "Threshold beshi hole WAIT beshi asbe, signal kom asbe.",
                        color = AmberNeutral, fontSize = 11.sp
                    )
                }
                // v9.2 robot sorano: auto scan sobsomoy ON,
                // toggle nai — bondho kore confusion hobe na.
                Text(
                    "🔄 Auto-Scan: sobsomoy ON (robot sorano)",
                    color = TextPrimary, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Candle close-er 5 second age nije nije scan " +
                        "kore compact card-e BUY/SELL/CENTER bolbe, " +
                        "signal lock + journal auto hobe. Session " +
                        "lock holeo auto scan cholbe (lock sudhu " +
                        "note). Floating service na cholle " +
                        "Quotex-er upore card/auto scan hobe na, " +
                        "app-e scan hobe. Buy/Sell nije chap dite " +
                        "hobe, auto trade hobe na. Battery/data " +
                        "ektu beshi lagte pare.",
                    color = TextMuted, fontSize = 11.sp
                )
                ToggleSettingRow(
                    "🌙 Dark Theme",
                    "On thakle ager dark design, off korle light theme",
                    settings.darkTheme
                ) { vm.setDarkTheme(it) }
                ToggleSettingRow(
                    "📷 Auto Screenshot Journal",
                    "ON thakle floating scan-e CALL/PUT signal ele " +
                        "chart screenshot + pair/time/Sure% nijei " +
                        "journal-e save hobe — pore Win/Loss mark " +
                        "korba (default off). WAIT save hoy na, ek-i " +
                        "signal 5 minute-e duplicate-o hoy na. " +
                        "Screenshot sudhu tomar phone-e thake, " +
                        "upload hoy na.",
                    settings.autoScreenshotJournal
                ) { vm.setAutoScreenshotJournal(it) }
            }
        }
        Spacer(Modifier.height(12.dp))

        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "Android Permissions", color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                PermissionStatusRow(
                    title = "Overlay Access",
                    subtitle = "Display floating bubble over other apps",
                    granted = state.permissions.hasOverlayPermission,
                    onAction = onGrantOverlay
                )
                PermissionStatusRow(
                    title = "Notifications",
                    subtitle = "Foreground service persistent notification controls",
                    granted = state.permissions.hasNotificationPermission,
                    onAction = onRequestNotifications
                )
                if (!state.permissions.hasOverlayPermission) {
                    Text(
                        "Open Android Settings → Apps → Special app access → " +
                            "Display over other apps.",
                        color = AmberNeutral, fontSize = 11.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        QuantCard(Modifier.fillMaxWidth()) {
            Column {
                Text(
                    "Floating Overlay HUD", color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 16.sp
                )
                Text(
                    "Pin live signals & RSI bubble above any trading app.",
                    color = TextMuted, fontSize = 12.sp
                )
                Spacer(Modifier.height(10.dp))
                Text("Collapsed Style", color = TextSecondary, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OverlayDisplayMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.displayMode == mode,
                            onClick = { vm.setDisplayMode(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
                ParamSlider(
                    "Bubble Opacity", "${(settings.bubbleOpacity * 100).roundToInt()}%",
                    settings.bubbleOpacity, 0.35f..1f
                ) { vm.setBubbleOpacity(it) }
                ParamSlider(
                    "Icon Size (chhoto-boro)",
                    "${(36 * settings.bubbleScale).roundToInt()} dp",
                    settings.bubbleScale, 0.7f..2.2f
                ) { vm.setBubbleScale(it) }
                Text(
                    "Default icon iPhone app icon-er moto chhoto (58dp). " +
                        "Slider diye 44dp theke 96dp porjonto chhoto-boro kora jay, " +
                        "sathe sathe apply hobe ar save thakbe.",
                    color = TextMuted, fontSize = 11.sp
                )

                Text(
                    "Overlay Behavior", color = TextPrimary,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
                ToggleSettingRow(
                    "Auto-Snap to Screen Edge",
                    "Animate bubble to nearest edge after dragging",
                    settings.autoSnapToEdge
                ) { vm.setAutoSnap(it) }
                ToggleSettingRow(
                    "Show 24h % on Live Pill",
                    "Display colored momentum percentage next to price",
                    settings.showDeltaOnPill
                ) { vm.setShowDeltaOnPill(it) }
                ToggleSettingRow(
                    "Signal Alerts",
                    "Record automated alert events whenever trend flips",
                    settings.signalAlertsEnabled
                ) { vm.setSignalAlerts(it) }
                ToggleSettingRow(
                    "Show EMA Overlay",
                    "Chart ar bubble sparkline-e EMA line",
                    settings.showEmaOverlay
                ) { vm.toggleEmaOverlay(it) }
                ToggleSettingRow(
                    "Show Bollinger Overlay",
                    "Terminal chart-e BB(20) band",
                    settings.showBollingerOverlay
                ) { vm.toggleBollingerOverlay(it) }

                Spacer(Modifier.height(10.dp))
                if (state.isOverlayRunning) {
                    Button(
                        onClick = { vm.stopOverlayService() },
                        Modifier.fillMaxWidth()
                    ) { Text("Stop Floating Bot") }
                    Text(
                        "Overlay ON · Nijer app-e hide thakbe, Quotex-e gele dekhabe · " +
                            "${settings.selectedPair.label} · Tap bubble to expand.",
                        color = EmeraldBull, fontSize = 12.sp
                    )
                } else {
                    Button(
                        onClick = {
                            if (state.permissions.hasOverlayPermission) {
                                onStartOverlayWithCapture()
                            } else {
                                onGrantOverlay()
                            }
                        },
                        Modifier.fillMaxWidth()
                    ) { Text("Start Floating Bot") }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { vm.setInAppPreviewVisible(!state.inAppPreviewVisible) },
                    Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (state.inAppPreviewVisible) "Hide In-App Bubble Preview"
                        else "Preview Floating Bubble In-App"
                    )
                }
            }
        }

        if (state.inAppPreviewVisible) {
            Spacer(Modifier.height(16.dp))
            Text(
                "In-App Preview (drag kore dekho)", color = TextMuted, fontSize = 12.sp
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .padding(top = 8.dp)
            ) {
                FloatingOverlayPreviewWidget(
                    settings = settings,
                    snapshot = state.selectedSnapshot,
                    mode = settings.displayMode,
                    draggable = true,
                    onToggleExpand = {},
                    onCyclePair = { vm.cyclePair(it) },
                    onRefresh = { vm.refreshNow() },
                    onDismiss = { vm.setInAppPreviewVisible(false) }
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}
