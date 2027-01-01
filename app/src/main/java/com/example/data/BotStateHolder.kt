package com.example.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * App + floating overlay service duijoneri shared state (original-er moto singleton).
 */
object BotStateHolder {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val repository = MarketDataRepository()
    val liveFeed = LiveFeed()
    val liveStatus: StateFlow<LiveStatus> = liveFeed.status
    val livePrices: StateFlow<Map<TradingPair, Double>> = liveFeed.livePrices
    private var prefs: BotPreferences? = null
    private var appContext: Context? = null
    private var pollingJob: Job? = null
    private var initialized = false
    private val lastSignals = mutableMapOf<TradingPair, SignalType>()

    private val _settings = MutableStateFlow(OverlaySettings())
    val settings: StateFlow<OverlaySettings> = _settings.asStateFlow()

    private val _snapshots = MutableStateFlow<Map<TradingPair, QuantSnapshot>>(emptyMap())
    val snapshots: StateFlow<Map<TradingPair, QuantSnapshot>> = _snapshots.asStateFlow()

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.CONNECTING)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    private val _diagnostics = MutableStateFlow(FeedDiagnostics())
    val diagnostics: StateFlow<FeedDiagnostics> = _diagnostics.asStateFlow()

    private val _alerts = MutableStateFlow<List<SignalAlertEvent>>(emptyList())
    val alerts: StateFlow<List<SignalAlertEvent>> = _alerts.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _isOverlayRunning = MutableStateFlow(false)
    val isOverlayRunning: StateFlow<Boolean> = _isOverlayRunning.asStateFlow()

    private val _serverStatuses = MutableStateFlow<List<ServerStatus>>(emptyList())
    val serverStatuses: StateFlow<List<ServerStatus>> = _serverStatuses.asStateFlow()

    private val _quotexAnalysis = MutableStateFlow<QuotexAnalysis?>(null)
    val quotexAnalysis: StateFlow<QuotexAnalysis?> = _quotexAnalysis.asStateFlow()

    // v3.4: signal asa-jawa trail (BUY/CENTER/SELL bodol record)
    private val _signalTrail =
        MutableStateFlow<List<SignalTrailEntry>>(emptyList())
    val signalTrail: StateFlow<List<SignalTrailEntry>> =
        _signalTrail.asStateFlow()

    // v1.5: News Alert state + Telegram status
    private val _newsState = MutableStateFlow(NewsState())
    val newsState: StateFlow<NewsState> = _newsState.asStateFlow()
    private val _telegramStatus = MutableStateFlow<String?>(null)
    val telegramStatus: StateFlow<String?> = _telegramStatus.asStateFlow()
    private var lastTelegramKey = ""
    private var lastTelegramMs = 0L

    fun refreshNews(force: Boolean = false) {
        val ctx = appContext ?: return
        scope.launch {
            _newsState.value = NewsRepository(ctx).load(force)
        }
    }

    private val _lastScanScreenshotPath = MutableStateFlow("")
    val lastScanScreenshotPath: StateFlow<String> =
        _lastScanScreenshotPath.asStateFlow()

    fun setLastScanScreenshotPath(path: String) {
        _lastScanScreenshotPath.value = path
    }

    fun setTelegramStatus(status: String?) {
        _telegramStatus.value = status
    }

    private val yahoo = YahooDataSource(
        twelveDataKey = {
            appContext?.let {
                SecureKeyStore(it).loadSecret(SecureKeyStore.TWELVEDATA_KEY)
            }
        },
        alphaVantageKey = {
            appContext?.let {
                SecureKeyStore(it)
                    .loadSecret(SecureKeyStore.ALPHAVANTAGE_KEY)
            }
        })

    // v1.8 fast scan: boro timeframe/DXY candle 20 second cache —
    // proti scan-e abar download na, main candle sobsomoy fresh live
    private val candleCache =
        mutableMapOf<String, Pair<Long, List<Candle>>>()

    private val _screenCaptureReady = MutableStateFlow(false)
    val screenCaptureReady: StateFlow<Boolean> = _screenCaptureReady.asStateFlow()

    /**
     * Floating SCAN chaple chart-scan permission na thakle service eta
     * set kore app khule dey — AppShell tokhon boro Allow button shoho
     * permission guide dekhay. Value = request-er timestamp, 0 = nai.
     */
    private val _overlayPermissionRequest = MutableStateFlow(0L)
    val overlayPermissionRequest: StateFlow<Long> =
        _overlayPermissionRequest.asStateFlow()

    /** User permission chara sudhu live-data scan chaile true (session). */
    private val _liveOnlyScanAllowed = MutableStateFlow(false)
    val liveOnlyScanAllowed: StateFlow<Boolean> =
        _liveOnlyScanAllowed.asStateFlow()

    private val _inAppPreviewVisible = MutableStateFlow(false)
    val inAppPreviewVisible: StateFlow<Boolean> = _inAppPreviewVisible.asStateFlow()

    /**
     * Nijer app foreground-e thakle true. Floating widget tokhon hide
     * thakbe (PIN screen shoho), Quotex/onno app-e gele abar dekhabe.
     */
    private val _appInForeground = MutableStateFlow(false)
    val appInForeground: StateFlow<Boolean> = _appInForeground.asStateFlow()

    fun setAppInForeground(foreground: Boolean) {
        _appInForeground.value = foreground
    }

    fun ensureInitialized(context: Context) {
        if (initialized) return
        initialized = true
        appContext = context.applicationContext
        TwelveDataGuard.init(context.applicationContext)
        val preferences = BotPreferences(context.applicationContext)
        prefs = preferences
        scope.launch {
            _settings.value = preferences.settingsFlow.first()
            startPollingLoop()
            pingServers()
            startLiveFeed()
            observeLiveTicks()
        }
    }

    private fun startPollingLoop() {
        pollingJob?.cancel()
        pollingJob = scope.launch {
            while (isActive) {
                refreshNowInternal()
                val waitSec = _settings.value.refreshSeconds.coerceIn(5, 300)
                delay(waitSec * 1000L)
            }
        }
    }

    fun refreshNow() {
        scope.launch { refreshNowInternal() }
    }

    private suspend fun refreshNowInternal() {
        if (_isRefreshing.value) return
        _isRefreshing.value = true
        if (_snapshots.value.isEmpty()) _connectionStatus.value = ConnectionStatus.CONNECTING
        try {
            val result = repository.fetchAllSnapshots(_settings.value)
            _snapshots.value = result.snapshots
            val degraded = result.snapshots.size < TradingPair.entries.size ||
                !result.endpointUsed.contains(_settings.value.selectedServer.label)
            _connectionStatus.value =
                if (degraded) ConnectionStatus.DEGRADED else ConnectionStatus.LIVE
            _diagnostics.value = _diagnostics.value.copy(
                activeEndpoint = result.endpointUsed,
                lastLatencyMs = result.latencyMs,
                lastSuccessMs = System.currentTimeMillis(),
                successfulPolls = _diagnostics.value.successfulPolls + 1,
                lastError = null
            )
            if (_settings.value.signalAlertsEnabled) detectSignalShifts(result.snapshots)
            else result.snapshots.forEach { (pair, snap) -> lastSignals[pair] = snap.signal }
        } catch (e: Exception) {
            _connectionStatus.value = ConnectionStatus.ERROR
            _diagnostics.value = _diagnostics.value.copy(
                failedPolls = _diagnostics.value.failedPolls + 1,
                lastError = e.message ?: "Market feed unreachable"
            )
        } finally {
            _isRefreshing.value = false
        }
    }

    private fun detectSignalShifts(snapshots: Map<TradingPair, QuantSnapshot>) {
        val newEvents = mutableListOf<SignalAlertEvent>()
        for ((pair, snap) in snapshots) {
            val prev = lastSignals[pair]
            if (prev != null && prev != snap.signal) {
                newEvents.add(
                    SignalAlertEvent(
                        id = "${pair.name}-${snap.updatedAtMs}",
                        pair = pair,
                        previousSignal = prev,
                        newSignal = snap.signal,
                        price = snap.price,
                        score = snap.score,
                        reason = "Signal shifted from ${prev.label} to ${snap.signal.label}",
                        timestampMs = snap.updatedAtMs
                    )
                )
            } else if (prev == null &&
                (snap.signal == SignalType.STRONG_BUY || snap.signal == SignalType.STRONG_SELL)
            ) {
                newEvents.add(
                    SignalAlertEvent(
                        id = "${pair.name}-${snap.updatedAtMs}",
                        pair = pair,
                        previousSignal = SignalType.NEUTRAL,
                        newSignal = snap.signal,
                        price = snap.price,
                        score = snap.score,
                        reason = "Initial strong signal detected.",
                        timestampMs = snap.updatedAtMs
                    )
                )
            }
            lastSignals[pair] = snap.signal
        }
        if (newEvents.isNotEmpty()) {
            _alerts.value = (newEvents + _alerts.value).take(100)
        }
    }

    fun recordManualAlertSnapshot() {
        val pair = _settings.value.selectedPair
        val snap = _snapshots.value[pair] ?: return
        val event = SignalAlertEvent(
            id = "manual-${System.currentTimeMillis()}",
            pair = pair,
            previousSignal = snap.signal,
            newSignal = snap.signal,
            price = snap.price,
            score = snap.score,
            reason = "Manual signal snapshot logged.",
            timestampMs = System.currentTimeMillis()
        )
        _alerts.value = (listOf(event) + _alerts.value).take(100)
    }

    fun clearAlerts() {
        _alerts.value = emptyList()
    }

    fun updateSettings(transform: (OverlaySettings) -> OverlaySettings) {
        val old = _settings.value
        val new = transform(old)
        _settings.value = new
        scope.launch { prefs?.saveSettings(new) }
        if (new.timeframe != old.timeframe || new.quantConfig != old.quantConfig ||
            new.selectedServer != old.selectedServer
        ) {
            refreshNow()
        }
        if (new.refreshSeconds != old.refreshSeconds) startPollingLoop()
        if (new.selectedServer != old.selectedServer ||
            new.selectedPair != old.selectedPair ||
            new.timeframe != old.timeframe
        ) {
            liveFeed.start(new.selectedServer, new.selectedPair, new.timeframe)
        }
    }

    fun selectPair(pair: TradingPair) = updateSettings { it.copy(selectedPair = pair) }

    fun cyclePair(direction: Int) {
        val entries = TradingPair.entries
        val idx = entries.indexOf(_settings.value.selectedPair)
        val next = entries[(idx + direction).mod(entries.size)]
        selectPair(next)
    }

    private fun startLiveFeed() {
        val s = _settings.value
        liveFeed.start(s.selectedServer, s.selectedPair, s.timeframe)
    }

    /** Live tick ashle snapshot price + last candle update, analysis live thake. */
    private fun observeLiveTicks() {
        scope.launch {
            liveFeed.ticks.collect { tick ->
                if (tick == null) return@collect
                val current = _snapshots.value.toMutableMap()
                val snap = current[tick.pair] ?: return@collect
                var updated = snap.copy(
                    price = tick.price,
                    updatedAtMs = tick.timestampMs
                )
                val candle = tick.candle
                if (candle != null && tick.pair == _settings.value.selectedPair &&
                    tick.timeframe == _settings.value.timeframe &&
                    snap.candles.isNotEmpty()
                ) {
                    val candles = snap.candles.toMutableList()
                    if (candle.timestampSec > candles.last().timestampSec) {
                        candles.add(candle)
                        while (candles.size > 200) candles.removeAt(0)
                    } else {
                        candles[candles.lastIndex] = candle.copy(
                            open = candles.last().open,
                            high = maxOf(candles.last().high, candle.high),
                            low = minOf(candles.last().low, candle.low)
                        )
                    }
                    updated = updated.copy(candles = candles)
                }
                current[tick.pair] = updated
                _snapshots.value = current
                if (_connectionStatus.value != ConnectionStatus.LIVE) {
                    _connectionStatus.value = ConnectionStatus.LIVE
                }
            }
        }
    }

    fun setQuotexSelection(asset: QuotexAsset, expiry: QuotexExpiry, isOtc: Boolean) {
        updateSettings {
            it.copy(quotexAsset = asset, quotexExpiry = expiry, quotexIsOtc = isOtc)
        }
    }

    // v1.8: sesh scan-e pair+server auto change-er note (card-e dekhabe)
    private val _autoSwitchNote = MutableStateFlow<String?>(null)
    val autoSwitchNote: StateFlow<String?> = _autoSwitchNote.asStateFlow()

    /**
     * v1.8: screen scan-e dhora pair/expiry/OTC diye bot-er selection
     * auto change + crypto hole best online server auto select.
     * Pair na mille ager selection-i thake, card-e honest note jay.
     */
    fun applyScreenDetection(chart: ScreenChartAnalysis?): AutoSwitchResult {
        val settings = _settings.value
        val detection = ScreenDetection(
            asset = chart?.detectedAsset,
            expiry = chart?.detectedExpiry,
            isOtc = chart?.detectedIsOtc,
            priceText = chart?.detectedPriceText
        )
        val result = AutoSwitch.apply(
            settings.quotexAsset, settings.quotexExpiry,
            settings.quotexIsOtc, detection
        )
        // v3.0: pair detect na hole / eki pair hole manual pin
        // muche jabe na — user-er select kora server-i thakbe.
        val keepPin = settings.manualServerPin &&
            (chart?.detectedAsset == null ||
                chart.detectedAsset == settings.quotexAsset)
        val bestServer = if (keepPin) null
        else if (result.asset.cryptoPair != null) {
            ServerAutoSelector.cryptoCandidates(
                _serverStatuses.value, settings.selectedServer
            ).firstOrNull()
        } else null
        updateSettings {
            it.copy(
                quotexAsset = result.asset,
                quotexExpiry = result.expiry,
                quotexIsOtc = result.isOtc,
                selectedServer = bestServer ?: it.selectedServer,
                selectedPair = result.asset.cryptoPair ?: it.selectedPair,
                // Screen theke auto change hole manual pin sesh —
                // auto best server abar kaj korbe
                manualServerPin = keepPin && it.manualServerPin
            )
        }
        val serverName = ServerAutoSelector.serverLabelFor(
            result.asset, bestServer ?: settings.selectedServer
        )
        _autoSwitchNote.value = result.noteBangla + " · Server: $serverName"
        return result
    }

    /**
     * v1.9: floating card-er ◀ ▶ diye pair change — app khola lage
     * na. Settings bodle jay bole Quotex tab-eo sync thake.
     * Caller (overlay) change-er porei manual rescan kore.
     */
    fun cycleQuotexPair(direction: Int): CycleResult {
        val settings = _settings.value
        val result = PairServerCycle.cyclePair(
            currentAsset = settings.quotexAsset,
            currentServer = settings.selectedServer,
            manualServerPin = settings.manualServerPin,
            direction = direction,
            statuses = _serverStatuses.value
        )
        updateSettings {
            it.copy(
                quotexAsset = result.asset,
                selectedServer = result.server,
                selectedPair = result.asset.cryptoPair ?: it.selectedPair,
                manualServerPin = result.manualServerPin
            )
        }
        _autoSwitchNote.value = result.noteBangla
        return result
    }

    /**
     * v1.9: floating card-er server line-e chap dile server cycle.
     * Crypto-te porer exchange server + manual pin; forex/gold-e
     * server ektai bole honest note, kichu bodlay na.
     * Return true hole caller rescan korbe.
     */
    fun cycleServer(direction: Int = 1): Boolean {
        val settings = _settings.value
        val result = PairServerCycle.cycleServer(
            asset = settings.quotexAsset,
            currentServer = settings.selectedServer,
            direction = direction,
            statuses = _serverStatuses.value
        )
        _autoSwitchNote.value = result.noteBangla
        if (!ServerCycle.canCycle(settings.quotexAsset)) return false
        updateSettings {
            it.copy(
                selectedServer = result.server,
                manualServerPin = true
            )
        }
        return true
    }

    /**
     * Real live scan: fresh candle fetch kore indicator engine diye
     * Quotex CALL/PUT/WAIT verdict. Overlay scan icon ar Quotex tab
     * duijonei eta use kore — fake/delay-only result na.
     */
    private fun rawScoreOf(
        candles: List<Candle>, settings: OverlaySettings
    ): Int = AnalysisEngine.scoreCandles(
        candles, settings.quantConfig,
        settings.candlestickPatterns, settings.rsiDivergence,
        settings.bollingerSqueezeAlert
    ).first

    suspend fun analyzeQuotexNow(
        asset: QuotexAsset = _settings.value.quotexAsset,
        expiry: QuotexExpiry = _settings.value.quotexExpiry,
        isOtc: Boolean = _settings.value.quotexIsOtc
    ): QuotexAnalysis {
        val settings = _settings.value
        val tf = expiry.candleTf
        // v1.8: crypto-te best 3 server cross-check, median price-er
        // kacher server-er candle diye signal; server naam card-e.
        var chosenServer: ExchangeServer? = null
        suspend fun fetchCryptoCrossCheck(
            timeframe: Timeframe
        ): Pair<List<Candle>, String> {
            val pair = asset.cryptoPair!!
            // v1.9 manual pin: user card theke server bachai koreche,
            // sudhu oi server-er candle diyei signal. Fail hole
            // honest fallback, note-e clear bola thakbe.
            if (settings.manualServerPin) {
                val pinned = settings.selectedServer
                val pinnedCandles = runCatching {
                    repository.fetchCandlesFromServer(pinned, pair, timeframe)
                }.getOrNull()
                if (pinnedCandles != null) {
                    chosenServer = pinned
                    return pinnedCandles to
                        "Server: ${pinned.label} Live 📌 " +
                        "(tumi bachai korecho, external market)"
                }
            }
            // v2.7 ek server sticky: user bolche ek server-ei
            // BUY/CENTER/SELL sob ashte hobe. Age proti scan-e
            // 3 server cross-check median diye server bodle jete
            // parto — ek scan-e BUY, porer scan-e onno server-e
            // SELL/CENTER, mone hoto ek server-e BUY ashe na.
            // Ekhon select kora server-i age try hobe, data dile
            // setai thakbe candle by candle; fail holei onno
            // server cross-check fallback (honest note shoho).
            val sticky = settings.selectedServer
            val stickyCandles = runCatching {
                repository.fetchCandlesFromServer(sticky, pair, timeframe)
            }.getOrNull()
            if (stickyCandles != null && stickyCandles.isNotEmpty()) {
                chosenServer = sticky
                return stickyCandles to
                    "Server: ${sticky.label} Live " +
                    "(ek server-ei scan, external market)"
            }
            val candidates = ServerAutoSelector.cryptoCandidates(
                _serverStatuses.value, settings.selectedServer
            ).take(3)
            val fetched = coroutineScope {
                candidates.map { server ->
                    async(Dispatchers.Default) {
                        server to runCatching {
                            repository.fetchCandlesFromServer(
                                server, pair, timeframe
                            )
                        }.getOrNull()
                    }
                }.awaitAll()
            }.filter { it.second != null }
                .map { it.first to it.second!! }
            if (fetched.isEmpty()) {
                // Cross-check fail hole puran fallback order-e sob server
                try {
                    val (c, server) = repository.fetchCandlesWithFallback(
                        settings.selectedServer, pair, timeframe
                    )
                    chosenServer = server
                    return c to "Server: ${server.label} Live " +
                        "(external market, Quotex price na)"
                } catch (e: Exception) {
                    // v9.1: shob exchange fail hole TwelveData crypto
                    // (nijer key thakle) / Yahoo crypto fallback
                    val (c, label) = yahoo.fetchCandlesWithSource(
                        pair.base + "-USD", timeframe)
                    return c to "Server: $label " +
                        "(exchange fail, external market, Quotex price na)"
                }
            }
            val prices = fetched.map { (server, candles) ->
                server to (candles.lastOrNull()?.close ?: 0.0)
            }
            val medianServer = ServerAutoSelector.pickMedianServer(prices)
                ?: fetched.first().first
            chosenServer = medianServer
            val candles = fetched.first { it.first == medianServer }.second
            val pinFailNote = if (settings.manualServerPin) {
                "⚠ Bachai kora ${settings.selectedServer.label} server " +
                    "data dilo na, tai onno server theke neya holo. "
            } else ""
            val note = pinFailNote + if (fetched.size > 1) {
                "Server: ${medianServer.label} Live " +
                    "(${fetched.size} server cross-check, median price)"
            } else {
                "Server: ${medianServer.label} Live (external market)"
            }
            return candles to note
        }
        suspend fun fetchFor(timeframe: Timeframe): Pair<List<Candle>, String> =
            if (asset.cryptoPair != null) {
                val server = chosenServer
                if (server == null) {
                    fetchCryptoCrossCheck(timeframe)
                } else {
                    // Boro timeframe-e eki chosen server (consistent data)
                    runCatching {
                        repository.fetchCandlesFromServer(
                            server, asset.cryptoPair, timeframe
                        ) to "Server: ${server.label} Live"
                    }.getOrElse { fetchCryptoCrossCheck(timeframe) }
                }
            } else {
                // v8.6: je source asole data dilo sei naam-i
                val (c, label) = yahoo.fetchCandlesWithSource(
                    asset.yahooSymbol!!, timeframe
                )
                c to "Server: $label " +
                    "(external market, Quotex price na)"
            }
        val (candles, source) = fetchFor(tf)
        // Chosen server settings-e save — Quotex tab + icon-e eki naam
        chosenServer?.let { server ->
            if (!settings.manualServerPin &&
                server != _settings.value.selectedServer
            ) {
                updateSettings { it.copy(selectedServer = server) }
            }
        }
        val higherTf = when (tf) {
            Timeframe.M1 -> Timeframe.M5
            Timeframe.M5 -> Timeframe.M15
            Timeframe.M15 -> Timeframe.H1
            else -> Timeframe.H4
        }
        // v1.8 fast scan: boro timeframe + 15m + 1h + DXY sob
        // parallel fetch (age ekta ekta kore asto, deri hoto),
        // 20 second cache — main candle fresh, baki gula druto.
        suspend fun cachedCandles(
            key: String,
            fetch: suspend () -> List<Candle>
        ): List<Candle> {
            val now = System.currentTimeMillis()
            candleCache[key]?.let { (ts, cached) ->
                if (now - ts < 20_000L) return cached
            }
            val fresh = fetch()
            candleCache[key] = now to fresh
            return fresh
        }
        suspend fun scoreFor(tf2: Timeframe): Int? = runCatching {
            val c2 = cachedCandles("${asset.name}-${tf2.name}") {
                fetchFor(tf2).first
            }
            AnalysisEngine.scoreCandles(
                c2, settings.quantConfig,
                settings.candlestickPatterns, settings.rsiDivergence,
                settings.bollingerSqueezeAlert
            ).first
        }.getOrNull()
        val parallelParts = coroutineScope {
            val higherD = async(Dispatchers.Default) { scoreFor(higherTf) }
            val s15D = async(Dispatchers.Default) {
                if (tf == Timeframe.M15) rawScoreOf(candles, settings)
                else scoreFor(Timeframe.M15)
            }
            val s1hD = async(Dispatchers.Default) { scoreFor(Timeframe.H1) }
            // v2.2: crypto sentiment (funding/OI/fear-greed) parallel,
            // 3s timeout — data na ele score 0 honest, scan atke na
            val sentimentD = async(Dispatchers.Default) {
                val pair = asset.cryptoPair
                if (pair == null) null else runCatching {
                    val ref = candles.getOrNull(
                        (candles.size - 13).coerceAtLeast(0)
                    )?.close ?: 0.0
                    val priceChg = if (ref > 0) {
                        (candles.last().close - ref) / ref * 100.0
                    } else 0.0
                    withTimeoutOrNull(3000L) {
                        V22Sentiment.fetch(pair, priceChg)
                    }
                }.getOrNull()
            }
            val dxyD = async(Dispatchers.Default) {
                if (asset.category == QuotexCategory.CRYPTO) {
                    emptyList()
                } else {
                    runCatching {
                        cachedCandles("DXY-${tf.name}") {
                            yahoo.fetchCandles("DX-Y.NYB", tf)
                        }
                    }.getOrDefault(emptyList())
                }
            }
            // v7.8 market intel parallel, 4s timeout — data na ele
            // score 0 honest, scan atke na. Forex/gold-e volatility
            // + honest nai note (network lage na).
            val intelD = async(Dispatchers.Default) {
                runCatching {
                    withTimeoutOrNull(4000L) {
                        V78MarketIntel.fetch(
                            asset.cryptoPair, asset.label, candles,
                            appContext?.let { JournalStore(it).load() }
                                ?: emptyList()
                        )
                    }
                }.getOrNull()
            }
            // v9.1 Binance/Kraken public pack parallel, 4s timeout
            val publicPackD = async(Dispatchers.Default) {
                val pair = asset.cryptoPair
                if (pair == null) null else runCatching {
                    withTimeoutOrNull(4000L) {
                        BinanceKrakenPublic.fetch(pair)
                    }
                }.getOrNull()
            }
            listOf<Any?>(
                higherD.await(), s15D.await(), s1hD.await(), dxyD.await(),
                sentimentD.await(), intelD.await(), publicPackD.await()
            )
        }
        val higherScore = parallelParts[0] as Int?
        val score15 = parallelParts[1] as Int?
        val score1h = parallelParts[2] as Int?
        @Suppress("UNCHECKED_CAST")
        val dxyCandles = parallelParts[3] as List<Candle>
        val sentiment = parallelParts[4] as CryptoSentimentResult?
        val intel = parallelParts[5] as MarketIntelResult?
        val publicPack = parallelParts[6] as PublicPackResult?
        val journal = appContext?.let { JournalStore(it).load() }
            ?: emptyList()
        val dailyLock = DailyLossLock.evaluate(
            journal = journal,
            enabled = settings.dailyLossLockEnabled,
            limitAmount = settings.dailyLossLimitAmount,
            limitCount = settings.dailyLossLimitCount,
            unlockedEpochDay = settings.dailyLockUnlockedDay
        )
        var newsWarning: String? = null
        if (settings.newsAlertEnabled && appContext != null) {
            val news = runCatching {
                NewsRepository(appContext!!).load()
            }.getOrNull()
            if (news != null) {
                _newsState.value = news
                newsWarning = NewsCalendar.blockingWarning(news.events, asset)
            }
        }
        val weekendActive = WeekendMode.active(
            settings.otcWeekendModeEnabled, isOtc
        )
        val learning = AiLearning.adjustment(journal, asset.label,
            expiryLabel = expiry.label)
        val result = QuotexAnalyzer.analyze(
            asset = asset, expiry = expiry, isOtc = isOtc,
            candles = candles, config = settings.quantConfig,
            dataSource = source, higherTfScore = higherScore,
            highSureMode = settings.highSureMode,
            highSureThreshold = V83Strong.effectiveThreshold(
                settings.highSureThreshold, asset),
            strongSignalMode = settings.strongSignalMode,
            fadeMode = settings.fadeMode,
            lossCooldownEnabled = settings.lossCooldownEnabled,
            dailyTargetLockEnabled = settings.dailyTargetLockEnabled,
            dailyTargetAmount = settings.dailyTargetAmount,
            patterns = settings.candlestickPatterns,
            divergence = settings.rsiDivergence,
            squeeze = settings.bollingerSqueezeAlert,
            payoutPct = settings.payoutPct,
            minPayoutPct = V83Strong.effectiveMinPayout(
                settings.minPayoutPct, asset),
            payoutFilterEnabled = settings.payoutFilterEnabled,
            journalEntries = journal,
            streakGuard = settings.streakGuard,
            streakLossLimit = settings.streakLossLimit,
            dailyLockReason = if (dailyLock.locked) dailyLock.reasonBangla
                else null,
            newsWarning = newsWarning,
            weekendModeActive = weekendActive,
            learningAdjustment = learning.scoreAdjustment,
            learningNote = learning.noteBangla,
            higherTf15Score = score15,
            higherTf1hScore = score1h,
            dxyCandles = dxyCandles,
            sentimentAdjustment = sentiment?.adjustment ?: 0,
            sentimentReasons = sentiment?.reasons ?: emptyList(),
            intelAdjustment = intel?.adjustment ?: 0,
            intelReasons = intel?.reasons ?: emptyList(),
            intelLines = (intel?.lines ?: emptyList()) +
                (publicPack?.lines ?: emptyList()),
            publicPackAdjustment = publicPack?.adjustment ?: 0,
            publicPackReasons = publicPack?.reasons ?: emptyList()
        )
        _quotexAnalysis.value = result
        _signalTrail.value = SignalTrailLogic.append(
            _signalTrail.value,
            SignalTrailEntry(
                pairLabel = result.asset.label,
                direction = result.directionSignal,
                score = result.score,
                surePct = result.confidencePct,
                atMs = result.updatedAtMs
            )
        )
        appContext?.let { ctx ->
            runCatching {
                com.example.widget.GuruSignalWidget
                    .saveAndRefresh(ctx, result)
            }
        }
        maybePostTelegram(result, settings)
        return result
    }

    /**
     * Best Pair Finder: sob Quotex asset real data diye scan kore
     * strongest signal khuje. Ekta asset fail hole baki gula chole.
     */
    suspend fun findBestPair(
        expiry: QuotexExpiry = _settings.value.quotexExpiry,
        isOtc: Boolean = _settings.value.quotexIsOtc
    ): List<QuotexAnalysis> {
        val settings = _settings.value
        val journal = appContext?.let { JournalStore(it).load() }
            ?: emptyList()
        val dailyLock = DailyLossLock.evaluate(
            journal, settings.dailyLossLockEnabled,
            settings.dailyLossLimitAmount, settings.dailyLossLimitCount,
            settings.dailyLockUnlockedDay
        )
        val semaphore = kotlinx.coroutines.sync.Semaphore(4)
        val results = coroutineScope {
            QuotexAsset.entries.map { asset ->
                async(Dispatchers.Default) {
                    semaphore.acquire()
                    try {
                        runCatching {
                            val tf = expiry.candleTf
                            val (candles, source) =
                                if (asset.cryptoPair != null) {
                                    val (c, server) =
                                        repository.fetchCandlesWithFallback(
                                            settings.selectedServer,
                                            asset.cryptoPair, tf
                                        )
                                    c to server.label
                                } else {
                                    yahoo.fetchCandlesWithSource(
                                        asset.yahooSymbol!!, tf
                                    )
                                }
                            val learning = AiLearning.adjustment(
                                journal, asset.label
                            )
                            QuotexAnalyzer.analyze(
                                asset, expiry, isOtc, candles,
                                settings.quantConfig, source,
                                highSureMode = settings.highSureMode,
                                highSureThreshold =
                                    V83Strong.effectiveThreshold(
                                        settings.highSureThreshold, asset),
                                strongSignalMode =
                                    settings.strongSignalMode,
                                fadeMode = settings.fadeMode,
                                lossCooldownEnabled =
                                    settings.lossCooldownEnabled,
                                dailyTargetLockEnabled =
                                    settings.dailyTargetLockEnabled,
                                dailyTargetAmount =
                                    settings.dailyTargetAmount,
                                patterns = settings.candlestickPatterns,
                                divergence = settings.rsiDivergence,
                                squeeze = settings.bollingerSqueezeAlert,
                                payoutPct = settings.payoutPct,
                                minPayoutPct = V83Strong.effectiveMinPayout(
                settings.minPayoutPct, asset),
                                payoutFilterEnabled =
                                    settings.payoutFilterEnabled,
                                journalEntries = journal,
                                streakGuard = settings.streakGuard,
                                streakLossLimit = settings.streakLossLimit,
                                dailyLockReason =
                                    if (dailyLock.locked)
                                        dailyLock.reasonBangla else null,
                                weekendModeActive = WeekendMode.active(
                                    settings.otcWeekendModeEnabled, isOtc
                                ),
                                learningAdjustment =
                                    learning.scoreAdjustment,
                                learningNote = learning.noteBangla,
                                tuneWeights = false
                            )
                        }.getOrNull()
                    } finally {
                        semaphore.release()
                    }
                }
            }.awaitAll().filterNotNull()
        }
        return BestPairFinder.rank(results)
    }

    /** High-sure signal Telegram-e post (token thakle, dedupe shoho). */
    private fun maybePostTelegram(
        result: QuotexAnalysis,
        settings: OverlaySettings
    ) {
        val ctx = appContext ?: return
        if (!settings.telegramEnabled ||
            settings.telegramChatId.isBlank() ||
            result.signal == QuotexSignal.WAIT ||
            result.confidencePct < settings.highSureThreshold
        ) return
        val key = "${result.asset.name}-${result.signal.name}-" +
            "${result.expiry.name}"
        val now = System.currentTimeMillis()
        if (key == lastTelegramKey && now - lastTelegramMs < 5 * 60_000L) {
            return
        }
        lastTelegramKey = key
        lastTelegramMs = now
        scope.launch {
            val token = SecureKeyStore(ctx)
                .loadSecret(SecureKeyStore.TELEGRAM_TOKEN)
            if (token.isNullOrBlank()) {
                _telegramStatus.value =
                    "Telegram ON kintu bot token save nai — Engine tab-e token dao."
                return@launch
            }
            val sendResult = TelegramSignal.send(
                token, settings.telegramChatId,
                TelegramSignal.formatMessage(result)
            )
            _telegramStatus.value = if (sendResult.isSuccess) {
                "✅ Telegram-e signal pathano hoyeche " +
                    "(${result.asset.label} ${result.signal.name} " +
                    "${result.confidencePct}%)."
            } else {
                "⚠ Telegram-e pathano gelo na: " +
                    (sendResult.exceptionOrNull()?.message ?: "unknown error")
            }
        }
    }

    fun pingServers() {
        scope.launch {
            _serverStatuses.value = repository.pingAllServers()
        }
    }

    fun setOverlayRunning(running: Boolean) {
        _isOverlayRunning.value = running
    }

    fun setScreenCaptureReady(ready: Boolean) {
        _screenCaptureReady.value = ready
        if (ready) _liveOnlyScanAllowed.value = false
    }

    fun requestOverlayPermissionGuide() {
        _overlayPermissionRequest.value = System.currentTimeMillis()
    }

    fun consumeOverlayPermissionGuide() {
        _overlayPermissionRequest.value = 0L
    }

    fun setLiveOnlyScanAllowed(allowed: Boolean) {
        _liveOnlyScanAllowed.value = allowed
    }

    fun setInAppPreviewVisible(visible: Boolean) {
        _inAppPreviewVisible.value = visible
    }
}
