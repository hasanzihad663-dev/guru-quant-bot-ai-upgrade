package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.AndroidViewModel
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.example.data.AdvancedAnalysis
import com.example.data.AnalysisEngine
import com.example.data.BotStateHolder
import com.example.data.ExchangeServer
import com.example.data.LiveStatus
import com.example.data.JournalEntry
import com.example.data.JournalStore
import com.example.data.MarketDataRepository
import com.example.data.QuotexAnalysis
import com.example.data.QuotexAnalyzer
import com.example.data.QuotexAsset
import com.example.data.QuotexExpiry
import com.example.data.QuotexSignal
import com.example.data.YahooDataSource
import com.example.data.ServerStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import com.example.data.ConnectionStatus
import com.example.data.FeedDiagnostics
import com.example.data.OverlayDisplayMode
import com.example.data.OverlaySettings
import com.example.data.QuantConfig
import com.example.data.QuantSnapshot
import com.example.data.SignalAlertEvent
import com.example.data.Timeframe
import com.example.data.TradingPair
import com.example.service.FloatingBotService
import com.example.util.PermissionHelper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class QuantTab(
    val label: String,
    val shortLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    QUOTEX("Quotex", "Quotex", Icons.Filled.Star, Icons.Outlined.Star),
    TERMINAL("Terminal", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    ANALYZE("Analyze", "Scan", Icons.Filled.Refresh, Icons.Outlined.Refresh),
    SIGNALS("Signals", "Signal", Icons.Filled.Notifications, Icons.Outlined.Notifications),
    ENGINE("Engine", "Engine", Icons.Filled.Settings, Icons.Outlined.Settings),
    OVERLAY("Overlay", "Float", Icons.Filled.Notifications, Icons.Outlined.Notifications),
    TRADINGVIEW("TV Chart", "TV", Icons.Filled.PlayArrow, Icons.Outlined.PlayArrow)
}

data class PermissionState(
    val hasOverlayPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false
)

data class QuantUiState(
    val settings: OverlaySettings = OverlaySettings(),
    val snapshots: Map<TradingPair, QuantSnapshot> = emptyMap(),
    val connectionStatus: ConnectionStatus = ConnectionStatus.CONNECTING,
    val diagnostics: FeedDiagnostics = FeedDiagnostics(),
    val alerts: List<SignalAlertEvent> = emptyList(),
    val isRefreshing: Boolean = false,
    val isOverlayRunning: Boolean = false,
    val inAppPreviewVisible: Boolean = false,
    val permissions: PermissionState = PermissionState(),
    val serverStatuses: List<ServerStatus> = emptyList(),
    val liveStatus: LiveStatus = LiveStatus.OFFLINE,
    val livePrices: Map<TradingPair, Double> = emptyMap(),
    val screenCaptureReady: Boolean = false
) {
    val selectedSnapshot: QuantSnapshot? get() = snapshots[settings.selectedPair]
}

class QuantViewModel(application: Application) : AndroidViewModel(application) {
    private val _permissions = MutableStateFlow(readPermissions())

    init {
        BotStateHolder.ensureInitialized(application)
    }

    private fun readPermissions(): PermissionState {
        val ctx = getApplication<Application>()
        return PermissionState(
            hasOverlayPermission = PermissionHelper.canDrawOverlays(ctx),
            hasNotificationPermission = PermissionHelper.hasNotificationPermission(ctx)
        )
    }

    fun refreshPermissions() {
        _permissions.value = readPermissions()
    }

    val uiState: StateFlow<QuantUiState> = combine(
        BotStateHolder.settings,
        BotStateHolder.snapshots,
        BotStateHolder.connectionStatus,
        BotStateHolder.diagnostics,
        BotStateHolder.alerts,
        BotStateHolder.isRefreshing,
        BotStateHolder.isOverlayRunning,
        BotStateHolder.inAppPreviewVisible,
        _permissions,
        BotStateHolder.serverStatuses,
        BotStateHolder.liveStatus,
        BotStateHolder.livePrices,
        BotStateHolder.screenCaptureReady
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        QuantUiState(
            settings = values[0] as OverlaySettings,
            snapshots = values[1] as Map<TradingPair, QuantSnapshot>,
            connectionStatus = values[2] as ConnectionStatus,
            diagnostics = values[3] as FeedDiagnostics,
            alerts = values[4] as List<SignalAlertEvent>,
            isRefreshing = values[5] as Boolean,
            isOverlayRunning = values[6] as Boolean,
            inAppPreviewVisible = values[7] as Boolean,
            permissions = values[8] as PermissionState,
            serverStatuses = values[9] as List<ServerStatus>,
            liveStatus = values[10] as LiveStatus,
            livePrices = values[11] as Map<TradingPair, Double>,
            screenCaptureReady = values[12] as Boolean
        )
    }.stateIn(viewModelScope, SharingStarted.Eagerly, QuantUiState())

    private val repository = MarketDataRepository()

    private val _analysis = MutableStateFlow<AdvancedAnalysis?>(null)
    val analysis: StateFlow<AdvancedAnalysis?> = _analysis

    private val _isAnalyzing = MutableStateFlow(false)
    val isAnalyzing: StateFlow<Boolean> = _isAnalyzing

    private val _analysisError = MutableStateFlow<String?>(null)
    val analysisError: StateFlow<String?> = _analysisError

    private val _screenshotUri = MutableStateFlow<Uri?>(null)
    val screenshotUri: StateFlow<Uri?> = _screenshotUri

    fun setScreenshotUri(uri: Uri?) {
        _screenshotUri.value = uri
    }

    fun setServer(server: ExchangeServer) =
        BotStateHolder.updateSettings { it.copy(selectedServer = server) }

    fun pingServers() = BotStateHolder.pingServers()

    /** One-tap analysis: main timeframe + 15m/1h/4h confluence. */
    fun analyze(pair: TradingPair, timeframe: Timeframe) {
        val settings = BotStateHolder.settings.value
        _isAnalyzing.value = true
        _analysisError.value = null
        viewModelScope.launch {
            try {
                val (candles, serverUsed) = repository.fetchCandlesWithFallback(
                    settings.selectedServer, pair, timeframe
                )
                val mtfTimeframes = listOf(Timeframe.M15, Timeframe.H1, Timeframe.H4)
                    .filter { it != timeframe }
                val mtf = mtfTimeframes.mapNotNull { tf ->
                    runCatching {
                        tf to repository.fetchCandlesWithFallback(
                            settings.selectedServer, pair, tf
                        ).first
                    }.getOrNull()
                }.toMap()
                _analysis.value = AnalysisEngine.analyze(
                    pair = pair,
                    timeframe = timeframe,
                    serverLabel = serverUsed.label,
                    candles = candles,
                    config = settings.quantConfig,
                    mtfCandles = mtf,
                    highSureMode = settings.highSureMode,
                    highSureThreshold = settings.highSureThreshold
                )
            } catch (e: Exception) {
                _analysisError.value =
                    e.message ?: "Analysis kora gelo na. Internet check koro."
            } finally {
                _isAnalyzing.value = false
            }
        }
    }

    // ---- Quotex mode ----
    private val yahoo = YahooDataSource(
        twelveDataKey = {
            com.example.data.SecureKeyStore(getApplication<Application>())
                .loadSecret(com.example.data.SecureKeyStore.TWELVEDATA_KEY)
        },
        alphaVantageKey = {
            com.example.data.SecureKeyStore(getApplication<Application>())
                .loadSecret(
                    com.example.data.SecureKeyStore.ALPHAVANTAGE_KEY)
        })
    private val journalStore = JournalStore(application)

    val quotexAnalysis: StateFlow<QuotexAnalysis?> = BotStateHolder.quotexAnalysis

    private val _isQuotexAnalyzing = MutableStateFlow(false)
    val isQuotexAnalyzing: StateFlow<Boolean> = _isQuotexAnalyzing

    private val _quotexError = MutableStateFlow<String?>(null)
    val quotexError: StateFlow<String?> = _quotexError

    private val _journal = MutableStateFlow(journalStore.load())
    val journal: StateFlow<List<JournalEntry>> = _journal

    fun setQuotexSelection(asset: QuotexAsset, expiry: QuotexExpiry, isOtc: Boolean) =
        BotStateHolder.setQuotexSelection(asset, expiry, isOtc)

    fun analyzeQuotex(asset: QuotexAsset, expiry: QuotexExpiry, isOtc: Boolean) {
        // v10.0: app-er bhitore scan-o eki niyom — code/admin
        // unlimited, na hole daily 6ta free (floating shoho mot)
        val access = com.example.data.AccessManager(
            getApplication<Application>()
        )
        if (!access.hasUnlimitedScan(getApplication<Application>()) &&
            !access.tryConsumeFreeScan()
        ) {
            _quotexError.value = "Aajker 6ta free scan sesh. " +
                "Admin Zihad-er kach theke code nao: 7 din 200 taka / " +
                "30 din 600 taka / Lifetime 1000 taka. " +
                "Engine tab-e code bosale unlimited scan hobe."
            return
        }
        BotStateHolder.setQuotexSelection(asset, expiry, isOtc)
        _isQuotexAnalyzing.value = true
        _quotexError.value = null
        viewModelScope.launch {
            try {
                BotStateHolder.analyzeQuotexNow(asset, expiry, isOtc)
                // v8.7: app-er bhitore scan-eo CALL/PUT signal
                // journal-e PENDING auto add (floating scan-er motoi)
                BotStateHolder.quotexAnalysis.value?.let { a ->
                    autoAddPendingJournal(a)
                }
            } catch (e: Exception) {
                _quotexError.value = e.message ?: "Data paoa gelo na"
            } finally {
                _isQuotexAnalyzing.value = false
            }
        }
    }

    private val _quotexScan = MutableStateFlow<List<QuotexAnalysis>>(emptyList())
    val quotexScan: StateFlow<List<QuotexAnalysis>> = _quotexScan

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning

    /** Pair scanner: category-r shob asset scan kore strong signal rank. */
    fun scanQuotex(category: com.example.data.QuotexCategory, expiry: QuotexExpiry, isOtc: Boolean) {
        // v10.0: pair scanner onek pair ekbare scan kore, tai
        // free plan-e na — code thakle unlimited
        val access = com.example.data.AccessManager(
            getApplication<Application>()
        )
        if (!access.hasUnlimitedScan(getApplication<Application>())) {
            _quotexError.value = "Pair Scanner code plan-e paba " +
                "(7 din 200 / 30 din 600 / Lifetime 1000 taka). " +
                "Free-te daily 6ta scan korte parba."
            return
        }
        val settings = BotStateHolder.settings.value
        _isScanning.value = true
        viewModelScope.launch {
            val results = mutableListOf<QuotexAnalysis>()
            for (asset in QuotexAsset.entries.filter { it.category == category }) {
                runCatching {
                    val tf = expiry.candleTf
                    val (candles, source) = if (asset.cryptoPair != null) {
                        val (c, server) = repository.fetchCandlesWithFallback(
                            settings.selectedServer, asset.cryptoPair, tf
                        )
                        c to server.label
                    } else {
                        // v8.6: asol source naam (TwelveData/
                        // biquote.io/Yahoo), sobsomoy Yahoo na
                        yahoo.fetchCandlesWithSource(
                            asset.yahooSymbol!!, tf
                        )
                    }
                    results.add(
                        QuotexAnalyzer.analyze(
                            asset, expiry, isOtc, candles,
                            settings.quantConfig, source,
                            highSureMode = settings.highSureMode,
                            highSureThreshold = settings.highSureThreshold,
                            strongSignalMode = settings.strongSignalMode,
                            lossCooldownEnabled = settings.lossCooldownEnabled,
                            dailyTargetLockEnabled = settings.dailyTargetLockEnabled,
                            dailyTargetAmount = settings.dailyTargetAmount,
                            patterns = settings.candlestickPatterns,
                            divergence = settings.rsiDivergence,
                            squeeze = settings.bollingerSqueezeAlert,
                            payoutPct = settings.payoutPct,
                            minPayoutPct = settings.minPayoutPct,
            payoutFilterEnabled = settings.payoutFilterEnabled,
                            journalEntries = journalStore.load(),
                            streakGuard = settings.streakGuard,
                            streakLossLimit = settings.streakLossLimit,
                            tuneWeights = false
                        )
                    )
                }
            }
            _quotexScan.value = results.sortedByDescending {
                kotlin.math.abs(it.score)
            }
            _isScanning.value = false
        }
    }

    /**
     * v8.7: scan signal journal-e PENDING auto add. CENTER/WAIT
     * add hoy na. Ek-i pair+signal expiry window-te duplicate na.
     * Store theke fresh load kore add — floating scan-er entry
     * purano list diye muche jabe na.
     */
    private fun autoAddPendingJournal(analysis: QuotexAnalysis) {
        // v9.4 Flip Log: CENTER shoho sob direction record
        com.example.data.FlipLog.record(
            getApplication<Application>(),
            analysis.asset.label + if (analysis.isOtc) " OTC" else "",
            analysis.dataSource, analysis.directionSignal,
            analysis.score, analysis.confidencePct,
            analysis.expiry.label, analysis.expiry.seconds
        )
        if (analysis.directionSignal == QuotexSignal.WAIT) return
        val fresh = journalStore.load()
        val now = System.currentTimeMillis()
        if (!com.example.data.JournalAutoSave.shouldSave(
                fresh, analysis.asset.label, analysis.directionSignal, now,
                windowMs = com.example.data.JournalAutoSave
                    .windowMsForExpiry(analysis.expiry.seconds)
            )
        ) {
            _journal.value = fresh
            return
        }
        val settings = BotStateHolder.settings.value
        val entry = JournalEntry(
            id = "auto-$now",
            assetLabel = analysis.asset.label,
            signalLabel = analysis.directionSignal.name,
            expiryLabel = analysis.expiry.label,
            isOtc = analysis.isOtc,
            confidencePct = analysis.confidencePct,
            price = analysis.price,
            payoutPct = settings.payoutPct,
            stake = 0.0,
            result = "PENDING",
            timestampMs = now,
            screenshotPath = ""
        )
        _journal.value = listOf(entry) + fresh
        journalStore.save(_journal.value)
        // v8.8: expiry sesh hole bot nijei Win/Loss mark korbe
        scheduleAutoResolve(analysis.expiry.seconds * 1000L + 2_000L)
    }

    /**
     * v8.8: due PENDING entry external real price diye auto
     * Win/Loss mark try kore, hole journal reload kore show kore.
     * Fetch fail / soman price hole PENDING-i thakbe (fake na).
     */
    fun resolveDueJournal() {
        viewModelScope.launch {
            val resolved = runCatching {
                com.example.data.JournalAutoResolver
                    .resolveDue(getApplication<Application>())
            }.getOrDefault(emptyList())
            if (resolved.isNotEmpty()) {
                _journal.value = journalStore.load()
            }
        }
    }

    /** Expiry sesh howar ektu pore auto result check schedule. */
    private fun scheduleAutoResolve(delayMs: Long) {
        viewModelScope.launch {
            delay(delayMs.coerceIn(1_000L, 3_600_000L + 2_000L))
            resolveDueJournal()
        }
    }

    fun addJournalEntry(analysis: QuotexAnalysis, payoutPct: Double, stake: Double) {
        val entry = JournalEntry(
            id = "j-${System.currentTimeMillis()}",
            assetLabel = analysis.asset.label,
            signalLabel = analysis.directionSignal.name,
            expiryLabel = analysis.expiry.label,
            isOtc = analysis.isOtc,
            confidencePct = analysis.confidencePct,
            price = analysis.price,
            payoutPct = payoutPct,
            stake = stake,
            result = "PENDING",
            timestampMs = System.currentTimeMillis(),
            screenshotPath = BotStateHolder.lastScanScreenshotPath.value
        )
        // v8.7: fresh load — floating scan-er notun entry harabe na
        _journal.value = listOf(entry) + journalStore.load()
        journalStore.save(_journal.value)
        // v8.8: ei pending entry-o expiry seshe auto mark hobe
        scheduleAutoResolve(analysis.expiry.seconds * 1000L + 2_000L)
    }

    fun markJournal(id: String, result: String) {
        // v8.7: store theke fresh load kore mark + save — mark
        // korle save hobei, purano list onno entry muchbe na.
        // v8.8: auto-mark kora entry manual-e bodlale seta manual
        // correction hoye jay (auto line ar dekhabe na) — OTC
        // price alada hole user nije thik korte parbe.
        _journal.value = journalStore.load().map {
            if (it.id == id) {
                com.example.data.JournalAutoResult.manualMark(it, result)
            } else {
                it
            }
        }
        journalStore.save(_journal.value)
    }

    fun clearJournal() {
        _journal.value = emptyList()
        journalStore.save(emptyList())
    }

    /** v1.7: ekta journal entry delete (vul entry / auto-save bad dite). */
    fun deleteJournalEntry(id: String) {
        _journal.value = journalStore.load().filter { it.id != id }
        journalStore.save(_journal.value)
    }

    // ---- v1.5 features ----
    val newsState = BotStateHolder.newsState
    val telegramStatus = BotStateHolder.telegramStatus

    private val _twelveDataStatus =
        kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val twelveDataStatus: kotlinx.coroutines.flow.StateFlow<String?> =
        _twelveDataStatus

    fun hasTwelveDataKey(): Boolean =
        com.example.data.SecureKeyStore(getApplication<Application>())
            .hasSecret(com.example.data.SecureKeyStore.TWELVEDATA_KEY)

    fun saveTwelveDataKey(key: String) {
        if (key.isBlank()) return
        com.example.data.SecureKeyStore(getApplication<Application>())
            .saveSecret(
                com.example.data.SecureKeyStore.TWELVEDATA_KEY, key.trim())
        _twelveDataStatus.value =
            "✅ TwelveData key encrypted save hoyeche. " +
                "Ekhon TwelveData server live hobe."
    }

    fun clearTwelveDataKey() {
        com.example.data.SecureKeyStore(getApplication<Application>())
            .clearSecret(com.example.data.SecureKeyStore.TWELVEDATA_KEY)
        _twelveDataStatus.value =
            "TwelveData key muche fela hoyeche. Free server cholbe."
    }

    fun testTwelveDataKey() {
        val ctx = getApplication<Application>()
        val key = com.example.data.SecureKeyStore(ctx)
            .loadSecret(com.example.data.SecureKeyStore.TWELVEDATA_KEY)
        if (key.isNullOrBlank()) {
            _twelveDataStatus.value = "⚠ Age TwelveData key save koro."
            return
        }
        _twelveDataStatus.value = "TwelveData test korteci…"
        viewModelScope.launch {
            _twelveDataStatus.value = try {
                val candles = YahooDataSource(twelveDataKey = { key })
                    .fetchCandles("EURUSD=X", Timeframe.M1)
                "✅ TwelveData kaj korche! EUR/USD " +
                    "${candles.size} candle, sesh price " +
                    "${candles.last().close}."
            } catch (e: Exception) {
                "⚠ TwelveData test fail: ${e.message}. " +
                    "Key thik ache kina dekho, free server cholbe."
            }
        }
    }

    // ---- v9.1 free data status + optional own-key sources ----
    fun twelveDataStatusLine(): String {
        com.example.data.TwelveDataGuard
            .init(getApplication<Application>())
        return com.example.data.TwelveDataGuard.statusLine(
            hasTwelveDataKey(), System.currentTimeMillis())
    }

    private val _freeDataStatus =
        kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val freeDataStatus: kotlinx.coroutines.flow.StateFlow<String?> =
        _freeDataStatus

    fun hasOptionalKey(which: String): Boolean {
        val name = if (which == "alpha")
            com.example.data.SecureKeyStore.ALPHAVANTAGE_KEY
        else com.example.data.SecureKeyStore.FINNHUB_KEY
        return com.example.data.SecureKeyStore(
            getApplication<Application>()).hasSecret(name)
    }

    fun saveOptionalKey(which: String, key: String) {
        if (key.isBlank()) return
        val name = if (which == "alpha")
            com.example.data.SecureKeyStore.ALPHAVANTAGE_KEY
        else com.example.data.SecureKeyStore.FINNHUB_KEY
        com.example.data.SecureKeyStore(getApplication<Application>())
            .saveSecret(name, key.trim())
        _freeDataStatus.value = "✅ " +
            (if (which == "alpha") "Alpha Vantage" else "Finnhub") +
            " key encrypted save hoyeche."
    }

    fun clearOptionalKey(which: String) {
        val name = if (which == "alpha")
            com.example.data.SecureKeyStore.ALPHAVANTAGE_KEY
        else com.example.data.SecureKeyStore.FINNHUB_KEY
        com.example.data.SecureKeyStore(getApplication<Application>())
            .clearSecret(name)
        _freeDataStatus.value = "Key muche fela hoyeche. " +
            "Free server cholbe."
    }

    /** Keyless real check + Finnhub (key thakle) — ekbar chap dilei. */
    fun checkFreeData() {
        _freeDataStatus.value = "Free data check korteci…"
        viewModelScope.launch {
            _freeDataStatus.value =
                kotlinx.coroutines.withContext(
                    kotlinx.coroutines.Dispatchers.IO) {
                    val lines = mutableListOf<String>()
                    fun get(url: String, header: String? = null): String? =
                        try {
                            val b = okhttp3.Request.Builder().url(url)
                                .header("User-Agent", "GURUQuantBot/9.1")
                            if (header != null)
                                b.header("X-Finnhub-Token", header)
                            okhttp3.OkHttpClient.Builder()
                                .connectTimeout(4,
                                    java.util.concurrent.TimeUnit.SECONDS)
                                .readTimeout(6,
                                    java.util.concurrent.TimeUnit.SECONDS)
                                .build()
                                .newCall(b.build()).execute().use { r ->
                                    if (r.isSuccessful) r.body?.string()
                                    else null
                                }
                        } catch (_: Exception) { null }
                    val frank = get("https://api.frankfurter.app/" +
                        "latest?from=EUR&to=USD")
                        ?.let { com.example.data.FreeDataCheck
                            .parseFrankfurter(it, "USD") }
                    lines.add(if (frank != null)
                        "✅ Frankfurter (ECB daily reference): " +
                            "EUR/USD $frank — daily rate, candle na"
                    else "⚠ Frankfurter ekhon paoa gelo na")
                    val gecko = get("https://api.coingecko.com/api/v3/" +
                        "simple/price?ids=bitcoin&vs_currencies=usd")
                        ?.let { com.example.data.FreeDataCheck
                            .parseCoinGeckoPrice(it, "bitcoin") }
                    lines.add(if (gecko != null)
                        "✅ CoinGecko public: BTC $$gecko " +
                            "(cross-check, key lage na)"
                    else "⚠ CoinGecko ekhon paoa gelo na (rate limit " +
                        "hote pare)")
                    val finnKey = com.example.data.SecureKeyStore(
                        getApplication<Application>())
                        .loadSecret(
                            com.example.data.SecureKeyStore.FINNHUB_KEY)
                    if (finnKey.isNullOrBlank()) {
                        lines.add("Finnhub: key nai — nijer free key " +
                            "bosale AAPL quote + market news asbe")
                    } else {
                        val quote = get("https://finnhub.io/api/v1/" +
                            "quote?symbol=AAPL", finnKey.trim())
                            ?.let { com.example.data.FreeDataCheck
                                .parseFinnhubQuote(it) }
                        val news = get("https://finnhub.io/api/v1/" +
                            "news?category=general", finnKey.trim())
                            ?.let { com.example.data.FreeDataCheck
                                .parseFinnhubNews(it) }
                            ?: emptyList()
                        val sent = com.example.data.FreeDataCheck
                            .newsSentiment(news)
                        lines.add(
                            if (quote != null)
                                "✅ Finnhub: AAPL $$quote · news " +
                                    "${news.size} headline · sentiment " +
                                    "estimate $sent (keyword hisab, " +
                                    "guarantee na)"
                            else "⚠ Finnhub test fail — key thik ache " +
                                "kina dekho, free server cholbe")
                        news.firstOrNull()?.let {
                            lines.add("📰 Sesh headline: $it")
                        }
                    }
                    lines.joinToString("\n")
                }
        }
    }

    private val _bestPairResults =
        MutableStateFlow<List<QuotexAnalysis>>(emptyList())
    val bestPairResults: StateFlow<List<QuotexAnalysis>> = _bestPairResults

    private val _isFindingBest = MutableStateFlow(false)
    val isFindingBest: StateFlow<Boolean> = _isFindingBest

    private val _bestPairError = MutableStateFlow<String?>(null)
    val bestPairError: StateFlow<String?> = _bestPairError

    fun findBestPair(expiry: QuotexExpiry, isOtc: Boolean) {
        _isFindingBest.value = true
        _bestPairError.value = null
        viewModelScope.launch {
            try {
                val results = BotStateHolder.findBestPair(expiry, isOtc)
                _bestPairResults.value = results
                if (results.isEmpty()) {
                    _bestPairError.value =
                        "Kono pair-er data paoa gelo na — internet check koro."
                }
            } catch (e: Exception) {
                _bestPairError.value = e.message ?: "Best pair scan fail."
            } finally {
                _isFindingBest.value = false
            }
        }
    }

    fun refreshNews() = BotStateHolder.refreshNews(force = true)

    fun applyStrategyPreset(preset: com.example.data.StrategyPreset) =
        BotStateHolder.updateSettings { preset.applyTo(it) }

    fun setDailyLossLockEnabled(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(dailyLossLockEnabled = value) }

    fun setDailyLossLimitAmount(value: Double) =
        BotStateHolder.updateSettings {
            it.copy(dailyLossLimitAmount = value.coerceAtLeast(0.0))
        }

    fun setDailyLossLimitCount(value: Int) =
        BotStateHolder.updateSettings {
            it.copy(dailyLossLimitCount = value.coerceIn(0, 50))
        }

    /** Admin PIN verify kore aajker jonno Daily Lock unlock. */
    fun unlockDailyLockToday() =
        BotStateHolder.updateSettings {
            it.copy(
                dailyLockUnlockedDay =
                    java.time.LocalDate.now().toEpochDay()
            )
        }

    fun setNewsAlertEnabled(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(newsAlertEnabled = value) }

    fun setOtcWeekendModeEnabled(value: Boolean) =
        BotStateHolder.updateSettings {
            it.copy(otcWeekendModeEnabled = value)
        }

    fun setWhatsappAlertEnabled(value: Boolean) =
        BotStateHolder.updateSettings {
            it.copy(whatsappAlertEnabled = value)
        }

    fun setTelegramEnabled(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(telegramEnabled = value) }

    fun setTelegramChatId(value: String) =
        BotStateHolder.updateSettings {
            it.copy(telegramChatId = value.trim())
        }

    fun saveTelegramToken(token: String) {
        val ctx = getApplication<Application>()
        if (token.isBlank()) return
        com.example.data.SecureKeyStore(ctx).saveSecret(
            com.example.data.SecureKeyStore.TELEGRAM_TOKEN, token.trim()
        )
        BotStateHolder.setTelegramStatus(
            "✅ Bot token encrypted save hoyeche."
        )
    }

    fun clearTelegramToken() {
        val ctx = getApplication<Application>()
        com.example.data.SecureKeyStore(ctx).clearSecret(
            com.example.data.SecureKeyStore.TELEGRAM_TOKEN
        )
        BotStateHolder.setTelegramStatus("Bot token muche fela hoyeche.")
    }

    fun hasTelegramToken(): Boolean =
        com.example.data.SecureKeyStore(getApplication<Application>())
            .hasSecret(com.example.data.SecureKeyStore.TELEGRAM_TOKEN)

    fun sendTelegramTest() {
        val ctx = getApplication<Application>()
        val settings = BotStateHolder.settings.value
        viewModelScope.launch {
            val token = com.example.data.SecureKeyStore(ctx)
                .loadSecret(com.example.data.SecureKeyStore.TELEGRAM_TOKEN)
            when {
                token.isNullOrBlank() -> BotStateHolder.setTelegramStatus(
                    "⚠ Age bot token save koro."
                )
                settings.telegramChatId.isBlank() ->
                    BotStateHolder.setTelegramStatus(
                        "⚠ Age channel/chat ID dao."
                    )
                else -> {
                    BotStateHolder.setTelegramStatus("Test message pathacchi…")
                    val result = com.example.data.TelegramSignal.send(
                        token, settings.telegramChatId,
                        com.example.data.TelegramSignal.formatTestMessage()
                    )
                    BotStateHolder.setTelegramStatus(
                        if (result.isSuccess) {
                            "✅ Test message geche! Telegram check koro."
                        } else {
                            "⚠ Test fail: " +
                                (result.exceptionOrNull()?.message
                                    ?: "unknown error")
                        }
                    )
                }
            }
        }
    }

    fun setAppLanguage(value: String) =
        BotStateHolder.updateSettings { it.copy(appLanguage = value) }

    fun setDarkTheme(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(darkTheme = value) }

    fun setAutoScreenshotJournal(value: Boolean) =
        BotStateHolder.updateSettings {
            it.copy(autoScreenshotJournal = value)
        }

    /** Auto Result Detect confirm hole journal-e add. */
    fun addDetectedJournal(result: String, amount: Double?) {
        val settings = BotStateHolder.settings.value
        val entry = JournalEntry(
            id = "det-${System.currentTimeMillis()}",
            assetLabel = settings.quotexAsset.label,
            signalLabel = "DETECTED",
            expiryLabel = settings.quotexExpiry.label,
            isOtc = settings.quotexIsOtc,
            confidencePct = 0,
            price = 0.0,
            payoutPct = settings.payoutPct,
            stake = amount ?: 0.0,
            result = result,
            timestampMs = System.currentTimeMillis(),
            screenshotPath = BotStateHolder.lastScanScreenshotPath.value
        )
        _journal.value = listOf(entry) + journalStore.load()
        journalStore.save(_journal.value)
    }

    fun reloadJournal() {
        _journal.value = journalStore.load()
        // v8.8: app-e fire ele (ON_RESUME) due PENDING gula bot
        // nijei external real price diye Win/Loss mark kore
        // journal-e show korbe — manual chap lagbe na.
        resolveDueJournal()
    }

    fun refreshNow() = BotStateHolder.refreshNow()
    fun selectPair(pair: TradingPair) = BotStateHolder.selectPair(pair)
    fun cyclePair(direction: Int) = BotStateHolder.cyclePair(direction)
    fun clearAlerts() = BotStateHolder.clearAlerts()
    fun logCurrentSnapshot() = BotStateHolder.recordManualAlertSnapshot()
    fun setInAppPreviewVisible(visible: Boolean) =
        BotStateHolder.setInAppPreviewVisible(visible)

    fun setTimeframe(timeframe: Timeframe) =
        BotStateHolder.updateSettings { it.copy(timeframe = timeframe) }

    fun setDisplayMode(mode: OverlayDisplayMode) =
        BotStateHolder.updateSettings { it.copy(displayMode = mode) }

    fun setBubbleOpacity(value: Float) =
        BotStateHolder.updateSettings { it.copy(bubbleOpacity = value) }

    fun setBubbleScale(value: Float) =
        BotStateHolder.updateSettings { it.copy(bubbleScale = value) }

    fun setAutoSnap(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(autoSnapToEdge = value) }

    fun setShowDeltaOnPill(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(showDeltaOnPill = value) }

    fun setSignalAlerts(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(signalAlertsEnabled = value) }

    fun toggleEmaOverlay(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(showEmaOverlay = value) }

    fun toggleBollingerOverlay(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(showBollingerOverlay = value) }

    fun setVibrationAlert(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(vibrationAlert = value) }

    fun setVoiceAnnouncement(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(voiceAnnouncement = value) }

    // v9.2 robot sorano: auto scan sobsomoy ON, toggle nai.

    fun setHighSureMode(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(highSureMode = value) }

    fun setHighSureThreshold(value: Int) =
        BotStateHolder.updateSettings {
            it.copy(highSureThreshold = value.coerceIn(50, 100))
        }

    fun setStrongSignalMode(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(strongSignalMode = value) }

    fun setDemoPracticeMode(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(demoPracticeMode = value) }

    fun setFadeMode(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(fadeMode = value) }

    fun setLossCooldown(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(lossCooldownEnabled = value) }

    fun setSignalLock(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(signalLockEnabled = value) }

    fun setDailyTargetLock(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(dailyTargetLockEnabled = value) }

    fun setDailyTargetAmount(value: Double) =
        BotStateHolder.updateSettings {
            it.copy(dailyTargetAmount = value.coerceAtLeast(0.0))
        }

    // ---- v8.9 GOLDX Tools (v9.2 robot toggle sorano) ----
    fun setCopyMode(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(copyModeEnabled = value) }

    fun setMoneyBalance(value: Double) =
        BotStateHolder.updateSettings {
            it.copy(moneyBalance = value.coerceAtLeast(0.0))
        }

    fun setRiskPctPerTrade(value: Double) =
        BotStateHolder.updateSettings {
            it.copy(riskPctPerTrade = value.coerceIn(0.1, 20.0))
        }

    fun setMaxTradesPerDay(value: Int) =
        BotStateHolder.updateSettings {
            it.copy(maxTradesPerDay = value.coerceIn(1, 100))
        }

    fun setAntiMartingale(value: Boolean) =
        BotStateHolder.updateSettings {
            it.copy(antiMartingaleEnabled = value)
        }

    fun setProfitLock(value: Boolean) =
        BotStateHolder.updateSettings {
            it.copy(profitLockEnabled = value)
        }

    fun setProfitGivebackPct(value: Double) =
        BotStateHolder.updateSettings {
            it.copy(profitGivebackPct = value.coerceIn(1.0, 100.0))
        }

    fun setTrailingStop(value: Boolean) =
        BotStateHolder.updateSettings {
            it.copy(trailingStopEnabled = value)
        }

    fun setTrailingReversePct(value: Double) =
        BotStateHolder.updateSettings {
            it.copy(trailingReversePct = value.coerceIn(0.01, 5.0))
        }

    /** Session lock manual reset — aajker hisab ekhan theke notun. */
    fun resetSession() =
        BotStateHolder.updateSettings {
            it.copy(sessionResetAtMs = System.currentTimeMillis())
        }

    /**
     * Copy Mode: paste kora signal code/text theke pair/expiry/
     * OTC setting bosay. Asset na mille false — fake bosbe na.
     */
    fun applyCopiedSignal(
        parsed: com.example.data.V89.ParsedSignal
    ): Boolean {
        val asset = com.example.data.V89.assetForLabel(parsed.assetLabel)
            ?: return false
        val expiry = com.example.data.V89.expiryForLabel(parsed.expiryLabel)
            ?: BotStateHolder.settings.value.quotexExpiry
        BotStateHolder.setQuotexSelection(asset, expiry, parsed.isOtc)
        return true
    }

    /** Signal Sync settings code import (local, server na). */
    fun applySettingsCode(
        parsed: com.example.data.V89.ParsedSettings
    ): Boolean {
        val asset = com.example.data.V89.assetForLabel(parsed.assetLabel)
            ?: return false
        val expiry = com.example.data.V89.expiryForLabel(parsed.expiryLabel)
            ?: BotStateHolder.settings.value.quotexExpiry
        BotStateHolder.updateSettings {
            it.copy(
                quotexAsset = asset,
                quotexExpiry = expiry,
                quotexIsOtc = parsed.isOtc,
                highSureThreshold = parsed.threshold,
                riskPctPerTrade = parsed.riskPct,
                moneyBalance = if (parsed.balance > 0) {
                    parsed.balance
                } else {
                    it.moneyBalance
                },
                maxTradesPerDay = parsed.maxTradesPerDay
            )
        }
        return true
    }

    /** Bot Check auto-fix: server ping + stale pending resolve. */
    fun robotAutoFix() {
        BotStateHolder.pingServers()
        resolveDueJournal()
        reloadJournal()
    }

    fun setCandlestickPatterns(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(candlestickPatterns = value) }

    fun setRsiDivergence(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(rsiDivergence = value) }

    fun setBollingerSqueezeAlert(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(bollingerSqueezeAlert = value) }

    fun setPayoutPct(value: Double) =
        BotStateHolder.updateSettings {
            it.copy(payoutPct = value.coerceIn(0.0, 100.0))
        }

    fun setPayoutFilterEnabled(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(payoutFilterEnabled = value) }

    fun setMinPayoutPct(value: Double) =
        BotStateHolder.updateSettings {
            it.copy(minPayoutPct = value.coerceIn(0.0, 100.0))
        }

    fun setStreakGuard(value: Boolean) =
        BotStateHolder.updateSettings { it.copy(streakGuard = value) }

    fun setStreakLossLimit(value: Int) =
        BotStateHolder.updateSettings {
            it.copy(streakLossLimit = value.coerceIn(2, 10))
        }

    fun setRefreshSeconds(value: Int) =
        BotStateHolder.updateSettings { it.copy(refreshSeconds = value) }

    fun updateQuantParams(transform: (QuantConfig) -> QuantConfig) =
        BotStateHolder.updateSettings { it.copy(quantConfig = transform(it.quantConfig)) }

    fun startOverlayService() {
        val ctx = getApplication<Application>()
        FloatingBotService.start(ctx)
    }

    fun stopOverlayService() {
        val ctx = getApplication<Application>()
        FloatingBotService.stop(ctx)
    }

    fun overlayPermissionIntent(): Intent =
        PermissionHelper.createOverlayPermissionIntent(getApplication())
}
