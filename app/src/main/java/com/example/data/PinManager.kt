package com.example.data

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * PIN lock — PIN kokhono plain text-e rakha hoy na.
 * v9.8: nijer PIN PBKDF2-HMAC-SHA256 (150k iteration) + random
 * salt diye rakha hoy, tai phone theke hash ber koreo 5-digit
 * PIN brute-force onek dhire hobe. Ager version-er SHA-256 hash
 * thakle sothik PIN dilei auto PBKDF2-te migrate hoy — user-er
 * PIN bodlay na, data vange na. Default PIN sudhu legacy
 * install-er jonno; nijer PIN set korlei seta ar kaj kore na.
 */
class PinManager(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("pin_lock", Context.MODE_PRIVATE)

    private fun legacyHash(salt: String, pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun pbkdf2(saltHex: String, pin: String): String {
        val salt = saltHex.chunked(2)
            .map { it.toInt(16).toByte() }.toByteArray()
        val spec = PBEKeySpec(
            pin.toCharArray(), salt, PBKDF2_ITERATIONS, 256
        )
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec).encoded
        return key.joinToString("") { "%02x".format(it) }
    }

    fun verify(pin: String): Boolean {
        val storedHash = prefs.getString(KEY_HASH, null)
        val storedSalt = prefs.getString(KEY_SALT, null)
        if (storedHash != null && storedSalt != null) {
            val ok = if (prefs.getInt(KEY_HASH_VERSION, 1) >= 2) {
                MessageDigest.isEqual(
                    pbkdf2(storedSalt, pin).toByteArray(),
                    storedHash.toByteArray()
                )
            } else {
                MessageDigest.isEqual(
                    legacyHash(storedSalt, pin).toByteArray(),
                    storedHash.toByteArray()
                )
            }
            // Sothik PIN hole purano hash chupchap PBKDF2-te
            // migrate — eki PIN-i cholbe, user kichu bujhbe na
            if (ok && prefs.getInt(KEY_HASH_VERSION, 1) < 2) {
                changePin(pin)
            }
            return ok
        }
        return MessageDigest.isEqual(
            legacyHash(DEFAULT_SALT, pin).toByteArray(),
            DEFAULT_HASH.toByteArray()
        )
    }

    fun changePin(newPin: String) {
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val salt = saltBytes.joinToString("") { "%02x".format(it) }
        prefs.edit()
            .putString(KEY_SALT, salt)
            .putString(KEY_HASH, pbkdf2(salt, newPin))
            .putInt(KEY_HASH_VERSION, 2)
            .apply()
    }

    fun isCustomPinSet(): Boolean = prefs.contains(KEY_HASH)

    // Attempt limiting: 5 bar vul hole 60 second lockout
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
        private const val KEY_HASH_VERSION = "pin_hash_version"
        private const val PBKDF2_ITERATIONS = 150_000
        private const val KEY_SALT = "pin_salt"
        private const val KEY_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCK_UNTIL = "lock_until"
        private const val MAX_ATTEMPTS = 5
        private const val LOCKOUT_MS = 60_000L
        private const val DEFAULT_SALT = "guru-quant-bot-pin-v1"
        // Default PIN-er salted hash (plain PIN code-e nai)
        private const val DEFAULT_HASH =
            "1867150086f295bc486e0cbbf4bb5fdadbdcf1b2ac3853e98c9dab4fd26a7a1a"
    }
}
