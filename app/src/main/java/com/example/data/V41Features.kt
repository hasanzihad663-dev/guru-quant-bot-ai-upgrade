package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * v4.1 brain strong update — purano delete na, duplicate na.
 * Brain Tools 4: journal-er real hisab diye nijer pattern bojha —
 * Sure% calibration, ekhonkar signal-er ager record, pair
 * concentration, loss-er por stake barano (revenge check) ityadi.
 * Fake number nai, notun hidden gate nai, direction BUY/SELL/CENTER
 * ager motoi, Sure% cap 65, win guarantee na. Past journal diye
 * hisab, future-e same hobe emon na.
 */
object V41 {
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
        if (list.isEmpty()) 0
        else list.count { it.result == "WIN" } * 100 / list.size

    private fun dayKey(ts: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dubai"))
        cal.timeInMillis = ts
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }

    // 1) Sure% calibration: gar Sure% vs asol win% — bot overconfident kina
    fun sureCalibration(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10)
            return "🎚 Sure% calibration bujhte kompokkhe 10 decided trade lagbe"
        val avgSure = d.map { it.confidencePct }.average()
        val actual = winPct(d).toDouble()
        val gap = avgSure - actual
        val label = when {
            gap > 12 -> "bot Sure% beshi bole — Sure komiye dhoro, demo-te test koro"
            gap > 5 -> "Sure% ektu beshi, sabdhane nao"
            gap < -5 -> "asol win Sure%-er cheye beshi — bhalo, tobu guarantee na"
            else -> "Sure% motamuti thikmoto mileche"
        }
        return "🎚 Calibration: gar Sure ${"%.0f".format(avgSure)}% · asol win " +
            "${"%.0f".format(actual)}% (${d.size} trade) — $label"
    }

    // 2) Ekhonkar signal-er ager record: same pair + same direction journal
    fun currentSignalHistory(entries: List<JournalEntry>, assetLabel: String,
                             signalLabel: String): String {
        if (signalLabel == "WAIT")
            return "🔎 Ekhon WAIT — trade na neyai signal, ager record lagbe na"
        val same = decided(entries).filter {
            it.assetLabel == assetLabel && it.signalLabel == signalLabel
        }
        if (same.size < 3)
            return "🔎 $assetLabel $signalLabel ager record: ${same.size} decided " +
                "trade — bujhte kompokkhe 3 lagbe, demo-te test koro"
        val net = same.sumOf { netOf(it) }
        return "🔎 $assetLabel $signalLabel ager record: ${same.size} trade-e " +
            "${winPct(same)}% win · net ${signed(net)} (past record, future guarantee na)"
    }

    // 3) Pair concentration: ek pair-ei beshi trade kina (risk)
    fun pairConcentration(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10)
            return "🧺 Pair concentration bujhte kompokkhe 10 trade lagbe"
        val byPair = d.groupBy { it.assetLabel }
        val top = byPair.maxByOrNull { it.value.size } ?: return "🧺 Data nai"
        val share = top.value.size * 100 / d.size
        return "🧺 Pair concentration: ${byPair.size} pair-e trade · sobcheye " +
            "beshi ${top.key} (${top.value.size}/${d.size} = $share%)" +
            if (share >= 70) " — ek pair-ei atke acho, onno pair-o demo-te dekho"
            else " — choriye ache, bhalo"
    }

    // 4) Pair net rank: kon pair-e net labh, kon pair-e net khoti
    fun pairNetRank(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 6)
            return "🏅 Pair net rank bujhte kompokkhe 6 trade lagbe"
        val nets = d.groupBy { it.assetLabel }
            .mapValues { (_, v) -> v.sumOf { netOf(it) } }
            .entries.sortedByDescending { it.value }
        val best = nets.first()
        val worst = nets.last()
        return if (nets.size == 1)
            "🏅 Pair net: ${best.key} ${signed(best.value)} (ek pair-ei trade)"
        else
            "🏅 Pair net: best ${best.key} ${signed(best.value)} · worst " +
                "${worst.key} ${signed(worst.value)}"
    }

    // 5) Loss-er por stake barano: revenge stake check
    fun stakeAfterLoss(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake > 0 }
        if (d.size < 8)
            return "😤 Revenge-stake check bujhte kompokkhe 8 trade lagbe"
        val afterLoss = mutableListOf<Double>()
        val afterWin = mutableListOf<Double>()
        for (i in 1 until d.size) {
            if (d[i - 1].result == "LOSS") afterLoss.add(d[i].stake)
            else afterWin.add(d[i].stake)
        }
        if (afterLoss.isEmpty() || afterWin.isEmpty())
            return "😤 Revenge-stake check: loss/win dutar porer trade lagbe"
        val ratio = afterLoss.average() / afterWin.average()
        return "😤 Loss-er por gar stake ${"%.2f".format(afterLoss.average())} · " +
            "win-er por ${"%.2f".format(afterWin.average())} (${"%.2f".format(ratio)}x)" +
            when {
                ratio >= 1.5 -> " — loss-er por stake onek baracho, revenge trade sabdhan"
                ratio >= 1.2 -> " — loss-er por stake barche, kheyal rakho"
                else -> " — stake discipline thik ache"
            }
    }

    // 6) Half-split form: prothom ordhek vs sesh ordhek win%
    fun halfSplitForm(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10)
            return "📈 Form trend bujhte kompokkhe 10 trade lagbe"
        val half = d.size / 2
        val first = d.take(half)
        val second = d.drop(half)
        val diff = winPct(second) - winPct(first)
        return "📈 Form trend: prothom ordhek ${winPct(first)}% win · sesh " +
            "ordhek ${winPct(second)}% win" + when {
            diff >= 10 -> " — form bhalo hocche"
            diff <= -10 -> " — form kharap hocche, demo-te fire jao"
            else -> " — form motamuti ek-i"
        }
    }

    // 7) Alternation rate: win/loss koto ghono ghono ultay
    fun alternationRate(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 8)
            return "🔀 Win/loss ultano bujhte kompokkhe 8 trade lagbe"
        val flips = (1 until d.size).count { d[it].result != d[it - 1].result }
        val pct = flips * 100 / (d.size - 1)
        return "🔀 Win/loss ultano: $flips/${d.size - 1} bar ($pct%)" + when {
            pct >= 70 -> " — khub choppy, porpor ultay; streak-er asha kom rakho"
            pct <= 35 -> " — streaky market, ekdik-e onekkhon thake"
            else -> " — motamuti normal"
        }
    }

    // 8) Drawdown recovery: peak theke niche sobcheye lomba somoy
    fun drawdownRecovery(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 5)
            return "🌊 Drawdown recovery bujhte kompokkhe 5 trade lagbe"
        var cum = 0.0; var peak = 0.0
        var underStart = -1; var longest = 0
        for ((i, e) in d.withIndex()) {
            cum += netOf(e)
            if (cum >= peak) {
                peak = cum
                if (underStart >= 0) {
                    longest = maxOf(longest, i - underStart)
                    underStart = -1
                }
            } else if (underStart < 0) underStart = i
        }
        val stillUnder = underStart >= 0
        if (stillUnder) longest = maxOf(longest, d.size - underStart)
        return "🌊 Drawdown recovery: peak-er niche sobcheye lomba $longest trade" +
            if (stillUnder) " — ekhono peak-e firo ni, stake chhoto rakho/demo koro"
            else " — peak-e fire eshecho"
    }

    // 9) Busy day vs quiet day: dine beshi trade-er din vs kom trade-er din
    fun busyDayAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        val byDay = d.groupBy { dayKey(it.timestampMs) }.values
        val quiet = byDay.filter { it.size <= 3 }.flatten()
        val busy = byDay.filter { it.size >= 6 }.flatten()
        if (quiet.size < 3 || busy.size < 3)
            return "📅 Busy/quiet din tulona bujhte kom trade-er din ar " +
                "beshi trade-er din — dutai lagbe"
        return "📅 Quiet din (≤3 trade): ${winPct(quiet)}% win · Busy din " +
            "(≥6 trade): ${winPct(busy)}% win" +
            if (winPct(busy) < winPct(quiet) - 10)
                " — beshi trade-er dine khoti beshi, dine limit rakho" else ""
    }

    // 10) Joint quality: Sure 62%+ ar payout 80%+ eksathe vs baki
    fun jointQuality(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10)
            return "💠 Sure+payout eksathe quality bujhte kompokkhe 10 trade lagbe"
        val strong = d.filter { it.confidencePct >= 62 && it.payoutPct >= 80 }
        val rest = d.filterNot { it.confidencePct >= 62 && it.payoutPct >= 80 }
        if (strong.size < 3 || rest.isEmpty())
            return "💠 Sure 62%+ ar payout 80%+ eksathe trade matro " +
                "${strong.size}ta — emon setup-e wait kore demo-te test koro"
        return "💠 Sure62%+Payout80%+: ${strong.size} trade-e ${winPct(strong)}% " +
            "win · net ${signed(strong.sumOf { netOf(it) })} | Baki: " +
            "${rest.size} trade-e ${winPct(rest)}% win · net " +
            signed(rest.sumOf { netOf(it) })
    }

    // 11) Per-trade Sharpe-like: gar net / net-er otha-nama + median net
    fun perTradeSharpe(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10)
            return "⚖ Per-trade stability bujhte kompokkhe 10 trade lagbe"
        val nets = d.map { netOf(it) }
        val mean = nets.average()
        val sd = sqrt(nets.sumOf { (it - mean).pow(2) } / nets.size)
        val median = nets.sorted()[nets.size / 2]
        if (sd <= 0) return "⚖ Proti trade net ek-i rokom — khub stable"
        val ratio = mean / sd
        return "⚖ Per-trade: gar net ${signed(mean)} · median ${signed(median)} · " +
            "stability ratio ${"%.2f".format(ratio)}" + when {
            ratio >= 0.2 -> " — bhalo stable"
            ratio >= 0 -> " — motamuti, otha-nama beshi"
            else -> " — gar-e loss, age demo-te thik koro"
        }
    }

    // 12) 3-ghonta block net (Dubai time): kon somoy labh, kon somoy khoti
    fun threeHourBlock(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 9)
            return "🕐 Somoy-block net bujhte kompokkhe 9 trade lagbe"
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dubai"))
        fun block(ts: Long): Int {
            cal.timeInMillis = ts
            return cal.get(Calendar.HOUR_OF_DAY) / 3 * 3
        }
        val blocks = d.groupBy { block(it.timestampMs) }
            .filter { it.value.size >= 3 }
            .mapValues { (_, v) -> v.sumOf { netOf(it) } }
            .entries.sortedByDescending { it.value }
        if (blocks.isEmpty())
            return "🕐 Somoy-block net: kono 3-ghonta block-e 3 trade nai ekhono"
        val best = blocks.first(); val worst = blocks.last()
        fun label(h: Int) = "${h}:00-${h + 3}:00"
        return if (blocks.size == 1)
            "🕐 Somoy-block (Dubai): ${label(best.key)} net ${signed(best.value)}"
        else
            "🕐 Somoy-block (Dubai): best ${label(best.key)} ${signed(best.value)}" +
                " · worst ${label(worst.key)} ${signed(worst.value)}"
    }

    // 13) Ajker din vs gar active din: aj beshi trade/net kina
    fun todayVsAverage(entries: List<JournalEntry>, nowMs: Long): String {
        val d = decided(entries)
        val byDay = d.groupBy { dayKey(it.timestampMs) }
        if (byDay.size < 3)
            return "🌤 Aj vs gar din bujhte kompokkhe 3 diner journal lagbe"
        val today = byDay[dayKey(nowMs)].orEmpty()
        val avgCount = byDay.values.map { it.size }.average()
        val avgNet = byDay.values.map { day -> day.sumOf { netOf(it) } }.average()
        val todayNet = today.sumOf { netOf(it) }
        return "🌤 Aj: ${today.size} trade · net ${signed(todayNet)} | Gar din: " +
            "${"%.1f".format(avgCount)} trade · net ${signed(avgNet)}" +
            if (today.size > avgCount * 2 && today.isNotEmpty())
                " — aj gar-er double-er beshi trade, biroti nao" else ""
    }
}
