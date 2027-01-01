package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v6.0 brain strong update — purano delete na, duplicate na.
 * Brain Tools 23: minute-quarter (ghontar 0-14/15-29/30-44/45-59
 * minute) combo (pair/session/direction/OTC/expiry/stake/Sure/
 * hour-block/payout), after-9-wins, after-9-losses, din-er 5th
 * trade, current minute-quarter+session vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V60 {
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
    private fun minuteQuarter(min: Int) = when (min) {
        in 0..14 -> "ghontar 0-14 min"
        in 15..29 -> "ghontar 15-29 min"
        in 30..44 -> "ghontar 30-44 min"
        else -> "ghontar 45-59 min"
    }
    private fun minuteOf(e: JournalEntry) =
        minuteQuarter(cal(e.timestampMs).get(Calendar.MINUTE))
    private fun dayKey(c: Calendar) =
        c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000

    private fun combo(entries: List<JournalEntry>, icon: String,
                      title: String, min: Int,
                      key: (JournalEntry) -> String): String {
        val d = decided(entries)
        if (d.size < min)
            return "$icon $title bujhte kompokkhe $min trade lagbe"
        return rankLine(icon, "$title net (Dubai)",
            d.groupBy { "${minuteOf(it)} ${key(it)}" },
            "3+ trade-er combo 2ta lagbe") +
            " — sample chhoto, sabdhane bujho"
    }

    // 1) Minute-quarter + pair combo (Dubai)
    fun minutePairNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Minute+pair", 28) { it.assetLabel }
    // 2) Minute-quarter + session combo (Dubai)
    fun minuteSessionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Minute+session", 24) { sessionOf(it) }
    // 3) Minute-quarter + direction combo (Dubai)
    fun minuteDirectionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Minute+direction", 24) { it.signalLabel }
    // 4) Minute-quarter + OTC/Live combo (Dubai)
    fun minuteOtcNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Minute+OTC/Live", 24) {
            if (it.isOtc) "OTC" else "Live"
        }
    // 5) Minute-quarter + expiry combo (Dubai)
    fun minuteExpiryNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Minute+expiry", 24) { it.expiryLabel }
    // 6) Minute-quarter + stake band combo (Dubai)
    fun minuteStakeBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Minute+stake", 24) { stakeBand(it.stake) }
    // 7) Minute-quarter + Sure% band combo (Dubai)
    fun minuteSureBandNet(entries: List<JournalEntry>): String =
        combo(entries, "📆", "Minute+Sure", 24) {
            sureBand(it.confidencePct)
        } + " — Sure% estimate, guarantee na"
    // 8) Minute-quarter + 6-ghonta block combo (Dubai)
    fun minuteHourBlockNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Minute+hour-block", 24) { hourBlockOf(it) }
    // 9) Minute-quarter + payout band combo (Dubai)
    fun minutePayoutBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "Minute+payout", 24) { payoutBand(it.payoutPct) }

    // 10) After 9 wins: por por 9 win-er porer trade
    fun afterNineWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 45) return "🏆 After-9-wins bujhte kompokkhe 45 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 9) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-9-wins: 9 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-9-wins: ${part("porer trade", after)}" +
            " — lomba win-er por stake barano na, ek stake rakho"
    }
    // 11) After 9 losses: por por 9 loss-er porer trade
    fun afterNineLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 45) return "🛑 After-9-losses bujhte kompokkhe 45 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 9) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-9-losses: 9 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-9-losses: ${part("porer trade", after)}" +
            " — 9 loss mane ajker jonno bondho, revenge trade na"
    }
    // 12) Din-er 5th trade vs baki (Dubai)
    fun fifthTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 30) return "🌤️ Din-er 5th bujhte kompokkhe 30 trade lagbe"
        val fifths = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var lastDay = -1; var countToday = 0
        for (e in d) {
            val day = dayKey(cal(e.timestampMs))
            if (day != lastDay) { lastDay = day; countToday = 0 }
            countToday++
            if (countToday == 5) fifths.add(e) else rests.add(e)
        }
        if (fifths.size < 4 || rests.size < 4)
            return "🌤️ Din-er 5th: 5th trade ${fifths.size}ta — aro lagbe"
        return "🌤️ Din-er 5th: ${part("5th", fifths)} · " +
            part("baki", rests) + " (Dubai time)"
    }
    // 13) Current minute-quarter + session vs journal (Dubai)
    fun currentMinuteSessionJournal(entries: List<JournalEntry>,
                                nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 24)
            return "🕐 Minute+session vs journal bujhte kompokkhe 24 trade lagbe"
        val nowCal = cal(nowMs)
        val nowMinute = minuteQuarter(nowCal.get(Calendar.MINUTE))
        val nowSession = session(nowCal.get(Calendar.HOUR_OF_DAY))
        fun sameCombo(e: JournalEntry) =
            minuteOf(e) == nowMinute && sessionOf(e) == nowSession
        val same = d.filter { sameCombo(it) }
        val other = d.filter { !sameCombo(it) }
        if (same.size < 3)
            return "🕐 Minute+session vs journal: ekhon $nowMinute " +
                "$nowSession · journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "🕐 Minute+session vs journal: ekhon $nowMinute " +
            "$nowSession · journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · baki combo-te ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
