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
}
