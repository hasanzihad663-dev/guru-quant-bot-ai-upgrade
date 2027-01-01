package com.example.data

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class AccessExpiry(val label: String, val days: Long) {
    ONE_DAY("1 din", 1),
    SEVEN_DAYS("7 din", 7),
    THIRTY_DAYS("30 din", 30),
    UNLIMITED("Unlimited", 0)
}

sealed class AccessCodeResult {
    data class Valid(val expiryEpochDay: Long) : AccessCodeResult()
    data class Expired(val expiryEpochDay: Long) : AccessCodeResult()
    object Invalid : AccessCodeResult()
}

/**
 * Onno mobile-er jonno offline access code.
 *
 * Code HMAC-signed: owner-er app theke banano code onno phone-e
 * internet charai verify hoy. Code-er meyad mane oi somoyer moddhe
 * code ta use korte hobe; ekbar nijer PIN set hole oi phone-e ar
 * code lagbe na. Offline bole banano code revoke kora jay na —
 * meyad sesh na howa porjonto kaj korbe, UI-te eta clear bola ache.
 * Code plain text-e kothao save/log kora hoy na.
 */
object AccessCode {
    private const val PREFIX = "GURU"
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private const val PAYLOAD_BYTES = 9   // version(1) + expiryDay(4) + nonce(4)
    private const val MAC_BYTES = 6

    // Embedded key tukro tukro kore rakha (offline verify-er jonno).
    // APK theke ber kora somvob — tai code sabdhane share korte hobe,
    // eta UI-teo bola ache.
    private fun keyBytes(): ByteArray {
        val a = byteArrayOf(0x47, 0x75, 0x72, 0x75, 0x51, 0x75, 0x61, 0x6E)
        val b = byteArrayOf(0x74, 0x42, 0x6F, 0x74, 0x2D, 0x73, 0x68, 0x61)
        val c = byteArrayOf(0x72, 0x65, 0x2D, 0x6B, 0x65, 0x79, 0x2D, 0x76)
        val d = byteArrayOf(0x31, 0x2D, 0x39, 0x66, 0x33, 0x61, 0x63, 0x37)
        return a + b + c + d
    }

    private fun mac(payload: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(keyBytes(), "HmacSHA256"))
        return mac.doFinal(payload).copyOf(MAC_BYTES)
    }

    fun generate(expiry: AccessExpiry, todayEpochDay: Long = LocalDate.now().toEpochDay()): String {
        val expiryDay = if (expiry.days == 0L) 0L else todayEpochDay + expiry.days
        val nonce = ByteArray(4).also { SecureRandom().nextBytes(it) }
        val payload = ByteArray(PAYLOAD_BYTES)
        payload[0] = 1
        payload[1] = (expiryDay shr 24).toByte()
        payload[2] = (expiryDay shr 16).toByte()
        payload[3] = (expiryDay shr 8).toByte()
        payload[4] = expiryDay.toByte()
        nonce.copyInto(payload, 5)
        val full = payload + mac(payload)
        val encoded = encodeBase32(full)
        return PREFIX + "-" + encoded.chunked(6).joinToString("-")
    }

    fun verify(
        code: String,
        todayEpochDay: Long = LocalDate.now().toEpochDay()
    ): AccessCodeResult {
        val cleaned = code.uppercase()
            .replace(Regex("[^0-9A-Z]"), "")
            .removePrefix(PREFIX)
        val bytes = decodeBase32(cleaned) ?: return AccessCodeResult.Invalid
        if (bytes.size != PAYLOAD_BYTES + MAC_BYTES) return AccessCodeResult.Invalid
        if (bytes[0] != 1.toByte()) return AccessCodeResult.Invalid
        val payload = bytes.copyOf(PAYLOAD_BYTES)
        val givenMac = bytes.copyOfRange(PAYLOAD_BYTES, bytes.size)
        if (!MessageDigest.isEqual(mac(payload), givenMac)) {
            return AccessCodeResult.Invalid
        }
        val expiryDay = ((payload[1].toLong() and 0xFF) shl 24) or
            ((payload[2].toLong() and 0xFF) shl 16) or
            ((payload[3].toLong() and 0xFF) shl 8) or
            (payload[4].toLong() and 0xFF)
        return if (expiryDay == 0L || expiryDay >= todayEpochDay) {
            AccessCodeResult.Valid(expiryDay)
        } else {
            AccessCodeResult.Expired(expiryDay)
        }
    }

    private fun encodeBase32(bytes: ByteArray): String {
        val sb = StringBuilder()
        var buffer = 0L
        var bits = 0
        for (b in bytes) {
            buffer = (buffer shl 8) or (b.toLong() and 0xFF)
            bits += 8
            while (bits >= 5) {
                bits -= 5
                sb.append(ALPHABET[((buffer shr bits) and 31).toInt()])
            }
        }
        if (bits > 0) {
            sb.append(ALPHABET[((buffer shl (5 - bits)) and 31).toInt()])
        }
        return sb.toString()
    }

    private fun decodeBase32(text: String): ByteArray? {
        // Manush vul kore O/I/L likhle thik kore neya hoy
        val normalized = text
            .replace('O', '0').replace('I', '1').replace('L', '1')
            .replace('U', 'V')
        var buffer = 0L
        var bits = 0
        val out = mutableListOf<Byte>()
        for (ch in normalized) {
            val v = ALPHABET.indexOf(ch)
            if (v < 0) return null
            buffer = (buffer shl 5) or v.toLong()
            bits += 5
            if (bits >= 8) {
                bits -= 8
                out.add(((buffer shr bits) and 0xFF).toByte())
            }
        }
        return out.toByteArray()
    }
}

/** Ei phone-e access activate hoyeche kina (hash chara kichu save hoy na). */
class AccessManager(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("pin_lock", Context.MODE_PRIVATE)

    fun isActivated(): Boolean = prefs.getBoolean(KEY_ACTIVATED, false)

    fun markActivated() {
        prefs.edit().putBoolean(KEY_ACTIVATED, true).apply()
    }

    fun legacyPromptDone(): Boolean = prefs.getBoolean(KEY_LEGACY_PROMPT, false)

    /**
     * Role: Admin sudhu Zihad. Owner hisebe prothom setup korle ba
     * ager version theke update hole (legacy install) admin; access
     * code diye dhukle user — se code banate parbe na.
     */
    fun markAdmin() {
        prefs.edit().putString(KEY_ROLE, ROLE_ADMIN).apply()
    }

    fun markUser() {
        prefs.edit().putString(KEY_ROLE, ROLE_USER).apply()
    }

    fun isAdminDevice(context: Context): Boolean {
        return when (prefs.getString(KEY_ROLE, null)) {
            ROLE_ADMIN -> true
            ROLE_USER -> false
            // Role set nai: ager version theke update = owner-er phone
            else -> isLegacyInstall(context)
        }
    }

    fun markLegacyPromptDone() {
        prefs.edit().putBoolean(KEY_LEGACY_PROMPT, true).apply()
    }

    companion object {
        private const val KEY_ACTIVATED = "access_activated"
        private const val KEY_LEGACY_PROMPT = "legacy_pin_prompt_done"
        private const val KEY_ROLE = "access_role"
        private const val ROLE_ADMIN = "admin"
        private const val ROLE_USER = "user"

        /**
         * Ager version theke update hole true (firstInstall ar
         * lastUpdate alada). Fresh install-e false — tokhon prothom
         * bar nijer PIN / access code setup asbe. Existing user-er
         * PIN evabe vange na.
         */
        fun isLegacyInstall(context: Context): Boolean {
            return try {
                val info = context.packageManager
                    .getPackageInfo(context.packageName, 0)
                info.lastUpdateTime - info.firstInstallTime > 60_000L
            } catch (_: Exception) {
                false
            }
        }
    }
}
