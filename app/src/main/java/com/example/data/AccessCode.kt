package com.example.data

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class AccessExpiry(val label: String, val days: Long, val priceTaka: Int) {
    SEVEN_DAYS("7 din · 200 taka", 7, 200),
    THIRTY_DAYS("30 din · 600 taka", 30, 600),
    UNLIMITED("Lifetime · 1000 taka", 0, 1000)
}

/** v10.0 plan/free-scan niyom (pure logic, test kora jay). */
object PlanPolicy {
    const val FREE_DAILY_SCAN_LIMIT = 6
    const val PLAN_TEXT =
        "Free: daily 6 scan · 7 din 200 taka · 30 din 600 taka · " +
            "Lifetime 1000 taka (code thakle unlimited scan)"

    /** planExpiryDay: null = plan nai, 0 = lifetime, onno = expiry epoch day. */
    fun hasUnlimited(
        isAdmin: Boolean,
        planExpiryDay: Long?,
        legacyActivated: Boolean,
        todayEpochDay: Long
    ): Boolean = when {
        isAdmin -> true
        planExpiryDay == 0L -> true
        planExpiryDay != null -> planExpiryDay >= todayEpochDay
        // v10-er age code diye activated purano user vangbe na
        legacyActivated -> true
        else -> false
    }

    // v10.0 rewarded ad: 2ta ad dekhle +2 free scan
    const val ADS_PER_REWARD = 2
    const val SCANS_PER_REWARD = 2

    fun freeLeft(usedToday: Int, bonusToday: Int = 0): Int =
        (FREE_DAILY_SCAN_LIMIT + bonusToday - usedToday).coerceAtLeast(0)

    fun canFreeScan(usedToday: Int, bonusToday: Int = 0): Boolean =
        usedToday < FREE_DAILY_SCAN_LIMIT + bonusToday

    /**
     * v10.1: free user-er PIN lagbe na — free free thakbe.
     * Admin ar code/VIP user-er PIN ager motoi.
     * freeChosen = Free Use choose koreche ba ager free user (role user, activated na).
     */
    fun needsPin(isAdmin: Boolean, activated: Boolean, freeChosen: Boolean): Boolean =
        isAdmin || activated || !freeChosen

    /** Ekta ad sesh hole progress + granted scan (2 ad = +2 scan). */
    fun nextAdProgress(currentProgress: Int): Pair<Int, Int> {
        val next = currentProgress + 1
        return if (next >= ADS_PER_REWARD) 0 to SCANS_PER_REWARD
        else next to 0
    }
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
 * internet charai verify hoy. v10.0: code-er meyad-i plan-er meyad
 * (7 din 200 / 30 din 600 / Lifetime 1000 taka); meyad sesh hole
 * daily 6ta free scan-e fire jabe, notun code dile abar unlimited.
 * Code chara-o daily 6ta free scan (floating icon shoho). Offline
 * bole banano code revoke kora jay na —
 * meyad sesh na howa porjonto kaj korbe, UI-te eta clear bola ache.
 * Code plain text-e kothao save/log kora hoy na.
 *
 * v9.8 security: notun code v2 — lomba nonce (8 byte) + lomba
 * MAC (12 byte, ager 6), tai guess/brute-force pray osombhob.
 * Ager v1 code-o verify hobe (user-ke deya code vangbe na).
 * Sotyi kotha: offline symmetric key app-er bhitorei thake, tai
 * keu APK/code khule key ber korle code banate parbe — server
 * chara eta puropuri bondho kora jay na. Tai code sabdhane
 * share korte hobe, ar vul code try-e lockout ache.
 */
object AccessCode {
    private const val PREFIX = "GURU"
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private const val PAYLOAD_BYTES = 9   // v1: version(1) + expiryDay(4) + nonce(4)
    private const val MAC_BYTES = 6
    private const val PAYLOAD_BYTES_V2 = 13 // v2: version(1) + expiryDay(4) + nonce(8)
    private const val MAC_BYTES_V2 = 12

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

    private fun mac(payload: ByteArray, macBytes: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        // Version onujayi alada domain key — v1 code v2 hisebe
        // ba ulta-ta chalano jabe na
        val domain = if (payload[0] == 2.toByte()) {
            "guru-access-v2".toByteArray(Charsets.UTF_8)
        } else {
            "guru-access-v1".toByteArray(Charsets.UTF_8)
        }
        val key = MessageDigest.getInstance("SHA-256")
            .digest(keyBytes() + domain)
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(payload).copyOf(macBytes)
    }

    /** v1 MAC (ager code verify-er jonno, hুবহু ager niyom). */
    private fun macV1(payload: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(keyBytes(), "HmacSHA256"))
        return mac.doFinal(payload).copyOf(MAC_BYTES)
    }

    fun generate(expiry: AccessExpiry, todayEpochDay: Long = LocalDate.now().toEpochDay()): String {
        val expiryDay = if (expiry.days == 0L) 0L else todayEpochDay + expiry.days
        val nonce = ByteArray(8).also { SecureRandom().nextBytes(it) }
        val payload = ByteArray(PAYLOAD_BYTES_V2)
        payload[0] = 2
        payload[1] = (expiryDay shr 24).toByte()
        payload[2] = (expiryDay shr 16).toByte()
        payload[3] = (expiryDay shr 8).toByte()
        payload[4] = expiryDay.toByte()
        nonce.copyInto(payload, 5)
        val full = payload + mac(payload, MAC_BYTES_V2)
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
        val (payloadBytes, macBytes) = when {
            bytes.size == PAYLOAD_BYTES + MAC_BYTES &&
                bytes[0] == 1.toByte() -> PAYLOAD_BYTES to MAC_BYTES
            bytes.size == PAYLOAD_BYTES_V2 + MAC_BYTES_V2 &&
                bytes[0] == 2.toByte() -> PAYLOAD_BYTES_V2 to MAC_BYTES_V2
            else -> return AccessCodeResult.Invalid
        }
        val payload = bytes.copyOf(payloadBytes)
        val givenMac = bytes.copyOfRange(payloadBytes, bytes.size)
        val expected = if (payload[0] == 2.toByte()) {
            mac(payload, macBytes)
        } else {
            macV1(payload)
        }
        if (!MessageDigest.isEqual(expected, givenMac)) {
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
        // Code/VIP hole PIN lagbe — free no-PIN flag muche jay
        prefs.edit().putBoolean(KEY_ACTIVATED, true)
            .putBoolean(KEY_FREE_NO_PIN, false).apply()
    }

    /** v10.1: free user PIN chara dhukbe. */
    fun markFreeNoPin() {
        prefs.edit().putBoolean(KEY_FREE_NO_PIN, true).apply()
    }

    fun isFreeNoPin(): Boolean = prefs.getBoolean(KEY_FREE_NO_PIN, false)

    /**
     * Free user kina: Free Use choose koreche, ba v10.0-e free setup
     * kore PIN diyechilo (role user, activated na) — tadero PIN lagbe na.
     * Admin/code user free na.
     */
    fun isFreeUser(context: Context): Boolean =
        !isActivated() && !isAdminDevice(context) &&
            (isFreeNoPin() || prefs.getString(KEY_ROLE, null) == ROLE_USER)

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

    // v9.8: vul access code bar bar try korle lockout
    // (5 bar vul = 5 minute), ar ek code ei phone-e ekbar-i
    // use hobe (sudhu hash save hoy, code plain na).
    fun codeLockoutRemainingMs(): Long =
        (prefs.getLong(KEY_CODE_LOCK_UNTIL, 0L) -
            System.currentTimeMillis()).coerceAtLeast(0L)

    fun recordFailedCodeAttempt(): Long {
        val attempts = prefs.getInt(KEY_CODE_ATTEMPTS, 0) + 1
        val lockUntil = if (attempts >= 5) {
            System.currentTimeMillis() + 5 * 60_000L
        } else 0L
        prefs.edit()
            .putInt(KEY_CODE_ATTEMPTS, if (lockUntil > 0) 0 else attempts)
            .putLong(KEY_CODE_LOCK_UNTIL, lockUntil)
            .apply()
        return lockUntil
    }

    fun resetCodeAttempts() {
        prefs.edit().putInt(KEY_CODE_ATTEMPTS, 0)
            .putLong(KEY_CODE_LOCK_UNTIL, 0L).apply()
    }

    private fun codeHash(code: String): String {
        val clean = code.uppercase().replace(Regex("[^0-9A-Z]"), "")
        return MessageDigest.getInstance("SHA-256")
            .digest(clean.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun isCodeAlreadyUsed(code: String): Boolean =
        prefs.getStringSet(KEY_USED_CODES, emptySet())
            ?.contains(codeHash(code)) == true

    fun markCodeUsed(code: String) {
        val used = (prefs.getStringSet(KEY_USED_CODES, emptySet())
            ?: emptySet()).toMutableSet()
        used.add(codeHash(code))
        prefs.edit().putStringSet(KEY_USED_CODES, used).apply()
    }

    // ---- v10.0 plan + daily free scan ----
    fun setPlan(expiryEpochDay: Long, label: String) {
        prefs.edit()
            .putLong(KEY_PLAN_EXPIRY_DAY, expiryEpochDay)
            .putString(KEY_PLAN_LABEL, label)
            .apply()
    }

    /** null = kono plan bosano nai, 0 = lifetime. */
    fun planExpiryDay(): Long? =
        if (prefs.contains(KEY_PLAN_EXPIRY_DAY)) {
            prefs.getLong(KEY_PLAN_EXPIRY_DAY, 0L)
        } else null

    fun planLabel(): String? = prefs.getString(KEY_PLAN_LABEL, null)

    fun hasUnlimitedScan(context: Context): Boolean =
        PlanPolicy.hasUnlimited(
            isAdmin = isAdminDevice(context),
            planExpiryDay = planExpiryDay(),
            legacyActivated = isActivated(),
            todayEpochDay = LocalDate.now().toEpochDay()
        )

    fun freeScansUsedToday(): Int {
        val today = LocalDate.now().toEpochDay()
        return if (prefs.getLong(KEY_FREE_DAY, -1L) == today) {
            prefs.getInt(KEY_FREE_COUNT, 0)
        } else 0
    }

    fun bonusScansToday(): Int {
        val today = LocalDate.now().toEpochDay()
        return if (prefs.getLong(KEY_BONUS_DAY, -1L) == today) {
            prefs.getInt(KEY_BONUS_COUNT, 0)
        } else 0
    }

    fun addBonusFreeScans(count: Int) {
        prefs.edit()
            .putLong(KEY_BONUS_DAY, LocalDate.now().toEpochDay())
            .putInt(KEY_BONUS_COUNT, bonusScansToday() + count)
            .apply()
    }

    /** Ad progress aaj (0/2, 1/2) — din shesh reset. */
    fun adProgressToday(): Int {
        val today = LocalDate.now().toEpochDay()
        return if (prefs.getLong(KEY_AD_DAY, -1L) == today) {
            prefs.getInt(KEY_AD_PROGRESS, 0)
        } else 0
    }

    /** Rewarded ad sesh: granted scan count return kore (0 ba 2). */
    fun recordRewardedAdWatched(): Int {
        val (progress, granted) =
            PlanPolicy.nextAdProgress(adProgressToday())
        prefs.edit()
            .putLong(KEY_AD_DAY, LocalDate.now().toEpochDay())
            .putInt(KEY_AD_PROGRESS, progress)
            .apply()
        if (granted > 0) addBonusFreeScans(granted)
        return granted
    }

    fun freeScansLeftToday(): Int =
        PlanPolicy.freeLeft(freeScansUsedToday(), bonusScansToday())

    /** Free scan ekta khoroch kore; limit sesh hole false (count bare na). */
    fun tryConsumeFreeScan(): Boolean {
        val used = freeScansUsedToday()
        if (!PlanPolicy.canFreeScan(used, bonusScansToday())) return false
        prefs.edit()
            .putLong(KEY_FREE_DAY, LocalDate.now().toEpochDay())
            .putInt(KEY_FREE_COUNT, used + 1)
            .apply()
        return true
    }

    fun planStatusBangla(context: Context): String {
        val today = LocalDate.now().toEpochDay()
        val expiry = planExpiryDay()
        return when {
            isAdminDevice(context) ->
                "👑 Admin Zihad — unlimited scan"
            expiry == 0L ->
                "♾ Lifetime plan — unlimited scan"
            expiry != null && expiry >= today ->
                "✅ ${planLabel() ?: "Code plan"} — unlimited scan, " +
                    "aro ${expiry - today} din baki"
            expiry != null ->
                "⏰ Plan-er meyad sesh — ekhon daily " +
                    "${PlanPolicy.FREE_DAILY_SCAN_LIMIT}ta free scan " +
                    "(aaj ${freeScansLeftToday()}ta baki). " +
                    "Notun code bosale unlimited hobe."
            isActivated() ->
                "✅ Access active — unlimited scan"
            else ->
                "🆓 Free plan — aaj ${freeScansLeftToday()}/" +
                    "${PlanPolicy.FREE_DAILY_SCAN_LIMIT} scan baki. " +
                    "Code thakle unlimited scan."
        }
    }

    companion object {
        private const val KEY_PLAN_EXPIRY_DAY = "plan_expiry_day"
        private const val KEY_PLAN_LABEL = "plan_label"
        private const val KEY_FREE_DAY = "free_scan_day"
        private const val KEY_FREE_COUNT = "free_scan_count"
        private const val KEY_BONUS_DAY = "bonus_scan_day"
        private const val KEY_BONUS_COUNT = "bonus_scan_count"
        private const val KEY_AD_DAY = "ad_progress_day"
        private const val KEY_AD_PROGRESS = "ad_progress_count"
        private const val KEY_ACTIVATED = "access_activated"
        private const val KEY_FREE_NO_PIN = "free_no_pin"
        private const val KEY_LEGACY_PROMPT = "legacy_pin_prompt_done"
        private const val KEY_ROLE = "access_role"
        private const val KEY_CODE_ATTEMPTS = "code_failed_attempts"
        private const val KEY_CODE_LOCK_UNTIL = "code_lock_until"
        private const val KEY_USED_CODES = "used_code_hashes"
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
