package com.example.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * v4.4 brain strong update — purano delete na, duplicate na.
 * Brain Tools 7: equity slope, pair/direction switch accuracy,
 * minute bucket, stake size split, Sure spread, worst run,
 * stake-change accuracy, gap bucket, volume-win correlation,
 * drawdown now, wins needed next 10. Shob hisab real journal
 * theke, fake number nai, notun hidden gate nai, direction
 * BUY/SELL/CENTER ager motoi, Sure% cap 65, win guarantee na.
 */
object V44 {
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

    // 1) Equity slope: proti 10 trade-e net trend koto
    fun equitySlope(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 10) return "📈 Equity slope bujhte kompokkhe 10 trade lagbe"
        var cum = 0.0
        val ys = d.map { cum += netOf(it); cum }
        val xs = ys.indices.map { it.toDouble() }
        val mx = xs.average(); val my = ys.average()
        val den = xs.sumOf { (it - mx) * (it - mx) }
        if (den <= 0) return "📈 Equity slope hisab hobe na"
        val per10 = xs.indices.sumOf { (xs[it] - mx) * (ys[it] - my) } / den * 10
        return "📈 Equity slope: proti 10 trade-e net trend ${signed(per10)}" +
            if (per10 < 0) " — niche namche, demo-te fire jao" else " — uporer dike"
    }

    // 2) Pair switch accuracy: eki pair vs pair bodle trade
    fun pairSwitchAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🔀 Pair switch bujhte kompokkhe 12 trade lagbe"
        val same = mutableListOf<JournalEntry>(); val switched = mutableListOf<JournalEntry>()
        for (i in 1 until d.size)
            (if (d[i].assetLabel == d[i - 1].assetLabel) same else switched).add(d[i])
        if (same.size < 3 || switched.size < 3)
            return "🔀 Pair switch: eki pair ${same.size}bar · bodle ${switched.size}bar — dutai 3bar lagbe"
        return "🔀 Pair switch: eki pair-e ${winPct(same)}% win (${same.size}) · " +
            "pair bodle ${winPct(switched)}% (${switched.size})" +
            if (winPct(switched) < winPct(same) - 15) " — pair ghono ghono bodlale kharap hoy" else ""
    }

    // 3) Direction repeat accuracy: eki dik vs dik ultale
    fun directionRepeatAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🧭 Direction repeat bujhte kompokkhe 12 trade lagbe"
        val same = mutableListOf<JournalEntry>(); val flipped = mutableListOf<JournalEntry>()
        for (i in 1 until d.size)
            (if (d[i].signalLabel == d[i - 1].signalLabel) same else flipped).add(d[i])
        if (same.size < 3 || flipped.size < 3)
            return "🧭 Direction repeat: eki dik ${same.size}bar · ultano ${flipped.size}bar — dutai 3bar lagbe"
        return "🧭 Direction repeat: eki dike ${winPct(same)}% win (${same.size}) · " +
            "dik ultale ${winPct(flipped)}% (${flipped.size})"
    }

    // 4) Minute bucket: ghontar kon ongshe win beshi (Dubai)
    fun minuteBucket(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 16) return "⏱ Minute bucket bujhte kompokkhe 16 trade lagbe"
        val buckets = d.groupBy { cal(it.timestampMs).get(Calendar.MINUTE) / 15 }
            .filter { it.value.size >= 4 }
        if (buckets.isEmpty()) return "⏱ Minute bucket: ek bucket-e 4 trade lagbe"
        val best = buckets.maxByOrNull { winPct(it.value) }!!
        val worst = buckets.minByOrNull { winPct(it.value) }!!
        fun label(b: Int) = ":${"%02d".format(b * 15)}-: ${"%02d".format(b * 15 + 14)}".replace(" ", "")
        return "⏱ Minute bucket (Dubai): best ${label(best.key)} ${winPct(best.value)}% win · " +
            "worst ${label(worst.key)} ${winPct(worst.value)}% — chhoto sample, sure na"
    }

    // 5) Stake size split: chhoto stake vs boro stake win%
    fun stakeSizeSplit(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake > 0 && it.stake.isFinite() }
        if (d.size < 12) return "⚖ Stake size split bujhte kompokkhe 12 trade lagbe"
        val median = d.map { it.stake }.sorted()[d.size / 2]
        val small = d.filter { it.stake <= median }
        val big = d.filter { it.stake > median }
        if (big.size < 3) return "⚖ Stake size split: boro stake-er trade 3ta lagbe"
        return "⚖ Stake split: chhoto stake-e ${winPct(small)}% win (${small.size}) · " +
            "boro stake-e ${winPct(big)}% (${big.size})" +
            if (winPct(big) < winPct(small) - 15) " — boro stake-e monojog kome, stake soman rakho" else ""
    }

    // 6) Sure spread: Sure% kotota chorano, khub soru hole signal ekrokom
    fun confidenceSpread(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.confidencePct in 1..100 }
        if (d.size < 10) return "🎚 Sure spread bujhte kompokkhe 10 trade lagbe"
        val vals = d.map { it.confidencePct.toDouble() }
        val mean = vals.average()
        val sd = sqrt(vals.sumOf { (it - mean) * (it - mean) } / vals.size)
        return "🎚 Sure spread: gar ${"%.0f".format(mean)}% · chorano ±${"%.1f".format(sd)} · " +
            "range ${vals.min().toInt()}-${vals.max().toInt()}%" +
            if (sd < 2) " — Sure pray ek-i, threshold diye alada kora jay na" else ""
    }

    // 7) Worst run net: porpor loss-e sobcheye boro khoti ekbare
    fun worstRunNet(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 8) return "🕳 Worst run bujhte kompokkhe 8 trade lagbe"
        var run = 0.0; var worst = 0.0; var worstLen = 0; var len = 0
        for (e in d) {
            if (e.result == "LOSS") { run += netOf(e); len++
                if (run < worst) { worst = run; worstLen = len } }
            else { run = 0.0; len = 0 }
        }
        if (worst == 0.0) return "🕳 Worst run: ekhono loss run nai"
        return "🕳 Worst loss run: $worstLen trade-e net ${signed(worst)} — " +
            "emon run abar ele thamte hobe, age theke limit rakho"
    }

    // 8) Stake-change accuracy: stake barale/komale porer result
    fun stakeChangeAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries).filter { it.stake > 0 && it.stake.isFinite() }
        if (d.size < 12) return "🎲 Stake-change bujhte kompokkhe 12 trade lagbe"
        val up = mutableListOf<JournalEntry>(); val sameDown = mutableListOf<JournalEntry>()
        for (i in 1 until d.size)
            (if (d[i].stake > d[i - 1].stake * 1.05) up else sameDown).add(d[i])
        if (up.size < 3 || sameDown.size < 3)
            return "🎲 Stake-change: stake bariye ${up.size}bar · soman/komiye ${sameDown.size}bar — dutai 3bar lagbe"
        return "🎲 Stake-change: stake bariye ${winPct(up)}% win (${up.size}) · " +
            "soman/komiye ${winPct(sameDown)}% (${sameDown.size})" +
            if (winPct(up) < winPct(sameDown) - 15) " — stake baralei haro, barano bondho koro" else ""
    }

    // 9) Gap bucket accuracy: biroti onujayi win%
    fun gapBucketAccuracy(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 12) return "🕰 Gap bucket bujhte kompokkhe 12 trade lagbe"
        val fast = mutableListOf<JournalEntry>(); val mid = mutableListOf<JournalEntry>()
        val slow = mutableListOf<JournalEntry>()
        for (i in 1 until d.size) {
            val gapMin = (d[i].timestampMs - d[i - 1].timestampMs) / 60000.0
            if (gapMin < 0 || gapMin > 1440) continue
            when { gapMin < 2 -> fast; gapMin <= 10 -> mid; else -> slow }.add(d[i])
        }
        fun part(name: String, l: List<JournalEntry>) =
            if (l.size >= 3) "$name ${winPct(l)}% (${l.size})" else "$name kom data"
        return "🕰 Biroti onujayi win: ${part("<2min", fast)} · ${part("2-10min", mid)} · ${part(">10min", slow)}"
    }

    // 10) Volume-win correlation: dine beshi trade dile win kome kina
    fun volumeWinCorrelation(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 15) return "📦 Volume-win bujhte kompokkhe 15 trade lagbe"
        val byDay = d.groupBy {
            val c = cal(it.timestampMs)
            c.get(Calendar.YEAR) * 1000 + c.get(Calendar.DAY_OF_YEAR)
        }.values.filter { it.size >= 2 }
        if (byDay.size < 4) return "📦 Volume-win: kompokkhe 4 diner journal lagbe"
        val x = byDay.map { it.size.toDouble() }
        val y = byDay.map { winPct(it).toDouble() }
        val mx = x.average(); val my = y.average()
        val den = sqrt(x.sumOf { (it - mx) * (it - mx) } * y.sumOf { (it - my) * (it - my) })
        if (den <= 0) return "📦 Volume-win correlation hisab hobe na"
        val r = x.indices.sumOf { (x[it] - mx) * (y[it] - my) } / den
        return "📦 Volume-win correlation ${"%.2f".format(r)} — " + when {
            r <= -0.3 -> "beshi trade-er dine win kome, dine limit rakho"
            r >= 0.3 -> "beshi trade-er dine win bare, tobu overtrade sabdhan"
            else -> "trade songkhya diye win bojha jay na"
        }
    }

    // 11) Drawdown now: peak theke ekhon koto niche (taka + % of peak gain)
    fun drawdownNow(entries: List<JournalEntry>): String {
        val d = decided(entries)
        if (d.size < 8) return "📉 Drawdown bujhte kompokkhe 8 trade lagbe"
        var cum = 0.0; var peak = 0.0
        for (e in d) { cum += netOf(e); peak = maxOf(peak, cum) }
        val dd = peak - cum
        if (dd <= 0) return "📉 Drawdown: ekhon peak-ei acho (net ${signed(cum)})"
        val pct = if (peak > 0) " · peak gain-er ${"%.0f".format(dd * 100 / peak)}%" else ""
        return "📉 Drawdown ekhon: peak theke ${signed(-dd)} niche$pct · net ${signed(cum)}" +
            if (peak > 0 && dd >= peak * 0.5) " — ordhek gain geche, stake komao" else ""
    }

    // 12) Wins needed next 10: payout onujayi break-even-e koto win lagbe
    fun winsNeededNext10(entries: List<JournalEntry>, payoutPct: Double): String {
        val p = if (payoutPct.isFinite() && payoutPct > 0) payoutPct else 80.0
        val neededRate = 100.0 / (1 + p / 100.0)
        val wins = kotlin.math.ceil(neededRate / 10).toInt().coerceIn(0, 10)
        val d = decided(entries)
        val mine = if (d.isEmpty()) "journal-e ekhono trade nai"
            else "tomar ekhonkar win ${winPct(d)}% (${d.size} trade)"
        return "🎯 Porer 10 trade-e break-even: payout ${p.toInt()}% hole kompokkhe " +
            "$wins win lagbe (${"%.0f".format(neededRate)}% rate) · $mine — guarantee na"
    }
}
