package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v7.4 brain strong update — purano delete na, duplicate na.
 * Brain Tools 37: minute 17-bhag bucket (ghontar minute-ke
 * 17 diye bhag kore vagshesh 0-16) combo (pair/session/direction/
 * OTC/expiry/stake/Sure/hour-block/payout), after-23-wins,
 * after-23-losses, din-er 19th trade, current 17-bhag+session
 * vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V74 {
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
    private fun mod17Bucket(min: Int): String =
        "17-bhag vagshesh ${min % 17}"
    private fun mod17Of(e: JournalEntry) =
        mod17Bucket(cal(e.timestampMs).get(Calendar.MINUTE))
    private fun dayKey(c: Calendar) =
        c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000

    private fun combo(entries: List<JournalEntry>, icon: String,
                      title: String, min: Int,
                      key: (JournalEntry) -> String): String {
        val d = decided(entries)
        if (d.size < min)
            return "$icon $title bujhte kompokkhe $min trade lagbe"
        return rankLine(icon, "$title net (Dubai)",
            d.groupBy { "${mod17Of(it)} ${key(it)}" },
            "3+ trade-er combo 2ta lagbe") +
            " — sample chhoto, sabdhane bujho"
    }

    // 1) minute 17-bhag bucket + pair combo (Dubai)
    fun mod17PairNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "17-bhag+pair", 40) { it.assetLabel }
    // 2) minute 17-bhag bucket + session combo (Dubai)
    fun mod17SessionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "17-bhag+session", 40) { sessionOf(it) }
    // 3) minute 17-bhag bucket + direction combo (Dubai)
    fun mod17DirectionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "17-bhag+direction", 40) { it.signalLabel }
    // 4) minute 17-bhag bucket + OTC/Live combo (Dubai)
    fun mod17OtcNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "17-bhag+OTC/Live", 40) {
            if (it.isOtc) "OTC" else "Live"
        }
    // 5) minute 17-bhag bucket + expiry combo (Dubai)
    fun mod17ExpiryNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "17-bhag+expiry", 40) { it.expiryLabel }
    // 6) minute 17-bhag bucket + stake band combo (Dubai)
    fun mod17StakeBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "17-bhag+stake", 40) { stakeBand(it.stake) }
    // 7) minute 17-bhag bucket + Sure% band combo (Dubai)
    fun mod17SureBandNet(entries: List<JournalEntry>): String =
        combo(entries, "📆", "17-bhag+Sure", 40) {
            sureBand(it.confidencePct)
        } + " — Sure% estimate, guarantee na"
    // 8) minute 17-bhag bucket + 6-ghonta block combo (Dubai)
    fun mod17HourBlockNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "17-bhag+hour-block", 40) { hourBlockOf(it) }
    // 9) minute 17-bhag bucket + payout band combo (Dubai)
    fun mod17PayoutBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "17-bhag+payout", 40) { payoutBand(it.payoutPct) }

    // 10) After 23 wins: por por 23 win-er porer trade
    fun afterTwentyThreeWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 100) return "🏆 After-23-wins bujhte kompokkhe 100 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 23) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-23-wins: 23 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-23-wins: ${part("porer trade", after)}" +
            " — lomba win-er por stake barano na, ek stake rakho"
    }
    // 11) After 23 losses: por por 23 loss-er porer trade
    fun afterTwentyThreeLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 100) return "🛑 After-23-losses bujhte kompokkhe 100 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 23) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-23-losses: 23 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-23-losses: ${part("porer trade", after)}" +
            " — 23 loss mane ajker jonno bondho, revenge trade na"
    }
    // 12) Din-er 19th trade vs baki (Dubai)
    fun nineteenthTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 40) return "🌤️ Din-er 19th bujhte kompokkhe 40 trade lagbe"
        val nineteenths = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var lastDay = -1; var countToday = 0
        for (e in d) {
            val day = dayKey(cal(e.timestampMs))
            if (day != lastDay) { lastDay = day; countToday = 0 }
            countToday++
            if (countToday == 19) nineteenths.add(e) else rests.add(e)
        }
        if (nineteenths.size < 4 || rests.size < 4)
            return "🌤️ Din-er 19th: 19th trade ${nineteenths.size}ta — aro lagbe"
        return "🌤️ Din-er 19th: ${part("19th", nineteenths)} · " +
            part("baki", rests) + " (Dubai time)"
    }
    // 13) Current minute 17-bhag bucket + session vs journal (Dubai)
    fun currentMod17SessionJournal(entries: List<JournalEntry>,
                                nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 30)
            return "🕐 17-bhag+session vs journal bujhte kompokkhe 30 trade lagbe"
        val nowCal = cal(nowMs)
        val nowMod17 = mod17Bucket(nowCal.get(Calendar.MINUTE))
        val nowSession = session(nowCal.get(Calendar.HOUR_OF_DAY))
        fun sameCombo(e: JournalEntry) =
            mod17Of(e) == nowMod17 && sessionOf(e) == nowSession
        val same = d.filter { sameCombo(it) }
        val other = d.filter { !sameCombo(it) }
        if (same.size < 3)
            return "🕐 17-bhag+session vs journal: ekhon $nowMod17 " +
                "$nowSession · journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "🕐 17-bhag+session vs journal: ekhon $nowMod17 " +
            "$nowSession · journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · baki combo-te ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
