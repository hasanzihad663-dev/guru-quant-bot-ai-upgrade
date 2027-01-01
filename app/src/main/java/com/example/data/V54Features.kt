package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v5.4 brain strong update — purano delete na, duplicate na.
 * Brain Tools 17: session+weekday, session+expiry, pair+price band,
 * pair+stake band, pair+payout band, expiry+stake band,
 * direction+stake+OTC, after-3-wins, first trade of session,
 * before-long-break, current session vs journal,
 * current expiry+OTC vs journal, stake quartile net.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V54 {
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
    private fun dir(e: JournalEntry) = when {
        e.signalLabel.contains("CALL", true) ||
            e.signalLabel.contains("BUY", true) -> "CALL"
        e.signalLabel.contains("PUT", true) ||
            e.signalLabel.contains("SELL", true) -> "PUT"
        else -> ""
    }
    private fun otc(e: JournalEntry) = if (e.isOtc) "OTC" else "Live"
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

    // 1) Session + weekday combo (Dubai)
    fun sessionWeekdayNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "🌍 Session+weekday bujhte kompokkhe 24 trade lagbe"
        return rankLine("🌍", "Session+weekday net (Dubai)",
            d.groupBy {
                "${sessionOf(it)} ${days[cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)]}"
            }, "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — sample chhoto, sabdhane bujho"
    }

    // 2) Session + expiry combo (Dubai)
    fun sessionExpiryNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "⏳ Session+expiry bujhte kompokkhe 20 trade lagbe"
        return rankLine("⏳", "Session+expiry net (Dubai)",
            d.groupBy { "${sessionOf(it)} ${it.expiryLabel}" },
            "4+ trade-er combo 2ta lagbe")
    }

    // 3) Pair + price band combo
    fun pairPriceBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.price.isFinite() && it.price > 0 }
        if (d.size < 20) return "🏷️ Pair+price bujhte kompokkhe 20 trade lagbe"
        fun band(p: Double) = when {
            p >= 1000 -> "price 1000+"; p >= 10 -> "price 10-999"
            p >= 1 -> "price 1-9.99"; else -> "price 1-er niche"
        }
        return rankLine("🏷️", "Pair+price net",
            d.groupBy { "${it.assetLabel} ${band(it.price)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 4) Pair + stake band combo (median diye vag)
    fun pairStakeBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake.isFinite() && it.stake > 0 }
        if (d.size < 20) return "💵 Pair+stake bujhte kompokkhe 20 trade lagbe"
        val median = medianStake(d)
        return rankLine("💵",
            "Pair+stake net (median ${"%.2f".format(median)})",
            d.groupBy { "${it.assetLabel} ${stakeBand(it, median)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 5) Pair + payout band combo
    fun pairPayoutBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 20) return "💰 Pair+payout bujhte kompokkhe 20 trade lagbe"
        fun band(p: Double) = when {
            p >= 85 -> "payout 85%+"; p >= 75 -> "payout 75-84%"
            else -> "payout 75%-er niche"
        }
        return rankLine("💰", "Pair+payout net",
            d.groupBy { "${it.assetLabel} ${band(it.payoutPct)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 6) Expiry + stake band combo
    fun expiryStakeBandNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake.isFinite() && it.stake > 0 }
        if (d.size < 20) return "⏳ Expiry+stake bujhte kompokkhe 20 trade lagbe"
        val median = medianStake(d)
        return rankLine("⏳",
            "Expiry+stake net (median ${"%.2f".format(median)})",
            d.groupBy { "${it.expiryLabel} ${stakeBand(it, median)}" },
            "4+ trade-er combo 2ta lagbe")
    }

    // 7) Direction + stake band + OTC/Live triple
    fun directionStakeOtcNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            dir(it).isNotEmpty() && it.stake.isFinite() && it.stake > 0
        }
        if (d.size < 24) return "🧭 Direction+stake+OTC bujhte kompokkhe 24 trade lagbe"
        val median = medianStake(d)
        return rankLine("🧭", "Direction+stake+OTC net",
            d.groupBy { "${dir(it)} ${stakeBand(it, median)} ${otc(it)}" },
            "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — sample chhoto, sabdhane bujho"
    }

    // 8) After 3 wins: por por 3 win-er porer trade
    fun afterThreeWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🏆 After-3-wins bujhte kompokkhe 20 trade lagbe"
        val after = mutableListOf<JournalEntry>()
        var run = 0
        for (e in d) {
            if (run >= 3) after.add(e)
            run = if (e.result == "WIN") run + 1 else 0
        }
        if (after.size < 3)
            return "🏆 After-3-wins: 3 win-er porer trade ${after.size}ta — 3ta lagbe"
        return "🏆 After-3-wins: ${part("porer trade", after)}" +
            " — win-er por overconfidence na, stake ek rakho"
    }

    // 9) First trade of session: session bodlanor por prothom trade
    fun firstTradeOfSession(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🌅 Session-er prothom bujhte kompokkhe 20 trade lagbe"
        val firsts = mutableListOf<JournalEntry>()
        val rests = mutableListOf<JournalEntry>()
        var prevSession = ""
        var prevDay = -1
        for (e in d) {
            val c = cal(e.timestampMs)
            val s = session(c.get(Calendar.HOUR_OF_DAY))
            val day = c.get(Calendar.DAY_OF_YEAR) + c.get(Calendar.YEAR) * 1000
            if (s != prevSession || day != prevDay) firsts.add(e) else rests.add(e)
            prevSession = s; prevDay = day
        }
        if (firsts.size < 4 || rests.size < 4)
            return "🌅 Session-er prothom: prothom trade ${firsts.size}ta — aro lagbe"
        return "🌅 Session-er prothom: ${part("prothom", firsts)} · " +
            part("baki", rests) + " (Dubai time)"
    }

    // 10) Before long break: 6+ ghonta gap-er ager sesh trade
    fun beforeLongBreak(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🌙 Break-er age bujhte kompokkhe 20 trade lagbe"
        val before = mutableListOf<JournalEntry>()
        for (i in 0 until d.size - 1) {
            if (d[i + 1].timestampMs - d[i].timestampMs >= 6 * 3600000L)
                before.add(d[i])
        }
        if (before.size < 3)
            return "🌙 Break-er age: 6+ ghonta gap-er ager trade ${before.size}ta — 3ta lagbe"
        return "🌙 Break-er age (6+ ghonta gap-er ager sesh trade): " +
            part("sesh trade", before)
    }

    // 11) Current session vs journal: ekhonkar session-er record
    fun currentSessionJournal(entries: List<JournalEntry>,
                              nowMs: Long = System.currentTimeMillis()): String {
        val d = decided(entries)
        if (d.size < 15)
            return "🌍 Session vs journal bujhte kompokkhe 15 trade lagbe"
        val nowSession = session(cal(nowMs).get(Calendar.HOUR_OF_DAY))
        val same = d.filter { sessionOf(it) == nowSession }
        val other = d.filter { sessionOf(it) != nowSession }
        if (same.size < 3)
            return "🌍 Session vs journal: ekhon $nowSession · " +
                "journal-e ei session ${same.size}ta — 3ta lagbe"
        return "🌍 Session vs journal: ekhon $nowSession · " +
            "journal-e ${part("session", same)}" +
            if (other.size >= 3) " · baki session-e ${winPct(other)}% win " +
                "(${other.size})" else ""
    }

    // 12) Current expiry+OTC vs journal
    fun currentExpiryOtcJournal(entries: List<JournalEntry>,
                                currentExpiryLabel: String,
                                currentIsOtc: Boolean): String {
        val d = decided(entries)
        if (d.size < 15)
            return "⏳ Expiry+OTC vs journal bujhte kompokkhe 15 trade lagbe"
        val label = if (currentIsOtc) "OTC" else "Live"
        val same = d.filter {
            it.expiryLabel == currentExpiryLabel && it.isOtc == currentIsOtc
        }
        val other = d.filter {
            it.expiryLabel == currentExpiryLabel && it.isOtc != currentIsOtc
        }
        if (same.size < 3)
            return "⏳ Expiry+OTC vs journal: ekhon $currentExpiryLabel $label · " +
                "journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "⏳ Expiry+OTC vs journal: ekhon $currentExpiryLabel $label · " +
            "journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · ulta mode-e ${winPct(other)}% win " +
                "(${other.size})" else ""
    }

    // 13) Stake quartile net: stake-ke 4 vage vag kore net
    fun stakeQuartileNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake.isFinite() && it.stake > 0 }
        if (d.size < 24) return "💵 Stake quartile bujhte kompokkhe 24 trade lagbe"
        val stakes = d.map { it.stake }.sorted()
        fun q(p: Double) = stakes[((stakes.size - 1) * p).toInt()]
        val q1 = q(0.25); val q2 = q(0.5); val q3 = q(0.75)
        fun band(s: Double) = when {
            s <= q1 -> "stake Q1 chhoto"; s <= q2 -> "stake Q2"
            s <= q3 -> "stake Q3"; else -> "stake Q4 boro"
        }
        return rankLine("💵", "Stake quartile net",
            d.groupBy { band(it.stake) },
            "4+ trade-er vag 2ta lagbe") +
            " — boro stake-e net kharap hole stake komao"
    }
}
