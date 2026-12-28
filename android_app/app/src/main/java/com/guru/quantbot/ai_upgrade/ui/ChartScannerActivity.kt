package com.guru.quantbot.ai_upgrade.ui

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.guru.quantbot.R
import com.guru.quantbot.ai_upgrade.data.ApiClient
import com.guru.quantbot.ai_upgrade.data.ApiResult
import com.guru.quantbot.ai_upgrade.data.SecurePreferences
import kotlinx.coroutines.launch

class ChartScannerActivity : AppCompatActivity() {

    private lateinit var prefs: SecurePreferences
    private lateinit var api: ApiClient
    private lateinit var ivPreview: ImageView
    private lateinit var etSymbol: EditText
    private lateinit var etTf: EditText
    private lateinit var tvResult: TextView
    private lateinit var progress: ProgressBar
    private var selectedUri: Uri? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            selectedUri = uri
            ivPreview.setImageURI(uri)
            tvResult.text = "Image selected. Tap Scan with AI to analyze."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.ai_activity_chart_scanner)

        prefs = SecurePreferences(this)
        api = ApiClient(prefs)

        ivPreview = findViewById(R.id.ai_iv_preview)
        etSymbol = findViewById(R.id.ai_et_scan_symbol)
        etTf = findViewById(R.id.ai_et_scan_tf)
        tvResult = findViewById(R.id.ai_tv_scan_result)
        progress = findViewById(R.id.ai_scan_progress)

        findViewById<MaterialButton>(R.id.ai_btn_pick_chart).setOnClickListener {
            pickImage.launch("image/*")
        }
        findViewById<MaterialButton>(R.id.ai_btn_run_scan).setOnClickListener {
            uploadAndScan()
        }
    }

    private fun uploadAndScan() {
        val uri = selectedUri
        if (uri == null) {
            Toast.makeText(this, "Select a chart screenshot first.", Toast.LENGTH_SHORT).show()
            return
        }
        if (!prefs.isLoggedIn()) {
            Toast.makeText(this, "Sign in under Server settings first.", Toast.LENGTH_LONG).show()
            return
        }

        val mime = contentResolver.getType(uri) ?: "image/png"
        val bytes = try {
            contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (e: Exception) {
            tvResult.text = "Unable to read selected image: ${e.message}"
            return
        } ?: return

        progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            val res = api.scanChartScreenshot(
                imageBytes = bytes,
                filename = "chart_upload.${if (mime.contains("jpeg")) "jpg" else "png"}",
                mimeType = mime,
                symbolHint = etSymbol.text.toString().trim(),
                timeframeHint = etTf.text.toString().trim(),
            )
            progress.visibility = View.GONE
            when (res) {
                is ApiResult.Success -> {
                    val s = res.data
                    val sb = StringBuilder()
                    sb.appendLine("SIGNAL: ${s.action} (${"%.1f".format(s.confidence)}% confidence)")
                    sb.appendLine("Symbol: ${s.symbol} | Timeframe: ${s.timeframe}")
                    sb.appendLine("Trend: ${s.trend}")
                    sb.appendLine("Entry: ${s.entryPrice ?: "—"} | SL: ${s.stopLoss ?: "—"} | TP: ${s.takeProfit ?: "—"}")
                    if (s.patterns.isNotEmpty()) sb.appendLine("Patterns: ${s.patterns.joinToString()}")
                    if (s.supportLevels.isNotEmpty()) sb.appendLine("Support: ${s.supportLevels.joinToString()}")
                    if (s.resistanceLevels.isNotEmpty()) sb.appendLine("Resistance: ${s.resistanceLevels.joinToString()}")
                    if (s.reasons.isNotEmpty()) {
                        sb.appendLine("\nReasons:")
                        s.reasons.forEach { sb.appendLine("• $it") }
                    }
                    sb.appendLine("\n${s.explanation}")
                    sb.appendLine("\nProvider: ${s.dataProvider} | ${s.signalTimestamp}")
                    tvResult.text = sb.toString()
                }
                is ApiResult.Error -> {
                    tvResult.text = "Scan failed (no fake signal generated):\n${res.message}"
                }
            }
        }
    }
}
