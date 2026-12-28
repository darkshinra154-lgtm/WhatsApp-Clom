package com.example.whatsapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider
import com.example.whatsapp.diagnostics.CrashRecorder
import com.example.whatsapp.diagnostics.CrashReport
import com.example.whatsapp.models.ThemeMode
import com.example.whatsapp.presentation.diagnostics.CrashDiagnosticScreen
import com.example.whatsapp.presentation.navigation.WhatsAppNavigationSystem
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import com.example.whatsapp.ui.theme.WhatsappTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        var startupError: CrashReport? = null
        try {
            super.onCreate(savedInstanceState)
        } catch (t: Throwable) {
            startupError = CrashRecorder.record(this, t, "MainActivity.superOnCreate")
        }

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

                WhatsappTheme(
                    darkTheme = isDark,
                    languageCode = settings.languageCode,
                    fontScale = settings.fontScale.scale
                ) {
                    WhatsAppNavigationSystem(platformViewModel = platformViewModel)
                }
            }
        }
    }
}
