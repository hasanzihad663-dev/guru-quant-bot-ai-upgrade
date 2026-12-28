package com.guru.quantbot.ai_upgrade.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.ColorStateList
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.AnimationUtils
import android.widget.ImageView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.guru.quantbot.R
import com.guru.quantbot.ai_upgrade.data.ApiClient
import com.guru.quantbot.ai_upgrade.data.ApiResult
import com.guru.quantbot.ai_upgrade.data.SecurePreferences
import com.guru.quantbot.ai_upgrade.ui.AiPanelActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Compact draggable Floating AI Robot overlay bubble with ON/OFF background analysis control.
 * Tap -> opens AI Assistant Panel with smooth animation.
 * Long-press -> toggles ON/OFF directly from the bubble.
 * When ON -> runs periodic real backend signal checks and sends notification alerts on BUY/SELL.
 * When OFF -> stops all automatic background analysis immediately.
 */
class FloatingAiRobotService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var statusDot: View? = null
    private var robotBubble: View? = null
    private var robotIcon: ImageView? = null
    private var analysisJob: Job? = null

    private lateinit var prefs: SecurePreferences
    private lateinit var api: ApiClient

    override fun onCreate() {
        super.onCreate()
        prefs = SecurePreferences(this)
        api = ApiClient(prefs)
        createNotificationChannels()
        startForegroundCompat(buildServiceNotification(prefs.robotEnabled))
        attachFloatingBubble()
        applyRobotVisualState(prefs.robotEnabled)
        if (prefs.robotEnabled) {
            startAutoAnalysisLoop()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SET_ENABLED -> {
                val enabled = intent.getBooleanExtra(EXTRA_ENABLED, false)
                setAnalysisEnabled(enabled)
            }
            ACTION_STOP_SERVICE -> {
                setAnalysisEnabled(false)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun setAnalysisEnabled(enabled: Boolean) {
        prefs.robotEnabled = enabled
        AiRobotController.setRobotActive(enabled)
        applyRobotVisualState(enabled)
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIF_ID_SERVICE, buildServiceNotification(enabled))
        if (enabled) {
            startAutoAnalysisLoop()
        } else {
            stopAutoAnalysisLoop()
        }
    }

    private fun startAutoAnalysisLoop() {
        analysisJob?.cancel()
        analysisJob = scope.launch {
            while (isActive && prefs.robotEnabled) {
                val backendReady = prefs.isServerConfigured() && prefs.isLoggedIn()
                if (prefs.isServerConfigured()) {
                    when (val h = api.checkHealth()) {
                        is ApiResult.Success -> {
                            val dbOk = h.data.database.connected
                            AiRobotController.setConnectionStatus(
                                dbOk,
                                if (dbOk) "Server: Online (DB connected)" else "Server: Degraded (DB offline)"
                            )
                        }
                        is ApiResult.Error -> {
                            AiRobotController.setConnectionStatus(false, "Backend offline • Direct Live Crypto: Ready")
                        }
                    }
                } else {
                    AiRobotController.setConnectionStatus(false, "Backend: Not set • Direct Live Crypto: Ready")
                }

                val sigResult = if (backendReady) {
                    api.requestSignal(prefs.activeSymbol, prefs.activeAssetClass, prefs.activeTimeframe)
                } else if (prefs.activeAssetClass == "crypto") {
                    com.guru.quantbot.ai_upgrade.data.DirectCryptoEngine.analyzeLive(prefs.activeSymbol, prefs.activeTimeframe)
                } else {
                    null
                }

                if (sigResult is ApiResult.Success) {
                    val sig = sigResult.data
                    com.guru.quantbot.ai_upgrade.data.LocalSignalStore(this@FloatingAiRobotService).saveSignal(sig)
                    AiRobotController.setLatestSignal(sig)
                    if (sig.action == "BUY" || sig.action == "SELL") {
                        postSignalAlert(sig.symbol, sig.timeframe, sig.action, sig.confidence, sig.entryPrice)
                    }
                }
                delay(ANALYSIS_INTERVAL_MS)
            }
        }
    }

    private fun stopAutoAnalysisLoop() {
        analysisJob?.cancel()
        analysisJob = null
    }

    @SuppressLint("ClickableViewAccessibility", "InflateParams")
    private fun attachFloatingBubble() {
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm
        val view = LayoutInflater.from(this).inflate(R.layout.ai_view_floating_robot, null)
        overlayView = view
        statusDot = view.findViewById(R.id.ai_robot_status_dot)
        robotBubble = view.findViewById(R.id.ai_robot_bubble)
        robotIcon = view.findViewById(R.id.ai_robot_icon)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 260
        }

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f
        var downTime = 0L
        var moved = false

        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    downTime = System.currentTimeMillis()
                    moved = false
                    v.animate().scaleX(0.92f).scaleY(0.92f).setDuration(90).start()
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    wm.updateViewLayout(view, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
                    val elapsed = System.currentTimeMillis() - downTime
                    if (!moved && elapsed >= 600) {
                        // Long-press toggles AI analysis ON/OFF
                        setAnalysisEnabled(!prefs.robotEnabled)
                    } else if (!moved) {
                        // Tap opens AI Assistant Panel
                        val panelIntent = Intent(this, AiPanelActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(panelIntent)
                    }
                    true
                }
                else -> false
            }
        }

        try {
            wm.addView(view, params)
        } catch (_: SecurityException) {
            stopSelf()
        }
    }

    private fun applyRobotVisualState(enabled: Boolean) {
        val dotColor = if (enabled) R.color.ai_buy else R.color.ai_offline
        statusDot?.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(this, dotColor))
        robotIcon?.imageTintList = ColorStateList.valueOf(
            ContextCompat.getColor(this, if (enabled) R.color.ai_accent else R.color.ai_text_secondary)
        )
        if (enabled) {
            val pulse = AnimationUtils.loadAnimation(this, R.anim.ai_robot_pulse)
            robotBubble?.startAnimation(pulse)
        } else {
            robotBubble?.clearAnimation()
        }
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_SERVICE, "AI Robot Service", NotificationManager.IMPORTANCE_LOW)
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ALERTS, "AI Trading Signal Alerts", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    private fun buildServiceNotification(enabled: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, AiPanelActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val toggleIntent = PendingIntent.getService(
            this,
            11,
            Intent(this, FloatingAiRobotService::class.java).apply {
                action = ACTION_SET_ENABLED
                putExtra(EXTRA_ENABLED, !enabled)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val statusText = if (enabled) "ON — Monitoring ${prefs.activeSymbol} (${prefs.activeTimeframe})" else "OFF — Automatic analysis paused"
        return NotificationCompat.Builder(this, CHANNEL_SERVICE)
            .setSmallIcon(R.drawable.ai_ic_robot)
            .setContentTitle("GURU AI Robot")
            .setContentText(statusText)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, if (enabled) "Turn OFF" else "Turn ON", toggleIntent)
            .build()
    }

    private fun postSignalAlert(symbol: String, tf: String, action: String, confidence: Double, entry: Double?) {
        val openIntent = PendingIntent.getActivity(
            this,
            20,
            Intent(this, AiPanelActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val entryStr = entry?.toString() ?: "—"
        val notif = NotificationCompat.Builder(this, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ai_ic_robot)
            .setContentTitle("$action Signal: $symbol ($tf)")
            .setContentText("Confidence: ${"%.1f".format(confidence)}% • Entry: $entryStr")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        nm.notify((System.currentTimeMillis() and 0x7FFF).toInt(), notif)
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID_SERVICE, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID_SERVICE, notification)
        }
    }

    override fun onDestroy() {
        stopAutoAnalysisLoop()
        scope.cancel()
        overlayView?.let { v ->
            try {
                windowManager?.removeView(v)
            } catch (_: Exception) {
            }
        }
        overlayView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_SET_ENABLED = "com.guru.quantbot.ai_upgrade.SET_ENABLED"
        const val ACTION_STOP_SERVICE = "com.guru.quantbot.ai_upgrade.STOP_SERVICE"
        const val EXTRA_ENABLED = "extra_enabled"
        private const val CHANNEL_SERVICE = "guru_ai_robot_service"
        private const val CHANNEL_ALERTS = "guru_ai_signal_alerts"
        private const val NOTIF_ID_SERVICE = 4101
        private const val ANALYSIS_INTERVAL_MS = 60_000L
    }
}
