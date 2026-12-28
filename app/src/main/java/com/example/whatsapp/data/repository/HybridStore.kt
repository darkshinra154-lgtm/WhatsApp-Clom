package com.example.whatsapp.data.repository

import android.content.Context
import android.util.Log
import com.example.whatsapp.models.AdminSystemSettings
import com.example.whatsapp.models.AppSettings
import com.example.whatsapp.models.AuditLogEntry
import com.example.whatsapp.models.BlockedContact
import com.example.whatsapp.models.BroadcastList
import com.example.whatsapp.models.BusinessProfile
import com.example.whatsapp.models.CallRecord
import com.example.whatsapp.models.CatalogProduct
import com.example.whatsapp.models.ChannelEntity
import com.example.whatsapp.models.ChannelPost
import com.example.whatsapp.models.ChatMeta
import com.example.whatsapp.models.CommunityEntity
import com.example.whatsapp.models.ContactEntity
import com.example.whatsapp.models.CustomerLabel
import com.example.whatsapp.models.GroupEntity
import com.example.whatsapp.models.GroupMember
import com.example.whatsapp.models.GroupPermissions
import com.example.whatsapp.models.GroupRole
import com.example.whatsapp.models.LinkedDevice
import com.example.whatsapp.models.Message
import com.example.whatsapp.models.MessageStatus
import com.example.whatsapp.models.MessageType
import com.example.whatsapp.models.PlatformSnapshot
import com.example.whatsapp.models.QuickReply
import com.example.whatsapp.models.ReportEntry
import com.example.whatsapp.models.StatusEntity
import com.example.whatsapp.models.ThemeMode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HybridStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val firebaseAuth: FirebaseAuth?
        get() = runCatching { FirebaseAuth.getInstance() }.getOrNull()
    private val firebaseDatabase: FirebaseDatabase?
        get() = runCatching { FirebaseDatabase.getInstance() }.getOrNull()
    private val prefs = context.getSharedPreferences("whatsapp_platform_store", Context.MODE_PRIVATE)
    private val appPrefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private companion object {
        const val KEY_SNAPSHOT = "platform_snapshot_v3"
        const val KEY_BACKUP = "platform_backup_v3"
        const val KEY_LEGACY_SNAPSHOT_V2 = "platform_snapshot_v2"
    }

    fun loadSnapshot(): PlatformSnapshot {
        val raw = runCatching { prefs.getString(KEY_SNAPSHOT, null) }.getOrNull()
        val parsed = if (!raw.isNullOrBlank()) {
            try {
                json.decodeFromString<PlatformSnapshot>(raw)
            } catch (t: Throwable) {
                Log.w("HybridStore", "Failed to decode snapshot: ${t.message}")
                createInitialSnapshot()
            }
        } else {
            // Clean start for Digital Chat: clear any legacy demo snapshot once
            runCatching { prefs.edit().remove(KEY_LEGACY_SNAPSHOT_V2).apply() }
            createInitialSnapshot()
        }

        // Sync dark_mode legacy preference
        val legacyDark = runCatching { appPrefs.getBoolean("dark_mode", false) }.getOrDefault(false)
        val syncedTheme = if (raw == null && legacyDark) ThemeMode.DARK else parsed.settings.themeMode

        // Auto-expire 24h statuses
        val now = System.currentTimeMillis()
        val activeStatuses = parsed.statuses.filter { it.expiresAt > now }

        val hydratedDevices = parsed.linkedDevices.ifEmpty { defaultLinkedDevices(now) }

        return parsed.copy(
            settings = parsed.settings.copy(themeMode = syncedTheme),
            statuses = activeStatuses,
            linkedDevices = hydratedDevices
        )
    }

    fun saveSnapshot(snapshot: PlatformSnapshot) {
        try {
            val encoded = json.encodeToString(snapshot)
            prefs.edit().putString(KEY_SNAPSHOT, encoded).apply()
            // Keep legacy dark_mode key in sync
            appPrefs.edit()
                .putBoolean("dark_mode", snapshot.settings.themeMode == ThemeMode.DARK)
                .apply()
        } catch (e: Exception) {
            Log.e("HybridStore", "Failed to save snapshot: ${e.message}")
        }
    }

    fun getServerAuthToken(): String {
        return runCatching { prefs.getString("server_auth_token", "").orEmpty() }.getOrDefault("")
    }

    fun getServerUserEmail(): String {
        return runCatching { prefs.getString("server_user_email", "").orEmpty() }.getOrDefault("")
    }

    fun saveServerSession(token: String, email: String) {
        runCatching {
            prefs.edit()
                .putString("server_auth_token", token)
                .putString("server_user_email", email)
                .apply()
        }
    }

    fun clearServerSession() {
        runCatching {
            prefs.edit()
                .remove("server_auth_token")
                .remove("server_user_email")
                .apply()
        }
    }

    fun exportBackupJson(snapshot: PlatformSnapshot): String {
        val updated = snapshot.copy(
            settings = snapshot.settings.copy(lastBackupAt = System.currentTimeMillis())
        )
        val encoded = json.encodeToString(updated)
        prefs.edit().putString(KEY_BACKUP, encoded).apply()
        saveSnapshot(updated)
        return encoded
    }

    fun restoreBackupJson(rawJson: String? = null): PlatformSnapshot? {
        val source = rawJson ?: prefs.getString(KEY_BACKUP, null) ?: return null
        return try {
            val restored = json.decodeFromString<PlatformSnapshot>(source)
            saveSnapshot(restored)
            restored
        } catch (e: Exception) {
            Log.e("HybridStore", "Backup restore failed: ${e.message}")
            null
        }
    }

    fun estimateStorageBytes(): Long {
        val snapshotSize = prefs.getString(KEY_SNAPSHOT, "")?.toByteArray()?.size?.toLong() ?: 0L
        val backupSize = prefs.getString(KEY_BACKUP, "")?.toByteArray()?.size?.toLong() ?: 0L
        val cacheBytes = try {
            context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } catch (_: Exception) {
            0L
        }
        return snapshotSize + backupSize + cacheBytes
    }

    fun clearLocalCache(): Long {
        val freed = try {
            var total = 0L
            context.cacheDir.walkTopDown().filter { it.isFile }.forEach { file ->
                total += file.length()
                file.delete()
            }
            total
        } catch (_: Exception) {
            0L
        }
        return freed
    }

    // Best-effort sync to Firebase Realtime DB when authenticated (non-blocking)
    fun syncMessageToCloud(chatId: String, message: Message) {
        val uid = firebaseAuth?.currentUser?.uid ?: return
        val db = firebaseDatabase ?: return
        try {
            val ref = db.reference
                .child("user_messages")
                .child(uid)
                .child(sanitizeKey(chatId))
                .child(message.id.ifBlank { return })
            val payload = mapOf(
                "id" to message.id,
                "senderPhoneNumber" to message.senderPhoneNumber,
                "senderName" to message.senderName,
                "message" to message.message,
                "timestamp" to message.timestamp,
                "type" to message.type.name,
                "status" to message.status.name,
                "isEdited" to message.isEdited,
                "isPinned" to message.isPinned,
                "isStarred" to message.isStarred,
                "isDeletedForEveryone" to message.isDeletedForEveryone
            )
            ref.setValue(payload)
        } catch (e: Exception) {
            Log.w("HybridStore", "Cloud message sync skipped: ${e.message}")
        }
    }

    fun deleteMessageFromCloud(chatId: String, messageId: String) {
        val uid = firebaseAuth?.currentUser?.uid ?: return
        val db = firebaseDatabase ?: return
        try {
            db.reference
                .child("user_messages")
                .child(uid)
                .child(sanitizeKey(chatId))
                .child(messageId)
                .removeValue()
        } catch (e: Exception) {
            Log.w("HybridStore", "Cloud delete skipped: ${e.message}")
        }
    }

    fun syncGroupToCloud(group: GroupEntity) {
        val uid = firebaseAuth?.currentUser?.uid ?: return
        val db = firebaseDatabase ?: return
        try {
            db.reference
                .child("groups")
                .child(sanitizeKey(group.id))
                .setValue(
                    mapOf(
                        "id" to group.id,
                        "name" to group.name,
                        "description" to group.description,
                        "inviteCode" to group.inviteCode,
                        "ownerId" to uid,
                        "memberCount" to group.members.size,
                        "membersCanSendMessages" to group.permissions.membersCanSendMessages,
                        "membersCanAddMembers" to group.permissions.membersCanAddMembers,
                        "membersCanCreatePolls" to group.permissions.membersCanCreatePolls
                    )
                )
        } catch (e: Exception) {
            Log.w("HybridStore", "Cloud group sync skipped: ${e.message}")
        }
    }

    fun syncReportToCloud(report: ReportEntry) {
        val uid = firebaseAuth?.currentUser?.uid ?: return
        val db = firebaseDatabase ?: return
        try {
            db.reference
                .child("reports")
                .child(report.id)
                .setValue(
                    mapOf(
                        "reporterUid" to uid,
                        "targetId" to report.targetId,
                        "targetType" to report.targetType,
                        "reason" to report.reason,
                        "createdAt" to report.createdAt
                    )
                )
        } catch (e: Exception) {
            Log.w("HybridStore", "Cloud report sync skipped: ${e.message}")
        }
    }

    private fun sanitizeKey(raw: String): String {
        return raw.replace(Regex("[.#$\\[\\]/]"), "_")
    }

    private fun createInitialSnapshot(): PlatformSnapshot {
        val now = System.currentTimeMillis()
        val deviceLang = Locale.getDefault().language
        val defaultLang = if (deviceLang == "ar") "ar" else "en"
        val defaultTarget = if (defaultLang == "ar") "en" else "ar"

        return PlatformSnapshot(
            settings = AppSettings(
                languageCode = defaultLang,
                translationTargetCode = defaultTarget,
                themeMode = ThemeMode.LIGHT
            ),
            businessProfile = BusinessProfile(businessName = ""),
            linkedDevices = defaultLinkedDevices(now),
            adminSettings = AdminSystemSettings()
        )
    }

    private fun defaultLinkedDevices(now: Long): List<LinkedDevice> = listOf(
        LinkedDevice(
            id = "dev_current",
            deviceName = "This Android Device",
            platform = "Android",
            pairingCode = "ACTIVE",
            lastActiveAt = now,
            isCurrent = true,
            isActive = true
        )
    )
}
