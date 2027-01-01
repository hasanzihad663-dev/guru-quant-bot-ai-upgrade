package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.FloatingOverlayPreviewWidget
import com.example.ui.components.LivePulseDot
import com.example.ui.screens.AnalyzeScreen
import com.example.ui.screens.QuotexScreen
import com.example.ui.screens.EngineScreen
import com.example.ui.screens.OverlayStudioScreen
import com.example.ui.screens.SignalsScreen
import com.example.ui.screens.TerminalScreen
import com.example.ui.screens.TradingViewScreen
import com.example.ui.theme.CyanVector
import com.example.ui.theme.EmeraldBull
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.TerminalSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidBlack
import kotlinx.coroutines.launch

@Composable
fun GuruQuantApp(vm: QuantViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    var activeTab by remember { mutableStateOf(QuantTab.QUOTEX) }
    var unlocked by remember { mutableStateOf(false) }
    var backgroundedAt by remember { mutableStateOf(0L) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        vm.refreshPermissions()
        // 60 second-er beshi background-e thakle abar PIN chaibe
        if (backgroundedAt > 0 &&
            System.currentTimeMillis() - backgroundedAt > 60_000
        ) {
            unlocked = false
        }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        backgroundedAt = System.currentTimeMillis()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.refreshPermissions()
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Notification alerts enabled."
                else "Notifications denied. Service still runs while granted overlay access."
            )
        }
    }

    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        vm.refreshPermissions()
    }

    fun launchOverlay() {
        if (state.permissions.hasOverlayPermission) {
            vm.startOverlayService()
            scope.launch {
                snackbarHostState.showSnackbar("GURU Quant floating bubble launched.")
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "Grant 'Display over other apps' permission to float over apps."
                )
            }
            overlaySettingsLauncher.launch(vm.overlayPermissionIntent())
        }
    }

    val screenCaptureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == android.app.Activity.RESULT_OK && data != null) {
            com.example.service.FloatingBotService.grantScreenCapture(
                context, result.resultCode, data
            )
            scope.launch {
                snackbarHostState.showSnackbar(
                    "Chart scan permission paoa geche. Quotex khule SCAN chap dao."
                )
            }
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "Chart scan permission deya hoyni — scan sudhu live data diye hobe."
                )
            }
        }
    }

    fun requestScreenCapture() {
        val manager = context.getSystemService(
            android.media.projection.MediaProjectionManager::class.java
        )
        screenCaptureLauncher.launch(manager.createScreenCaptureIntent())
    }

    /** Overlay ON + chart scan permission ekshathe. */
    fun startOverlayWithCapture() {
        if (!state.permissions.hasOverlayPermission) {
            launchOverlay()
            return
        }
        vm.startOverlayService()
        if (!state.screenCaptureReady) {
            requestScreenCapture()
        }
    }

    fun requestNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            vm.refreshPermissions()
        }
    }

    val sharedUri by com.example.MainActivity.sharedScreenshotUri
        .collectAsStateWithLifecycle()
    LaunchedEffect(sharedUri) {
        if (sharedUri != null) {
            vm.setScreenshotUri(sharedUri)
            activeTab = QuantTab.ANALYZE
        }
    }

    LaunchedEffect(state.isOverlayRunning) {
        // Overlay state bodlale permission-o refresh rakho
        vm.refreshPermissions()
    }

    // Floating SCAN theke permission na thakle service app khule dey —
    // tokhon Overlay tab-e giye boro Allow button shoho guide dekhai.
    var showPermissionGuide by remember { mutableStateOf(false) }
    val permissionRequest by com.example.data.BotStateHolder
        .overlayPermissionRequest.collectAsStateWithLifecycle()
    LaunchedEffect(permissionRequest) {
        if (permissionRequest > 0L) {
            activeTab = QuantTab.OVERLAY
            vm.refreshPermissions()
            showPermissionGuide = true
        }
    }
    if (showPermissionGuide) {
        AlertDialog(
            onDismissRequest = {
                showPermissionGuide = false
                com.example.data.BotStateHolder.consumeOverlayPermissionGuide()
            },
            title = { Text("📷 Chart Scan Permission Lagbe") },
            text = {
                Text(
                    "📸 camera ba SCAN chap dile bot samner chart (Quotex) dekhe upor naki " +
                        "niche bolbe. Eitar jonno screen scan permission lagbe.\n\n" +
                        "1. Nicher boro Allow button-e chap dao\n" +
                        "2. Phone je dialog dekhabe, sekhane \"Start now\" / Allow dao\n" +
                        "3. Quotex khule floating icon-er SCAN ba 📸 camera button-e chap dao\n\n" +
                        "Privacy: SCAN/camera chaple, ar Auto Scan ON thakle candle " +
                        "close-er age chart pora hoy — phone-er vitorei analysis, " +
                        "upload hoy na. Screenshot Journal ON korle chhoto " +
                        "chhobi phone-ei save hobe.\n" +
                        "Kichu phone-e protibar overlay ON korle permission " +
                        "abar chaite pare (Android-er niyom)."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPermissionGuide = false
                        com.example.data.BotStateHolder
                            .consumeOverlayPermissionGuide()
                        if (!state.permissions.hasOverlayPermission) {
                            launchOverlay()
                        } else {
                            vm.startOverlayService()
                            requestScreenCapture()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text(
                        "✅ Allow Dao — Chart Scan ON Koro",
                        fontSize = 16.sp, fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPermissionGuide = false
                        com.example.data.BotStateHolder
                            .consumeOverlayPermissionGuide()
                        com.example.data.BotStateHolder
                            .setLiveOnlyScanAllowed(true)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Thik ache — SCAN sudhu live data diye hobe, " +
                                    "chart pora hobe na. Quotex khule SCAN chap dao."
                            )
                        }
                    }
                ) { Text("Permission Chara Live Scan") }
            }
        )
    }


    if (!unlocked) {
        PinLockScreen(onUnlocked = { unlocked = true })
        return
    }

    Scaffold(
        containerColor = VoidBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(TerminalSurface)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_guru_quant_emblem),
                    contentDescription = "GURU Quant Bot emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "GURU Quant Bot · v10.1",
                        color = TextPrimary,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${state.settings.selectedPair.label} · " +
                            "${state.settings.timeframe.label} · " +
                            (state.selectedSnapshot?.dataSource ?: "Syncing live feed…"),
                        color = TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                LivePulseDot(state.connectionStatus)
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = TerminalSurface,
                modifier = Modifier.navigationBarsPadding()
            ) {
                QuantTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (activeTab == tab) {
                                    tab.selectedIcon
                                } else {
                                    tab.unselectedIcon
                                },
                                contentDescription = tab.label,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = {
                            Text(
                                tab.shortLabel,
                                fontSize = 9.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        alwaysShowLabel = true,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldBull,
                            selectedTextColor = EmeraldBull,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted,
                            indicatorColor = CyanVector.copy(alpha = 0.18f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                QuantTab.QUOTEX -> QuotexScreen(state, vm)
                QuantTab.TERMINAL -> TerminalScreen(state, vm)
                QuantTab.ANALYZE -> AnalyzeScreen(state, vm)
                QuantTab.SIGNALS -> SignalsScreen(state, vm) { pair ->
                    vm.selectPair(pair)
                    activeTab = QuantTab.TERMINAL
                }
                QuantTab.ENGINE -> EngineScreen(state, vm)
                QuantTab.TRADINGVIEW -> TradingViewScreen(state, vm)
                QuantTab.OVERLAY -> OverlayStudioScreen(
                    state = state,
                    vm = vm,
                    onGrantOverlay = { launchOverlay() },
                    onStartOverlayWithCapture = { startOverlayWithCapture() },
                    onRequestScreenCapture = { requestScreenCapture() },
                    onRequestNotifications = { requestNotifications() }
                )
            }

            // In-app floating preview, jekono tab-er upor drag kora jay
            if (state.inAppPreviewVisible && activeTab != QuantTab.OVERLAY) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    FloatingOverlayPreviewWidget(
                        settings = state.settings,
                        snapshot = state.selectedSnapshot,
                        mode = state.settings.displayMode,
                        draggable = true,
                        onToggleExpand = {},
                        onCyclePair = { vm.cyclePair(it) },
                        onRefresh = { vm.refreshNow() },
                        onDismiss = { vm.setInAppPreviewVisible(false) }
                    )
                }
            }
        }
    }
}
