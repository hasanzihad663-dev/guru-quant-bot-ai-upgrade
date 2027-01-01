package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v5.6 brain strong update — purano delete na, duplicate na.
 * Brain Tools 19: weekday+payout band, weekday+sure band,
 * hour-block+stake band, after-5-wins, after-5-losses,
 * first trade of day, last trade of day, price+payout band,
 * stake+payout band, session+price band, pair+weekend,
 * expiry+weekend, current hour-block vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V56 {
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
    private fun medianStake(d: List<JournalEntry>): Double {
        val s = d.map { it.stake }.sorted()
        return if (s.isEmpty()) 0.0 else s[s.size / 2]
    }
    private fun stakeBand(e: JournalEntry, median: Double) =
        if (e.stake > median) "boro stake" else "chhoto stake"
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
    private fun weekendLabel(c: Calendar): String {
        val dow = c.get(Calendar.DAY_OF_WEEK)
        return if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY)
            "weekend" else "weekday"
    }
    private fun dayKey(c: Calendar) =
        c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000

    // 1) Weekday + payout band combo (Dubai)
    fun weekdayPayoutBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 24) return "📅 Weekday+payout bujhte kompokkhe 24 trade lagbe"
        return rankLine("📅", "Weekday+payout net (Dubai)",
            d.groupBy {
                "${days[cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)]} " +
                    payoutBand(it.payoutPct)
            }, "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — sample chhoto, sabdhane bujho"
    }

    // 2) Weekday + Sure% band combo (Dubai)
    fun weekdaySureBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "📅 Weekday+Sure bujhte kompokkhe 24 trade lagbe"
        return rankLine("📅", "Weekday+Sure net (Dubai)",
            d.groupBy {
                "${days[cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)]} " +
                    sureBand(it.confidencePct)
            }, "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — Sure% estimate, guarantee na"
    }

    // 3) 6-ghonta block + stake band combo (Dubai, median diye vag)
    fun hourBlockStakeBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake.isFinite() && it.stake > 0 }
        if (d.size < 24) return "🕐 Hour-block+stake bujhte kompokkhe 24 trade lagbe"
        val median = medianStake(d)
        return rankLine("🕐", "Hour-block+stake net (Dubai)",
            d.groupBy {
                "${hourBlock(cal(it.timestampMs).get(Calendar.HOUR_OF_DAY))} " +
                    stakeBand(it, median)
            }, "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 4) After 5 wins: por por 5 win-er porer trade
    fun afterFiveWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 25) return "🏆 After-5-wins bujhte kompokkhe 25 trade lagbe"
        val after = mutableListOf<JournalEntry>()
        var run = 0
        for (e in d) {
            if (run >= 5) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-5-wins: 5 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-5-wins: ${part("porer trade", after)}" +
            " — lomba win-er por overconfidence na, ek stake rakho"
    }

    // 5) After 5 losses: por por 5 loss-er porer trade
    fun afterFiveLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 25) return "🛑 After-5-losses bujhte kompokkhe 25 trade lagbe"
        val after = mutableListOf<JournalEntry>()
        var run = 0
        for (e in d) {
            if (run >= 5) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-5-losses: 5 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-5-losses: ${part("porer trade", after)}" +
            " — 5 loss mane ajker jonno break, revenge trade na"
    }

    // 6) First trade of day: din-er prothom trade vs baki (Dubai)
    fun firstTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🌅 Din-er prothom bujhte kompokkhe 20 trade lagbe"
        val firsts = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var lastDay = -1
        for (e in d) {
            val day = dayKey(cal(e.timestampMs))
            if (day != lastDay) { firsts.add(e); lastDay = day }
            else rests.add(e)
        }
        if (firsts.size < 4 || rests.size < 4)
            return "🌅 Din-er prothom: prothom trade ${firsts.size}ta — aro lagbe"
        return "🌅 Din-er prothom: ${part("prothom", firsts)} · " +
            part("baki", rests) + " (Dubai time)"
    }

    // 7) Last trade of day: din-er sesh trade vs baki (Dubai)
    fun lastTradeOfDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🌇 Din-er sesh bujhte kompokkhe 20 trade lagbe"
        val lasts = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        for (i in d.indices) {
            val day = dayKey(cal(d[i].timestampMs))
            val next = d.getOrNull(i + 1)
            val isLast = next == null || dayKey(cal(next.timestampMs)) != day
            if (isLast) lasts.add(d[i]) else rests.add(d[i])
        }
        if (lasts.size < 4 || rests.size < 4)
            return "🌇 Din-er sesh: sesh trade ${lasts.size}ta — aro lagbe"
        return "🌇 Din-er sesh: ${part("sesh", lasts)} · " +
            part("baki", rests) + " (Dubai time)"
    }

    // 8) Price band + payout band combo
    fun pricePayoutBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            it.price.isFinite() && it.price > 0 &&
                it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 20) return "🏷️ Price+payout bujhte kompokkhe 20 trade lagbe"
        return rankLine("🏷️", "Price+payout net",
            d.groupBy { "${priceBand(it.price)} ${payoutBand(it.payoutPct)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 9) Stake band + payout band combo (median diye vag)
    fun stakePayoutBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            it.stake.isFinite() && it.stake > 0 &&
                it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 20) return "💸 Stake+payout bujhte kompokkhe 20 trade lagbe"
        val median = medianStake(d)
        return rankLine("💸", "Stake+payout net",
            d.groupBy { "${stakeBand(it, median)} ${payoutBand(it.payoutPct)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — boro stake + kom payout hole risk beshi"
    }

    // 10) Session + price band combo (Dubai)
    fun sessionPriceBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.price.isFinite() && it.price > 0 }
        if (d.size < 20) return "🌍 Session+price bujhte kompokkhe 20 trade lagbe"
        return rankLine("🌍", "Session+price net (Dubai)",
            d.groupBy { "${sessionOf(it)} ${priceBand(it.price)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 11) Pair + weekend/weekday combo (Dubai)
    fun pairWeekendNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "💱 Pair+weekend bujhte kompokkhe 24 trade lagbe"
        return rankLine("💱", "Pair+weekend net (Dubai)",
            d.groupBy { "${it.assetLabel} ${weekendLabel(cal(it.timestampMs))}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — weekend-e OTC price alada hote pare, sabdhan"
    }

    // 12) Expiry + weekend/weekday combo (Dubai)
    fun expiryWeekendNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "⏱️ Expiry+weekend bujhte kompokkhe 24 trade lagbe"
        return rankLine("⏱️", "Expiry+weekend net (Dubai)",
            d.groupBy { "${it.expiryLabel} ${weekendLabel(cal(it.timestampMs))}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 13) Current hour-block vs journal: ekhonkar block-er record (Dubai)
    fun currentHourBlockJournal(entries: List<JournalEntry>,
                                nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 15)
            return "🕐 Hour-block vs journal bujhte kompokkhe 15 trade lagbe"
        val nowBlock = hourBlock(cal(nowMs).get(Calendar.HOUR_OF_DAY))
        val same = d.filter {
            hourBlock(cal(it.timestampMs).get(Calendar.HOUR_OF_DAY)) == nowBlock
        }
        val other = d.filter {
            hourBlock(cal(it.timestampMs).get(Calendar.HOUR_OF_DAY)) != nowBlock
        }
        if (same.size < 3)
            return "🕐 Hour-block vs journal: ekhon $nowBlock · " +
                "journal-e ei block ${same.size}ta — 3ta lagbe"
        return "🕐 Hour-block vs journal: ekhon $nowBlock · " +
            "journal-e ${part("block", same)}" +
            if (other.size >= 3) " · baki block-e ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
