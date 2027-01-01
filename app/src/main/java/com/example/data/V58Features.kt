package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v5.8 brain strong update — purano delete na, duplicate na.
 * Brain Tools 21: month-half combo (weekday/pair/expiry/OTC/stake/
 * Sure/price/hour-block/session), after-7-wins, after-7-losses,
 * din-er 3rd trade, current pair+hour-block vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V58 {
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
    private val days = listOf("", "Robi", "Som", "Mongol", "Budh",
        "Brihospoti", "Shukro", "Shoni")
    private fun sureBand(c: Int) = when {
        c >= 63 -> "Sure 63%+"; c >= 58 -> "Sure 58-62%"
        else -> "Sure 58%-er niche"
    }
    private fun priceBand(p: Double) = when {
        p >= 1000 -> "price 1000+"; p >= 10 -> "price 10-999"
        p >= 1 -> "price 1-9.99"; else -> "price 1-er niche"
    }
    private fun stakeBand(s: Double) = when {
        s >= 40 -> "stake 40+"; s >= 20 -> "stake 20-39"
        s >= 10 -> "stake 10-19"; else -> "stake 10-er niche"
    }
    private fun hourBlock(h: Int) = when (h) {
        in 0..5 -> "rat 0-5"; in 6..11 -> "sokal 6-11"
        in 12..17 -> "dupur 12-17"; else -> "sondhya 18-23"
    }
    private fun hourBlockOf(e: JournalEntry) =
        hourBlock(cal(e.timestampMs).get(Calendar.HOUR_OF_DAY))
    private fun halfOf(e: JournalEntry) =
        if (cal(e.timestampMs).get(Calendar.DAY_OF_MONTH) <= 15)
            "masher prothom ordhek" else "masher sesh ordhek"
    private fun dayKey(c: Calendar) =
        c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000

    private fun combo(entries: List<JournalEntry>, icon: String,
                      title: String, min: Int,
                      key: (JournalEntry) -> String): String {
        val d = decided(entries)
        if (d.size < min)
            return "$icon $title bujhte kompokkhe $min trade lagbe"
        return rankLine(icon, "$title net (Dubai)",
            d.groupBy { "${halfOf(it)} ${key(it)}" },
            "3+ trade-er combo 2ta lagbe") +
            " — sample chhoto, sabdhane bujho"
    }

    // 1) Month-half + weekday combo (Dubai)
    fun monthHalfWeekdayNet(entries: List<JournalEntry>) =
        combo(entries, "🗓️", "Month-half+weekday", 24) {
            days[cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)]
        }
    // 2) Month-half + pair combo (Dubai)
    fun monthHalfPairNet(entries: List<JournalEntry>) =
        combo(entries, "🗓️", "Month-half+pair", 24) { it.assetLabel }
    // 3) Month-half + expiry combo (Dubai)
    fun monthHalfExpiryNet(entries: List<JournalEntry>) =
        combo(entries, "🗓️", "Month-half+expiry", 20) { it.expiryLabel }
    // 4) Month-half + OTC/Live combo (Dubai)
    fun monthHalfOtcNet(entries: List<JournalEntry>) =
        combo(entries, "🗓️", "Month-half+OTC/Live", 20) {
            if (it.isOtc) "OTC" else "Live"
        }
    // 5) Month-half + stake band combo (Dubai)
    fun monthHalfStakeBandNet(entries: List<JournalEntry>) =
        combo(entries, "🗓️", "Month-half+stake", 20) { stakeBand(it.stake) }
    // 6) Month-half + Sure% band combo (Dubai)
    fun monthHalfSureBandNet(entries: List<JournalEntry>): String =
        combo(entries, "🗓️", "Month-half+Sure", 20) {
            sureBand(it.confidencePct)
        } + " — Sure% estimate, guarantee na"
    // 7) Month-half + price band combo (Dubai)
    fun monthHalfPriceBandNet(entries: List<JournalEntry>): String {
        val d = entries.filter { it.price.isFinite() && it.price > 0 }
        return combo(d, "🗓️", "Month-half+price", 20) { priceBand(it.price) }
    }
    // 8) Month-half + 6-ghonta block combo (Dubai)
    fun monthHalfHourBlockNet(entries: List<JournalEntry>) =
        combo(entries, "🗓️", "Month-half+hour-block", 20) { hourBlockOf(it) }
    // 9) Month-half + session combo (Dubai)
    fun monthHalfSessionNet(entries: List<JournalEntry>) =
        combo(entries, "🗓️", "Month-half+session", 20) { sessionOf(it) }

    // 10) After 7 wins: por por 7 win-er porer trade
    fun afterSevenWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 35) return "🏆 After-7-wins bujhte kompokkhe 35 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 7) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-7-wins: 7 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-7-wins: ${part("porer trade", after)}" +
            " — lomba win-er por stake barano na, ek stake rakho"
    }
    // 11) After 7 losses: por por 7 loss-er porer trade
    fun afterSevenLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 35) return "🛑 After-7-losses bujhte kompokkhe 35 trade lagbe"
        val after = mutableListOf<JournalEntry>(); var run = 0
        for (e in d) {
            if (run >= 7) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-7-losses: 7 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-7-losses: ${part("porer trade", after)}" +
            " — 7 loss mane ajker jonno bondho, revenge trade na"
    }
    // 12) Din-er 3rd trade vs baki (Dubai)
    fun thirdTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "🌤️ Din-er 3rd bujhte kompokkhe 24 trade lagbe"
        val thirds = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var lastDay = -1; var countToday = 0
        for (e in d) {
            val day = dayKey(cal(e.timestampMs))
            if (day != lastDay) { lastDay = day; countToday = 0 }
            countToday++
            if (countToday == 3) thirds.add(e) else rests.add(e)
        }
        if (thirds.size < 4 || rests.size < 4)
            return "🌤️ Din-er 3rd: 3rd trade ${thirds.size}ta — aro lagbe"
        return "🌤️ Din-er 3rd: ${part("3rd", thirds)} · " +
            part("baki", rests) + " (Dubai time)"
    }
    // 13) Current hour-block + month-half vs journal (Dubai)
    fun currentHourBlockMonthHalfJournal(entries: List<JournalEntry>,
                                nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 20)
            return "🕐 Hour-block+month-half vs journal bujhte kompokkhe 20 trade lagbe"
        val nowCal = cal(nowMs)
        val nowBlock = hourBlock(nowCal.get(Calendar.HOUR_OF_DAY))
        val nowHalf = if (nowCal.get(Calendar.DAY_OF_MONTH) <= 15)
            "masher prothom ordhek" else "masher sesh ordhek"
        fun sameCombo(e: JournalEntry) =
            hourBlockOf(e) == nowBlock && halfOf(e) == nowHalf
        val same = d.filter { sameCombo(it) }
        val other = d.filter { !sameCombo(it) }
        if (same.size < 3)
            return "🕐 Hour-block+month-half vs journal: ekhon $nowBlock " +
                "$nowHalf · journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "🕐 Hour-block+month-half vs journal: ekhon $nowBlock " +
            "$nowHalf · journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · baki combo-te ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
