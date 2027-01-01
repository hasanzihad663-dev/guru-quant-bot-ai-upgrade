package com.example.data

/**
 * v8.0 Signal Lock: 15s por por auto-scan-e bot age SELL bole,
 * user sell dite gele pore "ekhon na" bole — confuse hoy.
 * Ek candle-e ekbar strong (take) signal lock hobe, candle
 * shesh na hole card-e lock kora signal-i thakbe, entry line
 * bodlabe na. Notun candle-e notun signal. Win guarantee na.
 */
data class LockedSignal(
    val candleStartSec: Long,
    val assetLabel: String,
    val direction: QuotexSignal, // CALL / PUT
    val grade: String,
    val score: Int,
    val surePct: Int
)

object SignalLock {
    fun candleStart(nowEpochSec: Long, timeframeSec: Long): Long {
        val tf = timeframeSec.coerceAtLeast(1)
        return nowEpochSec - (nowEpochSec % tf)
    }

    /** Lock active kina: eki candle + eki asset. */
    fun activeLock(
        lock: LockedSignal?,
        assetLabel: String,
        nowEpochSec: Long,
        timeframeSec: Long
    ): LockedSignal? =
        lock?.takeIf {
            it.assetLabel == assetLabel &&
                it.candleStartSec == candleStart(nowEpochSec, timeframeSec)
        }

    /** Candle close-er muhurto / notun candle shuru kina
     *  (prothom 10 second). */
    fun isCandleCloseMoment(nowEpochSec: Long, timeframeSec: Long): Boolean {
        val tf = timeframeSec.coerceAtLeast(1)
        return (nowEpochSec % tf) <= 10
    }

    /** Close-er 5 second age theke prepare scan (5-4-3-2-1). */
    fun isPreClose(nowEpochSec: Long, timeframeSec: Long): Boolean {
        val tf = timeframeSec.coerceAtLeast(1)
        val left = tf - (nowEpochSec % tf)
        return left in 1..5
    }

    fun secondsLeft(nowEpochSec: Long, timeframeSec: Long): Long {
        val tf = timeframeSec.coerceAtLeast(1)
        return tf - (nowEpochSec % tf)
    }

    /**
     * v8.2: auto-scan proti 10/15 second-e na — shudhu candle
     * onujayi ekbar. Candle close-er 5 second age prepare scan
     * (porer candle-er signal), 3 second age card-e lock
     * "ekhon nao" dekhay (entryText). Majh candle-e scan na.
     * Prepare miss hole (scan busy chilo) notun candle-er prothom
     * 3 second-e ekbar catch-up scan. 5s timeframe-e proti
     * candle-ei ekbar, 1m-e proti minute-e ekbar, 3m-e proti
     * 3 minute-e ekbar.
     * Return: je candle-er jonno scan due tar start, na hole null.
     */
    fun autoScanDueCandle(
        nowEpochSec: Long,
        timeframeSec: Long,
        lastScannedCandleStart: Long
    ): Long? {
        val tf = timeframeSec.coerceAtLeast(1)
        val left = secondsLeft(nowEpochSec, tf)
        val start = candleStart(nowEpochSec, tf)
        val target: Long
        val due: Boolean
        if (left <= 5) {
            // Close-er 5 second age: porer candle-er prepare scan
            target = start + tf
            due = true
        } else {
            // Majh candle: scan na. Shudhu prepare miss hole
            // notun candle-er prothom 3 second-e catch-up
            target = start
            due = (nowEpochSec % tf) <= 3
        }
        return if (due && target != lastScannedCandleStart) target else null
    }

    /**
     * Notun verdict ele lock update: lock thakle setai thakbe
     * (majhe direction bodle geleo). Lock shudhu candle close-er
     * muhurte / notun candle shurute hobe — majh candle-e strong
     * signal eleo lock hobe na, close-e scan kore lock hobe.
     * WAIT lock hoy na.
     */
    fun update(
        lock: LockedSignal?,
        assetLabel: String,
        takeSignal: QuotexSignal,
        grade: String,
        score: Int,
        surePct: Int,
        nowEpochSec: Long,
        timeframeSec: Long,
        enabled: Boolean
    ): LockedSignal? {
        if (!enabled) return null
        val tf = timeframeSec.coerceAtLeast(1)
        val preClose = isPreClose(nowEpochSec, timeframeSec)
        // v8.6 fix: pre-close scan-er signal porer candle-er lock.
        // Age current candle-e lock thaklei seta return kore dito,
        // tai pre-close-er notun signal fele deya hoto ar porer
        // candle-e lock-i hoto na. Ekhon target candle (pre-close
        // hole porer candle) onujayi check: oi candle-er lock age
        // thekei thakle setai thakbe (flip na), na thakle notun
        // lock bosbe — current lock thakleo.
        val targetStart = candleStart(nowEpochSec, timeframeSec) +
            if (preClose) tf else 0
        lock?.takeIf {
            it.assetLabel == assetLabel &&
                it.candleStartSec == targetStart
        }?.let { return it }
        if (takeSignal == QuotexSignal.WAIT ||
            (!preClose &&
                !isCandleCloseMoment(nowEpochSec, timeframeSec))
        ) {
            // WAIT / majh candle: notun lock na, kintu current
            // candle-er lock thakle seta hariye jabe na
            return activeLock(lock, assetLabel, nowEpochSec, timeframeSec)
        }
        return LockedSignal(
            // Pre-close scan hole lock porer candle-er jonno,
            // close-er sathe 'Ekhon nao' hobe
            candleStartSec = targetStart,
            assetLabel = assetLabel,
            direction = takeSignal,
            grade = grade,
            score = score,
            surePct = surePct
        )
    }

    /** Entry line lock thakle: clear, bodlay na. */
    fun entryText(
        lock: LockedSignal,
        nowEpochSec: Long,
        timeframeSec: Long
    ): String {
        val tf = timeframeSec.coerceAtLeast(1)
        val into = (nowEpochSec % tf).toInt()
        val left = (tf - into).toInt()
        val dir = if (lock.direction == QuotexSignal.CALL) "BUY" else "SELL"
        if (nowEpochSec < lock.candleStartSec) {
            val wait = lock.candleStartSec - nowEpochSec
            // Notun candle ashar 3 second agei bole dibe
            // upore (BUY) naki niche (SELL), ekhon nao —
            // 1 second-e trade miss hote pare
            return if (wait <= 3) {
                "🔒 $dir ekhon nao · Grade ${lock.grade} · " +
                    "⏱ ${V16Indicators.countdownText(wait.toInt())} baki"
            } else {
                "⏳ $wait... ready thako · Lock $dir · Grade ${lock.grade}"
            }
        }
        // v8.4: countdown clear m:ss format-e, card boro na
        val cd = "⏱ ${V16Indicators.countdownText(left)} baki"
        return if (into <= 10) {
            "🔒 Lock $dir nao · Grade ${lock.grade} · $cd"
        } else {
            "🔒 Lock $dir · $cd"
        }
    }
}
