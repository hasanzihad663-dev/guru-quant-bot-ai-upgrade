package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v6.2 brain strong update — purano delete na, duplicate na.
 * Brain Tools 25: 5-minute bucket (ghontar 0-4/5-9/10-14/
 * 15-19/20-24/25-29/30-34/35-39/40-44/45-49/50-54/55-59
 * minute) combo (pair/session/direction/
 * OTC/expiry/stake/Sure/hour-block/payout), after-11-wins,
 * after-11-losses, din-er 7th trade, current 5-min+session
 * vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V62 {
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
    private fun fiveBucket(min: Int): String {
        val start = (min / 5) * 5
        return "ghontar $start-${start + 4} min"
    }
    private fun fiveOf(e: JournalEntry) =
        fiveBucket(cal(e.timestampMs).get(Calendar.MINUTE))
    private fun dayKey(c: Calendar) =
        c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000

    private fun combo(entries: List<JournalEntry>, icon: String,
                      title: String, min: Int,
                      key: (JournalEntry) -> String): String {
        val d = decided(entries)
        if (d.size < min)
            return "$icon $title bujhte kompokkhe $min trade lagbe"
        return rankLine(icon, "$title net (Dubai)",
            d.groupBy { "${fiveOf(it)} ${key(it)}" },
            "3+ trade-er combo 2ta lagbe") +
            " — sample chhoto, sabdhane bujho"
    }

    // 1) 5-minute bucket + pair combo (Dubai)
    fun fivePairNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "5min+pair", 36) { it.assetLabel }
    // 2) 5-minute bucket + session combo (Dubai)
    fun fiveSessionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "5min+session", 30) { sessionOf(it) }
    // 3) 5-minute bucket + direction combo (Dubai)
    fun fiveDirectionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "5min+direction", 30) { it.signalLabel }
    // 4) 5-minute bucket + OTC/Live combo (Dubai)
    fun fiveOtcNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "5min+OTC/Live", 30) {
            if (it.isOtc) "OTC" else "Live"
        }
    // 5) 5-minute bucket + expiry combo (Dubai)
    fun fiveExpiryNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "5min+expiry", 30) { it.expiryLabel }
    // 6) 5-minute bucket + stake band combo (Dubai)
    fun fiveStakeBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "5min+stake", 30) { stakeBand(it.stake) }
    // 7) 5-minute bucket + Sure% band combo (Dubai)
    fun fiveSureBandNet(entries: List<JournalEntry>): String =
        combo(entries, "📆", "5min+Sure", 30) {
            sureBand(it.confidencePct)
        } + " — Sure% estimate, guarantee na"
    // 8) 5-minute bucket + 6-ghonta block combo (Dubai)
    fun fiveHourBlockNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "5min+hour-block", 30) { hourBlockOf(it) }
    // 9) 5-minute bucket + payout band combo (Dubai)
    fun fivePayoutBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "5min+payout", 30) { payoutBand(it.payoutPct) }

    // 10) After 10 wins: por por 11 win-er porer trade
    fun afterElevenWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 60) return "🏆 After-11-wins bujhte kompokkhe 60 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 11) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-11-wins: 11 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-11-wins: ${part("porer trade", after)}" +
            " — lomba win-er por stake barano na, ek stake rakho"
    }
    // 11) After 10 losses: por por 11 loss-er porer trade
    fun afterElevenLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 60) return "🛑 After-11-losses bujhte kompokkhe 60 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 11) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-11-losses: 11 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-11-losses: ${part("porer trade", after)}" +
            " — 11 loss mane ajker jonno bondho, revenge trade na"
    }
    // 12) Din-er 7th trade vs baki (Dubai)
    fun seventhTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 30) return "🌤️ Din-er 7th bujhte kompokkhe 30 trade lagbe"
        val sevenths = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var lastDay = -1; var countToday = 0
        for (e in d) {
            val day = dayKey(cal(e.timestampMs))
            if (day != lastDay) { lastDay = day; countToday = 0 }
            countToday++
            if (countToday == 7) sevenths.add(e) else rests.add(e)
        }
        if (sevenths.size < 4 || rests.size < 4)
            return "🌤️ Din-er 7th: 7th trade ${sevenths.size}ta — aro lagbe"
        return "🌤️ Din-er 7th: ${part("7th", sevenths)} · " +
            part("baki", rests) + " (Dubai time)"
    }
    // 13) Current 5-minute bucket + session vs journal (Dubai)
    fun currentFiveSessionJournal(entries: List<JournalEntry>,
                                nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 30)
            return "🕐 5min+session vs journal bujhte kompokkhe 30 trade lagbe"
        val nowCal = cal(nowMs)
        val nowFive = fiveBucket(nowCal.get(Calendar.MINUTE))
        val nowSession = session(nowCal.get(Calendar.HOUR_OF_DAY))
        fun sameCombo(e: JournalEntry) =
            fiveOf(e) == nowFive && sessionOf(e) == nowSession
        val same = d.filter { sameCombo(it) }
        val other = d.filter { !sameCombo(it) }
        if (same.size < 3)
            return "🕐 5min+session vs journal: ekhon $nowFive " +
                "$nowSession · journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "🕐 5min+session vs journal: ekhon $nowFive " +
            "$nowSession · journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · baki combo-te ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
