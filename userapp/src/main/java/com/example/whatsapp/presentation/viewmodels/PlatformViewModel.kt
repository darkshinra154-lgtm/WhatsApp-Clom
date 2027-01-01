package com.example.whatsapp.presentation.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.whatsapp.data.ai.GeminiAiService
import com.example.whatsapp.data.remote.DigitalChatApiClient
import com.example.whatsapp.data.remote.SseEvent
import com.example.whatsapp.data.repository.HybridStore
import com.example.whatsapp.localization.WorldLanguages
import com.example.whatsapp.models.AdminSystemSettings
import com.example.whatsapp.models.AppFontScale
import com.example.whatsapp.models.AppSettings
import com.example.whatsapp.models.AppThemePreset
import com.example.whatsapp.models.AuditLogEntry
import com.example.whatsapp.models.BlockedContact
import com.example.whatsapp.models.BroadcastList
import com.example.whatsapp.models.BubbleStyle
import com.example.whatsapp.models.BroadcastMessageLog
import com.example.whatsapp.models.BusinessProfile
import com.example.whatsapp.models.CallRecord
import com.example.whatsapp.models.CartItem
import com.example.whatsapp.models.CatalogProduct
import com.example.whatsapp.models.ChannelEntity
import com.example.whatsapp.models.ChannelPost
import com.example.whatsapp.models.ChatMeta
import com.example.whatsapp.models.ChatWallpaper
import com.example.whatsapp.models.CommunityEntity
import com.example.whatsapp.models.ContactEntity
import com.example.whatsapp.models.CustomerLabel
import com.example.whatsapp.models.GroupBannedMember
import com.example.whatsapp.models.GroupEntity
import com.example.whatsapp.models.GroupJoinRequest
import com.example.whatsapp.models.GroupMember
import com.example.whatsapp.models.GroupPermissions
import com.example.whatsapp.models.GroupRole
import com.example.whatsapp.models.LinkedDevice
import com.example.whatsapp.models.Message
import com.example.whatsapp.models.MessageStatus
import com.example.whatsapp.models.MessageType
import com.example.whatsapp.models.OrderEntity
import com.example.whatsapp.models.OrderStatus
import com.example.whatsapp.models.PlatformSnapshot
import com.example.whatsapp.models.QuickReply
import com.example.whatsapp.models.ReportEntry
import com.example.whatsapp.models.ScheduledMessage
import com.example.whatsapp.models.ScheduledMessageStatus
import com.example.whatsapp.models.StatusEntity
import com.example.whatsapp.models.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class PlatformViewModel @Inject constructor(
    private val store: HybridStore
) : ViewModel() {

    private val _snapshot = MutableStateFlow(store.loadSnapshot())
    val snapshot = _snapshot.asStateFlow()

    private val _typingUsers = MutableStateFlow<Map<String, String>>(emptyMap())
    val typingUsers = _typingUsers.asStateFlow()

    private val _serverOnline = MutableStateFlow(false)
    val serverOnline = _serverOnline.asStateFlow()

    private val _latestCallSignal = MutableStateFlow<SseEvent.CallSignal?>(null)
    val latestCallSignal = _latestCallSignal.asStateFlow()

    private fun commit(transform: (PlatformSnapshot) -> PlatformSnapshot) {
        _snapshot.update { current ->
            val updated = transform(current)
            store.saveSnapshot(updated)
            updated
        }
    }

    // ---------- Settings & Localization ----------

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        commit { it.copy(settings = transform(it.settings)) }
    }

    fun setAppLanguage(languageCode: String) {
        updateSettings { it.copy(languageCode = languageCode) }
    }

    fun setTranslationLanguage(languageCode: String) {
        updateSettings { it.copy(translationTargetCode = languageCode) }
    }

    fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
    }

    fun setThemePreset(preset: AppThemePreset) {
        updateSettings { it.copy(themePreset = preset) }
    }

    fun setBubbleStyle(style: BubbleStyle) {
        updateSettings { it.copy(bubbleStyle = style) }
    }

    fun setFontScale(scale: AppFontScale) {
        updateSettings { it.copy(fontScale = scale) }
    }

    fun setWallpaper(wallpaper: ChatWallpaper) {
        updateSettings { it.copy(wallpaper = wallpaper) }
    }

    fun setTwoStepPin(pin: String) {
        updateSettings { it.copy(twoStepPin = pin) }
    }

    fun setAppLockPin(pin: String) {
        if (pin.length >= 4) {
            updateSettings { it.copy(appLockPin = pin) }
        }
    }

    fun updateServerUrl(url: String) {
        updateSettings { it.copy(serverUrl = url.trim().trimEnd('/')) }
    }

    fun setServerSyncEnabled(enabled: Boolean) {
        updateSettings { it.copy(serverSyncEnabled = enabled) }
    }

    fun saveServerSession(token: String, email: String) {
        store.saveServerSession(token, email)
    }

    fun clearServerSession() {
        store.clearServerSession()
    }

    fun getServerUserEmail(): String = store.getServerUserEmail()

    fun getServerAuthToken(): String = store.getServerAuthToken()

    fun setBiometricLockEnabled(enabled: Boolean) {
        updateSettings { it.copy(biometricLockEnabled = enabled) }
    }

    fun exportBackup(): String {
        val json = store.exportBackupJson(_snapshot.value)
        _snapshot.value = store.loadSnapshot()
        return json
    }

    fun restoreLatestBackup(): Boolean {
        val restored = store.restoreBackupJson() ?: return false
        _snapshot.value = restored
        return true
    }

    fun getStorageBytes(): Long = store.estimateStorageBytes()

    fun clearCache(): Long = store.clearLocalCache()

    // ---------- Chat Metadata & Actions ----------

    fun ensureChatExists(chatId: String, name: String, isGroup: Boolean = false) {
        if (_snapshot.value.chats.containsKey(chatId)) return
        commit { snap ->
            snap.copy(
                chats = snap.chats + (chatId to ChatMeta(
                    chatId = chatId,
                    name = name,
                    isGroup = isGroup,
                    lastTime = System.currentTimeMillis()
                ))
            )
        }
    }

    fun markChatRead(chatId: String) {
        commit { snap ->
            val chat = snap.chats[chatId] ?: return@commit snap
            snap.copy(chats = snap.chats + (chatId to chat.copy(unreadCount = 0)))
        }
    }

    fun toggleChatUnread(chatId: String) {
        commit { snap ->
            val chat = snap.chats[chatId] ?: return@commit snap
            val next = if (chat.unreadCount > 0) 0 else 1
            snap.copy(chats = snap.chats + (chatId to chat.copy(unreadCount = next)))
        }
    }

    fun toggleChatPin(chatId: String) {
        commit { snap ->
            val chat = snap.chats[chatId] ?: return@commit snap
            snap.copy(chats = snap.chats + (chatId to chat.copy(isPinned = !chat.isPinned)))
        }
    }

    fun toggleChatArchive(chatId: String) {
        commit { snap ->
            val chat = snap.chats[chatId] ?: return@commit snap
            snap.copy(chats = snap.chats + (chatId to chat.copy(isArchived = !chat.isArchived)))
        }
    }

    fun toggleChatMute(chatId: String) {
        commit { snap ->
            val chat = snap.chats[chatId] ?: return@commit snap
            snap.copy(chats = snap.chats + (chatId to chat.copy(isMuted = !chat.isMuted)))
        }
    }

    fun toggleChatFavorite(chatId: String) {
        commit { snap ->
            val chat = snap.chats[chatId] ?: return@commit snap
            snap.copy(chats = snap.chats + (chatId to chat.copy(isFavorite = !chat.isFavorite)))
        }
    }

    fun toggleChatLock(chatId: String) {
        commit { snap ->
            val chat = snap.chats[chatId] ?: return@commit snap
            snap.copy(chats = snap.chats + (chatId to chat.copy(isLocked = !chat.isLocked)))
        }
    }

    fun toggleAutoTranslate(chatId: String) {
        commit { snap ->
            val chat = snap.chats[chatId] ?: return@commit snap
            snap.copy(chats = snap.chats + (chatId to chat.copy(autoTranslate = !chat.autoTranslate)))
        }
    }

    fun setDisappearingDuration(chatId: String, seconds: Long) {
        commit { snap ->
            val chat = snap.chats[chatId] ?: return@commit snap
            snap.copy(chats = snap.chats + (chatId to chat.copy(disappearingSeconds = seconds)))
        }
    }

    fun clearChatMessages(chatId: String) {
        commit { snap ->
            val chat = snap.chats[chatId]
            val nextChats = if (chat != null) {
                snap.chats + (chatId to chat.copy(lastMessage = "", unreadCount = 0))
            } else snap.chats
            snap.copy(
                messages = snap.messages + (chatId to emptyList()),
                chats = nextChats
            )
        }
    }

    fun deleteChat(chatId: String) {
        commit { snap ->
            snap.copy(
                chats = snap.chats - chatId,
                messages = snap.messages - chatId
            )
        }
    }

    // ---------- Rich Messaging ----------

    fun canCurrentUserSendInChat(chatId: String): Boolean {
        val group = _snapshot.value.groups.find { it.id == chatId } ?: return true
        val me = group.members.find { it.id == "me" }
        val myRole = me?.role ?: GroupRole.MEMBER
        if (group.bannedMembers.any { it.userId == "me" }) return false
        if (me?.isMuted == true && myRole == GroupRole.MEMBER) return false
        val allowed = group.permissions.membersCanSendMessages ||
            myRole == GroupRole.OWNER ||
            myRole == GroupRole.ADMIN ||
            myRole == GroupRole.MODERATOR
        if (!allowed) return false
        return slowModeRemainingSeconds(chatId) == 0
    }

    fun slowModeRemainingSeconds(chatId: String, nowMs: Long = System.currentTimeMillis()): Int {
        val group = _snapshot.value.groups.find { it.id == chatId } ?: return 0
        if (group.slowModeSeconds <= 0) return 0
        val myRole = group.members.find { it.id == "me" }?.role ?: GroupRole.MEMBER
        if (myRole == GroupRole.OWNER || myRole == GroupRole.ADMIN) return 0
        val lastSent = group.lastMemberMessageAt["me"] ?: return 0
        val elapsedSec = ((nowMs - lastSent) / 1000L).toInt()
        return (group.slowModeSeconds - elapsedSec).coerceAtLeast(0)
    }

    fun saveDraft(chatId: String, draft: String) {
        val cleaned = draft.take(2000)
        val existing = _snapshot.value.chats[chatId] ?: return
        if (existing.draftText == cleaned) return
        commit { snap ->
            val current = snap.chats[chatId] ?: return@commit snap
            snap.copy(chats = snap.chats + (chatId to current.copy(draftText = cleaned)))
        }
    }

    fun getDraft(chatId: String): String = _snapshot.value.chats[chatId]?.draftText.orEmpty()

    fun scheduleMessage(
        chatId: String,
        chatName: String,
        text: String,
        scheduledForMs: Long
    ): ScheduledMessage? {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || scheduledForMs <= System.currentTimeMillis()) return null
        val item = ScheduledMessage(
            id = "sch_${UUID.randomUUID().toString().take(8)}",
            chatId = chatId,
            chatName = chatName,
            text = trimmed,
            scheduledFor = scheduledForMs,
            status = ScheduledMessageStatus.SCHEDULED
        )
        commit { snap ->
            snap.copy(scheduledMessages = (listOf(item) + snap.scheduledMessages).sortedBy { it.scheduledFor })
        }
        return item
    }

    fun cancelScheduledMessage(scheduledId: String) {
        commit { snap ->
            snap.copy(
                scheduledMessages = snap.scheduledMessages.map {
                    if (it.id == scheduledId && it.status == ScheduledMessageStatus.SCHEDULED) {
                        it.copy(status = ScheduledMessageStatus.CANCELLED)
                    } else it
                }
            )
        }
    }

    fun sendScheduledNow(scheduledId: String) {
        val target = _snapshot.value.scheduledMessages.find {
            it.id == scheduledId && it.status == ScheduledMessageStatus.SCHEDULED
        } ?: return
        sendMessage(chatId = target.chatId, chatName = target.chatName, text = target.text)
        commit { snap ->
            snap.copy(
                scheduledMessages = snap.scheduledMessages.map {
                    if (it.id == scheduledId) it.copy(status = ScheduledMessageStatus.SENT) else it
                }
            )
        }
    }

    fun dispatchDueScheduledMessages(nowMs: Long = System.currentTimeMillis()): Int {
        val due = _snapshot.value.scheduledMessages.filter {
            it.status == ScheduledMessageStatus.SCHEDULED && it.scheduledFor <= nowMs
        }
        due.forEach { item ->
            sendMessage(chatId = item.chatId, chatName = item.chatName, text = item.text)
        }
        if (due.isNotEmpty()) {
            val dueIds = due.map { it.id }.toSet()
            commit { snap ->
                snap.copy(
                    scheduledMessages = snap.scheduledMessages.map {
                        if (it.id in dueIds) it.copy(status = ScheduledMessageStatus.SENT) else it
                    }
                )
            }
        }
        return due.size
    }

    fun sendMessage(
        chatId: String,
        chatName: String,
        text: String,
        type: MessageType = MessageType.TEXT,
        replyTo: Message? = null,
        mediaUri: String? = null,
        voiceDurationSec: Int = 0,
        documentName: String? = null,
        pollQuestion: String? = null,
        pollOptions: List<String> = emptyList(),
        eventTitle: String? = null,
        eventDate: String? = null,
        eventLocation: String? = null,
        isForwarded: Boolean = false
    ): Boolean {
        if (!canCurrentUserSendInChat(chatId)) return false
        val id = "msg_${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()
        val disappearing = _snapshot.value.chats[chatId]?.disappearingSeconds ?: 0L
        val msg = Message(
            id = id,
            senderPhoneNumber = "me",
            senderName = "You",
            message = text,
            timestamp = now,
            type = type,
            status = MessageStatus.SENT,
            replyToId = replyTo?.id,
            replyToText = replyTo?.let {
                when (it.type) {
                    MessageType.IMAGE -> "Photo"
                    MessageType.VOICE -> "Voice message (${it.voiceDurationSec}s)"
                    MessageType.DOCUMENT -> it.documentName ?: "Document"
                    MessageType.POLL -> it.pollQuestion ?: "Poll"
                    MessageType.EVENT -> it.eventTitle ?: "Event"
                    else -> it.message
                }
            },
            replyToSender = replyTo?.let {
                if (it.senderPhoneNumber == "me") "You" else it.senderName.ifBlank { chatName }
            },
            mediaUri = mediaUri,
            voiceDurationSec = voiceDurationSec,
            documentName = documentName,
            pollQuestion = pollQuestion,
            pollOptions = pollOptions,
            eventTitle = eventTitle,
            eventDate = eventDate,
            eventLocation = eventLocation,
            isForwarded = isForwarded,
            expiresAt = if (disappearing > 0L) now + disappearing * 1000L else null
        )

        val preview = when (type) {
            MessageType.IMAGE -> "📷 Photo"
            MessageType.VOICE -> "🎤 Voice (${voiceDurationSec}s)"
            MessageType.DOCUMENT -> "📄 ${documentName ?: "Document"}"
            MessageType.POLL -> "📊 ${pollQuestion ?: "Poll"}"
            MessageType.EVENT -> "📅 ${eventTitle ?: "Event"}"
            else -> text
        }

        commit { snap ->
            val currentList = snap.messages[chatId].orEmpty()
            val existingMeta = snap.chats[chatId] ?: ChatMeta(chatId = chatId, name = chatName)
            val updatedGroups = if (snap.groups.any { it.id == chatId }) {
                snap.groups.map { grp ->
                    if (grp.id == chatId) grp.copy(lastMemberMessageAt = grp.lastMemberMessageAt + ("me" to now))
                    else grp
                }
            } else snap.groups
            snap.copy(
                messages = snap.messages + (chatId to (currentList + msg)),
                chats = snap.chats + (chatId to existingMeta.copy(
                    lastMessage = preview,
                    lastTime = now,
                    isArchived = false
                )),
                groups = updatedGroups
            )
        }
        store.syncMessageToCloud(chatId, msg)
        val settings = _snapshot.value.settings
        val token = store.getServerAuthToken()
        if (settings.serverSyncEnabled && settings.serverUrl.isNotBlank() && token.isNotBlank()) {
            val isGroup = _snapshot.value.chats[chatId]?.isGroup == true
            viewModelScope.launch {
                DigitalChatApiClient.syncMessage(
                    rawBaseUrl = settings.serverUrl,
                    token = token,
                    chatId = chatId,
                    chatName = chatName,
                    isGroup = isGroup,
                    messageId = msg.id,
                    text = msg.message,
                    type = msg.type.name,
                    isViewOnce = msg.isViewOnce,
                    replyToId = msg.replyToId
                )
            }
        }
        return true
    }

    fun editMessage(chatId: String, messageId: String, newText: String) {
        if (newText.isBlank()) return
        commit { snap ->
            val list = snap.messages[chatId].orEmpty()
            var updatedMsg: Message? = null
            val next = list.map {
                if (it.id == messageId && it.senderPhoneNumber == "me") {
                    it.copy(message = newText.trim(), isEdited = true, editedAt = System.currentTimeMillis())
                        .also { m -> updatedMsg = m }
                } else it
            }
            updatedMsg?.let { store.syncMessageToCloud(chatId, it) }
            val last = next.lastOrNull()
            val chatMeta = snap.chats[chatId]
            val nextChats = if (chatMeta != null && last?.id == messageId) {
                snap.chats + (chatId to chatMeta.copy(lastMessage = newText.trim()))
            } else snap.chats
            snap.copy(messages = snap.messages + (chatId to next), chats = nextChats)
        }
    }

    fun deleteMessage(chatId: String, messageId: String, forEveryone: Boolean) {
        commit { snap ->
            val list = snap.messages[chatId].orEmpty()
            val next = if (forEveryone) {
                list.map {
                    if (it.id == messageId) {
                        val tombstone = it.copy(
                            message = "",
                            isDeletedForEveryone = true,
                            reactions = emptyMap()
                        )
                        store.syncMessageToCloud(chatId, tombstone)
                        tombstone
                    } else it
                }
            } else {
                store.deleteMessageFromCloud(chatId, messageId)
                list.filterNot { it.id == messageId }
            }
            snap.copy(messages = snap.messages + (chatId to next))
        }
    }

    fun toggleReaction(chatId: String, messageId: String, emoji: String) {
        commit { snap ->
            val list = snap.messages[chatId].orEmpty()
            val next = list.map { msg ->
                if (msg.id != messageId) msg else {
                    val mutable = msg.reactions.toMutableMap()
                    val users = mutable[emoji].orEmpty().toMutableList()
                    if (users.contains("me")) {
                        users.remove("me")
                    } else {
                        users.add("me")
                    }
                    if (users.isEmpty()) mutable.remove(emoji) else mutable[emoji] = users
                    msg.copy(reactions = mutable)
                }
            }
            snap.copy(messages = snap.messages + (chatId to next))
        }
    }

    fun togglePinMessage(chatId: String, messageId: String) {
        commit { snap ->
            val list = snap.messages[chatId].orEmpty()
            val next = list.map {
                if (it.id == messageId) it.copy(isPinned = !it.isPinned) else it
            }
            snap.copy(messages = snap.messages + (chatId to next))
        }
    }

    fun toggleStarMessage(chatId: String, messageId: String) {
        commit { snap ->
            val list = snap.messages[chatId].orEmpty()
            val next = list.map {
                if (it.id == messageId) it.copy(isStarred = !it.isStarred) else it
            }
            snap.copy(messages = snap.messages + (chatId to next))
        }
    }

    fun votePoll(chatId: String, messageId: String, option: String) {
        commit { snap ->
            val list = snap.messages[chatId].orEmpty()
            val next = list.map { msg ->
                if (msg.id != messageId || msg.type != MessageType.POLL) msg else {
                    val updated = msg.pollVotes.mapValues { (opt, voters) ->
                        if (opt == option) {
                            if (voters.contains("me")) voters - "me" else voters + "me"
                        } else {
                            voters - "me"
                        }
                    }.toMutableMap()
                    if (!msg.pollVotes.containsKey(option)) {
                        updated[option] = listOf("me")
                    }
                    msg.copy(pollVotes = updated)
                }
            }
            snap.copy(messages = snap.messages + (chatId to next))
        }
    }

    fun setEventRsvp(chatId: String, messageId: String, status: String) {
        commit { snap ->
            val list = snap.messages[chatId].orEmpty()
            val next = list.map { msg ->
                if (msg.id != messageId || msg.type != MessageType.EVENT) msg else {
                    msg.copy(eventRsvps = msg.eventRsvps + ("me" to status))
                }
            }
            snap.copy(messages = snap.messages + (chatId to next))
        }
    }

    fun translateMessage(
        chatId: String,
        messageId: String,
        targetLangCode: String = _snapshot.value.settings.translationTargetCode,
        onError: (String) -> Unit
    ) {
        val msg = _snapshot.value.messages[chatId]?.find { it.id == messageId } ?: return
        if (msg.message.isBlank()) return
        val targetName = WorldLanguages.byCode(targetLangCode).englishName
        viewModelScope.launch {
            val result = GeminiAiService.translateText(msg.message, targetName)
            result.onSuccess { translated ->
                commit { snap ->
                    val next = snap.messages[chatId].orEmpty().map {
                        if (it.id == messageId) {
                            it.copy(translatedText = translated, translatedLang = targetLangCode)
                        } else it
                    }
                    snap.copy(messages = snap.messages + (chatId to next))
                }
            }.onFailure { err ->
                onError(err.message ?: "Translation unavailable")
            }
        }
    }

    fun clearMessageTranslation(chatId: String, messageId: String) {
        commit { snap ->
            val next = snap.messages[chatId].orEmpty().map {
                if (it.id == messageId) it.copy(translatedText = null, translatedLang = null) else it
            }
            snap.copy(messages = snap.messages + (chatId to next))
        }
    }

    fun summarizeChat(
        chatId: String,
        onResult: (Result<String>) -> Unit
    ) {
        val messages = _snapshot.value.messages[chatId].orEmpty()
            .filter { !it.isDeletedForEveryone && it.message.isNotBlank() }
            .takeLast(20)
        if (messages.isEmpty()) {
            onResult(Result.failure(Exception("No messages to summarize.")))
            return
        }
        val transcript = messages.joinToString("\n") {
            val who = if (it.senderPhoneNumber == "me") "Me" else it.senderName.ifBlank { "Contact" }
            "$who: ${it.message}"
        }
        val langName = WorldLanguages.byCode(_snapshot.value.settings.languageCode).englishName
        viewModelScope.launch {
            val result = GeminiAiService.summarizeMessages(transcript, langName)
            onResult(result)
        }
    }

    // ---------- Groups & Permissions ----------

    fun createGroup(name: String, description: String, memberNames: List<String>): GroupEntity {
        val id = "grp_${UUID.randomUUID().toString().take(8)}"
        val code = UUID.randomUUID().toString().take(8).uppercase()
        val members = buildList {
            add(GroupMember("me", "You", GroupRole.OWNER, "Owner"))
            memberNames.forEachIndexed { idx, memberName ->
                add(GroupMember("mem_$idx", memberName, GroupRole.MEMBER))
            }
        }
        val group = GroupEntity(
            id = id,
            name = name.trim(),
            description = description.trim(),
            inviteCode = code,
            ownerId = "me",
            members = members,
            permissions = GroupPermissions()
        )
        val sysMsg = Message(
            id = "sys_${UUID.randomUUID().toString().take(6)}",
            senderPhoneNumber = "system",
            message = "Group \"${group.name}\" created with ${members.size} members.",
            timestamp = System.currentTimeMillis(),
            type = MessageType.SYSTEM
        )
        commit { snap ->
            snap.copy(
                groups = listOf(group) + snap.groups,
                chats = snap.chats + (id to ChatMeta(
                    chatId = id,
                    name = group.name,
                    isGroup = true,
                    lastMessage = sysMsg.message,
                    lastTime = sysMsg.timestamp
                )),
                messages = snap.messages + (id to listOf(sysMsg))
            )
        }
        store.syncGroupToCloud(group)
        return group
    }

    fun updateGroupPermissions(groupId: String, permissions: GroupPermissions) {
        commit { snap ->
            val updated = snap.groups.map {
                if (it.id == groupId) it.copy(permissions = permissions).also(store::syncGroupToCloud)
                else it
            }
            snap.copy(groups = updated)
        }
    }

    fun regenerateGroupInvite(groupId: String) {
        val newCode = UUID.randomUUID().toString().take(8).uppercase()
        commit { snap ->
            snap.copy(
                groups = snap.groups.map {
                    if (it.id == groupId) it.copy(inviteCode = newCode) else it
                }
            )
        }
    }

    fun updateMemberRole(groupId: String, memberId: String, role: GroupRole) {
        commit { snap ->
            snap.copy(
                groups = snap.groups.map { grp ->
                    if (grp.id != groupId) grp else grp.copy(
                        members = grp.members.map { m ->
                            if (m.id == memberId) m.copy(role = role) else m
                        }
                    )
                }
            )
        }
    }

    fun updateMemberTag(groupId: String, memberId: String, tag: String) {
        commit { snap ->
            snap.copy(
                groups = snap.groups.map { grp ->
                    if (grp.id != groupId) grp else grp.copy(
                        members = grp.members.map { m ->
                            if (m.id == memberId) m.copy(tag = tag.take(20)) else m
                        }
                    )
                }
            )
        }
    }

    // ---------- Communities ----------

    fun createCommunity(name: String, description: String) {
        val id = "com_${UUID.randomUUID().toString().take(8)}"
        val community = CommunityEntity(
            id = id,
            name = name.trim(),
            description = description.trim(),
            memberCount = 1,
            announcementText = "Welcome to $name! Important updates appear here."
        )
        commit { it.copy(communities = listOf(community) + it.communities) }
    }

    fun addSubgroupToCommunity(communityId: String, subgroupName: String) {
        val group = createGroup(subgroupName, "Subgroup", emptyList())
        commit { snap ->
            snap.copy(
                communities = snap.communities.map { com ->
                    if (com.id != communityId) com else com.copy(
                        subgroupIds = com.subgroupIds + group.id,
                        subgroupNames = com.subgroupNames + subgroupName
                    )
                }
            )
        }
    }

    // ---------- Channels ----------

    fun createChannel(name: String, description: String, category: String = "General") {
        val channel = ChannelEntity(
            id = "ch_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            description = description.trim(),
            category = category.trim().ifBlank { "General" },
            isVerified = true,
            followersCount = 1,
            isFollowing = true,
            isOwner = true,
            posts = emptyList()
        )
        commit { it.copy(channels = listOf(channel) + it.channels) }
    }

    fun publishChannelPoll(channelId: String, question: String, options: List<String>) {
        val cleanOptions = options.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(6)
        if (question.isBlank() || cleanOptions.size < 2) return
        val post = ChannelPost(
            id = "cp_${UUID.randomUUID().toString().take(8)}",
            text = question.trim(),
            timestamp = System.currentTimeMillis(),
            pollQuestion = question.trim(),
            pollOptions = cleanOptions
        )
        commit { snap ->
            snap.copy(
                channels = snap.channels.map { ch ->
                    if (ch.id == channelId) ch.copy(posts = listOf(post) + ch.posts) else ch
                }
            )
        }
    }

    fun voteChannelPoll(channelId: String, postId: String, option: String) {
        commit { snap ->
            snap.copy(
                channels = snap.channels.map { ch ->
                    if (ch.id != channelId) ch else ch.copy(
                        posts = ch.posts.map { p ->
                            if (p.id != postId) p else {
                                val nextVotes = p.pollVotes.toMutableMap()
                                p.pollOptions.forEach { opt ->
                                    val list = nextVotes[opt].orEmpty().filterNot { it == "me" }
                                    if (opt == option) {
                                        val already = p.pollVotes[opt].orEmpty().contains("me")
                                        nextVotes[opt] = if (already) list else list + "me"
                                    } else {
                                        nextVotes[opt] = list
                                    }
                                }
                                p.copy(pollVotes = nextVotes)
                            }
                        }
                    )
                }
            )
        }
    }

    fun toggleFollowChannel(channelId: String) {
        commit { snap ->
            snap.copy(
                channels = snap.channels.map { ch ->
                    if (ch.id != channelId) ch else {
                        val nextFollow = !ch.isFollowing
                        val delta = if (nextFollow) 1 else -1
                        ch.copy(
                            isFollowing = nextFollow,
                            followersCount = (ch.followersCount + delta).coerceAtLeast(0)
                        )
                    }
                }
            )
        }
    }

    fun toggleMuteChannel(channelId: String) {
        commit { snap ->
            snap.copy(
                channels = snap.channels.map { ch ->
                    if (ch.id == channelId) ch.copy(isMuted = !ch.isMuted) else ch
                }
            )
        }
    }

    fun publishChannelPost(channelId: String, text: String) {
        if (text.isBlank()) return
        val post = ChannelPost(
            id = "cp_${UUID.randomUUID().toString().take(8)}",
            text = text.trim(),
            timestamp = System.currentTimeMillis()
        )
        commit { snap ->
            snap.copy(
                channels = snap.channels.map { ch ->
                    if (ch.id == channelId) ch.copy(posts = listOf(post) + ch.posts) else ch
                }
            )
        }
    }

    fun reactToChannelPost(channelId: String, postId: String, emoji: String) {
        commit { snap ->
            snap.copy(
                channels = snap.channels.map { ch ->
                    if (ch.id != channelId) ch else ch.copy(
                        posts = ch.posts.map { p ->
                            if (p.id != postId) p else {
                                val nextMap = p.reactions.toMutableMap()
                                p.userReaction?.let { prev ->
                                    val c = (nextMap[prev] ?: 1) - 1
                                    if (c <= 0) nextMap.remove(prev) else nextMap[prev] = c
                                }
                                val nextUser = if (p.userReaction == emoji) null else {
                                    nextMap[emoji] = (nextMap[emoji] ?: 0) + 1
                                    emoji
                                }
                                p.copy(reactions = nextMap, userReaction = nextUser)
                            }
                        }
                    )
                }
            )
        }
    }

    // ---------- Statuses (24h Stories) ----------

    fun addStatus(
        text: String,
        imageUri: String? = null,
        backgroundHex: Long = 0xFF008169,
        audience: String = "contacts"
    ) {
        val now = System.currentTimeMillis()
        val status = StatusEntity(
            id = "st_${UUID.randomUUID().toString().take(8)}",
            authorId = "me",
            authorName = "You",
            text = text.trim(),
            imageUri = imageUri,
            backgroundHex = backgroundHex,
            createdAt = now,
            expiresAt = now + 86_400_000L,
            audience = audience,
            viewsCount = 0,
            isViewedByMe = true
        )
        commit { snap ->
            snap.copy(statuses = listOf(status) + snap.statuses)
        }
    }

    fun markStatusViewed(statusId: String) {
        commit { snap ->
            snap.copy(
                statuses = snap.statuses.map { st ->
                    if (st.id == statusId && !st.isViewedByMe) {
                        st.copy(isViewedByMe = true, viewsCount = st.viewsCount + 1)
                    } else st
                }
            )
        }
    }

    fun reactToStatus(statusId: String, emoji: String) {
        commit { snap ->
            snap.copy(
                statuses = snap.statuses.map { st ->
                    if (st.id == statusId) st.copy(reactions = st.reactions + emoji) else st
                }
            )
        }
    }

    fun deleteStatus(statusId: String) {
        commit { snap ->
            snap.copy(statuses = snap.statuses.filterNot { it.id == statusId })
        }
    }

    fun addVoiceStatus(
        audioUri: String,
        durationSec: Int,
        backgroundHex: Long = 0xFF065F46,
        audience: String = "contacts",
        excludedIds: List<String> = emptyList()
    ) {
        val now = System.currentTimeMillis()
        val status = StatusEntity(
            id = "st_${UUID.randomUUID().toString().take(8)}",
            authorId = "me",
            authorName = "You",
            text = "",
            audioUri = audioUri,
            audioDurationSec = durationSec.coerceAtLeast(1),
            backgroundHex = backgroundHex,
            createdAt = now,
            expiresAt = now + 86_400_000L,
            audience = audience,
            excludedIds = excludedIds,
            isViewedByMe = true
        )
        commit { snap ->
            snap.copy(statuses = listOf(status) + snap.statuses)
        }
    }

    fun replyToStatus(statusId: String, replyText: String): Boolean {
        val trimmed = replyText.trim()
        if (trimmed.isEmpty()) return false
        val status = _snapshot.value.statuses.find { it.id == statusId } ?: return false
        commit { snap ->
            snap.copy(
                statuses = snap.statuses.map { st ->
                    if (st.id == statusId) st.copy(replies = st.replies + trimmed) else st
                }
            )
        }
        val targetChatId = if (status.authorId == "me") "status_notes" else status.authorId
        val targetName = if (status.authorId == "me") status.authorName else status.authorName
        val label = if (status.text.isNotBlank()) status.text.take(40) else "Status"
        sendMessage(
            chatId = targetChatId,
            chatName = targetName,
            text = "↩ [$label]: $trimmed"
        )
        return true
    }

    // ---------- Calls & Call Links ----------

    fun logCall(contactName: String, isVideo: Boolean, callLink: String? = null, durationSec: Int = 0) {
        val record = CallRecord(
            id = "call_${UUID.randomUUID().toString().take(8)}",
            contactName = contactName,
            timestamp = System.currentTimeMillis(),
            isVideo = isVideo,
            isMissed = false,
            isOutgoing = true,
            durationSec = durationSec,
            callLink = callLink
        )
        commit { snap -> snap.copy(calls = listOf(record) + snap.calls) }
    }

    fun createCallLink(isVideo: Boolean): String {
        val code = UUID.randomUUID().toString().take(12)
        val link = "https://call.example.app/$code"
        logCall(if (isVideo) "Video Call Link" else "Voice Call Link", isVideo = isVideo, callLink = link)
        return link
    }

    fun clearCalls() {
        commit { it.copy(calls = emptyList()) }
    }

    fun deleteCall(callId: String) {
        commit { snap -> snap.copy(calls = snap.calls.filterNot { it.id == callId }) }
    }

    // ---------- Blocking & Reporting ----------

    fun blockContact(id: String, name: String) {
        if (_snapshot.value.blocked.any { it.id == id }) return
        commit { snap ->
            snap.copy(blocked = listOf(BlockedContact(id, name)) + snap.blocked)
        }
    }

    fun unblockContact(id: String) {
        commit { snap ->
            snap.copy(blocked = snap.blocked.filterNot { it.id == id })
        }
    }

    fun submitReport(targetId: String, targetType: String, reason: String) {
        val entry = ReportEntry(
            id = "rep_${UUID.randomUUID().toString().take(8)}",
            targetId = targetId,
            targetType = targetType,
            reason = reason.trim().ifBlank { "Reported from app" }
        )
        commit { snap -> snap.copy(reports = listOf(entry) + snap.reports) }
        store.syncReportToCloud(entry)
    }

    fun getStarredMessages(): List<Pair<String, Message>> {
        return _snapshot.value.messages.flatMap { (chatId, list) ->
            list.filter { it.isStarred && !it.isDeletedForEveryone }.map { chatId to it }
        }.sortedByDescending { it.second.timestamp }
    }

    // ---------- Rich Extra Message Types & View Once ----------

    fun sendRichMessage(
        chatId: String,
        chatName: String,
        type: MessageType,
        text: String = "",
        mediaUri: String? = null,
        isViewOnce: Boolean = false,
        contactName: String? = null,
        contactPhone: String? = null,
        locationLabel: String? = null,
        locationCoords: String? = null,
        product: CatalogProduct? = null,
        stickerEmoji: String? = null,
        stickerPack: String? = null
    ): Boolean {
        if (!canCurrentUserSendInChat(chatId)) return false
        val id = "msg_${UUID.randomUUID().toString().take(10)}"
        val now = System.currentTimeMillis()
        val msg = Message(
            id = id,
            senderPhoneNumber = "me",
            senderName = "You",
            message = text,
            timestamp = now,
            type = type,
            status = MessageStatus.SENT,
            mediaUri = mediaUri,
            isViewOnce = isViewOnce,
            contactName = contactName,
            contactPhone = contactPhone,
            locationLabel = locationLabel,
            locationCoords = locationCoords,
            productId = product?.id,
            productName = product?.name,
            productPrice = product?.price ?: 0.0,
            productCurrency = product?.currency ?: "USD",
            stickerEmoji = stickerEmoji,
            stickerPack = stickerPack
        )
        val preview = when (type) {
            MessageType.IMAGE -> if (isViewOnce) "① View once photo" else "📷 Photo"
            MessageType.CONTACT -> "👤 ${contactName ?: "Contact"}"
            MessageType.LOCATION -> "📍 ${locationLabel ?: "Location"}"
            MessageType.PRODUCT -> "🛍 ${product?.name ?: "Product"}"
            MessageType.STICKER -> stickerEmoji ?: "✨ Sticker"
            else -> text
        }
        commit { snap ->
            val currentList = snap.messages[chatId].orEmpty()
            val existingMeta = snap.chats[chatId] ?: ChatMeta(chatId = chatId, name = chatName)
            snap.copy(
                messages = snap.messages + (chatId to (currentList + msg)),
                chats = snap.chats + (chatId to existingMeta.copy(
                    lastMessage = preview,
                    lastTime = now,
                    isArchived = false
                ))
            )
        }
        store.syncMessageToCloud(chatId, msg)
        return true
    }

    fun markViewOnceOpened(chatId: String, messageId: String) {
        commit { snap ->
            val next = snap.messages[chatId].orEmpty().map { msg ->
                if (msg.id == messageId && msg.isViewOnce) msg.copy(isViewedOnce = true) else msg
            }
            snap.copy(messages = snap.messages + (chatId to next))
        }
    }

    // ---------- Contacts ----------

    fun addOrUpdateContact(name: String, username: String, phone: String, bio: String, existingId: String? = null) {
        val cleanPhone = phone.trim().ifBlank { "@${username.trim().removePrefix("@").ifBlank { UUID.randomUUID().toString().take(6) }}" }
        val id = existingId ?: cleanPhone
        val entry = ContactEntity(
            id = id,
            name = name.trim(),
            username = if (username.isNotBlank()) "@${username.trim().removePrefix("@")}" else "",
            phone = phone.trim(),
            bio = bio.trim()
        )
        commit { snap ->
            val exists = snap.contacts.any { it.id == id }
            val next = if (exists) {
                snap.contacts.map { if (it.id == id) entry.copy(isFavorite = it.isFavorite) else it }
            } else {
                listOf(entry) + snap.contacts
            }
            snap.copy(contacts = next)
        }
    }

    fun deleteContact(contactId: String) {
        commit { snap -> snap.copy(contacts = snap.contacts.filterNot { it.id == contactId }) }
    }

    fun toggleContactFavorite(contactId: String) {
        commit { snap ->
            snap.copy(
                contacts = snap.contacts.map {
                    if (it.id == contactId) it.copy(isFavorite = !it.isFavorite) else it
                }
            )
        }
    }

    // ---------- Broadcast Lists ----------

    fun createBroadcastList(name: String, recipientIds: List<String>) {
        if (name.isBlank() || recipientIds.isEmpty()) return
        val list = BroadcastList(
            id = "bc_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            recipientIds = recipientIds.distinct()
        )
        commit { snap -> snap.copy(broadcasts = listOf(list) + snap.broadcasts) }
    }

    fun deleteBroadcastList(broadcastId: String) {
        commit { snap -> snap.copy(broadcasts = snap.broadcasts.filterNot { it.id == broadcastId }) }
    }

    fun sendBroadcastMessage(broadcastId: String, text: String): Int {
        if (text.isBlank()) return 0
        val list = _snapshot.value.broadcasts.find { it.id == broadcastId } ?: return 0
        var delivered = 0
        list.recipientIds.forEach { recipientId ->
            val name = _snapshot.value.contacts.find { it.id == recipientId }?.name
                ?: _snapshot.value.chats[recipientId]?.name
                ?: recipientId
            if (sendMessage(recipientId, name, "📢 ${text.trim()}")) {
                delivered += 1
            }
        }
        val log = BroadcastMessageLog(
            id = "bcl_${UUID.randomUUID().toString().take(6)}",
            text = text.trim(),
            recipientCount = delivered
        )
        commit { snap ->
            snap.copy(
                broadcasts = snap.broadcasts.map {
                    if (it.id == broadcastId) it.copy(history = listOf(log) + it.history) else it
                }
            )
        }
        return delivered
    }

    // ---------- Business Profile, Catalog, Cart & Orders ----------

    fun saveBusinessProfile(profile: BusinessProfile) {
        commit { it.copy(businessProfile = profile) }
    }

    fun upsertProduct(product: CatalogProduct) {
        commit { snap ->
            val exists = snap.catalog.any { it.id == product.id }
            val next = if (exists) {
                snap.catalog.map { if (it.id == product.id) product else it }
            } else {
                listOf(product) + snap.catalog
            }
            snap.copy(catalog = next)
        }
    }

    fun deleteProduct(productId: String) {
        commit { snap ->
            snap.copy(
                catalog = snap.catalog.filterNot { it.id == productId },
                cart = snap.cart.filterNot { it.productId == productId }
            )
        }
    }

    fun toggleProductAvailability(productId: String) {
        commit { snap ->
            snap.copy(
                catalog = snap.catalog.map {
                    if (it.id == productId) it.copy(isAvailable = !it.isAvailable) else it
                }
            )
        }
    }

    fun addToCart(productId: String) {
        commit { snap ->
            val existing = snap.cart.find { it.productId == productId }
            val next = if (existing != null) {
                snap.cart.map { if (it.productId == productId) it.copy(quantity = it.quantity + 1) else it }
            } else {
                snap.cart + CartItem(productId = productId, quantity = 1)
            }
            snap.copy(cart = next)
        }
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        commit { snap ->
            val next = snap.cart.mapNotNull { item ->
                if (item.productId != productId) item
                else {
                    val qty = item.quantity + delta
                    if (qty <= 0) null else item.copy(quantity = qty)
                }
            }
            snap.copy(cart = next)
        }
    }

    fun clearCart() {
        commit { it.copy(cart = emptyList()) }
    }

    fun placeOrder(discountPercent: Double, shippingFee: Double, customerName: String): OrderEntity? {
        val snap = _snapshot.value
        if (snap.cart.isEmpty()) return null
        val subtotal = snap.cart.sumOf { item ->
            val product = snap.catalog.find { it.id == item.productId }
            (product?.price ?: 0.0) * item.quantity
        }
        val clampedDiscount = discountPercent.coerceIn(0.0, 90.0)
        val afterDiscount = subtotal * (1.0 - clampedDiscount / 100.0)
        val total = (afterDiscount + shippingFee.coerceAtLeast(0.0)).coerceAtLeast(0.0)
        val order = OrderEntity(
            id = "ORD-${UUID.randomUUID().toString().take(6).uppercase()}",
            items = snap.cart,
            subtotal = subtotal,
            discountPercent = clampedDiscount,
            shippingFee = shippingFee.coerceAtLeast(0.0),
            total = total,
            customerName = customerName.ifBlank { "Customer" },
            status = OrderStatus.PENDING
        )
        commit { current ->
            current.copy(
                orders = listOf(order) + current.orders,
                cart = emptyList(),
                auditLogs = listOf(
                    AuditLogEntry(
                        id = "aud_${UUID.randomUUID().toString().take(6)}",
                        actor = customerName.ifBlank { "Customer" },
                        action = "Order placed (${"%.2f".format(total)} USD)",
                        target = order.id
                    )
                ) + current.auditLogs
            )
        }
        return order
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        commit { snap ->
            snap.copy(
                orders = snap.orders.map { if (it.id == orderId) it.copy(status = status) else it },
                auditLogs = listOf(
                    AuditLogEntry(
                        id = "aud_${UUID.randomUUID().toString().take(6)}",
                        actor = "Owner",
                        action = "Order marked ${status.name}",
                        target = orderId
                    )
                ) + snap.auditLogs
            )
        }
    }

    // ---------- Quick Replies & Labels ----------

    fun upsertQuickReply(shortcut: String, message: String, category: String, existingId: String? = null) {
        val cleanShortcut = "/" + shortcut.trim().removePrefix("/").lowercase()
        val id = existingId ?: "qr_${UUID.randomUUID().toString().take(6)}"
        val qr = QuickReply(id, cleanShortcut, message.trim(), category.trim().ifBlank { "General" })
        commit { snap ->
            val exists = snap.quickReplies.any { it.id == id }
            val next = if (exists) snap.quickReplies.map { if (it.id == id) qr else it } else listOf(qr) + snap.quickReplies
            snap.copy(quickReplies = next)
        }
    }

    fun deleteQuickReply(id: String) {
        commit { snap -> snap.copy(quickReplies = snap.quickReplies.filterNot { it.id == id }) }
    }

    fun addLabel(name: String, colorHex: Long) {
        if (name.isBlank()) return
        val label = CustomerLabel("lbl_${UUID.randomUUID().toString().take(6)}", name.trim(), colorHex)
        commit { snap -> snap.copy(labels = snap.labels + label) }
    }

    fun deleteLabel(labelId: String) {
        commit { snap ->
            snap.copy(
                labels = snap.labels.filterNot { it.id == labelId },
                chats = snap.chats.mapValues { (_, meta) -> meta.copy(labelIds = meta.labelIds - labelId) }
            )
        }
    }

    fun toggleChatLabel(chatId: String, labelId: String) {
        commit { snap ->
            val chat = snap.chats[chatId] ?: return@commit snap
            val nextLabels = if (chat.labelIds.contains(labelId)) chat.labelIds - labelId else chat.labelIds + labelId
            snap.copy(chats = snap.chats + (chatId to chat.copy(labelIds = nextLabels)))
        }
    }

    // ---------- Linked Devices ----------

    fun linkNewDevice(deviceName: String, platform: String): LinkedDevice {
        val code = UUID.randomUUID().toString().take(6).uppercase()
        val device = LinkedDevice(
            id = "dev_${UUID.randomUUID().toString().take(6)}",
            deviceName = deviceName.trim().ifBlank { "$platform Companion" },
            platform = platform,
            pairingCode = code,
            isCurrent = false,
            isActive = true
        )
        commit { snap ->
            snap.copy(
                linkedDevices = snap.linkedDevices + device,
                auditLogs = listOf(
                    AuditLogEntry(
                        id = "aud_${UUID.randomUUID().toString().take(6)}",
                        actor = "Owner",
                        action = "Linked companion device",
                        target = "${device.deviceName} ($code)"
                    )
                ) + snap.auditLogs
            )
        }
        return device
    }

    fun revokeLinkedDevice(deviceId: String) {
        commit { snap ->
            snap.copy(
                linkedDevices = snap.linkedDevices.map {
                    if (it.id == deviceId && !it.isCurrent) it.copy(isActive = false) else it
                },
                auditLogs = listOf(
                    AuditLogEntry(
                        id = "aud_${UUID.randomUUID().toString().take(6)}",
                        actor = "Owner",
                        action = "Revoked linked device",
                        target = deviceId
                    )
                ) + snap.auditLogs
            )
        }
    }

    fun revokeAllOtherDevices() {
        commit { snap ->
            snap.copy(
                linkedDevices = snap.linkedDevices.map {
                    if (it.isCurrent) it else it.copy(isActive = false)
                },
                auditLogs = listOf(
                    AuditLogEntry(
                        id = "aud_${UUID.randomUUID().toString().take(6)}",
                        actor = "Owner",
                        action = "Logged out all other devices",
                        target = "Sessions"
                    )
                ) + snap.auditLogs
            )
        }
    }

    // ---------- Admin & Moderation ----------

    fun updateReportStatus(reportId: String, status: String, note: String = "") {
        commit { snap ->
            snap.copy(
                reports = snap.reports.map {
                    if (it.id == reportId) it.copy(status = status, adminNote = note.trim()) else it
                },
                auditLogs = listOf(
                    AuditLogEntry(
                        id = "aud_${UUID.randomUUID().toString().take(6)}",
                        actor = "Admin",
                        action = "Report $status",
                        target = reportId
                    )
                ) + snap.auditLogs
            )
        }
    }

    fun updateAdminSettings(transform: (AdminSystemSettings) -> AdminSystemSettings) {
        commit { snap ->
            val updated = transform(snap.adminSettings)
            snap.copy(
                adminSettings = updated,
                auditLogs = listOf(
                    AuditLogEntry(
                        id = "aud_${UUID.randomUUID().toString().take(6)}",
                        actor = "Owner",
                        action = "Updated system settings (maintenance=${updated.maintenanceMode})",
                        target = "System"
                    )
                ) + snap.auditLogs
            )
        }
    }

    fun getAllEvents(): List<Pair<String, Message>> {
        return _snapshot.value.messages.flatMap { (chatId, list) ->
            list.filter { it.type == MessageType.EVENT && !it.isDeletedForEveryone }.map { chatId to it }
        }.sortedByDescending { it.second.timestamp }
    }

    // ---------- Advanced Group Moderation ----------

    fun setGroupSlowMode(groupId: String, seconds: Int) {
        val safeSeconds = seconds.coerceIn(0, 3600)
        commit { snap ->
            snap.copy(
                groups = snap.groups.map {
                    if (it.id == groupId) it.copy(slowModeSeconds = safeSeconds) else it
                }
            )
        }
    }

    fun submitGroupJoinRequest(groupId: String, name: String, note: String = "") {
        if (name.isBlank()) return
        val req = GroupJoinRequest(
            id = "jr_${UUID.randomUUID().toString().take(8)}",
            userId = "usr_${UUID.randomUUID().toString().take(6)}",
            name = name.trim(),
            note = note.trim()
        )
        commit { snap ->
            snap.copy(
                groups = snap.groups.map {
                    if (it.id == groupId) it.copy(joinRequests = listOf(req) + it.joinRequests) else it
                }
            )
        }
    }

    fun approveJoinRequest(groupId: String, requestId: String) {
        commit { snap ->
            snap.copy(
                groups = snap.groups.map { grp ->
                    if (grp.id != groupId) grp else {
                        val req = grp.joinRequests.find { it.id == requestId } ?: return@map grp
                        val newMember = GroupMember(id = req.userId, name = req.name, role = GroupRole.MEMBER)
                        grp.copy(
                            joinRequests = grp.joinRequests.filterNot { it.id == requestId },
                            members = if (grp.members.any { it.id == req.userId }) grp.members else grp.members + newMember
                        )
                    }
                }
            )
        }
    }

    fun rejectJoinRequest(groupId: String, requestId: String) {
        commit { snap ->
            snap.copy(
                groups = snap.groups.map { grp ->
                    if (grp.id != groupId) grp else grp.copy(
                        joinRequests = grp.joinRequests.filterNot { it.id == requestId }
                    )
                }
            )
        }
    }

    fun toggleMemberMute(groupId: String, memberId: String) {
        commit { snap ->
            snap.copy(
                groups = snap.groups.map { grp ->
                    if (grp.id != groupId) grp else grp.copy(
                        members = grp.members.map { m ->
                            if (m.id == memberId && m.role != GroupRole.OWNER) m.copy(isMuted = !m.isMuted) else m
                        }
                    )
                }
            )
        }
    }

    fun removeGroupMember(groupId: String, memberId: String) {
        commit { snap ->
            snap.copy(
                groups = snap.groups.map { grp ->
                    if (grp.id != groupId) grp else grp.copy(
                        members = grp.members.filterNot { it.id == memberId && it.role != GroupRole.OWNER }
                    )
                }
            )
        }
    }

    fun banGroupMember(groupId: String, memberId: String, reason: String = "") {
        commit { snap ->
            snap.copy(
                groups = snap.groups.map { grp ->
                    if (grp.id != groupId) grp else {
                        val target = grp.members.find { it.id == memberId && it.role != GroupRole.OWNER } ?: return@map grp
                        val ban = GroupBannedMember(userId = target.id, name = target.name, reason = reason.trim())
                        grp.copy(
                            members = grp.members.filterNot { it.id == target.id },
                            bannedMembers = listOf(ban) + grp.bannedMembers.filterNot { it.userId == target.id }
                        )
                    }
                }
            )
        }
    }

    fun unbanGroupMember(groupId: String, userId: String) {
        commit { snap ->
            snap.copy(
                groups = snap.groups.map { grp ->
                    if (grp.id != groupId) grp else grp.copy(
                        bannedMembers = grp.bannedMembers.filterNot { it.userId == userId }
                    )
                }
            )
        }
    }

    // ---------- Live SSE Real-Time Handlers ----------

    fun setServerOnline(online: Boolean) {
        _serverOnline.value = online
    }

    fun applyIncomingRemoteMessage(
        chatId: String,
        chatName: String,
        messageId: String,
        senderId: String,
        senderName: String,
        text: String,
        timestamp: Long
    ) {
        val currentList = _snapshot.value.messages[chatId].orEmpty()
        if (currentList.any { it.id == messageId }) return
        val incoming = Message(
            id = messageId,
            senderPhoneNumber = senderId,
            senderName = senderName,
            message = text,
            timestamp = timestamp,
            status = MessageStatus.DELIVERED,
            deliveredAt = System.currentTimeMillis()
        )
        commit { snap ->
            val existingMeta = snap.chats[chatId] ?: ChatMeta(chatId = chatId, name = chatName)
            snap.copy(
                messages = snap.messages + (chatId to (snap.messages[chatId].orEmpty() + incoming)),
                chats = snap.chats + (chatId to existingMeta.copy(
                    lastMessage = text,
                    lastTime = timestamp,
                    unreadCount = existingMeta.unreadCount + 1
                ))
            )
        }
    }

    fun applyRemoteTyping(chatId: String, userName: String, typing: Boolean) {
        _typingUsers.update { current ->
            if (typing) current + (chatId to userName) else current - chatId
        }
    }

    fun applyRemotePresence(userId: String, online: Boolean, lastSeen: Long) {
        val chat = _snapshot.value.chats[userId] ?: return
        commit { snap ->
            val current = snap.chats[userId] ?: return@commit snap
            snap.copy(
                chats = snap.chats + (userId to current.copy(isOnline = online, lastSeenAt = lastSeen))
            )
        }
    }

    fun applyIncomingCallSignal(signal: SseEvent.CallSignal) {
        _latestCallSignal.value = signal
    }

    fun clearCallSignal() {
        _latestCallSignal.value = null
    }

    fun sendLiveTypingSignal(chatId: String, typing: Boolean) {
        val settings = _snapshot.value.settings
        val token = store.getServerAuthToken()
        if (!settings.serverSyncEnabled || settings.serverUrl.isBlank() || token.isBlank()) return
        viewModelScope.launch {
            DigitalChatApiClient.sendTyping(settings.serverUrl, token, chatId, typing)
        }
    }

    fun sendLiveCallSignal(toUserId: String, kind: String, data: String? = null) {
        val settings = _snapshot.value.settings
        val token = store.getServerAuthToken()
        if (!settings.serverSyncEnabled || settings.serverUrl.isBlank() || token.isBlank()) return
        viewModelScope.launch {
            DigitalChatApiClient.sendCallSignal(settings.serverUrl, token, toUserId, kind, data)
        }
    }

    fun markLastSentTimestampForSlowMode(chatId: String, nowMs: Long = System.currentTimeMillis()) {
        commit { snap ->
            snap.copy(
                groups = snap.groups.map { grp ->
                    if (grp.id != chatId) grp else grp.copy(
                        lastMemberMessageAt = grp.lastMemberMessageAt + ("me" to nowMs)
                    )
                }
            )
        }
    }
}
