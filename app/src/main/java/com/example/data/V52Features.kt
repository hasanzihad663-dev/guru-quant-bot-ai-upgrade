package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v5.2 brain strong update — purano delete na, duplicate na.
 * Brain Tools 15: triple setup, hour+OTC, weekday+direction,
 * payout+direction, Sure+direction, session+OTC, expiry+OTC+direction,
 * stake+expiry, price+direction, after-direction-loss, gap+direction,
 * month-half direction, current triple vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V52 {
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
    private fun dirOf(label: String) = when {
        label.contains("CALL", true) || label.contains("BUY", true) -> "CALL"
        label.contains("PUT", true) || label.contains("SELL", true) -> "PUT"
        else -> ""
    }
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

    // 1) Triple setup: pair + expiry + direction eksathe
    fun tripleSetupNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 24) return "🎯 Triple setup bujhte kompokkhe 24 trade lagbe"
        return rankLine("🎯", "Triple setup net (pair+expiry+direction)",
            d.groupBy { "${it.assetLabel} ${it.expiryLabel} ${dir(it)}" },
            "3+ trade-er setup 2ta lagbe", minEach = 3) +
            " — sample chhoto, sabdhane bujho"
    }

    // 2) Hour block + OTC/Live combo
    fun hourOtcNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🕐 Hour+OTC net bujhte kompokkhe 20 trade lagbe"
        return rankLine("🕐", "Hour+OTC net (Dubai 3-ghonta block)",
            d.groupBy {
                val h = cal(it.timestampMs).get(Calendar.HOUR_OF_DAY)
                "${h / 3 * 3}-${h / 3 * 3 + 2}ta " + if (it.isOtc) "OTC" else "Live"
            }, "4+ trade-er combo 2ta lagbe")
    }

    // 3) Weekday + direction combo
    fun weekdayDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "📅 Weekday+direction bujhte kompokkhe 20 trade lagbe"
        val days = listOf("", "Robi", "Som", "Mongol", "Budh", "Brihospoti",
            "Shukro", "Shoni")
        return rankLine("📅", "Weekday+direction net (Dubai)",
            d.groupBy {
                "${days[cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)]} ${dir(it)}"
            }, "4+ trade-er combo 2ta lagbe")
    }

    // 4) Payout band + direction combo
    fun payoutDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            dir(it).isNotEmpty() && it.payoutPct.isFinite() && it.payoutPct > 0
        }
        if (d.size < 20) return "💰 Payout+direction bujhte kompokkhe 20 trade lagbe"
        fun band(p: Double) = when {
            p >= 85 -> "payout 85%+"; p >= 75 -> "payout 75-84%"
            else -> "payout 75%-er niche"
        }
        return rankLine("💰", "Payout+direction net",
            d.groupBy { "${band(it.payoutPct)} ${dir(it)}" },
            "4+ trade-er combo 2ta lagbe")
    }

    // 5) Sure band + direction combo
    fun sureDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "🎯 Sure+direction bujhte kompokkhe 20 trade lagbe"
        fun band(c: Int) = when {
            c >= 62 -> "Sure 62%+"; c >= 57 -> "Sure 57-61%"
            else -> "Sure 57%-er niche"
        }
        return rankLine("🎯", "Sure+direction net",
            d.groupBy { "${band(it.confidencePct)} ${dir(it)}" },
            "4+ trade-er combo 2ta lagbe") + " — Sure% estimate, guarantee na"
    }

    // 6) Session + OTC/Live combo
    fun sessionOtcNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🌍 Session+OTC bujhte kompokkhe 20 trade lagbe"
        return rankLine("🌍", "Session+OTC net (Dubai time)",
            d.groupBy {
                "${session(cal(it.timestampMs).get(Calendar.HOUR_OF_DAY))} " +
                    if (it.isOtc) "OTC" else "Live"
            }, "4+ trade-er combo 2ta lagbe")
    }

    // 7) Expiry + OTC + direction triple
    fun expiryOtcDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 24) return "⏳ Expiry+OTC+direction bujhte kompokkhe 24 trade lagbe"
        return rankLine("⏳", "Expiry+OTC+direction net",
            d.groupBy {
                "${it.expiryLabel} ${if (it.isOtc) "OTC" else "Live"} ${dir(it)}"
            }, "3+ trade-er combo 2ta lagbe", minEach = 3)
    }

    // 8) Stake band + expiry combo
    fun stakeExpiryNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake.isFinite() && it.stake > 0 }
        if (d.size < 20) return "💵 Stake+expiry bujhte kompokkhe 20 trade lagbe"
        val stakes = d.map { it.stake }.sorted()
        val median = stakes[stakes.size / 2]
        return rankLine("💵",
            "Stake+expiry net (median ${"%.2f".format(median)})",
            d.groupBy {
                "${if (it.stake > median) "boro stake" else "chhoto stake"} ${it.expiryLabel}"
            }, "4+ trade-er combo 2ta lagbe")
    }

    // 9) Price band + direction combo
    fun priceDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            dir(it).isNotEmpty() && it.price.isFinite() && it.price > 0
        }
        if (d.size < 20) return "🏷️ Price+direction bujhte kompokkhe 20 trade lagbe"
        fun band(p: Double) = when {
            p >= 1000 -> "price 1000+"; p >= 10 -> "price 10-999"
            p >= 1 -> "price 1-9.99"; else -> "price 1-er niche"
        }
        return rankLine("🏷️", "Price+direction net",
            d.groupBy { "${band(it.price)} ${dir(it)}" },
            "4+ trade-er combo 2ta lagbe")
    }

    // 10) After-direction-loss: ek dike loss-er por abar sei dike trade
    fun afterDirectionLossReturn(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "↩️ After-direction-loss bujhte kompokkhe 20 trade lagbe"
        val lastResult = mutableMapOf<String, String>()
        val afterLoss = mutableListOf<JournalEntry>()
        val afterWin = mutableListOf<JournalEntry>()
        for (e in d) {
            when (lastResult[dir(e)]) {
                "LOSS" -> afterLoss.add(e)
                "WIN" -> afterWin.add(e)
            }
            lastResult[dir(e)] = e.result
        }
        if (afterLoss.size < 4 || afterWin.size < 4)
            return "↩️ After-direction-loss: loss-er por sei dike fire " +
                "${afterLoss.size}ta — 4ta lagbe"
        return "↩️ After-direction-loss: sei dike loss-er por fire " +
            "${part("loss-por", afterLoss)} · win-er por fire " +
            part("win-por", afterWin)
    }

    // 11) Gap band + direction: ager trade theke gap + dik
    fun gapDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "⏱️ Gap+direction bujhte kompokkhe 20 trade lagbe"
        val groups = mutableMapOf<String, MutableList<JournalEntry>>()
        for (i in 1 until d.size) {
            val gapMin = (d[i].timestampMs - d[i - 1].timestampMs) / 60000.0
            val band = when {
                gapMin < 5 -> "gap 5min-er kom"
                gapMin < 30 -> "gap 5-29min"
                gapMin < 180 -> "gap 30min-3ghonta"
                else -> "gap 3ghonta+"
            }
            groups.getOrPut("$band ${dir(d[i])}") { mutableListOf() }.add(d[i])
        }
        return rankLine("⏱️", "Gap+direction net", groups,
            "4+ trade-er combo 2ta lagbe")
    }

    // 12) Month-half direction: masher prothom/sesh ordhek + dik (Dubai)
    fun monthHalfDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "🗓️ Month-half+direction bujhte kompokkhe 20 trade lagbe"
        return rankLine("🗓️", "Month-half+direction net (Dubai)",
            d.groupBy {
                val day = cal(it.timestampMs).get(Calendar.DAY_OF_MONTH)
                "${if (day <= 15) "masher 1-15" else "masher 16-sesh"} ${dir(it)}"
            }, "4+ trade-er combo 2ta lagbe")
    }

    // 13) Current triple vs journal: ekhonkar pair+expiry+direction record
    fun currentTripleJournal(entries: List<JournalEntry>,
                             currentPairLabel: String,
                             currentExpiryLabel: String,
                             currentSignalLabel: String): String {
        val d = decided(entries)
        if (d.size < 15)
            return "🎯 Triple vs journal bujhte kompokkhe 15 trade lagbe"
        val cur = dirOf(currentSignalLabel)
        if (cur.isEmpty())
            return "🎯 Triple vs journal: ekhon CENTER/WAIT — " +
                "dik ashle $currentPairLabel $currentExpiryLabel record dekhabe"
        val same = d.filter {
            it.assetLabel == currentPairLabel &&
                it.expiryLabel == currentExpiryLabel && dir(it) == cur
        }
        val pairDir = d.filter { it.assetLabel == currentPairLabel && dir(it) == cur }
        if (same.size < 3)
            return "🎯 Triple vs journal: ekhon $currentPairLabel " +
                "$currentExpiryLabel $cur · journal-e ei setup ${same.size}ta — 3ta lagbe"
        return "🎯 Triple vs journal: ekhon $currentPairLabel " +
            "$currentExpiryLabel $cur · journal-e ${part("setup", same)}" +
            if (pairDir.size >= 4) " · pair+direction-e ${winPct(pairDir)}% win " +
                "(${pairDir.size})" else ""
    }
}
