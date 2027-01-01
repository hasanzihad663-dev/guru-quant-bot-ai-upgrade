package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * OPTIONAL feature — original app-e API key chilo na ("No trading exchange keys
 * are requested or stored"). Future-e lagle jate safe vabe rakha jay tai
 * Android Keystore AES-GCM diye encrypted storage deya holo.
 * Paper mode default; live order path ekhane enable kora nai.
 */
class SecureKeyStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("secure_keys", Context.MODE_PRIVATE)

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun saveApiCredentials(apiKey: String, apiSecret: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val payload = "$apiKey\n$apiSecret".toByteArray(Charsets.UTF_8)
        val encrypted = cipher.doFinal(payload)
        prefs.edit()
            .putString(KEY_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(KEY_DATA, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
    }

    fun hasApiCredentials(): Boolean = prefs.contains(KEY_DATA)

    // ---- Generic secret (v1.5 Telegram bot token) ----
    // Keystore AES-GCM encrypted, plain text-e save/log hoy na.
    fun saveSecret(name: String, value: String) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString("iv_$name", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(
                "data_$name",
                Base64.encodeToString(encrypted, Base64.NO_WRAP)
            )
            .apply()
    }

    fun loadSecret(name: String): String? {
        val iv = prefs.getString("iv_$name", null) ?: return null
        val data = prefs.getString("data_$name", null) ?: return null
        return runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE, getOrCreateKey(),
                GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP))
            )
            String(
                cipher.doFinal(Base64.decode(data, Base64.NO_WRAP)),
                Charsets.UTF_8
            )
        }.getOrNull()
    }

    fun hasSecret(name: String): Boolean = prefs.contains("data_$name")

    fun clearSecret(name: String) {
        prefs.edit().remove("iv_$name").remove("data_$name").apply()
    }

    fun clearApiCredentials() {
        prefs.edit().remove(KEY_IV).remove(KEY_DATA).apply()
    }

    /** Shudhu signing-er jonno vitore use hoy; UI-te secret kokhono dekhano hoy na. */
    private fun loadApiCredentials(): Pair<String, String>? {
        val iv = prefs.getString(KEY_IV, null) ?: return null
        val data = prefs.getString(KEY_DATA, null) ?: return null
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(
            Cipher.DECRYPT_MODE, getOrCreateKey(),
            GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP))
        )
        val plain = String(
            cipher.doFinal(Base64.decode(data, Base64.NO_WRAP)), Charsets.UTF_8
        )
        val parts = plain.split("\n", limit = 2)
        return if (parts.size == 2) parts[0] to parts[1] else null
    }

    /**
     * Generic HMAC-SHA256 signed-request helper (Binance-style).
     * PAPER MODE: eta shudhu signature banay, kono order pathay na.
     * Live trading chalu korte hole alada kore explicit confirmation shoho
     * order function likhte hobe — iccha korei ekhane rakha hoyni.
     */
    fun signPaperRequest(queryString: String): String? {
        val (_, secret) = loadApiCredentials() ?: return null
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return mac.doFinal(queryString.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    companion object {
        private const val ALIAS = "guru_quant_keystore_key"
        private const val KEY_IV = "iv"
        private const val KEY_DATA = "data"
        const val PAPER_MODE = true
        const val TELEGRAM_TOKEN = "telegram_bot_token"
        const val TWELVEDATA_KEY = "twelvedata_api_key"
        const val ALPHAVANTAGE_KEY = "alphavantage_api_key"
        const val FINNHUB_KEY = "finnhub_api_key"
    }
}
