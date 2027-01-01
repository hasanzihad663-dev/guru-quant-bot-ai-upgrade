package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * v4.3 brain strong update — purano delete na, duplicate na.
 * Brain Tools 6: rolling window, median net, pair concentration,
 * post-loss speed, Sure correlation, stake-weighted win, combo,
 * 4-hour block, underwater length, streak context, monthly trend,
 * pending age, signal mix. Shob hisab real journal theke, fake
 * number nai, notun hidden gate nai, direction BUY/SELL/CENTER
 * ager motoi, Sure% cap 65, win guarantee na.
 */
object V43 {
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

    // 1) Rolling 10-trade window: best ar worst window win%
    fun rollingWindow(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🪟 Rolling window bujhte kompokkhe 20 trade lagbe"
        val wins = d.map { if (it.result == "WIN") 1 else 0 }
        val rates = (0..d.size - 10).map { wins.subList(it, it + 10).sum() * 10 }
        return "🪟 Rolling 10 trade: best window ${rates.max()}% win · " +
            "worst ${rates.min()}% · ekhonkar sesh 10-e ${rates.last()}%" +
            if (rates.last() <= rates.min() + 10) " — form niche, demo-te thako" else ""
    }

    // 2) Median trade net: majher trade kemon
    fun medianNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 8) return "🎯 Median net bujhte kompokkhe 8 trade lagbe"
        val nets = d.map { netOf(it) }.sorted()
        val mid = if (nets.size % 2 == 1) nets[nets.size / 2]
            else (nets[nets.size / 2 - 1] + nets[nets.size / 2]) / 2
        return "🎯 Median trade net ${signed(mid)} · gar " +
            "${signed(nets.average())} — median gar-er cheye " +
            if (mid >= nets.average()) "beshi, boro loss gar namiye dey"
            else "kom, koyekta boro win gar tulche"
    }

    // 3) Profit pair share: net koto ongsho ek pair theke
    fun profitPairShare(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10) return "🧺 Profit pair share bujhte kompokkhe 10 trade lagbe"
        val byPair = d.groupBy { it.assetLabel }
            .mapValues { (_, v) -> v.sumOf { netOf(it) } }
        val gross = byPair.values.sumOf { abs(it) }
        if (gross <= 0) return "🧺 Profit pair share hisab hobe na"
        val top = byPair.maxByOrNull { abs(it.value) }!!
        val share = abs(top.value) * 100 / gross
        return "🧺 Profit pair share: ${top.key} ekai mot result-er " +
            "${"%.0f".format(share)}% (net ${signed(top.value)})" +
            if (share >= 60) " — ek pair-ei sob, onno pair demo-te test koro" else ""
    }

    // 4) Post-loss speed: loss-er por porer trade koto taratari
    fun postLossSpeed(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10) return "⏩ Post-loss speed bujhte kompokkhe 10 trade lagbe"
        val afterLoss = mutableListOf<Long>(); val afterWin = mutableListOf<Long>()
        for (i in 1 until d.size) {
            val gap = (d[i].timestampMs - d[i - 1].timestampMs) / 60000
            if (gap in 0..1440)
                (if (d[i - 1].result == "LOSS") afterLoss else afterWin).add(gap)
        }
        if (afterLoss.size < 3 || afterWin.size < 3)
            return "⏩ Post-loss speed: win ar loss dutar por-i 3ta kore lagbe"
        val l = afterLoss.average(); val w = afterWin.average()
        return "⏩ Loss-er por porer trade gar ${"%.0f".format(l)} min · " +
            "win-er por ${"%.0f".format(w)} min" +
            if (l < w * 0.6) " — loss-er por tarahura, revenge trade sabdhan" else ""
    }

    // 5) Sure% ar win-er correlation: Sure barle win bare kina
    fun sureCorrelation(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.confidencePct in 1..100 }
        if (d.size < 15) return "🔗 Sure correlation bujhte kompokkhe 15 trade lagbe"
        val x = d.map { it.confidencePct.toDouble() }
        val y = d.map { if (it.result == "WIN") 1.0 else 0.0 }
        val mx = x.average(); val my = y.average()
        val num = x.indices.sumOf { (x[it] - mx) * (y[it] - my) }
        val den = sqrt(x.sumOf { (it - mx) * (it - mx) } *
            y.sumOf { (it - my) * (it - my) })
        if (den <= 0) return "🔗 Sure correlation hisab hobe na (Sure sob ek)"
        val r = num / den
        return "🔗 Sure-win correlation ${"%.2f".format(r)} — " + when {
            r >= 0.2 -> "Sure barle win bare, threshold kaj kore"
            r <= -0.2 -> "Sure barle win kome! threshold ulta, demo-te check koro"
            else -> "Sure diye win bojha jay na, Sure estimate-i"
        }
    }

    // 6) Stake-weighted win%: boro stake-e win kemon
    fun stakeWeightedWin(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake > 0 && it.stake.isFinite() }
        if (d.size < 8) return "🏋 Stake-weighted win bujhte kompokkhe 8 trade lagbe"
        val total = d.sumOf { it.stake }
        val winStake = d.filter { it.result == "WIN" }.sumOf { it.stake }
        val weighted = winStake * 100 / total
        val plain = winPct(d)
        return "🏋 Stake-weighted win ${"%.0f".format(weighted)}% · " +
            "sadharon win $plain%" +
            if (weighted < plain - 8) " — boro stake-e beshi haro, stake komao"
            else if (weighted > plain + 8) " — boro stake-e bhalo, tobu sabdhan" else ""
    }

    // 7) Direction+expiry combo: konta sobcheye bhalo/kharap
    fun comboRecord(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🧩 Combo record bujhte kompokkhe 12 trade lagbe"
        val combos = d.groupBy { "${it.signalLabel} ${it.expiryLabel}" }
            .filter { it.value.size >= 4 }
        if (combos.isEmpty()) return "🧩 Combo record: ek combo-te 4 trade lagbe"
        val best = combos.maxByOrNull { winPct(it.value) }!!
        val worst = combos.minByOrNull { winPct(it.value) }!!
        return "🧩 Combo: best ${best.key} ${winPct(best.value)}% win " +
            "(${best.value.size}) · worst ${worst.key} " +
            "${winPct(worst.value)}% (${worst.value.size})"
    }

    // 8) 4-hour block accuracy (Dubai time)
    fun fourHourBlock(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🕓 4-hour block bujhte kompokkhe 12 trade lagbe"
        val blocks = d.groupBy { cal(it.timestampMs).get(Calendar.HOUR_OF_DAY) / 4 }
            .filter { it.value.size >= 4 }
        if (blocks.isEmpty()) return "🕓 4-hour block: ek block-e 4 trade lagbe"
        val best = blocks.maxByOrNull { winPct(it.value) }!!
        val worst = blocks.minByOrNull { winPct(it.value) }!!
        fun label(b: Int) = "${b * 4}-${b * 4 + 4}ta"
        return "🕓 Dubai 4-hour block: best ${label(best.key)} " +
            "${winPct(best.value)}% win · worst ${label(worst.key)} " +
            "${winPct(worst.value)}%"
    }

    // 9) Underwater length: peak theke koto trade niche acho
    fun underwaterLength(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 8) return "🌊 Underwater hisab bujhte kompokkhe 8 trade lagbe"
        var cum = 0.0; var peak = 0.0; var longest = 0; var current = 0
        for (e in d) {
            cum += netOf(e)
            if (cum >= peak) { peak = cum; current = 0 }
            else { current++; longest = maxOf(longest, current) }
        }
        return "🌊 Underwater: sobcheye lomba $longest trade peak-er niche · " +
            "ekhon $current trade niche" +
            if (current >= 10) " — lomba kharap somoy, stake komiye demo koro" else ""
    }

    // 10) Streak context: 2 loss-er por win rate
    fun afterTwoLosses(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🧯 2-loss context bujhte kompokkhe 12 trade lagbe"
        val after = (2 until d.size).filter {
            d[it - 1].result == "LOSS" && d[it - 2].result == "LOSS"
        }.map { d[it] }
        if (after.size < 3)
            return "🧯 2 loss porpor matro ${after.size}bar — bujhte 3bar lagbe"
        return "🧯 2 loss-er porer trade: ${after.size}bar-e " +
            "${winPct(after)}% win · net ${signed(after.sumOf { netOf(it) })}" +
            if (winPct(after) < 45) " — 2 loss hole thamai bhalo" else ""
    }

    // 11) Monthly trend: sesh 30 din vs ager 30 din
    fun monthlyTrend(entries: List<JournalEntry>, nowMs: Long): String {
        val d = decided(entries)
        if (d.size < 10) return "📅 Monthly trend bujhte kompokkhe 10 trade lagbe"
        val day = 86400000L
        val recent = d.filter { it.timestampMs > nowMs - 30 * day }
        val before = d.filter {
            it.timestampMs in (nowMs - 60 * day)..(nowMs - 30 * day)
        }
        if (recent.size < 3 || before.size < 3)
            return "📅 Monthly trend: sesh 30 din ar ager 30 dine 3ta kore lagbe"
        return "📅 Monthly trend: sesh 30 din ${winPct(recent)}% win " +
            "net ${signed(recent.sumOf { netOf(it) })} · ager 30 din " +
            "${winPct(before)}% net ${signed(before.sumOf { netOf(it) })}"
    }

    // 12) Pending age: mark na kora trade koto purano
    fun pendingAge(entries: List<JournalEntry>, nowMs: Long): String {
        val p = entries.filter { it.result == "PENDING" }
        if (p.isEmpty()) return "🗂 Pending trade nai — journal porishkar"
        val oldestH = (nowMs - p.minOf { it.timestampMs }) / 3600000.0
        return "🗂 Pending ${p.size}ta · sobcheye purano " +
            "${"%.1f".format(oldestH.coerceAtLeast(0.0))} ghonta" +
            if (oldestH >= 24) " — Win/Loss mark koro, na hole hisab bhul hobe"
            else " — result mark kore dio"
    }

    // 13) Signal mix: CALL/PUT koto ongsho, net konta theke
    fun signalMix(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 8) return "🔀 Signal mix bujhte kompokkhe 8 trade lagbe"
        val call = d.filter { it.signalLabel == "CALL" }
        val put = d.filter { it.signalLabel == "PUT" }
        if (call.isEmpty() || put.isEmpty())
            return "🔀 Signal mix: CALL ${call.size}ta · PUT ${put.size}ta — ekdik-ei trade"
        return "🔀 Signal mix: CALL ${call.size * 100 / d.size}% " +
            "(net ${signed(call.sumOf { netOf(it) })}) · PUT " +
            "${put.size * 100 / d.size}% (net ${signed(put.sumOf { netOf(it) })})"
    }
}
