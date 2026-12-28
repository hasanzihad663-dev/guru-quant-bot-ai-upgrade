package com.guru.quantbot.ai_upgrade

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.guru.quantbot.ai_upgrade.service.FloatingAiRobotService
import com.guru.quantbot.ai_upgrade.ui.AiPanelActivity

/**
 * Non-destructive 1-line integration helper for your EXISTING MainActivity or FloatingBotService.
 * Call either helper method without deleting or modifying any existing UI, buttons, or settings.
 */
object AiRobotIntegration {

    /** Opens the AI Assistant Panel. */
    fun openAiPanel(context: Context) {
        context.startActivity(Intent(context, AiPanelActivity::class.java))
    }

    /** Starts the compact Floating AI Robot overlay icon (requests overlay permission if needed). */
    fun showFloatingAiRobot(context: Context, enableAutoAnalysis: Boolean = false): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return false
        }
        val svc = Intent(context, FloatingAiRobotService::class.java).apply {
            action = FloatingAiRobotService.ACTION_SET_ENABLED
            putExtra(FloatingAiRobotService.EXTRA_ENABLED, enableAutoAnalysis)
        }
        ContextCompat.startForegroundService(context, svc)
        return true
    }

    /** Stops automatic analysis and hides the floating AI robot icon. */
    fun stopFloatingAiRobot(context: Context) {
        context.stopService(Intent(context, FloatingAiRobotService::class.java))
    }
}
