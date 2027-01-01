package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v5.3 brain strong update — purano delete na, duplicate na.
 * Brain Tools 16: pair+OTC, pair+session, pair+weekday,
 * expiry+weekday, Sure+OTC, stake+OTC, payout+OTC, price+OTC,
 * weekend+direction, direction share trend, after-3-losses,
 * after-direction-run, current pair+OTC vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V53 {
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
    private val days = listOf("", "Robi", "Som", "Mongol", "Budh",
        "Brihospoti", "Shukro", "Shoni")

    // 1) Pair + OTC/Live combo
    fun pairOtcNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🎯 Pair+OTC net bujhte kompokkhe 20 trade lagbe"
        return rankLine("🎯", "Pair+OTC net",
            d.groupBy { "${it.assetLabel} ${otc(it)}" },
            "4+ trade-er combo 2ta lagbe")
    }

    // 2) Pair + session combo (Dubai time)
    fun pairSessionNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "🌍 Pair+session bujhte kompokkhe 24 trade lagbe"
        return rankLine("🌍", "Pair+session net (Dubai time)",
            d.groupBy {
                "${it.assetLabel} ${session(cal(it.timestampMs).get(Calendar.HOUR_OF_DAY))}"
            }, "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — sample chhoto, sabdhane bujho"
    }

    // 3) Pair + weekday combo (Dubai)
    fun pairWeekdayNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 24) return "📅 Pair+weekday bujhte kompokkhe 24 trade lagbe"
        return rankLine("📅", "Pair+weekday net (Dubai)",
            d.groupBy {
                "${it.assetLabel} ${days[cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)]}"
            }, "3+ trade-er combo 2ta lagbe", minEach = 3) +
            " — sample chhoto, sabdhane bujho"
    }

    // 4) Expiry + weekday combo (Dubai)
    fun expiryWeekdayNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "⏳ Expiry+weekday bujhte kompokkhe 20 trade lagbe"
        return rankLine("⏳", "Expiry+weekday net (Dubai)",
            d.groupBy {
                "${it.expiryLabel} ${days[cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)]}"
            }, "4+ trade-er combo 2ta lagbe")
    }

    // 5) Sure band + OTC/Live combo
    fun sureOtcNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🎯 Sure+OTC bujhte kompokkhe 20 trade lagbe"
        fun band(c: Int) = when {
            c >= 62 -> "Sure 62%+"; c >= 57 -> "Sure 57-61%"
            else -> "Sure 57%-er niche"
        }
        return rankLine("🎯", "Sure+OTC net",
            d.groupBy { "${band(it.confidencePct)} ${otc(it)}" },
            "4+ trade-er combo 2ta lagbe") + " — Sure% estimate, guarantee na"
    }

    // 6) Stake band + OTC/Live combo (median diye vag)
    fun stakeOtcNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake.isFinite() && it.stake > 0 }
        if (d.size < 20) return "💵 Stake+OTC bujhte kompokkhe 20 trade lagbe"
        val stakes = d.map { it.stake }.sorted()
        val median = stakes[stakes.size / 2]
        return rankLine("💵",
            "Stake+OTC net (median ${"%.2f".format(median)})",
            d.groupBy {
                "${if (it.stake > median) "boro stake" else "chhoto stake"} ${otc(it)}"
            }, "4+ trade-er combo 2ta lagbe")
    }

    // 7) Payout band + OTC/Live combo
    fun payoutOtcNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 20) return "💰 Payout+OTC bujhte kompokkhe 20 trade lagbe"
        fun band(p: Double) = when {
            p >= 85 -> "payout 85%+"; p >= 75 -> "payout 75-84%"
            else -> "payout 75%-er niche"
        }
        return rankLine("💰", "Payout+OTC net",
            d.groupBy { "${band(it.payoutPct)} ${otc(it)}" },
            "4+ trade-er combo 2ta lagbe")
    }

    // 8) Price band + OTC/Live combo
    fun priceOtcNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.price.isFinite() && it.price > 0 }
        if (d.size < 20) return "🏷️ Price+OTC bujhte kompokkhe 20 trade lagbe"
        fun band(p: Double) = when {
            p >= 1000 -> "price 1000+"; p >= 10 -> "price 10-999"
            p >= 1 -> "price 1-9.99"; else -> "price 1-er niche"
        }
        return rankLine("🏷️", "Price+OTC net",
            d.groupBy { "${band(it.price)} ${otc(it)}" },
            "4+ trade-er combo 2ta lagbe")
    }

    // 9) Weekend/weekday + direction combo (Dubai Shoni-Robi weekend)
    fun weekendDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "🏖️ Weekend+direction bujhte kompokkhe 20 trade lagbe"
        return rankLine("🏖️", "Weekend+direction net (Dubai)",
            d.groupBy {
                val dow = cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)
                "${if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY)
                    "weekend" else "weekday"} ${dir(it)}"
            }, "4+ trade-er combo 2ta lagbe") +
            " — weekend-e OTC price alada hote pare"
    }

    // 10) Direction share trend: prothom ordhek vs sesh ordhek CALL vag
    fun directionShareTrend(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "🧭 Direction share bujhte kompokkhe 20 trade lagbe"
        val half = d.size / 2
        val first = d.subList(0, half)
        val second = d.subList(half, d.size)
        fun callShare(l: List<JournalEntry>) =
            l.count { dir(it) == "CALL" } * 100 / l.size
        return "🧭 Direction share: prothom ordhek CALL ${callShare(first)}% " +
            "net ${signed(first.sumOf { netOf(it) })} · sesh ordhek CALL " +
            "${callShare(second)}% net ${signed(second.sumOf { netOf(it) })}" +
            " — ek dike beshi jhuke gele sabdhan"
    }

    // 11) After 3 losses: por por 3 loss-er porer trade
    fun afterThreeLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🛑 After-3-losses bujhte kompokkhe 20 trade lagbe"
        val after = mutableListOf<JournalEntry>()
        var run = 0
        for (e in d) {
            if (run >= 3) after.add(e)
            run = if (e.result == "LOSS") run + 1 else 0
        }
        if (after.size < 3)
            return "🛑 After-3-losses: 3 loss-er porer trade ${after.size}ta — 3ta lagbe"
        return "🛑 After-3-losses: ${part("porer trade", after)}" +
            " — loss-er por boro stake na, biroti valo"
    }

    // 12) After direction run: ek dike 3+ trade-er por continue vs flip
    fun afterDirectionRun(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "🔁 Direction-run bujhte kompokkhe 20 trade lagbe"
        val cont = mutableListOf<JournalEntry>()
        val flip = mutableListOf<JournalEntry>()
        var runDir = ""
        var runLen = 0
        for (e in d) {
            if (runLen >= 3) {
                if (dir(e) == runDir) cont.add(e) else flip.add(e)
            }
            if (dir(e) == runDir) runLen++ else { runDir = dir(e); runLen = 1 }
        }
        if (cont.size < 3 && flip.size < 3)
            return "🔁 Direction-run: ek dike 3+ run-er porer trade " +
                "${cont.size + flip.size}ta — aro lagbe"
        val sb = StringBuilder("🔁 Direction-run (3+ ek dik-er por):")
        if (cont.size >= 3) sb.append(" ${part("continue", cont)}")
        if (flip.size >= 3) sb.append(" · ${part("flip", flip)}")
        return sb.toString()
    }

    // 13) Current pair+OTC vs journal: ekhonkar pair OTC/Live record
    fun currentPairOtcJournal(entries: List<JournalEntry>,
                              currentPairLabel: String,
                              currentIsOtc: Boolean): String {
        val d = decided(entries)
        if (d.size < 15)
            return "🎯 Pair+OTC vs journal bujhte kompokkhe 15 trade lagbe"
        val label = if (currentIsOtc) "OTC" else "Live"
        val same = d.filter { it.assetLabel == currentPairLabel && it.isOtc == currentIsOtc }
        val other = d.filter { it.assetLabel == currentPairLabel && it.isOtc != currentIsOtc }
        if (same.size < 3)
            return "🎯 Pair+OTC vs journal: ekhon $currentPairLabel $label · " +
                "journal-e ei combo ${same.size}ta — 3ta lagbe"
        return "🎯 Pair+OTC vs journal: ekhon $currentPairLabel $label · " +
            "journal-e ${part("combo", same)}" +
            if (other.size >= 3) " · ulta mode-e ${winPct(other)}% win " +
                "(${other.size})" else ""
    }
}
