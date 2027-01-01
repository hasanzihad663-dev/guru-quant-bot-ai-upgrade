package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v6.7 brain strong update — purano delete na, duplicate na.
 * Brain Tools 30: 15-minute bucket (ghontar 0-14/15-29/30-44/
 * 45-59 minute) combo (pair/session/direction/
 * OTC/expiry/stake/Sure/hour-block/payout), after-16-wins,
 * after-16-losses, din-er 12th trade, current 15-min+session
 * vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V67 {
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
    private fun fifteenBucket(min: Int): String {
        val start = (min / 15) * 15
        return "ghontar $start-${start + 14} min"
    }
    private fun fifteenOf(e: JournalEntry) =
        fifteenBucket(cal(e.timestampMs).get(Calendar.MINUTE))
    private fun dayKey(c: Calendar) =
        c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000

    private fun combo(entries: List<JournalEntry>, icon: String,
                      title: String, min: Int,
                      key: (JournalEntry) -> String): String {
        val d = decided(entries)
        if (d.size < min)
            return "$icon $title bujhte kompokkhe $min trade lagbe"
        return rankLine(icon, "$title net (Dubai)",
            d.groupBy { "${fifteenOf(it)} ${key(it)}" },
            "3+ trade-er combo 2ta lagbe") +
            " — sample chhoto, sabdhane bujho"
    }

    // 1) 15-minute bucket + pair combo (Dubai)
    fun fifteenPairNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "15min+pair", 40) { it.assetLabel }
    // 2) 15-minute bucket + session combo (Dubai)
    fun fifteenSessionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "15min+session", 40) { sessionOf(it) }
    // 3) 15-minute bucket + direction combo (Dubai)
    fun fifteenDirectionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "15min+direction", 40) { it.signalLabel }
    // 4) 15-minute bucket + OTC/Live combo (Dubai)
    fun fifteenOtcNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "15min+OTC/Live", 40) {
            if (it.isOtc) "OTC" else "Live"
        }
    // 5) 15-minute bucket + expiry combo (Dubai)
    fun fifteenExpiryNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "15min+expiry", 40) { it.expiryLabel }
    // 6) 15-minute bucket + stake band combo (Dubai)
    fun fifteenStakeBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "15min+stake", 40) { stakeBand(it.stake) }
    // 7) 15-minute bucket + Sure% band combo (Dubai)
    fun fifteenSureBandNet(entries: List<JournalEntry>): String =
        combo(entries, "📆", "15min+Sure", 40) {
            sureBand(it.confidencePct)
        } + " — Sure% estimate, guarantee na"
    // 8) 15-minute bucket + 6-ghonta block combo (Dubai)
    fun fifteenHourBlockNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "15min+hour-block", 40) { hourBlockOf(it) }
    // 9) 15-minute bucket + payout band combo (Dubai)
    fun fifteenPayoutBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "15min+payout", 40) { payoutBand(it.payoutPct) }

    // 10) After 16 wins: por por 16 win-er porer trade
    fun afterSixteenWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 90) return "🏆 After-16-wins bujhte kompokkhe 90 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 16) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-16-wins: 16 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-16-wins: ${part("porer trade", after)}" +
            " — lomba win-er por stake barano na, ek stake rakho"
    }
    // 11) After 16 losses: por por 16 loss-er porer trade
    fun afterSixteenLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 90) return "🛑 After-16-losses bujhte kompokkhe 90 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 16) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-16-losses: 16 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-16-losses: ${part("porer trade", after)}" +
            " — 16 loss mane ajker jonno bondho, revenge trade na"
    }
    // 12) Din-er 12th trade vs baki (Dubai)
    fun twelfthTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 34) return "🌤️ Din-er 12th bujhte kompokkhe 34 trade lagbe"
        val twelfths = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var lastDay = -1; var countToday = 0
        for (e in d) {
            val day = dayKey(cal(e.timestampMs))
            if (day != lastDay) { lastDay = day; countToday = 0 }
            countToday++
            if (countToday == 12) twelfths.add(e) else rests.add(e)
        }
        if (twelfths.size < 4 || rests.size < 4)
            return "🌤️ Din-er 12th: 12th trade ${twelfths.size}ta — aro lagbe"
        return "🌤️ Din-er 12th: ${part("12th", twelfths)} · " +
            part("baki", rests) + " (Dubai time)"
    }
    // 13) Current 15-minute bucket + session vs journal (Dubai)
    fun currentFifteenSessionJournal(entries: List<JournalEntry>,
                                nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 30)
            return "🕐 15min+session vs journal bujhte kompokkhe 30 trade lagbe"
        val nowCal = cal(nowMs)
        val nowFifteen = fifteenBucket(nowCal.get(Calendar.MINUTE))
        val nowSession = session(nowCal.get(Calendar.HOUR_OF_DAY))
        fun sameCombo(e: JournalEntry) =
            fifteenOf(e) == nowFifteen && sessionOf(e) == nowSession
        val same = d.filter { sameCombo(it) }
        val other = d.filter { !sameCombo(it) }
        if (same.size < 3)
            return "🕐 15min+session vs journal: ekhon $nowFifteen " +
                "$nowSession · journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "🕐 15min+session vs journal: ekhon $nowFifteen " +
            "$nowSession · journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · baki combo-te ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
