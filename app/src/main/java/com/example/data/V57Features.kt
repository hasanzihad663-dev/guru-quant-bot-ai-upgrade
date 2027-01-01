package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v5.7 brain strong update — purano delete na, duplicate na.
 * Brain Tools 20: weekday+price band, weekday+hour-block,
 * session+Sure band, hour-block+payout band, hour-block+Sure band,
 * hour-block+expiry, pair+Sure band, pair+hour-block,
 * after-6-wins, after-6-losses, din-er 2nd trade,
 * month-half+payout band, current weekday+session vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V57 {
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
    private fun payoutBand(p: Double) = when {
        p >= 85 -> "payout 85%+"; p >= 75 -> "payout 75-84%"
        else -> "payout 75%-er niche"
    }
    private fun sureBand(c: Int) = when {
        c >= 63 -> "Sure 63%+"; c >= 58 -> "Sure 58-62%"
        else -> "Sure 58%-er niche"
    }
    private fun priceBand(p: Double) = when {
        p >= 1000 -> "price 1000+"; p >= 10 -> "price 10-999"
        p >= 1 -> "price 1-9.99"; else -> "price 1-er niche"
    }
    private fun hourBlock(h: Int) = when (h) {
        in 0..5 -> "rat 0-5"; in 6..11 -> "sokal 6-11"
        in 12..17 -> "dupur 12-17"; else -> "sondhya 18-23"
    }
    private fun hourBlockOf(e: JournalEntry) =
        hourBlock(cal(e.timestampMs).get(Calendar.HOUR_OF_DAY))
    private fun dayKey(c: Calendar) =
        c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000

    // 1) Weekday + price band combo (Dubai)
    fun weekdayPriceBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.price.isFinite() && it.price > 0 }
        if (d.size < 24) return "📅 Weekday+price bujhte kompokkhe 24 trade lagbe"
        return rankLine("📅", "Weekday+price net (Dubai)",
            d.groupBy {
                "${days[cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)]} " +
                    priceBand(it.price)
            }, "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — sample chhoto, sabdhane bujho"
    }

    // 2) Weekday + 6-ghonta block combo (Dubai)
    fun weekdayHourBlockNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "📅 Weekday+hour-block bujhte kompokkhe 24 trade lagbe"
        return rankLine("📅", "Weekday+hour-block net (Dubai)",
            d.groupBy {
                "${days[cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)]} " +
                    hourBlockOf(it)
            }, "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 3) Session + Sure% band combo (Dubai)
    fun sessionSureBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🌍 Session+Sure bujhte kompokkhe 20 trade lagbe"
        return rankLine("🌍", "Session+Sure net (Dubai)",
            d.groupBy { "${sessionOf(it)} ${sureBand(it.confidencePct)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — Sure% estimate, guarantee na"
    }

    // 4) 6-ghonta block + payout band combo (Dubai)
    fun hourBlockPayoutBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 20) return "🕐 Hour-block+payout bujhte kompokkhe 20 trade lagbe"
        return rankLine("🕐", "Hour-block+payout net (Dubai)",
            d.groupBy { "${hourBlockOf(it)} ${payoutBand(it.payoutPct)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 5) 6-ghonta block + Sure% band combo (Dubai)
    fun hourBlockSureBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🕐 Hour-block+Sure bujhte kompokkhe 20 trade lagbe"
        return rankLine("🕐", "Hour-block+Sure net (Dubai)",
            d.groupBy { "${hourBlockOf(it)} ${sureBand(it.confidencePct)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — Sure% estimate, guarantee na"
    }

    // 6) 6-ghonta block + expiry combo (Dubai)
    fun hourBlockExpiryNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🕐 Hour-block+expiry bujhte kompokkhe 20 trade lagbe"
        return rankLine("🕐", "Hour-block+expiry net (Dubai)",
            d.groupBy { "${hourBlockOf(it)} ${it.expiryLabel}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 7) Pair + Sure% band combo
    fun pairSureBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "💱 Pair+Sure bujhte kompokkhe 24 trade lagbe"
        return rankLine("💱", "Pair+Sure net",
            d.groupBy { "${it.assetLabel} ${sureBand(it.confidencePct)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — Sure% estimate, guarantee na"
    }

    // 8) Pair + 6-ghonta block combo (Dubai)
    fun pairHourBlockNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "💱 Pair+hour-block bujhte kompokkhe 24 trade lagbe"
        return rankLine("💱", "Pair+hour-block net (Dubai)",
            d.groupBy { "${it.assetLabel} ${hourBlockOf(it)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 9) After 6 wins: por por 6 win-er porer trade
    fun afterSixWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 30) return "🏆 After-6-wins bujhte kompokkhe 30 trade lagbe"
        val after = mutableListOf<JournalEntry>()
        var run = 0
        for (e in d) {
            if (run >= 6) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-6-wins: 6 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-6-wins: ${part("porer trade", after)}" +
            " — lomba win-er por stake barano na, ek stake rakho"
    }

    // 10) After 6 losses: por por 6 loss-er porer trade
    fun afterSixLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 30) return "🛑 After-6-losses bujhte kompokkhe 30 trade lagbe"
        val after = mutableListOf<JournalEntry>()
        var run = 0
        for (e in d) {
            if (run >= 6) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-6-losses: 6 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-6-losses: ${part("porer trade", after)}" +
            " — 6 loss mane ajker jonno bondho, revenge trade na"
    }

    // 11) Din-er 2nd trade vs baki (Dubai)
    fun secondTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "🌤️ Din-er 2nd bujhte kompokkhe 24 trade lagbe"
        val seconds = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var lastDay = -1
        var countToday = 0
        for (e in d) {
            val day = dayKey(cal(e.timestampMs))
            if (day != lastDay) { lastDay = day; countToday = 0 }
            countToday++
            if (countToday == 2) seconds.add(e) else rests.add(e)
        }
        if (seconds.size < 4 || rests.size < 4)
            return "🌤️ Din-er 2nd: 2nd trade ${seconds.size}ta — aro lagbe"
        return "🌤️ Din-er 2nd: ${part("2nd", seconds)} · " +
            part("baki", rests) + " (Dubai time)"
    }

    // 12) Month-half + payout band combo (Dubai)
    fun monthHalfPayoutBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 20) return "🗓️ Month-half+payout bujhte kompokkhe 20 trade lagbe"
        return rankLine("🗓️", "Month-half+payout net (Dubai)",
            d.groupBy {
                val half = if (cal(it.timestampMs)
                        .get(Calendar.DAY_OF_MONTH) <= 15)
                    "masher prothom ordhek" else "masher sesh ordhek"
                "$half ${payoutBand(it.payoutPct)}"
            }, "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 13) Current weekday+session vs journal (Dubai)
    fun currentWeekdaySessionJournal(entries: List<JournalEntry>,
                                nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 20)
            return "📅 Weekday+session vs journal bujhte kompokkhe 20 trade lagbe"
        val nowCal = cal(nowMs)
        val nowDay = days[nowCal.get(Calendar.DAY_OF_WEEK)]
        val nowSession = session(nowCal.get(Calendar.HOUR_OF_DAY))
        fun sameCombo(e: JournalEntry): Boolean {
            val c = cal(e.timestampMs)
            return days[c.get(Calendar.DAY_OF_WEEK)] == nowDay &&
                session(c.get(Calendar.HOUR_OF_DAY)) == nowSession
        }
        val same = d.filter { sameCombo(it) }
        val other = d.filter { !sameCombo(it) }
        if (same.size < 3)
            return "📅 Weekday+session vs journal: ekhon $nowDay $nowSession · " +
                "journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "📅 Weekday+session vs journal: ekhon $nowDay $nowSession · " +
            "journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · baki combo-te ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
