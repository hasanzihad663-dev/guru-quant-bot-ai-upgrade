package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AccessCode
import com.example.data.AccessCodeResult
import com.example.data.AccessManager
import com.example.data.PinManager
import com.example.data.PlanPolicy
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
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val PIN_LENGTH = 5

private enum class LockMode {
    UNLOCK,          // custom PIN ba legacy default PIN
    SETUP_CHOICE,    // fresh install: owner PIN / access code
    ENTER_CODE,      // onno mobile: owner-er deya access code
    SET_PIN,         // nijer notun PIN set (2 bar)
    LEGACY_SET_PIN   // legacy user: default PIN-er pore nijer PIN (skip kora jay)
}

@Composable
fun PinLockScreen(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val pinManager = remember { PinManager(context) }
    val accessManager = remember { AccessManager(context) }
    val isLegacy = remember { AccessManager.isLegacyInstall(context) }
    var mode by remember {
        mutableStateOf(
            when {
                pinManager.isCustomPinSet() -> LockMode.UNLOCK
                accessManager.isActivated() -> LockMode.SET_PIN
                isLegacy -> LockMode.UNLOCK
                else -> LockMode.SETUP_CHOICE
            }
        )
    }
    var entered by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var confirming by remember { mutableStateOf(false) }
    var codeInput by remember { mutableStateOf("") }
    var setPinAsAdmin by remember { mutableStateOf(false) }
    var freeSetup by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var lockoutSec by remember { mutableIntStateOf(0) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // v10.1: free user PIN chara soja app-e dhuke
    val freeNoPin = remember {
        !PlanPolicy.needsPin(
            isAdmin = accessManager.isAdminDevice(context),
            activated = accessManager.isActivated(),
            freeChosen = accessManager.isFreeUser(context)
        )
    }
    LaunchedEffect(Unit) {
        if (freeNoPin) {
            onUnlocked()
            return@LaunchedEffect
        }
        while (true) {
            lockoutSec = (pinManager.lockoutRemainingMs() / 1000).toInt()
            delay(500)
        }
    }

    fun shakeError(message: String) {
        error = message
        entered = ""
        scope.launch {
            repeat(3) {
                shake.animateTo(14f, tween(45))
                shake.animateTo(-14f, tween(45))
            }
            shake.animateTo(0f, tween(45))
        }
    }

    fun finishSetPin(pin: String) {
        pinManager.changePin(pin)
        // v10.0 free setup-e activated na — daily 6 scan limit thakbe
        if (!freeSetup) accessManager.markActivated()
        // Owner setup / legacy owner = Admin Zihad; code diye dhukle user
        if (setPinAsAdmin || mode == LockMode.LEGACY_SET_PIN) {
            accessManager.markAdmin()
        } else {
            accessManager.markUser()
        }
        freeSetup = false
        accessManager.markLegacyPromptDone()
        entered = ""
        firstPin = ""
        confirming = false
        onUnlocked()
    }

    fun onPinComplete(pin: String) {
        when (mode) {
            LockMode.UNLOCK -> {
                if (pinManager.verify(pin)) {
                    pinManager.resetAttempts()
                    entered = ""
                    // Legacy user default PIN-e thakle ekbar nijer
                    // PIN set korte bola hoy (skip kora jay, PIN vange na)
                    if (!pinManager.isCustomPinSet() &&
                        !accessManager.legacyPromptDone()
                    ) {
                        mode = LockMode.LEGACY_SET_PIN
                    } else {
                        onUnlocked()
                    }
                } else {
                    val lockUntil = pinManager.recordFailedAttempt()
                    shakeError(
                        if (lockUntil > 0) "Onekbar vul PIN! 60 second opekkha koro."
                        else "Vul PIN, abar try koro."
                    )
                }
            }
            LockMode.SET_PIN, LockMode.LEGACY_SET_PIN -> {
                if (!confirming) {
                    firstPin = pin
                    confirming = true
                    entered = ""
                    error = null
                } else if (pin == firstPin) {
                    finishSetPin(pin)
                } else {
                    confirming = false
                    firstPin = ""
                    shakeError("Duto PIN mile nai. Abar prothom theke dao.")
                }
            }
            else -> entered = ""
        }
    }

    fun onDigit(digit: String) {
        if (lockoutSec > 0 || entered.length >= PIN_LENGTH) return
        error = null
        entered += digit
        if (entered.length == PIN_LENGTH) onPinComplete(entered)
    }

    val title = when (mode) {
        LockMode.UNLOCK -> "App khulte PIN dao"
        LockMode.SETUP_CHOICE -> "Prothom bar setup"
        LockMode.ENTER_CODE -> "Access code dao"
        LockMode.SET_PIN ->
            if (confirming) "Notun PIN abar dao" else "Nijer PIN set koro (5 digit)"
        LockMode.LEGACY_SET_PIN ->
            if (confirming) "Notun PIN abar dao"
            else "Nijer alada PIN set koro (5 digit)"
    }
    val subtitle = when (mode) {
        LockMode.UNLOCK -> "Tomar PIN sudhu ei phone-ei kaj korbe"
        LockMode.SETUP_CHOICE ->
            "Tumi owner hole nijer PIN set koro. Code thakle code " +
                "bosao (unlimited scan), na thakle free-te daily " +
                "6ta scan korte parba, PIN lagbe na. " + PlanPolicy.PLAN_TEXT
        LockMode.ENTER_CODE ->
            "Owner tar app theke je code baniye diyeche seta bosao. " +
                "Code thik hole tumi nijer alada PIN set korte parba."
        LockMode.SET_PIN, LockMode.LEGACY_SET_PIN ->
            "Ei PIN sudhu ei phone-er jonno. Mone rekho — vulle " +
                "app khola jabe na."
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_guru_quant_emblem),
            contentDescription = "GURU Quant Bot",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .border(2.dp, CyanVector.copy(alpha = 0.6f), CircleShape)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            "GURU Quant Bot",
            color = TextPrimary, fontSize = 24.sp,
            fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold
        )
        Text(title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Text(
            subtitle, color = TextMuted, fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))

        when (mode) {
            LockMode.SETUP_CHOICE -> {
                Button(
                    onClick = {
                        setPinAsAdmin = true
                        mode = LockMode.SET_PIN; error = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        "👑 Ami Admin Zihad — Nijer PIN Set Kori",
                        fontSize = 15.sp, fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { mode = LockMode.ENTER_CODE; error = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        "🔑 Amar Kache Access Code Ache",
                        fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        color = CyanVector
                    )
                }
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        // v10.1: free free — PIN charai soja dhuke
                        accessManager.markFreeNoPin()
                        accessManager.markUser()
                        accessManager.markLegacyPromptDone()
                        onUnlocked()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        "🆓 Free Use Kori — Daily 6 Scan",
                        fontSize = 15.sp, fontWeight = FontWeight.Bold,
                        color = EmeraldBull
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Onno mobile-e app dile owner tar app-er Engine tab " +
                        "theke code baniye dite parbe.",
                    color = TextMuted, fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            }
            LockMode.ENTER_CODE -> {
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = {
                        codeInput = it.uppercase().take(60)
                        error = null
                    },
                    label = { Text("Access Code (GURU-XXXXXX-…)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, color = CrimsonBear, fontSize = 13.sp)
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        val lockMs = accessManager.codeLockoutRemainingMs()
                        if (lockMs > 0) {
                            error = "Onekbar vul code! " +
                                "${(lockMs / 1000) + 1} second por try koro."
                        } else when (val result = AccessCode.verify(codeInput)) {
                            is AccessCodeResult.Valid -> {
                                if (accessManager.isCodeAlreadyUsed(codeInput)) {
                                    error = "Ei code ei phone-e agei use " +
                                        "hoye geche. Owner-er kach theke " +
                                        "notun code nao."
                                } else {
                                    // Code plain save hoy na, sudhu hash
                                    accessManager.markCodeUsed(codeInput)
                                    accessManager.resetCodeAttempts()
                                    accessManager.markActivated()
                                    // v10.0: code-er meyad-i plan-er meyad
                                    accessManager.setPlan(
                                        result.expiryEpochDay,
                                        if (result.expiryEpochDay == 0L) {
                                            "Lifetime plan"
                                        } else {
                                            "Code plan"
                                        }
                                    )
                                    setPinAsAdmin = false
                                    codeInput = ""
                                    error = null
                                    mode = LockMode.SET_PIN
                                }
                            }
                            is AccessCodeResult.Expired -> {
                                accessManager.recordFailedCodeAttempt()
                                error = "Code-er meyad sesh hoye geche. " +
                                    "Owner-er kach theke notun code nao."
                            }
                            AccessCodeResult.Invalid -> {
                                val lockUntil =
                                    accessManager.recordFailedCodeAttempt()
                                error = if (lockUntil > 0) {
                                    "Onekbar vul code! 5 minute opekkha koro."
                                } else {
                                    "Code vul. Thikmoto likhe abar try koro."
                                }
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        "Code Check Kore App Kholo",
                        fontSize = 15.sp, fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = { mode = LockMode.SETUP_CHOICE; error = null }) {
                    Text("Pichone Jao", color = TextSecondary)
                }
            }
            else -> {
                Row(
                    modifier = Modifier.offset {
                        IntOffset(shake.value.roundToInt(), 0)
                    },
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    repeat(PIN_LENGTH) { i ->
                        Box(
                            Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i < entered.length) EmeraldBull
                                    else CardElevated
                                )
                                .border(
                                    1.dp,
                                    if (error != null) CrimsonBear else BorderSubtle,
                                    CircleShape
                                )
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = when {
                        lockoutSec > 0 ->
                            "Lock hoye geche — $lockoutSec second por try koro"
                        error != null -> error!!
                        confirming -> "Confirm korte eki PIN abar dao"
                        else -> " "
                    },
                    color = if (confirming && error == null) CyanVector else CrimsonBear,
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(16.dp))

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("", "0", "⌫")
                )
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        row.forEach { key ->
                            if (key.isEmpty()) {
                                Box(Modifier.size(68.dp))
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(CardElevated)
                                        .border(1.dp, BorderSubtle, CircleShape)
                                        .clickable {
                                            if (key == "⌫") {
                                                if (entered.isNotEmpty()) {
                                                    entered = entered.dropLast(1)
                                                }
                                            } else {
                                                onDigit(key)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        key,
                                        color = TextPrimary, fontSize = 25.sp,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (mode == LockMode.LEGACY_SET_PIN) {
                    TextButton(
                        onClick = {
                            accessManager.markLegacyPromptDone()
                            onUnlocked()
                        }
                    ) {
                        Text(
                            "Pore Set Korbo — Ekhon App Kholo",
                            color = TextSecondary
                        )
                    }
                }
                if (mode == LockMode.SET_PIN && !accessManager.isActivated()) {
                    TextButton(
                        onClick = {
                            entered = ""; firstPin = ""; confirming = false
                            mode = LockMode.SETUP_CHOICE
                        }
                    ) { Text("Pichone Jao", color = TextSecondary) }
                }
            }
        }
    }
}
