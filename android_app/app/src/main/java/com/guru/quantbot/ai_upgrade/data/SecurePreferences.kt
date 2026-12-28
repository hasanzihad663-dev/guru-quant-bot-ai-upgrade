package com.guru.quantbot.ai_upgrade.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Encrypted local preferences for backend URL, JWT tokens, and robot state.
 * NEVER stores any third-party AI or market-data API keys on the device!
 */
class SecurePreferences(context: Context) {

    private val prefs: SharedPreferences = createPrefs(context.applicationContext)

    private fun createPrefs(ctx: Context): SharedPreferences {
        return try {
            val masterKey = MasterKey.Builder(ctx)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                ctx,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        } catch (_: Exception) {
            ctx.getSharedPreferences("${PREFS_NAME}_fallback", Context.MODE_PRIVATE)
        }
    }

    var serverUrl: String
        get() = prefs.getString(KEY_SERVER_URL, "https://YOUR-BACKEND-HOST")?.trimEnd('/') ?: ""
        set(value) = prefs.edit().putString(KEY_SERVER_URL, value.trim().trimEnd('/')).apply()

    var accessToken: String?
        get() = prefs.getString(KEY_ACCESS_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_ACCESS_TOKEN, value).apply()

    var refreshToken: String?
        get() = prefs.getString(KEY_REFRESH_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_REFRESH_TOKEN, value).apply()

    var userEmail: String?
        get() = prefs.getString(KEY_USER_EMAIL, null)
        set(value) = prefs.edit().putString(KEY_USER_EMAIL, value).apply()

    var robotEnabled: Boolean
        get() = prefs.getBoolean(KEY_ROBOT_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_ROBOT_ENABLED, value).apply()

    var activeSymbol: String
        get() = prefs.getString(KEY_SYMBOL, "BTCUSDT") ?: "BTCUSDT"
        set(value) = prefs.edit().putString(KEY_SYMBOL, value.uppercase().trim()).apply()

    var activeAssetClass: String
        get() = prefs.getString(KEY_ASSET_CLASS, "crypto") ?: "crypto"
        set(value) = prefs.edit().putString(KEY_ASSET_CLASS, value).apply()

    var activeTimeframe: String
        get() = prefs.getString(KEY_TIMEFRAME, "1h") ?: "1h"
        set(value) = prefs.edit().putString(KEY_TIMEFRAME, value).apply()

    var lastSyncTimestamp: String?
        get() = prefs.getString(KEY_LAST_SYNC, null)
        set(value) = prefs.edit().putString(KEY_LAST_SYNC, value).apply()

    fun isLoggedIn(): Boolean = !accessToken.isNullOrBlank()

    fun isServerConfigured(): Boolean {
        val url = serverUrl
        return (url.startsWith("https://") || url.startsWith("http://")) && !url.contains("YOUR-BACKEND-HOST")
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(KEY_USER_EMAIL)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "guru_ai_upgrade_secure_prefs"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_REFRESH_TOKEN = "refresh_token"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_ROBOT_ENABLED = "robot_enabled"
        private const val KEY_SYMBOL = "active_symbol"
        private const val KEY_ASSET_CLASS = "active_asset_class"
        private const val KEY_TIMEFRAME = "active_timeframe"
        private const val KEY_LAST_SYNC = "last_sync_ts"
    }
}
