package com.example.whatsapp.models

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Serializable
enum class AppFontScale(val scale: Float) {
    SMALL(0.90f),
    NORMAL(1.0f),
    LARGE(1.16f)
}

@Serializable
enum class AppThemePreset(val id: String, val labelEn: String, val labelAr: String) {
    EMERALD("emerald", "Emerald", "زمردي"),
    CLASSIC("classic", "Classic", "كلاسيكي"),
    OCEAN("ocean", "Ocean", "محيطي"),
    ROYAL("royal", "Royal", "ملكي")
}

@Serializable
enum class BubbleStyle(val id: String, val labelEn: String, val labelAr: String) {
    GRADIENT("gradient", "Gradient", "متدرجة"),
    CLASSIC_TAIL("classic_tail", "Classic Tail", "ذيل كلاسيكي"),
    GLASS_OUTLINE("glass_outline", "Glass Outline", "زجاجية")
}

@Serializable
enum class ChatWallpaper(val id: String, val label: String) {
    CLASSIC("classic", "Classic"),
    EMERALD("emerald", "Emerald"),
    MIDNIGHT("midnight", "Midnight"),
    OCEAN("ocean", "Ocean"),
    SAND("sand", "Sand"),
    MINIMAL("minimal", "Minimal")
}

@Serializable
enum class GroupRole {
    OWNER,
    ADMIN,
    MODERATOR,
    MEMBER
}

@Serializable
data class GroupPermissions(
    val membersCanSendMessages: Boolean = true,
    val membersCanEditInfo: Boolean = false,
    val membersCanAddMembers: Boolean = true,
    val membersCanCreatePolls: Boolean = true,
    val membersCanPinMessages: Boolean = false,
    val requireJoinApproval: Boolean = false
)

@Serializable
data class GroupMember(
    val id: String,
    val name: String,
    val role: GroupRole = GroupRole.MEMBER,
    val tag: String = "",
    val isMuted: Boolean = false
)

@Serializable
data class GroupJoinRequest(
    val id: String,
    val userId: String,
    val name: String,
    val note: String = "",
    val requestedAt: Long = System.currentTimeMillis()
)

@Serializable
data class GroupBannedMember(
    val userId: String,
    val name: String,
    val reason: String = "",
    val bannedAt: Long = System.currentTimeMillis()
)

@Serializable
data class GroupEntity(
    val id: String,
    val name: String,
    val description: String = "",
    val inviteCode: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val ownerId: String = "me",
    val members: List<GroupMember> = emptyList(),
    val permissions: GroupPermissions = GroupPermissions(),
    val slowModeSeconds: Int = 0,
    val joinRequests: List<GroupJoinRequest> = emptyList(),
    val bannedMembers: List<GroupBannedMember> = emptyList(),
    val lastMemberMessageAt: Map<String, Long> = emptyMap()
)

@Serializable
data class ChatMeta(
    val chatId: String,
    val name: String = "",
    val isGroup: Boolean = false,
    val lastMessage: String = "",
    val lastTime: Long = 0L,
    val unreadCount: Int = 0,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isMuted: Boolean = false,
    val isFavorite: Boolean = false,
    val isLocked: Boolean = false,
    val autoTranslate: Boolean = false,
    val disappearingSeconds: Long = 0L,
    val labelIds: List<String> = emptyList(),
    val draftText: String = "",
    val lastSeenAt: Long = 0L,
    val isOnline: Boolean = false
)

@Serializable
data class CommunityEntity(
    val id: String,
    val name: String,
    val description: String = "",
    val memberCount: Int = 1,
    val announcementText: String = "",
    val subgroupIds: List<String> = emptyList(),
    val subgroupNames: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class ChannelPost(
    val id: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val reactions: Map<String, Int> = emptyMap(),
    val userReaction: String? = null,
    val pollQuestion: String? = null,
    val pollOptions: List<String> = emptyList(),
    val pollVotes: Map<String, List<String>> = emptyMap()
)

@Serializable
data class ChannelEntity(
    val id: String,
    val name: String,
    val description: String = "",
    val category: String = "General",
    val isVerified: Boolean = false,
    val followersCount: Int = 0,
    val isFollowing: Boolean = false,
    val isMuted: Boolean = false,
    val isOwner: Boolean = false,
    val posts: List<ChannelPost> = emptyList()
)

@Serializable
data class StatusEntity(
    val id: String,
    val authorId: String,
    val authorName: String,
    val text: String = "",
    val imageUri: String? = null,
    val audioUri: String? = null,
    val audioDurationSec: Int = 0,
    val backgroundHex: Long = 0xFF008169,
    val createdAt: Long = System.currentTimeMillis(),
    val expiresAt: Long = System.currentTimeMillis() + 86_400_000L,
    val audience: String = "contacts",
    val excludedIds: List<String> = emptyList(),
    val viewsCount: Int = 0,
    val isViewedByMe: Boolean = false,
    val reactions: List<String> = emptyList(),
    val replies: List<String> = emptyList(),
    val avatarResName: String = "profile_placeholder"
)

@Serializable
data class CallRecord(
    val id: String,
    val contactName: String,
    val contactId: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isVideo: Boolean = false,
    val isMissed: Boolean = false,
    val isOutgoing: Boolean = true,
    val durationSec: Int = 0,
    val callLink: String? = null,
    val avatarResName: String = "profile_placeholder"
)

@Serializable
data class BlockedContact(
    val id: String,
    val name: String,
    val blockedAt: Long = System.currentTimeMillis()
)

@Serializable
data class ReportEntry(
    val id: String,
    val targetId: String,
    val targetType: String,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis(),
    val status: String = "OPEN",
    val severity: String = "MEDIUM",
    val adminNote: String = ""
)

@Serializable
data class ContactEntity(
    val id: String,
    val name: String,
    val username: String = "",
    val phone: String = "",
    val bio: String = "",
    val isFavorite: Boolean = false,
    val isRegistered: Boolean = true,
    val avatarResName: String = "profile_placeholder"
)

@Serializable
data class BroadcastMessageLog(
    val id: String,
    val text: String,
    val recipientCount: Int,
    val sentAt: Long = System.currentTimeMillis()
)

@Serializable
data class BroadcastList(
    val id: String,
    val name: String,
    val recipientIds: List<String> = emptyList(),
    val history: List<BroadcastMessageLog> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class BusinessProfile(
    val businessName: String = "My Studio Store",
    val category: String = "Digital & Retail",
    val description: String = "Fast support, curated products, and instant order tracking.",
    val address: String = "Downtown Business District",
    val email: String = "hello@example.app",
    val website: String = "https://example.app",
    val workingHours: String = "Sun–Thu • 09:00–18:00",
    val holidayNote: String = "",
    val isVerifiedLocal: Boolean = false
)

@Serializable
data class CatalogProduct(
    val id: String,
    val name: String,
    val description: String = "",
    val price: Double = 0.0,
    val currency: String = "USD",
    val sku: String = "",
    val category: String = "General",
    val isAvailable: Boolean = true,
    val isHidden: Boolean = false,
    val imageUri: String? = null
)

@Serializable
data class CartItem(
    val productId: String,
    val quantity: Int = 1
)

@Serializable
enum class OrderStatus {
    PENDING,
    CONFIRMED,
    COMPLETED,
    CANCELLED
}

@Serializable
data class OrderEntity(
    val id: String,
    val items: List<CartItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discountPercent: Double = 0.0,
    val shippingFee: Double = 0.0,
    val total: Double = 0.0,
    val currency: String = "USD",
    val customerName: String = "Guest Customer",
    val status: OrderStatus = OrderStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class QuickReply(
    val id: String,
    val shortcut: String,
    val message: String,
    val category: String = "General"
)

@Serializable
data class CustomerLabel(
    val id: String,
    val name: String,
    val colorHex: Long = 0xFF008169
)

@Serializable
data class LinkedDevice(
    val id: String,
    val deviceName: String,
    val platform: String = "Android",
    val pairingCode: String = "",
    val lastActiveAt: Long = System.currentTimeMillis(),
    val isCurrent: Boolean = false,
    val isActive: Boolean = true
)

@Serializable
data class AuditLogEntry(
    val id: String,
    val actor: String = "Owner",
    val action: String,
    val target: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class AdminSystemSettings(
    val maintenanceMode: Boolean = false,
    val appVersion: String = "2.4.0",
    val allowGuestMode: Boolean = true,
    val autoModerationNotice: Boolean = true
)

@Serializable
data class AppSettings(
    val languageCode: String = "en",
    val translationTargetCode: String = "ar",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePreset: AppThemePreset = AppThemePreset.EMERALD,
    val bubbleStyle: BubbleStyle = BubbleStyle.CLASSIC_TAIL,
    val fontScale: AppFontScale = AppFontScale.NORMAL,
    val wallpaper: ChatWallpaper = ChatWallpaper.CLASSIC,
    val readReceipts: Boolean = true,
    val lastSeenVisibility: String = "Everyone",
    val profilePhotoVisibility: String = "Everyone",
    val aboutVisibility: String = "Everyone",
    val statusVisibility: String = "Contacts",
    val groupsAddPermission: String = "Everyone",
    val silenceUnknownCallers: Boolean = false,
    val messageNotifications: Boolean = true,
    val groupNotifications: Boolean = true,
    val callNotifications: Boolean = true,
    val reactionNotifications: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val previewEnabled: Boolean = true,
    val hdMediaUpload: Boolean = true,
    val twoStepPin: String = "",
    val appLockPin: String = "1234",
    val lastBackupAt: Long = 0L,
    val greetingEnabled: Boolean = true,
    val greetingText: String = "Welcome! Thanks for reaching out. How can we help today?",
    val awayEnabled: Boolean = false,
    val awayText: String = "We are currently away and will reply during working hours.",
    val awaySchedule: String = "18:00–09:00",
    val serverUrl: String = "",
    val serverSyncEnabled: Boolean = false,
    val biometricLockEnabled: Boolean = true
)

@Serializable
enum class ScheduledMessageStatus {
    SCHEDULED,
    SENT,
    CANCELLED
}

@Serializable
data class ScheduledMessage(
    val id: String,
    val chatId: String,
    val chatName: String,
    val text: String,
    val scheduledFor: Long,
    val status: ScheduledMessageStatus = ScheduledMessageStatus.SCHEDULED,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class PlatformSnapshot(
    val settings: AppSettings = AppSettings(),
    val chats: Map<String, ChatMeta> = emptyMap(),
    val messages: Map<String, List<Message>> = emptyMap(),
    val scheduledMessages: List<ScheduledMessage> = emptyList(),
    val groups: List<GroupEntity> = emptyList(),
    val communities: List<CommunityEntity> = emptyList(),
    val channels: List<ChannelEntity> = emptyList(),
    val statuses: List<StatusEntity> = emptyList(),
    val calls: List<CallRecord> = emptyList(),
    val blocked: List<BlockedContact> = emptyList(),
    val reports: List<ReportEntry> = emptyList(),
    val contacts: List<ContactEntity> = emptyList(),
    val broadcasts: List<BroadcastList> = emptyList(),
    val businessProfile: BusinessProfile = BusinessProfile(),
    val catalog: List<CatalogProduct> = emptyList(),
    val cart: List<CartItem> = emptyList(),
    val orders: List<OrderEntity> = emptyList(),
    val quickReplies: List<QuickReply> = emptyList(),
    val labels: List<CustomerLabel> = emptyList(),
    val linkedDevices: List<LinkedDevice> = emptyList(),
    val auditLogs: List<AuditLogEntry> = emptyList(),
    val adminSettings: AdminSystemSettings = AdminSystemSettings()
)
