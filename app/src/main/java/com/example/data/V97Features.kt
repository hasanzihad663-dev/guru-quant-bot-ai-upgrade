package com.example.data

import kotlin.math.abs

/**
 * v9.7 Signal Center (BrainMax-moto option, honest version):
 * Screenshot Analysis + Live Signal + News Signal + Signal History.
 * "Future Signal" nai — porer candle keu age jane na, eta
 * next-candle ESTIMATE matro. Sure cap 65%, win guarantee na.
 */
object V97 {

    data class ScreenshotVerdict(
        val direction: String, // BUY / SELL / CENTER
        val score: Int,
        val surePct: Int,
        val takeText: String,
        val noteBangla: String
    )

    /** Screenshot chart score theke BUY/SELL/CENTER + Score + Sure.
     *  Chart pora na gele CENTER, fake direction na. */
    fun screenshotVerdict(chart: ScreenChartAnalysis): ScreenshotVerdict {
        val readable = (chart.greenSharePct + chart.redSharePct) > 0
        if (!readable) {
            return ScreenshotVerdict(
                "CENTER", 0, 50,
                "Nio na — chart pora jayni",
                "Screenshot-e candle chart clear na. Quotex chart-er " +
                    "pura screenshot dao, tarpor abar try koro."
            )
        }
        val score = chart.chartScore.coerceIn(-100, 100)
        val direction = when {
            score >= 18 -> "BUY"
            score <= -18 -> "SELL"
            else -> "CENTER"
        }
        // Sure honest cap 65 — score jotoi boro hok
        val sure = (50 + abs(score) * 15 / 100).coerceIn(50, 65)
        val take = when {
            direction == "CENTER" -> "Nio na — CENTER (majhe)"
            sure >= 62 && abs(score) >= 35 ->
                "Demo-te nao jete pare (age live scan-e confirm koro)"
            else -> "Nio na — strong na"
        }
        return ScreenshotVerdict(
            direction, score, sure, take,
            "Eta screenshot-er chart pore next-candle estimate matro — " +
                "future signal na, guarantee na. Screenshot purano hole " +
                "signal-o purano hobe, live chart-e miliye nao."
        )
    }

    data class HistorySummary(
        val win: Int, val loss: Int, val pending: Int,
        val winRateText: String
    )

    fun historySummary(entries: List<JournalEntry>): HistorySummary {
        val win = entries.count { it.result == "WIN" }
        val loss = entries.count { it.result == "LOSS" }
        val pending = entries.count { it.result == "PENDING" }
        val settled = win + loss
        val rate = if (settled > 0) {
            val pct = win * 100 / settled
            "Win $win / Loss $loss ($settled settled, $pct%)"
        } else "Ekhono settled result nai"
        return HistorySummary(win, loss, pending, rate)
    }

    /** News Signal line: blocker thakle seta, na hole porer
     *  high-impact news (pair-er currency) ba honest "nai". */
    fun newsLine(
        events: List<NewsEvent>,
        asset: QuotexAsset,
        nowMs: Long = System.currentTimeMillis()
    ): String {
        NewsCalendar.blockingWarning(events, asset, nowMs)?.let { return it }
        val currencies = NewsCalendar.currenciesFor(asset)
        val next = events.filter {
            it.isHighImpact && it.currency in currencies &&
                it.timeMs > nowMs && it.timeMs <= nowMs + 24 * 3_600_000L
        }.minByOrNull { it.timeMs }
            ?: return "📰 News Signal: agami 24 ghontay ${asset.label}-er " +
                "high-impact news calendar-e nai. Tobu scan-er karon " +
                "line dekhe trade nao."
        val mins = ((next.timeMs - nowMs) / 60_000L).toInt()
        val whenText = if (mins >= 60) "${mins / 60} ghonta ${mins % 60} minute pore"
            else "$mins minute pore"
        return "📰 News Signal: ${next.currency} high-impact news " +
            "\"${next.title}\" $whenText. News-er 30 minute age theke " +
            "trade bondho rakho."
    }

    /** Live Signal line current analysis theke. */
    fun liveLine(analysis: QuotexAnalysis?): String {
        if (analysis == null) {
            return "Live Signal: ekhono scan hoy ni — niche button chap diye scan koro."
        }
        val dir = when (analysis.directionSignal) {
            QuotexSignal.CALL -> "BUY ↑"
            QuotexSignal.PUT -> "SELL ↓"
            QuotexSignal.WAIT -> "CENTER"
        }
        val take = if (analysis.signal != QuotexSignal.WAIT)
            "nao (demo)" else "nio na"
        return "Live Signal: ${analysis.asset.label} ${analysis.expiry.label}" +
            "${if (analysis.isOtc) " OTC" else ""} — $dir · " +
            "Score ${analysis.score} · Sure ${analysis.confidencePct}% · $take"
    }
}
