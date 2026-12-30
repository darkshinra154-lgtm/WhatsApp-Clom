package com.example.whatsapp.models

import kotlinx.serialization.Serializable

@Serializable
enum class MessageType {
    TEXT,
    IMAGE,
    VOICE,
    DOCUMENT,
    POLL,
    EVENT,
    SYSTEM,
    CONTACT,
    LOCATION,
    PRODUCT,
    STICKER
}

@Serializable
enum class MessageStatus {
    PENDING,
    SENDING,
    SENT,
    DELIVERED,
    READ,
    PLAYED,
    FAILED
}

@Serializable
data class Message(
    val senderPhoneNumber: String = "",
    val message: String = "",
    val timestamp: Long = 0L,
    val id: String = "",
    val senderName: String = "",
    val type: MessageType = MessageType.TEXT,
    val status: MessageStatus = MessageStatus.SENT,
    val replyToId: String? = null,
    val replyToText: String? = null,
    val replyToSender: String? = null,
    val reactions: Map<String, List<String>> = emptyMap(),
    val isEdited: Boolean = false,
    val editedAt: Long? = null,
    val isPinned: Boolean = false,
    val isStarred: Boolean = false,
    val isDeletedForEveryone: Boolean = false,
    val isForwarded: Boolean = false,
    val mediaUri: String? = null,
    val voiceDurationSec: Int = 0,
    val documentName: String? = null,
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVotes: Map<String, List<String>> = emptyMap(),
    val eventTitle: String? = null,
    val eventDate: String? = null,
    val eventLocation: String? = null,
    val eventRsvps: Map<String, String> = emptyMap(),
    val translatedText: String? = null,
    val translatedLang: String? = null,
    val expiresAt: Long? = null,
    val isViewOnce: Boolean = false,
    val isViewedOnce: Boolean = false,
    val contactName: String? = null,
    val contactPhone: String? = null,
    val locationLabel: String? = null,
    val locationCoords: String? = null,
    val productId: String? = null,
    val productName: String? = null,
    val productPrice: Double = 0.0,
    val productCurrency: String = "USD",
    val stickerEmoji: String? = null,
    val stickerPack: String? = null,
    val deliveredAt: Long? = null,
    val readAt: Long? = null
)
