package com.example.whatsapp

import android.app.Application
import com.example.whatsapp.diagnostics.CrashRecorder
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class WhatsAppCloneApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        runCatching { CrashRecorder.installGlobalHandler(this) }
    }
}