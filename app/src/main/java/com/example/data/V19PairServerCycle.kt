package com.example.data

/**
 * v1.9 — floating icon/card thekei pair + server change.
 *
 * User bolche: change korte gele app-e niye jay, seta chai na.
 * Card-ei ◀ ▶ chaple bame/dane onno pair asbe, server naam-e
 * chaple onno server asbe, change holei auto rescan — app khulbe na.
 *
 * Honest note: forex/gold-e external live source TwelveData
 * (user-er key thakle) / biquote.io / Yahoo Finance fallback,
 * index-e Yahoo — server cycle nai, kintu card-e je source
 * asole data diyeche sei naam-i dekhay (v8.6), fake naam na.
 * Crypto-te 27ta exchange server cycle kora jay (v3.7).
 */
object PairCycle {

    /** Quotex pair list-e prev/next, seshe gele ghure prothome ashe. */
    fun cycle(current: QuotexAsset, direction: Int): QuotexAsset {
        val entries = QuotexAsset.entries
        val idx = entries.indexOf(current)
        val step = if (direction >= 0) 1 else -1
        return entries[(idx + step).mod(entries.size)]
    }

    /** Card-e dekhano chhoto pair naam (Gold (XAU/USD) -> Gold). */
    fun shortLabel(asset: QuotexAsset): String =
        asset.label.substringBefore(" (")
}

object ServerCycle {

    /**
     * Crypto server cycle order: online server gula age (ping
     * onujayi), tarpor baki default order. Status jana na thakle
     * default order-i cycle hobe — fetch fail hole scan-e honest
     * fallback note asbe, server naam lukano hobe na.
     */
    fun order(statuses: List<ServerStatus>): List<ExchangeServer> =
        ServerAutoSelector.cryptoCandidates(statuses, preferred = null)

    fun cycle(
        current: ExchangeServer,
        direction: Int,
        statuses: List<ServerStatus>
    ): ExchangeServer {
        val list = order(statuses)
        val idx = list.indexOf(current)
        val step = if (direction >= 0) 1 else -1
        return if (idx < 0) {
            list.first()
        } else {
            list[(idx + step).mod(list.size)]
        }
    }

    /** Ei asset-e server cycle somvob kina (crypto hole ha). */
    fun canCycle(asset: QuotexAsset): Boolean = asset.cryptoPair != null

    /**
     * Card-er server line-e ki dekhabe. Manual pin thakle 📌 diye
     * bojha jabe user nije ei server bachai koreche, auto na.
     */
    fun serverLine(
        asset: QuotexAsset,
        cryptoServer: ExchangeServer?,
        manualPin: Boolean,
        actualDataSource: String? = null
    ): String {
        val name = ServerAutoSelector.serverLabelFor(
            asset, cryptoServer, actualDataSource
        )
        return if (canCycle(asset)) {
            "🌐 $name" + (if (manualPin) " 📌" else "") + " ⟳"
        } else {
            "🌐 $name"
        }
    }
}

/**
 * Pair/server change-er por settings ki hobe — pure hisab, test
 * kora jay. Quotex tab eki settings pore, tai card theke change
 * korle tab-eo sync thake (app khola lage na).
 */
data class CycleResult(
    val asset: QuotexAsset,
    val server: ExchangeServer,
    val manualServerPin: Boolean,
    val noteBangla: String
)

object PairServerCycle {

    fun cyclePair(
        currentAsset: QuotexAsset,
        currentServer: ExchangeServer,
        manualServerPin: Boolean,
        direction: Int,
        statuses: List<ServerStatus>
    ): CycleResult {
        val asset = PairCycle.cycle(currentAsset, direction)
        // Crypto pair-e gele: manual pin thakle user-er server-i
        // thakbe, na hole best online server auto bosbe.
        // Forex/gold-e server Yahoo, selectedServer bodlano lage na.
        val server = if (asset.cryptoPair != null && !manualServerPin) {
            ServerAutoSelector.cryptoCandidates(statuses, currentServer)
                .firstOrNull() ?: currentServer
        } else {
            currentServer
        }
        val arrow = if (direction >= 0) "▶" else "◀"
        val serverName = ServerAutoSelector.serverLabelFor(asset, server)
        return CycleResult(
            asset = asset,
            server = server,
            manualServerPin = manualServerPin,
            noteBangla = "$arrow Pair change: ${asset.label} · " +
                "Server: $serverName — auto scan hocche"
        )
    }

    /**
     * Server cycle: crypto hole porer server + manual pin ON
     * (scan-e auto cross-check ei bachai ultabe na).
     * Forex/gold hole server ektai, honest note, kichu bodlay na.
     */
    fun cycleServer(
        asset: QuotexAsset,
        currentServer: ExchangeServer,
        direction: Int,
        statuses: List<ServerStatus>
    ): CycleResult {
        if (!ServerCycle.canCycle(asset)) {
            return CycleResult(
                asset = asset,
                server = currentServer,
                manualServerPin = false,
                noteBangla = "🌐 ${asset.label}-e live source: " +
                    "TwelveData (key thakle) / biquote.io / " +
                    "Yahoo Finance — jeta data dibe card-e sei " +
                    "naam-i dekhabe, fake naam na. Crypto pair-e " +
                    "server change kora jabe."
            )
        }
        val server = ServerCycle.cycle(currentServer, direction, statuses)
        return CycleResult(
            asset = asset,
            server = server,
            manualServerPin = true,
            noteBangla = "🌐 Server change: ${server.label} Live 📌 — " +
                "ei server diyei auto scan hocche"
        )
    }
}
