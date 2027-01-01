package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v4.5 brain strong update — purano delete na, duplicate na.
 * Brain Tools 8: exact hour, pair-run position, long-break porer
 * result, CALL/PUT net, price band, screenshot journal, sokal/bikal,
 * streak length, loss clustering, drawdown recover trade, active
 * day streak, stake trend. Shob hisab real journal theke, fake
 * number nai, notun hidden gate nai, direction BUY/SELL/CENTER
 * ager motoi, Sure% cap 65, win guarantee na.
 */
object V45 {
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

    // 1) Exact hour: Dubai time-e kon ghontay win beshi/kom
    fun exactHour(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 16) return "🕐 Exact hour bujhte kompokkhe 16 trade lagbe"
        val byHour = d.groupBy { cal(it.timestampMs).get(Calendar.HOUR_OF_DAY) }
            .filter { it.value.size >= 3 }
        if (byHour.isEmpty()) return "🕐 Exact hour: ek ghontay 3 trade lagbe"
        val best = byHour.maxByOrNull { winPct(it.value) }!!
        val worst = byHour.minByOrNull { winPct(it.value) }!!
        return "🕐 Exact hour (Dubai): best ${best.key}:00 ${winPct(best.value)}% win " +
            "(${best.value.size}) · worst ${worst.key}:00 ${winPct(worst.value)}% " +
            "(${worst.value.size}) — chhoto sample, sure na"
    }

    // 2) Pair-run position: eki pair-e porpor 1st/2nd/3rd+ trade
    fun pairRunPosition(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🔁 Pair-run position bujhte kompokkhe 12 trade lagbe"
        val first = mutableListOf<JournalEntry>()
        val second = mutableListOf<JournalEntry>()
        val thirdPlus = mutableListOf<JournalEntry>()
        var run = 0
        for (i in d.indices) {
            run = if (i > 0 && d[i].assetLabel == d[i - 1].assetLabel) run + 1 else 1
            when { run == 1 -> first; run == 2 -> second; else -> thirdPlus }.add(d[i])
        }
        fun part(name: String, l: List<JournalEntry>) =
            if (l.size >= 3) "$name ${winPct(l)}% (${l.size})" else "$name kom data"
        return "🔁 Eki pair-e porpor: ${part("1st", first)} · " +
            "${part("2nd", second)} · ${part("3rd+", thirdPlus)}" +
            if (thirdPlus.size >= 3 && winPct(thirdPlus) < winPct(first) - 15)
                " — eki pair-e beshi atke thakle kharap hoy" else ""
    }

    // 3) Long break: 1 diner beshi birotir por prothom trade
    fun afterLongBreak(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🌙 Long break bujhte kompokkhe 12 trade lagbe"
        val after = mutableListOf<JournalEntry>()
        val normal = mutableListOf<JournalEntry>()
        for (i in 1 until d.size) {
            val gapH = (d[i].timestampMs - d[i - 1].timestampMs) / 3600000.0
            (if (gapH > 24) after else normal).add(d[i])
        }
        if (after.size < 3)
            return "🌙 Long break: 1 diner beshi birotir por trade ${after.size}bar — 3bar lagbe"
        return "🌙 Long break-er por: ${winPct(after)}% win (${after.size}) · " +
            "normal somoye ${winPct(normal)}% (${normal.size})" +
            if (winPct(after) < winPct(normal) - 15)
                " — birotir por prothom trade demo-te nao" else ""
    }

    // 4) CALL/PUT net: dik onujayi taka hisab, shudhu win% na
    fun callPutNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10) return "↕ CALL/PUT net bujhte kompokkhe 10 trade lagbe"
        val call = d.filter { it.signalLabel.contains("CALL", true) ||
            it.signalLabel.contains("BUY", true) }
        val put = d.filter { it.signalLabel.contains("PUT", true) ||
            it.signalLabel.contains("SELL", true) }
        if (call.size < 3 || put.size < 3)
            return "↕ CALL/PUT net: CALL ${call.size}ta · PUT ${put.size}ta — dutai 3ta lagbe"
        val callNet = call.sumOf { netOf(it) }
        val putNet = put.sumOf { netOf(it) }
        return "↕ CALL net ${signed(callNet)} (${call.size} trade) · " +
            "PUT net ${signed(putNet)} (${put.size} trade)" +
            if (callNet < 0 && putNet > 0) " — CALL dike khoti beshi, sabdhane nao"
            else if (putNet < 0 && callNet > 0) " — PUT dike khoti beshi, sabdhane nao"
            else ""
    }

    // 5) Price band: kom damer pair vs beshi damer pair win%
    fun priceBand(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.price > 0 && it.price.isFinite() }
        if (d.size < 12) return "🏷 Price band bujhte kompokkhe 12 trade lagbe"
        val low = d.filter { it.price < 10 }
        val mid = d.filter { it.price in 10.0..1000.0 }
        val high = d.filter { it.price > 1000 }
        fun part(name: String, l: List<JournalEntry>) =
            if (l.size >= 3) "$name ${winPct(l)}% (${l.size})" else "$name kom data"
        return "🏷 Price band win: ${part("<10 forex", low)} · " +
            "${part("10-1000", mid)} · ${part(">1000 crypto/gold", high)}"
    }

    // 6) Screenshot journal: screenshot rakha trade vs na rakha
    fun screenshotAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10) return "📸 Screenshot journal bujhte kompokkhe 10 trade lagbe"
        val withShot = d.filter { it.screenshotPath.isNotBlank() }
        val without = d.filter { it.screenshotPath.isBlank() }
        if (withShot.size < 3)
            return "📸 Screenshot journal: screenshot rakha trade ${withShot.size}ta — " +
                "3ta hole hisab dekhabe, screenshot rakhle pore bujhte subidha"
        return "📸 Screenshot rakha trade-e ${winPct(withShot)}% win (${withShot.size}) · " +
            "na rakha trade-e ${winPct(without)}% (${without.size})"
    }

    // 7) Sokal vs bikal/rat (Dubai): diner kon ongshe valo
    fun morningEvening(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🌅 Sokal/bikal bujhte kompokkhe 12 trade lagbe"
        val morning = d.filter { cal(it.timestampMs).get(Calendar.HOUR_OF_DAY) in 5..11 }
        val day = d.filter { cal(it.timestampMs).get(Calendar.HOUR_OF_DAY) in 12..17 }
        val evening = d.filter {
            val h = cal(it.timestampMs).get(Calendar.HOUR_OF_DAY); h >= 18 || h < 5
        }
        fun part(name: String, l: List<JournalEntry>) =
            if (l.size >= 3) "$name ${winPct(l)}% (${l.size})" else "$name kom data"
        return "🌅 Diner ongsho (Dubai): ${part("sokal", morning)} · " +
            "${part("dupur-bikal", day)} · ${part("sondha-rat", evening)}"
    }

    // 8) Streak length: gar win streak vs gar loss streak lomba koto
    fun streakLengths(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🔗 Streak length bujhte kompokkhe 12 trade lagbe"
        val winRuns = mutableListOf<Int>(); val lossRuns = mutableListOf<Int>()
        var cur = ""; var len = 0
        for (e in d) {
            if (e.result == cur) len++ else {
                if (len > 0) (if (cur == "WIN") winRuns else lossRuns).add(len)
                cur = e.result; len = 1
            }
        }
        if (len > 0) (if (cur == "WIN") winRuns else lossRuns).add(len)
        if (winRuns.isEmpty() || lossRuns.isEmpty())
            return "🔗 Streak length: win ar loss dutai lagbe hisab-er jonno"
        return "🔗 Streak length: gar win streak ${"%.1f".format(winRuns.average())} " +
            "(boro ${winRuns.max()}) · gar loss streak ${"%.1f".format(lossRuns.average())} " +
            "(boro ${lossRuns.max()})" +
            if (lossRuns.average() > winRuns.average() + 0.5)
                " — loss streak lomba hoy, loss-e thamte shikho" else ""
    }

    // 9) Loss clustering: loss gulo ekshathe joro hoy kina
    fun lossClustering(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🧲 Loss clustering bujhte kompokkhe 12 trade lagbe"
        var lossAfterLoss = 0; var lossTotal = 0
        for (i in 1 until d.size) {
            if (d[i].result == "LOSS") {
                lossTotal++
                if (d[i - 1].result == "LOSS") lossAfterLoss++
            }
        }
        if (lossTotal < 4) return "🧲 Loss clustering: kompokkhe 4ta loss lagbe"
        val pct = lossAfterLoss * 100 / lossTotal
        return "🧲 Loss clustering: loss-er $pct% ager loss-er porei eseche " +
            "($lossAfterLoss/$lossTotal)" +
            if (pct >= 50) " — loss ele porer trade-o loss hoy, 1 loss-e biroti nao" else ""
    }

    // 10) Drawdown recover: boro niche namar por peak-e firte koto trade
    fun drawdownRecoverTrades(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10) return "🪜 Drawdown recover bujhte kompokkhe 10 trade lagbe"
        var cum = 0.0; var peak = 0.0; var peakIdx = -1
        var trough = 0.0; var troughIdx = -1; var worstDd = 0.0
        var recoverIdx = -1
        for (i in d.indices) {
            cum += netOf(d[i])
            if (cum > peak) { peak = cum; peakIdx = i }
            val dd = peak - cum
            if (dd > worstDd) { worstDd = dd; trough = cum; troughIdx = i; recoverIdx = -1 }
            if (troughIdx >= 0 && recoverIdx < 0 && i > troughIdx && cum >= peak)
                recoverIdx = i
        }
        if (worstDd <= 0 || troughIdx < 0)
            return "🪜 Drawdown recover: ekhono boro drawdown hoyni"
        return if (recoverIdx >= 0)
            "🪜 Drawdown recover: sobcheye boro niche ${signed(-worstDd)}, " +
                "peak-e firte ${recoverIdx - troughIdx} trade legechilo"
        else
            "🪜 Drawdown recover: sobcheye boro niche ${signed(-worstDd)}, " +
                "ekhono peak-e fera hoyni (${d.size - 1 - troughIdx} trade geche) — stake komao"
    }

    // 11) Active day streak: porpor koto din journal-e trade ache
    fun activeDayStreak(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.isEmpty()) return "📅 Active day streak: journal-e trade nai"
        val days = d.map { dayKey(it.timestampMs) }.distinct().sorted()
        var best = 1; var run = 1
        for (i in 1 until days.size) {
            // dayKey bochor*1000+dayOfYear, porpor din mane parthokko 1
            // (bochor bodlale hisab alada, tokhon run vange — honest)
            run = if (days[i] - days[i - 1] == 1) run + 1 else 1
            best = maxOf(best, run)
        }
        val today = dayKey(System.currentTimeMillis())
        val yesterday = dayKey(System.currentTimeMillis() - 86400000L)
        val alive = days.last() == today || days.last() == yesterday
        return "📅 Active day: mot ${days.size} din trade · sobcheye lomba " +
            "porpor $best din" +
            if (alive) " · streak ekhono cholche" else " · streak venge geche"
    }

    // 12) Stake trend: prothom ordhek vs sesh ordhek gar stake
    fun stakeTrend(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake > 0 && it.stake.isFinite() }
        if (d.size < 12) return "📊 Stake trend bujhte kompokkhe 12 trade lagbe"
        val half = d.size / 2
        val firstAvg = d.take(half).map { it.stake }.average()
        val lastAvg = d.drop(half).map { it.stake }.average()
        if (firstAvg <= 0) return "📊 Stake trend hisab hobe na"
        val changePct = (lastAvg - firstAvg) * 100 / firstAvg
        return "📊 Stake trend: prothom ordheke gar ${"%.2f".format(firstAvg)} · " +
            "sesh ordheke gar ${"%.2f".format(lastAvg)} " +
            "(${if (changePct >= 0) "+" else ""}${"%.0f".format(changePct)}%)" +
            if (changePct > 50) " — stake druto barche, risk sabdhan" else ""
    }
}
