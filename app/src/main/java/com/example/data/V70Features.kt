package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v7.0 brain strong update — purano delete na, duplicate na.
 * Brain Tools 33: jor/bijor minute bucket (ghontar jor minute /
 * bijor minute) combo (pair/session/direction/
 * OTC/expiry/stake/Sure/hour-block/payout), after-19-wins,
 * after-19-losses, din-er 15th trade, current jor/bijor+session
 * vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V70 {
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
    private fun parityBucket(min: Int): String =
        if (min % 2 == 0) "jor minute" else "bijor minute"
    private fun parityOf(e: JournalEntry) =
        parityBucket(cal(e.timestampMs).get(Calendar.MINUTE))
    private fun dayKey(c: Calendar) =
        c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000

    private fun combo(entries: List<JournalEntry>, icon: String,
                      title: String, min: Int,
                      key: (JournalEntry) -> String): String {
        val d = decided(entries)
        if (d.size < min)
            return "$icon $title bujhte kompokkhe $min trade lagbe"
        return rankLine(icon, "$title net (Dubai)",
            d.groupBy { "${parityOf(it)} ${key(it)}" },
            "3+ trade-er combo 2ta lagbe") +
            " — sample chhoto, sabdhane bujho"
    }

    // 1) jor/bijor minute bucket + pair combo (Dubai)
    fun parityPairNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "jor-bijor+pair", 40) { it.assetLabel }
    // 2) jor/bijor minute bucket + session combo (Dubai)
    fun paritySessionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "jor-bijor+session", 40) { sessionOf(it) }
    // 3) jor/bijor minute bucket + direction combo (Dubai)
    fun parityDirectionNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "jor-bijor+direction", 40) { it.signalLabel }
    // 4) jor/bijor minute bucket + OTC/Live combo (Dubai)
    fun parityOtcNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "jor-bijor+OTC/Live", 40) {
            if (it.isOtc) "OTC" else "Live"
        }
    // 5) jor/bijor minute bucket + expiry combo (Dubai)
    fun parityExpiryNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "jor-bijor+expiry", 40) { it.expiryLabel }
    // 6) jor/bijor minute bucket + stake band combo (Dubai)
    fun parityStakeBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "jor-bijor+stake", 40) { stakeBand(it.stake) }
    // 7) jor/bijor minute bucket + Sure% band combo (Dubai)
    fun paritySureBandNet(entries: List<JournalEntry>): String =
        combo(entries, "📆", "jor-bijor+Sure", 40) {
            sureBand(it.confidencePct)
        } + " — Sure% estimate, guarantee na"
    // 8) jor/bijor minute bucket + 6-ghonta block combo (Dubai)
    fun parityHourBlockNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "jor-bijor+hour-block", 40) { hourBlockOf(it) }
    // 9) jor/bijor minute bucket + payout band combo (Dubai)
    fun parityPayoutBandNet(entries: List<JournalEntry>) =
        combo(entries, "📆", "jor-bijor+payout", 40) { payoutBand(it.payoutPct) }

    // 10) After 19 wins: por por 19 win-er porer trade
    fun afterNineteenWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 95) return "🏆 After-19-wins bujhte kompokkhe 95 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 19) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-19-wins: 19 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-19-wins: ${part("porer trade", after)}" +
            " — lomba win-er por stake barano na, ek stake rakho"
    }
    // 11) After 19 losses: por por 19 loss-er porer trade
    fun afterNineteenLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 95) return "🛑 After-19-losses bujhte kompokkhe 95 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 19) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-19-losses: 19 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-19-losses: ${part("porer trade", after)}" +
            " — 19 loss mane ajker jonno bondho, revenge trade na"
    }
    // 12) Din-er 15th trade vs baki (Dubai)
    fun fifteenthTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 36) return "🌤️ Din-er 15th bujhte kompokkhe 36 trade lagbe"
        val fifteenths = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var lastDay = -1; var countToday = 0
        for (e in d) {
            val day = dayKey(cal(e.timestampMs))
            if (day != lastDay) { lastDay = day; countToday = 0 }
            countToday++
            if (countToday == 15) fifteenths.add(e) else rests.add(e)
        }
        if (fifteenths.size < 4 || rests.size < 4)
            return "🌤️ Din-er 15th: 15th trade ${fifteenths.size}ta — aro lagbe"
        return "🌤️ Din-er 15th: ${part("15th", fifteenths)} · " +
            part("baki", rests) + " (Dubai time)"
    }
    // 13) Current jor/bijor minute bucket + session vs journal (Dubai)
    fun currentParitySessionJournal(entries: List<JournalEntry>,
                                nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 30)
            return "🕐 jor-bijor+session vs journal bujhte kompokkhe 30 trade lagbe"
        val nowCal = cal(nowMs)
        val nowParity = parityBucket(nowCal.get(Calendar.MINUTE))
        val nowSession = session(nowCal.get(Calendar.HOUR_OF_DAY))
        fun sameCombo(e: JournalEntry) =
            parityOf(e) == nowParity && sessionOf(e) == nowSession
        val same = d.filter { sameCombo(it) }
        val other = d.filter { !sameCombo(it) }
        if (same.size < 3)
            return "🕐 jor-bijor+session vs journal: ekhon $nowParity " +
                "$nowSession · journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "🕐 jor-bijor+session vs journal: ekhon $nowParity " +
            "$nowSession · journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · baki combo-te ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
