package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * v4.6 brain strong update — purano delete na, duplicate na.
 * Brain Tools 9: current drought, rolling 5 net, intraday drawdown,
 * profit-lock replay, daily stop-loss replay, skip-first replay,
 * only-after-win replay, pair diversity, Sure median win/loss,
 * payout median win/loss, gap regularity, round-stake bias.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Replay mane past journal-e niyom lagale ki
 * hoto — future-e hobei emon guarantee na.
 */
object V46 {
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

    // 1) Current drought: sesh win koto trade age, ekhon ki cholche
    fun currentDrought(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.isEmpty()) return "🏜 Drought: journal-e trade nai"
        val lastWinIdx = d.indexOfLast { it.result == "WIN" }
        val lastLossIdx = d.indexOfLast { it.result == "LOSS" }
        val sinceWin = if (lastWinIdx < 0) d.size else d.size - 1 - lastWinIdx
        val sinceLoss = if (lastLossIdx < 0) d.size else d.size - 1 - lastLossIdx
        return when {
            sinceWin >= 3 ->
                "🏜 Drought: sesh win $sinceWin trade age — porpor loss cholche, " +
                    "biroti niye demo-te fire jao"
            sinceLoss >= 3 ->
                "🏜 Drought nai: sesh loss $sinceLoss trade age, win streak cholche — " +
                    "stake bariye streak noshto koro na"
            else ->
                "🏜 Drought nai: sesh win $sinceWin trade age · sesh loss $sinceLoss trade age"
        }
    }

    // 2) Rolling 5 net: porpor 5 trade-er best/worst net
    fun rollingFiveNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10) return "🎢 Rolling 5 net bujhte kompokkhe 10 trade lagbe"
        val windows = (0..d.size - 5).map { i ->
            d.subList(i, i + 5).sumOf { netOf(it) }
        }
        return "🎢 Rolling 5 net: best 5-trade ${signed(windows.max())} · " +
            "worst 5-trade ${signed(windows.min())} · " +
            "sesh 5-trade ${signed(windows.last())}"
    }

    // 3) Intraday drawdown: ek diner bhetore peak theke boro poton
    fun intradayDrawdown(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10) return "📉 Intraday drawdown bujhte kompokkhe 10 trade lagbe"
        var worst = 0.0
        for (day in byDay(d)) {
            var cum = 0.0; var peak = 0.0
            for (e in day) {
                cum += netOf(e)
                if (cum > peak) peak = cum
                if (peak - cum > worst) worst = peak - cum
            }
        }
        val medStake = median(d.map { it.stake }.filter { it > 0 && it.isFinite() })
        return "📉 Intraday drawdown: ek diner bhetore sobcheye boro poton " +
            "${signed(-worst)}" +
            if (medStake > 0)
                " (median stake-er ${"%.1f".format(worst / medStake)}x)" +
                    if (worst > medStake * 4)
                        " — dine stop-loss niyom lagbe" else ""
            else ""
    }

    // 4) Profit-lock replay: dine net median stake-er 2x hole theme gele
    fun profitLockReplay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🔒 Profit-lock replay bujhte kompokkhe 12 trade lagbe"
        val medStake = median(d.map { it.stake }.filter { it > 0 && it.isFinite() })
        if (medStake <= 0) return "🔒 Profit-lock replay hisab hobe na"
        val target = medStake * 2
        var replayNet = 0.0; var skipped = 0
        for (day in byDay(d)) {
            var dayNet = 0.0; var locked = false
            for (e in day) {
                if (locked) { skipped++; continue }
                dayNet += netOf(e); replayNet += netOf(e)
                if (dayNet >= target) locked = true
            }
        }
        val actual = d.sumOf { netOf(it) }
        return "🔒 Profit-lock replay: dine +${"%.2f".format(target)} hole theme gele " +
            "net ${signed(replayNet)} hoto (asol ${signed(actual)}, $skipped trade bad) — " +
            "past hisab, future guarantee na"
    }

    // 5) Daily stop-loss replay: dine net -2x median stake hole theme gele
    fun dailyStopLossReplay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🛑 Daily stop-loss replay bujhte kompokkhe 12 trade lagbe"
        val medStake = median(d.map { it.stake }.filter { it > 0 && it.isFinite() })
        if (medStake <= 0) return "🛑 Daily stop-loss replay hisab hobe na"
        val limit = medStake * 2
        var replayNet = 0.0; var skipped = 0
        for (day in byDay(d)) {
            var dayNet = 0.0; var stopped = false
            for (e in day) {
                if (stopped) { skipped++; continue }
                dayNet += netOf(e); replayNet += netOf(e)
                if (dayNet <= -limit) stopped = true
            }
        }
        val actual = d.sumOf { netOf(it) }
        return "🛑 Daily stop-loss replay: dine -${"%.2f".format(limit)} hole theme gele " +
            "net ${signed(replayNet)} hoto (asol ${signed(actual)}, $skipped trade bad)" +
            if (replayNet > actual) " — ei niyom tomake bachato" else ""
    }

    // 6) Skip-first replay: diner prothom trade bad dile net kemon
    fun skipFirstReplay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "⏭ Skip-first replay bujhte kompokkhe 12 trade lagbe"
        val days = byDay(d).filter { it.size >= 2 }
        if (days.size < 3) return "⏭ Skip-first replay: 2+ trade-er din 3ta lagbe"
        val firstNet = days.sumOf { netOf(it.first()) }
        val actual = d.sumOf { netOf(it) }
        return "⏭ Skip-first replay: diner prothom trade bad dile net " +
            "${signed(actual - firstNet)} hoto (asol ${signed(actual)}, " +
            "prothom trade gula ${signed(firstNet)})"
    }

    // 7) Only-after-win replay: shudhu win-er porer trade nile
    fun onlyAfterWinReplay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "✅ Only-after-win replay bujhte kompokkhe 12 trade lagbe"
        val afterWin = (1 until d.size).filter { d[it - 1].result == "WIN" }
            .map { d[it] }
        if (afterWin.size < 5)
            return "✅ Only-after-win replay: win-er porer trade ${afterWin.size}ta — 5ta lagbe"
        return "✅ Only-after-win replay: win-er porer trade-e ${winPct(afterWin)}% win, " +
            "net ${signed(afterWin.sumOf { netOf(it) })} (${afterWin.size} trade) — " +
            "mot net ${signed(d.sumOf { netOf(it) })} (${d.size} trade)"
    }

    // 8) Pair diversity: koyta pair-e asole chorano (effective pair)
    fun pairDiversity(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10) return "🌐 Pair diversity bujhte kompokkhe 10 trade lagbe"
        val counts = d.groupingBy { it.assetLabel }.eachCount()
        var entropy = 0.0
        for ((_, c) in counts) {
            val p = c.toDouble() / d.size
            entropy -= p * ln(p)
        }
        val effective = exp(entropy)
        val top = counts.maxByOrNull { it.value }!!
        return "🌐 Pair diversity: ${counts.size}ta pair, effective " +
            "${"%.1f".format(effective)}ta · sobcheye beshi ${top.key} " +
            "${top.value * 100 / d.size}%" +
            if (top.value * 100 / d.size >= 70)
                " — ek pair-ei beshi, onno pair-o demo-te dekho" else ""
    }

    // 9) Sure median: win trade-er Sure vs loss trade-er Sure
    fun sureMedianWinLoss(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.confidencePct in 1..100 }
        if (d.size < 12) return "🎯 Sure median bujhte kompokkhe 12 trade lagbe"
        val winSure = d.filter { it.result == "WIN" }.map { it.confidencePct.toDouble() }
        val lossSure = d.filter { it.result == "LOSS" }.map { it.confidencePct.toDouble() }
        if (winSure.size < 3 || lossSure.size < 3)
            return "🎯 Sure median: win ar loss dutai 3ta kore lagbe"
        val wm = median(winSure); val lm = median(lossSure)
        return "🎯 Sure median: win trade-e ${"%.0f".format(wm)}% · " +
            "loss trade-e ${"%.0f".format(lm)}%" +
            if (wm <= lm) " — Sure beshi manei win beshi na, sabdhan"
            else " — Sure beshi trade-e win ektu beshi eseche"
    }

    // 10) Payout median: win trade-er payout vs loss trade-er payout
    fun payoutMedianWinLoss(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.payoutPct > 0 && it.payoutPct.isFinite() }
        if (d.size < 12) return "💸 Payout median bujhte kompokkhe 12 trade lagbe"
        val winPay = d.filter { it.result == "WIN" }.map { it.payoutPct }
        val lossPay = d.filter { it.result == "LOSS" }.map { it.payoutPct }
        if (winPay.size < 3 || lossPay.size < 3)
            return "💸 Payout median: win ar loss dutai 3ta kore lagbe"
        return "💸 Payout median: win trade-e ${"%.0f".format(median(winPay))}% · " +
            "loss trade-e ${"%.0f".format(median(lossPay))}% — " +
            "kom payout-e break-even win% beshi lage"
    }

    // 11) Gap regularity: trade biroti niyomito naki hothat hothat
    fun gapRegularity(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "⏱ Gap regularity bujhte kompokkhe 12 trade lagbe"
        val gapsMin = (1 until d.size).map {
            (d[it].timestampMs - d[it - 1].timestampMs) / 60000.0
        }.filter { it in 0.0..1440.0 }
        if (gapsMin.size < 8) return "⏱ Gap regularity: ek diner bhetorer biroti kom"
        val mean = gapsMin.average()
        if (mean <= 0) return "⏱ Gap regularity hisab hobe na"
        val sd = sqrt(gapsMin.map { (it - mean) * (it - mean) }.average())
        val cv = sd / mean
        return "⏱ Gap regularity: gar biroti ${"%.0f".format(mean)} min · " +
            "niyamito map ${"%.2f".format(cv)}" +
            if (cv > 1.5) " — biroti khub oniyomito, hothat beshi trade hoy"
            else " — biroti motamuti niyomito"
    }

    // 12) Round-stake bias: gol stake (10/20/50) vs onno stake win%
    fun roundStakeBias(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake > 0 && it.stake.isFinite() }
        if (d.size < 12) return "🔢 Round-stake bujhte kompokkhe 12 trade lagbe"
        fun isRound(s: Double): Boolean {
            val r = s % 10.0
            return r < 0.01 || r > 9.99
        }
        val round = d.filter { isRound(it.stake) }
        val odd = d.filter { !isRound(it.stake) }
        if (round.size < 3 || odd.size < 3)
            return "🔢 Round-stake: gol stake ${round.size}ta · onno stake ${odd.size}ta — dutai 3ta lagbe"
        return "🔢 Round-stake: gol stake-e ${winPct(round)}% win (${round.size}) · " +
            "onno stake-e ${winPct(odd)}% win (${odd.size}) — stake-er songkha win ane na, hisab-i asol"
    }
}
