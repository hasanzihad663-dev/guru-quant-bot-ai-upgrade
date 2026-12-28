package com.guru.quantbot.ai_upgrade.data

import com.google.gson.annotations.SerializedName

data class UserProfile(
    val id: String = "",
    val email: String = "",
    @SerializedName("full_name") val fullName: String = "",
    @SerializedName("robot_enabled") val robotEnabled: Boolean = false,
    @SerializedName("default_symbol") val defaultSymbol: String = "BTCUSDT",
    @SerializedName("default_timeframe") val defaultTimeframe: String = "1h",
)

data class TokenResponse(
    @SerializedName("access_token") val accessToken: String = "",
    @SerializedName("refresh_token") val refreshToken: String = "",
    @SerializedName("expires_in") val expiresIn: Int = 1800,
    val user: UserProfile = UserProfile(),
)

data class ApiKeyStatus(
    val provider: String = "",
    @SerializedName("key_hint") val keyHint: String = "",
    val source: String = "",
)

data class HealthDatabase(
    val connected: Boolean = false,
    val detail: String = "",
)

data class HealthProviderStatus(
    val provider: String = "",
    val configured: Boolean = false,
    val status: String = "",
)

data class HealthResponse(
    val status: String = "offline",
    val database: HealthDatabase = HealthDatabase(),
    val providers: Map<String, HealthProviderStatus> = emptyMap(),
)

data class SignalDto(
    val id: String = "",
    val source: String = "",
    @SerializedName("asset_class") val assetClass: String = "crypto",
    val symbol: String = "",
    val timeframe: String = "",
    val action: String = "WAIT",
    val confidence: Double = 0.0,
    @SerializedName("entry_price") val entryPrice: Double? = null,
    @SerializedName("stop_loss") val stopLoss: Double? = null,
    @SerializedName("take_profit") val takeProfit: Double? = null,
    val trend: String = "UNKNOWN",
    val indicators: Map<String, Any?> = emptyMap(),
    val patterns: List<String> = emptyList(),
    @SerializedName("support_levels") val supportLevels: List<Double> = emptyList(),
    @SerializedName("resistance_levels") val resistanceLevels: List<Double> = emptyList(),
    val reasons: List<String> = emptyList(),
    val explanation: String = "",
    @SerializedName("data_provider") val dataProvider: String = "",
    @SerializedName("signal_timestamp") val signalTimestamp: String = "",
)

data class MultiTimeframeResponse(
    val symbol: String = "",
    @SerializedName("asset_class") val assetClass: String = "crypto",
    @SerializedName("consensus_action") val consensusAction: String = "WAIT",
    @SerializedName("consensus_confidence") val consensusConfidence: Double = 0.0,
    @SerializedName("alignment_summary") val alignmentSummary: String = "",
    @SerializedName("timeframe_results") val timeframeResults: List<SignalDto> = emptyList(),
)

data class AssistantResponse(
    val answer: String = "",
    val provider: String = "",
    @SerializedName("grounded_signal") val groundedSignal: SignalDto? = null,
)

data class BacktestResponse(
    val id: String = "",
    val symbol: String = "",
    @SerializedName("asset_class") val assetClass: String = "",
    val timeframe: String = "",
    val strategy: String = "",
    val provider: String = "",
    @SerializedName("bars_tested") val barsTested: Int = 0,
    @SerializedName("initial_capital") val initialCapital: Double = 0.0,
    @SerializedName("final_equity") val finalEquity: Double = 0.0,
    @SerializedName("total_return_pct") val totalReturnPct: Double = 0.0,
    @SerializedName("win_rate_pct") val winRatePct: Double = 0.0,
    @SerializedName("total_trades") val totalTrades: Int = 0,
    @SerializedName("winning_trades") val winningTrades: Int = 0,
    @SerializedName("losing_trades") val losingTrades: Int = 0,
    @SerializedName("max_drawdown_pct") val maxDrawdownPct: Double = 0.0,
    @SerializedName("profit_factor") val profitFactor: Double = 0.0,
)

data class SyncPullResponse(
    val signals: List<SignalDto> = emptyList(),
    @SerializedName("server_timestamp") val serverTimestamp: String = "",
    @SerializedName("has_more") val hasMore: Boolean = false,
)

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int = -1) : ApiResult<Nothing>()
}
