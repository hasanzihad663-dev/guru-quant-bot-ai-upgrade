package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v6.9 brain strong update — purano delete na, duplicate na.
 * Brain Tools 32: 30-minute bucket (ghontar 0-29/
 * 30-59 minute) combo (pair/session/direction/
 * OTC/expiry/stake/Sure/hour-block/payout), after-18-wins,
 * after-18-losses, din-er 14th trade, current 30-min+session
 * vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V69 {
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
    private fun thirtyBucket(min: Int): String {
        val start = (min / 30) * 30
        return "ghontar $start-${start + 29} min"
    }
    private fun thirtyOf(e: JournalEntry) =
        thirtyBucket(cal(e.timestampMs).get(Calendar.MINUTE))
    private fun dayKey(c: Calendar) =
        c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000

    private fun combo(entries: List<JournalEntry>, icon: String,
                      title: String, min: Int,
                      key: (JournalEntry) -> String): String {
        val d = decided(entries)
        if (d.size < min)
            return "$icon $title bujhte kompokkhe $min trade lagbe"
        return rankLine(icon, "$title net (Dubai)",
            d.groupBy { "${thirtyOf(it)} ${key(it)}" },
            "3+ trade-er combo 2ta lagbe") +
            " — sample chhoto, sabdhane bujho"
    }

    // 1) 30-minute bucket + pair combo (Dubai)
    fun thirtyPairNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "30min+pair", 40) { it.assetLabel }
    // 2) 30-minute bucket + session combo (Dubai)
    fun thirtySessionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "30min+session", 40) { sessionOf(it) }
    // 3) 30-minute bucket + direction combo (Dubai)
    fun thirtyDirectionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "30min+direction", 40) { it.signalLabel }
    // 4) 30-minute bucket + OTC/Live combo (Dubai)
    fun thirtyOtcNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "30min+OTC/Live", 40) {
            if (it.isOtc) "OTC" else "Live"
        }
    // 5) 30-minute bucket + expiry combo (Dubai)
    fun thirtyExpiryNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "30min+expiry", 40) { it.expiryLabel }
    // 6) 30-minute bucket + stake band combo (Dubai)
    fun thirtyStakeBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "30min+stake", 40) { stakeBand(it.stake) }
    // 7) 30-minute bucket + Sure% band combo (Dubai)
    fun thirtySureBandNet(entries: List<JournalEntry>): String =
        combo(entries, "📆", "30min+Sure", 40) {
            sureBand(it.confidencePct)
        } + " — Sure% estimate, guarantee na"
    // 8) 30-minute bucket + 6-ghonta block combo (Dubai)
    fun thirtyHourBlockNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "30min+hour-block", 40) { hourBlockOf(it) }
    // 9) 30-minute bucket + payout band combo (Dubai)
    fun thirtyPayoutBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "30min+payout", 40) { payoutBand(it.payoutPct) }

    // 10) After 18 wins: por por 18 win-er porer trade
    fun afterEighteenWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 95) return "🏆 After-18-wins bujhte kompokkhe 95 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 18) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-18-wins: 18 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-18-wins: ${part("porer trade", after)}" +
            " — lomba win-er por stake barano na, ek stake rakho"
    }
    // 11) After 18 losses: por por 18 loss-er porer trade
    fun afterEighteenLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 95) return "🛑 After-18-losses bujhte kompokkhe 95 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 18) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-18-losses: 18 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-18-losses: ${part("porer trade", after)}" +
            " — 18 loss mane ajker jonno bondho, revenge trade na"
    }
    // 12) Din-er 14th trade vs baki (Dubai)
    fun fourteenthTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 36) return "🌤️ Din-er 14th bujhte kompokkhe 36 trade lagbe"
        val fourteenths = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var lastDay = -1; var countToday = 0
        for (e in d) {
            val day = dayKey(cal(e.timestampMs))
            if (day != lastDay) { lastDay = day; countToday = 0 }
            countToday++
            if (countToday == 14) fourteenths.add(e) else rests.add(e)
        }
        if (fourteenths.size < 4 || rests.size < 4)
            return "🌤️ Din-er 14th: 14th trade ${fourteenths.size}ta — aro lagbe"
        return "🌤️ Din-er 14th: ${part("14th", fourteenths)} · " +
            part("baki", rests) + " (Dubai time)"
    }
    // 13) Current 30-minute bucket + session vs journal (Dubai)
    fun currentThirtySessionJournal(entries: List<JournalEntry>,
                                nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 30)
            return "🕐 30min+session vs journal bujhte kompokkhe 30 trade lagbe"
        val nowCal = cal(nowMs)
        val nowThirty = thirtyBucket(nowCal.get(Calendar.MINUTE))
        val nowSession = session(nowCal.get(Calendar.HOUR_OF_DAY))
        fun sameCombo(e: JournalEntry) =
            thirtyOf(e) == nowThirty && sessionOf(e) == nowSession
        val same = d.filter { sameCombo(it) }
        val other = d.filter { !sameCombo(it) }
        if (same.size < 3)
            return "🕐 30min+session vs journal: ekhon $nowThirty " +
                "$nowSession · journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "🕐 30min+session vs journal: ekhon $nowThirty " +
            "$nowSession · journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · baki combo-te ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
