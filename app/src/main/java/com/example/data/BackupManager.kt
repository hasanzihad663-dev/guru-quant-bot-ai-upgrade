package com.example.data

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Backup/Restore (v1.5): settings + journal + admin code list
 * JSON file-e export, import-e restore. PIN ar Telegram token
 * backup-e jay na (security). File user nije share/save korbe.
 */
object BackupManager {

    fun buildBackupJson(context: Context): String {
        val settings = BotStateHolder.settings.value
        val journal = JournalStore(context).load()
        val records = AdminCodeStore(context).load()
        val root = JSONObject()
        root.put("app", "GURU Quant Bot")
        root.put("backupVersion", 1)
        root.put("createdMs", System.currentTimeMillis())
        root.put(
            "settings", JSONObject()
                .put("highSureMode", settings.highSureMode)
                .put("highSureThreshold", settings.highSureThreshold)
                .put("strongSignalMode", settings.strongSignalMode)
                .put("fadeMode", settings.fadeMode)
                .put("demoPracticeMode", settings.demoPracticeMode)
                .put("lossCooldownEnabled", settings.lossCooldownEnabled)
                .put("dailyTargetLockEnabled", settings.dailyTargetLockEnabled)
                .put("dailyTargetAmount", settings.dailyTargetAmount)
                .put("strategyPreset", settings.strategyPreset)
                .put("quotexAsset", settings.quotexAsset.name)
                .put("quotexExpiry", settings.quotexExpiry.name)
                .put("quotexIsOtc", settings.quotexIsOtc)
                .put("payoutPct", settings.payoutPct)
                .put("minPayoutPct", settings.minPayoutPct)
                .put("payoutFilterEnabled", settings.payoutFilterEnabled)
                .put("streakGuard", settings.streakGuard)
                .put("streakLossLimit", settings.streakLossLimit)
                .put("dailyLossLockEnabled", settings.dailyLossLockEnabled)
                .put("dailyLossLimitAmount", settings.dailyLossLimitAmount)
                .put("dailyLossLimitCount", settings.dailyLossLimitCount)
                .put("newsAlertEnabled", settings.newsAlertEnabled)
                .put("otcWeekendModeEnabled", settings.otcWeekendModeEnabled)
                .put("voiceAnnouncement", settings.voiceAnnouncement)
                .put("vibrationAlert", settings.vibrationAlert)
                .put("autoScan", settings.autoScan)
                .put("bubbleScale", settings.bubbleScale.toDouble())
                .put("appLanguage", settings.appLanguage)
                .put("darkTheme", settings.darkTheme)
                .put("telegramChatId", settings.telegramChatId)
                // v8.9 GOLDX Tools settings
                .put("autoPilotEnabled", settings.autoPilotEnabled)
                .put("copyModeEnabled", settings.copyModeEnabled)
                .put("moneyBalance", settings.moneyBalance)
                .put("riskPctPerTrade", settings.riskPctPerTrade)
                .put("maxTradesPerDay", settings.maxTradesPerDay)
                .put("antiMartingaleEnabled",
                    settings.antiMartingaleEnabled)
                .put("profitLockEnabled", settings.profitLockEnabled)
                .put("profitGivebackPct", settings.profitGivebackPct)
                .put("trailingStopEnabled",
                    settings.trailingStopEnabled)
                .put("trailingReversePct",
                    settings.trailingReversePct)
            // PIN / token iccha korei nai
        )
        val journalArr = JSONArray()
        journal.forEach { e ->
            journalArr.put(
                JSONObject()
                    .put("id", e.id).put("asset", e.assetLabel)
                    .put("signal", e.signalLabel)
                    .put("expiry", e.expiryLabel).put("otc", e.isOtc)
                    .put("confidence", e.confidencePct)
                    .put("price", e.price).put("payout", e.payoutPct)
                    .put("stake", e.stake).put("result", e.result)
                    .put("ts", e.timestampMs)
                    // v8.8 auto result field (purano backup-e na
                    // thakleo restore crash hobe na)
                    .put("exitPrice", e.exitPrice)
                    .put("autoResult", e.autoResult)
                    .put("resultNote", e.resultNote)
            )
        }
        root.put("journal", journalArr)
        val recordArr = JSONArray()
        records.forEach { r ->
            recordArr.put(
                JSONObject()
                    .put("id", r.id).put("name", r.personName)
                    .put("expiryLabel", r.expiryLabel)
                    .put("expiryDay", r.expiryEpochDay)
                    .put("createdMs", r.createdMs)
                    .put("codeHash", r.codeHash)
                    .put("referral", r.referralName)
            )
        }
        root.put("adminCodeRecords", recordArr)
        return root.toString(2)
    }

    fun shareBackup(context: Context): Boolean = runCatching {
        val dir = File(context.cacheDir, "signal_cards").apply { mkdirs() }
        val file = File(dir, "guru-quant-backup.json")
        file.writeText(buildBackupJson(context))
        val uri = FileProvider.getUriForFile(
            context, context.packageName + ".fileprovider", file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "GURU Quant Bot backup (settings + journal + code list). " +
                    "PIN/token ete nai."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, "Backup file save/share koro")
        )
        true
    }.getOrDefault(false)

    /** Restore: settings + journal + code list. Vul file hole error. */
    fun restoreFromJson(context: Context, json: String): Result<String> =
        runCatching {
            val root = JSONObject(json)
            require(root.optString("app") == "GURU Quant Bot") {
                "Eta GURU Quant Bot backup file na."
            }
            val s = root.optJSONObject("settings")
            if (s != null) {
                BotStateHolder.updateSettings { cur ->
                    cur.copy(
                        highSureMode = s.optBoolean(
                            "highSureMode", cur.highSureMode
                        ),
                        highSureThreshold = s.optInt(
                            "highSureThreshold", cur.highSureThreshold
                        ).coerceIn(50, 100),
                        strongSignalMode = s.optBoolean(
                            "strongSignalMode", cur.strongSignalMode
                        ),
                        fadeMode = s.optBoolean(
                            "fadeMode", cur.fadeMode
                        ),
                        demoPracticeMode = s.optBoolean(
                            "demoPracticeMode", cur.demoPracticeMode
                        ),
                        lossCooldownEnabled = s.optBoolean(
                            "lossCooldownEnabled", cur.lossCooldownEnabled
                        ),
                        dailyTargetLockEnabled = s.optBoolean(
                            "dailyTargetLockEnabled",
                            cur.dailyTargetLockEnabled
                        ),
                        dailyTargetAmount = s.optDouble(
                            "dailyTargetAmount", cur.dailyTargetAmount
                        ),
                        strategyPreset = s.optString(
                            "strategyPreset", cur.strategyPreset
                        ),
                        quotexAsset = QuotexAsset.entries.firstOrNull {
                            it.name == s.optString("quotexAsset")
                        } ?: cur.quotexAsset,
                        quotexExpiry = QuotexExpiry.entries.firstOrNull {
                            it.name == s.optString("quotexExpiry")
                        } ?: cur.quotexExpiry,
                        quotexIsOtc = s.optBoolean(
                            "quotexIsOtc", cur.quotexIsOtc
                        ),
                        payoutPct = s.optDouble(
                            "payoutPct", cur.payoutPct
                        ),
                        minPayoutPct = s.optDouble(
                            "minPayoutPct", cur.minPayoutPct
                        ),
                        payoutFilterEnabled = s.optBoolean(
                            "payoutFilterEnabled", cur.payoutFilterEnabled
                        ),
                        streakGuard = s.optBoolean(
                            "streakGuard", cur.streakGuard
                        ),
                        streakLossLimit = s.optInt(
                            "streakLossLimit", cur.streakLossLimit
                        ),
                        dailyLossLockEnabled = s.optBoolean(
                            "dailyLossLockEnabled",
                            cur.dailyLossLockEnabled
                        ),
                        dailyLossLimitAmount = s.optDouble(
                            "dailyLossLimitAmount",
                            cur.dailyLossLimitAmount
                        ),
                        dailyLossLimitCount = s.optInt(
                            "dailyLossLimitCount", cur.dailyLossLimitCount
                        ),
                        newsAlertEnabled = s.optBoolean(
                            "newsAlertEnabled", cur.newsAlertEnabled
                        ),
                        otcWeekendModeEnabled = s.optBoolean(
                            "otcWeekendModeEnabled",
                            cur.otcWeekendModeEnabled
                        ),
                        voiceAnnouncement = s.optBoolean(
                            "voiceAnnouncement", cur.voiceAnnouncement
                        ),
                        vibrationAlert = s.optBoolean(
                            "vibrationAlert", cur.vibrationAlert
                        ),
                        // v9.2 robot sorano: backup-e OFF thakleo
                        // auto scan sobsomoy ON thakbe
                        autoScan = true,
                        appLanguage = s.optString(
                            "appLanguage", cur.appLanguage
                        ),
                        darkTheme = s.optBoolean(
                            "darkTheme", cur.darkTheme
                        ),
                        telegramChatId = s.optString(
                            "telegramChatId", cur.telegramChatId
                        ),
                        // v9.2 robot sorano: sobsomoy ON
                        autoPilotEnabled = true,
                        copyModeEnabled = s.optBoolean(
                            "copyModeEnabled", cur.copyModeEnabled
                        ),
                        moneyBalance = s.optDouble(
                            "moneyBalance", cur.moneyBalance
                        ),
                        riskPctPerTrade = s.optDouble(
                            "riskPctPerTrade", cur.riskPctPerTrade
                        ).coerceIn(0.1, 20.0),
                        maxTradesPerDay = s.optInt(
                            "maxTradesPerDay", cur.maxTradesPerDay
                        ).coerceIn(1, 100),
                        antiMartingaleEnabled = s.optBoolean(
                            "antiMartingaleEnabled",
                            cur.antiMartingaleEnabled
                        ),
                        profitLockEnabled = s.optBoolean(
                            "profitLockEnabled", cur.profitLockEnabled
                        ),
                        profitGivebackPct = s.optDouble(
                            "profitGivebackPct", cur.profitGivebackPct
                        ).coerceIn(1.0, 100.0),
                        trailingStopEnabled = s.optBoolean(
                            "trailingStopEnabled",
                            cur.trailingStopEnabled
                        ),
                        trailingReversePct = s.optDouble(
                            "trailingReversePct",
                            cur.trailingReversePct
                        ).coerceIn(0.01, 5.0)
                    )
                }
            }
            var journalCount = 0
            val journalArr = root.optJSONArray("journal")
            if (journalArr != null) {
                val entries = (0 until journalArr.length())
                    .mapNotNull { i ->
                        val o = journalArr.optJSONObject(i)
                            ?: return@mapNotNull null
                        JournalEntry(
                            id = o.optString("id"),
                            assetLabel = o.optString("asset"),
                            signalLabel = o.optString("signal"),
                            expiryLabel = o.optString("expiry"),
                            isOtc = o.optBoolean("otc"),
                            confidencePct = o.optInt("confidence"),
                            price = o.optDouble("price"),
                            payoutPct = o.optDouble("payout"),
                            stake = o.optDouble("stake"),
                            result = o.optString("result", "PENDING"),
                            timestampMs = o.optLong("ts"),
                            // v8.8: purano backup-e field nai —
                            // opt diye default, crash na
                            exitPrice = o.optDouble("exitPrice"),
                            autoResult = o.optBoolean("autoResult"),
                            resultNote = o.optString("resultNote")
                        )
                    }
                JournalStore(context).save(entries)
                journalCount = entries.size
            }
            var recordCount = 0
            val recordArr = root.optJSONArray("adminCodeRecords")
            if (recordArr != null) {
                val records = (0 until recordArr.length())
                    .mapNotNull { i ->
                        val o = recordArr.optJSONObject(i)
                            ?: return@mapNotNull null
                        AdminCodeRecord(
                            id = o.optString("id"),
                            personName = o.optString("name"),
                            expiryLabel = o.optString("expiryLabel"),
                            expiryEpochDay = o.optLong("expiryDay"),
                            createdMs = o.optLong("createdMs"),
                            codeHash = o.optString("codeHash"),
                            referralName = o.optString("referral")
                        )
                    }
                AdminCodeStore(context).saveAll(records)
                recordCount = records.size
            }
            "✅ Restore hoyeche: settings + journal $journalCount ta + " +
                "code list $recordCount ta. PIN/token ager tai ache."
        }
}
