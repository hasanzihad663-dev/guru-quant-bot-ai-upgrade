package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v5.1 brain strong update — purano delete na, duplicate na.
 * Brain Tools 14: pair+direction net, expiry+direction net,
 * OTC+expiry net, Sure band+expiry rank, stake band+direction,
 * price band accuracy, exact Sure% rank, weekday+OTC net,
 * session+direction net, pair-switch direction, density trend
 * halves, after-pair-loss return, current pair+direction journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V51 {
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
    private fun rankLine(icon: String, title: String,
                         groups: Map<String, List<JournalEntry>>,
                         needMsg: String): String {
        val g = groups.filter { it.value.size >= 4 }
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

    // 1) Pair+direction net: kon pair-e kon dik net-e kemon
    fun pairDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "🧭 Pair+direction net bujhte kompokkhe 20 trade lagbe"
        return rankLine("🧭", "Pair+direction net",
            d.groupBy { "${it.assetLabel} ${dir(it)}" },
            "4+ trade-er combo 2ta lagbe")
    }

    // 2) Expiry+direction net: expiry + dik combo
    fun expiryDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "⏳ Expiry+direction net bujhte kompokkhe 20 trade lagbe"
        return rankLine("⏳", "Expiry+direction net",
            d.groupBy { "${it.expiryLabel} ${dir(it)}" },
            "4+ trade-er combo 2ta lagbe")
    }

    // 3) OTC+expiry net: OTC/Live + expiry combo
    fun otcExpiryNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🌐 OTC+expiry net bujhte kompokkhe 20 trade lagbe"
        return rankLine("🌐", "OTC+expiry net",
            d.groupBy { "${if (it.isOtc) "OTC" else "Live"} ${it.expiryLabel}" },
            "4+ trade-er combo 2ta lagbe")
    }

    // 4) Sure band+expiry rank: Sure% band + expiry combo
    fun sureExpiryRank(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🎯 Sure+expiry rank bujhte kompokkhe 20 trade lagbe"
        fun band(c: Int) = when {
            c >= 62 -> "Sure 62%+"; c >= 57 -> "Sure 57-61%"
            else -> "Sure 57%-er niche"
        }
        return rankLine("🎯", "Sure+expiry rank",
            d.groupBy { "${band(it.confidencePct)} ${it.expiryLabel}" },
            "4+ trade-er combo 2ta lagbe") + " — Sure% estimate, guarantee na"
    }

    // 5) Stake band+direction: stake size + dik combo
    fun stakeDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter {
            dir(it).isNotEmpty() && it.stake.isFinite() && it.stake > 0
        }
        if (d.size < 20) return "💵 Stake+direction bujhte kompokkhe 20 trade lagbe"
        val stakes = d.map { it.stake }.sorted()
        val median = stakes[stakes.size / 2]
        return rankLine("💵", "Stake+direction net (median ${"%.2f".format(median)})",
            d.groupBy {
                "${if (it.stake > median) "boro stake" else "chhoto stake"} ${dir(it)}"
            }, "4+ trade-er combo 2ta lagbe")
    }

    // 6) Price band accuracy: asset price-er size onujayi result
    fun priceBandAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.price.isFinite() && it.price > 0 }
        if (d.size < 20) return "🏷️ Price band bujhte kompokkhe 20 trade lagbe"
        fun band(p: Double) = when {
            p >= 1000 -> "price 1000+"; p >= 10 -> "price 10-999"
            p >= 1 -> "price 1-9.99"; else -> "price 1-er niche"
        }
        return rankLine("🏷️", "Price band net",
            d.groupBy { band(it.price) }, "4+ trade-er band 2ta lagbe")
    }

    // 7) Exact Sure% rank: thik kon Sure% value-te result kemon
    fun exactSureRank(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🔢 Exact Sure% rank bujhte kompokkhe 20 trade lagbe"
        return rankLine("🔢", "Exact Sure% rank",
            d.groupBy { "Sure ${it.confidencePct}%" },
            "4+ trade-er Sure% value 2ta lagbe") +
            " — sample chhoto hole vul bujhba"
    }

    // 8) Weekday+OTC net: Dubai bar + OTC/Live combo
    fun weekdayOtcNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "📅 Weekday+OTC net bujhte kompokkhe 20 trade lagbe"
        val days = listOf("", "Robi", "Som", "Mongol", "Budh", "Brihospoti",
            "Shukro", "Shoni")
        return rankLine("📅", "Weekday+OTC net (Dubai)",
            d.groupBy {
                "${days[cal(it.timestampMs).get(Calendar.DAY_OF_WEEK)]} " +
                    if (it.isOtc) "OTC" else "Live"
            }, "4+ trade-er combo 2ta lagbe")
    }

    // 9) Session+direction net: Dubai ghonta diye session + dik
    fun sessionDirectionNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "🌍 Session+direction bujhte kompokkhe 20 trade lagbe"
        fun session(h: Int) = when (h) {
            in 4..11 -> "Asia sokal"
            in 12..16 -> "London dupur"
            in 17..23 -> "NY sondhya"
            else -> "govir rat"
        }
        return rankLine("🌍", "Session+direction net (Dubai time)",
            d.groupBy {
                "${session(cal(it.timestampMs).get(Calendar.HOUR_OF_DAY))} ${dir(it)}"
            }, "4+ trade-er combo 2ta lagbe")
    }

    // 10) Pair-switch direction: pair bodle dik same thakle vs flip hole
    fun pairSwitchDirection(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "🔀 Pair-switch direction bujhte kompokkhe 20 trade lagbe"
        val same = mutableListOf<JournalEntry>()
        val flip = mutableListOf<JournalEntry>()
        for (i in 1 until d.size) {
            if (d[i].assetLabel != d[i - 1].assetLabel) {
                if (dir(d[i]) == dir(d[i - 1])) same.add(d[i]) else flip.add(d[i])
            }
        }
        if (same.size < 4 || flip.size < 4)
            return "🔀 Pair-switch direction: pair bodlanor por same-dik " +
                "${same.size}ta · flip-dik ${flip.size}ta — dutai 4ta lagbe"
        return "🔀 Pair-switch direction: pair bodle same dike " +
            "${part("same", same)} · flip dike ${part("flip", flip)}"
    }

    // 11) Density trend halves: prothom vs sesh ordheke dine gar trade
    fun densityTrendHalves(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "📈 Density trend bujhte kompokkhe 20 trade lagbe"
        val half = d.size / 2
        val first = d.take(half); val second = d.drop(half)
        fun perDay(list: List<JournalEntry>): Double {
            val days = list.map {
                val c = cal(it.timestampMs)
                "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}"
            }.toSet().size.coerceAtLeast(1)
            return list.size.toDouble() / days
        }
        return "📈 Density trend: prothom ordheke dine gar " +
            "${"%.1f".format(perDay(first))} trade · ${winPct(first)}% win · " +
            "sesh ordheke dine gar ${"%.1f".format(perDay(second))} trade · " +
            "${winPct(second)}% win — beshi trade manei beshi win na"
    }

    // 12) After-pair-loss return: pair-e loss-er por abar sei pair-e trade
    fun afterPairLossReturn(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "↩️ After-pair-loss bujhte kompokkhe 20 trade lagbe"
        val lastResult = mutableMapOf<String, String>()
        val afterLoss = mutableListOf<JournalEntry>()
        val afterWin = mutableListOf<JournalEntry>()
        for (e in d) {
            when (lastResult[e.assetLabel]) {
                "LOSS" -> afterLoss.add(e)
                "WIN" -> afterWin.add(e)
            }
            lastResult[e.assetLabel] = e.result
        }
        if (afterLoss.size < 4 || afterWin.size < 4)
            return "↩️ After-pair-loss: pair-e loss-er por fire trade " +
                "${afterLoss.size}ta — 4ta lagbe"
        return "↩️ After-pair-loss: sei pair-e loss-er por fire " +
            "${part("loss-por", afterLoss)} · win-er por fire " +
            part("win-por", afterWin)
    }

    // 13) Current pair+direction vs journal: ekhonkar pair+dik record
    fun currentPairDirectionJournal(entries: List<JournalEntry>,
                                    currentPairLabel: String,
                                    currentSignalLabel: String): String {
        val d = decided(entries)
        if (d.size < 15)
            return "🧭 Pair+direction vs journal bujhte kompokkhe 15 trade lagbe"
        val cur = when {
            currentSignalLabel.contains("CALL", true) ||
                currentSignalLabel.contains("BUY", true) -> "CALL"
            currentSignalLabel.contains("PUT", true) ||
                currentSignalLabel.contains("SELL", true) -> "PUT"
            else -> ""
        }
        if (cur.isEmpty())
            return "🧭 Pair+direction vs journal: ekhon CENTER/WAIT — " +
                "dik ashle $currentPairLabel record dekhabe"
        val same = d.filter { it.assetLabel == currentPairLabel && dir(it) == cur }
        val pairAll = d.filter { it.assetLabel == currentPairLabel }
        if (same.size < 4)
            return "🧭 Pair+direction vs journal: ekhon $currentPairLabel $cur · " +
                "journal-e ei combo ${same.size}ta — 4ta lagbe"
        return "🧭 Pair+direction vs journal: ekhon $currentPairLabel $cur · " +
            "journal-e ${part("combo", same)}" +
            if (pairAll.size >= 4) " · pair-e mot ${winPct(pairAll)}% win " +
                "(${pairAll.size})" else ""
    }
}
