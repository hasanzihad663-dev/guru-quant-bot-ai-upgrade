package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v5.9 brain strong update — purano delete na, duplicate na.
 * Brain Tools 22: week-of-month (masher 1-7/8-14/15-21/22+ tarikh)
 * combo (pair/session/direction/OTC/expiry/stake/Sure/hour-block/
 * payout), after-8-wins, after-8-losses, din-er 4th trade,
 * current week-of-month+session vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V59 {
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
                         needMsg: String, minEach: Int = 3): String {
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
    private fun sureBand(c: Int) = when {
        c >= 63 -> "Sure 63%+"; c >= 58 -> "Sure 58-62%"
        else -> "Sure 58%-er niche"
    }
    private fun stakeBand(s: Double) = when {
        s >= 40 -> "stake 40+"; s >= 20 -> "stake 20-39"
        s >= 10 -> "stake 10-19"; else -> "stake 10-er niche"
    }
    private fun payoutBand(p: Double) = when {
        p >= 85 -> "payout 85%+"; p >= 75 -> "payout 75-84%"
        else -> "payout 75%-er niche"
    }
    private fun hourBlock(h: Int) = when (h) {
        in 0..5 -> "rat 0-5"; in 6..11 -> "sokal 6-11"
        in 12..17 -> "dupur 12-17"; else -> "sondhya 18-23"
    }
    private fun hourBlockOf(e: JournalEntry) =
        hourBlock(cal(e.timestampMs).get(Calendar.HOUR_OF_DAY))
    private fun weekOfMonth(day: Int) = when (day) {
        in 1..7 -> "masher 1st soptaho"
        in 8..14 -> "masher 2nd soptaho"
        in 15..21 -> "masher 3rd soptaho"
        else -> "masher sesh soptaho"
    }
    private fun weekOf(e: JournalEntry) =
        weekOfMonth(cal(e.timestampMs).get(Calendar.DAY_OF_MONTH))
    private fun dayKey(c: Calendar) =
        c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000

    private fun combo(entries: List<JournalEntry>, icon: String,
                      title: String, min: Int,
                      key: (JournalEntry) -> String): String {
        val d = decided(entries)
        if (d.size < min)
            return "$icon $title bujhte kompokkhe $min trade lagbe"
        return rankLine(icon, "$title net (Dubai)",
            d.groupBy { "${weekOf(it)} ${key(it)}" },
            "3+ trade-er combo 2ta lagbe") +
            " — sample chhoto, sabdhane bujho"
    }

    // 1) Week-of-month + pair combo (Dubai)
    fun weekPairNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Week+pair", 28) { it.assetLabel }
    // 2) Week-of-month + session combo (Dubai)
    fun weekSessionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Week+session", 24) { sessionOf(it) }
    // 3) Week-of-month + direction combo (Dubai)
    fun weekDirectionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Week+direction", 24) { it.signalLabel }
    // 4) Week-of-month + OTC/Live combo (Dubai)
    fun weekOtcNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Week+OTC/Live", 24) {
            if (it.isOtc) "OTC" else "Live"
        }
    // 5) Week-of-month + expiry combo (Dubai)
    fun weekExpiryNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Week+expiry", 24) { it.expiryLabel }
    // 6) Week-of-month + stake band combo (Dubai)
    fun weekStakeBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Week+stake", 24) { stakeBand(it.stake) }
    // 7) Week-of-month + Sure% band combo (Dubai)
    fun weekSureBandNet(entries: List<JournalEntry>): String =
        combo(entries, "📆", "Week+Sure", 24) {
            sureBand(it.confidencePct)
        } + " — Sure% estimate, guarantee na"
    // 8) Week-of-month + 6-ghonta block combo (Dubai)
    fun weekHourBlockNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Week+hour-block", 24) { hourBlockOf(it) }
    // 9) Week-of-month + payout band combo (Dubai)
    fun weekPayoutBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Week+payout", 24) { payoutBand(it.payoutPct) }

    // 10) After 8 wins: por por 8 win-er porer trade
    fun afterEightWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 40) return "🏆 After-8-wins bujhte kompokkhe 40 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 8) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-8-wins: 8 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-8-wins: ${part("porer trade", after)}" +
            " — lomba win-er por stake barano na, ek stake rakho"
    }
    // 11) After 8 losses: por por 8 loss-er porer trade
    fun afterEightLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 40) return "🛑 After-8-losses bujhte kompokkhe 40 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 8) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-8-losses: 8 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-8-losses: ${part("porer trade", after)}" +
            " — 8 loss mane ajker jonno bondho, revenge trade na"
    }
    // 12) Din-er 4th trade vs baki (Dubai)
    fun fourthTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 28) return "🌤️ Din-er 4th bujhte kompokkhe 28 trade lagbe"
        val fourths = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var lastDay = -1; var countToday = 0
        for (e in d) {
            val day = dayKey(cal(e.timestampMs))
            if (day != lastDay) { lastDay = day; countToday = 0 }
            countToday++
            if (countToday == 4) fourths.add(e) else rests.add(e)
        }
        if (fourths.size < 4 || rests.size < 4)
            return "🌤️ Din-er 4th: 4th trade ${fourths.size}ta — aro lagbe"
        return "🌤️ Din-er 4th: ${part("4th", fourths)} · " +
            part("baki", rests) + " (Dubai time)"
    }
    // 13) Current week-of-month + session vs journal (Dubai)
    fun currentWeekSessionJournal(entries: List<JournalEntry>,
                                nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 24)
            return "🕐 Week+session vs journal bujhte kompokkhe 24 trade lagbe"
        val nowCal = cal(nowMs)
        val nowWeek = weekOfMonth(nowCal.get(Calendar.DAY_OF_MONTH))
        val nowSession = session(nowCal.get(Calendar.HOUR_OF_DAY))
        fun sameCombo(e: JournalEntry) =
            weekOf(e) == nowWeek && sessionOf(e) == nowSession
        val same = d.filter { sameCombo(it) }
        val other = d.filter { !sameCombo(it) }
        if (same.size < 3)
            return "🕐 Week+session vs journal: ekhon $nowWeek " +
                "$nowSession · journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "🕐 Week+session vs journal: ekhon $nowWeek " +
            "$nowSession · journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · baki combo-te ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
