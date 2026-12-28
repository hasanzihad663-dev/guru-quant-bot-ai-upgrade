package com.guru.quantbot.ai_upgrade.ui

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.guru.quantbot.R
import com.guru.quantbot.ai_upgrade.data.ApiClient
import com.guru.quantbot.ai_upgrade.data.ApiResult
import com.guru.quantbot.ai_upgrade.data.SecurePreferences
import kotlinx.coroutines.launch

class AuthSettingsActivity : AppCompatActivity() {

    private lateinit var prefs: SecurePreferences
    private lateinit var api: ApiClient
    private lateinit var tvAuthState: TextView
    private lateinit var tvVaultStatus: TextView
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.ai_activity_auth_settings)

        prefs = SecurePreferences(this)
        api = ApiClient(prefs)

        val etUrl = findViewById<EditText>(R.id.ai_et_server_url)
        val etEmail = findViewById<EditText>(R.id.ai_et_email)
        val etPass = findViewById<EditText>(R.id.ai_et_password)
        val spProvider = findViewById<Spinner>(R.id.ai_sp_provider)
        val etApiKey = findViewById<EditText>(R.id.ai_et_api_key)

        tvAuthState = findViewById(R.id.ai_tv_auth_state)
        tvVaultStatus = findViewById(R.id.ai_tv_vault_status)
        tvLog = findViewById(R.id.ai_tv_settings_log)

        etUrl.setText(prefs.serverUrl)
        spProvider.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("gemini", "openai", "twelvedata", "alphavantage", "oanda")
        )
        refreshAuthLabel()
        if (prefs.isLoggedIn()) loadVaultStatus()

        findViewById<MaterialButton>(R.id.ai_btn_save_url).setOnClickListener {
            val url = etUrl.text.toString().trim().trimEnd('/')
            prefs.serverUrl = url
            tvLog.text = "Testing connection to $url …"
            lifecycleScope.launch {
                when (val res = api.checkHealth()) {
                    is ApiResult.Success -> {
                        tvLog.text = "Connected! Status=${res.data.status}, DB=${res.data.database.detail}"
                    }
                    is ApiResult.Error -> {
                        tvLog.text = "Connection failed: ${res.message}"
                    }
                }
            }
        }

        findViewById<MaterialButton>(R.id.ai_btn_login).setOnClickListener {
            prefs.serverUrl = etUrl.text.toString().trim().trimEnd('/')
            val email = etEmail.text.toString().trim()
            val pass = etPass.text.toString()
            lifecycleScope.launch {
                when (val res = api.login(email, pass)) {
                    is ApiResult.Success -> {
                        tvLog.text = "Signed in as ${res.data.user.email}"
                        refreshAuthLabel()
                        loadVaultStatus()
                    }
                    is ApiResult.Error -> tvLog.text = "Login failed: ${res.message}"
                }
            }
        }

        findViewById<MaterialButton>(R.id.ai_btn_register).setOnClickListener {
            prefs.serverUrl = etUrl.text.toString().trim().trimEnd('/')
            val email = etEmail.text.toString().trim()
            val pass = etPass.text.toString()
            lifecycleScope.launch {
                when (val res = api.register(email, pass)) {
                    is ApiResult.Success -> {
                        tvLog.text = "Account created & signed in: ${res.data.user.email}"
                        refreshAuthLabel()
                        loadVaultStatus()
                    }
                    is ApiResult.Error -> tvLog.text = "Register failed: ${res.message}"
                }
            }
        }

        findViewById<MaterialButton>(R.id.ai_btn_logout).setOnClickListener {
            lifecycleScope.launch {
                api.logoutRemote()
                refreshAuthLabel()
                tvVaultStatus.text = ""
                tvLog.text = "Logged out securely."
            }
        }

        findViewById<MaterialButton>(R.id.ai_btn_save_key).setOnClickListener {
            val provider = spProvider.selectedItem.toString()
            val key = etApiKey.text.toString().trim()
            if (key.length < 8) {
                tvLog.text = "Paste a valid API key first."
                return@setOnClickListener
            }
            lifecycleScope.launch {
                when (val res = api.upsertApiKey(provider, key)) {
                    is ApiResult.Success -> {
                        etApiKey.setText("")
                        tvLog.text = "Saved $provider encrypted on server (${res.data.keyHint}). Cleared from phone input."
                        loadVaultStatus()
                    }
                    is ApiResult.Error -> tvLog.text = "Vault error: ${res.message}"
                }
            }
        }
    }

    private fun refreshAuthLabel() {
        if (prefs.isLoggedIn()) {
            tvAuthState.text = "Signed in: ${prefs.userEmail ?: "authenticated"}"
            tvAuthState.setTextColor(ContextCompat.getColor(this, R.color.ai_buy))
        } else {
            tvAuthState.text = "Not signed in"
            tvAuthState.setTextColor(ContextCompat.getColor(this, R.color.ai_wait))
        }
    }

    private fun loadVaultStatus() {
        lifecycleScope.launch {
            when (val res = api.listApiKeys()) {
                is ApiResult.Success -> {
                    tvVaultStatus.text = if (res.data.isEmpty()) {
                        "No provider keys configured yet (Crypto works via Binance public API)."
                    } else {
                        res.data.joinToString("\n") { "• ${it.provider}: ${it.keyHint} (${it.source})" }
                    }
                }
                is ApiResult.Error -> {
                    tvVaultStatus.text = "Vault status unavailable: ${res.message}"
                }
            }
        }
    }
}
