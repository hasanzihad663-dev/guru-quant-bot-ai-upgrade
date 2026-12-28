package com.guru.quantbot.ai_upgrade.data

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Real HTTP client communicating strictly with the FastAPI backend.
 * Never fakes online status, live prices, or trading signals.
 */
class ApiClient(private val prefs: SecurePreferences) {

    private val gson = Gson()
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val http = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(35, TimeUnit.SECONDS)
        .build()

    private fun baseUrl(): String? {
        val u = prefs.serverUrl.trim().trimEnd('/')
        if (u.isEmpty() || u.contains("YOUR-BACKEND-HOST")) return null
        if (!u.startsWith("https://") && !u.startsWith("http://")) return null
        return u
    }

    private fun extractError(body: String, code: Int): String {
        return try {
            val obj = gson.fromJson(body, JsonObject::class.java)
            obj?.get("detail")?.asString ?: "HTTP $code"
        } catch (_: Exception) {
            "HTTP $code"
        }
    }

    suspend fun checkHealth(): ApiResult<HealthResponse> = withContext(Dispatchers.IO) {
        val base = baseUrl() ?: return@withContext ApiResult.Error("Backend server URL not configured.")
        val req = Request.Builder().url("$base/api/v1/health?check_external=true").get().build()
        try {
            http.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return@withContext ApiResult.Error(extractError(body, resp.code), resp.code)
                ApiResult.Success(gson.fromJson(body, HealthResponse::class.java))
            }
        } catch (e: IOException) {
            ApiResult.Error("Server offline or unreachable: ${e.message ?: "network error"}")
        } catch (e: Exception) {
            ApiResult.Error("Health check failed: ${e.message}")
        }
    }

    suspend fun register(email: String, password: String): ApiResult<TokenResponse> =
        authPost("/api/v1/auth/register", mapOf("email" to email, "password" to password, "full_name" to ""))

    suspend fun login(email: String, password: String): ApiResult<TokenResponse> =
        authPost("/api/v1/auth/login", mapOf("email" to email, "password" to password))

    private suspend fun authPost(path: String, payload: Map<String, String>): ApiResult<TokenResponse> =
        withContext(Dispatchers.IO) {
            val base = baseUrl() ?: return@withContext ApiResult.Error("Configure backend server URL first.")
            val body = gson.toJson(payload).toRequestBody(jsonType)
            val req = Request.Builder().url("$base$path").post(body).build()
            try {
                http.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) return@withContext ApiResult.Error(extractError(raw, resp.code), resp.code)
                    val tok = gson.fromJson(raw, TokenResponse::class.java)
                    prefs.accessToken = tok.accessToken
                    prefs.refreshToken = tok.refreshToken
                    prefs.userEmail = tok.user.email
                    ApiResult.Success(tok)
                }
            } catch (e: IOException) {
                ApiResult.Error("Server offline: ${e.message ?: "network error"}")
            }
        }

    private fun tryRefreshTokenSync(): Boolean {
        val base = baseUrl() ?: return false
        val rt = prefs.refreshToken ?: return false
        val reqBody = gson.toJson(mapOf("refresh_token" to rt)).toRequestBody(jsonType)
        val req = Request.Builder().url("$base/api/v1/auth/refresh").post(reqBody).build()
        return try {
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return false
                val tok = gson.fromJson(resp.body?.string().orEmpty(), TokenResponse::class.java)
                prefs.accessToken = tok.accessToken
                prefs.refreshToken = tok.refreshToken
                prefs.userEmail = tok.user.email
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun executeAuthed(buildReq: (String, String) -> Request): Pair<Int, String>? {
        val base = baseUrl() ?: return null
        val token = prefs.accessToken ?: return Pair(401, """{"detail":"Please sign in first."}""")
        val resp1 = http.newCall(buildReq(base, token)).execute()
        val body1 = resp1.body?.string().orEmpty()
        val code1 = resp1.code
        resp1.close()
        if (code1 == 401 && tryRefreshTokenSync()) {
            val newTok = prefs.accessToken ?: return Pair(code1, body1)
            http.newCall(buildReq(base, newTok)).execute().use { resp2 ->
                return Pair(resp2.code, resp2.body?.string().orEmpty())
            }
        }
        return Pair(code1, body1)
    }

    suspend fun requestSignal(symbol: String, assetClass: String, timeframe: String): ApiResult<SignalDto> =
        withContext(Dispatchers.IO) {
            val payload = gson.toJson(
                mapOf("symbol" to symbol, "asset_class" to assetClass, "timeframe" to timeframe, "limit" to 220)
            )
            try {
                val res = executeAuthed { base, tok ->
                    Request.Builder()
                        .url("$base/api/v1/analysis/signal")
                        .header("Authorization", "Bearer $tok")
                        .post(payload.toRequestBody(jsonType))
                        .build()
                } ?: return@withContext ApiResult.Error("Backend server URL not configured.")
                if (res.first !in 200..299) return@withContext ApiResult.Error(extractError(res.second, res.first), res.first)
                ApiResult.Success(gson.fromJson(res.second, SignalDto::class.java))
            } catch (e: IOException) {
                ApiResult.Error("Server offline: ${e.message ?: "connection failed"}")
            }
        }

    suspend fun requestMultiTimeframe(symbol: String, assetClass: String): ApiResult<MultiTimeframeResponse> =
        withContext(Dispatchers.IO) {
            val payload = gson.toJson(
                mapOf("symbol" to symbol, "asset_class" to assetClass, "timeframes" to listOf("15m", "1h", "4h"))
            )
            try {
                val res = executeAuthed { base, tok ->
                    Request.Builder()
                        .url("$base/api/v1/analysis/multi-timeframe")
                        .header("Authorization", "Bearer $tok")
                        .post(payload.toRequestBody(jsonType))
                        .build()
                } ?: return@withContext ApiResult.Error("Backend server URL not configured.")
                if (res.first !in 200..299) return@withContext ApiResult.Error(extractError(res.second, res.first), res.first)
                ApiResult.Success(gson.fromJson(res.second, MultiTimeframeResponse::class.java))
            } catch (e: IOException) {
                ApiResult.Error("Server offline: ${e.message ?: "connection failed"}")
            }
        }

    suspend fun askAssistant(question: String, symbol: String, assetClass: String, timeframe: String): ApiResult<AssistantResponse> =
        withContext(Dispatchers.IO) {
            val payload = gson.toJson(
                mapOf("question" to question, "symbol" to symbol, "asset_class" to assetClass, "timeframe" to timeframe)
            )
            try {
                val res = executeAuthed { base, tok ->
                    Request.Builder()
                        .url("$base/api/v1/analysis/assistant")
                        .header("Authorization", "Bearer $tok")
                        .post(payload.toRequestBody(jsonType))
                        .build()
                } ?: return@withContext ApiResult.Error("Backend server URL not configured.")
                if (res.first !in 200..299) return@withContext ApiResult.Error(extractError(res.second, res.first), res.first)
                ApiResult.Success(gson.fromJson(res.second, AssistantResponse::class.java))
            } catch (e: IOException) {
                ApiResult.Error("Server offline: ${e.message ?: "connection failed"}")
            }
        }

    suspend fun scanChartScreenshot(
        imageBytes: ByteArray,
        filename: String,
        mimeType: String,
        symbolHint: String,
        timeframeHint: String,
    ): ApiResult<SignalDto> = withContext(Dispatchers.IO) {
        val fileBody = imageBytes.toRequestBody(mimeType.toMediaType())
        val form = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", filename, fileBody)
            .addFormDataPart("symbol_hint", symbolHint)
            .addFormDataPart("timeframe_hint", timeframeHint)
            .build()
        try {
            val res = executeAuthed { base, tok ->
                Request.Builder()
                    .url("$base/api/v1/scanner/chart")
                    .header("Authorization", "Bearer $tok")
                    .post(form)
                    .build()
            } ?: return@withContext ApiResult.Error("Backend server URL not configured.")
            if (res.first !in 200..299) return@withContext ApiResult.Error(extractError(res.second, res.first), res.first)
            ApiResult.Success(gson.fromJson(res.second, SignalDto::class.java))
        } catch (e: IOException) {
            ApiResult.Error("Server offline: ${e.message ?: "upload failed"}")
        }
    }

    suspend fun fetchSignalHistory(limit: Int = 50): ApiResult<List<SignalDto>> = withContext(Dispatchers.IO) {
        try {
            val res = executeAuthed { base, tok ->
                Request.Builder()
                    .url("$base/api/v1/analysis/signals?limit=$limit")
                    .header("Authorization", "Bearer $tok")
                    .get()
                    .build()
            } ?: return@withContext ApiResult.Error("Backend server URL not configured.")
            if (res.first !in 200..299) return@withContext ApiResult.Error(extractError(res.second, res.first), res.first)
            val listType = object : TypeToken<List<SignalDto>>() {}.type
            ApiResult.Success(gson.fromJson(res.second, listType))
        } catch (e: IOException) {
            ApiResult.Error("Server offline: ${e.message ?: "connection failed"}")
        }
    }

    suspend fun pullCloudSync(): ApiResult<SyncPullResponse> = withContext(Dispatchers.IO) {
        val since = prefs.lastSyncTimestamp
        val query = if (!since.isNullOrBlank()) "?since=$since&limit=100" else "?limit=100"
        try {
            val res = executeAuthed { base, tok ->
                Request.Builder()
                    .url("$base/api/v1/sync/pull$query")
                    .header("Authorization", "Bearer $tok")
                    .get()
                    .build()
            } ?: return@withContext ApiResult.Error("Backend server URL not configured.")
            if (res.first !in 200..299) return@withContext ApiResult.Error(extractError(res.second, res.first), res.first)
            val data = gson.fromJson(res.second, SyncPullResponse::class.java)
            prefs.lastSyncTimestamp = data.serverTimestamp
            ApiResult.Success(data)
        } catch (e: IOException) {
            ApiResult.Error("Server offline: ${e.message ?: "sync failed"}")
        }
    }

    suspend fun runBacktest(symbol: String, assetClass: String, timeframe: String, strategy: String, capital: Double): ApiResult<BacktestResponse> =
        withContext(Dispatchers.IO) {
            val payload = gson.toJson(
                mapOf(
                    "symbol" to symbol,
                    "asset_class" to assetClass,
                    "timeframe" to timeframe,
                    "strategy" to strategy,
                    "initial_capital" to capital,
                    "limit" to 300,
                )
            )
            try {
                val res = executeAuthed { base, tok ->
                    Request.Builder()
                        .url("$base/api/v1/backtest/run")
                        .header("Authorization", "Bearer $tok")
                        .post(payload.toRequestBody(jsonType))
                        .build()
                } ?: return@withContext ApiResult.Error("Backend server URL not configured.")
                if (res.first !in 200..299) return@withContext ApiResult.Error(extractError(res.second, res.first), res.first)
                ApiResult.Success(gson.fromJson(res.second, BacktestResponse::class.java))
            } catch (e: IOException) {
                ApiResult.Error("Server offline: ${e.message ?: "connection failed"}")
            }
        }

    suspend fun upsertApiKey(provider: String, apiKey: String): ApiResult<ApiKeyStatus> =
        withContext(Dispatchers.IO) {
            val payload = gson.toJson(mapOf("provider" to provider, "api_key" to apiKey))
            try {
                val res = executeAuthed { base, tok ->
                    Request.Builder()
                        .url("$base/api/v1/auth/api-keys")
                        .header("Authorization", "Bearer $tok")
                        .put(payload.toRequestBody(jsonType))
                        .build()
                } ?: return@withContext ApiResult.Error("Backend server URL not configured.")
                if (res.first !in 200..299) return@withContext ApiResult.Error(extractError(res.second, res.first), res.first)
                ApiResult.Success(gson.fromJson(res.second, ApiKeyStatus::class.java))
            } catch (e: IOException) {
                ApiResult.Error("Server offline: ${e.message ?: "vault update failed"}")
            }
        }

    suspend fun listApiKeys(): ApiResult<List<ApiKeyStatus>> = withContext(Dispatchers.IO) {
        try {
            val res = executeAuthed { base, tok ->
                Request.Builder()
                    .url("$base/api/v1/auth/api-keys")
                    .header("Authorization", "Bearer $tok")
                    .get()
                    .build()
            } ?: return@withContext ApiResult.Error("Backend server URL not configured.")
            if (res.first !in 200..299) return@withContext ApiResult.Error(extractError(res.second, res.first), res.first)
            val listType = object : TypeToken<List<ApiKeyStatus>>() {}.type
            ApiResult.Success(gson.fromJson(res.second, listType))
        } catch (e: IOException) {
            ApiResult.Error("Server offline: ${e.message ?: "connection failed"}")
        }
    }

    suspend fun logoutRemote() = withContext(Dispatchers.IO) {
        val base = baseUrl()
        val rt = prefs.refreshToken
        if (base != null && !rt.isNullOrBlank()) {
            try {
                val req = Request.Builder()
                    .url("$base/api/v1/auth/logout")
                    .post(gson.toJson(mapOf("refresh_token" to rt)).toRequestBody(jsonType))
                    .build()
                http.newCall(req).execute().close()
            } catch (_: Exception) {
            }
        }
        prefs.clearSession()
    }
}
