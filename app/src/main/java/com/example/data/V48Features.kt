package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

/**
 * v4.8 brain strong update — purano delete na, duplicate na.
 * Brain Tools 11: green-day share, loss-day next day, trades
 * since peak, stake after win, expiry/direction switch accuracy,
 * payout-drop accuracy, hour/weekday net rank, asset-class net,
 * break-after-loss replay, cap-stake replay, journal completeness.
 * Shob hisab real journal theke, fake number nai, notun hidden
 * gate nai, direction BUY/SELL/CENTER ager motoi, Sure% cap 65,
 * win guarantee na. Replay mane past journal-e niyom lagale ki
 * hoto — future-e hobei emon guarantee na.
 */
object V48 {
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

    // 1) Green-day share: koto % dine net positive chilo
    fun greenDayShare(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "🟢 Green-day share bujhte kompokkhe 15 trade lagbe"
        val days = d.groupBy { dayKey(it.timestampMs) }.values.toList()
        if (days.size < 5) return "🟢 Green-day share: kompokkhe 5 diner trade lagbe"
        val nets = days.map { day -> day.sumOf { netOf(it) } }
        val green = nets.count { it > 0 }
        val red = nets.count { it < 0 }
        return "🟢 Green-day share: ${days.size} diner moddhe $green din green " +
            "(${(green * 100 / days.size)}%), $red din red · " +
            "green diner gar net ${signed(if (green == 0) 0.0 else nets.filter { it > 0 }.average())} · " +
            "red diner gar net ${signed(if (red == 0) 0.0 else nets.filter { it < 0 }.average())}"
    }

    // 2) Loss-day next day: loss diner porer din ghure daray kina
    fun lossDayNextDay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🌅 Loss-day next day bujhte kompokkhe 20 trade lagbe"
        val days = d.groupBy { dayKey(it.timestampMs) }
            .entries.sortedBy { it.key }
        if (days.size < 6) return "🌅 Loss-day next day: kompokkhe 6 diner trade lagbe"
        val afterLoss = mutableListOf<JournalEntry>()
        val afterWin = mutableListOf<JournalEntry>()
        for (i in 1 until days.size) {
            val prevNet = days[i - 1].value.sumOf { netOf(it) }
            if (prevNet < 0) afterLoss.addAll(days[i].value)
            else if (prevNet > 0) afterWin.addAll(days[i].value)
        }
        if (afterLoss.size < 4 || afterWin.size < 4)
            return "🌅 Loss-day next day: loss din ar win din dutar porer dinei 4ta kore trade lagbe"
        return "🌅 Loss-day next day: loss diner porer dine ${winPct(afterLoss)}% win " +
            "net ${signed(afterLoss.sumOf { netOf(it) })} · win diner porer dine " +
            "${winPct(afterWin)}% win net ${signed(afterWin.sumOf { netOf(it) })}" +
            if (winPct(afterLoss) + 10 < winPct(afterWin))
                " — loss-er porer din revenge trade sabdhan" else ""
    }

    // 3) Trades since peak: equity peak theke koto trade dure acho
    fun tradesSincePeak(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10) return "🏔 Trades since peak bujhte kompokkhe 10 trade lagbe"
        var cum = 0.0; var peak = 0.0; var peakIdx = -1
        d.forEachIndexed { i, e ->
            cum += netOf(e)
            if (cum >= peak) { peak = cum; peakIdx = i }
        }
        val since = d.size - 1 - peakIdx
        return "🏔 Trades since peak: equity peak ${signed(peak)}, " +
            "tarpor $since trade geche, ekhon net ${signed(cum)} " +
            "(peak theke ${signed(cum - peak)})" +
            if (since >= 15) " — onek din peak-e fero ni, stake komao" else ""
    }

    // 4) Stake after win: win-er por stake barale result kemon
    fun stakeAfterWin(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "🎲 Stake after win bujhte kompokkhe 15 trade lagbe"
        val raised = mutableListOf<JournalEntry>()
        val sameOrLess = mutableListOf<JournalEntry>()
        for (i in 1 until d.size) {
            if (d[i - 1].result != "WIN") continue
            if (d[i].stake > d[i - 1].stake * 1.01) raised.add(d[i])
            else sameOrLess.add(d[i])
        }
        if (raised.size < 4 || sameOrLess.size < 4)
            return "🎲 Stake after win: win-er por stake barano ${raised.size}ta · " +
                "same/kom ${sameOrLess.size}ta — dutai 4ta lagbe"
        return "🎲 Stake after win: stake barale ${winPct(raised)}% win " +
            "net ${signed(raised.sumOf { netOf(it) })} (${raised.size}) · " +
            "same/kom rakhle ${winPct(sameOrLess)}% win " +
            "net ${signed(sameOrLess.sumOf { netOf(it) })} (${sameOrLess.size})"
    }

    // 5) Expiry switch accuracy: expiry bodle porer trade kemon
    fun expirySwitchAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "🔀 Expiry switch bujhte kompokkhe 15 trade lagbe"
        val switched = mutableListOf<JournalEntry>()
        val stayed = mutableListOf<JournalEntry>()
        for (i in 1 until d.size) {
            if (d[i].expiryLabel != d[i - 1].expiryLabel) switched.add(d[i])
            else stayed.add(d[i])
        }
        if (switched.size < 4 || stayed.size < 4)
            return "🔀 Expiry switch: bodlano ${switched.size}ta · same ${stayed.size}ta — dutai 4ta lagbe"
        return "🔀 Expiry switch: expiry bodlale ${winPct(switched)}% win " +
            "net ${signed(switched.sumOf { netOf(it) })} · same expiry-te " +
            "${winPct(stayed)}% win net ${signed(stayed.sumOf { netOf(it) })}"
    }

    // 6) Direction switch accuracy: CALL->PUT / PUT->CALL bodlale kemon
    fun directionSwitchAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "↔ Direction switch bujhte kompokkhe 15 trade lagbe"
        fun dir(e: JournalEntry) = when {
            e.signalLabel.contains("CALL", true) ||
                e.signalLabel.contains("BUY", true) -> "UP"
            e.signalLabel.contains("PUT", true) ||
                e.signalLabel.contains("SELL", true) -> "DOWN"
            else -> ""
        }
        val switched = mutableListOf<JournalEntry>()
        val stayed = mutableListOf<JournalEntry>()
        for (i in 1 until d.size) {
            val a = dir(d[i - 1]); val b = dir(d[i])
            if (a.isEmpty() || b.isEmpty()) continue
            if (a != b) switched.add(d[i]) else stayed.add(d[i])
        }
        if (switched.size < 4 || stayed.size < 4)
            return "↔ Direction switch: bodlano ${switched.size}ta · same ${stayed.size}ta — dutai 4ta lagbe"
        return "↔ Direction switch: dik bodlale ${winPct(switched)}% win " +
            "net ${signed(switched.sumOf { netOf(it) })} · same dike " +
            "${winPct(stayed)}% win net ${signed(stayed.sumOf { netOf(it) })}"
    }

    // 7) Payout-drop accuracy: ager cheye payout kom hole trade kemon
    fun payoutDropAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "📉 Payout-drop bujhte kompokkhe 15 trade lagbe"
        val dropped = mutableListOf<JournalEntry>()
        val notDropped = mutableListOf<JournalEntry>()
        for (i in 1 until d.size) {
            if (d[i].payoutPct < d[i - 1].payoutPct - 0.01) dropped.add(d[i])
            else notDropped.add(d[i])
        }
        if (dropped.size < 4 || notDropped.size < 4)
            return "📉 Payout-drop: payout koma ${dropped.size}ta · koma na ${notDropped.size}ta — dutai 4ta lagbe"
        return "📉 Payout-drop: payout kome gele ${winPct(dropped)}% win " +
            "net ${signed(dropped.sumOf { netOf(it) })} · na komle " +
            "${winPct(notDropped)}% win net ${signed(notDropped.sumOf { netOf(it) })} — " +
            "payout kom mane break-even win% beshi lage"
    }

    // 8) Hour net rank: Dubai ghonta onujayi best/worst net
    fun hourNetRank(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "🕐 Hour net rank bujhte kompokkhe 20 trade lagbe"
        val groups = d.groupBy { cal(it.timestampMs).get(Calendar.HOUR_OF_DAY) }
            .filter { it.value.size >= 3 }
        if (groups.size < 2) return "🕐 Hour net rank: 3+ trade-er ghonta 2ta lagbe"
        val nets = groups.mapValues { (_, l) -> l.sumOf { netOf(it) } }
        val best = nets.maxByOrNull { it.value }!!
        val worst = nets.minByOrNull { it.value }!!
        return "🕐 Hour net rank: best ${best.key}:00 Dubai ${signed(best.value)} " +
            "(${groups[best.key]!!.size} trade) · worst ${worst.key}:00 " +
            "${signed(worst.value)} (${groups[worst.key]!!.size} trade) — " +
            "ghonta win ane na, sample chhoto hole vul bujhba"
    }

    // 9) Weekday net rank: soptaher din onujayi best/worst net
    fun weekdayNetRank(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 20) return "📆 Weekday net rank bujhte kompokkhe 20 trade lagbe"
        val names = mapOf(
            Calendar.SUNDAY to "Robi", Calendar.MONDAY to "Som",
            Calendar.TUESDAY to "Mongol", Calendar.WEDNESDAY to "Budh",
            Calendar.THURSDAY to "Brihospoti", Calendar.FRIDAY to "Shukro",
            Calendar.SATURDAY to "Shoni")
        val groups = d.groupBy { cal(it.timestampMs).get(Calendar.DAY_OF_WEEK) }
            .filter { it.value.size >= 3 }
        if (groups.size < 2) return "📆 Weekday net rank: 3+ trade-er din 2ta lagbe"
        val nets = groups.mapValues { (_, l) -> l.sumOf { netOf(it) } }
        val best = nets.maxByOrNull { it.value }!!
        val worst = nets.minByOrNull { it.value }!!
        return "📆 Weekday net rank: best ${names[best.key]} ${signed(best.value)} " +
            "(${groups[best.key]!!.size} trade) · worst ${names[worst.key]} " +
            "${signed(worst.value)} (${groups[worst.key]!!.size} trade)"
    }

    // 10) Asset-class net: crypto / forex / gold-oil-index net alada
    fun assetClassNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "🧺 Asset-class net bujhte kompokkhe 15 trade lagbe"
        fun klass(label: String): String {
            val s = label.uppercase()
            return when {
                listOf("BTC", "ETH", "SOL", "XRP", "ADA", "DOGE", "LTC",
                    "BNB", "DOT", "LINK", "AVAX", "MATIC", "TRX", "TON")
                    .any { s.contains(it) } -> "Crypto"
                listOf("XAU", "GOLD", "XAG", "SILVER", "OIL", "WTI",
                    "BRENT", "US30", "US100", "SPX", "NAS", "DAX")
                    .any { s.contains(it) } -> "Gold/Oil/Index"
                else -> "Forex"
            }
        }
        val groups = d.groupBy { klass(it.assetLabel) }
            .filter { it.value.size >= 3 }
        if (groups.isEmpty())
            return "🧺 Asset-class net: ek class-ei 3ta trade lagbe"
        val parts = groups.entries.sortedByDescending {
            it.value.sumOf { e -> netOf(e) }
        }.map { (name, l) ->
            "$name ${signed(l.sumOf { netOf(it) })} (${l.size}, ${winPct(l)}% win)"
        }
        return "🧺 Asset-class net: " + parts.joinToString(" · ")
    }

    // 11) Break-after-loss replay: loss-er por 30 min biroti niyom
    fun breakAfterLossReplay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "🧘 Break-after-loss replay bujhte kompokkhe 15 trade lagbe"
        var skippedNet = 0.0; var skipped = 0
        var lastLossTs = Long.MIN_VALUE
        for (e in d) {
            val gapMin = (e.timestampMs - lastLossTs) / 60000.0
            if (lastLossTs != Long.MIN_VALUE && gapMin in 0.0..30.0) {
                skippedNet += netOf(e); skipped++
            }
            if (e.result == "LOSS") lastLossTs = e.timestampMs
        }
        val actual = d.sumOf { netOf(it) }
        if (skipped < 3)
            return "🧘 Break-after-loss replay: loss-er 30 min-er moddhe trade ${skipped}ta — 3ta lagbe"
        return "🧘 Break-after-loss replay: loss-er por 30 min biroti nile " +
            "$skipped trade bad jeto, net ${signed(actual - skippedNet)} hoto " +
            "(asol ${signed(actual)}) — past hisab, future guarantee na"
    }

    // 12) Cap-stake replay + journal completeness ek line-e na, alada:
    // stake median-e cap korle net kemon hoto
    fun capStakeReplay(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "🧢 Cap-stake replay bujhte kompokkhe 15 trade lagbe"
        val cap = median(d.map { it.stake }.filter { it > 0 && it.isFinite() })
        if (cap <= 0) return "🧢 Cap-stake replay hisab hobe na"
        val capped = d.sumOf { e ->
            val s = minOf(e.stake, cap)
            if (e.result == "WIN") s * e.payoutPct / 100.0 else -s
        }
        val actual = d.sumOf { netOf(it) }
        val over = d.count { it.stake > cap }
        return "🧢 Cap-stake replay: stake median ${"%.2f".format(cap)}-e cap korle " +
            "net ${signed(capped)} hoto (asol ${signed(actual)}, " +
            "$over trade cap-er upore chilo) — past hisab, future guarantee na"
    }

    // 13) Journal completeness: pending koto, hisab koto bhorosha-joggo
    fun journalCompleteness(entries: List<JournalEntry>): String {
        if (entries.size < 10)
            return "📒 Journal completeness bujhte kompokkhe 10 entry lagbe"
        val pending = entries.count { it.result == "PENDING" }
        val decidedCount = entries.count {
            it.result == "WIN" || it.result == "LOSS"
        }
        val pct = decidedCount * 100 / entries.size
        return "📒 Journal completeness: ${entries.size} entry-r $pct% decided " +
            "($decidedCount), pending $pending" +
            if (pending > 0)
                " — pending gula Win/Loss mark na korle sob hisab ordhek" else
                " — sob mark kora, hisab bhorosha-joggo"
    }
}
