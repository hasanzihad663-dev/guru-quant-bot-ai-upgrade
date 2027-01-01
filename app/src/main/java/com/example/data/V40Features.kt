package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * v4.0 brain strong update — purano delete na, duplicate na.
 * Journal replay: tomar asol purano trade diyei hisab — kon rule
 * manle net kemon hoto. Fake number nai, notun hidden gate nai,
 * direction BUY/SELL/CENTER ager motoi, Sure% cap 65, win
 * guarantee na. Replay past data, future-e same hobe emon na.
 */
object V40 {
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

    private fun dayKey(ts: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dubai"))
        cal.timeInMillis = ts
        return cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    }

    private fun acc(label: String, list: List<JournalEntry>): String =
        if (list.isEmpty()) "$label: data nai"
        else "$label: ${list.count { it.result == "WIN" }}/${list.size} " +
            "win (${list.count { it.result == "WIN" } * 100 / list.size}%)"

    // 1) Equity peak + ekhon peak theke koto niche (journal cumulative)
    fun equityPeakDrawdown(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.isEmpty()) return "📉 Equity: journal-e decided trade nai"
        var cum = 0.0; var peak = 0.0; var maxDd = 0.0
        for (e in d) {
            cum += netOf(e)
            if (cum > peak) peak = cum
            if (peak - cum > maxDd) maxDd = peak - cum
        }
        val nowDd = peak - cum
        return "📉 Equity: mot net ${signed(cum)} · sorbochcho peak " +
            "${signed(peak)} · ekhon peak theke ${"%.2f".format(nowDd)} " +
            "niche · sobcheye boro drawdown ${"%.2f".format(maxDd)}"
    }

    // 2) Diner prothom trade vs baki trade accuracy
    fun firstTradeAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        val byDay = d.groupBy { dayKey(it.timestampMs) }.values
        if (byDay.size < 3)
            return "🌅 Diner prothom trade accuracy bujhte kompokkhe 3 diner journal lagbe"
        val firsts = byDay.map { it.first() }
        val rest = byDay.flatMap { it.drop(1) }
        return "🌅 " + acc("Diner 1st trade", firsts) + " · " +
            acc("Baki trade", rest)
    }

    // 3) Dine 1-5 number trade vs 6+ number trade (beshi trade-e khoti?)
    fun tradeCountBand(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10)
            return "🔢 Trade-count accuracy bujhte kompokkhe 10 trade lagbe"
        val early = mutableListOf<JournalEntry>()
        val late = mutableListOf<JournalEntry>()
        d.groupBy { dayKey(it.timestampMs) }.values.forEach { day ->
            day.forEachIndexed { i, e -> if (i < 5) early.add(e) else late.add(e) }
        }
        if (late.isEmpty())
            return "🔢 Dine 5-er beshi trade kokhono nao ni — discipline bhalo"
        return "🔢 " + acc("Diner 1-5 trade", early) + " · " +
            acc("6+ trade", late) +
            if (late.count { it.result == "WIN" } * 100 / late.size <
                early.count { it.result == "WIN" } * 100 / early.size - 10)
                " — beshi trade-e win kome, dine limit rakho" else ""
    }

    // 4) Weekend vs weekday accuracy (Dubai din)
    fun weekendAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 6)
            return "🗓 Weekend accuracy bujhte kompokkhe 6 trade lagbe"
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dubai"))
        fun isWeekend(ts: Long): Boolean {
            cal.timeInMillis = ts
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
        }
        return "🗓 " + acc("Weekend", d.filter { isWeekend(it.timestampMs) }) +
            " · " + acc("Weekday", d.filter { !isWeekend(it.timestampMs) }) +
            " (weekend-e OTC price alada hote pare)"
    }

    /** Replay helper: rule manle net, na manle net — past journal diye. */
    private fun replayText(label: String, kept: List<JournalEntry>,
                           all: List<JournalEntry>): String {
        val keptNet = kept.sumOf { netOf(it) }
        val allNet = all.sumOf { netOf(it) }
        val diff = keptNet - allNet
        return "$label: ${kept.size}/${all.size} trade nile net " +
            "${signed(keptNet)} (sob nile ${signed(allNet)}) — " +
            when {
                kept.size == all.size -> "rule-e kono trade bad porto na"
                diff > 0 -> "past-e ${signed(diff)} bhalo hoto"
                diff < 0 -> "past-e ${signed(diff)} kharap hoto"
                else -> "past-e same hoto"
            } + "; past replay, future guarantee na"
    }

    // 5) Replay: dine 2 loss holei stop
    fun stopAfterLossReplay(entries: List<JournalEntry>, maxLoss: Int = 2): String {
        val d = decided(entries)
        if (d.size < 5) return "🛑 Stop-rule replay bujhte kompokkhe 5 trade lagbe"
        val kept = mutableListOf<JournalEntry>()
        d.groupBy { dayKey(it.timestampMs) }.values.forEach { day ->
            var losses = 0
            for (e in day) {
                if (losses >= maxLoss) break
                kept.add(e)
                if (e.result == "LOSS") losses++
            }
        }
        return replayText("🛑 Dine $maxLoss loss-e stop rule", kept, d)
    }

    // 6) Replay: dine 3 win holei stop (profit lock)
    fun stopAfterWinReplay(entries: List<JournalEntry>, maxWin: Int = 3): String {
        val d = decided(entries)
        if (d.size < 5) return "🔒 Profit-lock replay bujhte kompokkhe 5 trade lagbe"
        val kept = mutableListOf<JournalEntry>()
        d.groupBy { dayKey(it.timestampMs) }.values.forEach { day ->
            var wins = 0
            for (e in day) {
                if (wins >= maxWin) break
                kept.add(e)
                if (e.result == "WIN") wins++
            }
        }
        return replayText("🔒 Dine $maxWin win-e stop rule", kept, d)
    }

    // 7) Replay: dine sorbochcho 5 trade
    fun maxTradesReplay(entries: List<JournalEntry>, maxPerDay: Int = 5): String {
        val d = decided(entries)
        if (d.size < 5) return "✋ Max-trade replay bujhte kompokkhe 5 trade lagbe"
        val kept = d.groupBy { dayKey(it.timestampMs) }.values
            .flatMap { it.take(maxPerDay) }
        return replayText("✋ Dine max $maxPerDay trade rule", kept, d)
    }

    // 8) Replay: shudhu payout 80%+ trade
    fun payoutOnlyReplay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 5) return "💎 Payout-rule replay bujhte kompokkhe 5 trade lagbe"
        return replayText("💎 Shudhu payout 80%+ rule",
            d.filter { it.payoutPct >= 80 }, d)
    }

    // 9) Replay: shudhu Sure 62%+ signal
    fun sureOnlyReplay(entries: List<JournalEntry>, minSure: Int = 62): String {
        val d = decided(entries)
        if (d.size < 5) return "🎯 Sure-rule replay bujhte kompokkhe 5 trade lagbe"
        return replayText("🎯 Shudhu Sure $minSure%+ rule",
            d.filter { it.confidencePct >= minSure }, d)
    }

    // 10) Flat stake simulation: sob stake median hole net kemon hoto
    fun flatStakeSim(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 5) return "⚖ Flat-stake hisab bujhte kompokkhe 5 trade lagbe"
        val stakes = d.map { it.stake }.sorted()
        val median = stakes[stakes.size / 2]
        if (median <= 0) return "⚖ Flat-stake hisab hobe na"
        val flatNet = d.sumOf {
            if (it.result == "WIN") median * it.payoutPct / 100.0 else -median
        }
        val actual = d.sumOf { netOf(it) }
        return "⚖ Sob stake ${"%.2f".format(median)} flat hole net " +
            "${signed(flatNet)} (asol ${signed(actual)}) — " +
            if (flatNet > actual) "stake otha-nama khoti koreche"
            else "stake bodlano past-e khoti kore ni"
    }

    // 11) Profit per active hour (prothom theke sesh trade span)
    fun profitPerHour(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 5) return "⏱ Profit/hour bujhte kompokkhe 5 trade lagbe"
        val spanH = (d.last().timestampMs - d.first().timestampMs) / 3600000.0
        if (spanH <= 0) return "⏱ Profit/hour hisab hobe na"
        val net = d.sumOf { netOf(it) }
        return "⏱ Mot net ${signed(net)} · journal span " +
            "${"%.1f".format(spanH)} ghonta · ghontay gar " +
            "${signed(net / spanH)} (span-e birotio ache)"
    }

    // 12) Daily net stability: gar din net / din net-er otha-nama
    fun dailyStability(entries: List<JournalEntry>): String {
        val d = decided(entries)
        val byDay = d.groupBy { dayKey(it.timestampMs) }.values
            .map { day -> day.sumOf { netOf(it) } }
        if (byDay.size < 3)
            return "📊 Daily stability bujhte kompokkhe 3 diner journal lagbe"
        val mean = byDay.average()
        val sd = sqrt(byDay.sumOf { (it - mean).pow(2) } / byDay.size)
        if (sd <= 0) return "📊 Protidin net ek-i rokom — khub stable"
        val ratio = mean / sd
        val label = when {
            ratio >= 0.5 -> "stable bhalo"
            ratio >= 0 -> "motamuti, otha-nama ache"
            else -> "gar-e loss, age demo-te thik koro"
        }
        return "📊 Daily stability: gar din net ${signed(mean)} · " +
            "otha-nama ${"%.2f".format(sd)} · ratio " +
            "${"%.2f".format(ratio)} — $label"
    }

    // 13) Risk of ruin estimate: balance, stake, journal win% + gar payout
    fun riskOfRuin(entries: List<JournalEntry>, balance: Double,
                   stake: Double): String {
        val d = decided(entries)
        if (d.size < 20)
            return "☠ Risk-of-ruin hisab: kompokkhe 20 decided trade lagbe"
        if (!balance.isFinite() || !stake.isFinite() ||
            balance <= 0 || stake <= 0)
            return "☠ Risk-of-ruin: balance ar stake dao"
        val units = balance / stake
        if (units < 1) return "☠ Stake balance-er cheye boro — ek loss-ei sesh"
        val winP = d.count { it.result == "WIN" }.toDouble() / d.size
        val avgPayout = d.map { it.payoutPct }.average() / 100.0
        // Proti trade expected value (stake unit-e)
        val ev = winP * avgPayout - (1 - winP)
        if (ev <= 0)
            return "☠ Journal hisabe proti trade gar-e loss (EV " +
                "${"%.3f".format(ev)}x stake) — emon cholle balance " +
                "sesher risk beshi, stake komao/demo koro"
        // Approx: ((1-edge)/(1+edge))^units dhoroner estimate
        val edge = ev.coerceIn(0.001, 0.9)
        val ruin = ((1 - edge) / (1 + edge)).pow(units) * 100
        return "☠ Risk-of-ruin estimate: balance-e ${units.toInt()} stake " +
            "unit, journal EV +${"%.3f".format(ev)}x — sesh howar " +
            "sombhabona motamuti ${"%.1f".format(ruin.coerceIn(0.0, 100.0))}% " +
            "(estimate, guarantee na)"
    }
}
