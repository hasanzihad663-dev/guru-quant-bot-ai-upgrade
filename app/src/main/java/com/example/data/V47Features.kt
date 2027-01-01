package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v4.7 brain strong update — purano delete na, duplicate na.
 * Brain Tools 10: day-of-month band, trade ordinal band, max run-up,
 * profit/loss concentration, skip-last replay, after-two-wins,
 * best/worst week, busy-day next day, median gap before win/loss,
 * expiry net rank, OTC vs Live net.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Replay mane past journal-e niyom lagale ki
 * hoto — future-e hobei emon guarantee na.
 */
object V47 {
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
    private fun dayKey(ts: Long): Int {
        val c = cal(ts)
        return c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
    }
    private fun median(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val s = values.sorted()
        return if (s.size % 2 == 1) s[s.size / 2]
        else (s[s.size / 2 - 1] + s[s.size / 2]) / 2.0
    }
    private fun byDay(d: List<JournalEntry>) =
        d.groupBy { dayKey(it.timestampMs) }.values.toList()

    // 1) Day-of-month band: masher prothom/majh/sesh ongsho win%
    fun dayOfMonthBand(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "🗓 Day-of-month band bujhte kompokkhe 15 trade lagbe"
        fun band(lo: Int, hi: Int) = d.filter {
            cal(it.timestampMs).get(Calendar.DAY_OF_MONTH) in lo..hi
        }
        fun part(name: String, l: List<JournalEntry>) =
            "$name ${if (l.isEmpty()) "—" else "${winPct(l)}% (${l.size})"}"
        return "🗓 Day-of-month band: " + part("1-10 tarikh", band(1, 10)) +
            " · " + part("11-20", band(11, 20)) +
            " · " + part("21-sesh", band(21, 31)) +
            " — tarikh win ane na, sample chhoto hole vul bujhba"
    }

    // 2) Trade ordinal band: dine 1st / 2-3rd / 4th+ trade win%
    fun tradeOrdinalBand(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "🔢 Trade ordinal bujhte kompokkhe 15 trade lagbe"
        val first = mutableListOf<JournalEntry>()
        val mid = mutableListOf<JournalEntry>()
        val late = mutableListOf<JournalEntry>()
        for (day in byDay(d)) day.forEachIndexed { i, e ->
            when (i) { 0 -> first.add(e); 1, 2 -> mid.add(e); else -> late.add(e) }
        }
        fun part(name: String, l: List<JournalEntry>) =
            "$name ${if (l.isEmpty()) "—" else "${winPct(l)}% (${l.size})"}"
        return "🔢 Trade ordinal: " + part("diner 1st", first) +
            " · " + part("2-3rd", mid) + " · " + part("4th+", late) +
            if (late.size >= 5 && winPct(late) + 10 < winPct(first))
                " — dine beshi trade-e win kome, theme jaoa shikho" else ""
    }

    // 3) Max run-up: equity trough theke peak-e sobcheye boro utha
    fun maxRunUp(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10) return "🚀 Max run-up bujhte kompokkhe 10 trade lagbe"
        var cum = 0.0; var trough = 0.0; var best = 0.0
        for (e in d) {
            cum += netOf(e)
            if (cum < trough) trough = cum
            if (cum - trough > best) best = cum - trough
        }
        return "🚀 Max run-up: niche theke sobcheye boro utha ${signed(best)} · " +
            "ekhonkar mot net ${signed(cum)}"
    }

    // 4) Profit concentration: top 3 win mot profit-er koto ongsho
    fun profitConcentration(entries: List<JournalEntry>): String {
        val d = decided(entries)
        val wins = d.filter { it.result == "WIN" }.map { netOf(it) }
            .filter { it > 0 && it.isFinite() }.sortedDescending()
        if (wins.size < 8) return "🎯 Profit concentration bujhte kompokkhe 8 win lagbe"
        val total = wins.sum()
        if (total <= 0) return "🎯 Profit concentration hisab hobe na"
        val top3 = wins.take(3).sum()
        return "🎯 Profit concentration: top 3 win mot profit-er " +
            "${(top3 * 100 / total).toInt()}% (${signed(top3)} / ${signed(total)})" +
            if (top3 * 100 / total >= 50)
                " — koyekta boro win-ei profit, niyomito na" else ""
    }

    // 5) Loss concentration: top 3 loss mot loss-er koto ongsho
    fun lossConcentration(entries: List<JournalEntry>): String {
        val d = decided(entries)
        val losses = d.filter { it.result == "LOSS" }.map { -netOf(it) }
            .filter { it > 0 && it.isFinite() }.sortedDescending()
        if (losses.size < 8) return "🕳 Loss concentration bujhte kompokkhe 8 loss lagbe"
        val total = losses.sum()
        if (total <= 0) return "🕳 Loss concentration hisab hobe na"
        val top3 = losses.take(3).sum()
        return "🕳 Loss concentration: top 3 loss mot loss-er " +
            "${(top3 * 100 / total).toInt()}% (${signed(-top3)} / ${signed(-total)})" +
            if (top3 * 100 / total >= 50)
                " — boro stake-er loss-i khoti kore, stake chhoto rakho" else ""
    }

    // 6) Skip-last replay: diner sesh trade bad dile net kemon
    fun skipLastReplay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "⏮ Skip-last replay bujhte kompokkhe 12 trade lagbe"
        val days = byDay(d).filter { it.size >= 2 }
        if (days.size < 3) return "⏮ Skip-last replay: 2+ trade-er din 3ta lagbe"
        val lastNet = days.sumOf { netOf(it.last()) }
        val actual = d.sumOf { netOf(it) }
        return "⏮ Skip-last replay: diner sesh trade bad dile net " +
            "${signed(actual - lastNet)} hoto (asol ${signed(actual)}, " +
            "sesh trade gula ${signed(lastNet)}) — past hisab, future guarantee na"
    }

    // 7) After two wins: porpor 2 win-er porer trade kemon hoy
    fun afterTwoWins(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "🏆 After-two-wins bujhte kompokkhe 15 trade lagbe"
        val after = (2 until d.size).filter {
            d[it - 1].result == "WIN" && d[it - 2].result == "WIN"
        }.map { d[it] }
        if (after.size < 4)
            return "🏆 After-two-wins: porpor 2 win-er porer trade ${after.size}ta — 4ta lagbe"
        return "🏆 After-two-wins: 2 win-er porer trade-e ${winPct(after)}% win, " +
            "net ${signed(after.sumOf { netOf(it) })} (${after.size} trade)" +
            if (winPct(after) < 45) " — win streak-e overconfidence sabdhan" else ""
    }

    // 8) Best/worst week: soptaho (Dubai) onujayi net
    fun bestWorstWeek(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "📅 Best/worst week bujhte kompokkhe 15 trade lagbe"
        val weeks = d.groupBy {
            val c = cal(it.timestampMs)
            c.get(Calendar.YEAR) * 100 + c.get(Calendar.WEEK_OF_YEAR)
        }
        if (weeks.size < 2) return "📅 Best/worst week: kompokkhe 2 soptaher trade lagbe"
        val nets = weeks.mapValues { (_, l) -> l.sumOf { netOf(it) } }
        val best = nets.maxByOrNull { it.value }!!
        val worst = nets.minByOrNull { it.value }!!
        return "📅 Best/worst week: best soptaho ${signed(best.value)} " +
            "(${weeks[best.key]!!.size} trade) · worst ${signed(worst.value)} " +
            "(${weeks[worst.key]!!.size} trade) · ${weeks.size} soptaho"
    }

    // 9) Busy-day next day: beshi trade-er diner porer din net
    fun busyDayNextDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "😮‍💨 Busy-day next day bujhte kompokkhe 20 trade lagbe"
        val days = d.groupBy { dayKey(it.timestampMs) }
            .entries.sortedBy { it.key }
        if (days.size < 5) return "😮‍💨 Busy-day next day: kompokkhe 5 diner trade lagbe"
        val counts = days.map { it.value.size }.sorted()
        val medCount = counts[counts.size / 2]
        val afterBusy = mutableListOf<JournalEntry>()
        val afterCalm = mutableListOf<JournalEntry>()
        for (i in 1 until days.size) {
            if (days[i - 1].value.size > medCount) afterBusy.addAll(days[i].value)
            else afterCalm.addAll(days[i].value)
        }
        if (afterBusy.size < 4 || afterCalm.size < 4)
            return "😮‍💨 Busy-day next day: dutai dike 4ta kore trade lagbe"
        return "😮‍💨 Busy-day next day: beshi trade-er porer dine " +
            "${winPct(afterBusy)}% win net ${signed(afterBusy.sumOf { netOf(it) })} · " +
            "kom trade-er porer dine ${winPct(afterCalm)}% win " +
            "net ${signed(afterCalm.sumOf { netOf(it) })}"
    }

    // 10) Median gap before win/loss: biroti diye win ashe kina
    fun medianGapBeforeWinLoss(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "⏳ Gap before win/loss bujhte kompokkhe 15 trade lagbe"
        val winGaps = mutableListOf<Double>()
        val lossGaps = mutableListOf<Double>()
        for (i in 1 until d.size) {
            val gapMin = (d[i].timestampMs - d[i - 1].timestampMs) / 60000.0
            if (gapMin !in 0.0..1440.0) continue
            if (d[i].result == "WIN") winGaps.add(gapMin) else lossGaps.add(gapMin)
        }
        if (winGaps.size < 4 || lossGaps.size < 4)
            return "⏳ Gap before win/loss: win ar loss dutai 4ta kore biroti lagbe"
        return "⏳ Gap before win/loss: win-er age median biroti " +
            "${"%.0f".format(median(winGaps))} min · loss-er age " +
            "${"%.0f".format(median(lossGaps))} min" +
            if (median(winGaps) > median(lossGaps) * 1.5)
                " — biroti niye trade-e win beshi eseche" else ""
    }

    // 11) Expiry net rank: kon expiry-te net sobcheye valo/kharap
    fun expiryNetRank(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "⌛ Expiry net rank bujhte kompokkhe 15 trade lagbe"
        val groups = d.groupBy { it.expiryLabel }.filter { it.value.size >= 3 }
        if (groups.size < 2)
            return "⌛ Expiry net rank: 3+ trade-er expiry 2ta lagbe"
        val nets = groups.mapValues { (_, l) -> l.sumOf { netOf(it) } }
        val best = nets.maxByOrNull { it.value }!!
        val worst = nets.minByOrNull { it.value }!!
        return "⌛ Expiry net rank: best ${best.key} ${signed(best.value)} " +
            "(${groups[best.key]!!.size} trade) · worst ${worst.key} " +
            "${signed(worst.value)} (${groups[worst.key]!!.size} trade)"
    }

    // 12) OTC vs Live net: net ar stake share, shudhu win% na
    fun otcLiveNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🌙 OTC vs Live net bujhte kompokkhe 12 trade lagbe"
        val otc = d.filter { it.isOtc }
        val live = d.filter { !it.isOtc }
        if (otc.size < 3 || live.size < 3)
            return "🌙 OTC vs Live net: OTC ${otc.size}ta · Live ${live.size}ta — dutai 3ta lagbe"
        val totalStake = d.sumOf { it.stake }
        val otcShare = if (totalStake > 0)
            (otc.sumOf { it.stake } * 100 / totalStake).toInt() else 0
        return "🌙 OTC vs Live net: OTC ${signed(otc.sumOf { netOf(it) })} " +
            "(${otc.size} trade, stake-er $otcShare%) · Live " +
            "${signed(live.sumOf { netOf(it) })} (${live.size} trade) — " +
            "OTC price Quotex-er nijer, external data theke alada hote pare"
    }
}
