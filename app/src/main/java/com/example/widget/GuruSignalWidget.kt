package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.QuotexAnalysis
import com.example.data.QuotexSignal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Home Screen Widget (v1.5): last signal pair/direction/Sure%/time.
 * Auto-scan / manual scan-e update hoy, tap-e app khole.
 */
class GuruSignalWidget : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, buildViews(context))
        }
    }

    companion object {
        private const val PREFS = "widget_signal"

        fun saveAndRefresh(context: Context, analysis: QuotexAnalysis) {
            val direction = when (analysis.directionSignal) {
                QuotexSignal.CALL -> "BUY ↑ CALL"
                QuotexSignal.PUT -> "SELL ↓ PUT"
                QuotexSignal.WAIT -> "CENTER"
            }
            val color = when (analysis.directionSignal) {
                QuotexSignal.CALL -> 0xFF00C853.toInt()
                QuotexSignal.PUT -> 0xFFFF3D5A.toInt()
                QuotexSignal.WAIT -> 0xFFFFB020.toInt()
            }
            val timeText = SimpleDateFormat("HH:mm", Locale.US)
                .format(Date(analysis.updatedAtMs))
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(
                    "pair",
                    analysis.asset.label +
                        (if (analysis.isOtc) " OTC" else " Live") +
                        " · ${analysis.expiry.label}"
                )
                .putString(
                    "signal",
                    "$direction · Sure ${analysis.confidencePct}%"
                )
                .putInt("color", color)
                .putString(
                    "time",
                    "$timeText update · Sure% confidence, guarantee na"
                )
                .apply()
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, GuruSignalWidget::class.java)
            )
            ids.forEach { id ->
                manager.updateAppWidget(id, buildViews(context))
            }
        }

        private fun buildViews(context: Context): RemoteViews {
            val prefs = context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val views = RemoteViews(
                context.packageName, R.layout.widget_guru_signal
            )
            views.setTextViewText(
                R.id.widget_pair,
                prefs.getString("pair", "Ekhono scan hoy nai")
            )
            views.setTextViewText(
                R.id.widget_signal,
                prefs.getString("signal", "App khule SCAN koro")
            )
            views.setTextColor(
                R.id.widget_signal,
                prefs.getInt("color", 0xFFFFB020.toInt())
            )
            views.setTextViewText(
                R.id.widget_time,
                prefs.getString(
                    "time", "Sure% confidence, guarantee na"
                )
            )
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pending)
            return views
        }
    }
}
