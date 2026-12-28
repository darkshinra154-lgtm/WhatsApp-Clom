package com.example.whatsapp.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.util.concurrent.TimeUnit

@Serializable
data class ServerHealthResult(
    val ok: Boolean,
    val service: String = "",
    val version: String = "",
    val latencyMs: Long = 0L,
    val error: String = ""
)

@Serializable
data class ServerAuthResult(
    val token: String,
    val userId: String,
    val userName: String,
    val email: String,
    val role: String
)

@Serializable
private data class AuthLoginBody(val email: String, val password: String)

@Serializable
private data class AuthRegisterBody(
    val name: String,
    val email: String,
    val password: String,
    val phone: String = ""
)

@Serializable
private data class SyncMessageBody(
    val id: String,
    val message: String,
    val type: String,
    val chatName: String,
    val isGroup: Boolean = false,
    val isViewOnce: Boolean = false,
    val replyToId: String? = null
)

/**
 * HTTP client connecting Digital Chat Android to the self-hosted Node.js backend (/backend).
 * Validates URL schemes strictly and keeps timeouts tight so UI actions never block.
 */
object DigitalChatApiClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()

    fun normalizeAndValidateBaseUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "https" && scheme != "http") return null
            if (uri.host.isNullOrBlank()) return null
            trimmed
        }.getOrNull()
    }

    suspend fun checkHealth(rawBaseUrl: String): ServerHealthResult = withContext(Dispatchers.IO) {
        val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl)
            ?: return@withContext ServerHealthResult(ok = false, error = "Invalid URL (use https:// or http://)")
        val start = System.currentTimeMillis()
        runCatching {
            val req = Request.Builder()
                .url("$baseUrl/api/health")
                .get()
                .build()
            client.newCall(req).execute().use { res ->
                val latency = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                val bodyStr = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    ServerHealthResult(ok = false, latencyMs = latency, error = "HTTP ${res.code}")
                } else {
                    val obj = json.parseToJsonElement(bodyStr).jsonObject
                    val status = obj["status"]?.jsonPrimitive?.content.orEmpty()
                    val service = obj["service"]?.jsonPrimitive?.content.orEmpty()
                    val version = obj["version"]?.jsonPrimitive?.content.orEmpty()
                    ServerHealthResult(
                        ok = status == "ok",
                        service = service,
                        version = version,
                        latencyMs = latency,
                        error = if (status == "ok") "" else "Unexpected response"
                    )
                }
            }
        }.getOrElse { err ->
            ServerHealthResult(
                ok = false,
                latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(0L),
                error = err.localizedMessage ?: "Connection failed"
            )
        }
    }

    suspend fun login(
        rawBaseUrl: String,
        email: String,
        password: String
    ): Result<ServerAuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl)
                ?: error("Invalid server URL")
            val payload = json.encodeToString(AuthLoginBody(email.trim(), password))
            val req = Request.Builder()
                .url("$baseUrl/api/auth/login")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            executeAuth(req)
        }
    }

    suspend fun register(
        rawBaseUrl: String,
        name: String,
        email: String,
        password: String,
        phone: String = ""
    ): Result<ServerAuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl)
                ?: error("Invalid server URL")
            val payload = json.encodeToString(AuthRegisterBody(name.trim(), email.trim(), password, phone.trim()))
            val req = Request.Builder()
                .url("$baseUrl/api/auth/register")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            executeAuth(req)
        }
    }

    suspend fun syncMessage(
        rawBaseUrl: String,
        token: String,
        chatId: String,
        chatName: String,
        isGroup: Boolean,
        messageId: String,
        text: String,
        type: String,
        isViewOnce: Boolean = false,
        replyToId: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl) ?: return@runCatching
            if (token.isBlank()) return@runCatching
            val safeChatId = java.net.URLEncoder.encode(chatId, "UTF-8")
            val body = json.encodeToString(
                SyncMessageBody(
                    id = messageId,
                    message = text,
                    type = type,
                    chatName = chatName,
                    isGroup = isGroup,
                    isViewOnce = isViewOnce,
                    replyToId = replyToId
                )
            )
            val req = Request.Builder()
                .url("$baseUrl/api/chats/$safeChatId/messages")
                .header("Authorization", "Bearer $token")
                .post(body.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Sync HTTP ${res.code}")
            }
        }
    }

    private fun executeAuth(request: Request): ServerAuthResult {
        client.newCall(request).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
            if (!res.isSuccessful) {
                val msg = obj?.get("error")?.jsonPrimitive?.content ?: "HTTP ${res.code}"
                error(msg)
            }
            val token = obj?.get("token")?.jsonPrimitive?.content.orEmpty()
            val userObj = obj?.get("user")?.jsonObject ?: error("Missing user payload")
            return ServerAuthResult(
                token = token,
                userId = userObj["id"]?.jsonPrimitive?.content.orEmpty(),
                userName = userObj["name"]?.jsonPrimitive?.content.orEmpty(),
                email = userObj["email"]?.jsonPrimitive?.content.orEmpty(),
                role = userObj["role"]?.jsonPrimitive?.content ?: "USER"
            )
        }
    }
}
