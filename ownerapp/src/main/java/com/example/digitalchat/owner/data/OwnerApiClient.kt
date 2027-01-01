package com.example.digitalchat.owner.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
data class OwnerSession(
    val baseUrl: String,
    val token: String,
    val userId: String,
    val name: String,
    val email: String,
    val role: String
)

data class OwnerOverview(
    val totalUsers: Int = 0,
    val onlineUsers: Int = 0,
    val totalChats: Int = 0,
    val totalGroups: Int = 0,
    val totalChannels: Int = 0,
    val runningBots: Int = 0,
    val pausedBots: Int = 0,
    val openReports: Int = 0,
    val dataBytes: Long = 0L,
    val backupsCount: Int = 0,
    val tunnelPublicUrl: String = "",
    val maintenanceMode: Boolean = false
)

data class LiveEvent(
    val id: String,
    val event: String,
    val summary: String,
    val timestamp: Long
)

data class ManagedUser(
    val id: String,
    val name: String,
    val username: String,
    val email: String,
    val bio: String,
    val role: String,
    val status: String,
    val isOnline: Boolean
)

data class ManagedChat(
    val chatId: String,
    val name: String,
    val type: String,
    val lastMessage: String,
    val lastTime: Long,
    val participantCount: Int
)

data class OwnerChatMessage(
    val id: String,
    val senderName: String,
    val message: String,
    val isOwnerAction: Boolean,
    val isBot: Boolean,
    val timestamp: Long
)

data class ManagedBot(
    val id: String,
    val name: String,
    val username: String,
    val status: String,
    val isVerified: Boolean,
    val messagesSent: Int,
    val updatesSent: Int
)

data class ManagedGroup(
    val id: String,
    val name: String,
    val slowModeSeconds: Int,
    val adminsOnlyMessaging: Boolean,
    val isFrozen: Boolean
)

data class ManagedChannel(
    val id: String,
    val name: String,
    val category: String,
    val isVerified: Boolean,
    val isSuspended: Boolean
)

data class ManagedReport(
    val id: String,
    val targetType: String,
    val targetId: String,
    val reason: String,
    val status: String
)

data class AuditItem(
    val id: String,
    val actorId: String,
    val action: String,
    val target: String,
    val timestamp: Long
)

data class BackupEntry(
    val backupId: String,
    val sizeBytes: Long,
    val createdAt: Long
)

object OwnerApiClient {
    const val DEFAULT_SERVER_URL = "https://composure-hatchet-parasail.ngrok-free.dev"
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true }

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("ngrok-skip-browser-warning", "true").build())
        }
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val sseClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("ngrok-skip-browser-warning", "true").build())
        }
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    fun normalizeUrl(raw: String): String? {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return null
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "https" && scheme != "http") return null
            if (uri.host.isNullOrBlank()) return null
            trimmed
        }.getOrNull()
    }

    private fun jsonBody(vararg pairs: Pair<String, Any?>): String {
        return buildString {
            append('{')
            pairs.forEachIndexed { idx, (k, v) ->
                if (idx > 0) append(',')
                append('"').append(k).append("\":")
                when (v) {
                    null -> append("null")
                    is Boolean, is Number -> append(v.toString())
                    else -> {
                        val escaped = v.toString().replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
                        append('"').append(escaped).append('"')
                    }
                }
            }
            append('}')
        }
    }

    suspend fun login(rawBaseUrl: String, email: String, password: String): Result<OwnerSession> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeUrl(rawBaseUrl) ?: error("رابط الخادم غير صالح")
            val req = Request.Builder()
                .url("$base/api/v1/auth/login")
                .post(jsonBody("email" to email.trim(), "password" to password).toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                val u = obj["user"]!!.jsonObject
                OwnerSession(
                    baseUrl = base,
                    token = obj["token"]!!.jsonPrimitive.content,
                    userId = u["id"]!!.jsonPrimitive.content,
                    name = u["name"]?.jsonPrimitive?.content.orEmpty(),
                    email = u["email"]?.jsonPrimitive?.content.orEmpty(),
                    role = u["role"]?.jsonPrimitive?.content ?: "USER"
                )
            }
        }
    }

    suspend fun claimOwnerRole(session: OwnerSession, passcode: String): Result<OwnerSession> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${session.baseUrl}/api/v1/owner/claim")
                .header("Authorization", "Bearer ${session.token}")
                .post(jsonBody("passcode" to passcode).toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                val u = obj["user"]!!.jsonObject
                session.copy(
                    token = obj["token"]!!.jsonPrimitive.content,
                    role = u["role"]?.jsonPrimitive?.content ?: "OWNER"
                )
            }
        }
    }

    suspend fun fetchOverview(s: OwnerSession): Result<Pair<OwnerOverview, List<AuditItem>>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${s.baseUrl}/api/v1/owner/overview")
                .header("Authorization", "Bearer ${s.token}")
                .get().build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                val st = obj["stats"]?.jsonObject
                val cfg = obj["platformConfig"]?.jsonObject
                val tun = obj["tunnel"]?.jsonObject
                val ov = OwnerOverview(
                    totalUsers = st?.get("totalUsers")?.jsonPrimitive?.intOrNull ?: 0,
                    onlineUsers = st?.get("onlineUsers")?.jsonPrimitive?.intOrNull ?: 0,
                    totalChats = st?.get("totalChats")?.jsonPrimitive?.intOrNull ?: 0,
                    totalGroups = st?.get("totalGroups")?.jsonPrimitive?.intOrNull ?: 0,
                    totalChannels = st?.get("totalChannels")?.jsonPrimitive?.intOrNull ?: 0,
                    runningBots = st?.get("runningBots")?.jsonPrimitive?.intOrNull ?: 0,
                    pausedBots = st?.get("pausedBots")?.jsonPrimitive?.intOrNull ?: 0,
                    openReports = st?.get("openReports")?.jsonPrimitive?.intOrNull ?: 0,
                    dataBytes = st?.get("dataBytes")?.jsonPrimitive?.longOrNull ?: 0L,
                    backupsCount = st?.get("backupsCount")?.jsonPrimitive?.intOrNull ?: 0,
                    tunnelPublicUrl = tun?.get("publicUrl")?.jsonPrimitive?.content.orEmpty(),
                    maintenanceMode = cfg?.get("maintenanceMode")?.jsonPrimitive?.booleanOrNull ?: false
                )
                val audits = obj["recentAudit"]?.jsonArray?.map { el ->
                    val a = el.jsonObject
                    AuditItem(
                        id = a["id"]?.jsonPrimitive?.content.orEmpty(),
                        actorId = a["actorId"]?.jsonPrimitive?.content.orEmpty(),
                        action = a["action"]?.jsonPrimitive?.content.orEmpty(),
                        target = a["target"]?.jsonPrimitive?.content.orEmpty(),
                        timestamp = a["timestamp"]?.jsonPrimitive?.longOrNull ?: 0L
                    )
                } ?: emptyList()
                ov to audits
            }
        }
    }

    suspend fun fetchUsers(s: OwnerSession, query: String = ""): Result<List<ManagedUser>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("${s.baseUrl}/api/v1/owner/users?q=$q")
                .header("Authorization", "Bearer ${s.token}")
                .get().build()
            client.newCall(req).execute().use { res ->
                val obj = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                obj["users"]?.jsonArray?.map { el ->
                    val u = el.jsonObject
                    ManagedUser(
                        id = u["id"]?.jsonPrimitive?.content.orEmpty(),
                        name = u["name"]?.jsonPrimitive?.content.orEmpty(),
                        username = u["username"]?.jsonPrimitive?.content.orEmpty(),
                        email = u["email"]?.jsonPrimitive?.content.orEmpty(),
                        bio = u["bio"]?.jsonPrimitive?.content.orEmpty(),
                        role = u["role"]?.jsonPrimitive?.content ?: "USER",
                        status = u["status"]?.jsonPrimitive?.content ?: "ACTIVE",
                        isOnline = u["isOnline"]?.jsonPrimitive?.booleanOrNull ?: false
                    )
                } ?: emptyList()
            }
        }
    }

    suspend fun updateUser(s: OwnerSession, userId: String, name: String, status: String, role: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("${s.baseUrl}/api/v1/owner/users/${URLEncoder.encode(userId, "UTF-8")}")
                    .header("Authorization", "Bearer ${s.token}")
                    .patch(jsonBody("name" to name, "status" to status, "role" to role).toRequestBody(jsonMedia))
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) error("HTTP ${res.code}")
                }
            }
        }

    suspend fun fetchChats(s: OwnerSession): Result<List<ManagedChat>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${s.baseUrl}/api/v1/owner/chats")
                .header("Authorization", "Bearer ${s.token}")
                .get().build()
            client.newCall(req).execute().use { res ->
                val obj = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                obj["chats"]?.jsonArray?.map { el ->
                    val c = el.jsonObject
                    ManagedChat(
                        chatId = c["chatId"]?.jsonPrimitive?.content.orEmpty(),
                        name = c["name"]?.jsonPrimitive?.content.orEmpty(),
                        type = c["type"]?.jsonPrimitive?.content ?: "DIRECT",
                        lastMessage = c["lastMessage"]?.jsonPrimitive?.content.orEmpty(),
                        lastTime = c["lastTime"]?.jsonPrimitive?.longOrNull ?: 0L,
                        participantCount = c["participantIds"]?.jsonArray?.size ?: 0
                    )
                } ?: emptyList()
            }
        }
    }

    suspend fun fetchChatMessages(s: OwnerSession, chatId: String): Result<List<OwnerChatMessage>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${s.baseUrl}/api/v1/owner/chats/${URLEncoder.encode(chatId, "UTF-8")}/messages")
                .header("Authorization", "Bearer ${s.token}")
                .get().build()
            client.newCall(req).execute().use { res ->
                val obj = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                obj["messages"]?.jsonArray?.map { el ->
                    val m = el.jsonObject
                    OwnerChatMessage(
                        id = m["id"]?.jsonPrimitive?.content.orEmpty(),
                        senderName = m["senderName"]?.jsonPrimitive?.content.orEmpty(),
                        message = m["message"]?.jsonPrimitive?.content.orEmpty(),
                        isOwnerAction = m["isOwnerAction"]?.jsonPrimitive?.booleanOrNull ?: false,
                        isBot = m["isBot"]?.jsonPrimitive?.booleanOrNull ?: false,
                        timestamp = m["timestamp"]?.jsonPrimitive?.longOrNull ?: 0L
                    )
                } ?: emptyList()
            }
        }
    }

    suspend fun sendOwnerMessage(s: OwnerSession, chatId: String, message: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${s.baseUrl}/api/v1/owner/chats/${URLEncoder.encode(chatId, "UTF-8")}/messages")
                .header("Authorization", "Bearer ${s.token}")
                .post(jsonBody("message" to message).toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("HTTP ${res.code}")
            }
        }
    }

    suspend fun fetchBots(s: OwnerSession): Result<List<ManagedBot>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${s.baseUrl}/api/v1/owner/bots")
                .header("Authorization", "Bearer ${s.token}")
                .get().build()
            client.newCall(req).execute().use { res ->
                val obj = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                obj["bots"]?.jsonArray?.map { el ->
                    val b = el.jsonObject
                    val st = b["stats"]?.jsonObject
                    ManagedBot(
                        id = b["id"]?.jsonPrimitive?.content.orEmpty(),
                        name = b["name"]?.jsonPrimitive?.content.orEmpty(),
                        username = b["username"]?.jsonPrimitive?.content.orEmpty(),
                        status = b["status"]?.jsonPrimitive?.content ?: "RUNNING",
                        isVerified = b["isVerified"]?.jsonPrimitive?.booleanOrNull ?: false,
                        messagesSent = st?.get("messagesSent")?.jsonPrimitive?.intOrNull ?: 0,
                        updatesSent = st?.get("updatesSent")?.jsonPrimitive?.intOrNull ?: 0
                    )
                } ?: emptyList()
            }
        }
    }

    suspend fun updateBot(s: OwnerSession, botId: String, status: String? = null, isVerified: Boolean? = null): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val pairs = mutableListOf<Pair<String, Any?>>()
                if (status != null) pairs += "status" to status
                if (isVerified != null) pairs += "isVerified" to isVerified
                val req = Request.Builder()
                    .url("${s.baseUrl}/api/v1/owner/bots/${URLEncoder.encode(botId, "UTF-8")}")
                    .header("Authorization", "Bearer ${s.token}")
                    .patch(jsonBody(*pairs.toTypedArray()).toRequestBody(jsonMedia))
                    .build()
                client.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) error("HTTP ${res.code}")
                }
            }
        }

    suspend fun fetchGroups(s: OwnerSession): Result<List<ManagedGroup>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("${s.baseUrl}/api/v1/owner/groups").header("Authorization", "Bearer ${s.token}").get().build()
            client.newCall(req).execute().use { res ->
                val obj = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
                if (!res.isSuccessful) error("HTTP ${res.code}")
                obj["groups"]?.jsonArray?.map { el ->
                    val g = el.jsonObject
                    ManagedGroup(
                        id = g["id"]?.jsonPrimitive?.content.orEmpty(),
                        name = g["name"]?.jsonPrimitive?.content.orEmpty(),
                        slowModeSeconds = g["slowModeSeconds"]?.jsonPrimitive?.intOrNull ?: 0,
                        adminsOnlyMessaging = g["adminsOnlyMessaging"]?.jsonPrimitive?.booleanOrNull ?: false,
                        isFrozen = g["isFrozen"]?.jsonPrimitive?.booleanOrNull ?: false
                    )
                } ?: emptyList()
            }
        }
    }

    suspend fun updateGroup(s: OwnerSession, groupId: String, slowModeSeconds: Int, isFrozen: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("${s.baseUrl}/api/v1/owner/groups/${URLEncoder.encode(groupId, "UTF-8")}")
                    .header("Authorization", "Bearer ${s.token}")
                    .patch(jsonBody("slowModeSeconds" to slowModeSeconds, "isFrozen" to isFrozen).toRequestBody(jsonMedia))
                    .build()
                client.newCall(req).execute().use { res -> if (!res.isSuccessful) error("HTTP ${res.code}") }
            }
        }

    suspend fun fetchChannels(s: OwnerSession): Result<List<ManagedChannel>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("${s.baseUrl}/api/v1/owner/channels").header("Authorization", "Bearer ${s.token}").get().build()
            client.newCall(req).execute().use { res ->
                val obj = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
                if (!res.isSuccessful) error("HTTP ${res.code}")
                obj["channels"]?.jsonArray?.map { el ->
                    val c = el.jsonObject
                    ManagedChannel(
                        id = c["id"]?.jsonPrimitive?.content.orEmpty(),
                        name = c["name"]?.jsonPrimitive?.content.orEmpty(),
                        category = c["category"]?.jsonPrimitive?.content.orEmpty(),
                        isVerified = c["isVerified"]?.jsonPrimitive?.booleanOrNull ?: false,
                        isSuspended = c["isSuspended"]?.jsonPrimitive?.booleanOrNull ?: false
                    )
                } ?: emptyList()
            }
        }
    }

    suspend fun fetchReports(s: OwnerSession): Result<List<ManagedReport>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("${s.baseUrl}/api/v1/owner/reports").header("Authorization", "Bearer ${s.token}").get().build()
            client.newCall(req).execute().use { res ->
                val obj = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
                if (!res.isSuccessful) error("HTTP ${res.code}")
                obj["reports"]?.jsonArray?.map { el ->
                    val r = el.jsonObject
                    ManagedReport(
                        id = r["id"]?.jsonPrimitive?.content.orEmpty(),
                        targetType = r["targetType"]?.jsonPrimitive?.content.orEmpty(),
                        targetId = r["targetId"]?.jsonPrimitive?.content.orEmpty(),
                        reason = r["reason"]?.jsonPrimitive?.content.orEmpty(),
                        status = r["status"]?.jsonPrimitive?.content ?: "OPEN"
                    )
                } ?: emptyList()
            }
        }
    }

    suspend fun resolveReport(s: OwnerSession, reportId: String, status: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${s.baseUrl}/api/v1/owner/reports/${URLEncoder.encode(reportId, "UTF-8")}")
                .header("Authorization", "Bearer ${s.token}")
                .patch(jsonBody("status" to status).toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { res -> if (!res.isSuccessful) error("HTTP ${res.code}") }
        }
    }

    suspend fun setMaintenanceMode(s: OwnerSession, enabled: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${s.baseUrl}/api/v1/owner/config")
                .header("Authorization", "Bearer ${s.token}")
                .patch(jsonBody("maintenanceMode" to enabled).toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { res -> if (!res.isSuccessful) error("HTTP ${res.code}") }
        }
    }

    suspend fun createBackup(s: OwnerSession): Result<BackupEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${s.baseUrl}/api/v1/owner/backups")
                .header("Authorization", "Bearer ${s.token}")
                .post("{}".toRequestBody(jsonMedia))
                .build()
            client.newCall(req).execute().use { res ->
                val obj = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                val b = obj["backup"]!!.jsonObject
                BackupEntry(
                    backupId = b["backupId"]?.jsonPrimitive?.content.orEmpty(),
                    sizeBytes = b["sizeBytes"]?.jsonPrimitive?.longOrNull ?: 0L,
                    createdAt = b["createdAt"]?.jsonPrimitive?.longOrNull ?: 0L
                )
            }
        }
    }

    suspend fun fetchBackups(s: OwnerSession): Result<List<BackupEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder().url("${s.baseUrl}/api/v1/owner/backups").header("Authorization", "Bearer ${s.token}").get().build()
            client.newCall(req).execute().use { res ->
                val obj = json.parseToJsonElement(res.body?.string().orEmpty()).jsonObject
                if (!res.isSuccessful) error("HTTP ${res.code}")
                obj["backups"]?.jsonArray?.map { el ->
                    val b = el.jsonObject
                    BackupEntry(
                        backupId = b["backupId"]?.jsonPrimitive?.content.orEmpty(),
                        sizeBytes = b["sizeBytes"]?.jsonPrimitive?.longOrNull ?: 0L,
                        createdAt = b["createdAt"]?.jsonPrimitive?.longOrNull ?: 0L
                    )
                } ?: emptyList()
            }
        }
    }

    suspend fun streamLiveEvents(
        s: OwnerSession,
        onConnected: (Boolean) -> Unit,
        onEvent: (LiveEvent) -> Unit
    ) = withContext(Dispatchers.IO) {
        var backoff = 2_000L
        while (currentCoroutineContext().isActive) {
            try {
                val req = Request.Builder()
                    .url("${s.baseUrl}/api/v1/owner/events/stream")
                    .header("Authorization", "Bearer ${s.token}")
                    .header("Accept", "text/event-stream")
                    .build()
                sseClient.newCall(req).execute().use { res ->
                    if (res.isSuccessful) {
                        backoff = 2_000L
                        onConnected(true)
                        val src = res.body?.source()
                        var evtName = ""
                        val dataBuf = StringBuilder()
                        while (currentCoroutineContext().isActive && src != null && !src.exhausted()) {
                            val line = src.readUtf8Line() ?: break
                            when {
                                line.startsWith(":") -> Unit
                                line.startsWith("event:") -> evtName = line.removePrefix("event:").trim()
                                line.startsWith("data:") -> dataBuf.append(line.removePrefix("data:").trim())
                                line.isEmpty() -> {
                                    if (evtName == "live" && dataBuf.isNotEmpty()) {
                                        runCatching {
                                            val o = json.parseToJsonElement(dataBuf.toString()).jsonObject
                                            LiveEvent(
                                                id = o["id"]?.jsonPrimitive?.content.orEmpty(),
                                                event = o["event"]?.jsonPrimitive?.content.orEmpty(),
                                                summary = o["payload"]?.toString().orEmpty().take(120),
                                                timestamp = o["timestamp"]?.jsonPrimitive?.longOrNull ?: System.currentTimeMillis()
                                            )
                                        }.onSuccess(onEvent)
                                    }
                                    evtName = ""
                                    dataBuf.clear()
                                }
                            }
                        }
                    }
                    onConnected(false)
                }
            } catch (_: Exception) {
                onConnected(false)
            }
            if (!currentCoroutineContext().isActive) break
            delay(backoff)
            backoff = (backoff * 2).coerceAtMost(20_000L)
        }
        onConnected(false)
    }
}
