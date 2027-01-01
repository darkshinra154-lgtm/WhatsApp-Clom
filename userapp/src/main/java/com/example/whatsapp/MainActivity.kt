package com.example.whatsapp

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider
import com.example.whatsapp.data.remote.DigitalChatApiClient
import com.example.whatsapp.data.remote.SseEvent
import com.example.whatsapp.diagnostics.CrashRecorder
import com.example.whatsapp.diagnostics.CrashReport
import com.example.whatsapp.models.ThemeMode
import com.example.whatsapp.presentation.diagnostics.CrashDiagnosticScreen
import com.example.whatsapp.presentation.navigation.WhatsAppNavigationSystem
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import com.example.whatsapp.security.configureAppCheck
import com.example.whatsapp.ui.theme.WhatsappTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        var startupError: CrashReport? = null
        try {
            super.onCreate(savedInstanceState)
        } catch (t: Throwable) {
            startupError = CrashRecorder.record(this, t, "MainActivity.superOnCreate")
        }

        // Configure Firebase App Check with launch intent before ViewModels or Compose UI
        configureAppCheck(this, intent)

        runCatching { enableEdgeToEdge() }

        val savedCrash = startupError ?: CrashRecorder.getLastCrash(this)
        val platformViewModel: PlatformViewModel? = if (savedCrash == null) {
            try {
                ViewModelProvider(this)[PlatformViewModel::class.java]
            } catch (t: Throwable) {
                startupError = CrashRecorder.record(this, t, "PlatformViewModel.init")
                null
            }
        } else null

        val activeCrash = savedCrash ?: startupError

        setContent {
            val crashState = remember { mutableStateOf(activeCrash) }
            val currentCrash = crashState.value
            if (currentCrash != null || platformViewModel == null) {
                CrashDiagnosticScreen(
                    report = currentCrash ?: CrashReport(
                        type = "IllegalStateException",
                        message = "PlatformViewModel failed to initialize",
                        stackTrace = "",
                        source = "MainActivity.setContent",
                        timestampMs = System.currentTimeMillis()
                    ),
                    onRetry = {
                        CrashRecorder.clearCrash(this)
                        crashState.value = null
                        CrashRecorder.restartApp(this)
                    },
                    onResetAndRestart = {
                        CrashRecorder.resetLocalAppData(this)
                        crashState.value = null
                        CrashRecorder.restartApp(this)
                    }
                )
            } else {
                val snapshot by platformViewModel.snapshot.collectAsState()
                val settings = snapshot.settings
                val isDark = when (settings.themeMode) {
                    ThemeMode.DARK -> true
                    ThemeMode.LIGHT -> false
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                }

                LaunchedEffect(settings.serverSyncEnabled, settings.serverUrl) {
                    val token = platformViewModel.getServerAuthToken()
                    if (settings.serverSyncEnabled && settings.serverUrl.isNotBlank() && token.isNotBlank()) {
                        DigitalChatApiClient.streamEvents(
                            rawBaseUrl = settings.serverUrl,
                            token = token,
                            onConnectionState = { online -> platformViewModel.setServerOnline(online) },
                            onEvent = { event ->
                                when (event) {
                                    SseEvent.Connected -> platformViewModel.setServerOnline(true)
                                    is SseEvent.NewMessage -> platformViewModel.applyIncomingRemoteMessage(
                                        chatId = event.chatId,
                                        chatName = event.senderName.ifBlank { event.chatId },
                                        messageId = event.messageId,
                                        senderId = event.senderId,
                                        senderName = event.senderName,
                                        text = event.text,
                                        timestamp = event.timestamp
                                    )
                                    is SseEvent.Typing -> platformViewModel.applyRemoteTyping(
                                        chatId = event.chatId,
                                        userName = event.userName,
                                        typing = event.typing
                                    )
                                    is SseEvent.Presence -> platformViewModel.applyRemotePresence(
                                        userId = event.userId,
                                        online = event.online,
                                        lastSeen = event.lastSeen
                                    )
                                    is SseEvent.CallSignal -> platformViewModel.applyIncomingCallSignal(event)
                                }
                            }
                        )
                    } else {
                        platformViewModel.setServerOnline(false)
                    }
                }

                WhatsappTheme(
                    darkTheme = isDark,
                    themePreset = settings.themePreset,
                    bubbleStyle = settings.bubbleStyle,
                    languageCode = settings.languageCode,
                    fontScale = settings.fontScale.scale
                ) {
                    WhatsAppNavigationSystem(platformViewModel = platformViewModel)
                }
            }
        }
    }
}
