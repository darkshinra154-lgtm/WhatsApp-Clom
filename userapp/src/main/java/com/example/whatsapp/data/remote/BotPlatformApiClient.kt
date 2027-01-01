package com.example.whatsapp.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
private data class FirebaseExchangeBody(val idToken: String, val name: String = "", val phone: String = "")

@Serializable
private data class CreateBotBody(
    val name: String,
    val username: String,
    val description: String = "",
    val category: String = "UTILITY",
    val privacyMode: String = "COMMANDS_ONLY",
    val allowGroups: Boolean = true,
    val isPublic: Boolean = false
)

@Serializable
private data class BotCallbackBody(val callbackData: String, val messageId: String = "")

@Serializable
private data class WebhookBody(val url: String, val secret: String = "")

@Serializable
private data class BotTextBody(val message: String)

/**
 * Dedicated client for Firebase Auth exchange and Telegram-style Bot Platform API
 * served by Digital Chat Node.js server (/api/v1/bots endpoints, /api/v1/auth/firebase).
 */
object BotPlatformApiClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("ngrok-skip-browser-warning", "true")
                    .build()
            )
        }
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private fun cleanBase(raw: String): String =
        DigitalChatApiClient.normalizeAndValidateBaseUrl(raw)
            ?: error("رابط الخادم غير صالح")

    suspend fun exchangeFirebaseIdToken(
        rawBaseUrl: String,
        firebaseIdToken: String,
        displayName: String = ""
    ): Result<ServerAuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBase(rawBaseUrl)
            val payload = json.encodeToString(FirebaseExchangeBody(firebaseIdToken, displayName))
            val req = Request.Builder()
                .url("$base/api/v1/auth/firebase")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                val userObj = obj["user"]!!.jsonObject
                ServerAuthResult(
                    token = obj["token"]!!.jsonPrimitive.content,
                    userId = userObj["id"]!!.jsonPrimitive.content,
                    userName = userObj["name"]?.jsonPrimitive?.content.orEmpty(),
                    email = userObj["email"]?.jsonPrimitive?.content.orEmpty(),
                    role = userObj["role"]?.jsonPrimitive?.content ?: "USER"
                )
            }
        }
    }

    suspend fun listMyBots(rawBaseUrl: String, token: String): Result<List<BotSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBase(rawBaseUrl)
            val req = Request.Builder()
                .url("$base/api/v1/bots")
                .header("Authorization", "Bearer $token")
                .get().build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                obj["bots"]?.jsonArray?.map { json.decodeFromString<BotSummary>(it.toString()) } ?: emptyList()
            }
        }
    }

    suspend fun listStoreBots(rawBaseUrl: String, token: String, query: String = ""): Result<List<BotSummary>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBase(rawBaseUrl)
            val q = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("$base/api/v1/bots/store?q=$q")
                .header("Authorization", "Bearer $token")
                .get().build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                obj["bots"]?.jsonArray?.map { json.decodeFromString<BotSummary>(it.toString()) } ?: emptyList()
            }
        }
    }

    suspend fun createBot(
        rawBaseUrl: String,
        token: String,
        name: String,
        username: String,
        description: String,
        category: String,
        privacyMode: String,
        allowGroups: Boolean,
        isPublic: Boolean
    ): Result<BotCreateResult> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBase(rawBaseUrl)
            val payload = json.encodeToString(
                CreateBotBody(name, username, description, category, privacyMode, allowGroups, isPublic)
            )
            val req = Request.Builder()
                .url("$base/api/v1/bots")
                .header("Authorization", "Bearer $token")
                .post(payload.toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                BotCreateResult(
                    bot = json.decodeFromString(obj["bot"].toString()),
                    token = obj["token"]?.jsonPrimitive?.content.orEmpty(),
                    tokenMeta = obj["tokenMeta"]?.let { json.decodeFromString(it.toString()) } ?: BotTokenMeta()
                )
            }
        }
    }

    suspend fun toggleBotPause(rawBaseUrl: String, token: String, botId: String, pause: Boolean): Result<BotSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = cleanBase(rawBaseUrl)
                val action = if (pause) "pause" else "resume"
                val req = Request.Builder()
                    .url("$base/api/v1/bots/${URLEncoder.encode(botId, "UTF-8")}/$action")
                    .header("Authorization", "Bearer $token")
                    .post("{}".toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    val obj = json.parseToJsonElement(raw).jsonObject
                    if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                    json.decodeFromString(obj["bot"].toString())
                }
            }
        }

    suspend fun deleteBot(rawBaseUrl: String, token: String, botId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBase(rawBaseUrl)
            val req = Request.Builder()
                .url("$base/api/v1/bots/${URLEncoder.encode(botId, "UTF-8")}")
                .header("Authorization", "Bearer $token")
                .delete().build()
            client.newCall(req).execute().use { res ->
                if (!res.isSuccessful) error("HTTP ${res.code}")
            }
        }
    }

    suspend fun listBotTokens(rawBaseUrl: String, token: String, botId: String): Result<List<BotTokenMeta>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBase(rawBaseUrl)
            val req = Request.Builder()
                .url("$base/api/v1/bots/${URLEncoder.encode(botId, "UTF-8")}/tokens")
                .header("Authorization", "Bearer $token")
                .get().build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                obj["tokens"]?.jsonArray?.map { json.decodeFromString<BotTokenMeta>(it.toString()) } ?: emptyList()
            }
        }
    }

    suspend fun rotateBotToken(rawBaseUrl: String, token: String, botId: String, tokenId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBase(rawBaseUrl)
            val req = Request.Builder()
                .url("$base/api/v1/bots/${URLEncoder.encode(botId, "UTF-8")}/tokens/${URLEncoder.encode(tokenId, "UTF-8")}/rotate")
                .header("Authorization", "Bearer $token")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                obj["token"]!!.jsonPrimitive.content
            }
        }
    }

    suspend fun setWebhook(rawBaseUrl: String, token: String, botId: String, url: String, secret: String): Result<BotWebhookInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = cleanBase(rawBaseUrl)
                val payload = json.encodeToString(WebhookBody(url.trim(), secret.trim()))
                val req = Request.Builder()
                    .url("$base/api/v1/bots/${URLEncoder.encode(botId, "UTF-8")}/webhook")
                    .header("Authorization", "Bearer $token")
                    .put(payload.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    val obj = json.parseToJsonElement(raw).jsonObject
                    if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                    val w = obj["webhook"]?.jsonObject
                    BotWebhookInfo(
                        url = w?.get("url")?.jsonPrimitive?.content.orEmpty(),
                        enabled = w?.get("enabled")?.jsonPrimitive?.booleanOrNull ?: true
                    )
                }
            }
        }

    suspend fun getBotLogs(rawBaseUrl: String, token: String, botId: String): Result<List<BotLogEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBase(rawBaseUrl)
            val req = Request.Builder()
                .url("$base/api/v1/bots/${URLEncoder.encode(botId, "UTF-8")}/logs")
                .header("Authorization", "Bearer $token")
                .get().build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                obj["logs"]?.jsonArray?.map { json.decodeFromString<BotLogEntry>(it.toString()) } ?: emptyList()
            }
        }
    }

    suspend fun startBotChat(rawBaseUrl: String, token: String, botId: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBase(rawBaseUrl)
            val req = Request.Builder()
                .url("$base/api/v1/bots/${URLEncoder.encode(botId, "UTF-8")}/start")
                .header("Authorization", "Bearer $token")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                obj["chat"]!!.jsonObject["chatId"]!!.jsonPrimitive.content
            }
        }
    }

    suspend fun getBotChatMessages(rawBaseUrl: String, token: String, chatId: String): Result<List<BotChatMessage>> = withContext(Dispatchers.IO) {
        runCatching {
            val base = cleanBase(rawBaseUrl)
            val req = Request.Builder()
                .url("$base/api/v1/chats/${URLEncoder.encode(chatId, "UTF-8")}/messages")
                .header("Authorization", "Bearer $token")
                .get().build()
            client.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                val obj = json.parseToJsonElement(raw).jsonObject
                if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                obj["messages"]?.jsonArray?.map { json.decodeFromString<BotChatMessage>(it.toString()) } ?: emptyList()
            }
        }
    }

    suspend fun sendBotChatMessage(rawBaseUrl: String, token: String, chatId: String, text: String): Result<List<BotChatMessage>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = cleanBase(rawBaseUrl)
                val payload = json.encodeToString(BotTextBody(text))
                val req = Request.Builder()
                    .url("$base/api/v1/chats/${URLEncoder.encode(chatId, "UTF-8")}/messages")
                    .header("Authorization", "Bearer $token")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    val obj = json.parseToJsonElement(raw).jsonObject
                    if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                    val out = mutableListOf<BotChatMessage>()
                    obj["message"]?.let { out.add(json.decodeFromString(it.toString())) }
                    obj["botReply"]?.let { out.add(json.decodeFromString(it.toString())) }
                    out
                }
            }
        }

    suspend fun sendBotCallback(rawBaseUrl: String, token: String, chatId: String, callbackData: String, messageId: String = ""): Result<BotChatMessage?> =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = cleanBase(rawBaseUrl)
                val payload = json.encodeToString(BotCallbackBody(callbackData, messageId))
                val req = Request.Builder()
                    .url("$base/api/v1/chats/${URLEncoder.encode(chatId, "UTF-8")}/bot-callback")
                    .header("Authorization", "Bearer $token")
                    .post(payload.toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { res ->
                    val raw = res.body?.string().orEmpty()
                    val obj = json.parseToJsonElement(raw).jsonObject
                    if (!res.isSuccessful) error(obj["error"]?.jsonPrimitive?.content ?: "HTTP ${res.code}")
                    obj["reply"]?.let { json.decodeFromString<BotChatMessage>(it.toString()) }
                }
            }
        }
}
