package com.guru.quantbot.ai_upgrade.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.switchmaterial.SwitchMaterial
import com.guru.quantbot.R
import com.guru.quantbot.ai_upgrade.AiRobotIntegration
import com.guru.quantbot.ai_upgrade.data.ApiClient
import com.guru.quantbot.ai_upgrade.data.ApiResult
import com.guru.quantbot.ai_upgrade.data.SecurePreferences
import com.guru.quantbot.ai_upgrade.data.SignalDto
import com.guru.quantbot.ai_upgrade.service.AiRobotController
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AiPanelActivity : AppCompatActivity() {

    private lateinit var prefs: SecurePreferences
    private lateinit var api: ApiClient

    private lateinit var tvConnStatus: TextView
    private lateinit var tvRobotState: TextView
    private lateinit var switchRobot: SwitchMaterial
    private lateinit var etSymbol: EditText
    private lateinit var spAsset: Spinner
    private lateinit var spTimeframe: Spinner
    private lateinit var tvSigAction: TextView
    private lateinit var tvSigMeta: TextView
    private lateinit var tvSigLevels: TextView
    private lateinit var tvSigIndicators: TextView
    private lateinit var tvSigExplanation: TextView
    private lateinit var tvSigTimestamp: TextView
    private lateinit var tvAssistantReply: TextView
    private lateinit var etQuestion: EditText
    private lateinit var progress: ProgressBar

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* optional permission */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, R.anim.ai_panel_slide_up, android.R.anim.fade_out)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(R.anim.ai_panel_slide_up, android.R.anim.fade_out)
        }
        setContentView(R.layout.ai_activity_panel)

        prefs = SecurePreferences(this)
        api = ApiClient(prefs)

        tvConnStatus = findViewById(R.id.ai_tv_connection_status)
        tvRobotState = findViewById(R.id.ai_tv_robot_state)
        switchRobot = findViewById(R.id.ai_switch_robot)
        etSymbol = findViewById(R.id.ai_et_symbol)
        spAsset = findViewById(R.id.ai_sp_asset)
        spTimeframe = findViewById(R.id.ai_sp_timeframe)
        tvSigAction = findViewById(R.id.ai_tv_sig_action)
        tvSigMeta = findViewById(R.id.ai_tv_sig_meta)
        tvSigLevels = findViewById(R.id.ai_tv_sig_levels)
        tvSigIndicators = findViewById(R.id.ai_tv_sig_indicators)
        tvSigExplanation = findViewById(R.id.ai_tv_sig_explanation)
        tvSigTimestamp = findViewById(R.id.ai_tv_sig_timestamp)
        tvAssistantReply = findViewById(R.id.ai_tv_assistant_reply)
        etQuestion = findViewById(R.id.ai_et_question)
        progress = findViewById(R.id.ai_progress)

        setupSpinners()
        etSymbol.setText(prefs.activeSymbol)
        switchRobot.isChecked = prefs.robotEnabled
        updateRobotStateLabel(prefs.robotEnabled)

        requestNotificationPermissionIfNeeded()

        switchRobot.setOnCheckedChangeListener { _, isChecked ->
            persistSelection()
            val started = AiRobotIntegration.showFloatingAiRobot(this, enableAutoAnalysis = isChecked)
            if (!started) {
                Toast.makeText(this, "Grant overlay permission, then toggle ON again.", Toast.LENGTH_LONG).show()
            }
            updateRobotStateLabel(isChecked)
        }

        findViewById<MaterialButton>(R.id.ai_btn_show_overlay).setOnClickListener {
            persistSelection()
            val started = AiRobotIntegration.showFloatingAiRobot(this, enableAutoAnalysis = switchRobot.isChecked)
            if (!started) {
                Toast.makeText(this, "Please allow Display over other apps permission.", Toast.LENGTH_LONG).show()
            }
        }

        findViewById<MaterialButton>(R.id.ai_btn_check_health).setOnClickListener { checkServerHealth() }
        findViewById<MaterialButton>(R.id.ai_btn_analyze_now).setOnClickListener { runManualAnalysis() }
        findViewById<MaterialButton>(R.id.ai_btn_mtf).setOnClickListener { runMtfAnalysis() }
        findViewById<MaterialButton>(R.id.ai_btn_ask).setOnClickListener { askAssistant() }

        findViewById<MaterialButton>(R.id.ai_btn_auth_settings).setOnClickListener {
            startActivity(Intent(this, AuthSettingsActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.ai_btn_nav_scanner).setOnClickListener {
            startActivity(Intent(this, ChartScannerActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.ai_btn_nav_history).setOnClickListener {
            startActivity(Intent(this, SignalsHistoryActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.ai_btn_nav_backtest).setOnClickListener {
            startActivity(Intent(this, BacktestActivity::class.java))
        }

        observeState()
        checkServerHealth()
    }

    private fun setupSpinners() {
        val assets = listOf("crypto", "forex")
        spAsset.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, assets)
        spAsset.setSelection(assets.indexOf(prefs.activeAssetClass).coerceAtLeast(0))

        val tfs = listOf("1m", "5m", "15m", "30m", "1h", "4h", "1d")
        spTimeframe.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, tfs)
        spTimeframe.setSelection(tfs.indexOf(prefs.activeTimeframe).coerceAtLeast(4))
    }

    private fun persistSelection() {
        val sym = etSymbol.text.toString().trim().uppercase().ifEmpty { "BTCUSDT" }
        prefs.activeSymbol = sym
        prefs.activeAssetClass = spAsset.selectedItem?.toString() ?: "crypto"
        prefs.activeTimeframe = spTimeframe.selectedItem?.toString() ?: "1h"
    }

    private fun observeState() {
        lifecycleScope.launch {
            AiRobotController.latestSignal.collectLatest { sig ->
                if (sig != null) renderSignal(sig)
            }
        }
        lifecycleScope.launch {
            AiRobotController.connectionLabel.collectLatest { label ->
                tvConnStatus.text = label
                val color = if (AiRobotController.isOnline.value) R.color.ai_buy else R.color.ai_sell
                tvConnStatus.setTextColor(ContextCompat.getColor(this@AiPanelActivity, color))
            }
        }
    }

    private fun updateRobotStateLabel(active: Boolean) {
        tvRobotState.text = if (active) {
            "ON — Auto analyzing ${prefs.activeSymbol} (${prefs.activeTimeframe})"
        } else {
            "OFF — Auto analysis paused"
        }
    }

    private fun checkServerHealth() {
        if (!prefs.isServerConfigured()) {
            AiRobotController.setConnectionStatus(false, "Backend: Not set • Direct Live Crypto: Ready")
            return
        }
        tvConnStatus.text = "Server: Checking…"
        tvConnStatus.setTextColor(ContextCompat.getColor(this, R.color.ai_wait))
        lifecycleScope.launch {
            when (val res = api.checkHealth()) {
                is ApiResult.Success -> {
                    val ok = res.data.database.connected
                    val forexCfg = res.data.providers["forex"]?.configured == true
                    val aiCfg = res.data.providers["ai_vision"]?.configured == true
                    val label = if (ok) {
                        "Online • DB OK • Forex:${if (forexCfg) "OK" else "Key?"} • AI:${if (aiCfg) "OK" else "Key?"}"
                    } else {
                        "Degraded • Database offline"
                    }
                    AiRobotController.setConnectionStatus(ok, label)
                }
                is ApiResult.Error -> {
                    AiRobotController.setConnectionStatus(false, "Backend offline • Direct Live Crypto: Ready")
                }
            }
        }
    }

    private fun runManualAnalysis() {
        persistSelection()
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            val res = if (prefs.isServerConfigured() && prefs.isLoggedIn()) {
                api.requestSignal(prefs.activeSymbol, prefs.activeAssetClass, prefs.activeTimeframe)
            } else if (prefs.activeAssetClass == "crypto") {
                com.guru.quantbot.ai_upgrade.data.DirectCryptoEngine.analyzeLive(prefs.activeSymbol, prefs.activeTimeframe)
            } else {
                ApiResult.Error("Forex requires your backend server URL + Forex API key (TwelveData/AlphaVantage/OANDA). Tap Server to configure.")
            }
            progress.visibility = View.GONE
            when (res) {
                is ApiResult.Success -> {
                    com.guru.quantbot.ai_upgrade.data.LocalSignalStore(this@AiPanelActivity).saveSignal(res.data)
                    AiRobotController.setLatestSignal(res.data)
                    renderSignal(res.data)
                }
                is ApiResult.Error -> {
                    renderError(res.message)
                }
            }
        }
    }

    private fun runMtfAnalysis() {
        persistSelection()
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            val res = if (prefs.isServerConfigured() && prefs.isLoggedIn()) {
                api.requestMultiTimeframe(prefs.activeSymbol, prefs.activeAssetClass)
            } else if (prefs.activeAssetClass == "crypto") {
                com.guru.quantbot.ai_upgrade.data.DirectCryptoEngine.analyzeMultiTimeframe(prefs.activeSymbol)
            } else {
                ApiResult.Error("Forex MTF requires your backend server URL + Forex API key.")
            }
            progress.visibility = View.GONE
            when (res) {
                is ApiResult.Success -> {
                    val mtf = res.data
                    setBadge(mtf.consensusAction)
                    tvSigMeta.text = "${mtf.symbol} • MTF (15m/1h/4h) • ${"%.1f".format(mtf.consensusConfidence)}%"
                    tvSigLevels.text = mtf.timeframeResults.joinToString("\n") {
                        "${it.timeframe}: ${it.action} (${"%.0f".format(it.confidence)}%) • Entry ${it.entryPrice ?: "—"}"
                    }
                    tvSigIndicators.text = "Multi-timeframe consensus"
                    tvSigExplanation.text = mtf.alignmentSummary
                    tvSigTimestamp.text = mtf.timeframeResults.lastOrNull()?.dataProvider ?: ""
                }
                is ApiResult.Error -> renderError(res.message)
            }
        }
    }

    private fun askAssistant() {
        persistSelection()
        val q = etQuestion.text.toString().trim()
        if (q.isEmpty()) return
        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            if (prefs.isServerConfigured() && prefs.isLoggedIn()) {
                val res = api.askAssistant(q, prefs.activeSymbol, prefs.activeAssetClass, prefs.activeTimeframe)
                progress.visibility = View.GONE
                when (res) {
                    is ApiResult.Success -> {
                        tvAssistantReply.text = "${res.data.answer}\n\n[Source: ${res.data.provider}]"
                        res.data.groundedSignal?.let { renderSignal(it) }
                    }
                    is ApiResult.Error -> tvAssistantReply.text = "Error: ${res.message}"
                }
            } else if (prefs.activeAssetClass == "crypto") {
                val res = com.guru.quantbot.ai_upgrade.data.DirectCryptoEngine.analyzeLive(prefs.activeSymbol, prefs.activeTimeframe)
                progress.visibility = View.GONE
                when (res) {
                    is ApiResult.Success -> {
                        val s = res.data
                        com.guru.quantbot.ai_upgrade.data.LocalSignalStore(this@AiPanelActivity).saveSignal(s)
                        renderSignal(s)
                        tvAssistantReply.text = buildString {
                            appendLine("Live Quant Summary for ${s.symbol} (${s.timeframe}):")
                            appendLine("• Signal: ${s.action} (${s.confidence}% confidence)")
                            appendLine("• Trend: ${s.trend}")
                            appendLine("• Entry: ${s.entryPrice ?: "—"} | SL: ${s.stopLoss ?: "—"} | TP: ${s.takeProfit ?: "—"}")
                            if (s.reasons.isNotEmpty()) appendLine("• Reasons: ${s.reasons.take(4).joinToString("; ")}")
                            appendLine("\n(For open-ended AI chat, connect your backend server with Gemini/OpenAI key under Server.)")
                        }
                    }
                    is ApiResult.Error -> tvAssistantReply.text = "Error: ${res.message}"
                }
            } else {
                progress.visibility = View.GONE
                tvAssistantReply.text = "Configure your backend server URL + API keys under Server for Forex and LLM Q&A."
            }
        }
    }

    private fun renderSignal(sig: SignalDto) {
        setBadge(sig.action)
        tvSigMeta.text = "${sig.symbol} • ${sig.timeframe} • ${sig.trend} • ${"%.1f".format(sig.confidence)}%"
        tvSigLevels.text = "Entry: ${sig.entryPrice ?: "—"}  |  SL: ${sig.stopLoss ?: "—"}  |  TP: ${sig.takeProfit ?: "—"}"
        val rsi = sig.indicators["rsi_14"] ?: "—"
        val macd = sig.indicators["macd_hist"] ?: "—"
        val ema9 = sig.indicators["ema_9"] ?: "—"
        val pats = if (sig.patterns.isNotEmpty()) " | Patterns: ${sig.patterns.joinToString()}" else ""
        tvSigIndicators.text = "RSI: $rsi  •  MACD Hist: $macd  •  EMA9: $ema9$pats"
        val reasonsText = if (sig.reasons.isNotEmpty()) "\n\nReasons:\n• " + sig.reasons.joinToString("\n• ") else ""
        tvSigExplanation.text = sig.explanation + reasonsText
        tvSigTimestamp.text = "Timestamp: ${sig.signalTimestamp}  •  Provider: ${sig.dataProvider}"
    }

    private fun renderError(message: String) {
        setBadge("OFFLINE")
        tvSigMeta.text = "Analysis unavailable"
        tvSigLevels.text = "Entry: —  |  SL: —  |  TP: —"
        tvSigIndicators.text = ""
        tvSigExplanation.text = message
        tvSigTimestamp.text = ""
    }

    private fun setBadge(action: String) {
        tvSigAction.text = action
        val colorRes = when (action.uppercase()) {
            "BUY" -> R.color.ai_buy
            "SELL" -> R.color.ai_sell
            "WAIT" -> R.color.ai_wait
            else -> R.color.ai_offline
        }
        tvSigAction.setBackgroundColor(ContextCompat.getColor(this, colorRes))
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
