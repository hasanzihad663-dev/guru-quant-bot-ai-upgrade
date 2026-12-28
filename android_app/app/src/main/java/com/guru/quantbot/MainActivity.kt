package com.guru.quantbot

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.guru.quantbot.ai_upgrade.AiRobotIntegration

/**
 * PLACEHOLDER HOST ONLY — DO NOT OVERWRITE YOUR EXISTING MainActivity!
 *
 * Your original MainActivity.kt/.java source file was not uploaded, so this minimal host
 * only exists so this standalone project compiles and opens the new AI Assistant module.
 *
 * When merging into your REAL existing GURU Quant Bot project:
 *   1. KEEP your original MainActivity completely untouched.
 *   2. Copy only `ai_upgrade/`, the `ai_*` resource files, and the additive manifest lines.
 *   3. Add ONE line where you want to open the new AI panel or floating robot:
 *        AiRobotIntegration.openAiPanel(this)
 *        AiRobotIntegration.showFloatingAiRobot(this, enableAutoAnalysis = false)
 */
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AiRobotIntegration.openAiPanel(this)
        finish()
    }
}
