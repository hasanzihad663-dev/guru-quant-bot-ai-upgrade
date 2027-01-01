package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v5.5 brain strong update — purano delete na, duplicate na.
 * Brain Tools 18: session+stake band, session+payout band,
 * sure+stake band, sure+payout band, expiry+price band,
 * direction+payout band, weekday+stake band,
 * hour-block+weekend, after-4-wins, after-4-losses,
 * last trade of session, payout quartile net,
 * current weekday vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V55 {
    private fun decided(entries: List<JournalEntry>) =
        entries.filter { it.result == "WIN" || it.result == "LOSS" }
            .sortedBy { it.timestampMs }
    private fun netOf(e: JournalEntry): Double = when (e.result) {
        "WIN" -> e.stake * e.payoutPct / 100.0
        "LOSS" -> -e.stake
        else -> 0.0
    }
    private fun signed(v: Double) =
        (if (v >= 0) "+" else "-") + "%.2f".format(abs(v))
    private fun winPct(list: List<JournalEntry>): Int =
        if (list.isEmpty()) 0 else list.count { it.result == "WIN" } * 100 / list.size
    private fun cal(ts: Long): Calendar =
        Calendar.getInstance(TimeZone.getTimeZone("Asia/Dubai"))
            .apply { timeInMillis = ts }
    private fun dir(e: JournalEntry) = when {
        e.signalLabel.contains("CALL", true) ||
            e.signalLabel.contains("BUY", true) -> "CALL"
        e.signalLabel.contains("PUT", true) ||
            e.signalLabel.contains("SELL", true) -> "PUT"
        else -> ""
    }
    private fun rankLine(icon: String, title: String,
                         groups: Map<String, List<JournalEntry>>,
                         needMsg: String, minEach: Int = 4): String {
        val g = groups.filter { it.value.size >= minEach }
        if (g.size < 2) return "$icon $title: $needMsg"
        val nets = g.mapValues { (_, l) -> l.sumOf { netOf(it) } }
        val best = nets.maxByOrNull { it.value }!!
        val worst = nets.minByOrNull { it.value }!!
        return "$icon $title: best ${best.key} ${signed(best.value)} " +
            "(${g[best.key]!!.size}) · worst ${worst.key} " +
            "${signed(worst.value)} (${g[worst.key]!!.size})"
    }
    private fun part(label: String, list: List<JournalEntry>) =
        "$label ${winPct(list)}% win net ${signed(list.sumOf { netOf(it) })} (${list.size})"
    private fun session(h: Int) = when (h) {
        in 4..11 -> "Asia sokal"; in 12..16 -> "London dupur"
        in 17..23 -> "NY sondhya"; else -> "govir rat"
    }
    private fun sessionOf(e: JournalEntry) =
        session(cal(e.timestampMs).get(Calendar.HOUR_OF_DAY))
    private val days = listOf("", "Robi", "Som", "Mongol", "Budh",
        "Brihospoti", "Shukro", "Shoni")
    private fun medianStake(d: List<JournalEntry>): Double {
        val s = d.map { it.stake }.sorted()
        return if (s.isEmpty()) 0.0 else s[s.size / 2]
    }
    private fun stakeBand(e: JournalEntry, median: Double) =
        if (e.stake > median) "boro stake" else "chhoto stake"
    private fun payoutBand(p: Double) = when {
        p >= 85 -> "payout 85%+"; p >= 75 -> "payout 75-84%"
        else -> "payout 75%-er niche"
    }
    private fun sureBand(c: Int) = when {
        c >= 63 -> "Sure 63%+"; c >= 58 -> "Sure 58-62%"
        else -> "Sure 58%-er niche"
    }

    // 1) Session + stake band combo (Dubai, median diye vag)
    fun sessionStakeBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake.isFinite() && it.stake > 0 }
        if (d.size < 20) return "🌍 Session+stake bujhte kompokkhe 20 trade lagbe"
        val median = medianStake(d)
        return rankLine("🌍",
            "Session+stake net (Dubai, median ${"%.2f".format(median)})",
            d.groupBy { "${sessionOf(it)} ${stakeBand(it, median)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 2) Session + payout band combo (Dubai)
    fun sessionPayoutBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 20) return "💰 Session+payout bujhte kompokkhe 20 trade lagbe"
        return rankLine("💰", "Session+payout net (Dubai)",
            d.groupBy { "${sessionOf(it)} ${payoutBand(it.payoutPct)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 3) Sure% band + stake band combo
    fun sureStakeBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake.isFinite() && it.stake > 0 }
        if (d.size < 20) return "🎯 Sure+stake bujhte kompokkhe 20 trade lagbe"
        val median = medianStake(d)
        return rankLine("🎯", "Sure+stake net",
            d.groupBy { "${sureBand(it.confidencePct)} ${stakeBand(it, median)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — Sure% estimate, guarantee na"
    }

    // 4) Sure% band + payout band combo
    fun surePayoutBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 20) return "🎯 Sure+payout bujhte kompokkhe 20 trade lagbe"
        return rankLine("🎯", "Sure+payout net",
            d.groupBy { "${sureBand(it.confidencePct)} ${payoutBand(it.payoutPct)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 5) Expiry + price band combo
    fun expiryPriceBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.price.isFinite() && it.price > 0 }
        if (d.size < 20) return "🏷️ Expiry+price bujhte kompokkhe 20 trade lagbe"
        fun band(p: Double) = when {
            p >= 1000 -> "price 1000+"; p >= 10 -> "price 10-999"
            p >= 1 -> "price 1-9.99"; else -> "price 1-er niche"
        }
        return rankLine("🏷️", "Expiry+price net",
            d.groupBy { "${it.expiryLabel} ${band(it.price)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 6) Direction + payout band combo
    fun directionPayoutBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            dir(it).isNotEmpty() && it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 20) return "🧭 Direction+payout bujhte kompokkhe 20 trade lagbe"
        return rankLine("🧭", "Direction+payout net",
            d.groupBy { "${dir(it)} ${payoutBand(it.payoutPct)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 7) Weekday + stake band combo (Dubai, median diye vag)
    fun weekdayStakeBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake.isFinite() && it.stake > 0 }
        if (d.size < 24) return "📅 Weekday+stake bujhte kompokkhe 24 trade lagbe"
        val median = medianStake(d)
        return rankLine("📅", "Weekday+stake net (Dubai)",
            d.groupBy {
                "${days[cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)]} " +
                    stakeBand(it, median)
            }, "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — sample chhoto, sabdhane bujho"
    }

    // 8) 6-ghonta block + weekend/weekday combo (Dubai)
    fun hourBlockWeekendNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "🕐 Hour-block+weekend bujhte kompokkhe 24 trade lagbe"
        fun block(h: Int) = when (h) {
            in 0..5 -> "rat 0-5"; in 6..11 -> "sokal 6-11"
            in 12..17 -> "dupur 12-17"; else -> "sondhya 18-23"
        }
        return rankLine("🕐", "Hour-block+weekend net (Dubai)",
            d.groupBy {
                val c = cal(it.timestampMs)
                val dow = c.get(Calendar.DAY_OF_WEEK)
                val wk = if (dow == Calendar.SATURDAY ||
                    dow == Calendar.SUNDAY) "weekend" else "weekday"
                "${block(c.get(Calendar.HOUR_OF_DAY))} $wk"
            }, "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 9) After 4 wins: por por 4 win-er porer trade
    fun afterFourWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🏆 After-4-wins bujhte kompokkhe 20 trade lagbe"
        val after = mutableListOf<JournalEntry>()
        var run = 0
        for (e in d) {
            if (run >= 4) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-4-wins: 4 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-4-wins: ${part("porer trade", after)}" +
            " — win-er por stake barano na, ek rakho"
    }

    // 10) After 4 losses: por por 4 loss-er porer trade
    fun afterFourLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🛑 After-4-losses bujhte kompokkhe 20 trade lagbe"
        val after = mutableListOf<JournalEntry>()
        var run = 0
        for (e in d) {
            if (run >= 4) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-4-losses: 4 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-4-losses: ${part("porer trade", after)}" +
            " — loss-er por revenge trade na, break nao"
    }

    // 11) Last trade of session: session bodlanor ager sesh trade
    fun lastTradeOfSession(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🌇 Session-er sesh bujhte kompokkhe 20 trade lagbe"
        val lasts = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        for (i in d.indices) {
            val c = cal(d[i].timestampMs)
            val s = session(c.get(Calendar.HOUR_OF_DAY))
            val day = c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000
            val next = d.getOrNull(i + 1)
            val isLast = if (next == null) true else {
                val nc = cal(next.timestampMs)
                session(nc.get(Calendar.HOUR_OF_DAY)) != s ||
                    nc.get(Calendar.DAY_OF_YEAR) + nc.get(Calendar.YEAR) * 1000 != day
            }
            if (isLast) lasts.add(d[i]) else rests.add(d[i])
        }
        if (lasts.size < 4 || rests.size < 4)
            return "🌇 Session-er sesh: sesh trade ${lasts.size}ta — aro lagbe"
        return "🌇 Session-er sesh: ${part("sesh", lasts)} · " +
            part("baki", rests) + " (Dubai time)"
    }

    // 12) Payout quartile net: payout-ke 4 vage vag kore net
    fun payoutQuartileNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 24) return "💰 Payout quartile bujhte kompokkhe 24 trade lagbe"
        val payouts = d.map { it.payoutPct }.sorted()
        fun q(p: Double) = payouts[((payouts.size - 1) * p).toInt()]
        val q1 = q(0.25); val q2 = q(0.5); val q3 = q(0.75)
        fun band(p: Double) = when {
            p <= q1 -> "payout Q1 kom"; p <= q2 -> "payout Q2"
            p <= q3 -> "payout Q3"; else -> "payout Q4 beshi"
        }
        return rankLine("💰", "Payout quartile net",
            d.groupBy { band(it.payoutPct) },
            "4+ trade-er vag 2ta lagbe") +
            " — kom payout-e win holeo net kom, sabdhan"
    }

    // 13) Current weekday vs journal: ajker din-er record
    fun currentWeekdayJournal(entries: List<JournalEntry>,
                              nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 15)
            return "📅 Weekday vs journal bujhte kompokkhe 15 trade lagbe"
        val nowDow = cal(nowMs).get(Calendar.DAY_OF_WEEK)
        val same = d.filter { cal(it.timestampMs).get(Calendar.DAY_OF_WEEK) == nowDow }
        val other = d.filter { cal(it.timestampMs).get(Calendar.DAY_OF_WEEK) != nowDow }
        if (same.size < 3)
            return "📅 Weekday vs journal: aj ${days[nowDow]} · " +
                "journal-e ei din ${same.size}ta — 3ta lagbe"
        return "📅 Weekday vs journal: aj ${days[nowDow]} · " +
            "journal-e ${part("din", same)}" +
            if (other.size >= 3) " · baki din-e ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
