package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v6.1 brain strong update — purano delete na, duplicate na.
 * Brain Tools 24: 10-minute bucket (ghontar 0-9/10-19/20-29/
 * 30-39/40-49/50-59 minute) combo (pair/session/direction/
 * OTC/expiry/stake/Sure/hour-block/payout), after-10-wins,
 * after-10-losses, din-er 6th trade, current 10-min+session
 * vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V61 {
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
    private fun tenBucket(min: Int): String {
        val start = (min / 10) * 10
        return "ghontar $start-${start + 9} min"
    }
    private fun tenOf(e: JournalEntry) =
        tenBucket(cal(e.timestampMs).get(Calendar.MINUTE))
    private fun dayKey(c: Calendar) =
        c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000

    private fun combo(entries: List<JournalEntry>, icon: String,
                      title: String, min: Int,
                      key: (JournalEntry) -> String): String {
        val d = decided(entries)
        if (d.size < min)
            return "$icon $title bujhte kompokkhe $min trade lagbe"
        return rankLine(icon, "$title net (Dubai)",
            d.groupBy { "${tenOf(it)} ${key(it)}" },
            "3+ trade-er combo 2ta lagbe") +
            " — sample chhoto, sabdhane bujho"
    }

    // 1) 10-minute bucket + pair combo (Dubai)
    fun tenPairNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "10min+pair", 28) { it.assetLabel }
    // 2) 10-minute bucket + session combo (Dubai)
    fun tenSessionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "10min+session", 24) { sessionOf(it) }
    // 3) 10-minute bucket + direction combo (Dubai)
    fun tenDirectionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "10min+direction", 24) { it.signalLabel }
    // 4) 10-minute bucket + OTC/Live combo (Dubai)
    fun tenOtcNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "10min+OTC/Live", 24) {
            if (it.isOtc) "OTC" else "Live"
        }
    // 5) 10-minute bucket + expiry combo (Dubai)
    fun tenExpiryNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "10min+expiry", 24) { it.expiryLabel }
    // 6) 10-minute bucket + stake band combo (Dubai)
    fun tenStakeBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "10min+stake", 24) { stakeBand(it.stake) }
    // 7) 10-minute bucket + Sure% band combo (Dubai)
    fun tenSureBandNet(entries: List<JournalEntry>): String =
        combo(entries, "📆", "10min+Sure", 24) {
            sureBand(it.confidencePct)
        } + " — Sure% estimate, guarantee na"
    // 8) 10-minute bucket + 6-ghonta block combo (Dubai)
    fun tenHourBlockNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "10min+hour-block", 24) { hourBlockOf(it) }
    // 9) 10-minute bucket + payout band combo (Dubai)
    fun tenPayoutBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "10min+payout", 24) { payoutBand(it.payoutPct) }

    // 10) After 10 wins: por por 10 win-er porer trade
    fun afterTenWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 50) return "🏆 After-10-wins bujhte kompokkhe 50 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 10) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-10-wins: 10 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-10-wins: ${part("porer trade", after)}" +
            " — lomba win-er por stake barano na, ek stake rakho"
    }
    // 11) After 10 losses: por por 10 loss-er porer trade
    fun afterTenLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 50) return "🛑 After-10-losses bujhte kompokkhe 50 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 10) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-10-losses: 10 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-10-losses: ${part("porer trade", after)}" +
            " — 10 loss mane ajker jonno bondho, revenge trade na"
    }
    // 12) Din-er 6th trade vs baki (Dubai)
    fun sixthTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 30) return "🌤️ Din-er 6th bujhte kompokkhe 30 trade lagbe"
        val sixths = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var lastDay = -1; var countToday = 0
        for (e in d) {
            val day = dayKey(cal(e.timestampMs))
            if (day != lastDay) { lastDay = day; countToday = 0 }
            countToday++
            if (countToday == 6) sixths.add(e) else rests.add(e)
        }
        if (sixths.size < 4 || rests.size < 4)
            return "🌤️ Din-er 6th: 6th trade ${sixths.size}ta — aro lagbe"
        return "🌤️ Din-er 6th: ${part("6th", sixths)} · " +
            part("baki", rests) + " (Dubai time)"
    }
    // 13) Current 10-minute bucket + session vs journal (Dubai)
    fun currentTenSessionJournal(entries: List<JournalEntry>,
                                nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 24)
            return "🕐 10min+session vs journal bujhte kompokkhe 24 trade lagbe"
        val nowCal = cal(nowMs)
        val nowTen = tenBucket(nowCal.get(Calendar.MINUTE))
        val nowSession = session(nowCal.get(Calendar.HOUR_OF_DAY))
        fun sameCombo(e: JournalEntry) =
            tenOf(e) == nowTen && sessionOf(e) == nowSession
        val same = d.filter { sameCombo(it) }
        val other = d.filter { !sameCombo(it) }
        if (same.size < 3)
            return "🕐 10min+session vs journal: ekhon $nowTen " +
                "$nowSession · journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "🕐 10min+session vs journal: ekhon $nowTen " +
            "$nowSession · journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · baki combo-te ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
