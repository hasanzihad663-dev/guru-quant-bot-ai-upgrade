package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.botDataStore by preferencesDataStore(name = "guru_quant_bot")

class BotPreferences(private val context: Context) {

    private object Keys {
        val SELECTED_PAIR = stringPreferencesKey("selected_pair")
        val TIMEFRAME = stringPreferencesKey("timeframe")
        val REFRESH_SECONDS = intPreferencesKey("refresh_seconds")
        val DISPLAY_MODE = stringPreferencesKey("display_mode")
        val BUBBLE_OPACITY = floatPreferencesKey("bubble_opacity")
        val BUBBLE_SCALE = floatPreferencesKey("bubble_scale")
        val AUTO_SNAP = booleanPreferencesKey("auto_snap")
        val SHOW_DELTA_PILL = booleanPreferencesKey("show_delta_pill")
        val SHOW_EMA = booleanPreferencesKey("show_ema")
        val SHOW_BOLLINGER = booleanPreferencesKey("show_bollinger")
        val SIGNAL_ALERTS = booleanPreferencesKey("signal_alerts")
        val SELECTED_SERVER = stringPreferencesKey("selected_server")
        val EMA_FAST = intPreferencesKey("ema_fast")
        val EMA_SLOW = intPreferencesKey("ema_slow")
        val RSI_PERIOD = intPreferencesKey("rsi_period")
        val RSI_OB = floatPreferencesKey("rsi_overbought")
        val RSI_OS = floatPreferencesKey("rsi_oversold")
        val QUOTEX_ASSET = stringPreferencesKey("quotex_asset")
        val QUOTEX_EXPIRY = stringPreferencesKey("quotex_expiry")
        val QUOTEX_OTC = booleanPreferencesKey("quotex_is_otc")
        val VIBRATION_ALERT = booleanPreferencesKey("vibration_alert")
        val VOICE_ANNOUNCEMENT = booleanPreferencesKey("voice_announcement")
        // v1.3 theke notun key: puran saved "off" ignore kore
        // minute auto-scan default ON thakbe, user chaile off korte parbe
        val AUTO_SCAN = booleanPreferencesKey("auto_scan_minute_v13")
        val HIGH_SURE_MODE = booleanPreferencesKey("high_sure_mode")
        val HIGH_SURE_THRESHOLD = intPreferencesKey("high_sure_threshold")
        val STRONG_SIGNAL_MODE = booleanPreferencesKey("strong_signal_mode_v79")
        val LOSS_COOLDOWN = booleanPreferencesKey("loss_cooldown_v79")
        val SIGNAL_LOCK = booleanPreferencesKey("signal_lock_v80")
        val DAILY_TARGET_LOCK = booleanPreferencesKey("daily_target_lock_v79")
        val DAILY_TARGET_AMOUNT = floatPreferencesKey("daily_target_amount_v79")
        val CANDLE_PATTERNS = booleanPreferencesKey("candlestick_patterns")
        val RSI_DIVERGENCE = booleanPreferencesKey("rsi_divergence")
        val BB_SQUEEZE = booleanPreferencesKey("bollinger_squeeze_alert")
        val PAYOUT_PCT = floatPreferencesKey("payout_pct")
        val MIN_PAYOUT_PCT = floatPreferencesKey("min_payout_pct")
        val PAYOUT_FILTER = booleanPreferencesKey("payout_filter_enabled")
        val STREAK_GUARD = booleanPreferencesKey("streak_guard")
        val STREAK_LOSS_LIMIT = intPreferencesKey("streak_loss_limit")
        val STRATEGY_PRESET = stringPreferencesKey("strategy_preset")
        val DAILY_LOCK_ENABLED = booleanPreferencesKey("daily_loss_lock_enabled")
        val DAILY_LOCK_AMOUNT = floatPreferencesKey("daily_loss_limit_amount")
        val DAILY_LOCK_COUNT = intPreferencesKey("daily_loss_limit_count")
        val DAILY_LOCK_UNLOCKED_DAY = longPreferencesKey("daily_lock_unlocked_day")
        val NEWS_ALERT = booleanPreferencesKey("news_alert_enabled")
        val OTC_WEEKEND_MODE = booleanPreferencesKey("otc_weekend_mode_enabled")
        val TELEGRAM_ENABLED = booleanPreferencesKey("telegram_enabled")
        val TELEGRAM_CHAT_ID = stringPreferencesKey("telegram_chat_id")
        val WHATSAPP_ALERT = booleanPreferencesKey("whatsapp_alert_enabled")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val AUTO_SCREENSHOT_JOURNAL =
            booleanPreferencesKey("auto_screenshot_journal")
        val MANUAL_SERVER_PIN =
            booleanPreferencesKey("manual_server_pin_v19")
        // v8.9 GOLDX Tools
        val AUTO_PILOT = booleanPreferencesKey("auto_pilot_v89")
        val COPY_MODE = booleanPreferencesKey("copy_mode_v89")
        val MONEY_BALANCE = floatPreferencesKey("money_balance_v89")
        val RISK_PCT = floatPreferencesKey("risk_pct_v89")
        val MAX_TRADES_DAY = intPreferencesKey("max_trades_day_v89")
        val ANTI_MARTINGALE = booleanPreferencesKey("anti_martingale_v89")
        val PROFIT_LOCK = booleanPreferencesKey("profit_lock_v89")
        val PROFIT_GIVEBACK = floatPreferencesKey("profit_giveback_v89")
        val TRAILING_STOP = booleanPreferencesKey("trailing_stop_v89")
        val TRAILING_REVERSE = floatPreferencesKey("trailing_reverse_v89")
        val SESSION_RESET_AT = longPreferencesKey("session_reset_at_v89")
        val DEMO_PRACTICE = booleanPreferencesKey("demo_practice_v96")
        val FADE_MODE = booleanPreferencesKey("fade_mode_v99")
    }

    val settingsFlow: Flow<OverlaySettings> = context.botDataStore.data.map { p ->
        // v9.2: Robot sorano — purano version-e Robot/autoScan
        // OFF saved thakleo ekhon auto scan sobsomoy ON (ager
        // moto). Saved value pora hoy na, confusion hobe na.
        val robotOn = true
        OverlaySettings(
            selectedPair = TradingPair.entries
                .firstOrNull { it.name == p[Keys.SELECTED_PAIR] } ?: TradingPair.BTC,
            timeframe = Timeframe.entries
                .firstOrNull { it.name == p[Keys.TIMEFRAME] } ?: Timeframe.M15,
            refreshSeconds = p[Keys.REFRESH_SECONDS] ?: 15,
            displayMode = OverlayDisplayMode.entries
                .firstOrNull { it.name == p[Keys.DISPLAY_MODE] } ?: OverlayDisplayMode.BUBBLE,
            bubbleOpacity = p[Keys.BUBBLE_OPACITY] ?: 0.95f,
            bubbleScale = p[Keys.BUBBLE_SCALE] ?: 1.0f,
            autoSnapToEdge = p[Keys.AUTO_SNAP] ?: true,
            showDeltaOnPill = p[Keys.SHOW_DELTA_PILL] ?: true,
            showEmaOverlay = p[Keys.SHOW_EMA] ?: true,
            showBollingerOverlay = p[Keys.SHOW_BOLLINGER] ?: true,
            signalAlertsEnabled = p[Keys.SIGNAL_ALERTS] ?: true,
            selectedServer = ExchangeServer.entries
                .firstOrNull { it.name == p[Keys.SELECTED_SERVER] } ?: ExchangeServer.KRAKEN,
            quantConfig = QuantConfig(
                emaFastPeriod = p[Keys.EMA_FAST] ?: 9,
                emaSlowPeriod = p[Keys.EMA_SLOW] ?: 21,
                rsiPeriod = p[Keys.RSI_PERIOD] ?: 14,
                rsiOverbought = p[Keys.RSI_OB] ?: 70f,
                rsiOversold = p[Keys.RSI_OS] ?: 30f
            ),
            quotexAsset = QuotexAsset.entries
                .firstOrNull { it.name == p[Keys.QUOTEX_ASSET] } ?: QuotexAsset.EURUSD,
            quotexExpiry = QuotexExpiry.entries
                .firstOrNull { it.name == p[Keys.QUOTEX_EXPIRY] } ?: QuotexExpiry.M1,
            quotexIsOtc = p[Keys.QUOTEX_OTC] ?: true,
            vibrationAlert = p[Keys.VIBRATION_ALERT] ?: true,
            voiceAnnouncement = p[Keys.VOICE_ANNOUNCEMENT] ?: false,
            autoScan = robotOn,
            highSureMode = p[Keys.HIGH_SURE_MODE] ?: true,
            highSureThreshold = (p[Keys.HIGH_SURE_THRESHOLD] ?: 62).coerceIn(50, 100),
            strongSignalMode = p[Keys.STRONG_SIGNAL_MODE] ?: true,
            lossCooldownEnabled = p[Keys.LOSS_COOLDOWN] ?: true,
            signalLockEnabled = p[Keys.SIGNAL_LOCK] ?: true,
            dailyTargetLockEnabled = p[Keys.DAILY_TARGET_LOCK] ?: true,
            dailyTargetAmount = (p[Keys.DAILY_TARGET_AMOUNT] ?: 0f).toDouble(),
            candlestickPatterns = p[Keys.CANDLE_PATTERNS] ?: true,
            rsiDivergence = p[Keys.RSI_DIVERGENCE] ?: true,
            bollingerSqueezeAlert = p[Keys.BB_SQUEEZE] ?: true,
            payoutPct = (p[Keys.PAYOUT_PCT] ?: 80f).toDouble(),
            minPayoutPct = (p[Keys.MIN_PAYOUT_PCT] ?: 80f).toDouble(),
            payoutFilterEnabled = p[Keys.PAYOUT_FILTER] ?: true,
            streakGuard = p[Keys.STREAK_GUARD] ?: true,
            streakLossLimit = p[Keys.STREAK_LOSS_LIMIT] ?: 3,
            strategyPreset = p[Keys.STRATEGY_PRESET] ?: "NORMAL",
            dailyLossLockEnabled = p[Keys.DAILY_LOCK_ENABLED] ?: true,
            dailyLossLimitAmount = (p[Keys.DAILY_LOCK_AMOUNT] ?: 0f).toDouble(),
            dailyLossLimitCount = p[Keys.DAILY_LOCK_COUNT] ?: 0,
            dailyLockUnlockedDay = p[Keys.DAILY_LOCK_UNLOCKED_DAY] ?: 0L,
            newsAlertEnabled = p[Keys.NEWS_ALERT] ?: true,
            otcWeekendModeEnabled = p[Keys.OTC_WEEKEND_MODE] ?: true,
            telegramEnabled = p[Keys.TELEGRAM_ENABLED] ?: false,
            telegramChatId = p[Keys.TELEGRAM_CHAT_ID] ?: "",
            whatsappAlertEnabled = p[Keys.WHATSAPP_ALERT] ?: false,
            appLanguage = p[Keys.APP_LANGUAGE] ?: "BN",
            darkTheme = p[Keys.DARK_THEME] ?: true,
            autoScreenshotJournal = p[Keys.AUTO_SCREENSHOT_JOURNAL] ?: false,
            manualServerPin = p[Keys.MANUAL_SERVER_PIN] ?: false,
            autoPilotEnabled = robotOn,
            copyModeEnabled = p[Keys.COPY_MODE] ?: false,
            moneyBalance = (p[Keys.MONEY_BALANCE] ?: 100f).toDouble(),
            riskPctPerTrade = (p[Keys.RISK_PCT] ?: 1f).toDouble()
                .coerceIn(0.1, 20.0),
            maxTradesPerDay = (p[Keys.MAX_TRADES_DAY] ?: 10)
                .coerceIn(1, 100),
            antiMartingaleEnabled = p[Keys.ANTI_MARTINGALE] ?: true,
            profitLockEnabled = p[Keys.PROFIT_LOCK] ?: false,
            profitGivebackPct = (p[Keys.PROFIT_GIVEBACK] ?: 30f)
                .toDouble().coerceIn(1.0, 100.0),
            trailingStopEnabled = p[Keys.TRAILING_STOP] ?: false,
            trailingReversePct = (p[Keys.TRAILING_REVERSE] ?: 0.10f)
                .toDouble().coerceIn(0.01, 5.0),
            sessionResetAtMs = p[Keys.SESSION_RESET_AT] ?: 0L,
            demoPracticeMode = p[Keys.DEMO_PRACTICE] ?: false,
            fadeMode = p[Keys.FADE_MODE] ?: false
        )
    }

    suspend fun saveSettings(settings: OverlaySettings) {
        context.botDataStore.edit { p ->
            p[Keys.SELECTED_PAIR] = settings.selectedPair.name
            p[Keys.TIMEFRAME] = settings.timeframe.name
            p[Keys.REFRESH_SECONDS] = settings.refreshSeconds
            p[Keys.DISPLAY_MODE] = settings.displayMode.name
            p[Keys.BUBBLE_OPACITY] = settings.bubbleOpacity
            p[Keys.BUBBLE_SCALE] = settings.bubbleScale
            p[Keys.AUTO_SNAP] = settings.autoSnapToEdge
            p[Keys.SHOW_DELTA_PILL] = settings.showDeltaOnPill
            p[Keys.SHOW_EMA] = settings.showEmaOverlay
            p[Keys.SHOW_BOLLINGER] = settings.showBollingerOverlay
            p[Keys.SIGNAL_ALERTS] = settings.signalAlertsEnabled
            p[Keys.SELECTED_SERVER] = settings.selectedServer.name
            p[Keys.EMA_FAST] = settings.quantConfig.emaFastPeriod
            p[Keys.EMA_SLOW] = settings.quantConfig.emaSlowPeriod
            p[Keys.RSI_PERIOD] = settings.quantConfig.rsiPeriod
            p[Keys.RSI_OB] = settings.quantConfig.rsiOverbought
            p[Keys.RSI_OS] = settings.quantConfig.rsiOversold
            p[Keys.QUOTEX_ASSET] = settings.quotexAsset.name
            p[Keys.QUOTEX_EXPIRY] = settings.quotexExpiry.name
            p[Keys.QUOTEX_OTC] = settings.quotexIsOtc
            p[Keys.VIBRATION_ALERT] = settings.vibrationAlert
            p[Keys.VOICE_ANNOUNCEMENT] = settings.voiceAnnouncement
            p[Keys.AUTO_SCAN] = settings.autoScan
            p[Keys.HIGH_SURE_MODE] = settings.highSureMode
            p[Keys.HIGH_SURE_THRESHOLD] = settings.highSureThreshold
            p[Keys.STRONG_SIGNAL_MODE] = settings.strongSignalMode
            p[Keys.LOSS_COOLDOWN] = settings.lossCooldownEnabled
            p[Keys.SIGNAL_LOCK] = settings.signalLockEnabled
            p[Keys.DAILY_TARGET_LOCK] = settings.dailyTargetLockEnabled
            p[Keys.DAILY_TARGET_AMOUNT] = settings.dailyTargetAmount.toFloat()
            p[Keys.CANDLE_PATTERNS] = settings.candlestickPatterns
            p[Keys.RSI_DIVERGENCE] = settings.rsiDivergence
            p[Keys.BB_SQUEEZE] = settings.bollingerSqueezeAlert
            p[Keys.PAYOUT_PCT] = settings.payoutPct.toFloat()
            p[Keys.MIN_PAYOUT_PCT] = settings.minPayoutPct.toFloat()
            p[Keys.PAYOUT_FILTER] = settings.payoutFilterEnabled
            p[Keys.STREAK_GUARD] = settings.streakGuard
            p[Keys.STREAK_LOSS_LIMIT] = settings.streakLossLimit
            p[Keys.STRATEGY_PRESET] = settings.strategyPreset
            p[Keys.DAILY_LOCK_ENABLED] = settings.dailyLossLockEnabled
            p[Keys.DAILY_LOCK_AMOUNT] = settings.dailyLossLimitAmount.toFloat()
            p[Keys.DAILY_LOCK_COUNT] = settings.dailyLossLimitCount
            p[Keys.DAILY_LOCK_UNLOCKED_DAY] = settings.dailyLockUnlockedDay
            p[Keys.NEWS_ALERT] = settings.newsAlertEnabled
            p[Keys.OTC_WEEKEND_MODE] = settings.otcWeekendModeEnabled
            p[Keys.TELEGRAM_ENABLED] = settings.telegramEnabled
            p[Keys.TELEGRAM_CHAT_ID] = settings.telegramChatId
            p[Keys.WHATSAPP_ALERT] = settings.whatsappAlertEnabled
            p[Keys.APP_LANGUAGE] = settings.appLanguage
            p[Keys.DARK_THEME] = settings.darkTheme
            p[Keys.AUTO_SCREENSHOT_JOURNAL] =
                settings.autoScreenshotJournal
            p[Keys.MANUAL_SERVER_PIN] = settings.manualServerPin
            p[Keys.AUTO_PILOT] = settings.autoPilotEnabled
            p[Keys.COPY_MODE] = settings.copyModeEnabled
            p[Keys.MONEY_BALANCE] = settings.moneyBalance.toFloat()
            p[Keys.RISK_PCT] = settings.riskPctPerTrade.toFloat()
            p[Keys.MAX_TRADES_DAY] = settings.maxTradesPerDay
            p[Keys.ANTI_MARTINGALE] = settings.antiMartingaleEnabled
            p[Keys.PROFIT_LOCK] = settings.profitLockEnabled
            p[Keys.PROFIT_GIVEBACK] = settings.profitGivebackPct.toFloat()
            p[Keys.TRAILING_STOP] = settings.trailingStopEnabled
            p[Keys.TRAILING_REVERSE] = settings.trailingReversePct.toFloat()
            p[Keys.SESSION_RESET_AT] = settings.sessionResetAtMs
            p[Keys.DEMO_PRACTICE] = settings.demoPracticeMode
            p[Keys.FADE_MODE] = settings.fadeMode
        }
    }
}
