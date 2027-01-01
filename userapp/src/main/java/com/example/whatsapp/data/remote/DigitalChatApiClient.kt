package com.example.whatsapp.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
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

@Serializable
private data class TypingBody(val chatId: String, val typing: Boolean)

@Serializable
private data class ScheduleMessageBody(
    val chatId: String,
    val message: String,
    val scheduledFor: Long,
    val type: String = "TEXT"
)

@Serializable
private data class CallSignalBody(
    val toUserId: String,
    val kind: String,
    val data: String? = null
)

sealed interface SseEvent {
    data object Connected : SseEvent
    data class NewMessage(
        val chatId: String,
        val messageId: String,
        val senderId: String,
        val senderName: String,
        val text: String,
        val timestamp: Long
    ) : SseEvent
    data class Typing(val chatId: String, val userName: String, val typing: Boolean) : SseEvent
    data class Presence(val userId: String, val online: Boolean, val lastSeen: Long) : SseEvent
    data class CallSignal(
        val kind: String,
        val fromUserId: String,
        val fromName: String,
        val data: String?,
        val timestamp: Long
    ) : SseEvent
}

/**
 * HTTP client connecting Digital Chat Android to the self-hosted Node.js backend (/backend).
 * Validates URL schemes strictly and keeps timeouts tight so UI actions never block.
 */
object DigitalChatApiClient {
    const val DEFAULT_NGROK_FREE_DOMAIN = "https://composure-hatchet-parasail.ngrok-free.dev"
    private const val NGROK_SKIP_HEADER = "ngrok-skip-browser-warning"

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val ngrokInterceptor = okhttp3.Interceptor { chain ->
        val req = chain.request().newBuilder()
            .header(NGROK_SKIP_HEADER, "true")
            .build()
        chain.proceed(req)
    }
    private val client = OkHttpClient.Builder()
        .addInterceptor(ngrokInterceptor)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .writeTimeout(8, TimeUnit.SECONDS)
        .build()
    private val sseClient = OkHttpClient.Builder()
        .addInterceptor(ngrokInterceptor)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS) // Keep SSE stream open indefinitely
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

    suspend fun sendTyping(
        rawBaseUrl: String,
        token: String,
        chatId: String,
        typing: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl) ?: return@runCatching
            if (token.isBlank()) return@runCatching
            val body = json.encodeToString(TypingBody(chatId = chatId, typing = typing))
            val req = Request.Builder()
                .url("$baseUrl/api/realtime/typing")
                .header("Authorization", "Bearer $token")
                .post(body.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { /* fire-and-forget */ }
        }
    }

    suspend fun sendCallSignal(
        rawBaseUrl: String,
        token: String,
        toUserId: String,
        kind: String,
        data: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl) ?: return@runCatching
            if (token.isBlank() || toUserId.isBlank()) return@runCatching
            if (kind !in setOf("offer", "answer", "ice", "end")) error("Invalid call signal kind")
            val body = json.encodeToString(CallSignalBody(toUserId = toUserId, kind = kind, data = data))
            val req = Request.Builder()
                .url("$baseUrl/api/realtime/call-signal")
                .header("Authorization", "Bearer $token")
                .post(body.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Call signal HTTP ${res.code}")
            }
        }
    }

    suspend fun scheduleMessage(
        rawBaseUrl: String,
        token: String,
        chatId: String,
        message: String,
        scheduledForMs: Long
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl) ?: return@runCatching
            if (token.isBlank()) return@runCatching
            val body = json.encodeToString(
                ScheduleMessageBody(
                    chatId = chatId,
                    message = message,
                    scheduledFor = scheduledForMs
                )
            )
            val req = Request.Builder()
                .url("$baseUrl/api/scheduled")
                .header("Authorization", "Bearer $token")
                .post(body.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("Schedule HTTP ${res.code}")
            }
        }
    }

    /**
     * Opens a persistent Server-Sent Events stream against `/api/events` with bounded reconnect backoff.
     * Exits cleanly when the caller coroutine is cancelled.
     */
    suspend fun streamEvents(
        rawBaseUrl: String,
        token: String,
        onConnectionState: (Boolean) -> Unit,
        onEvent: (SseEvent) -> Unit
    ) = withContext(Dispatchers.IO) {
        val baseUrl = normalizeAndValidateBaseUrl(rawBaseUrl) ?: return@withContext
        if (token.isBlank()) return@withContext
        var backoffMs = 2_000L
        while (currentCoroutineContext().isActive) {
            try {
                val req = Request.Builder()
                    .url("$baseUrl/api/events")
                    .header("Authorization", "Bearer $token")
                    .header("Accept", "text/event-stream")
                    .build()
                sseClient.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) {
                        onConnectionState(false)
                    } else {
                        backoffMs = 2_000L
                        onConnectionState(true)
                        val source = res.body?.source()
                        var eventName = ""
                        val dataBuf = StringBuilder()
                        while (currentCoroutineContext().isActive && source != null && !source.exhausted()) {
                            val line = source.readUtf8Line() ?: break
                            when {
                                line.startsWith(":") -> Unit // heartbeat comment
                                line.startsWith("event:") -> eventName = line.removePrefix("event:").trim()
                                line.startsWith("data:") -> {
                                    if (dataBuf.isNotEmpty()) dataBuf.append('\n')
                                    dataBuf.append(line.removePrefix("data:").trim())
                                }
                                line.isEmpty() -> {
                                    if (eventName.isNotEmpty() && dataBuf.isNotEmpty()) {
                                        parseSseEvent(eventName, dataBuf.toString())?.let(onEvent)
                                    }
                                    eventName = ""
                                    dataBuf.clear()
                                }
                            }
                        }
                        onConnectionState(false)
                    }
                }
            } catch (_: Exception) {
                onConnectionState(false)
            }
            if (!currentCoroutineContext().isActive) break
            delay(backoffMs)
            backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
        }
        onConnectionState(false)
    }

    private fun parseSseEvent(event: String, rawData: String): SseEvent? {
        return runCatching {
            val obj = json.parseToJsonElement(rawData).jsonObject
            when (event) {
                "connected" -> SseEvent.Connected
                "message:new" -> SseEvent.NewMessage(
                    chatId = obj["chatId"]?.jsonPrimitive?.content.orEmpty(),
                    messageId = obj["id"]?.jsonPrimitive?.content.orEmpty(),
                    senderId = obj["senderId"]?.jsonPrimitive?.content.orEmpty(),
                    senderName = obj["senderName"]?.jsonPrimitive?.content.orEmpty(),
                    text = obj["message"]?.jsonPrimitive?.content.orEmpty(),
                    timestamp = obj["timestamp"]?.jsonPrimitive?.longOrNull ?: System.currentTimeMillis()
                ).takeIf { it.chatId.isNotEmpty() && it.messageId.isNotEmpty() }
                "typing:update" -> SseEvent.Typing(
                    chatId = obj["chatId"]?.jsonPrimitive?.content.orEmpty(),
                    userName = obj["name"]?.jsonPrimitive?.content.orEmpty(),
                    typing = obj["typing"]?.jsonPrimitive?.booleanOrNull ?: false
                ).takeIf { it.chatId.isNotEmpty() }
                "presence:update" -> SseEvent.Presence(
                    userId = obj["userId"]?.jsonPrimitive?.content.orEmpty(),
                    online = obj["online"]?.jsonPrimitive?.booleanOrNull ?: false,
                    lastSeen = obj["lastSeen"]?.jsonPrimitive?.longOrNull ?: System.currentTimeMillis()
                ).takeIf { it.userId.isNotEmpty() }
                "call:offer", "call:answer", "call:ice", "call:end" -> SseEvent.CallSignal(
                    kind = event.removePrefix("call:"),
                    fromUserId = obj["fromUserId"]?.jsonPrimitive?.content.orEmpty(),
                    fromName = obj["fromName"]?.jsonPrimitive?.content.orEmpty(),
                    data = obj["data"]?.jsonPrimitive?.content,
                    timestamp = obj["timestamp"]?.jsonPrimitive?.longOrNull ?: System.currentTimeMillis()
                ).takeIf { it.fromUserId.isNotEmpty() }
                else -> null
            }
        }.getOrNull()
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
