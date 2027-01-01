package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor

/**
 * v3.8 brain-theke strong update — ektar por ekta, purano delete na,
 * duplicate na. Shob hisab real journal/input theke; fake number nai,
 * notun hidden gate nai, direction BUY/SELL/CENTER ager motoi,
 * Sure% cap 65, win guarantee na.
 */
object V38 {
    private fun decided(entries: List<JournalEntry>) =
        entries.filter { it.result == "WIN" || it.result == "LOSS" }

    private fun netOf(e: JournalEntry): Double = when (e.result) {
        "WIN" -> e.stake * e.payoutPct / 100.0
        "LOSS" -> -e.stake
        else -> 0.0
    }

    private fun accText(label: String, list: List<JournalEntry>): String {
        if (list.isEmpty()) return "$label: data nai"
        val w = list.count { it.result == "WIN" }
        return "$label: $w/${list.size} win (${w * 100 / list.size}%)"
    }

    // 1) Expectancy: proti trade-e gar labh/khoti (journal)
    data class Expectancy(val perTrade: Double, val totalNet: Double,
                          val decided: Int)
    fun expectancy(entries: List<JournalEntry>): Expectancy {
        val d = decided(entries)
        val net = d.sumOf { netOf(it) }
        return Expectancy(if (d.isEmpty()) 0.0 else net / d.size, net, d.size)
    }

    // 2) BUY (CALL) vs SELL (PUT) accuracy (journal)
    fun directionAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        val buy = d.filter {
            it.signalLabel.equals("CALL", true) ||
                it.signalLabel.equals("BUY", true)
        }
        val sell = d.filter {
            it.signalLabel.equals("PUT", true) ||
                it.signalLabel.equals("SELL", true)
        }
        return "🧭 Direction accuracy (tomar journal): " +
            accText("BUY", buy) + " · " + accText("SELL", sell)
    }

    // 3) OTC vs Live accuracy (journal)
    fun otcVsLiveAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        return "🌐 OTC vs Live (tomar journal): " +
            accText("OTC", d.filter { it.isOtc }) + " · " +
            accText("Live", d.filter { !it.isOtc })
    }

    // 4) Expiry accuracy — konta expiry-te win beshi (kompokkhe 3 trade)
    fun expiryAccuracy(entries: List<JournalEntry>): String {
        val by = decided(entries).groupBy { it.expiryLabel }
            .filter { it.value.size >= 3 }
        if (by.isEmpty())
            return "⏱ Expiry accuracy bujhte ek expiry-te kompokkhe 3 trade lagbe"
        val parts = by.entries.sortedByDescending {
            it.value.count { e -> e.result == "WIN" }.toDouble() / it.value.size
        }.joinToString(" · ") { accText(it.key, it.value) }
        return "⏱ Expiry accuracy: $parts"
    }

    // 5) Session accuracy (Dubai ghonta diye Asia/London/NY vag)
    fun sessionAccuracy(entries: List<JournalEntry>): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dubai"))
        fun sessionOf(ts: Long): String {
            cal.timeInMillis = ts
            return when (cal.get(Calendar.HOUR_OF_DAY)) {
                in 4..11 -> "Asia"
                in 12..19 -> "London"
                else -> "New York"
            }
        }
        val d = decided(entries)
        return "🕰 Session accuracy (Dubai time): " +
            listOf("Asia", "London", "New York").joinToString(" · ") { s ->
                accText(s, d.filter { sessionOf(it.timestampMs) == s })
            }
    }

    // 6) Weekday accuracy — kon bare win beshi (kompokkhe 3 trade)
    fun weekdayAccuracy(entries: List<JournalEntry>): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dubai"))
        val names = listOf("", "Robibar", "Sombar", "Mongolbar", "Budhbar",
            "Brihospotibar", "Shukrobar", "Shonibar")
        val by = decided(entries).groupBy {
            cal.timeInMillis = it.timestampMs
            cal.get(Calendar.DAY_OF_WEEK)
        }.filter { it.value.size >= 3 }
        if (by.isEmpty())
            return "📅 Bar onujayi accuracy bujhte ek bare kompokkhe 3 trade lagbe"
        val best = by.maxByOrNull {
            it.value.count { e -> e.result == "WIN" }.toDouble() / it.value.size
        }!!
        val w = best.value.count { it.result == "WIN" }
        return "📅 Tomar best bar: ${names[best.key]} — " +
            "$w/${best.value.size} win (${w * 100 / best.value.size}%)"
    }

    // 7) Kelly stake suggestion — journal win% + payout theke,
    //    ordhek-Kelly, sorbochcho balance-er 5% (warning shoho)
    fun kellyStakePct(entries: List<JournalEntry>, payoutPct: Double): Double {
        val d = decided(entries)
        if (d.size < 10 || !payoutPct.isFinite() || payoutPct <= 0) return -1.0
        val p = d.count { it.result == "WIN" }.toDouble() / d.size
        val b = payoutPct / 100.0
        val kelly = (b * p - (1 - p)) / b
        if (!kelly.isFinite() || kelly <= 0) return 0.0
        return (kelly * 100 / 2).coerceAtMost(5.0)
    }

    fun kellyText(entries: List<JournalEntry>, payoutPct: Double,
                  balance: Double): String {
        val pct = kellyStakePct(entries, payoutPct)
        return when {
            pct < 0 -> "🧮 Kelly stake: journal-e kompokkhe 10 decided trade " +
                "hole hisab hobe"
            pct == 0.0 -> "🧮 Kelly stake: tomar journal win% diye ekhon " +
                "positive edge nai — stake barano na, demo-te test koro"
            else -> "🧮 Kelly stake suggestion: balance-er " +
                "${"%.1f".format(pct)}%" +
                if (balance > 0) " ≈ ${"%.2f".format(balance * pct / 100)}" else "" +
                " (ordhek-Kelly, sorbochcho 5% — guarantee na)"
        }
    }

    // 8) Balance survival: porpor koto loss-e balance shesh
    fun survivalLosses(balance: Double, stake: Double): Int =
        if (!balance.isFinite() || !stake.isFinite() ||
            balance <= 0 || stake <= 0) 0
        else floor(balance / stake).toInt().coerceAtMost(99999)

    fun survivalText(balance: Double, stake: Double): String {
        val n = survivalLosses(balance, stake)
        if (n <= 0) return "🛡 Balance survival: balance ar stake dao"
        return "🛡 Balance survival: porpor $n-ta loss-e balance shesh hobe" +
            if (n < 20) " — stake beshi boro, chhoto koro" else " — stake thik ache"
    }

    // 9) 100-trade simulator (input win% diye hypothetical hisab)
    fun hundredTradeSim(winPct: Double, stake: Double,
                        payoutPct: Double): Double {
        if (!winPct.isFinite() || !stake.isFinite() ||
            !payoutPct.isFinite() || stake <= 0 || payoutPct <= 0) return 0.0
        val w = winPct.coerceIn(0.0, 100.0)
        return w * stake * payoutPct / 100.0 - (100 - w) * stake
    }

    // 10) Pending trade reminder: koyta pending, sobcheye purano koto age
    fun pendingReminder(entries: List<JournalEntry>, nowMs: Long): String {
        val pending = entries.filter { it.result == "PENDING" }
        if (pending.isEmpty()) return "📌 Pending trade nai — journal porishkar"
        val oldestMin = ((nowMs - pending.minOf { it.timestampMs }) / 60000)
            .coerceAtLeast(0)
        return "📌 ${pending.size}-ta pending trade ache, sobcheye puranota " +
            "$oldestMin minute age — Win/Loss mark korle hisab thik thakbe"
    }

    // 11) Journal volume: total stake, gar stake, boro win/loss
    data class VolumeStats(val totalStake: Double, val avgStake: Double,
                           val biggestWin: Double, val biggestLoss: Double)
    fun volumeStats(entries: List<JournalEntry>): VolumeStats {
        val d = decided(entries)
        if (d.isEmpty()) return VolumeStats(0.0, 0.0, 0.0, 0.0)
        val total = d.sumOf { it.stake }
        return VolumeStats(
            totalStake = total,
            avgStake = total / d.size,
            biggestWin = d.filter { it.result == "WIN" }
                .maxOfOrNull { it.stake * it.payoutPct / 100.0 } ?: 0.0,
            biggestLoss = d.filter { it.result == "LOSS" }
                .maxOfOrNull { it.stake } ?: 0.0)
    }

    // 12) Indicator score vs chart score agreement (result theke)
    fun agreementText(indicatorScore: Int, chartScore: Int): String {
        val same = (indicatorScore > 0 && chartScore > 0) ||
            (indicatorScore < 0 && chartScore < 0)
        val flat = indicatorScore == 0 || chartScore == 0
        return when {
            flat -> "🤝 Indicator $indicatorScore · Chart $chartScore — " +
                "ek dik flat, signal durbol"
            same -> "🤝 Indicator $indicatorScore · Chart $chartScore — " +
                "dui dik ek-moto, signal shokto"
            else -> "⚠ Indicator $indicatorScore · Chart $chartScore — " +
                "dui dik ulta, sabdhane — WAIT valo"
        }
    }

    // 13) Cool-down: loss-er por baki second (UI timer-er hisab)
    fun cooldownLeftSec(startMs: Long, nowMs: Long,
                        minutes: Int = 5): Int {
        if (startMs <= 0) return 0
        val left = minutes * 60 - ((nowMs - startMs) / 1000).toInt()
        return left.coerceAtLeast(0)
    }

    fun fmtSigned(v: Double): String =
        (if (v >= 0) "+" else "-") + "%.2f".format(abs(v))
}
