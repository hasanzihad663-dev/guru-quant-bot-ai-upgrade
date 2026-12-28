package com.guru.quantbot.ai_upgrade.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Lightweight local cache storing ONLY real signals computed by the backend or DirectCryptoEngine
 * so Signal History works immediately on-device and syncs once backend is configured.
 */
class LocalSignalStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("guru_ai_local_signals", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveSignal(signal: SignalDto) {
        val current = getSignals().toMutableList()
        current.add(0, signal)
        val trimmed = current.take(100)
        prefs.edit().putString(KEY_LIST, gson.toJson(trimmed)).apply()
    }

    fun getSignals(): List<SignalDto> {
        val raw = prefs.getString(KEY_LIST, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<SignalDto>>() {}.type
            gson.fromJson(raw, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val KEY_LIST = "signals_json"
    }
}
