package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.pow

/**
 * v3.9 brain-theke strong update — purano delete na, duplicate na.
 * Shob hisab real journal/input theke; fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na.
 */
object V39 {
    private fun decided(entries: List<JournalEntry>) =
        entries.filter { it.result == "WIN" || it.result == "LOSS" }
            .sortedBy { it.timestampMs }

    private fun netOf(e: JournalEntry): Double = when (e.result) {
        "WIN" -> e.stake * e.payoutPct / 100.0
        "LOSS" -> -e.stake
        else -> 0.0
    }

    private fun winPct(list: List<JournalEntry>): Int =
        if (list.isEmpty()) 0
        else list.count { it.result == "WIN" } * 100 / list.size

    private fun acc(label: String, list: List<JournalEntry>): String =
        if (list.isEmpty()) "$label: data nai"
        else "$label: ${list.count { it.result == "WIN" }}/${list.size} " +
            "win (${winPct(list)}%)"

    // 1) Pair accuracy — best ar worst pair (kompokkhe 3 trade/pair)
    fun pairAccuracy(entries: List<JournalEntry>): String {
        val by = decided(entries).groupBy { it.assetLabel }
            .filter { it.value.size >= 3 }
        if (by.isEmpty())
            return "🏆 Pair accuracy bujhte ek pair-e kompokkhe 3 trade lagbe"
        val sorted = by.entries.sortedByDescending { winPct(it.value) }
        val best = sorted.first(); val worst = sorted.last()
        return "🏆 Best pair: ${acc(best.key, best.value)}" +
            if (sorted.size > 1) " · Worst: ${acc(worst.key, worst.value)}"
            else ""
    }

    // 2) Recent form — sesh 10 decided vs mot win%
    fun recentForm(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 5) return "📈 Recent form bujhte kompokkhe 5 decided trade lagbe"
        val last = d.takeLast(10)
        val recent = winPct(last); val overall = winPct(d)
        val trend = when {
            recent > overall + 5 -> "form uthche"
            recent < overall - 5 -> "form namche, sabdhane"
            else -> "form motamuti same"
        }
        return "📈 Recent form: sesh ${last.size} trade-e $recent% win · " +
            "mot $overall% — $trend"
    }

    // 3) Payout band accuracy — 80%+ payout vs kom payout
    fun payoutBandAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        return "💰 Payout accuracy (tomar journal): " +
            acc("80%+", d.filter { it.payoutPct >= 80 }) + " · " +
            acc("80%-er kom", d.filter { it.payoutPct < 80 })
    }

    // 4) Boro stake vs chhoto stake accuracy (tilt check)
    fun stakeSizeAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 6) return "🎯 Stake-size accuracy bujhte kompokkhe 6 trade lagbe"
        val stakes = d.map { it.stake }.sorted()
        val median = stakes[stakes.size / 2]
        val small = d.filter { it.stake <= median }
        val big = d.filter { it.stake > median }
        if (big.isEmpty())
            return "🎯 Shob stake ek-i size — boro/chhoto tulona hobe na"
        return "🎯 Stake accuracy: " + acc("Chhoto stake", small) +
            " · " + acc("Boro stake", big) +
            if (winPct(big) < winPct(small) - 10)
                " — boro stake-e win kom, stake chhoto rakho" else ""
    }

    // 5) Loss-er porer trade vs win-er porer trade (revenge check)
    fun afterResultAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 6) return "🔁 Porer-trade accuracy bujhte kompokkhe 6 trade lagbe"
        val afterLoss = d.zipWithNext().filter { it.first.result == "LOSS" }
            .map { it.second }
        val afterWin = d.zipWithNext().filter { it.first.result == "WIN" }
            .map { it.second }
        return "🔁 " + acc("Loss-er pore", afterLoss) + " · " +
            acc("Win-er pore", afterWin) +
            if (afterLoss.size >= 3 && winPct(afterLoss) < 40)
                " — loss-er por tarahura hocche, cool-down nao" else ""
    }

    // 6) Trade gap — gar biroti + khub druto trade count
    fun tradeGap(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 3) return "⏳ Trade biroti bujhte kompokkhe 3 trade lagbe"
        val gapsMin = d.zipWithNext()
            .map { (it.second.timestampMs - it.first.timestampMs) / 60000.0 }
            .filter { it >= 0 }
        if (gapsMin.isEmpty()) return "⏳ Trade biroti hisab hobe na"
        val avg = gapsMin.average()
        val fast = gapsMin.count { it < 2 }
        return "⏳ Gar biroti ${"%.1f".format(avg)} minute" +
            if (fast > 0) " · $fast bar 2 minute-er kom biroti — " +
                "tarahura trade komao" else " — biroti thik ache"
    }

    // 7) Consistency — koy din net positive (Dubai din)
    fun consistency(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.isEmpty()) return "📆 Consistency: journal-e decided trade nai"
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dubai"))
        val byDay = d.groupBy {
            cal.timeInMillis = it.timestampMs
            cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
        }
        val positive = byDay.values.count { day -> day.sumOf { netOf(it) } > 0 }
        return "📆 Consistency: ${byDay.size} diner moddhe $positive din " +
            "net positive (${positive * 100 / byDay.size}%)"
    }

    // 8) Best / worst din net (Dubai din)
    fun bestWorstDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.isEmpty()) return "🌟 Best/worst din: journal-e decided trade nai"
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dubai"))
        val byDay = d.groupBy {
            cal.timeInMillis = it.timestampMs
            "%04d-%02d-%02d".format(cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1, cal.get(Calendar.DAY_OF_MONTH))
        }.mapValues { it.value.sumOf { e -> netOf(e) } }
        val best = byDay.maxByOrNull { it.value }!!
        val worst = byDay.minByOrNull { it.value }!!
        fun signed(v: Double) = (if (v >= 0) "+" else "-") +
            "%.2f".format(abs(v))
        return "🌟 Best din ${best.key}: ${signed(best.value)} · " +
            "Worst din ${worst.key}: ${signed(worst.value)}"
    }

    // 9) Break-even gap — journal win% vs dorkari win% (gar payout)
    fun breakevenGap(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 5) return "⚖ Break-even gap bujhte kompokkhe 5 trade lagbe"
        val avgPayout = d.map { it.payoutPct }.average()
        if (!avgPayout.isFinite() || avgPayout <= 0)
            return "⚖ Break-even gap hisab hobe na"
        val needed = 100.0 / (1 + avgPayout / 100.0)
        val mine = d.count { it.result == "WIN" } * 100.0 / d.size
        val gap = mine - needed
        return "⚖ Break-even: gar payout ${avgPayout.toInt()}% hole " +
            "${"%.1f".format(needed)}% win lagbe, tomar " +
            "${"%.1f".format(mine)}% — " +
            if (gap >= 0) "${"%.1f".format(gap)}% upore acho"
            else "${"%.1f".format(abs(gap))}% kom, demo-te age thik koro"
    }

    // 10) Porpor loss-er sombhabona (journal win% diye hisab)
    fun consecLossChance(entries: List<JournalEntry>, n: Int = 5): Double {
        val d = decided(entries)
        if (d.size < 10 || n <= 0) return -1.0
        val lossP = d.count { it.result == "LOSS" }.toDouble() / d.size
        return lossP.pow(n) * 100
    }

    fun consecLossText(entries: List<JournalEntry>): String {
        val c = consecLossChance(entries)
        if (c < 0) return "🎲 Porpor-loss hisab: kompokkhe 10 decided trade lagbe"
        return "🎲 Tomar journal win% diye porpor 5 loss-er sombhabona " +
            "proti chesta-e ${"%.1f".format(c)}% — tai stake chhoto, " +
            "daily lock on rakho"
    }

    // 11) Stake jump warning — sesh stake median-er tulonay
    fun stakeJump(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 5) return "🚨 Stake jump check: kompokkhe 5 trade lagbe"
        val stakes = d.map { it.stake }.sorted()
        val median = stakes[stakes.size / 2]
        val last = d.last().stake
        if (median <= 0) return "🚨 Stake jump check hobe na"
        val ratio = last / median
        return if (ratio >= 2)
            "🚨 Sesh stake gar stake-er ${"%.1f".format(ratio)}x — " +
                "stake hothat barano risk, ager size-e firo"
        else "✅ Sesh stake gar size-er kachakachi — stake discipline thik ache"
    }

    // 12) Data reliability — journal koto boro hole hisab bhorosha joggo
    fun dataReliability(entries: List<JournalEntry>): String {
        val n = decided(entries).size
        return when {
            n < 10 -> "🧪 Data reliability: $n decided trade — khub kom, " +
                "hisab ekhono durbol, demo-te aro mark koro"
            n < 30 -> "🧪 Data reliability: $n decided trade — motamuti, " +
                "aro data hole hisab shokto hobe"
            n < 100 -> "🧪 Data reliability: $n decided trade — bhalo, " +
                "hisab bhorosha kora jay"
            else -> "🧪 Data reliability: $n decided trade — shokto data"
        }
    }

    // 13) Monthly target planner (input: target, din baki)
    fun monthlyPlan(target: Double, daysLeft: Double): String {
        if (!target.isFinite() || !daysLeft.isFinite() ||
            target <= 0 || daysLeft <= 0)
            return "🗓 Monthly plan: target ar din dao"
        val perDay = target / daysLeft
        return "🗓 Monthly plan: ${daysLeft.toInt()} dine " +
            "${"%.0f".format(target)} target hole dine gar " +
            "${"%.2f".format(perDay)} lagbe — eta plan, guarantee na; " +
            "na hole jor kore trade nio na"
    }
}
