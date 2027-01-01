package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v5.0 brain strong update — purano delete na, duplicate na.
 * Brain Tools 13: direction+OTC net, high-Sure direction accuracy,
 * payout+expiry rank, hour+direction rank, new-pair first trade,
 * return-to-pair gap, expiry run position, direction run length,
 * expectancy by direction, Sure% trend halves, payout trend halves,
 * block-first trade, current direction vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal-er hisab future guarantee na.
 */
object V50 {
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
    private fun part(label: String, list: List<JournalEntry>) =
        "$label ${winPct(list)}% win net ${signed(list.sumOf { netOf(it) })} (${list.size})"

    // 1) Direction+OTC net: CALL/PUT × OTC/Live kon combo net-e kemon
    fun directionOtcNet(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "🧭 Direction+OTC net bujhte kompokkhe 20 trade lagbe"
        val groups = d.groupBy { "${dir(it)} ${if (it.isOtc) "OTC" else "Live"}" }
            .filter { it.value.size >= 4 }
        if (groups.size < 2) return "🧭 Direction+OTC net: 4+ trade-er combo 2ta lagbe"
        val nets = groups.mapValues { (_, l) -> l.sumOf { netOf(it) } }
        val best = nets.maxByOrNull { it.value }!!
        val worst = nets.minByOrNull { it.value }!!
        return "🧭 Direction+OTC net: best ${best.key} ${signed(best.value)} " +
            "(${groups[best.key]!!.size}) · worst ${worst.key} " +
            "${signed(worst.value)} (${groups[worst.key]!!.size})"
    }

    // 2) High-Sure direction: Sure% 60+ CALL vs PUT accuracy
    fun highSureDirection(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.confidencePct >= 60 }
        if (d.size < 12) return "🎯 High-Sure direction bujhte Sure% 60+ trade 12ta lagbe"
        val call = d.filter { dir(it) == "CALL" }
        val put = d.filter { dir(it) == "PUT" }
        if (call.size < 4 || put.size < 4)
            return "🎯 High-Sure direction: Sure% 60+ CALL ${call.size}ta · " +
                "PUT ${put.size}ta — dutai 4ta lagbe"
        return "🎯 High-Sure direction (Sure% 60+): " +
            "${part("CALL", call)} · ${part("PUT", put)} — " +
            "Sure% estimate, guarantee na"
    }

    // 3) Payout+expiry rank: kon payout band + expiry combo best/worst
    fun payoutExpiryRank(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.payoutPct.isFinite() && it.payoutPct > 0 }
        if (d.size < 20) return "💰 Payout+expiry rank bujhte kompokkhe 20 trade lagbe"
        fun band(p: Double) = when {
            p >= 85 -> "85%+"; p >= 75 -> "75-84%"; else -> "75%-er niche"
        }
        val groups = d.groupBy { "${band(it.payoutPct)} ${it.expiryLabel}" }
            .filter { it.value.size >= 4 }
        if (groups.size < 2) return "💰 Payout+expiry rank: 4+ trade-er combo 2ta lagbe"
        val nets = groups.mapValues { (_, l) -> l.sumOf { netOf(it) } }
        val best = nets.maxByOrNull { it.value }!!
        val worst = nets.minByOrNull { it.value }!!
        return "💰 Payout+expiry rank: best ${best.key} ${signed(best.value)} " +
            "(${groups[best.key]!!.size}) · worst ${worst.key} " +
            "${signed(worst.value)} (${groups[worst.key]!!.size})"
    }

    // 4) Hour+direction rank: Dubai ghonta + dik combo best/worst
    fun hourDirectionRank(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "🕐 Hour+direction rank bujhte kompokkhe 20 trade lagbe"
        val groups = d.groupBy {
            "${cal(it.timestampMs).get(Calendar.HOUR_OF_DAY)}:00 ${dir(it)}"
        }.filter { it.value.size >= 4 }
        if (groups.size < 2) return "🕐 Hour+direction rank: 4+ trade-er combo 2ta lagbe"
        val nets = groups.mapValues { (_, l) -> l.sumOf { netOf(it) } }
        val best = nets.maxByOrNull { it.value }!!
        val worst = nets.minByOrNull { it.value }!!
        return "🕐 Hour+direction rank (Dubai): best ${best.key} " +
            "${signed(best.value)} (${groups[best.key]!!.size}) · worst " +
            "${worst.key} ${signed(worst.value)} (${groups[worst.key]!!.size}) — " +
            "sample chhoto hole vul bujhba"
    }

    // 5) New-pair first trade: notun pair-e prothom trade vs chena pair
    fun newPairFirstTrade(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🆕 New-pair first trade bujhte kompokkhe 20 trade lagbe"
        val seen = mutableSetOf<String>()
        val first = mutableListOf<JournalEntry>()
        val repeat = mutableListOf<JournalEntry>()
        for (e in d) {
            if (seen.add(e.assetLabel)) first.add(e) else repeat.add(e)
        }
        if (first.size < 4 || repeat.size < 4)
            return "🆕 New-pair first trade: notun pair-er prothom trade " +
                "${first.size}ta — 4ta lagbe"
        return "🆕 New-pair first trade: notun pair-e prothom trade-e " +
            "${winPct(first)}% win net ${signed(first.sumOf { netOf(it) })} " +
            "(${first.size}) · chena pair-e ${winPct(repeat)}% win " +
            "net ${signed(repeat.sumOf { netOf(it) })}"
    }

    // 6) Return-to-pair gap: 3+ din por pair-e fire ashle result
    fun returnToPairGap(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "↩️ Return-to-pair bujhte kompokkhe 20 trade lagbe"
        val lastSeen = mutableMapOf<String, Long>()
        val returned = mutableListOf<JournalEntry>()
        val regular = mutableListOf<JournalEntry>()
        for (e in d) {
            val prev = lastSeen[e.assetLabel]
            if (prev != null) {
                val gapDays = (e.timestampMs - prev) / 86400000.0
                if (gapDays >= 3.0) returned.add(e) else regular.add(e)
            }
            lastSeen[e.assetLabel] = e.timestampMs
        }
        if (returned.size < 4 || regular.size < 4)
            return "↩️ Return-to-pair: 3+ din por fire asha trade " +
                "${returned.size}ta — 4ta lagbe"
        return "↩️ Return-to-pair: 3+ din por pair-e fire " +
            "${winPct(returned)}% win net ${signed(returned.sumOf { netOf(it) })} " +
            "(${returned.size}) · niyomito pair-e ${winPct(regular)}% win " +
            "net ${signed(regular.sumOf { netOf(it) })}"
    }

    // 7) Expiry run position: ek expiry por por 3rd+ trade
    fun expiryRunPosition(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "⏳ Expiry run bujhte kompokkhe 20 trade lagbe"
        val deep = mutableListOf<JournalEntry>()
        val early = mutableListOf<JournalEntry>()
        var run = 0; var lastExpiry = ""
        for (e in d) {
            run = if (e.expiryLabel == lastExpiry) run + 1 else 1
            lastExpiry = e.expiryLabel
            if (run >= 3) deep.add(e) else early.add(e)
        }
        if (deep.size < 4 || early.size < 4)
            return "⏳ Expiry run: ek expiry por por 3rd+ trade ${deep.size}ta — 4ta lagbe"
        return "⏳ Expiry run: ek expiry por por 3rd+ trade-e " +
            "${winPct(deep)}% win net ${signed(deep.sumOf { netOf(it) })} " +
            "(${deep.size}) · prothom 2tay ${winPct(early)}% win " +
            "net ${signed(early.sumOf { netOf(it) })}"
    }

    // 8) Direction run length: ek dik por por 3rd+ trade
    fun directionRunLength(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "➡️ Direction run bujhte kompokkhe 20 trade lagbe"
        val deep = mutableListOf<JournalEntry>()
        val early = mutableListOf<JournalEntry>()
        var run = 0; var lastDir = ""
        for (e in d) {
            run = if (dir(e) == lastDir) run + 1 else 1
            lastDir = dir(e)
            if (run >= 3) deep.add(e) else early.add(e)
        }
        if (deep.size < 4 || early.size < 4)
            return "➡️ Direction run: ek dik por por 3rd+ trade ${deep.size}ta — 4ta lagbe"
        return "➡️ Direction run: ek dik por por 3rd+ trade-e " +
            "${winPct(deep)}% win net ${signed(deep.sumOf { netOf(it) })} " +
            "(${deep.size}) · prothom 2tay ${winPct(early)}% win " +
            "net ${signed(early.sumOf { netOf(it) })}"
    }

    // 9) Expectancy by direction: proti trade-e gar net CALL vs PUT
    fun expectancyByDirection(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { dir(it).isNotEmpty() }
        if (d.size < 20) return "📐 Expectancy by direction bujhte kompokkhe 20 trade lagbe"
        val call = d.filter { dir(it) == "CALL" }
        val put = d.filter { dir(it) == "PUT" }
        if (call.size < 5 || put.size < 5)
            return "📐 Expectancy by direction: CALL ${call.size}ta · " +
                "PUT ${put.size}ta — dutai 5ta lagbe"
        fun ev(list: List<JournalEntry>) =
            list.sumOf { netOf(it) } / list.size
        return "📐 Expectancy by direction: CALL proti trade-e gar " +
            "${signed(ev(call))} (${call.size}) · PUT gar " +
            "${signed(ev(put))} (${put.size}) — past gar, future guarantee na"
    }

    // 10) Sure% trend halves: prothom ordhek vs sesh ordhek Sure% + win%
    fun sureTrendHalves(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "📊 Sure% trend bujhte kompokkhe 20 trade lagbe"
        val half = d.size / 2
        val first = d.take(half); val second = d.drop(half)
        fun avgSure(list: List<JournalEntry>) =
            list.map { it.confidencePct }.average()
        return "📊 Sure% trend: prothom ordheke gar Sure% " +
            "${"%.0f".format(avgSure(first))}% · ${winPct(first)}% win · " +
            "sesh ordheke gar Sure% ${"%.0f".format(avgSure(second))}% · " +
            "${winPct(second)}% win — Sure% barlei win barbe emon guarantee na"
    }

    // 11) Payout trend halves: prothom ordhek vs sesh ordhek payout + win%
    fun payoutTrendHalves(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.payoutPct.isFinite() && it.payoutPct > 0 }
        if (d.size < 20) return "💱 Payout trend bujhte kompokkhe 20 trade lagbe"
        val half = d.size / 2
        val first = d.take(half); val second = d.drop(half)
        fun avgPayout(list: List<JournalEntry>) =
            list.map { it.payoutPct }.average()
        return "💱 Payout trend: prothom ordheke gar payout " +
            "${"%.0f".format(avgPayout(first))}% · net " +
            "${signed(first.sumOf { netOf(it) })} · sesh ordheke gar payout " +
            "${"%.0f".format(avgPayout(second))}% · net " +
            "${signed(second.sumOf { netOf(it) })}"
    }

    // 12) Block-first trade: diner 8-ghonta block-er prothom trade vs pore
    fun blockFirstTrade(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🌅 Block-first trade bujhte kompokkhe 20 trade lagbe"
        val seenBlocks = mutableSetOf<String>()
        val first = mutableListOf<JournalEntry>()
        val rest = mutableListOf<JournalEntry>()
        for (e in d) {
            val c = cal(e.timestampMs)
            val block = "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}-" +
                "${c.get(Calendar.HOUR_OF_DAY) / 8}"
            if (seenBlocks.add(block)) first.add(e) else rest.add(e)
        }
        if (first.size < 4 || rest.size < 4)
            return "🌅 Block-first trade: block-er prothom trade ${first.size}ta — 4ta lagbe"
        return "🌅 Block-first trade (Dubai 8-ghonta block): prothom trade-e " +
            "${winPct(first)}% win net ${signed(first.sumOf { netOf(it) })} " +
            "(${first.size}) · porer gulay ${winPct(rest)}% win " +
            "net ${signed(rest.sumOf { netOf(it) })}"
    }

    // 13) Current direction vs journal: ekhonkar dik-e journal record
    fun currentDirectionJournal(entries: List<JournalEntry>,
                                currentSignalLabel: String): String {
        val d = decided(entries)
        if (d.size < 15)
            return "🧭 Direction vs journal bujhte kompokkhe 15 trade lagbe"
        val cur = when {
            currentSignalLabel.contains("CALL", true) ||
                currentSignalLabel.contains("BUY", true) -> "CALL"
            currentSignalLabel.contains("PUT", true) ||
                currentSignalLabel.contains("SELL", true) -> "PUT"
            else -> ""
        }
        if (cur.isEmpty())
            return "🧭 Direction vs journal: ekhon CENTER/WAIT — dik ashle record dekhabe"
        val same = d.filter { dir(it) == cur }
        val other = d.filter { dir(it).isNotEmpty() && dir(it) != cur }
        if (same.size < 4)
            return "🧭 Direction vs journal: ekhon $cur · journal-e $cur " +
                "trade ${same.size}ta — 4ta lagbe"
        return "🧭 Direction vs journal: ekhon $cur · journal-e $cur-e " +
            "${winPct(same)}% win net ${signed(same.sumOf { netOf(it) })} " +
            "(${same.size})" +
            if (other.size >= 4) " · ulta dike ${winPct(other)}% win " +
                "net ${signed(other.sumOf { netOf(it) })}" else ""
    }
}
