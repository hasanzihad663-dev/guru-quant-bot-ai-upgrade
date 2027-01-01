package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v4.9 brain strong update — purano delete na, duplicate na.
 * Brain Tools 12: revenge-stake replay, only-best-pair replay,
 * skip-worst-hour replay, rest-day accuracy, recovery days,
 * hour-density accuracy, pair+expiry net rank, OTC-weekend net,
 * stake-escalation run, same-pair flip accuracy, quick-after-win
 * accuracy, current Sure% vs journal, current payout vs journal.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Replay/hindsight mane past journal-e niyom
 * lagale ki hoto — future-e hobei emon guarantee na.
 */
object V49 {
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
    private fun dir(e: JournalEntry) = when {
        e.signalLabel.contains("CALL", true) ||
            e.signalLabel.contains("BUY", true) -> "UP"
        e.signalLabel.contains("PUT", true) ||
            e.signalLabel.contains("SELL", true) -> "DOWN"
        else -> ""
    }

    // 1) Revenge-stake replay: loss-er por stake na barale net kemon hoto
    fun revengeStakeReplay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "😤 Revenge-stake replay bujhte kompokkhe 15 trade lagbe"
        var replayNet = 0.0; var capped = 0
        for (i in d.indices) {
            val e = d[i]
            val stake = if (i > 0 && d[i - 1].result == "LOSS" &&
                e.stake > d[i - 1].stake) {
                capped++; d[i - 1].stake
            } else e.stake
            replayNet += if (e.result == "WIN") stake * e.payoutPct / 100.0 else -stake
        }
        val actual = d.sumOf { netOf(it) }
        if (capped < 3)
            return "😤 Revenge-stake replay: loss-er por stake barano ${capped}ta — 3ta lagbe"
        return "😤 Revenge-stake replay: loss-er por stake na barale net " +
            "${signed(replayNet)} hoto (asol ${signed(actual)}, " +
            "$capped trade-e stake barano chilo) — past hisab, future guarantee na"
    }

    // 2) Only-best-pair replay: shudhu best pair trade korle (hindsight)
    fun onlyBestPairReplay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🎯 Only-best-pair replay bujhte kompokkhe 20 trade lagbe"
        val groups = d.groupBy { it.assetLabel }.filter { it.value.size >= 5 }
        if (groups.size < 2) return "🎯 Only-best-pair replay: 5+ trade-er pair 2ta lagbe"
        val best = groups.maxByOrNull { (_, l) -> l.sumOf { netOf(it) } }!!
        val actual = d.sumOf { netOf(it) }
        return "🎯 Only-best-pair replay: shudhu ${best.key} trade korle net " +
            "${signed(best.value.sumOf { netOf(it) })} hoto " +
            "(${best.value.size} trade, asol sob mile ${signed(actual)}) — " +
            "hindsight hisab, best pair age theke jana jay na"
    }

    // 3) Skip-worst-hour replay: worst ghonta bad dile (hindsight)
    fun skipWorstHourReplay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "⏰ Skip-worst-hour replay bujhte kompokkhe 20 trade lagbe"
        val groups = d.groupBy { cal(it.timestampMs).get(Calendar.HOUR_OF_DAY) }
            .filter { it.value.size >= 4 }
        if (groups.size < 2) return "⏰ Skip-worst-hour replay: 4+ trade-er ghonta 2ta lagbe"
        val worst = groups.minByOrNull { (_, l) -> l.sumOf { netOf(it) } }!!
        val actual = d.sumOf { netOf(it) }
        val worstNet = worst.value.sumOf { netOf(it) }
        return "⏰ Skip-worst-hour replay: ${worst.key}:00 Dubai ghonta bad dile net " +
            "${signed(actual - worstNet)} hoto (asol ${signed(actual)}, " +
            "oi ghontay ${worst.value.size} trade ${signed(worstNet)}) — " +
            "hindsight hisab, future guarantee na"
    }

    // 4) Rest-day accuracy: biroti diner porer din vs por por din
    fun restDayAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🌴 Rest-day bujhte kompokkhe 20 trade lagbe"
        val days = d.groupBy { dayKey(it.timestampMs) }
            .entries.sortedBy { it.key }
        if (days.size < 6) return "🌴 Rest-day: kompokkhe 6 diner trade lagbe"
        val afterRest = mutableListOf<JournalEntry>()
        val consecutive = mutableListOf<JournalEntry>()
        for (i in 1 until days.size) {
            // dayKey year*1000+dayOfYear — bochor bodlale gap boro dekhabe,
            // tai timestamp diye diner parthokko hisab kori
            val gapDays = (days[i].value.first().timestampMs -
                days[i - 1].value.first().timestampMs) / 86400000.0
            if (gapDays >= 1.8) afterRest.addAll(days[i].value)
            else consecutive.addAll(days[i].value)
        }
        if (afterRest.size < 4 || consecutive.size < 4)
            return "🌴 Rest-day: birotir por ${afterRest.size}ta · por por din " +
                "${consecutive.size}ta trade — dutai 4ta lagbe"
        return "🌴 Rest-day: birotir porer dine ${winPct(afterRest)}% win " +
            "net ${signed(afterRest.sumOf { netOf(it) })} · por por dine " +
            "${winPct(consecutive)}% win net ${signed(consecutive.sumOf { netOf(it) })}"
    }

    // 5) Recovery days: equity peak theke neme abar peak-e firte gar din
    fun recoveryDaysAvg(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🧗 Recovery days bujhte kompokkhe 20 trade lagbe"
        var cum = 0.0; var peak = 0.0
        var peakTs = d.first().timestampMs; var underwater = false
        val recoveries = mutableListOf<Double>()
        for (e in d) {
            cum += netOf(e)
            if (cum >= peak) {
                if (underwater) {
                    recoveries.add((e.timestampMs - peakTs) / 86400000.0)
                    underwater = false
                }
                peak = cum; peakTs = e.timestampMs
            } else underwater = true
        }
        if (recoveries.isEmpty())
            return "🧗 Recovery days: ekhono peak theke neme abar fire ashar record nai" +
                if (underwater) " — ekhon peak-er niche acho" else ""
        return "🧗 Recovery days: peak theke neme abar firte gar " +
            "${"%.1f".format(recoveries.average())} din legeche " +
            "(${recoveries.size} bar, sobcheye lomba " +
            "${"%.1f".format(recoveries.max())} din)" +
            if (underwater) " · ekhon abar peak-er niche" else ""
    }

    // 6) Hour-density accuracy: ek ghontay ghono trade vs halka ghonta
    fun hourDensityAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🔥 Hour-density bujhte kompokkhe 20 trade lagbe"
        val dense = mutableListOf<JournalEntry>()
        val light = mutableListOf<JournalEntry>()
        d.groupBy { dayKey(it.timestampMs) * 100 +
            cal(it.timestampMs).get(Calendar.HOUR_OF_DAY) }
            .values.forEach { hour ->
                if (hour.size >= 4) dense.addAll(hour) else light.addAll(hour)
            }
        if (dense.size < 4 || light.size < 4)
            return "🔥 Hour-density: ghono ghontay ${dense.size}ta · halka ghontay " +
                "${light.size}ta trade — dutai 4ta lagbe"
        return "🔥 Hour-density: ek ghontay 4+ trade-e ${winPct(dense)}% win " +
            "net ${signed(dense.sumOf { netOf(it) })} · halka ghontay " +
            "${winPct(light)}% win net ${signed(light.sumOf { netOf(it) })}" +
            if (winPct(dense) + 10 < winPct(light))
                " — ghono trade-e result kharap, biroti nao" else ""
    }

    // 7) Pair+expiry net rank: kon pair+expiry combo net-e best/worst
    fun pairExpiryNetRank(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🧩 Pair+expiry net bujhte kompokkhe 20 trade lagbe"
        val groups = d.groupBy { "${it.assetLabel} ${it.expiryLabel}" }
            .filter { it.value.size >= 4 }
        if (groups.size < 2) return "🧩 Pair+expiry net: 4+ trade-er combo 2ta lagbe"
        val nets = groups.mapValues { (_, l) -> l.sumOf { netOf(it) } }
        val best = nets.maxByOrNull { it.value }!!
        val worst = nets.minByOrNull { it.value }!!
        return "🧩 Pair+expiry net: best ${best.key} ${signed(best.value)} " +
            "(${groups[best.key]!!.size} trade) · worst ${worst.key} " +
            "${signed(worst.value)} (${groups[worst.key]!!.size} trade) — " +
            "sample chhoto hole vul bujhba"
    }

    // 8) OTC-weekend net: weekend OTC vs baki sob
    fun otcWeekendNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "🌙 OTC-weekend net bujhte kompokkhe 15 trade lagbe"
        fun isWeekend(ts: Long): Boolean {
            val dow = cal(ts).get(Calendar.DAY_OF_WEEK)
            return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
        }
        val otcWeekend = d.filter { it.isOtc && isWeekend(it.timestampMs) }
        val rest = d.filterNot { it.isOtc && isWeekend(it.timestampMs) }
        if (otcWeekend.size < 4 || rest.size < 4)
            return "🌙 OTC-weekend net: weekend OTC ${otcWeekend.size}ta · baki " +
                "${rest.size}ta trade — dutai 4ta lagbe"
        return "🌙 OTC-weekend net: weekend OTC-te ${winPct(otcWeekend)}% win " +
            "net ${signed(otcWeekend.sumOf { netOf(it) })} · bakite " +
            "${winPct(rest)}% win net ${signed(rest.sumOf { netOf(it) })} — " +
            "weekend OTC price Quotex-er nijer, external data theke alada hote pare"
    }

    // 9) Stake-escalation run: por por 2 bar stake baranor porer trade
    fun stakeEscalationRun(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "📈 Stake-escalation bujhte kompokkhe 20 trade lagbe"
        val afterEscalation = mutableListOf<JournalEntry>()
        val other = mutableListOf<JournalEntry>()
        for (i in d.indices) {
            val escalated = i >= 2 &&
                d[i - 1].stake > d[i - 2].stake * 1.01 &&
                d[i].stake > d[i - 1].stake * 1.01
            if (escalated) afterEscalation.add(d[i]) else other.add(d[i])
        }
        if (afterEscalation.size < 4 || other.size < 4)
            return "📈 Stake-escalation: por por stake barano trade " +
                "${afterEscalation.size}ta — 4ta lagbe"
        return "📈 Stake-escalation: por por 2 bar stake barale ${winPct(afterEscalation)}% win " +
            "net ${signed(afterEscalation.sumOf { netOf(it) })} " +
            "(${afterEscalation.size}) · bakite ${winPct(other)}% win " +
            "net ${signed(other.sumOf { netOf(it) })}"
    }

    // 10) Same-pair flip accuracy: ek pair-ei dik bodlale vs same dik
    fun samePairFlipAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "🔄 Same-pair flip bujhte kompokkhe 15 trade lagbe"
        val flipped = mutableListOf<JournalEntry>()
        val sameDir = mutableListOf<JournalEntry>()
        for (i in 1 until d.size) {
            if (d[i].assetLabel != d[i - 1].assetLabel) continue
            val a = dir(d[i - 1]); val b = dir(d[i])
            if (a.isEmpty() || b.isEmpty()) continue
            if (a != b) flipped.add(d[i]) else sameDir.add(d[i])
        }
        if (flipped.size < 4 || sameDir.size < 4)
            return "🔄 Same-pair flip: ek pair-e dik bodlano ${flipped.size}ta · " +
                "same dik ${sameDir.size}ta — dutai 4ta lagbe"
        return "🔄 Same-pair flip: ek pair-e dik bodlale ${winPct(flipped)}% win " +
            "net ${signed(flipped.sumOf { netOf(it) })} · same dike " +
            "${winPct(sameDir)}% win net ${signed(sameDir.sumOf { netOf(it) })}"
    }

    // 11) Quick-after-win accuracy: win-er 5 min-er moddhe abar trade
    fun quickAfterWinAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "⚡ Quick-after-win bujhte kompokkhe 15 trade lagbe"
        val quick = mutableListOf<JournalEntry>()
        val slow = mutableListOf<JournalEntry>()
        for (i in 1 until d.size) {
            if (d[i - 1].result != "WIN") continue
            val gapMin = (d[i].timestampMs - d[i - 1].timestampMs) / 60000.0
            if (gapMin in 0.0..5.0) quick.add(d[i]) else slow.add(d[i])
        }
        if (quick.size < 4 || slow.size < 4)
            return "⚡ Quick-after-win: win-er 5 min-e trade ${quick.size}ta · " +
                "pore ${slow.size}ta — dutai 4ta lagbe"
        return "⚡ Quick-after-win: win-er 5 min-er moddhe trade-e ${winPct(quick)}% win " +
            "net ${signed(quick.sumOf { netOf(it) })} · deri kore " +
            "${winPct(slow)}% win net ${signed(slow.sumOf { netOf(it) })}"
    }

    // 12) Current Sure% vs journal: ekhonkar Sure% win-trade median-er kothay
    fun confidenceNowVsJournal(entries: List<JournalEntry>,
                               currentSurePct: Int): String {
        val d = decided(entries)
        if (d.size < 15)
            return "🎚 Sure% vs journal bujhte kompokkhe 15 trade lagbe"
        val winMedian = median(d.filter { it.result == "WIN" }
            .map { it.confidencePct.toDouble() })
        val lossMedian = median(d.filter { it.result == "LOSS" }
            .map { it.confidencePct.toDouble() })
        if (winMedian <= 0 || lossMedian <= 0)
            return "🎚 Sure% vs journal: win ar loss dutai lagbe"
        return "🎚 Sure% vs journal: ekhon $currentSurePct% · tomar win trade-er " +
            "median Sure% ${"%.0f".format(winMedian)}% · loss trade-er " +
            "${"%.0f".format(lossMedian)}% — Sure% estimate, guarantee na"
    }

    // 13) Current payout vs journal: ekhonkar payout win median-er kothay
    fun payoutNowVsJournal(entries: List<JournalEntry>,
                           currentPayoutPct: Double): String {
        val d = decided(entries)
        if (d.size < 15)
            return "💸 Payout vs journal bujhte kompokkhe 15 trade lagbe"
        if (!currentPayoutPct.isFinite() || currentPayoutPct <= 0)
            return "💸 Payout vs journal: ekhonkar payout thik nai"
        val winMedian = median(d.filter { it.result == "WIN" }
            .map { it.payoutPct }.filter { it.isFinite() && it > 0 })
        val allMedian = median(d.map { it.payoutPct }
            .filter { it.isFinite() && it > 0 })
        if (winMedian <= 0 || allMedian <= 0)
            return "💸 Payout vs journal: win trade lagbe"
        val breakeven = 10000.0 / (100.0 + currentPayoutPct)
        return "💸 Payout vs journal: ekhon ${"%.0f".format(currentPayoutPct)}% " +
            "(break-even win ${"%.1f".format(breakeven)}% lage) · tomar win " +
            "trade-er median payout ${"%.0f".format(winMedian)}% · sob trade-er " +
            "${"%.0f".format(allMedian)}%"
    }
}
