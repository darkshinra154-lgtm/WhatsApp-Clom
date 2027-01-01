package com.example.whatsapp.data.remote

import kotlinx.serialization.Serializable

@Serializable
data class BotCommandItem(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val language: String = "ar",
    val scope: String = "ALL"
)

@Serializable
data class BotStats(
    val updatesSent: Int = 0,
    val messagesSent: Int = 0,
    val activeUsers: Int = 0,
    val errors: Int = 0
)

@Serializable
data class BotSummary(
    val id: String = "",
    val userId: String = "",
    val ownerId: String = "",
    val name: String = "",
    val username: String = "",
    val category: String = "UTILITY",
    val description: String = "",
    val about: String = "",
    val allowGroups: Boolean = true,
    val allowChannels: Boolean = false,
    val privacyMode: String = "COMMANDS_ONLY",
    val isPublic: Boolean = false,
    val isVerified: Boolean = false,
    val status: String = "RUNNING",
    val commands: List<BotCommandItem> = emptyList(),
    val stats: BotStats = BotStats(),
    val createdAt: Long = 0L,
    val lastActiveAt: Long = 0L
)

@Serializable
data class BotTokenMeta(
    val id: String = "",
    val botId: String = "",
    val name: String = "",
    val environment: String = "production",
    val prefix: String = "",
    val scopes: List<String> = emptyList(),
    val revokedAt: Long? = null,
    val createdAt: Long = 0L,
    val lastUsedAt: Long? = null
)

@Serializable
data class BotCreateResult(
    val bot: BotSummary,
    val token: String = "",
    val tokenMeta: BotTokenMeta = BotTokenMeta()
)

@Serializable
data class BotInlineButton(
    val text: String = "",
    val type: String = "callback",
    val callbackData: String = "",
    val url: String = "",
    val copyText: String = "",
    val query: String = ""
)

@Serializable
data class BotChatMessage(
    val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val isBot: Boolean = false,
    val message: String = "",
    val timestamp: Long = 0L,
    val inlineKeyboard: List<List<BotInlineButton>>? = null
)

@Serializable
data class BotWebhookInfo(
    val url: String = "",
    val enabled: Boolean = false,
    val lastSuccessAt: Long? = null,
    val lastError: String = ""
)

@Serializable
data class BotLogEntry(
    val id: String = "",
    val botId: String = "",
    val level: String = "INFO",
    val message: String = "",
    val timestamp: Long = 0L
)
