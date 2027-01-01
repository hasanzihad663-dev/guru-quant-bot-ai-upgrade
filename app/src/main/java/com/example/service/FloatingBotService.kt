package com.example.service

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.os.Looper
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BotStateHolder
import com.example.data.OverlayDisplayMode
import com.example.data.QuantSnapshot
import com.example.data.QuotexAnalysis
import com.example.data.ChartPixelAnalyzer
import com.example.data.CombinedVerdict
import com.example.data.ProFeatures
import com.example.data.QuotexSignal
import com.example.data.ScreenChartAnalysis
import com.example.data.combineVerdict
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.example.data.SignalType
import com.example.data.PairCycle
import com.example.data.ServerCycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.hypot
import java.util.Locale

class OverlaySparklineView(context: Context) : View(context) {
    var values: List<Double> = emptyList()
    var emaValues: List<Double> = emptyList()
    var lineColor: Int = AndroidColor.parseColor("#38BDF8")

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3f
    }
    private val emaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 2f
        color = AndroidColor.parseColor("#FFB020")
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val gridPaint = Paint().apply { color = AndroidColor.parseColor("#243650") }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (values.size < 2) return
        val minV = values.min()
        val maxV = values.max()
        val range = maxOf(maxV - minV, 1e-9)
        fun x(i: Int) = width.toFloat() * i / (values.size - 1)
        fun y(v: Double) = (height - ((v - minV) / range * height)).toFloat()
            .coerceIn(3f, height - 3f)

        repeat(3) { g ->
            val gy = height * (g + 1) / 4f
            canvas.drawLine(0f, gy, width.toFloat(), gy, gridPaint)
        }
        val fill = Path().apply {
            moveTo(0f, height.toFloat())
            values.forEachIndexed { i, v -> lineTo(x(i), y(v)) }
            lineTo(width.toFloat(), height.toFloat())
            close()
        }
        fillPaint.color = lineColor
        fillPaint.alpha = 36
        canvas.drawPath(fill, fillPaint)

        if (emaValues.size == values.size) {
            val ema = Path().apply {
                emaValues.forEachIndexed { i, v ->
                    if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v))
                }
            }
            canvas.drawPath(ema, emaPaint)
        }
        val line = Path().apply {
            values.forEachIndexed { i, v ->
                if (i == 0) moveTo(x(i), y(v)) else lineTo(x(i), y(v))
            }
        }
        linePaint.color = lineColor
        canvas.drawPath(line, linePaint)
        dotPaint.color = lineColor
        canvas.drawCircle(width - 4f, y(values.last()), 5f, dotPaint)
    }
}

/** Live scan animation — upor-niche ghora glowing scan line. */
class ScanLineView(context: Context) : View(context) {
    private var fraction = 0f
    private var animator: ValueAnimator? = null
    private val gridPaint = Paint().apply { color = AndroidColor.parseColor("#243650") }
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#00E6A8")
        strokeWidth = 5f
        style = Paint.Style.STROKE
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#00E6A8")
        alpha = 60
        strokeWidth = 18f
        style = Paint.Style.STROKE
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 900
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                fraction = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        repeat(4) { g ->
            val gy = height * (g + 1) / 5f
            canvas.drawLine(0f, gy, width.toFloat(), gy, gridPaint)
        }
        repeat(5) { g ->
            val gx = width * (g + 1) / 6f
            canvas.drawLine(gx, 0f, gx, height.toFloat(), gridPaint)
        }
        val y = 6f + fraction * (height - 12f)
        canvas.drawLine(0f, y, width.toFloat(), y, glowPaint)
        canvas.drawLine(0f, y, width.toFloat(), y, linePaint)
    }
}

/** Icon-er charpashe candle countdown ring + baki second. */
class CountdownRingView(context: Context) : View(context) {
    var candleSeconds: Long = 60
    var ringColor: Int = AndroidColor.parseColor("#00E6A8")
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 7f
        color = AndroidColor.parseColor("#243650")
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 7f
        strokeCap = Paint.Cap.ROUND
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.WHITE
        textAlign = Paint.Align.CENTER
        typeface = android.graphics.Typeface.DEFAULT_BOLD
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val inset = 8f
        val rect = android.graphics.RectF(
            inset, inset, width - inset, height - inset
        )
        canvas.drawArc(rect, 0f, 360f, false, bgPaint)
        val nowSec = System.currentTimeMillis() / 1000
        val tf = candleSeconds.coerceAtLeast(1)
        val elapsed = (nowSec % tf).toFloat()
        val remaining = (tf - (nowSec % tf)).toInt()
        val fraction = elapsed / tf
        arcPaint.color = ringColor
        canvas.drawArc(rect, -90f, fraction * 360f, false, arcPaint)
        textPaint.textSize = height * 0.20f
        canvas.drawText(
            "${remaining}s", width / 2f,
            height - height * 0.04f, textPaint
        )
        postInvalidateDelayed(500)
    }
}

private enum class OverlayUiState { COLLAPSED, PAGE, SCANNING, VERDICT, ERROR }

/**
 * v2.2 iPhone moto toggle logic (pure, unit test ache):
 * gol icon tap -> page, page-er uporer button -> gol icon,
 * abar tap -> abar page. Drag kore ✕-te chere dile bondho —
 * drag tap hisabe gonno hobe na (10dp threshold service-e).
 */
object OverlayToggle {
    /** Icon tap korle page khulbe; scanning-e tap-e kichu hobe na. */
    fun onIconTap(expanded: Boolean, scanning: Boolean): Boolean =
        if (scanning) expanded else true

    /** Page-er uporer button: sobsomoy gol icon-e fire jabe. */
    fun onCollapseButton(): Boolean = false

    /** Tap vs drag: 10dp-er beshi sorle drag, tap na. */
    fun isDrag(dxPx: Float, dyPx: Float, thresholdPx: Int): Boolean =
        kotlin.math.abs(dxPx) > thresholdPx ||
            kotlin.math.abs(dyPx) > thresholdPx
}

/** v8.5 permission dhore rakha policy (pure, unit test ache). */
object CapturePermissionPolicy {
    const val MAX_CONSECUTIVE_FAILS = 3
    const val AUTO_REQUEST_THROTTLE_MS = 60_000L
    const val FRAME_KEEP_MS = 400L
    /** Ek-dui bar frame miss hole permission chharbe na. */
    fun shouldRelease(consecutiveFails: Int): Boolean =
        consecutiveFails >= MAX_CONSECUTIVE_FAILS
    /** Sesh hole auto abar chaibe, kintu minute-e ekbar-er beshi na,
     *  ar user live-only chaile chaibe na. */
    fun shouldAutoRequest(
        lastRequestMs: Long, nowMs: Long, liveOnly: Boolean,
        serviceStopping: Boolean = false
    ): Boolean = !liveOnly && !serviceStopping &&
        nowMs - lastRequestMs >= AUTO_REQUEST_THROTTLE_MS
    /** Frame memory-te taja rakha (VD active + chart auto connect). */
    fun shouldKeepFrame(lastKeptMs: Long, nowMs: Long): Boolean =
        nowMs - lastKeptMs >= FRAME_KEEP_MS
}

/**
 * Floating scan icon — Quotex app-er upore vase.
 * GURU emblem bubble-e tap / SCAN chap dile live scan kore
 * UPOR (CALL) / NICHE (PUT) / WAIT verdict card dekhay.
 * Niche drag kore ✕ target-e chere dile ba card-er ✕ chaple bondho.
 * Ager bubble/pill/mini-card, sparkline, metrics, prev/next, Open — shob ache.
 */
class FloatingBotService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var windowManager: WindowManager? = null
    private var rootContainer: FrameLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var closeTarget: FrameLayout? = null
    private var closeTargetParams: WindowManager.LayoutParams? = null
    private var uiState = OverlayUiState.COLLAPSED
    private var lastAnalysis: QuotexAnalysis? = null
    private var scanError: String? = null
    private var scanJob: Job? = null
    private var countdownJob: Job? = null
    private var countdownText: TextView? = null
    private var lastVerdictRebuildMs = 0L
    private var nearCloseTarget = false
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var lastChart: ScreenChartAnalysis? = null
    private var lastCombined: CombinedVerdict? = null
    private var lockedSignal: com.example.data.LockedSignal? = null
    private var chartScanNote: String? = null
    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private var autoScanJob: Job? = null
    private var observeStarted = false
    private var scanModeScreenshot = false
    private var autoScanSilent = false
    private var lastBestAlertMinute = -1L
    private var lastStrongAlertKey = ""
    private var lastStrongAlertMs = 0L
    private var prevUiState: OverlayUiState? = null
    private var releasingCapture = false
    // v2.9: permission deyar por Quotex-e ferot gelei chart scan —
    // age permission diye ferot eleo purano live-only SELL card-i
    // thakto, user mone korto permission kaj kore nai.
    private var pendingScanAfterPermission = false
    // v2.3: static screen-e notun frame na ele acquireLatestImage null
    // dey — tai capture chaile listener diye frame dhore rakhi.
    @Volatile private var captureWanted = false
    @Volatile private var latestFrame: Bitmap? = null
    @Volatile private var latestFrameAtMs = 0L
    // v8.5: permission bar bar sesh — ekbar frame miss-ei chharbo na
    private var consecutiveCaptureFails = 0
    private var lastAutoPermissionRequestMs = 0L
    // v8.5: icon off korle permission/scan-o off — auto Allow chaibe na
    @Volatile private var serviceStopping = false
    // v8.8 auto Win/Loss: due pending check loop + sesh auto
    // result-er chhoto card line ("Sesh: ✅ Win SOL/USD")
    private var autoResultJob: Job? = null
    private val autoResultAttempts = mutableMapOf<String, Int>()
    private var lastAutoResultText: String? = null
    // v9.0: session lock toast ekbar-i (proti 500ms-e na)
    private var lastLockToastReason: String? = null
    // v9.5: proti 15s auto scan + trade sesher 7s age scan
    private var lastAutoScanAtMs = 0L
    private var tradeEndScanAtMs = 0L
    private var suppressScanUntilMs = 0L
    private var sessionCacheAtMs = 0L
    private var sessionCache: com.example.data.V89.SessionState? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        BotStateHolder.ensureInitialized(this)
        createNotificationChannel()
        startForegroundWithType(mediaProjection = false)
        BotStateHolder.setOverlayRunning(true)
        if (BotStateHolder.settings.value.displayMode ==
            OverlayDisplayMode.EXPANDED
        ) {
            uiState = OverlayUiState.PAGE
        }
        lastAnalysis = BotStateHolder.quotexAnalysis.value
        // v8.8: ager auto result thakle card line-e dekhabe
        lastAutoResultText = runCatching {
            com.example.data.JournalAutoResult.cardLine(
                com.example.data.JournalAutoResult.lastAutoEntry(
                    com.example.data.JournalStore(this).load()
                )
            )
        }.getOrNull()
        ensureOverlayWindow()
    }

    /** Window na thakle banay (permission pore grant holeo kaj korbe). */
    private fun ensureOverlayWindow() {
        if (!Settings.canDrawOverlays(this)) return
        if (rootContainer == null) createOverlayWindow()
        if (!observeStarted) {
            observeStarted = true
            observeState()
            startAutoScanLoop()
            // v8.8: floating cholle expiry seshe pending entry
            // bot nijei Win/Loss mark kore show korbe
            startAutoResultLoop()
            // Nijer app foreground-e (PIN screen shoho) widget hide,
            // Quotex/onno app-e gele abar show
            scope.launch {
                BotStateHolder.appInForeground.collect { foreground ->
                    applyOverlayVisibility(foreground)
                    if (!foreground && pendingScanAfterPermission &&
                        mediaProjection != null
                    ) {
                        pendingScanAfterPermission = false
                        // Quotex chart samne ashar ektu somoy diye
                        // chart shoho notun scan — purano direction
                        // atke thakbe na.
                        scope.launch {
                            delay(700)
                            if (!BotStateHolder.appInForeground.value) {
                                startScan()
                            }
                        }
                    }
                }
            }
        }
        applyOverlayVisibility(BotStateHolder.appInForeground.value)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            serviceStopping = true
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == ACTION_CAPTURE_PERMISSION) {
            val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
            val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
            } else {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(EXTRA_RESULT_DATA)
            }
            if (resultCode != 0 && data != null) {
                setupScreenCapture(resultCode, data)
            }
        }
        // Overlay permission pore grant hoye service abar start hole
        // window jeno toiri hoy (age sudhu onCreate-e hoto).
        ensureOverlayWindow()
        return START_STICKY
    }

    private fun startForegroundWithType(mediaProjection: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                type = if (mediaProjection) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                } else {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                }
            } else if (!mediaProjection) {
                type = 0
            }
            if (type == 0) {
                startForeground(NOTIFICATION_ID, buildNotification())
            } else {
                startForeground(NOTIFICATION_ID, buildNotification(), type)
            }
        } else {
            startForeground(NOTIFICATION_ID, buildNotification())
        }
    }

    /**
     * User app theke permission dile screen capture setup hoy.
     * Frame sudhu SCAN tap-e neya hoy, save/upload hoy na.
     */
    private fun setupScreenCapture(resultCode: Int, data: Intent) {
        try {
            releaseScreenCapture()
            // Android 14+: getMediaProjection-er age mediaProjection
            // type shoho foreground service thakte hobe.
            startForegroundWithType(mediaProjection = true)
            val manager = getSystemService(MediaProjectionManager::class.java)
            val projection = manager.getMediaProjection(resultCode, data)
            mediaProjection = projection
            projection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    // v8.6 fix: purano projection-er onStop deri kore
                    // ele notun projection chhere dibe na — identity
                    // mile na hole ei callback purano, ignore.
                    if (mediaProjection !== projection) return
                    // Token sesh/stop hole permission abar lagbe —
                    // porer SCAN-e app khule Allow chaibe, chupchap fail na.
                    val wasReleasing = releasingCapture || serviceStopping
                    if (!wasReleasing) {
                        chartScanNote =
                            "📷 Chart permission sesh — Allow Dao chap dao"
                    }
                    releaseScreenCapture(stopProjection = false)
                    BotStateHolder.setScreenCaptureReady(false)
                    rebuildContent(currentSnapshot())
                    // v8.5: sesh hole auto abar Allow chaibe (throttle
                    // shoho) — user-ke app khuje ber korte hobe na.
                    // Android-er niyome Start now chap user-kei dite
                    // hobe, permission nije nije deya jay na.
                    if (!wasReleasing && CapturePermissionPolicy
                            .shouldAutoRequest(
                                lastAutoPermissionRequestMs,
                                System.currentTimeMillis(),
                                BotStateHolder.liveOnlyScanAllowed.value
                            )
                    ) {
                        lastAutoPermissionRequestMs =
                            System.currentTimeMillis()
                        Handler(Looper.getMainLooper()).postDelayed({
                            // v8.6: icon off hoye gele delayed guide
                            // khulbe na
                            if (!serviceStopping &&
                                mediaProjection == null &&
                                !BotStateHolder.liveOnlyScanAllowed.value
                            ) openPermissionGuide()
                        }, 600)
                    }
                }
            }, Handler(Looper.getMainLooper()))
            val metrics = resources.displayMetrics
            val width = metrics.widthPixels
            val height = metrics.heightPixels
            val reader = ImageReader.newInstance(
                width, height, PixelFormat.RGBA_8888, 2
            )
            imageReader = reader
            reader.setOnImageAvailableListener({ r ->
                // v8.5: frame taja rakho (400ms por por) — VirtualDisplay
                // active thake, permission idle-e sesh hoy na, chart-e
                // duklei auto connect-er frame ready thake. Frame sudhu
                // memory-te, save/upload hoy na.
                if (!captureWanted && !CapturePermissionPolicy
                        .shouldKeepFrame(
                            latestFrameAtMs, System.currentTimeMillis()
                        )
                ) {
                    try { r.acquireLatestImage()?.close() } catch (_: Exception) {}
                    return@setOnImageAvailableListener
                }
                val image = try { r.acquireLatestImage() } catch (_: Exception) { null }
                    ?: return@setOnImageAvailableListener
                try {
                    val bmp = imageToBitmap(image)
                    if (bmp != null) {
                        val old = latestFrame
                        latestFrame = bmp
                        latestFrameAtMs = System.currentTimeMillis()
                        if (old != null && old !== bmp) old.recycle()
                    }
                } finally {
                    image.close()
                }
            }, Handler(Looper.getMainLooper()))
            virtualDisplay = projection.createVirtualDisplay(
                "GURUQuantChartScan",
                width, height, metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface, null, Handler(Looper.getMainLooper())
            )
            consecutiveCaptureFails = 0
            BotStateHolder.setScreenCaptureReady(true)
            // v2.9: permission paoa geche — purano "permission nai"
            // note muche felo, Quotex-e ferot gelei chart scan hobe.
            chartScanNote = null
            pendingScanAfterPermission = true
            // v8.5: chart-e thaka obosthay permission ele auto scan —
            // app-e ferot jawar opekkha na.
            if (!BotStateHolder.appInForeground.value) {
                pendingScanAfterPermission = false
                scope.launch {
                    delay(700)
                    if (!BotStateHolder.appInForeground.value &&
                        mediaProjection != null
                    ) startScan()
                }
            }
        } catch (e: Exception) {
            releaseScreenCapture()
            BotStateHolder.setScreenCaptureReady(false)
            chartScanNote = "Chart scan permission setup holo na: ${e.message}"
            rebuildContent(currentSnapshot())
        }
    }

    private fun releaseScreenCapture(stopProjection: Boolean = true) {
        if (releasingCapture) return
        releasingCapture = true
        try {
            try { virtualDisplay?.release() } catch (_: Exception) {}
            try { imageReader?.close() } catch (_: Exception) {}
            if (stopProjection) {
                try { mediaProjection?.stop() } catch (_: Exception) {}
            }
            virtualDisplay = null
            imageReader = null
            mediaProjection = null
            captureWanted = false
            latestFrame?.recycle()
            latestFrame = null
            latestFrameAtMs = 0L
        } finally {
            releasingCapture = false
        }
    }

    /**
     * SCAN chaple chart-scan permission na thakle app khule boro
     * Allow button shoho permission guide dekhay.
     */
    private fun openPermissionGuide() {
        // v8.6: icon off/service bondho hole Allow guide khulbe na
        if (serviceStopping) return
        BotStateHolder.requestOverlayPermissionGuide()
        try {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .putExtra(MainActivity.EXTRA_OPEN_OVERLAY_PERMISSION, true)
                    .addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
            )
        } catch (_: Exception) {
            // Activity khola na gele card-e honest note thakbe.
            uiState = OverlayUiState.ERROR
            scanError = "Chart scan permission nai. GURU Quant Bot app khule " +
                "Overlay tab theke 'Chart Scan Permission: Allow Dao' chap dao."
            rebuildContent(currentSnapshot())
        }
    }

    private fun imageToBitmap(image: android.media.Image): Bitmap? {
        return try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width
            val bitmap = Bitmap.createBitmap(
                image.width + rowPadding / pixelStride,
                image.height, Bitmap.Config.ARGB_8888
            )
            bitmap.copyPixelsFromBuffer(buffer)
            val cropped = Bitmap.createBitmap(
                bitmap, 0, 0, image.width, image.height
            )
            if (cropped !== bitmap) bitmap.recycle()
            cropped
        } catch (_: Exception) {
            null
        }
    }

    /** Ekta frame capture kore bitmap — memory-tei thake, save hoy na. */
    private suspend fun captureFrameBitmap(): Bitmap? {
        val reader = imageReader ?: return null
        val requestAt = System.currentTimeMillis()
        captureWanted = true
        // Nijer bubble/card jeno capture-e na ashe; hide hole screen
        // bodlay bole notun frame ashe (static chart-eo).
        rootContainer?.visibility = View.INVISIBLE
        try {
            repeat(20) {
                val frame = latestFrame
                if (frame != null && latestFrameAtMs >= requestAt) {
                    return frame.copy(Bitmap.Config.ARGB_8888, false)
                }
                // Listener miss korle direct acquire chesta
                val image = try {
                    reader.acquireLatestImage()
                } catch (_: Exception) {
                    null
                }
                if (image != null) {
                    try {
                        val bmp = imageToBitmap(image)
                        if (bmp != null) return bmp
                    } finally {
                        image.close()
                    }
                }
                delay(130)
            }
            // v3.0: purano frame diye verdict na — honest fail,
            // live data diye scan hobe, note-e karon thakbe.
            return null
        } finally {
            captureWanted = false
            rootContainer?.visibility = View.VISIBLE
        }
    }

    private suspend fun ocrText(bitmap: Bitmap): String =
        suspendCancellableCoroutine { cont ->
            val recognizer =
                TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { result ->
                    recognizer.close()
                    if (cont.isActive) cont.resume(result.text)
                }
                .addOnFailureListener {
                    recognizer.close()
                    if (cont.isActive) cont.resume("")
                }
        }

    /**
     * Screen-er pura chart scan: candle rong/trend + OCR pair/timeframe.
     * Permission na thakle ba fail hole null + honest note.
     */
    private suspend fun scanScreenChart(): ScreenChartAnalysis? {
        if (mediaProjection == null || imageReader == null) {
            chartScanNote =
                "📷 Chart permission nai — ekhane chap diye Allow dao, " +
                    "na hole sudhu live data (chart-er buy/sell candle pora hobe na)"
            return null
        }
        var bitmap = captureFrameBitmap()
        if (bitmap == null) {
            // v8.5: ekbar frame miss manei permission sesh na —
            // static chart-e frame derite ashte pare. Abar chesta,
            // tarporo na ele fail count; 3 bar por por fail holei
            // permission chharbo + auto Allow chaibo. Age ekbarei
            // chere dito bole bar bar Allow chaite hoto.
            delay(500)
            bitmap = captureFrameBitmap()
        }
        if (bitmap == null) {
            consecutiveCaptureFails++
            if (CapturePermissionPolicy.shouldRelease(
                    consecutiveCaptureFails
                )
            ) {
                releaseScreenCapture()
                BotStateHolder.setScreenCaptureReady(false)
                chartScanNote =
                    "📷 Chart permission sesh — Allow Dao chap dao"
                if (CapturePermissionPolicy.shouldAutoRequest(
                        lastAutoPermissionRequestMs,
                        System.currentTimeMillis(),
                        BotStateHolder.liveOnlyScanAllowed.value,
                        serviceStopping
                    )
                ) {
                    lastAutoPermissionRequestMs =
                        System.currentTimeMillis()
                    openPermissionGuide()
                }
            } else {
                chartScanNote =
                    "📷 Chart frame asheni — abar SCAN chap dao " +
                        "(permission ache)"
            }
            return null
        }
        consecutiveCaptureFails = 0
        return try {
            val scaled = Bitmap.createScaledBitmap(
                bitmap, 540, (540f * bitmap.height / bitmap.width).toInt(), true
            )
            val pixels = IntArray(scaled.width * scaled.height)
            scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
            val pixelResult = withContext(Dispatchers.Default) {
                ChartPixelAnalyzer.analyzePixels(pixels, scaled.width, scaled.height)
            }
            // Quotex pair header upore chhoto lekha — uporer ongsho
            // boro kore alada OCR, full screen OCR-er sathe miliye.
            val topH = (bitmap.height * 0.30f).toInt().coerceAtLeast(1)
            val topCrop = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, topH)
            val topBig = Bitmap.createScaledBitmap(
                topCrop, bitmap.width * 2, topH * 2, true
            )
            val text = ocrText(topBig) + "\n" + ocrText(bitmap)
            if (topBig !== topCrop) topBig.recycle()
            topCrop.recycle()
            val result = if (text.isNotBlank()) {
                ChartPixelAnalyzer.parseOcr(text, pixelResult)
            } else {
                pixelResult
            }
            // Auto Screenshot Journal (default off): toggle on thakle
            // chhoto thumbnail phone-ei save, upload hoy na.
            if (BotStateHolder.settings.value.autoScreenshotJournal) {
                runCatching {
                    val dir = java.io.File(filesDir, "journal_shots")
                        .apply { mkdirs() }
                    val file = java.io.File(
                        dir, "scan-${System.currentTimeMillis()}.jpg"
                    )
                    java.io.FileOutputStream(file).use { out ->
                        scaled.compress(
                            Bitmap.CompressFormat.JPEG, 70, out
                        )
                    }
                    BotStateHolder.setLastScanScreenshotPath(file.absolutePath)
                }
            }
            if (scaled !== bitmap) scaled.recycle()
            chartScanNote = null
            result
        } catch (e: Exception) {
            chartScanNote =
                "Chart scan fail holo (${e.message}) — sudhu live data diye analysis."
            null
        } finally {
            bitmap.recycle()
        }
    }

    override fun onDestroy() {
        // Icon off = chart permission + scan shob off
        serviceStopping = true
        scanJob?.cancel()
        countdownJob?.cancel()
        releaseScreenCapture()
        BotStateHolder.setScreenCaptureReady(false)
        autoScanJob?.cancel()
        try { textToSpeech?.stop(); textToSpeech?.shutdown() } catch (_: Exception) {}
        textToSpeech = null
        removeOverlayWindow()
        BotStateHolder.setOverlayRunning(false)
        scope.cancel()
        super.onDestroy()
    }

    // ---------- Notification ----------
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID, "Floating Scan Icon", NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Quotex-er upore floating scan icon controls"
        }
        getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, FloatingBotService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("GURU Quant Bot · Scan Icon ON")
            .setContentText("Quotex khule floating icon-e SCAN chap dao — upor naki niche bolbe.")
            .setContentIntent(openIntent)
            .addAction(0, "Bondho Koro", stopIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    // ---------- Overlay window ----------
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
    private fun screenWidth(): Int = resources.displayMetrics.widthPixels
    private fun screenHeight(): Int = resources.displayMetrics.heightPixels

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        }

    private fun createOverlayWindow() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = screenWidth() - dp(104)
            y = dp(160)
        }
        rootContainer = createDraggableRoot()
        try {
            windowManager?.addView(rootContainer, layoutParams)
        } catch (_: Exception) {
            stopSelf()
            return
        }
        createCloseTarget()
    }

    /** Niche drag korle je ✕ target dekhay — otar upore chere dile bondho. */
    private fun createCloseTarget() {
        val size = dp(76)
        val target = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(size, size)
            visibility = View.GONE
        }
        val circle = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(AndroidColor.parseColor("#2A1420"))
                setStroke(dp(2), AndroidColor.parseColor("#FF5470"))
            }
        }
        val cross = label("✕", 30f, "#FF8FA3", bold = true).apply {
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        circle.addView(cross)
        target.addView(circle)
        val hint = label("Bondho", 10f, "#FF8FA3", bold = true).apply {
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            )
        }
        target.addView(hint)
        closeTarget = target
        closeTargetParams = WindowManager.LayoutParams(
            size, size, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dp(44)
        }
        try {
            windowManager?.addView(target, closeTargetParams)
        } catch (_: Exception) {
            closeTarget = null
        }
    }

    private fun setCloseTargetVisible(visible: Boolean) {
        closeTarget?.visibility = if (visible) View.VISIBLE else View.GONE
        if (!visible) {
            nearCloseTarget = false
            closeTarget?.scaleX = 1f
            closeTarget?.scaleY = 1f
        }
    }

    private fun updateCloseTargetHighlight(rawX: Float, rawY: Float) {
        val cx = screenWidth() / 2f
        val cy = screenHeight() - dp(44) - dp(38)
        nearCloseTarget = hypot(rawX - cx, rawY - cy) < dp(95)
        val scale = if (nearCloseTarget) 1.25f else 1f
        closeTarget?.scaleX = scale
        closeTarget?.scaleY = scale
    }

    private fun removeOverlayWindow() {
        try {
            rootContainer?.let { windowManager?.removeView(it) }
        } catch (_: Exception) {
        }
        try {
            closeTarget?.let { windowManager?.removeView(it) }
        } catch (_: Exception) {
        }
        rootContainer = null
        closeTarget = null
    }

    private fun observeState() {
        scope.launch {
            combine(
                BotStateHolder.settings,
                BotStateHolder.snapshots,
                BotStateHolder.quotexAnalysis
            ) { settings, snapshots, analysis ->
                Triple(settings, snapshots, analysis)
            }.collect { (settings, snapshots, analysis) ->
                if (analysis != null) lastAnalysis = analysis
                if (uiState == OverlayUiState.SCANNING) return@collect
                if (uiState == OverlayUiState.VERDICT &&
                    System.currentTimeMillis() - lastVerdictRebuildMs < 5000
                ) {
                    return@collect
                }
                rebuildContent(snapshots[settings.selectedPair])
            }
        }
    }

    private fun currentSnapshot(): QuantSnapshot? =
        BotStateHolder.snapshots.value[BotStateHolder.settings.value.selectedPair]

    private fun applyOverlayVisibility(appForeground: Boolean) {
        rootContainer?.visibility =
            if (appForeground) View.GONE else View.VISIBLE
        if (appForeground) setCloseTargetVisible(false)
    }

    private fun rebuildContent(snapshot: QuantSnapshot?) {
        val container = rootContainer ?: return
        val settings = BotStateHolder.settings.value
        container.alpha = settings.bubbleOpacity.coerceIn(0.35f, 1f)
        countdownJob?.cancel()
        countdownText = null
        // Card jeno Quotex Buy/Sell button-er jayga (screen-er niche)
        // dhake na fele: verdict/scanning obosthay uporer dike rakho
        layoutParams?.let { params ->
            val maxY = when {
                uiState == OverlayUiState.VERDICT ->
                    screenHeight() - dp(280)
                uiState == OverlayUiState.SCANNING ->
                    screenHeight() - dp(300)
                else -> screenHeight() - dp(160)
            }
            params.y = params.y.coerceIn(dp(24), maxOf(dp(24), maxY))
            // v1.6 fix: age x screenWidth-120dp porjonto jete parto,
            // kintu card 176-292dp — tai dan diker button kata porto.
            // Ekhon card-er asol width onujayi clamp, card kokhono
            // screen-er baire jabe na.
            val cardWidthDp = when {
                uiState == OverlayUiState.VERDICT ||
                    uiState == OverlayUiState.PAGE -> 150
                uiState == OverlayUiState.SCANNING -> 160
                uiState == OverlayUiState.ERROR -> 205
                settings.displayMode == OverlayDisplayMode.PILL -> 300
                else -> 70
            }
            val scaledWidth = (cardWidthDp * settings.bubbleScale).toInt()
                .coerceIn(140, 380)
            params.x = params.x.coerceIn(
                dp(4), maxOf(dp(4), screenWidth() - dp(scaledWidth) - dp(4))
            )
        }
        val view = when (uiState) {
            OverlayUiState.SCANNING -> buildScanningCard()
            // v2.2 compact page: sudhu BUY/SELL/CENTER + Score + Sure%
            OverlayUiState.VERDICT, OverlayUiState.PAGE ->
                buildCompactPage(snapshot)
            OverlayUiState.ERROR -> buildErrorCard()
            // v2.2: collapsed = sudhu chhoto gol masked icon.
            // Tap korle compact page khulbe, page-er uporer button-e
            // abar gol icon. Pill style chaile pill thakbe.
            OverlayUiState.COLLAPSED -> when (settings.displayMode) {
                OverlayDisplayMode.PILL -> buildPillView(snapshot)
                else -> buildGolIcon(snapshot)
            }
        }
        container.removeAllViews()
        container.addView(view)
        // iPhone moto smooth expand/collapse: state bodlale chhoto
        // scale+alpha animation, jank na.
        if (prevUiState != null && prevUiState != uiState) {
            view.alpha = 0.55f
            view.scaleX = 0.86f
            view.scaleY = 0.86f
            view.animate().alpha(1f).scaleX(1f).scaleY(1f)
                .setDuration(180).start()
        }
        prevUiState = uiState
        applyOverlayVisibility(BotStateHolder.appInForeground.value)
        try {
            windowManager?.updateViewLayout(container, layoutParams)
        } catch (_: Exception) {
        }
    }

    // ---------- Live scan ----------
    /**
     * SCAN chap = samner chart automatic scan. Chart-scan permission
     * na thakle (ar user live-only na chaile) app khule boro Allow
     * button shoho guide dekhay — chupchap live-only hoye jay na.
     * Auto-scan permission chara app khulbe na, sudhu skip korbe.
     */
    private fun startScan(
        fromAutoScan: Boolean = false,
        manualOverride: Boolean = false,
        screenshotOnly: Boolean = false
    ) {
        if (uiState == OverlayUiState.SCANNING) return
        // v2.7: silent auto-scan-e uiState COLLAPSED thake bole
        // ager scan cholte thakle notun scan overlap korte parto —
        // purano result pore eshe notun direction dhaka dito.
        if (scanJob?.isActive == true) return
        // Nijer app-e thakle scan na (widget-o hide thake)
        if (BotStateHolder.appInForeground.value) return
        // Screenshot analysis-e permission lagbei — na thakle honest
        // guide, live data diye fake screenshot result na.
        if (screenshotOnly && mediaProjection == null) {
            openPermissionGuide()
            return
        }
        if (mediaProjection == null &&
            !BotStateHolder.liveOnlyScanAllowed.value &&
            !fromAutoScan && !manualOverride
        ) {
            // Manual SCAN: permission guide. Auto-scan: proti minute-e
            // dialog spam na kore live-data diye scan, card-e honest
            // note thakbe chart pora hoyni.
            openPermissionGuide()
            return
        }
        // v10.0 plan gate: code/admin hole unlimited; na hole
        // daily 6ta free manual scan. Auto-scan free-te cholbe na
        // (15 second por por scan-e 6ta ek minute-e sesh hoto) —
        // free user nije SCAN chaple count hobe.
        val accessManager = com.example.data.AccessManager(this)
        if (!accessManager.hasUnlimitedScan(this)) {
            if (fromAutoScan) return
            if (!accessManager.tryConsumeFreeScan()) {
                scanError = "Aajker 6ta free scan sesh. " +
                    "Admin Zihad-er kach theke code nao: " +
                    "7 din 200 taka / 30 din 600 taka / " +
                    "Lifetime 1000 taka. Code app-er Engine tab-e " +
                    "bosale unlimited scan hobe. Ba Engine tab-e 2ta ad " +
                    "dekhle +2 scan. Kal abar 6ta free."
                uiState = OverlayUiState.ERROR
                rebuildContent(currentSnapshot())
                return
            }
            Toast.makeText(
                this,
                "🆓 Free scan: aaj aro " +
                    "${accessManager.freeScansLeftToday()}ta baki",
                Toast.LENGTH_SHORT
            ).show()
        }
        if (fromAutoScan) lastAutoScanAtMs = System.currentTimeMillis()
        scanModeScreenshot = screenshotOnly
        // Gol icon bondho obosthay auto-scan chupchap hobe — page
        // nije nije khulbe na, icon-er ring rong-e result bujhbe.
        autoScanSilent = fromAutoScan &&
            uiState == OverlayUiState.COLLAPSED
        if (!autoScanSilent) {
            uiState = OverlayUiState.SCANNING
            scanError = null
            rebuildContent(currentSnapshot())
        }
        scanJob = scope.launch {
            // v1.8 fast scan: kono artificial wait nai — chart scan
            // sesh holei live data, result elei card update.
            // v1.9 manual pair/server change: screen chart onno
            // pair-er hote pare, tai OCR auto-switch cholbe na —
            // user-er bachai kora pair/server diyei live scan.
            // Na hole ◀ ▶ chaplei screen pair-e fire jeto.
            val chart = if (manualOverride) null else scanScreenChart()
            if (screenshotOnly && chart == null) {
                // Screenshot neya gelo na — live-only diye screenshot
                // result sajano hobe na, honest error + Allow guide.
                scanError = (chartScanNote ?: "Screenshot neya gelo na.") +
                    " 📸 button-er jonno chart scan permission Allow lagbe."
                uiState = OverlayUiState.ERROR
                rebuildContent(currentSnapshot())
                return@launch
            }
            lastChart = chart
            if (manualOverride) {
                chartScanNote = "Manual pair/server — live data scan"
            } else {
                // v1.8: OCR-e pair/expiry/OTC dhora porle bot-er
                // pair + server auto change, tarpor oi server-er
                // data diye signal. Pair na mille ager pair,
                // card-e honest note.
                val beforeAsset =
                    BotStateHolder.settings.value.quotexAsset
                BotStateHolder.applyScreenDetection(chart)
                val after = BotStateHolder.settings.value
                if (chart?.detectedAsset != null &&
                    !autoScanSilent
                ) {
                    // OCR pair detect hole page-e pair/server bodle
                    // jabe + toast-e clear dekhabe. Detect na hole
                    // ager pair-i thakbe, fake change na.
                    val serverName =
                        com.example.data.ServerAutoSelector
                            .serverLabelFor(
                                after.quotexAsset, after.selectedServer
                            )
                    Toast.makeText(
                        this@FloatingBotService,
                        "📷 Pair detect: ${after.quotexAsset.label}" +
                            (if (after.quotexIsOtc) " OTC" else " Live") +
                            " · Server: $serverName" +
                            if (beforeAsset != after.quotexAsset)
                                " (auto change)" else "",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            // Scanning card-e notun pair/server dekhabe
            if (isActive && !autoScanSilent) {
                rebuildContent(currentSnapshot())
            }
            // 2) Live market data + full indicator engine
            val result = runCatching {
                BotStateHolder.analyzeQuotexNow()
            }
            if (!isActive) return@launch
            result.onSuccess { analysis ->
                lastAnalysis = analysis
                lastCombined = combineVerdict(
                    analysis, chart,
                    highSureMode = BotStateHolder.settings.value.highSureMode,
                    highSureThreshold = BotStateHolder.settings.value.highSureThreshold,
                    strongSignalMode = BotStateHolder.settings.value.strongSignalMode
                )
                // v8.0 Signal Lock: ek candle-e ek strong signal lock,
                // majhe scan-e direction bodle geleo card bodlabe na
                lockedSignal = com.example.data.SignalLock.update(
                    lockedSignal,
                    analysis.asset.label,
                    lastCombined!!.signal,
                    lastCombined!!.grade,
                    lastCombined!!.combinedScore,
                    lastCombined!!.confidencePct,
                    System.currentTimeMillis() / 1000,
                    BotStateHolder.settings.value.quotexExpiry
                        .seconds.toLong(),
                    BotStateHolder.settings.value.signalLockEnabled
                )
                // v8.7: scan signal (CALL/PUT) sobsomoy journal-e
                // PENDING hisebe auto save — toggle-er upor nirbhor
                // na (age toggle OFF thakay journal 0 thakto).
                maybeAutoSaveJournal(analysis, lastCombined!!)
                // v9.4 Flip Log: candle by candle direction record
                // (BUY/CENTER/SELL sob), Engine tab-e dekha jabe
                com.example.data.FlipLog.record(
                    this@FloatingBotService,
                    analysis.asset.label +
                        if (analysis.isOtc) " OTC" else "",
                    analysis.dataSource,
                    lastCombined!!.directionSignal,
                    lastCombined!!.combinedScore,
                    lastCombined!!.confidencePct,
                    analysis.expiry.label,
                    analysis.expiry.seconds
                )
                // v9.6: aaj nao koybar counter (ek candle-e ekbar)
                if (lastCombined!!.signal != QuotexSignal.WAIT) {
                    com.example.data.NaoCounterStore.record(
                        this@FloatingBotService,
                        analysis.asset.label,
                        BotStateHolder.settings.value.quotexExpiry
                            .seconds.toLong()
                    )
                }
                // v9.5: trade nite bolle (take signal) trade
                // sesh howar 7 second age abar scan hobe
                if (lastCombined!!.signal != QuotexSignal.WAIT) {
                    val tfMs = BotStateHolder.settings.value
                        .quotexExpiry.seconds * 1000L
                    val nowMs = System.currentTimeMillis()
                    val candleEndMs = (nowMs / tfMs + 1) * tfMs
                    tradeEndScanAtMs = candleEndMs - 7_000L
                    // trade cholar majhe scan na, sesher 7s age scan, 3s-e signal
                    suppressScanUntilMs = tradeEndScanAtMs
                }
                announceVerdict(lastCombined!!, fromAutoScan)
                // Silent auto-scan-e gol icon-i thakbe, ring update hobe
                uiState = if (autoScanSilent) {
                    OverlayUiState.COLLAPSED
                } else {
                    OverlayUiState.VERDICT
                }
                lastVerdictRebuildMs = System.currentTimeMillis()
                rebuildContent(currentSnapshot())
            }.onFailure { e ->
                // Live data fail holeo chart scan result thakle honest vabe dekhai
                if (chart != null && chart.chartScore != 0) {
                    scanError = "Live server data paoa gelo na (${e.message}). " +
                        "Sudhu chart scan: ${chart.noteBangla} " +
                        "Chart score ${chart.chartScore} — " +
                        if (chart.chartScore > 0) "upor dike jhukche, kintu " +
                            "indicator chara sure signal deya hobe na."
                        else "niche dike jhukche, kintu indicator chara " +
                            "sure signal deya hobe na."
                } else {
                    scanError = e.message ?: "Live data paoa gelo na. Internet check koro."
                }
                uiState = if (autoScanSilent) {
                    OverlayUiState.COLLAPSED
                } else {
                    OverlayUiState.ERROR
                }
                rebuildContent(currentSnapshot())
            }
        }
    }

    /** 📸 Screenshot analysis: screen screenshot + OCR pair + live server. */
    private fun startScreenshotScan() {
        startScan(screenshotOnly = true)
    }

    /** Gol icon-e tap: compact page khulbe (last verdict thakle seta). */
    private fun expandPage() {
        val expanded = OverlayToggle.onIconTap(
            expanded = uiState != OverlayUiState.COLLAPSED,
            scanning = uiState == OverlayUiState.SCANNING
        )
        if (!expanded) return
        uiState = OverlayUiState.PAGE
        rebuildContent(currentSnapshot())
    }

    /**
     * v8.7 Auto Journal: card-e BUY/SELL (directionSignal) ele
     * Sure 62-er niche holeo pair/time/Sure%
     * shoho journal entry nijei PENDING save hoy — kono toggle
     * lagbe na. Screenshot sudhu Auto Screenshot Journal toggle
     * ON thakle jog hoy. CENTER/WAIT save hoy na (trade na),
     * ek-i pair+signal expiry window-te duplicate save hoy na.
     * Stake jana nai bole 0 rakha hoy, fake amount bosano hoy na.
     */
    private fun maybeAutoSaveJournal(
        analysis: QuotexAnalysis,
        combined: CombinedVerdict
    ) {
        val settings = BotStateHolder.settings.value
        runCatching {
            val store = com.example.data.JournalStore(this)
            val journal = store.load()
            val now = System.currentTimeMillis()
            if (!com.example.data.JournalAutoSave.shouldSave(
                    journal, analysis.asset.label, combined.directionSignal, now,
                    windowMs = com.example.data.JournalAutoSave
                        .windowMsForExpiry(analysis.expiry.seconds)
                )
            ) return
            val entry = com.example.data.JournalEntry(
                id = "auto-$now",
                assetLabel = analysis.asset.label,
                signalLabel = combined.directionSignal.name,
                expiryLabel = analysis.expiry.label,
                isOtc = analysis.isOtc,
                confidencePct = combined.confidencePct,
                price = analysis.price,
                payoutPct = settings.payoutPct,
                stake = 0.0,
                result = "PENDING",
                timestampMs = now,
                screenshotPath = if (settings.autoScreenshotJournal) {
                    BotStateHolder.lastScanScreenshotPath.value
                } else {
                    ""
                }
            )
            store.save(listOf(entry) + journal)
            // v8.8: notun pending-er expiry onujayi auto result
            // check schedule jagiye dao (loop ghumiye thakle-o)
            startAutoResultLoop()
            // Purano screenshot file cleanup: sesh 60 ta rekhe baki delete
            val dir = java.io.File(filesDir, "journal_shots")
            dir.listFiles()?.sortedByDescending { it.lastModified() }
                ?.drop(60)?.forEach { it.delete() }
        }
    }

    /**
     * v8.8 Auto Win/Loss loop: floating service cholle PENDING
     * entry-r expiry sesh howar ~2 second pore external real
     * price diye bot nijei Win/Loss mark kore journal-e add
     * kore, card-e chhoto line-e + toast-e show kore.
     * Battery sane: pending na thakle minute-e ekbar halka
     * check (network na), pending thakle expiry porjonto ghum.
     * Fetch fail / soman price hole backoff diye koyekbar try,
     * tarpor PENDING-i rekhe dey (fake result na) — app khulle
     * abar try hobe.
     */
    private fun startAutoResultLoop() {
        autoResultJob?.cancel()
        autoResultJob = scope.launch {
            while (isActive && !serviceStopping) {
                val waitMs = runCatching {
                    autoResultCheckOnce()
                }.getOrDefault(60_000L)
                delay(waitMs.coerceIn(1_000L, 60_000L))
            }
        }
    }

    /** Ekbar check; porer check porjonto koto ms ghumabe return. */
    private suspend fun autoResultCheckOnce(): Long {
        val store = com.example.data.JournalStore(this)
        val now = System.currentTimeMillis()
        val journal = store.load()
        // Onno jayga (app) theke auto mark hole card line update
        val line = com.example.data.JournalAutoResult.cardLine(
            com.example.data.JournalAutoResult.lastAutoEntry(journal)
        )
        if (line != lastAutoResultText) {
            lastAutoResultText = line
            if (uiState == OverlayUiState.PAGE ||
                uiState == OverlayUiState.VERDICT
            ) {
                rebuildContent(currentSnapshot())
            }
        }
        val pending = journal.filter { it.result == "PENDING" }
        if (pending.isEmpty()) return 60_000L
        // Koyekbar try koreo na hole ei session-e ar try na
        val actionable = pending.filter {
            (autoResultAttempts[it.id] ?: 0) < 4
        }
        if (actionable.isEmpty()) return 60_000L
        val due = actionable.filter {
            com.example.data.JournalAutoResult.isDue(it, now)
        }
        if (due.isEmpty()) {
            // Sorboccho kacher expiry porjonto ghum (+2s buffer)
            val nextDue = actionable.mapNotNull {
                com.example.data.JournalAutoResult.dueAtMs(it)
            }.minOrNull() ?: return 60_000L
            return (nextDue + 2_000L - now).coerceIn(1_000L, 60_000L)
        }
        val resolved = com.example.data.JournalAutoResolver
            .resolveDue(this, now)
        if (resolved.isNotEmpty()) {
            resolved.forEach { entry ->
                autoResultAttempts.remove(entry.id)
                lastAutoResultText = com.example.data
                    .JournalAutoResult.cardLine(entry)
                Toast.makeText(
                    this@FloatingBotService,
                    (com.example.data.JournalAutoResult
                        .resultLine(entry) ?: "") +
                        " — journal-e add hoice",
                    Toast.LENGTH_LONG
                ).show()
            }
            if (uiState == OverlayUiState.PAGE ||
                uiState == OverlayUiState.VERDICT
            ) {
                rebuildContent(currentSnapshot())
            }
            // Aro due thakte pare — taratari abar check
            return 3_000L
        }
        // Kichui resolve holo na (fetch fail / soman price /
        // price 0): backoff diye pore abar try, fake mark na
        due.forEach {
            autoResultAttempts[it.id] =
                (autoResultAttempts[it.id] ?: 0) + 1
        }
        val attempts = due.maxOf { autoResultAttempts[it.id] ?: 1 }
        return (10_000L shl (attempts - 1).coerceIn(0, 3))
            .coerceAtMost(60_000L)
    }

    private fun announceVerdict(combined: CombinedVerdict, fromAutoScan: Boolean = false) {
        val settings = BotStateHolder.settings.value
        // Auto-scan-e sudhu high-sure signal-ei alert (vibration/voice),
        // proti minute-e birokto korbe na. Manual scan-e strong holei.
        // v7.9 Strong Alert: shudhu A grade ashle vibration/voice,
        // ek-i pair+signal 5 minute-e repeat na (dedupe)
        // v9.2 robot sorano: grade B strong signal-eo alert
        // (candle proti ekbar, dedupe expiry onujayi) ager
        // motoi cholbe — kono toggle lagbe na.
        val robotOn = true
        val alertKey = "${lastAnalysis?.asset?.name}-" +
            "${combined.signal.name}-${combined.grade}"
        val nowAlert = System.currentTimeMillis()
        val dedupeMs = if (robotOn) {
            settings.quotexExpiry.seconds * 1000L
        } else {
            5 * 60_000L
        }
        val strong = combined.signal != QuotexSignal.WAIT &&
            (combined.grade == "A" || robotOn) &&
            !(alertKey == lastStrongAlertKey &&
                nowAlert - lastStrongAlertMs < dedupeMs)
        if (strong) {
            lastStrongAlertKey = alertKey
            lastStrongAlertMs = nowAlert
        }
        if (settings.vibrationAlert && strong) {
            try {
                val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    getSystemService(VibratorManager::class.java)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    getSystemService(Vibrator::class.java)
                }
                // v2.0: BUY/SELL alada vibration — CALL 2 chhoto,
                // PUT 3 lomba, phone na dekhei bojha jabe.
                val pattern = if (combined.signal == QuotexSignal.CALL) {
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
            } catch (_: Exception) {
            }
        }
        if (settings.voiceAnnouncement && (!fromAutoScan || strong)) {
            // Bangla Voice (v1.5): pair + direction + Sure%
            val pairName = lastAnalysis?.asset?.label
                ?.replace("/", " ") ?: ""
            // v2.4 voice-e score + entry time-o bolbe (Bangla)
            val entryVoice = com.example.data.V16Indicators.entryTimeText(
                combined.signal,
                settings.quotexExpiry.candleTf.krakenMinutes * 60L,
                System.currentTimeMillis() / 1000,
                combined.directionSignal, combined.grade
            ).replace("⏳", "").replace("✅", "")
                .replace("⏰", "").trim()
            val text = when (combined.signal) {
                QuotexSignal.CALL ->
                    "Ekhon CALL nao. $pairName upor jete pare. " +
                        "Sure ${combined.confidencePct} percent. " +
                        "Score ${combined.combinedScore}. $entryVoice."
                QuotexSignal.PUT ->
                    "Ekhon PUT nao. $pairName niche jete pare. " +
                        "Sure ${combined.confidencePct} percent. " +
                        "Score ${combined.combinedScore}. $entryVoice."
                QuotexSignal.WAIT ->
                    // v2.5: direction BUY/SELL hole seta bole, kintu
                    // Sure kom bole ekhon nite baron clear thake
                    (when (combined.directionSignal) {
                        QuotexSignal.CALL ->
                            "Direction upor, BUY dike. Kintu Sure kom, " +
                                "ekhon trade nio na. "
                        QuotexSignal.PUT ->
                            "Direction niche, SELL dike. Kintu Sure kom, " +
                                "ekhon trade nio na. "
                        QuotexSignal.WAIT ->
                            "Wait koro. Ekhon trade nio na. "
                    }) +
                        "Sure ${combined.confidencePct} percent. " +
                        "Score ${combined.combinedScore}. $entryVoice."
            }
            speak(text)
        }
    }

    private fun speak(text: String) {
        val existing = textToSpeech
        if (existing != null && ttsReady) {
            existing.speak(text, TextToSpeech.QUEUE_FLUSH, null, "guru-verdict")
            return
        }
        textToSpeech = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val tts = textToSpeech ?: return@TextToSpeech
                val bn = tts.setLanguage(Locale("bn", "BD"))
                if (bn == TextToSpeech.LANG_MISSING_DATA ||
                    bn == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    tts.setLanguage(Locale.US)
                }
                ttsReady = true
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "guru-verdict")
            }
        }
    }

    /**
     * Auto-scan v9.5: proti 15 second por por scan, ar trade
     * nite bolle trade sesh howar 7 second age scan.
     * 5s timeframe-e proti candle, 1m-e proti minute, 3m-e proti
     * 3 minute-e ekbar. Overlay shurute ekbar scan (card khali
     * na thake), manual SCAN chap dile tokhoni scan.
     * Chart permission thakle screen chart-o pore; na thakle dialog
     * spam na kore live-data diye scan, card-e honest note thake.
     * Nijer app foreground-e thakle scan hoy na.
     */
    private fun startAutoScanLoop() {
        autoScanJob?.cancel()
        autoScanJob = scope.launch {
            var lastScannedCandleStart = -1L
            var initialScanDone = false
            while (isActive) {
                delay(500)
                val settings = BotStateHolder.settings.value
                // v9.2 robot sorano: auto scan ager moto
                // sobsomoy ON — kono toggle-e bondho hobe na.
                if (BotStateHolder.appInForeground.value) continue
                // v9.2 session lock sudhu note: lock holeo auto
                // scan choltei thakbe (manual+auto), trade neya
                // na neya user-er. Lock notun hole ekbar chhoto
                // toast + card-e ek line note, spam na.
                val lockNow = sessionStateNow()
                val lockShort = lockNow?.takeIf { it.locked }
                    ?.shortReasonBangla
                if (lockShort != lastLockToastReason) {
                    lastLockToastReason = lockShort
                    if (lockShort != null) {
                        Toast.makeText(
                            this@FloatingBotService,
                            "$lockShort — auto scan cholche, " +
                                "trade neya tomar siddhanto.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                    rebuildContent(currentSnapshot())
                }
                if (!initialScanDone) {
                    initialScanDone = true
                    lastScannedCandleStart = com.example.data.SignalLock
                        .candleStart(
                            System.currentTimeMillis() / 1000,
                            settings.quotexExpiry.seconds.toLong()
                        )
                    if (uiState != OverlayUiState.SCANNING) {
                        startScan(fromAutoScan = true)
                    }
                    continue
                }
                val nowSec = System.currentTimeMillis() / 1000
                val nowMs = System.currentTimeMillis()
                // v9.5 Zihad-er notun timing: proti 15 second
                // por por auto scan, ar trade nite bolle trade
                // sesh howar 7 second age scan.
                val fifteenDue = nowMs - lastAutoScanAtMs >= 15_000L && nowMs >= suppressScanUntilMs
                val tradeEndDue = tradeEndScanAtMs in 1..nowMs
                if ((fifteenDue || tradeEndDue) &&
                    uiState != OverlayUiState.SCANNING &&
                    scanJob?.isActive != true
                ) {
                    if (tradeEndDue) tradeEndScanAtMs = 0L
                    lastScannedCandleStart = com.example.data.SignalLock
                        .candleStart(nowSec, settings.quotexExpiry.seconds.toLong())
                    startScan(fromAutoScan = true)
                    // v2.4 Best Pair Auto Alert: 15 minute por por
                    // sob pair scan kore strong signal pele janabe
                    // (real scan, fake alert na).
                    val minute = nowSec / 60L
                    if (minute % 15L == 0L &&
                        lastBestAlertMinute != minute
                    ) {
                        lastBestAlertMinute = minute
                        scope.launch { bestPairAutoAlert() }
                    }
                }
            }
        }
    }


    /** v2.4: best pair auto alert — strong signal pele toast+voice. */
    private suspend fun bestPairAutoAlert() {
        runCatching {
            val settings = BotStateHolder.settings.value
            val results = BotStateHolder.findBestPair(
                settings.quotexExpiry, settings.quotexIsOtc
            )
            val top = results.firstOrNull() ?: return
            if (top.signal == QuotexSignal.WAIT ||
                top.confidencePct < settings.highSureThreshold
            ) return
            val dir = if (top.signal == QuotexSignal.CALL) "BUY ↑" else "SELL ↓"
            val msg = "🏆 Best Pair: ${top.asset.label} $dir " +
                "Sure ${top.confidencePct}% Score ${top.score}"
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            if (settings.voiceAnnouncement) {
                speak(
                    "Best pair alert. ${top.asset.label.replace("/", " ")} " +
                        (if (top.signal == QuotexSignal.CALL) "CALL" else "PUT") +
                        ". Sure ${top.confidencePct} percent."
                )
            }
        }
    }

    /**
     * v1.9: card-er ◀ ▶ chaple pair change + sathe sathe auto
     * rescan — app khulbe na, Quotex-e thekei sob hobe.
     * Bame (◀) ager pair, dane (▶) porer pair.
     */
    private fun changePair(direction: Int) {
        if (uiState == OverlayUiState.SCANNING) return
        BotStateHolder.cycleQuotexPair(direction)
        lastChart = null
        startScan(manualOverride = true)
    }

    /**
     * v1.9: server line-e chap dile server change (crypto-te) +
     * auto rescan. Forex/gold-e server ektai — honest note card-e
     * dekhabe, rescan hobe na.
     */
    private fun changeServer() {
        if (uiState == OverlayUiState.SCANNING) return
        if (BotStateHolder.cycleServer(1)) {
            lastChart = null
            startScan(manualOverride = true)
        } else {
            // Forex/gold-e server ektai — toast-e honest note
            BotStateHolder.autoSwitchNote.value?.let { note ->
                Toast.makeText(this, note, Toast.LENGTH_SHORT).show()
            }
            rebuildContent(currentSnapshot())
        }
    }

    /** Premium chhoto ◀ ▶ button — card-er baire jabe na. */
    private fun makeCycleButton(
        text: String,
        description: String,
        onClick: () -> Unit
    ): View = TextView(this).apply {
        this.text = text
        textSize = 15f
        gravity = Gravity.CENTER
        setTextColor(AndroidColor.parseColor("#06281D"))
        setTypeface(typeface, android.graphics.Typeface.BOLD)
        background = gradientBg(
            intArrayOf(
                AndroidColor.parseColor("#00E6A8"),
                AndroidColor.parseColor("#22D3EE")
            ), 10
        )
        // v9.0 hit area boro: 22dp -> 34dp (card width ek-i)
        layoutParams = LinearLayout.LayoutParams(dp(34), dp(34))
        isClickable = true
        isFocusable = true
        contentDescription = description
        setOnClickListener { onClick() }
    }

    /**
     * ◀ Pair naam ▶ bar — bame chaple ager pair, dane chaple
     * porer pair, change holei auto scan. Compact/details duitai.
     */
    private fun buildPairCycleBar(): View {
        val settings = BotStateHolder.settings.value
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(2))
        }
        bar.addView(makeCycleButton("◀", "Ager pair") { changePair(-1) })
        bar.addView(label(
            PairCycle.shortLabel(settings.quotexAsset) +
                (if (settings.quotexIsOtc) " OTC" else " Live"),
            9f, "#F1F5FB", bold = true
        ).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
        })
        bar.addView(makeCycleButton("▶", "Porer pair") { changePair(1) })
        return bar
    }

    /**
     * Server line — chap dile server change (crypto-te ⟳ chinno).
     * Settings theke naam, tai change-er sathe sathe update hoy.
     */
    private fun buildServerLine(textSizeSp: Float = 9f): View {
        val settings = BotStateHolder.settings.value
        return label(
            ServerCycle.serverLine(
                settings.quotexAsset,
                settings.selectedServer,
                settings.manualServerPin,
                // v8.6: scan-e je source data diyeche card-e sei
                // naam-i (TwelveData/biquote/Yahoo) — age sobsomoy
                // "Yahoo Finance Live" dekhaito
                actualDataSource = lastAnalysis?.takeIf {
                    it.asset == settings.quotexAsset
                }?.dataSource
            ),
            textSizeSp, "#38BDF8", bold = true
        ).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(dp(4), dp(8), dp(4), dp(8)) // v9.0 hit area
            background = roundedBg("#0C2E44", 7)
            isClickable = true
            isFocusable = true
            contentDescription =
                "Server change korte chap dao"
            setOnClickListener { changeServer() }
        }
    }

    /** Page-er uporer button: abar chhoto gol icon hoye jabe. */
    private fun collapse() {
        scanJob?.cancel()
        autoScanSilent = false
        uiState = OverlayUiState.COLLAPSED
        rebuildContent(currentSnapshot())
    }

    // ---------- Helpers ----------
    private fun signalColorInt(signal: SignalType?): Int = when (signal) {
        SignalType.STRONG_BUY, SignalType.BUY -> AndroidColor.parseColor("#00E6A8")
        SignalType.STRONG_SELL, SignalType.SELL -> AndroidColor.parseColor("#FF5470")
        else -> AndroidColor.parseColor("#FFB020")
    }

    private fun quotexColorInt(signal: QuotexSignal?): Int = when (signal) {
        QuotexSignal.CALL -> AndroidColor.parseColor("#00E6A8")
        QuotexSignal.PUT -> AndroidColor.parseColor("#FF5470")
        else -> AndroidColor.parseColor("#FFB020")
    }

    /** Bubble ring-er rong: last scan verdict thakle seta, na hole live snapshot. */
    private fun ringColor(snapshot: QuantSnapshot?): Int {
        val settings = BotStateHolder.settings.value
        val analysis = lastAnalysis
        return if (analysis != null && analysis.asset == settings.quotexAsset) {
            // v2.6: ring direction diye — Sure kom holeo BUY
            // sobuj/SELL lal, take gate diye amber na
            quotexColorInt(analysis.directionSignal)
        } else {
            signalColorInt(snapshot?.signal)
        }
    }

    private fun roundedBg(color: String, radiusDp: Int, strokeColor: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(AndroidColor.parseColor(color))
            if (strokeColor != null) setStroke(dp(1), strokeColor)
        }


    /** v1.7 premium gradient background (dark emerald/cyan identity). */
    private fun gradientBg(
        colors: IntArray,
        radiusDp: Int,
        strokeColor: Int? = null
    ): GradientDrawable = GradientDrawable(
        GradientDrawable.Orientation.TL_BR, colors
    ).apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dp(radiusDp).toFloat()
        if (strokeColor != null) setStroke(dp(1), strokeColor)
    }

    private fun label(text: String, sizeSp: Float, color: String, bold: Boolean = false): TextView =
        TextView(this).apply {
            this.text = text
            textSize = sizeSp
            setTextColor(AndroidColor.parseColor(color))
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

    /** Lomba lekha cut na kore auto chhoto kore (API 26+). */
    private fun TextView.autoFitText(minSp: Int, maxSp: Int) {
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            setAutoSizeTextTypeUniformWithConfiguration(
                minSp, maxSp, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP
            )
        }
    }

    private fun makeActionPill(
        text: String,
        primary: Boolean = false,
        onClick: () -> Unit
    ): View = TextView(this).apply {
        this.text = text
        textSize = 11.5f
        gravity = Gravity.CENTER
        maxLines = 1
        // v8.6 fix: lomba lekha 140dp card-e kata porto — ellipsize
        // bad, auto-size-e lekha chhoto hoye purota dekha jabe
        autoFitText(8, 11)
        setTextColor(
            AndroidColor.parseColor(if (primary) "#06281D" else "#38BDF8")
        )
        if (primary) setTypeface(typeface, android.graphics.Typeface.BOLD)
        setPadding(dp(8), dp(10), dp(8), dp(10)) // v9.0 hit area
        background = if (primary) {
            gradientBg(
                intArrayOf(
                    AndroidColor.parseColor("#00E6A8"),
                    AndroidColor.parseColor("#22D3EE")
                ), 14
            )
        } else {
            roundedBg("#0C2E44", 14)
        }
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

    private fun cardShell(widthDp: Int, stroke: Int): LinearLayout {
        val settings = BotStateHolder.settings.value
        val width = minOf(
            dp((widthDp * settings.bubbleScale).toInt().coerceIn(128, 380)),
            screenWidth() - dp(16)
        )
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(11), dp(9), dp(11), dp(9))
            layoutParams = FrameLayout.LayoutParams(width, FrameLayout.LayoutParams.WRAP_CONTENT)
            // Premium gradient card, size/layout ager motoi chhoto
            background = gradientBg(
                intArrayOf(
                    AndroidColor.parseColor("#182A47"),
                    AndroidColor.parseColor("#0C1424")
                ), 18, stroke
            )
        }
    }

    private fun emblemImage(sizeDp: Int, ring: Int): FrameLayout {
        val size = dp(sizeDp)
        val shell = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(AndroidColor.parseColor("#0B1526"))
                setStroke(dp(2), ring)
            }
        }
        val img = ImageView(this).apply {
            setImageResource(R.drawable.ic_guru_quant_emblem)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(2), dp(2), dp(2), dp(2))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        shell.addView(img)
        return shell
    }

    // ---------- Collapsed: chhoto gol masked icon ----------
    /**
     * v2.2 iPhone moto toggle: sudhu chhoto gol masked-pic icon
     * (36dp, premium ring + countdown). Tap korle compact page
     * khulbe; drag kore niche ✕-te chere dile bondho. Tap ar drag
     * alada (10dp threshold) — drag-e page khulbe na.
     */
    private fun buildGolIcon(snapshot: QuantSnapshot?): View {
        val settings = BotStateHolder.settings.value
        val scale = settings.bubbleScale
        val bubbleSize = dp((36 * scale).toInt().coerceIn(30, 96))
        val ring = ringColor(snapshot)
        val bubbleWrap = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                bubbleSize + dp(14), bubbleSize + dp(14)
            )
            isClickable = true
            isFocusable = true
            contentDescription =
                "GURU gol icon — tap korle chhoto page khulbe"
            setOnClickListener { expandPage() }
        }
        bubbleWrap.addView(CountdownRingView(this).apply {
            // v8.6 fix: ring timer expiry second diye — age candleTf
            // (1m) diye hoto bole 5s/15s/30s/2m/3m-e vul dekhaito
            candleSeconds = settings.quotexExpiry.seconds.toLong()
            ringColor = ring
            layoutParams = FrameLayout.LayoutParams(
                bubbleSize + dp(14), bubbleSize + dp(14), Gravity.CENTER
            )
        })
        val glow = View(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                bubbleSize, bubbleSize, Gravity.CENTER
            )
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(AndroidColor.TRANSPARENT)
                setStroke(dp(6), ring)
            }
            alpha = 0.35f
        }
        bubbleWrap.addView(glow)
        val shell = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                bubbleSize, bubbleSize, Gravity.CENTER
            )
            // Premium gradient bubble: dark navy -> emerald tint, glow ring
            // (masked pic icon age jerokom chilo serokom-i)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(
                    AndroidColor.parseColor("#123B33"),
                    AndroidColor.parseColor("#0B1526"),
                    AndroidColor.parseColor("#0A2438")
                )
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(2), ring)
            }
            elevation = dp(6).toFloat()
        }
        shell.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_guru_quant_emblem)
            scaleType = ImageView.ScaleType.FIT_CENTER
            setPadding(dp(7), dp(7), dp(7), dp(7))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        })
        bubbleWrap.addView(shell)
        return bubbleWrap
    }

    /** Page-er uporer button: tap dile abar gol chhoto icon. */
    private fun makeCollapseButton(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(6), dp(6), dp(10), dp(6)) // v9.0 hit area
            background = roundedBg("#0C2E44", 14)
            isClickable = true
            isFocusable = true
            contentDescription = "Gol icon-e firo"
            setOnClickListener { collapse() }
        }
        row.addView(emblemImage(24, AndroidColor.parseColor("#00E6A8")))
        row.addView(label("⌄", 16f, "#38BDF8", bold = true).apply {
            setPadding(dp(3), 0, 0, 0)
        })
        return row
    }

    /** SCAN-er pashe chhoto 📸 screenshot analysis button. */
    private fun makeScreenshotButton(): View = TextView(this).apply {
        text = "📸"
        textSize = 18f
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(8), dp(8), dp(8))
        background = roundedBg("#0C2E44", 14)
        isClickable = true
        isFocusable = true
        contentDescription =
            "Screenshot analysis — screen chart scan kore upor naki niche bolo"
        setOnClickListener { startScreenshotScan() }
    }

    /**
     * v9.0 session state (sudhu settled hisab, pending na).
     * 3 second cache — auto loop-e proti 500ms-e journal file
     * pora hobe na. fresh=true hole ekhoni notun hisab.
     */
    private fun sessionStateNow(
        fresh: Boolean = false
    ): com.example.data.V89.SessionState? {
        val now = System.currentTimeMillis()
        if (!fresh && now - sessionCacheAtMs < 3_000L) {
            return sessionCache
        }
        val state = runCatching {
            val settings = BotStateHolder.settings.value
            val journal = com.example.data.JournalStore(this).load()
            com.example.data.V89.sessionState(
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
                resetAtMs = settings.sessionResetAtMs
            )
        }.getOrNull()
        sessionCache = state
        sessionCacheAtMs = now
        return state
    }

    private fun buildPillView(snapshot: QuantSnapshot?): View {
        val settings = BotStateHolder.settings.value
        val ring = ringColor(snapshot)
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(6), dp(12), dp(6))
            background = roundedBg("#121E33", 28, ring)
            setOnClickListener { expandPage() }
        }
        pill.addView(makeCycleButton("◀", "Ager pair") { changePair(-1) })
        pill.addView(emblemImage(40, ring))
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), 0, dp(8), 0)
        }
        col.addView(
            label(
                settings.quotexAsset.label +
                    if (settings.quotexIsOtc) " (OTC)" else "",
                12f, "#F1F5FB", bold = true
            )
        )
        col.addView(buildServerLine(9f))
        pill.addView(col)
        val scanBadge = label("🔍 SCAN", 14f, "#06281D", bold = true).apply {
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(8), dp(14), dp(8))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(AndroidColor.parseColor("#00E6A8"))
                setStroke(dp(2), AndroidColor.parseColor("#7CFFD4"))
            }
            isClickable = true
            isFocusable = true
            contentDescription = "SCAN — samner chart scan kore upor naki niche bolo"
            setOnClickListener { startScan() }
        }
        pill.addView(scanBadge)
        pill.addView(makeScreenshotButton().apply {
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
                .apply { marginStart = dp(6) }
        })
        pill.addView(makeCycleButton("▶", "Porer pair") { changePair(1) }
            .apply {
                (layoutParams as LinearLayout.LayoutParams)
                    .marginStart = dp(6)
            })
        return pill
    }

    // ---------- Scanning ----------
    private fun buildScanningCard(): View {
        val settings = BotStateHolder.settings.value
        val card = cardShell(152, AndroidColor.parseColor("#00E6A8"))
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleCol.addView(label(
            if (scanModeScreenshot) "📸 SCREENSHOT SCAN" else "SCAN",
            10f, "#00E6A8", bold = true
        ))
        titleCol.addView(
            label(
                settings.quotexAsset.label +
                    (if (settings.quotexIsOtc) " (OTC)" else " (Live)") +
                    " · Expiry ${settings.quotexExpiry.label}",
                15f, "#F1F5FB", bold = true
            )
        )
        header.addView(titleCol)
        header.addView(makeCollapseButton())
        card.addView(header)

        val scanWrap = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(72)
            ).apply { topMargin = dp(10); bottomMargin = dp(10) }
            background = roundedBg("#0C121D", 12, AndroidColor.parseColor("#1D2C43"))
        }
        scanWrap.addView(
            ScanLineView(this).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
        )
        val emblem = emblemImage(52, AndroidColor.parseColor("#00E6A8")).apply {
            layoutParams = FrameLayout.LayoutParams(dp(52), dp(52), Gravity.CENTER)
        }
        scanWrap.addView(emblem)
        emblem.animate().scaleX(1.12f).scaleY(1.12f).setDuration(550)
            .withEndAction {
                emblem.animate().scaleX(1f).scaleY(1f).setDuration(550).start()
            }.start()
        card.addView(scanWrap)

        card.addView(label("Live scan hocche…", 16f, "#F1F5FB", bold = true).apply {
            gravity = Gravity.CENTER
        })
        // v1.8: scan-er somoy pair+server auto change hole ekhanei dekhabe
        val serverName = com.example.data.ServerAutoSelector.serverLabelFor(
            settings.quotexAsset, settings.selectedServer,
            actualDataSource = lastAnalysis?.takeIf {
                it.asset == settings.quotexAsset
            }?.dataSource
        )
        card.addView(label(
            "🌐 Server: $serverName",
            9f, "#38BDF8", bold = true
        ).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(dp(4), dp(6), dp(4), 0)
        })
        // v1.8 instant cached verdict: ager signal thakle sathe sathe
        // dekhabe, notun scan sesh hole update hobe (fake na, somoy shoho)
        val cached = lastCombined
        val cachedAnalysis = lastAnalysis
        if (cached != null && cachedAnalysis != null) {
            val ageSec = ((System.currentTimeMillis() -
                cachedAnalysis.updatedAtMs) / 1000).coerceAtLeast(0)
            val dir = when (cached.directionSignal) {
                QuotexSignal.CALL -> "BUY ↑"
                QuotexSignal.PUT -> "SELL ↓"
                QuotexSignal.WAIT -> "CENTER ⏸"
            }
            card.addView(label(
                "$dir · Sure ${cached.confidencePct}% · Score " +
                    (if (cached.combinedScore >= 0) "+" else "") +
                    "${cached.combinedScore}",
                10f, "#FFB020", bold = true
            ).apply {
                gravity = Gravity.CENTER
                maxLines = 2
                setPadding(dp(2), dp(6), dp(2), 0)
            })
        }
        return card
    }

    /** v8.0: error card chhoto (140dp, compact page-er moto) —
     *  Silver screenshot-e boro card-e lomba explanation asto.
     *  Ekhon shudhu CENTER + Score/Sure — + chhoto line.
     *  Lomba karon Quotex tab / scanError-te thake, card-e na. */
    private fun buildErrorCard(): View {
        val color = AndroidColor.parseColor("#FFB020")
        val card = cardShell(140, color)
        card.setPadding(dp(6), dp(6), dp(6), dp(6))
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
        }
        header.addView(makeCollapseButton())
        card.addView(header)
        card.addView(label("CENTER \u23F8", 27f, "#FFB020", bold = true).apply {
            gravity = Gravity.CENTER; maxLines = 1
            // v8.6: chhoto scale-e CENTER cut hobe na, auto chhoto
            autoFitText(16, 27)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(0, dp(4), 0, 0)
        })
        card.addView(label("Score \u2014", 14f, "#FFFFFF", bold = true).apply {
            gravity = Gravity.CENTER; maxLines = 1
        })
        card.addView(label("Sure \u2014%", 14f, "#FFFFFF", bold = true).apply {
            gravity = Gravity.CENTER; maxLines = 1
        })
        val lowPayout = knownPayoutPct()?.takeIf { it < 50.0 }
        card.addView(label(
            if (lowPayout != null)
                "Payout ${lowPayout.toInt()}% kom \u00b7 nio na"
            else "Data nai \u00b7 Abar Scan",
            9f, "#FFB020", bold = true
        ).apply {
            gravity = Gravity.CENTER; maxLines = 1
            setPadding(0, dp(3), 0, dp(6))
        })
        if (!BotStateHolder.screenCaptureReady.value) {
            card.addView(
                makeActionPill("\uD83D\uDCF7 Permission Dao", primary = true) {
                    openPermissionGuide()
                }.apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(6) }
                }
            )
        }
        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        footer.addView(makeActionPill("\u27F3 Abar Scan", primary = true) {
            startScan()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            ).apply { marginEnd = dp(6) }
        })
        footer.addView(makeActionPill("Gol Icon") { collapse() })
        card.addView(footer)
        return card
    }

    /** Payout jana thakle: screen OCR payout age, na hole
     *  settings payout. Jana na thakle null. */
    private fun knownPayoutPct(): Double? =
        lastChart?.detectedPayoutPct
            ?: BotStateHolder.settings.value.payoutPct
                .takeIf { it > 0.0 }

    /** Entry line: payout khub kom (<50%) hole sabdhan age. */
    private fun entryLineText(
        signal: QuotexSignal?, dirSignal: QuotexSignal?,
        grade: String,
        combined: com.example.data.CombinedVerdict? = null
    ): String {
        val tfLabel = BotStateHolder.settings.value.quotexExpiry.label
        return "$tfLabel · " +
            entryLineBody(signal, dirSignal, grade, combined)
    }

    private fun entryLineBody(
        signal: QuotexSignal?, dirSignal: QuotexSignal?,
        grade: String,
        combined: com.example.data.CombinedVerdict? = null
    ): String {
        // v9.6: nio na hole ek line-e karon; Demo Practice ON
        // thakle demo-te nao beshi (DEMO lekha shoho, real na)
        if (signal == QuotexSignal.WAIT && combined != null) {
            val settings0 = BotStateHolder.settings.value
            val tfSec0 = settings0.quotexExpiry.seconds.toLong()
                .coerceAtLeast(1)
            val left0 = (tfSec0 -
                (System.currentTimeMillis() / 1000 % tfSec0)).toInt()
            val cd0 = "⏱ ${left0}s baki"
            if (settings0.demoPracticeMode &&
                com.example.data.V96.practiceTake(
                    combined.directionSignal,
                    combined.confidencePct,
                    combined.combinedScore,
                    combined.waitReasonBangla,
                    knownPayoutPct()
                )
            ) {
                return "DEMO PRACTICE · nao (demo) · $cd0"
            }
            return com.example.data.V96.shortReason(
                combined.waitReasonBangla,
                combined.directionSignal,
                combined.confidencePct,
                settings0.highSureThreshold,
                combined.combinedScore,
                knownPayoutPct()
            ) + " · $cd0"
        }
        val payout = knownPayoutPct()
        if (payout != null && payout < 50.0) {
            return "Payout ${payout.toInt()}% kom \u00b7 nio na"
        }
        val settings = BotStateHolder.settings.value
        val tfSec = settings.quotexExpiry.seconds.toLong()
        val lock = if (settings.signalLockEnabled) {
            com.example.data.SignalLock.activeLock(
                lockedSignal, settings.quotexAsset.label,
                System.currentTimeMillis() / 1000, tfSec
            )
        } else null
        if (lock != null) {
            return com.example.data.SignalLock.entryText(
                lock, System.currentTimeMillis() / 1000, tfSec
            )
        }
        // Pre-close lock (porer candle-er) thakle countdown
        val pendingLock = lockedSignal?.takeIf {
            settings.signalLockEnabled &&
                it.assetLabel == settings.quotexAsset.label &&
                it.candleStartSec >
                    System.currentTimeMillis() / 1000 &&
                it.candleStartSec -
                    System.currentTimeMillis() / 1000 <= 5
        }
        if (pendingLock != null) {
            return com.example.data.SignalLock.entryText(
                pendingLock, System.currentTimeMillis() / 1000, tfSec
            )
        }
        val leftSec = com.example.data.SignalLock.secondsLeft(
            System.currentTimeMillis() / 1000, tfSec
        )
        if (settings.signalLockEnabled && leftSec in 1..5) {
            return "⏳ $leftSec... ready thako, close-e signal"
        }
        return com.example.data.V16Indicators.entryTimeText(
            signal ?: QuotexSignal.WAIT,
            settings.quotexExpiry.seconds.toLong(),
            System.currentTimeMillis() / 1000,
            dirSignal ?: QuotexSignal.WAIT,
            grade
        )
    }

    // ---------- Compact page (gol icon theke khule) ----------
    /**
     * v2.2 compact page (~160dp): upore gol icon-e ferar button,
     * BUY/SELL/CENTER boro + Score + Sure%, SCAN + pashe 📸
     * screenshot button, pair ◀▶ + server line (tap-e change).
     * Karon/details lekha page-e nai. Scan na hole SCAN lekha +
     * Score/Sure "—" (fake number na).
     */
    private fun buildCompactPage(snapshot: QuantSnapshot?): View {
        val settings = BotStateHolder.settings.value
        val analysis = lastAnalysis?.takeIf {
            it.asset == settings.quotexAsset
        }
        val combined = analysis?.let {
            combineVerdict(
                it, lastChart,
                highSureMode = settings.highSureMode,
                highSureThreshold = settings.highSureThreshold
            )
        }
        val signal = combined?.signal
        // v8.0 Signal Lock active thakle card-e lock kora
        // direction/score/sure-i thakbe, majhe scan bodle geleo na
        val activeLock = if (settings.signalLockEnabled) {
            com.example.data.SignalLock.activeLock(
                lockedSignal, settings.quotexAsset.label,
                System.currentTimeMillis() / 1000,
                settings.quotexExpiry.seconds.toLong()
            ) ?: lockedSignal?.takeIf {
                // Candle close-er 3 second age lock signal boro kore
                it.assetLabel == settings.quotexAsset.label &&
                    it.candleStartSec -
                        System.currentTimeMillis() / 1000 in 0..3
            }
        } else null
        // v2.5: card-er BUY/SELL/CENTER direction score diye,
        // take gate (Sure threshold) entry line-e. Age threshold
        // 62-te score ~35 na hole BUY asto na bole user BUY peto na.
        val dirSignal = activeLock?.direction ?: combined?.directionSignal
        val displayScore = activeLock?.score ?: combined?.combinedScore
        val displaySure = activeLock?.surePct ?: combined?.confidencePct
        val color = quotexColorInt(dirSignal)
        val card = cardShell(140, color) // v2.6 ~35 range compact
        card.setPadding(dp(6), dp(6), dp(6), dp(6))

        // Upore: gol icon-e ferar button (tap dile abar chhoto icon)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
        }
        header.addView(makeCollapseButton())
        card.addView(header)
        card.addView(buildPairCycleBar())
        card.addView(buildServerLine(8f))

        val direction = when (dirSignal) {
            QuotexSignal.CALL -> "BUY ↑"
            QuotexSignal.PUT -> "SELL ↓"
            QuotexSignal.WAIT -> "CENTER ⏸"
            null -> "SCAN"
        }
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(5), dp(4), dp(5))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(12).toFloat()
                setColor(when (dirSignal) {
                    QuotexSignal.CALL -> AndroidColor.parseColor("#0A2E22")
                    QuotexSignal.PUT -> AndroidColor.parseColor("#33141F")
                    else -> AndroidColor.parseColor("#33270E")
                })
                setStroke(dp(2), color)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(5) }
        }
        box.addView(TextView(this).apply {
            text = direction
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(color)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            maxLines = 1
            // v8.6: chhoto scale-e CENTER/BUY/SELL cut hobe na —
            // jayga kom hole lekha auto chhoto hoye purota thakbe
            autoFitText(16, 27)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        })
        // v2.6: Score ar Sure alada 2 line-e — ek line-e
        // "Score +18 · Sure 55%" card-e kata porto (user screenshot)
        box.addView(label(
            if (displayScore != null) {
                "Score " +
                    (if (displayScore >= 0) "+" else "") +
                    "$displayScore"
            } else "Score —",
            14f, "#FFFFFF", bold = true
        ).apply { gravity = Gravity.CENTER; setPadding(0, dp(2), 0, 0); maxLines = 1 })
        box.addView(label(
            if (displaySure != null) "Sure $displaySure%"
            else "Sure —%",
            14f, "#FFFFFF", bold = true
        ).apply { gravity = Gravity.CENTER; maxLines = 1 })
        // v2.4 entry time: kun somoy-e trade nibe — candle close
        // baki second + ekhon nao/opekkha, proti second update.
        // v8.4: card boro na (140dp-i), time/countdown clear
        // 11sp bold, lomba hole auto chhoto hoye cut hobe na.
        // Score/Sure 14sp ager motoi.
        val entryLabel = label(
            entryLineText(signal, dirSignal, combined?.grade ?: "", combined),
            11f, "#38BDF8", bold = true
        ).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            setPadding(0, dp(3), 0, 0)
            if (android.os.Build.VERSION.SDK_INT >= 26) {
                setAutoSizeTextTypeUniformWithConfiguration(
                    8, 11, 1, android.util.TypedValue.COMPLEX_UNIT_SP
                )
            }
        }
        box.addView(entryLabel)
        countdownText = entryLabel
        countdownJob?.cancel()
        countdownJob = scope.launch {
            while (true) {
                kotlinx.coroutines.delay(1000)
                val tv = countdownText ?: break
                tv.text = entryLineText(
                    signal, dirSignal, combined?.grade ?: "", combined
                )
            }
        }
        card.addView(box)

        // v9.6: aaj nao koybar + pair-e loss beshi hole sabdhan
        // ek chhoto line-e (card boro hobe na)
        val naoCount = com.example.data.NaoCounterStore
            .todayCount(this)
        val pairWarn = analysis?.let { a ->
            runCatching {
                com.example.data.V96.pairLossWarning(
                    com.example.data.JournalStore(this).load(),
                    a.asset.label,
                    System.currentTimeMillis()
                )
            }.getOrNull()
        }
        card.addView(label(
            if (pairWarn != null) "$pairWarn · Aaj nao: $naoCount bar"
            else "Aaj nao: $naoCount bar",
            8f, if (pairWarn != null) "#FFB020" else "#94A3B8",
            bold = true
        ).apply {
            gravity = Gravity.CENTER
            maxLines = 1
            setPadding(dp(2), dp(4), dp(2), 0)
            autoFitText(6, 8)
        })

        // v8.8: sesh auto Win/Loss ekta chhoto line-e show —
        // card boro hobe na (140dp-i), BUY/SELL/Score/Sure
        // ager motoi. Auto result na thakle line asbe na.
        lastAutoResultText?.let { line ->
            card.addView(label(
                line, 9f,
                if (line.contains("Win")) "#22C55E" else "#F43F5E",
                bold = true
            ).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(dp(2), dp(4), dp(2), 0)
                autoFitText(7, 9)
            })
        }

        // v2.3: pair detect / permission / fail karon chhoto kore card-ei
        // v2.6: purano result hole clear bolo — atke thaka
        // verdict-ke notun mone hobe na, SCAN chapte bolbe
        val stale = analysis != null &&
            System.currentTimeMillis() - analysis.updatedAtMs > 180_000
        val cardNote = if (stale) "Purano result · SCAN chap dao"
            else chartScanNote ?: BotStateHolder.autoSwitchNote.value
        if (!cardNote.isNullOrBlank()) {
            card.addView(label(cardNote, 8f, "#FFB020").apply {
                gravity = Gravity.CENTER
                maxLines = 2
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(dp(2), dp(4), dp(2), 0)
                // v2.9: permission note-e chap dilei Allow guide
                // khulbe — app khuje ber korte hobe na. Age note
                // sudhu lekha chilo, user bujhto na kothay Allow dibe.
                if (mediaProjection == null) {
                    isClickable = true
                    setOnClickListener { openPermissionGuide() }
                }
            })
        }

        // v8.5: permission na thakle card-e clear Allow button —
        // chhoto lekha khuje chap dite hobe na.
        if (mediaProjection == null) {
            card.addView(
                makeActionPill("📷 Allow Dao", primary = true) {
                    openPermissionGuide()
                }.apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, dp(44)
                    ).apply { topMargin = dp(7) }
                }
            )
        }

        // v9.2 robot sorano: SCAN + 📸 ek row-tei (ager moto
        // chhoto card ~140dp, lomba na). BUY/SELL/Score/Sure/
        // time size ager motoi, cut na.
        val scanRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(7) }
        }
        scanRow.addView(makeActionPill("🔍 SCAN", primary = true) {
            startScan()
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, dp(44), 1f)
                .apply { marginEnd = dp(5) }
        })
        scanRow.addView(makeScreenshotButton().apply {
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(44))
        })
        card.addView(scanRow)
        // v9.2 session lock sudhu ek line chhoto note, jemon
        // "🔒 Lock (17/10)" — lomba reset lekha card-e na
        // (card lomba hoye jeto), reset app GOLDX card-e.
        // Lock holeo auto scan cholche, trade user-er.
        val lockShort = sessionStateNow()
            ?.takeIf { it.locked }?.shortReasonBangla
        if (lockShort != null) {
            card.addView(label(
                lockShort, 9f, "#F43F5E", bold = true
            ).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                setPadding(dp(2), dp(4), dp(2), dp(1))
                autoFitText(7, 9)
            })
        }
        return card
    }

    // ---------- Drag + niche ✕ target-e chere bondho ----------
    /**
     * Root layout touch intercept kore: chhoto tap child (SCAN button)-e
     * jay, kintu angul sorale drag shuru hoy. Age drag listener parent-e
     * chilo bole clickable bubble/card touch kheye felto, drag kaj korto na.
     */
    private fun createDraggableRoot(): FrameLayout {
        val service = this
        return object : FrameLayout(service) {
            private var downX = 0f
            private var downY = 0f
            private var startX = 0
            private var startY = 0
            private var downTimeMs = 0L
            private var dragging = false

            override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX; downY = event.rawY
                        startX = service.layoutParams?.x ?: 0
                        startY = service.layoutParams?.y ?: 0
                        downTimeMs = System.currentTimeMillis()
                        dragging = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        if (!dragging && OverlayToggle.isDrag(
                                event.rawX - downX,
                                event.rawY - downY,
                                service.dp(10)
                            )
                        ) {
                            dragging = true
                            parent?.requestDisallowInterceptTouchEvent(true)
                            return true
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        dragging = false
                    }
                }
                return false
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                val params = service.layoutParams ?: return false
                when (event.actionMasked) {
                    MotionEvent.ACTION_MOVE -> {
                        if (!dragging) return false
                        params.x = (startX + (event.rawX - downX)).toInt()
                            .coerceIn(dp(2), maxOf(dp(2),
                                service.screenWidth() - width - dp(2)))
                        params.y = (startY + (event.rawY - downY)).toInt()
                            .coerceIn(dp(16), maxOf(dp(16),
                                service.screenHeight() - dp(80)))
                        try {
                            service.windowManager?.updateViewLayout(
                                service.rootContainer, params
                            )
                        } catch (_: Exception) {
                        }
                        service.setCloseTargetVisible(true)
                        service.updateCloseTargetHighlight(event.rawX, event.rawY)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        val dropOnClose = dragging && service.nearCloseTarget
                        service.setCloseTargetVisible(false)
                        val wasDragging = dragging
                        dragging = false
                        // v1.9 swipe: druto bame/dane tanle pair
                        // change (bame = porer pair, dane = ager
                        // pair). Aste tanle card soranoi hobe —
                        // drag-er sathe jhamela na.
                        val dx = event.rawX - downX
                        val dy = event.rawY - downY
                        val fastSwipe = wasDragging && !dropOnClose &&
                            abs(dx) > service.dp(70) &&
                            abs(dx) > abs(dy) * 2 &&
                            System.currentTimeMillis() - downTimeMs < 450
                        if (fastSwipe) {
                            params.x = startX
                            params.y = startY
                            try {
                                service.windowManager?.updateViewLayout(
                                    service.rootContainer, params
                                )
                            } catch (_: Exception) {
                            }
                            service.changePair(if (dx < 0) 1 else -1)
                            return true
                        }
                        if (dropOnClose) {
                            service.serviceStopping = true
                            service.stopSelf()
                            return true
                        }
                        if (BotStateHolder.settings.value.autoSnapToEdge) {
                            service.snapToNearestEdge(width)
                        }
                        return true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        service.setCloseTargetVisible(false)
                        dragging = false
                        return true
                    }
                }
                return false
            }
        }
    }

    private fun snapToNearestEdge(viewWidth: Int) {
        val params = layoutParams ?: return
        val center = params.x + viewWidth / 2
        params.x = if (center < screenWidth() / 2) dp(8)
        else screenWidth() - viewWidth - dp(8)
        params.y = params.y.coerceIn(dp(24), screenHeight() - dp(140))
        try {
            windowManager?.updateViewLayout(rootContainer, params)
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val CHANNEL_ID = "guru_quant_overlay"
        private const val NOTIFICATION_ID = 4201
        const val ACTION_START = "com.example.action.START_OVERLAY"
        const val ACTION_STOP = "com.example.action.STOP_OVERLAY"
        const val ACTION_CAPTURE_PERMISSION = "com.example.action.CAPTURE_PERMISSION"
        private const val EXTRA_RESULT_CODE = "result_code"
        private const val EXTRA_RESULT_DATA = "result_data"

        fun start(context: Context) {
            val intent = Intent(context, FloatingBotService::class.java)
                .setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        /** Screen capture permission-er result service-e pathano. */
        fun grantScreenCapture(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, FloatingBotService::class.java)
                .setAction(ACTION_CAPTURE_PERMISSION)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_RESULT_DATA, data)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingBotService::class.java))
        }
    }
}
