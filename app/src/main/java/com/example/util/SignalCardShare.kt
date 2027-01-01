package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.data.QuotexAnalysis
import com.example.data.QuotexSignal
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Signal Card Share (v1.5): current real signal diye sundor card
 * image baniye Android share sheet-e pathano. Card-e guarantee-na
 * note thakei — fake win claim na.
 */
object SignalCardShare {

    fun buildBitmap(analysis: QuotexAnalysis): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1526")
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        val accent = when (analysis.signal) {
            QuotexSignal.CALL -> Color.parseColor("#00C853")
            QuotexSignal.PUT -> Color.parseColor("#FF3D5A")
            QuotexSignal.WAIT -> Color.parseColor("#FFB020")
        }
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#101F38")
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = accent
        }
        val card = RectF(60f, 60f, w - 60f, h - 60f)
        canvas.drawRoundRect(card, 48f, 48f, cardPaint)
        canvas.drawRoundRect(card, 48f, 48f, strokePaint)

        fun text(
            value: String, y: Float, size: Float, color: String,
            bold: Boolean = false
        ) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = Color.parseColor(color)
                textSize = size
                textAlign = Paint.Align.CENTER
                typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            }
            canvas.drawText(value, w / 2f, y, paint)
        }

        text("🤖 GURU QUANT BOT", 190f, 64f, "#F1F5FB", bold = true)
        text("👑 Admin: Zihad", 260f, 44f, "#38BDF8", bold = true)

        val pairText = analysis.asset.label +
            (if (analysis.isOtc) "  OTC" else "  Live") +
            "  ·  Expiry ${analysis.expiry.label}"
        text(pairText, 390f, 56f, "#C3D2E6", bold = true)

        val direction = when (analysis.signal) {
            QuotexSignal.CALL -> "BUY ↑"
            QuotexSignal.PUT -> "SELL ↓"
            QuotexSignal.WAIT -> "WAIT"
        }
        val dirPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 190f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawText(direction, w / 2f, 620f, dirPaint)
        text(
            when (analysis.signal) {
                QuotexSignal.CALL -> "Upor jete pare — CALL"
                QuotexSignal.PUT -> "Niche jete pare — PUT"
                QuotexSignal.WAIT -> "Ekhon trade nio na"
            },
            700f, 48f, "#F1F5FB", bold = true
        )

        text("Sure: ${analysis.confidencePct}%", 830f, 84f, "#FFFFFF", bold = true)
        text(
            "Score: ${if (analysis.score >= 0) "+" else ""}${analysis.score}" +
                "  ·  Price: ${analysis.asset.fmtPrice(analysis.price)}",
            910f, 46f, "#C3D2E6"
        )
        analysis.suggestedExpiryLabel?.let {
            text("Suggested expiry: $it", 980f, 42f, "#38BDF8")
        }

        val timeText = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
            .format(Date(analysis.updatedAtMs))
        text(timeText, 1080f, 40f, "#8FA3BF")
        text(
            "Sure% mane confidence, win guarantee na.",
            1170f, 38f, "#FFB020", bold = true
        )
        text(
            "Nijer risk-e trade koro · Demo-te practice koro",
            1230f, 34f, "#8FA3BF"
        )
        return bmp
    }

    /** Card image cache-e likhe share sheet khole. */
    fun share(context: Context, analysis: QuotexAnalysis): Boolean {
        return runCatching {
            val dir = File(context.cacheDir, "signal_cards").apply { mkdirs() }
            val file = File(dir, "guru-signal-${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                buildBitmap(analysis).compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(
                context, context.packageName + ".fileprovider", file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "GURU Quant Bot signal: ${analysis.asset.label} " +
                        "${analysis.signal.name} · Sure ${analysis.confidencePct}% " +
                        "(confidence, guarantee na) — Admin: Zihad"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, "Signal card share koro")
            )
            true
        }.getOrDefault(false)
    }

    /**
     * WhatsApp Alert (v1.5): WhatsApp-e signal pathano share intent
     * diye — user nije send chapbe. WhatsApp API chara automatic
     * pathano somvob na, UI-te clear bola ache.
     */
    fun shareWhatsApp(context: Context, analysis: QuotexAnalysis): Boolean {
        val text = "🤖 GURU Quant Bot Signal\n" +
            "👑 Admin: Zihad\n" +
            "${analysis.asset.label}" +
            (if (analysis.isOtc) " OTC" else "") +
            " · Expiry ${analysis.expiry.label}\n" +
            when (analysis.signal) {
                QuotexSignal.CALL -> "🟢 BUY ↑ CALL (Upor)"
                QuotexSignal.PUT -> "🔴 SELL ↓ PUT (Niche)"
                QuotexSignal.WAIT -> "🟡 WAIT (Ekhon nio na)"
            } +
            "\nSure: ${analysis.confidencePct}% · Score: ${analysis.score}" +
            "\n⚠ Sure% confidence, win guarantee na."
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage("com.whatsapp")
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrElse {
            // WhatsApp na thakle normal share sheet
            shareText(context, "Signal share koro", text)
        }
    }

    /**
     * Content Mode (v1.5): TikTok/YouTube Shorts-er jonno vertical
     * 9:16 signal card. Guarantee-na note shoho.
     */
    fun shareContentCard(context: Context, analysis: QuotexAnalysis): Boolean {
        return runCatching {
            val w = 1080
            val h = 1920
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.parseColor("#070B12"))
            val accent = when (analysis.signal) {
                QuotexSignal.CALL -> Color.parseColor("#00C853")
                QuotexSignal.PUT -> Color.parseColor("#FF3D5A")
                QuotexSignal.WAIT -> Color.parseColor("#FFB020")
            }
            fun centerText(
                value: String, y: Float, size: Float,
                color: Int, bold: Boolean = true
            ) {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.color = color
                    textSize = size
                    textAlign = Paint.Align.CENTER
                    typeface = if (bold) Typeface.DEFAULT_BOLD
                    else Typeface.DEFAULT
                }
                canvas.drawText(value, w / 2f, y, paint)
            }
            centerText("🤖 GURU QUANT BOT", 300f, 72f, Color.WHITE)
            centerText(
                "👑 Admin: Zihad", 390f, 52f,
                Color.parseColor("#38BDF8")
            )
            centerText(
                analysis.asset.label +
                    (if (analysis.isOtc) " OTC" else "") +
                    " · ${analysis.expiry.label}",
                560f, 64f, Color.parseColor("#C3D2E6")
            )
            centerText(
                when (analysis.signal) {
                    QuotexSignal.CALL -> "BUY ↑"
                    QuotexSignal.PUT -> "SELL ↓"
                    QuotexSignal.WAIT -> "WAIT"
                },
                880f, 240f, accent
            )
            centerText(
                when (analysis.signal) {
                    QuotexSignal.CALL -> "Upor jete pare — CALL"
                    QuotexSignal.PUT -> "Niche jete pare — PUT"
                    QuotexSignal.WAIT -> "Ekhon trade nio na"
                },
                990f, 56f, Color.WHITE
            )
            centerText(
                "Sure: ${analysis.confidencePct}%", 1180f, 110f,
                Color.WHITE
            )
            centerText(
                "Score: ${analysis.score} · Sentiment Buy " +
                    (analysis.sentimentBuyPct?.let { "$it%" }
                        ?: "data nai"),
                1280f, 48f, Color.parseColor("#C3D2E6"), bold = false
            )
            centerText(
                "⚠ Sure% confidence, win guarantee na",
                1560f, 44f, Color.parseColor("#FFB020")
            )
            centerText(
                "Demo-te practice koro · Nijer risk-e trade",
                1640f, 40f, Color.parseColor("#8FA3BF"), bold = false
            )
            val dir = File(context.cacheDir, "signal_cards")
                .apply { mkdirs() }
            val file = File(
                dir, "guru-content-${System.currentTimeMillis()}.png"
            )
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(
                context, context.packageName + ".fileprovider", file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "GURU Quant Bot signal — Sure% confidence, " +
                        "guarantee na. Admin: Zihad"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, "Content card share koro")
            )
            true
        }.getOrDefault(false)
    }

    fun shareText(context: Context, title: String, body: String): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, body)
            }
            context.startActivity(Intent.createChooser(intent, title))
            true
        }.getOrDefault(false)
    }
}
