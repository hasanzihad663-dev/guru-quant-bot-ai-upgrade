package com.example.data

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * PIN lock — PIN kokhono plain text-e rakha hoy na.
 * Default PIN-er shudhu salted SHA-256 hash code-e ache;
 * user PIN bodlale notun hash + random salt save hoy.
 */
class PinManager(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("pin_lock", Context.MODE_PRIVATE)

    private fun hash(salt: String, pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verify(pin: String): Boolean {
        val storedHash = prefs.getString(KEY_HASH, null)
        val storedSalt = prefs.getString(KEY_SALT, null)
        return if (storedHash != null && storedSalt != null) {
            MessageDigest.isEqual(
                hash(storedSalt, pin).toByteArray(),
                storedHash.toByteArray()
            )
        } else {
            MessageDigest.isEqual(
                hash(DEFAULT_SALT, pin).toByteArray(),
                DEFAULT_HASH.toByteArray()
            )
        }
    }

    fun changePin(newPin: String) {
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val salt = saltBytes.joinToString("") { "%02x".format(it) }
        prefs.edit()
            .putString(KEY_SALT, salt)
            .putString(KEY_HASH, hash(salt, newPin))
            .apply()
    }

    fun isCustomPinSet(): Boolean = prefs.contains(KEY_HASH)

    // Attempt limiting: 5 bar vul hole 30 second lockout
    fun recordFailedAttempt(): Long {
        val attempts = prefs.getInt(KEY_ATTEMPTS, 0) + 1
        val lockUntil = if (attempts >= MAX_ATTEMPTS) {
            System.currentTimeMillis() + LOCKOUT_MS
        } else 0L
        prefs.edit()
            .putInt(KEY_ATTEMPTS, if (lockUntil > 0) 0 else attempts)
            .putLong(KEY_LOCK_UNTIL, lockUntil)
            .apply()
        return lockUntil
    }

    fun failedAttempts(): Int = prefs.getInt(KEY_ATTEMPTS, 0)

    fun lockoutRemainingMs(): Long =
        (prefs.getLong(KEY_LOCK_UNTIL, 0L) - System.currentTimeMillis())
            .coerceAtLeast(0L)

    fun resetAttempts() {
        prefs.edit().putInt(KEY_ATTEMPTS, 0).putLong(KEY_LOCK_UNTIL, 0L).apply()
    }

    companion object {
        private const val KEY_HASH = "pin_hash"
        private const val KEY_SALT = "pin_salt"
        private const val KEY_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCK_UNTIL = "lock_until"
        private const val MAX_ATTEMPTS = 5
        private const val LOCKOUT_MS = 30_000L
        private const val DEFAULT_SALT = "guru-quant-bot-pin-v1"
        // Default PIN-er salted hash (plain PIN code-e nai)
        private const val DEFAULT_HASH =
            "1867150086f295bc486e0cbbf4bb5fdadbdcf1b2ac3853e98c9dab4fd26a7a1a"
    }
}
