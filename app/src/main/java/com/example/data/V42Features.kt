package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * v4.2 brain strong update — purano delete na, duplicate na.
 * Brain Tools 5: exact setup record, Sure/payout kachakachi record,
 * win% uncertainty, ROI, payoff, outlier, stake otha-nama ityadi.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Past journal future guarantee na.
 */
object V42 {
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
    private fun dayKey(ts: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dubai"))
        cal.timeInMillis = ts
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }
    private fun record(label: String, list: List<JournalEntry>): String =
        if (list.size < 3)
            "$label: matro ${list.size} decided trade — bujhte kompokkhe 3 lagbe, demo-te test koro"
        else "$label: ${list.size} trade-e ${winPct(list)}% win · net " +
            "${signed(list.sumOf { netOf(it) })} (past record, future guarantee na)"

    // 1) Exact setup: pair + direction + expiry + OTC/Live sob mile
    fun exactSetupHistory(entries: List<JournalEntry>, assetLabel: String,
                          signalLabel: String, expiryLabel: String,
                          isOtc: Boolean): String {
        if (signalLabel == "WAIT")
            return "🎯 Exact setup: ekhon WAIT — trade na neyai signal"
        val same = decided(entries).filter {
            it.assetLabel == assetLabel && it.signalLabel == signalLabel &&
                it.expiryLabel == expiryLabel && it.isOtc == isOtc
        }
        return record("🎯 Exact setup $assetLabel $signalLabel $expiryLabel " +
            if (isOtc) "OTC" else "Live", same)
    }

    // 2) Ekhonkar Sure%-er kachakachi (±3) ager trade record
    fun nearSureHistory(entries: List<JournalEntry>, surePct: Int): String {
        if (surePct !in 0..100) return "🎚 Sure kachakachi record: Sure% thik dao"
        return record("🎚 Sure ${surePct}%±3 ager record",
            decided(entries).filter { abs(it.confidencePct - surePct) <= 3 })
    }

    // 3) Ekhonkar payout-er kachakachi (±5) ager trade record
    fun nearPayoutHistory(entries: List<JournalEntry>, payoutPct: Double): String {
        if (!payoutPct.isFinite() || payoutPct <= 0)
            return "💵 Payout kachakachi record: payout thik dao"
        return record("💵 Payout ${"%.0f".format(payoutPct)}%±5 ager record",
            decided(entries).filter { abs(it.payoutPct - payoutPct) <= 5.0 })
    }

    // 4) Wilson interval: win% koto uncertain (sample chhoto hole range boro)
    fun winUncertainty(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 5) return "📏 Win% uncertainty bujhte kompokkhe 5 trade lagbe"
        val n = d.size.toDouble(); val p = d.count { it.result == "WIN" } / n
        val z = 1.96; val den = 1 + z * z / n
        val centre = (p + z * z / (2 * n)) / den
        val margin = z * sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / den
        val lo = ((centre - margin) * 100).coerceIn(0.0, 100.0)
        val hi = ((centre + margin) * 100).coerceIn(0.0, 100.0)
        return "📏 Win% uncertainty: asol win ${"%.0f".format(p * 100)}% · " +
            "sombhabbo range ${"%.0f".format(lo)}-${"%.0f".format(hi)}% " +
            "(${d.size} trade) — range boro mane aro demo data lagbe"
    }

    // 5) ROI: mot stake-er upor net labh/khoti %
    fun roiOnStake(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake > 0 && it.stake.isFinite() }
        if (d.size < 5) return "🧾 Stake ROI bujhte kompokkhe 5 trade lagbe"
        val stake = d.sumOf { it.stake }; val net = d.sumOf { netOf(it) }
        if (stake <= 0) return "🧾 Stake ROI hisab hobe na"
        return "🧾 Stake ROI: mot stake ${"%.2f".format(stake)} · net " +
            "${signed(net)} = ${signed(net * 100 / stake)}% (past journal)"
    }

    // 6) Payoff ratio: gar win taka / gar loss taka
    fun payoffRatio(entries: List<JournalEntry>): String {
        val d = decided(entries)
        val wins = d.filter { it.result == "WIN" }.map { netOf(it) }
        val losses = d.filter { it.result == "LOSS" }.map { abs(netOf(it)) }
        if (wins.size < 3 || losses.size < 3)
            return "⚖ Payoff ratio bujhte kompokkhe 3 win ar 3 loss lagbe"
        val ratio = wins.average() / losses.average()
        return "⚖ Payoff: gar win ${"%.2f".format(wins.average())} · gar loss " +
            "${"%.2f".format(losses.average())} · ratio ${"%.2f".format(ratio)}x" +
            if (ratio < 0.8) " — win chhoto, loss boro; payout/stake kheyal rakho" else ""
    }

    // 7) Outlier dependence: sobcheye boro win/loss mot gross-er koto ongsho
    fun outlierShare(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 8) return "🧨 Outlier check bujhte kompokkhe 8 trade lagbe"
        val wins = d.filter { it.result == "WIN" }.map { netOf(it) }
        val losses = d.filter { it.result == "LOSS" }.map { abs(netOf(it)) }
        if (wins.isEmpty() || losses.isEmpty())
            return "🧨 Outlier check: win ar loss dutai lagbe"
        val winShare = wins.max() * 100 / wins.sum()
        val lossShare = losses.max() * 100 / losses.sum()
        return "🧨 Outlier: boro win mot win-er ${"%.0f".format(winShare)}% · " +
            "boro loss mot loss-er ${"%.0f".format(lossShare)}%" +
            if (winShare >= 40 || lossShare >= 40)
                " — ek trade-ei result ghure jay, stake soman rakho" else " — choriye ache"
    }

    // 8) Stake otha-nama (CV): stake discipline kemon
    fun stakeVariation(entries: List<JournalEntry>): String {
        val stakes = decided(entries).map { it.stake }
            .filter { it > 0 && it.isFinite() }
        if (stakes.size < 8) return "🎛 Stake otha-nama bujhte kompokkhe 8 trade lagbe"
        val mean = stakes.average()
        val sd = sqrt(stakes.sumOf { (it - mean).pow(2) } / stakes.size)
        val cv = if (mean > 0) sd * 100 / mean else 0.0
        return "🎛 Stake otha-nama: gar ${"%.2f".format(mean)} · variation " +
            "${"%.0f".format(cv)}%" + when {
            cv >= 80 -> " — stake khub bodlay, flat stake demo-te test koro"
            cv >= 40 -> " — stake majhari bodlay, kheyal rakho"
            else -> " — stake discipline bhalo"
        }
    }

    // 9) Trimmed net: best ar worst ekta kore bad dile net
    fun trimmedNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 8) return "✂ Trimmed net bujhte kompokkhe 8 trade lagbe"
        val nets = d.map { netOf(it) }.sorted()
        val trimmed = nets.drop(1).dropLast(1).sum()
        val all = nets.sum()
        return "✂ Trimmed net: best+worst bad dile ${signed(trimmed)} " +
            "(sob nile ${signed(all)}) — " +
            if ((trimmed >= 0) == (all >= 0)) "result ek trade-er upor nirbhor na"
            else "ekta boro trade result ultiye dey, sabdhan"
    }

    // 10) Equity positive thaka: cumulative net koy trade-e 0-er upore
    fun equityPositiveShare(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 8) return "🌱 Equity positive share bujhte kompokkhe 8 trade lagbe"
        var cum = 0.0; var positive = 0
        for (e in d) { cum += netOf(e); if (cum > 0) positive++ }
        val pct = positive * 100 / d.size
        return "🌱 Equity positive: $positive/${d.size} trade-er por net " +
            "0-er upore chilo ($pct%)" +
            if (pct < 40) " — beshirbhag somoy niche, age demo-te thik koro" else ""
    }

    // 11) Recovery factor: mot net / sobcheye boro drawdown
    fun recoveryFactor(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 8) return "🛟 Recovery factor bujhte kompokkhe 8 trade lagbe"
        var cum = 0.0; var peak = 0.0; var maxDd = 0.0
        for (e in d) {
            cum += netOf(e)
            if (cum > peak) peak = cum
            maxDd = maxOf(maxDd, peak - cum)
        }
        if (maxDd <= 0) return "🛟 Recovery factor: drawdown nai ekhono (net ${signed(cum)})"
        val factor = cum / maxDd
        return "🛟 Recovery factor: net ${signed(cum)} / boro drawdown " +
            "${"%.2f".format(maxDd)} = ${"%.2f".format(factor)}" + when {
            factor >= 1 -> " — drawdown-er cheye labh beshi"
            factor >= 0 -> " — labh drawdown-er cheye kom"
            else -> " — net loss, stake komiye demo koro"
        }
    }

    // 12) Active din density: koy dine trade, dine gar koyta
    fun activeDayDensity(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 6) return "📆 Active din hisab bujhte kompokkhe 6 trade lagbe"
        val days = d.groupBy { dayKey(it.timestampMs) }
        val spanDays = ((d.last().timestampMs - d.first().timestampMs) / 86400000L + 1)
            .coerceAtLeast(1)
        return "📆 Active din: $spanDays diner moddhe ${days.size} dine trade · " +
            "active dine gar ${"%.1f".format(d.size.toDouble() / days.size)} trade" +
            if (d.size.toDouble() / days.size >= 10)
                " — dine onek trade, overtrade sabdhan" else ""
    }
}
