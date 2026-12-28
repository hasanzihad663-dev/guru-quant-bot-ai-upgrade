package com.guru.quantbot.ai_upgrade.ui

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.guru.quantbot.R
import com.guru.quantbot.ai_upgrade.data.ApiClient
import com.guru.quantbot.ai_upgrade.data.ApiResult
import com.guru.quantbot.ai_upgrade.data.SecurePreferences
import kotlinx.coroutines.launch

class BacktestActivity : AppCompatActivity() {

    private lateinit var prefs: SecurePreferences
    private lateinit var api: ApiClient

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.ai_activity_backtest)

        prefs = SecurePreferences(this)
        api = ApiClient(prefs)

        val etSymbol = findViewById<EditText>(R.id.ai_et_bt_symbol)
        val spStrategy = findViewById<Spinner>(R.id.ai_sp_bt_strategy)
        val spTf = findViewById<Spinner>(R.id.ai_sp_bt_tf)
        val etCapital = findViewById<EditText>(R.id.ai_et_bt_capital)
        val progress = findViewById<ProgressBar>(R.id.ai_bt_progress)
        val tvResult = findViewById<TextView>(R.id.ai_tv_bt_result)

        etSymbol.setText(prefs.activeSymbol)
        spStrategy.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("ema_rsi_macd", "ema_crossover")
        )
        spTf.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("15m", "1h", "4h", "1d")
        )
        spTf.setSelection(1)

        findViewById<MaterialButton>(R.id.ai_btn_run_bt).setOnClickListener {
            val sym = etSymbol.text.toString().trim().uppercase()
            val strategy = spStrategy.selectedItem.toString()
            val tf = spTf.selectedItem.toString()
            val capital = etCapital.text.toString().toDoubleOrNull() ?: 10000.0
            val assetClass = if (sym.endsWith("USDT")) "crypto" else "forex"

            progress.visibility = View.VISIBLE
            lifecycleScope.launch {
                val res = if (prefs.isServerConfigured() && prefs.isLoggedIn()) {
                    api.runBacktest(sym, assetClass, tf, strategy, capital)
                } else if (assetClass == "crypto") {
                    com.guru.quantbot.ai_upgrade.data.DirectCryptoEngine.runBacktestLive(sym, tf, strategy, capital)
                } else {
                    ApiResult.Error("Forex backtesting requires your backend server URL + Forex API key.")
                }
                progress.visibility = View.GONE
                when (res) {
                    is ApiResult.Success -> {
                        val b = res.data
                        tvResult.text = buildString {
                            appendLine("BACKTEST COMPLETE (${b.provider})")
                            appendLine("Symbol: ${b.symbol} • ${b.timeframe}")
                            appendLine("Strategy: ${b.strategy}")
                            appendLine("Bars Tested: ${b.barsTested}")
                            appendLine("---------------------------")
                            appendLine("Initial Capital: $${"%.2f".format(b.initialCapital)}")
                            appendLine("Final Equity:    $${"%.2f".format(b.finalEquity)}")
                            appendLine("Total Return:    ${"%.2f".format(b.totalReturnPct)}%")
                            appendLine("Total Trades:    ${b.totalTrades} (W:${b.winningTrades} / L:${b.losingTrades})")
                            appendLine("Win Rate:        ${"%.2f".format(b.winRatePct)}%")
                            appendLine("Profit Factor:   ${"%.2f".format(b.profitFactor)}")
                            appendLine("Max Drawdown:    ${"%.2f".format(b.maxDrawdownPct)}%")
                        }
                    }
                    is ApiResult.Error -> {
                        tvResult.text = "Backtest failed:\n${res.message}"
                    }
                }
            }
        }
    }
}
