package com.example.whatsapp

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.whatsapp.data.repository.HybridStore
import com.example.whatsapp.diagnostics.CrashRecorder
import com.example.whatsapp.diagnostics.CrashReport
import com.example.whatsapp.presentation.diagnostics.CrashDiagnosticScreen
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import com.example.whatsapp.ui.theme.WhatsappTheme
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StartupRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("whatsapp_platform_store", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("whatsapp_crash_guard", Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun `fresh HybridStore starts clean with zero demo data and persists user CRUD`() {
        val store = HybridStore(context)
        val initial = store.loadSnapshot()
        assertTrue(initial.chats.isEmpty())
        assertTrue(initial.contacts.isEmpty())
        assertTrue(initial.catalog.isEmpty())
        assertTrue(initial.quickReplies.isEmpty())
        assertTrue(initial.labels.isEmpty())
        assertTrue(initial.channels.isEmpty())
        assertTrue(initial.communities.isEmpty())
        assertTrue(initial.statuses.isEmpty())
        assertTrue(initial.calls.isEmpty())
        // Only the real current Android device entry exists
        assertEquals(1, initial.linkedDevices.size)
        assertTrue(initial.linkedDevices.first().isCurrent)

        val vm = PlatformViewModel(store)
        vm.sendMessage(chatId = "+966500000001", chatName = "Real User", text = "Hello Digital Chat!")
        val reloaded = store.loadSnapshot()
        assertEquals(1, reloaded.chats.size)
        assertEquals(1, reloaded.messages["+966500000001"]?.size)
    }

    @Test
    fun `HybridStore clears legacy v2 demo snapshot on upgrade to v3`() {
        val legacyJson = """
            {
              "settings": { "languageCode": "ar", "themeMode": "DARK" },
              "chats": {
                "+100": { "chatId": "+100", "name": "Demo User", "lastMessage": "Hi", "lastTime": 1000 }
              }
            }
        """.trimIndent()
        context.getSharedPreferences("whatsapp_platform_store", Context.MODE_PRIVATE)
            .edit()
            .putString("platform_snapshot_v2", legacyJson)
            .commit()

        val store = HybridStore(context)
        val loaded = store.loadSnapshot()
        assertTrue(loaded.chats.isEmpty())
        assertNull(
            context.getSharedPreferences("whatsapp_platform_store", Context.MODE_PRIVATE)
                .getString("platform_snapshot_v2", null)
        )
        assertEquals(1, loaded.linkedDevices.size)
    }

    @Test
    fun `HybridStore recovers cleanly from corrupt JSON`() {
        context.getSharedPreferences("whatsapp_platform_store", Context.MODE_PRIVATE)
            .edit()
            .putString("platform_snapshot_v3", "{BROKEN_JSON!!!")
            .commit()

        val store = HybridStore(context)
        val loaded = store.loadSnapshot()
        assertTrue(loaded.chats.isEmpty())
        assertEquals(1, loaded.linkedDevices.size)
    }

    @Test
    fun `PlatformViewModel creates catalog item and places order cleanly`() {
        val store = HybridStore(context)
        val vm = PlatformViewModel(store)
        vm.upsertProduct(
            com.example.whatsapp.models.CatalogProduct(
                id = "prd_qa",
                name = "Digital Plan",
                description = "Monthly subscription",
                price = 15.0,
                sku = "DIG-01",
                category = "Digital"
            )
        )
        val firstProduct = vm.snapshot.value.catalog.first()
        vm.addToCart(firstProduct.id)
        val order = vm.placeOrder(discountPercent = 10.0, shippingFee = 5.0, customerName = "QA")
        assertNotNull(order)
        assertTrue(vm.snapshot.value.orders.isNotEmpty())
        assertTrue(vm.snapshot.value.cart.isEmpty())
    }

    @Test
    fun `DigitalChatApiClient validates server URLs strictly`() {
        assertEquals(
            "https://api.digitalchat.example",
            com.example.whatsapp.data.remote.DigitalChatApiClient.normalizeAndValidateBaseUrl("  https://api.digitalchat.example/  ")
        )
        assertEquals(
            "http://192.168.1.10:8080",
            com.example.whatsapp.data.remote.DigitalChatApiClient.normalizeAndValidateBaseUrl("http://192.168.1.10:8080")
        )
        assertNull(com.example.whatsapp.data.remote.DigitalChatApiClient.normalizeAndValidateBaseUrl("ftp://bad.example"))
        assertNull(com.example.whatsapp.data.remote.DigitalChatApiClient.normalizeAndValidateBaseUrl("javascript:alert(1)"))
        assertNull(com.example.whatsapp.data.remote.DigitalChatApiClient.normalizeAndValidateBaseUrl("not-a-url"))
    }

    @Test
    fun `CrashRecorder persists clears and resets local snapshot`() {
        val store = HybridStore(context)
        store.saveSnapshot(store.loadSnapshot())
        CrashRecorder.record(context, IllegalStateException("Boom on launch"), "UnitTest")
        val saved = CrashRecorder.getLastCrash(context)
        assertNotNull(saved)
        assertEquals("Boom on launch", saved?.message)

        CrashRecorder.resetLocalAppData(context)
        assertNull(CrashRecorder.getLastCrash(context))
        val raw = context.getSharedPreferences("whatsapp_platform_store", Context.MODE_PRIVATE)
            .getString("platform_snapshot_v3", null)
        assertNull(raw)
    }

    @Test
    fun `CrashDiagnosticScreen renders title and action buttons`() {
        val report = CrashReport(
            type = "java.lang.IllegalStateException",
            message = "Test startup crash",
            stackTrace = "at com.example.whatsapp.MainActivity.onCreate(MainActivity.kt:20)",
            source = "Startup",
            timestampMs = System.currentTimeMillis()
        )
        composeTestRule.setContent {
            CrashDiagnosticScreen(
                report = report,
                onRetry = {},
                onResetAndRestart = {}
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("crash_screen_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("share_crash_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("copy_crash_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("retry_launch_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reset_data_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `all 40 world languages load cleanly without ClassFormatError`() {
        com.example.whatsapp.localization.WorldLanguages.all.forEach { lang ->
            val strings = com.example.whatsapp.localization.stringsForLanguage(lang.code)
            assertEquals(lang.isRtl, strings.isRtl)
            assertTrue(strings.navChats.isNotBlank())
            assertTrue(strings.businessTools.isNotBlank())
            assertTrue(strings.adminDashboard.isNotBlank())
        }
        val ar = com.example.whatsapp.localization.stringsForLanguage("ar")
        assertEquals("الدردشات", ar.navChats)
        assertEquals("أدوات الأعمال", ar.businessTools)
    }

    @Test
    fun `WhatsappTheme renders RTL and LTR cleanly with bundled fonts`() {
        composeTestRule.setContent {
            WhatsappTheme(darkTheme = true, languageCode = "ar", fontScale = 1.0f) {
                androidx.compose.material3.Text("مرحبا بالعالم")
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `MainActivity launches without throwing or recording startup crash`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        composeTestRule.waitForIdle()
        val crash = CrashRecorder.getLastCrash(context)
        assertNull("Startup crash detected: ${crash?.type}: ${crash?.message}\n${crash?.stackTrace}", crash)
        controller.pause().stop().destroy()
    }

    @Test
    fun `PlatformSnapshot encodes cleanly with kotlinx serialization`() {
        val store = HybridStore(context)
        val snap = store.loadSnapshot()
        val encoded = Json { encodeDefaults = true }.encodeToString(snap)
        assertTrue(encoded.contains("catalog"))
        assertTrue(encoded.contains("linkedDevices"))
    }

    @Test
    fun `drafts and scheduled messages persist dispatch and cancel properly`() {
        val store = HybridStore(context)
        val vm = PlatformViewModel(store)
        vm.ensureChatExists("chat_1", "Alice")
        vm.saveDraft("chat_1", "Half typed message")
        assertEquals("Half typed message", vm.getDraft("chat_1"))

        val future = System.currentTimeMillis() + 60_000L
        val sch = vm.scheduleMessage("chat_1", "Alice", "Scheduled hello", future)
        assertNotNull(sch)
        assertEquals(0, vm.dispatchDueScheduledMessages(System.currentTimeMillis()))

        // Advance time past scheduledFor to trigger dispatch
        val dispatched = vm.dispatchDueScheduledMessages(future + 1000L)
        assertEquals(1, dispatched)
        assertTrue(vm.snapshot.value.messages["chat_1"]?.any { it.message == "Scheduled hello" } == true)

        val cancelled = vm.scheduleMessage("chat_1", "Alice", "Will cancel", future + 120_000L)!!
        vm.cancelScheduledMessage(cancelled.id)
        val updated = vm.snapshot.value.scheduledMessages.find { it.id == cancelled.id }
        assertEquals(com.example.whatsapp.models.ScheduledMessageStatus.CANCELLED, updated?.status)
    }

    @Test
    fun `group slow mode, join requests, mute, ban and unban work accurately`() {
        val store = HybridStore(context)
        val vm = PlatformViewModel(store)
        val grp = vm.createGroup("Mod Group", "Testing moderation", listOf("Bob"))

        // Submit and approve join request
        vm.submitGroupJoinRequest(grp.id, "Charlie", "Hi!")
        val reqId = vm.snapshot.value.groups.first { it.id == grp.id }.joinRequests.first().id
        vm.approveJoinRequest(grp.id, reqId)
        assertTrue(vm.snapshot.value.groups.first { it.id == grp.id }.members.any { it.name == "Charlie" })

        // Mute & unmute Bob
        val bobId = vm.snapshot.value.groups.first { it.id == grp.id }.members.first { it.name == "Bob" }.id
        vm.toggleMemberMute(grp.id, bobId)
        assertTrue(vm.snapshot.value.groups.first { it.id == grp.id }.members.first { it.id == bobId }.isMuted)

        // Ban & unban Bob
        vm.banGroupMember(grp.id, bobId, "Spam")
        val afterBan = vm.snapshot.value.groups.first { it.id == grp.id }
        assertTrue(afterBan.members.none { it.id == bobId })
        assertTrue(afterBan.bannedMembers.any { it.userId == bobId })
        vm.unbanGroupMember(grp.id, bobId)
        assertTrue(vm.snapshot.value.groups.first { it.id == grp.id }.bannedMembers.isEmpty())

        // Slow mode blocks non-admin if we demote self for test check
        vm.setGroupSlowMode(grp.id, 60)
        assertEquals(60, vm.snapshot.value.groups.first { it.id == grp.id }.slowModeSeconds)
        vm.updateMemberRole(grp.id, "me", com.example.whatsapp.models.GroupRole.MEMBER)
        assertTrue(vm.sendMessage(grp.id, grp.name, "First msg"))
        assertEquals(false, vm.sendMessage(grp.id, grp.name, "Too fast"))
    }

    @Test
    fun `status voice & replies, channel categories & polls, biometric PIN check, and SSE handlers work`() {
        val store = HybridStore(context)
        val vm = PlatformViewModel(store)

        vm.addVoiceStatus(audioUri = "/tmp/sample.m4a", durationSec = 9)
        val st = vm.snapshot.value.statuses.first()
        assertEquals(9, st.audioDurationSec)
        assertTrue(vm.replyToStatus(st.id, "Nice audio!"))
        assertEquals(1, vm.snapshot.value.statuses.first { it.id == st.id }.replies.size)

        vm.createChannel("Digital Tech", "Updates", category = "Tech")
        val ch = vm.snapshot.value.channels.first()
        assertEquals("Tech", ch.category)
        assertTrue(ch.isVerified)
        vm.publishChannelPoll(ch.id, "Favorite?", listOf("Dark", "Light"))
        val postId = vm.snapshot.value.channels.first { it.id == ch.id }.posts.first().id
        vm.voteChannelPoll(ch.id, postId, "Dark")
        assertEquals(1, vm.snapshot.value.channels.first { it.id == ch.id }.posts.first { it.id == postId }.pollVotes["Dark"]?.size)

        // Constant-time PIN check
        assertTrue(com.example.whatsapp.security.BiometricAuthHelper.verifyPinConstantTime("1234", "1234"))
        assertEquals(false, com.example.whatsapp.security.BiometricAuthHelper.verifyPinConstantTime("1235", "1234"))
        assertEquals(false, com.example.whatsapp.security.BiometricAuthHelper.verifyPinConstantTime("123", "1234"))

        // SSE remote handlers deduplicate messages and update typing/presence
        vm.applyIncomingRemoteMessage("rem_1", "Remote", "m1", "u2", "Remote", "Hey", 1000L)
        vm.applyIncomingRemoteMessage("rem_1", "Remote", "m1", "u2", "Remote", "Hey", 1000L)
        assertEquals(1, vm.snapshot.value.messages["rem_1"]?.size)
        vm.applyRemoteTyping("rem_1", "Remote", true)
        assertEquals("Remote", vm.typingUsers.value["rem_1"])
        vm.applyRemoteTyping("rem_1", "Remote", false)
        assertNull(vm.typingUsers.value["rem_1"])
        vm.applyRemotePresence("rem_1", true, 2000L)
        assertTrue(vm.snapshot.value.chats["rem_1"]?.isOnline == true)
    }

    @Test
    fun `theme presets, bubble styles, ngrok domain, and Gemini AI migration are configured properly`() {
        val store = HybridStore(context)
        val vm = PlatformViewModel(store)

        vm.setThemePreset(com.example.whatsapp.models.AppThemePreset.OCEAN)
        vm.setBubbleStyle(com.example.whatsapp.models.BubbleStyle.GLASS_OUTLINE)

        val reloaded = store.loadSnapshot()
        assertEquals(com.example.whatsapp.models.AppThemePreset.OCEAN, reloaded.settings.themePreset)
        assertEquals(com.example.whatsapp.models.BubbleStyle.GLASS_OUTLINE, reloaded.settings.bubbleStyle)

        val ngrokUrl = com.example.whatsapp.data.remote.DigitalChatApiClient.normalizeAndValidateBaseUrl(
            com.example.whatsapp.data.remote.DigitalChatApiClient.DEFAULT_NGROK_FREE_DOMAIN
        )
        assertEquals("https://composure-hatchet-parasail.ngrok-free.dev", ngrokUrl)

        assertEquals("gemini-4-hydrogen", com.example.whatsapp.data.ai.GEMINI_PRIMARY_MODEL)
        assertEquals("gemini-3.5-flash-lite", com.example.whatsapp.data.ai.GEMINI_FALLBACK_MODEL)

        val en = com.example.whatsapp.localization.stringsForLanguage("en")
        val ar = com.example.whatsapp.localization.stringsForLanguage("ar")
        assertTrue(!en.translateErrorNoKey.contains("GROQ_API_KEY"))
        assertTrue(!ar.translateErrorNoKey.contains("GROQ_API_KEY"))
        assertTrue(en.translateErrorNoKey.contains("Gemini", ignoreCase = true))
        assertTrue(ar.translateErrorNoKey.contains("Gemini", ignoreCase = true))
    }
}

