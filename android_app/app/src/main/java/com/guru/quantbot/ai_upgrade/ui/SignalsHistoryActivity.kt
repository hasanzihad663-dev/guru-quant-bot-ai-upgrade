package com.guru.quantbot.ai_upgrade.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.guru.quantbot.R
import com.guru.quantbot.ai_upgrade.data.ApiClient
import com.guru.quantbot.ai_upgrade.data.ApiResult
import com.guru.quantbot.ai_upgrade.data.SecurePreferences
import com.guru.quantbot.ai_upgrade.data.SignalDto
import kotlinx.coroutines.launch

class SignalsHistoryActivity : AppCompatActivity() {

    private lateinit var api: ApiClient
    private lateinit var tvStatus: TextView
    private val adapter = SignalAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.ai_activity_signals_history)

        api = ApiClient(SecurePreferences(this))
        tvStatus = findViewById(R.id.ai_tv_history_status)

        val rv = findViewById<RecyclerView>(R.id.ai_rv_signals)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        findViewById<MaterialButton>(R.id.ai_btn_sync_now).setOnClickListener { syncCloud() }
        loadHistory()
    }

    private fun loadHistory() {
        val prefs = SecurePreferences(this)
        if (!prefs.isServerConfigured() || !prefs.isLoggedIn()) {
            val local = com.guru.quantbot.ai_upgrade.data.LocalSignalStore(this).getSignals()
            adapter.submit(local)
            tvStatus.text = "${local.size} local real signal record(s) (connect Server to sync to cloud DB)."
            return
        }
        tvStatus.text = "Loading saved signals from database…"
        lifecycleScope.launch {
            when (val res = api.fetchSignalHistory(100)) {
                is ApiResult.Success -> {
                    adapter.submit(res.data)
                    tvStatus.text = "${res.data.size} cloud signal record(s) loaded."
                }
                is ApiResult.Error -> {
                    val local = com.guru.quantbot.ai_upgrade.data.LocalSignalStore(this@SignalsHistoryActivity).getSignals()
                    adapter.submit(local)
                    tvStatus.text = "Backend offline (${res.message}) — showing ${local.size} local record(s)."
                }
            }
        }
    }

    private fun syncCloud() {
        tvStatus.text = "Syncing with cloud database…"
        lifecycleScope.launch {
            when (val res = api.pullCloudSync()) {
                is ApiResult.Success -> {
                    tvStatus.text = "Synced ${res.data.signals.size} updated record(s) at ${res.data.serverTimestamp}"
                    loadHistory()
                }
                is ApiResult.Error -> {
                    tvStatus.text = "Sync failed: ${res.message}"
                }
            }
        }
    }

    private class SignalAdapter : RecyclerView.Adapter<SignalVH>() {
        private var items: List<SignalDto> = emptyList()

        fun submit(newItems: List<SignalDto>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SignalVH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.ai_item_signal_card, parent, false)
            return SignalVH(v)
        }

        override fun onBindViewHolder(holder: SignalVH, position: Int) = holder.bind(items[position])
        override fun getItemCount(): Int = items.size
    }

    private class SignalVH(view: View) : RecyclerView.ViewHolder(view) {
        private val tvAction: TextView = view.findViewById(R.id.ai_item_action)
        private val tvHeader: TextView = view.findViewById(R.id.ai_item_header)
        private val tvConf: TextView = view.findViewById(R.id.ai_item_conf)
        private val tvLevels: TextView = view.findViewById(R.id.ai_item_levels)
        private val tvReason: TextView = view.findViewById(R.id.ai_item_reason)
        private val tvTime: TextView = view.findViewById(R.id.ai_item_time)

        fun bind(s: SignalDto) {
            tvAction.text = s.action
            val colorRes = when (s.action) {
                "BUY" -> R.color.ai_buy
                "SELL" -> R.color.ai_sell
                else -> R.color.ai_wait
            }
            tvAction.setBackgroundColor(ContextCompat.getColor(itemView.context, colorRes))
            tvHeader.text = "${s.symbol} • ${s.timeframe} (${s.source})"
            tvConf.text = "${"%.1f".format(s.confidence)}%"
            tvLevels.text = "Entry: ${s.entryPrice ?: "—"} | SL: ${s.stopLoss ?: "—"} | TP: ${s.takeProfit ?: "—"}"
            tvReason.text = s.explanation
            tvTime.text = "${s.signalTimestamp} • ${s.dataProvider}"
        }
    }
}
