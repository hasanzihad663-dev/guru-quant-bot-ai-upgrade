package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.pow

/**
 * v8.9 GOLDX Tools — GOLDX screenshot-er feature gula Quotex-e
 * jeta sotti kora jay shudhu setai, honest label shoho:
 *  - Auto scan (v9.2 robot sorano): candle close-e nije nije
 *    scan + lock signal + alert + journal, sobsomoy ON.
 *    Quotex-e AUTO TRADE hobe na (official API nai,
 *    password/auto-click na) — Buy/Sell nije chap dite hobe.
 *  - Copy Trading: signal text/code copy+share, paste kore onno
 *    phone-e same pair/expiry/threshold bosano. Onno account-e
 *    auto copy hobe na, server/API lagbe.
 *  - Signal Sync: ek phone-e journal + floating card + notification
 *    sync status, settings share-code export/import (local).
 *    Onno phone-e live sync-er jonno server lagbe.
 *  - AI Money Management, R:R 1:3 calculator, session
 *    SL/TP + Profit Lock + Trailing Stop, Robot Check.
 * Shob hisab real journal/input theke. Sure% cap 65, win
 * guarantee nai, fake number nai. Purano Daily Loss Lock /
 * Daily Target Lock / stake calculator reuse kora hoyeche,
 * duplicate banano hoyni.
 */
object V89 {

    // ---------- AI Money Management ----------
    data class MoneyPlan(
        val baseStake: Double,
        val suggestedStake: Double,
        val streak: Int,          // +win streak / -loss streak
        val tradesToday: Int,
        val tradesLeft: Int,
        val canTrade: Boolean,
        val noteBangla: String
    )

    /** Sesh settled trade gula theke streak (+win / -loss). */
    fun currentStreak(entries: List<JournalEntry>): Int {
        val settled = entries
            .filter { it.result == "WIN" || it.result == "LOSS" }
            .sortedByDescending { it.timestampMs }
        if (settled.isEmpty()) return 0
        val win = settled.first().result == "WIN"
        var n = 0
        for (e in settled) {
            if ((e.result == "WIN") == win) n++ else break
        }
        return if (win) n else -n
    }

    fun isToday(tsMs: Long, nowMs: Long): Boolean {
        val a = Calendar.getInstance().apply { timeInMillis = tsMs }
        val b = Calendar.getInstance().apply { timeInMillis = nowMs }
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }

    /**
     * Suggested stake: balance x risk% (default 1%).
     * Anti-martingale ON thakle loss streak-e stake kome
     * (proti loss-e x0.75, sorboccho 3 dhap), win streak-e
     * ektu bare (x1.25, sorboccho 2 dhap) kintu cap-er upore
     * na: base-er 2x ebong balance-er 5% — jeta chhoto.
     * Martingale (loss-e stake dwigun) ekhane nai-i, warning
     * UI-te thake. Max trades/day sesh hole canTrade=false.
     */
    fun moneyPlan(
        balance: Double,
        riskPct: Double,
        entries: List<JournalEntry>,
        maxTradesPerDay: Int,
        antiMartingale: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): MoneyPlan {
        val safeBalance = if (balance.isFinite() && balance > 0) balance else 0.0
        val safeRisk = if (riskPct.isFinite()) riskPct.coerceIn(0.0, 100.0) else 0.0
        val base = V35.stakeForRisk(safeBalance, safeRisk)
        val streak = currentStreak(entries)
        var suggested = base
        if (antiMartingale && base > 0) {
            suggested = when {
                streak < 0 -> base * 0.75.pow(min(-streak, 3).toDouble())
                streak > 0 -> base * 1.25.pow(min(streak, 2).toDouble())
                else -> base
            }
            val cap = min(base * 2.0, safeBalance * 0.05)
            if (cap > 0) suggested = min(suggested, cap)
        }
        // v9.0: session/max hisabe sudhu settled (WIN/LOSS) —
        // auto journal PENDING diye max sesh hoye robot atke
        // jeto. Pending result na asa porjonto trade hisabe na.
        val tradesToday = entries.count {
            isToday(it.timestampMs, nowMs) &&
                (it.result == "WIN" || it.result == "LOSS")
        }
        val left = if (maxTradesPerDay > 0) {
            (maxTradesPerDay - tradesToday).coerceAtLeast(0)
        } else {
            Int.MAX_VALUE
        }
        val canTrade = left > 0
        val note = buildString {
            when {
                safeBalance <= 0 ->
                    append("Balance bosao — stake hisab hobe.")
                base <= 0 ->
                    append("Risk % bosao (1-2% safe).")
                streak < 0 && antiMartingale ->
                    append(
                        "Porpor ${-streak} loss — stake komano hoyeche " +
                            "(anti-martingale). Loss-e stake barano " +
                            "(martingale) bipod, koro na."
                    )
                streak > 0 && antiMartingale ->
                    append(
                        "Porpor $streak win — stake cap-er moddhe " +
                            "ektu barano. Cap par hobe na."
                    )
                else -> append("Flat stake — risk % onujayi.")
            }
            if (maxTradesPerDay > 0) {
                append(
                    " Aaj settled trade $tradesToday/$maxTradesPerDay" +
                        " (pending hisabe na)" +
                        if (canTrade) ", baki $left ta."
                        else " — aajker max trade sesh (session " +
                            "lock note; auto scan cholbe, trade " +
                            "neya na neya tomar siddhanto)."
                )
            }
        }
        return MoneyPlan(
            baseStake = base,
            suggestedStake = suggested,
            streak = streak,
            tradesToday = tradesToday,
            tradesLeft = left,
            canTrade = canTrade,
            noteBangla = note
        )
    }

    // ---------- R:R calculator ----------
    /** Binary payout-e break-even win%: 80% payout hole 55.6%. */
    fun requiredWinPct(payoutPct: Double): Double =
        if (!payoutPct.isFinite() || payoutPct <= 0) 100.0
        else 10000.0 / (100.0 + payoutPct)

    /** Binary R:R — 80% payout mane 1 : 0.80, 1:3 na. */
    fun binaryRrReward(payoutPct: Double): Double =
        if (!payoutPct.isFinite() || payoutPct < 0) 0.0 else payoutPct / 100.0

    /**
     * Expected value proti $1 stake-e, win probability estimate
     * diye. Sure% estimate matro — EV positive manei profit
     * guarantee na.
     */
    fun expectedValuePerUnit(winProbPct: Double, payoutPct: Double): Double {
        if (!winProbPct.isFinite() || !payoutPct.isFinite()) return 0.0
        val p = winProbPct.coerceIn(0.0, 100.0) / 100.0
        return p * payoutPct / 100.0 - (1.0 - p)
    }

    data class RrPlan(
        val entry: Double,
        val stopLoss: Double,
        val tp1: Double,
        val tp2: Double,
        val tp3: Double,
        val riskDistance: Double
    )

    /**
     * Classic R:R plan (forex/crypto style): risk distance =
     * ATR ba user-er deya distance. BUY: SL niche, TP upore
     * 1:1 / 1:2 / 1:3. SELL ulta. Binary-te SL/TP bosano jay
     * na — sekhane R:R payout diye hoy, UI-te clear bola.
     */
    fun rrPlan(
        entry: Double,
        isBuy: Boolean,
        riskDistance: Double
    ): RrPlan? {
        if (!entry.isFinite() || entry <= 0) return null
        if (!riskDistance.isFinite() || riskDistance <= 0) return null
        val dir = if (isBuy) 1.0 else -1.0
        return RrPlan(
            entry = entry,
            stopLoss = entry - dir * riskDistance,
            tp1 = entry + dir * riskDistance,
            tp2 = entry + dir * riskDistance * 2,
            tp3 = entry + dir * riskDistance * 3,
            riskDistance = riskDistance
        )
    }

    // ---------- Session SL/TP + Profit Lock + Trailing ----------
    data class SessionState(
        val locked: Boolean,
        val reasonBangla: String?,
        val netToday: Double,
        val peakNet: Double,
        val giveback: Double,
        // v9.0: tradesToday = sudhu settled (WIN/LOSS).
        // PENDING alada pendingToday-te, lock hisabe na.
        val tradesToday: Int,
        val pendingToday: Int = 0,
        val winsToday: Int,
        val lossesToday: Int,
        val usingAmounts: Boolean,
        // v9.2 floating card-er ek line chhoto lock note,
        // jemon "🔒 Lock (17/10)" — lomba reset lekha card-e
        // na (card lomba hoye jeto), reset app GOLDX card-e.
        val shortReasonBangla: String? = null
    )

    // v9.0 trailing safe shorto: olpo trade/olpo peak-e lock na.
    // Age default ON thakay 1 Win + 1 Loss-ei trailing lock lege
    // auto scan bondho hoye jeto.
    const val TRAILING_MIN_SETTLED = 4
    const val TRAILING_MIN_PEAK_UNITS = 2.0
    const val SESSION_RESET_HINT =
        "Reset: app Quotex tab > GOLDX card > " +
            "\"Session Reset (lock kholo)\" button."

    /** Ekta settled entry-r net: amount thakle taka, na hole unit. */
    fun entryNet(e: JournalEntry, usingAmounts: Boolean): Double =
        when (e.result) {
            "WIN" -> (if (usingAmounts) e.stake else 1.0) *
                e.payoutPct / 100.0
            "LOSS" -> -(if (usingAmounts) e.stake else 1.0)
            else -> 0.0
        }

    /**
     * Session lock hisab — aajker journal theke, manual reset-er
     * porer entry gula niye (porer din nijei reset).
     *  - Profit target (purano Daily Target Lock reuse): net
     *    target-e pouchale lock.
     *  - Daily loss SL (purano Daily Loss Lock-er limit reuse):
     *    net loss limit ba loss count sesh hole lock.
     *  - Trailing profit lock: peak net theke giveback%
     *    neme ele lock (profit dhore rakha) — kintu v9.0
     *    safe shorto: kompokkhe 4 settled trade + peak
     *    kompokkhe 2 unit (amount hole 2x gar stake) na hole
     *    lock na. 1 Win + 1 Loss-e lock hobe na.
     *  - Max trades/day: sudhu settled (WIN/LOSS) gonona,
     *    auto journal PENDING gonona na (v9.0 fix).
     * Amount set na thakle (stake 0) unit hisab: win +payout%,
     * loss -1 unit. Fake amount bosano hoy na.
     */
    fun sessionState(
        entries: List<JournalEntry>,
        profitTarget: Double,
        profitTargetEnabled: Boolean,
        lossLimitAmount: Double,
        lossLimitCount: Int,
        lossLockEnabled: Boolean,
        trailingEnabled: Boolean,
        givebackPct: Double,
        maxTradesPerDay: Int,
        resetAtMs: Long = 0L,
        nowMs: Long = System.currentTimeMillis()
    ): SessionState {
        val today = entries.filter {
            isToday(it.timestampMs, nowMs) && it.timestampMs > resetAtMs
        }.sortedBy { it.timestampMs }
        val settled = today.filter { it.result == "WIN" || it.result == "LOSS" }
        val usingAmounts = settled.any { it.stake > 0 }
        var net = 0.0
        var peak = 0.0
        for (e in settled) {
            net += entryNet(e, usingAmounts)
            if (net > peak) peak = net
        }
        val giveback = (peak - net).coerceAtLeast(0.0)
        val wins = settled.count { it.result == "WIN" }
        val losses = settled.count { it.result == "LOSS" }
        val unit = if (usingAmounts) "$" else " unit"
        fun fmt(v: Double): String =
            (if (v >= 0) "+" else "-") + "%.2f".format(abs(v)) + unit

        // v9.0 trailing minimum peak: unit hisabe 2 unit,
        // amount hisabe gar stake-er 2x — olpo profit-e lock na
        val refStake = settled.filter { it.stake > 0 }
            .map { it.stake }.average().takeIf { it.isFinite() && it > 0 }
        val minPeak = if (usingAmounts && refStake != null) {
            TRAILING_MIN_PEAK_UNITS * refStake
        } else {
            TRAILING_MIN_PEAK_UNITS
        }
        val trailingReady = trailingEnabled &&
            settled.size >= TRAILING_MIN_SETTLED &&
            peak >= minPeak && givebackPct > 0 &&
            giveback >= peak * givebackPct.coerceIn(1.0, 100.0) / 100.0
        // (app-er full karon + reset upay, card-er ek line note)
        // v9.2: session lock sudhu note/banner — auto scan
        // (manual+auto) bondho hobe na, trade user-er siddhanto.
        val lockPair: Pair<String, String>? = when {
            profitTargetEnabled && profitTarget > 0 &&
                usingAmounts && net >= profitTarget ->
                ("🎯 Profit Target Lock: aajker target " +
                    "$${"%.2f".format(profitTarget)} pura " +
                    "(net ${fmt(net)}) — profit dhore rakho. " +
                    "Eta sudhu lock note: auto scan cholche, " +
                    "trade neya na neya tomar siddhanto. " +
                    SESSION_RESET_HINT) to
                    "🔒 Lock (target pura)"
            lossLockEnabled && lossLimitAmount > 0 &&
                usingAmounts && net <= -lossLimitAmount ->
                ("🛑 Daily Loss SL Lock: aaj net ${fmt(net)}, " +
                    "loss limit $${"%.2f".format(lossLimitAmount)} " +
                    "sesh. Kal fresh mind-e asho. Eta sudhu " +
                    "lock note: auto scan cholche, trade neya " +
                    "na neya tomar siddhanto. " +
                    SESSION_RESET_HINT) to
                    "🔒 Lock (loss limit)"
            lossLockEnabled && lossLimitCount > 0 &&
                losses >= lossLimitCount ->
                ("🛑 Daily Loss SL Lock: aaj $losses ta loss, " +
                    "limit $lossLimitCount sesh. Eta sudhu lock " +
                    "note: auto scan cholche, trade neya na " +
                    "neya tomar siddhanto. " +
                    SESSION_RESET_HINT) to
                    "🔒 Lock ($losses/$lossLimitCount)"
            trailingReady ->
                ("🔒 Trailing Profit Lock: peak profit ${fmt(peak)} " +
                    "theke ${fmt(-giveback)} neme esheche " +
                    "(giveback ${"%.0f".format(givebackPct)}% sesh, " +
                    "${settled.size} settled trade) " +
                    "— baki profit dhore rakho. Eta sudhu lock " +
                    "note: auto scan cholche, trade neya na " +
                    "neya tomar siddhanto. " +
                    SESSION_RESET_HINT) to
                    "🔒 Lock (trailing)"
            maxTradesPerDay > 0 && settled.size >= maxTradesPerDay ->
                ("⏸ Max Trade Lock: aaj settled " +
                    "${settled.size}/$maxTradesPerDay trade sesh " +
                    "(pending gonona na) — overtrade koro na. " +
                    "Eta sudhu lock note: auto scan cholche, " +
                    "trade neya na neya tomar siddhanto. " +
                    SESSION_RESET_HINT) to
                    "🔒 Lock (${settled.size}/$maxTradesPerDay)"
            else -> null
        }
        return SessionState(
            locked = lockPair != null,
            reasonBangla = lockPair?.first,
            netToday = net,
            peakNet = peak,
            giveback = giveback,
            tradesToday = settled.size,
            pendingToday = today.count { it.result == "PENDING" },
            winsToday = wins,
            lossesToday = losses,
            usingAmounts = usingAmounts,
            shortReasonBangla = lockPair?.second
        )
    }

    // ---------- Per-signal trailing stop note ----------
    data class TrailingNote(
        val exitSuggested: Boolean,
        val favorablePct: Double,
        val reversalPct: Double,
        val textBangla: String
    )

    /**
     * Entry-r por best price (peak) theke ulta ghure gele exit
     * suggestion. Sudhu note — Quotex-e auto exit hobe na,
     * nije chap dite hobe. Peak favorable na hole suggestion na.
     */
    fun trailingNote(
        isBuy: Boolean,
        entryPrice: Double,
        peakPrice: Double,
        currentPrice: Double,
        reversePct: Double
    ): TrailingNote? {
        if (entryPrice <= 0 || peakPrice <= 0 || currentPrice <= 0) return null
        if (!entryPrice.isFinite() || !peakPrice.isFinite() ||
            !currentPrice.isFinite()
        ) return null
        val dir = if (isBuy) 1.0 else -1.0
        val favorablePct = dir * (peakPrice - entryPrice) / entryPrice * 100.0
        val reversalPct = dir * (peakPrice - currentPrice) / entryPrice * 100.0
        val limit = if (reversePct.isFinite() && reversePct > 0) reversePct else 0.10
        val exit = favorablePct > 0 && reversalPct >= limit
        val text = when {
            favorablePct <= 0 ->
                "📉 Trailing: price ekhono entry-r dike jayni " +
                    "(best ${"%.3f".format(favorablePct)}%) — " +
                    "trailing stop ekhono active na."
            exit ->
                "⚠ Trailing Stop: best ${"%.3f".format(favorablePct)}% " +
                    "theke ${"%.3f".format(reversalPct)}% ulta " +
                    "ghureche (limit ${"%.2f".format(limit)}%) — " +
                    "profit dhore rakhte exit vebe dekho. " +
                    "Auto exit hobe na, nije chap dao."
            else ->
                "📈 Trailing: best ${"%.3f".format(favorablePct)}%, " +
                    "ekhon ulta ${"%.3f".format(reversalPct.coerceAtLeast(0.0))}% " +
                    "(limit ${"%.2f".format(limit)}%) — ekhono dhore rakho."
        }
        return TrailingNote(exit, favorablePct, reversalPct, text)
    }

    // ---------- Copy Trading: signal text + code ----------
    data class ParsedSignal(
        val assetLabel: String,
        val direction: String,   // BUY / SELL / CENTER
        val expiryLabel: String,
        val surePct: Int,
        val score: Int,
        val isOtc: Boolean
    )

    fun directionLabel(signal: QuotexSignal): String = when (signal) {
        QuotexSignal.CALL -> "BUY"
        QuotexSignal.PUT -> "SELL"
        QuotexSignal.WAIT -> "CENTER"
    }

    /** Copy/share korar signal text card + paste korar code line. */
    fun signalText(
        assetLabel: String,
        direction: String,
        expiryLabel: String,
        isOtc: Boolean,
        surePct: Int,
        score: Int,
        stake: Double,
        payoutPct: Double,
        timeMs: Long
    ): String {
        val time = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
            .format(Date(timeMs))
        val code = signalCode(
            assetLabel, direction, expiryLabel, isOtc, surePct, score
        )
        return buildString {
            append("🤖 GURU Quant Bot — Signal\n")
            append("👑 Admin: Zihad\n")
            append(
                "$assetLabel${if (isOtc) " OTC" else " Live"} · " +
                    "$direction · Expiry $expiryLabel\n"
            )
            append("Sure $surePct% (estimate) · Score " +
                "${if (score >= 0) "+" else ""}$score\n")
            if (stake > 0) {
                append("Suggested stake $${"%.2f".format(stake)}")
                if (payoutPct > 0) {
                    append(" · Payout ${"%.0f".format(payoutPct)}%")
                }
                append("\n")
            }
            append("$time\n")
            append("Copy code (app-e paste korle same setting bosbe):\n")
            append("$code\n")
            append(
                "Sure% mane confidence, win guarantee na. " +
                    "Quotex-e Buy/Sell nije chap dite hobe."
            )
        }
    }

    fun signalCode(
        assetLabel: String,
        direction: String,
        expiryLabel: String,
        isOtc: Boolean,
        surePct: Int,
        score: Int
    ): String =
        "GURU1|pair=${assetLabel.replace(" ", "_")}|dir=$direction" +
            "|exp=$expiryLabel|otc=${if (isOtc) 1 else 0}" +
            "|sure=$surePct|score=$score"

    /**
     * Paste kora text theke signal pora: GURU1 code thakle seta,
     * na hole loose text (pair + BUY/SELL + expiry) theke.
     * Na mille null — fake setting bosbe na.
     */
    fun parseSignal(text: String): ParsedSignal? {
        val raw = text.trim()
        if (raw.isEmpty()) return null
        val codeLine = raw.lineSequence()
            .firstOrNull { it.contains("GURU1|") }
            ?.substringAfter("GURU1|")
        if (codeLine != null) {
            val map = codeLine.split("|").mapNotNull {
                val i = it.indexOf('=')
                if (i <= 0) null else it.substring(0, i).trim().lowercase() to
                    it.substring(i + 1).trim()
            }.toMap()
            val pair = map["pair"]?.replace("_", " ")?.takeIf { it.isNotBlank() }
                ?: return null
            val dir = normalizeDirection(map["dir"]) ?: return null
            return ParsedSignal(
                assetLabel = pair,
                direction = dir,
                expiryLabel = map["exp"]?.takeIf { it.isNotBlank() } ?: "1m",
                surePct = map["sure"]?.toIntOrNull()?.coerceIn(0, 100) ?: 0,
                score = map["score"]?.toIntOrNull() ?: 0,
                isOtc = map["otc"] != "0"
            )
        }
        // Loose text: "EUR/USD BUY 1m Sure 62%"
        val upper = raw.uppercase()
        val dir = when {
            Regex("""\b(BUY|CALL)\b""").containsMatchIn(upper) -> "BUY"
            Regex("""\b(SELL|PUT)\b""").containsMatchIn(upper) -> "SELL"
            Regex("""\b(CENTER|WAIT)\b""").containsMatchIn(upper) -> "CENTER"
            else -> return null
        }
        val pairMatch = Regex("""([A-Z]{3,5}/[A-Z]{3,5})""").find(upper)
            ?: Regex("""(XAU/USD|XAG/USD|GOLD|SILVER)""").find(upper)
            ?: return null
        val expMatch = Regex("""\b(5S|15S|30S|1M|2M|3M|5M|15M|30M|45M|1H)\b""")
            .find(upper)
        val sureMatch = Regex("""SURE\D{0,4}(\d{1,3})""").find(upper)
        return ParsedSignal(
            assetLabel = pairMatch.value,
            direction = dir,
            expiryLabel = expMatch?.value?.lowercase() ?: "1m",
            surePct = sureMatch?.groupValues?.get(1)?.toIntOrNull()
                ?.coerceIn(0, 100) ?: 0,
            score = 0,
            isOtc = upper.contains("OTC")
        )
    }

    private fun normalizeDirection(v: String?): String? =
        when (v?.trim()?.uppercase()) {
            "BUY", "CALL" -> "BUY"
            "SELL", "PUT" -> "SELL"
            "CENTER", "WAIT" -> "CENTER"
            else -> null
        }

    // ---------- Signal Sync: settings share-code ----------
    data class ParsedSettings(
        val assetLabel: String,
        val expiryLabel: String,
        val isOtc: Boolean,
        val threshold: Int,
        val riskPct: Double,
        val balance: Double,
        val maxTradesPerDay: Int
    )

    fun settingsCode(
        assetLabel: String,
        expiryLabel: String,
        isOtc: Boolean,
        threshold: Int,
        riskPct: Double,
        balance: Double,
        maxTradesPerDay: Int
    ): String =
        "GURU-SET1|pair=${assetLabel.replace(" ", "_")}|exp=$expiryLabel" +
            "|otc=${if (isOtc) 1 else 0}|thr=$threshold" +
            "|risk=${"%.2f".format(Locale.US, riskPct)}" +
            "|bal=${"%.2f".format(Locale.US, balance)}" +
            "|max=$maxTradesPerDay"

    fun parseSettingsCode(text: String): ParsedSettings? {
        val line = text.lineSequence()
            .firstOrNull { it.contains("GURU-SET1|") }
            ?.substringAfter("GURU-SET1|") ?: return null
        val map = line.split("|").mapNotNull {
            val i = it.indexOf('=')
            if (i <= 0) null else it.substring(0, i).trim().lowercase() to
                it.substring(i + 1).trim()
        }.toMap()
        val pair = map["pair"]?.replace("_", " ")?.takeIf { it.isNotBlank() }
            ?: return null
        return ParsedSettings(
            assetLabel = pair,
            expiryLabel = map["exp"]?.takeIf { it.isNotBlank() } ?: "1m",
            isOtc = map["otc"] != "0",
            threshold = (map["thr"]?.toIntOrNull() ?: 62).coerceIn(50, 100),
            riskPct = (map["risk"]?.toDoubleOrNull() ?: 1.0)
                .coerceIn(0.1, 20.0),
            balance = (map["bal"]?.toDoubleOrNull() ?: 0.0)
                .coerceAtLeast(0.0),
            maxTradesPerDay = (map["max"]?.toIntOrNull() ?: 10)
                .coerceIn(1, 100)
        )
    }

    /** Asset label theke QuotexAsset (OTC suffix shoho). */
    fun assetForLabel(label: String): QuotexAsset? =
        JournalAutoResult.assetForLabel(label)

    fun expiryForLabel(label: String): QuotexExpiry? =
        QuotexExpiry.entries.firstOrNull {
            it.label.equals(label.trim(), ignoreCase = true)
        }

    // ---------- Signal Sync status (local) ----------
    fun syncStatusLine(
        lastSignalMs: Long,
        assetLabel: String?,
        direction: String?,
        pendingCount: Int,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        if (lastSignalMs <= 0 || assetLabel == null) {
            return "🔄 Signal Sync (local): ekhono signal nai — " +
                "scan hole journal + floating card + notification-e " +
                "sync hobe."
        }
        val ageSec = ((nowMs - lastSignalMs) / 1000).coerceAtLeast(0)
        val age = when {
            ageSec < 60 -> "${ageSec}s age"
            ageSec < 3600 -> "${ageSec / 60}m age"
            else -> "${ageSec / 3600}h age"
        }
        return "🔄 Signal Sync (local): sesh signal $assetLabel " +
            "${direction ?: ""} · $age · journal pending " +
            "$pendingCount ta. Floating card + notification-eo " +
            "same signal. Onno phone-e live sync-er jonno " +
            "server lagbe, ekhon local."
    }

    // ---------- Bot Check (v9.2 robot sorano, naam Bot Check) ----------
    data class RobotLine(val ok: Boolean, val textBangla: String)

    /**
     * Robot self-check hisab: server, pending, permission,
     * scan freshness — ja ache tai, fake OK na. Robot nije
     * feature add kore na, code fix kore na; problem dekhay,
     * kichu auto thik kore (stale pending resolve try, re-scan,
     * server ping — UI theke chalano hoy).
     */
    fun robotCheck(
        serverOnline: Int,
        serverTotal: Int,
        pendingCount: Int,
        stalePendingCount: Int,
        overlayPermission: Boolean,
        notificationPermission: Boolean,
        lastScanMs: Long,
        // v9.0: floating service na cholle robot chup thakto —
        // status-e clear bola hobe
        overlayRunning: Boolean = true,
        nowMs: Long = System.currentTimeMillis()
    ): List<RobotLine> {
        val lines = mutableListOf<RobotLine>()
        lines += if (serverTotal <= 0) {
            RobotLine(
                false,
                "🌐 Server: ekhono ping hoy nai — Bot Check " +
                    "abar chap dao, ping hobe."
            )
        } else if (serverOnline > 0) {
            RobotLine(
                true,
                "🌐 Server: $serverOnline/$serverTotal online — data asche."
            )
        } else {
            RobotLine(
                false,
                "🌐 Server: 0/$serverTotal online — internet " +
                    "check koro, data chara signal hobe na."
            )
        }
        lines += when {
            stalePendingCount > 0 -> RobotLine(
                false,
                "📒 Journal: $pendingCount pending, tar moddhe " +
                    "$stalePendingCount tar expiry sesh — auto " +
                    "Win/Loss resolve try kora hocche, data na " +
                    "pele PENDING-i thakbe (fake mark na)."
            )
            pendingCount > 0 -> RobotLine(
                true,
                "📒 Journal: $pendingCount pending — expiry seshe " +
                    "bot nijei Win/Loss mark korbe."
            )
            else -> RobotLine(true, "📒 Journal: pending nai, sob clear.")
        }
        lines += if (overlayRunning) {
            RobotLine(
                true,
                "🫧 Floating service: cholche — Quotex-er upore " +
                    "card + auto scan hobe."
            )
        } else {
            RobotLine(
                false,
                "🫧 Floating service: cholche NA — Quotex-er " +
                    "upore card/auto scan hobe " +
                    "na. Engine/Overlay tab theke floating icon " +
                    "ON koro. App khola thakle Quotex tab-e " +
                    "candle-close scan cholbe."
            )
        }
        lines += if (overlayPermission) {
            RobotLine(true, "🫧 Floating icon permission: ache.")
        } else {
            RobotLine(
                false,
                "🫧 Floating icon permission: nai — Engine/Overlay " +
                    "tab theke Allow dao, na hole Quotex-er upore " +
                    "card asbe na."
            )
        }
        lines += if (notificationPermission) {
            RobotLine(true, "🔔 Notification permission: ache.")
        } else {
            RobotLine(
                false,
                "🔔 Notification permission: nai — signal alert " +
                    "notification asbe na, phone settings theke " +
                    "Allow dao."
            )
        }
        val ageSec = if (lastScanMs > 0) (nowMs - lastScanMs) / 1000 else -1
        lines += when {
            ageSec < 0 -> RobotLine(
                false,
                "📡 Sesh scan: ekhono scan hoy nai — Bot Check " +
                    "re-scan try korbe."
            )
            ageSec <= 180 -> RobotLine(
                true,
                "📡 Sesh scan: ${ageSec}s age — data taja ache."
            )
            else -> RobotLine(
                false,
                "📡 Sesh scan: ${ageSec / 60}m age — purano data, " +
                    "Bot Check re-scan try korbe."
            )
        }
        return lines
    }

    /** Auto scan porer scan koto second pore (candle close-er 5s age). */
    fun autoPilotWaitSec(nowSec: Long, expirySec: Long): Long {
        if (expirySec <= 0) return 60
        val into = nowSec.mod(expirySec)
        val toClose = expirySec - into
        // Close-er 5s age scan; oi window par hole porer candle
        return if (toClose > 5) toClose - 5 else toClose + expirySec - 5
    }
}
