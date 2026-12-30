package com.example.whatsapp.diagnostics

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.whatsapp.MainActivity
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CrashReport(
    val type: String,
    val message: String,
    val stackTrace: String,
    val source: String,
    val timestampMs: Long
) {
    fun formatForCopy(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val formattedTime = formatter.format(Date(timestampMs))
        return buildString {
            appendLine("App Crash Diagnostic Report")
            appendLine("Time: $formattedTime")
            appendLine("Source: $source")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Type: $type")
            appendLine("Message: $message")
            appendLine()
            appendLine("Stack Trace:")
            appendLine(stackTrace)
        }
    }
}

object CrashRecorder {
    private const val TAG = "CrashRecorder"
    private const val PREFS_NAME = "whatsapp_crash_guard"
    private const val KEY_HAS_CRASH = "has_crash"
    private const val KEY_TYPE = "crash_type"
    private const val KEY_MESSAGE = "crash_message"
    private const val KEY_STACK = "crash_stack"
    private const val KEY_SOURCE = "crash_source"
    private const val KEY_TIMESTAMP = "crash_timestamp"
    private const val MAX_STACK_CHARS = 8000

    @Volatile
    private var installed = false

    private fun isHarmlessProfileInstallerCrash(threadName: String, throwable: Throwable): Boolean {
        val stack = throwable.stackTrace.joinToString("\n") { "${it.className}.${it.methodName}" }
        val isProfile = stack.contains("androidx.profileinstaller.ProfileInstallerInitializer") ||
            stack.contains("androidx.profileinstaller.ProfileInstaller.writeProfile")
        val isFutureClass = throwable is NoClassDefFoundError &&
            (throwable.message?.contains("AbstractResolvableFuture") == true ||
                throwable.message?.contains("ListenableFuture") == true)
        return isProfile && isFutureClass && threadName != "main"
    }

    fun installGlobalHandler(application: Application) {
        if (installed) return
        synchronized(this) {
            if (installed) return
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                val suppress = runCatching { isHarmlessProfileInstallerCrash(thread.name, throwable) }
                    .getOrDefault(false)
                try {
                    if (suppress) {
                        Log.w(TAG, "Ignored non-fatal ProfileInstaller error on ${thread.name}", throwable)
                        return@setDefaultUncaughtExceptionHandler
                    }
                    Log.e(TAG, "Uncaught exception on thread ${thread.name}", throwable)
                    record(
                        context = application,
                        throwable = throwable,
                        source = "Uncaught (${thread.name})"
                    )
                } catch (_: Throwable) {
                    // Never mask original exception inside handler
                } finally {
                    if (!suppress) {
                        previousHandler?.uncaughtException(thread, throwable)
                    }
                }
            }
            installed = true
        }
    }

    fun record(context: Context, throwable: Throwable, source: String): CrashReport {
        val stack = runCatching {
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            sw.toString().take(MAX_STACK_CHARS)
        }.getOrDefault(throwable.stackTraceToString().take(MAX_STACK_CHARS))

        val report = CrashReport(
            type = throwable::class.java.name,
            message = throwable.localizedMessage ?: throwable.message ?: "No error message",
            stackTrace = stack,
            source = source,
            timestampMs = System.currentTimeMillis()
        )

        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_HAS_CRASH, true)
                .putString(KEY_TYPE, report.type)
                .putString(KEY_MESSAGE, report.message)
                .putString(KEY_STACK, report.stackTrace)
                .putString(KEY_SOURCE, report.source)
                .putLong(KEY_TIMESTAMP, report.timestampMs)
                .commit()
        }
        return report
    }

    fun getLastCrash(context: Context): CrashReport? {
        return runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_HAS_CRASH, false)) return null
            CrashReport(
                type = prefs.getString(KEY_TYPE, "Unknown") ?: "Unknown",
                message = prefs.getString(KEY_MESSAGE, "No message") ?: "No message",
                stackTrace = prefs.getString(KEY_STACK, "") ?: "",
                source = prefs.getString(KEY_SOURCE, "Startup") ?: "Startup",
                timestampMs = prefs.getLong(KEY_TIMESTAMP, System.currentTimeMillis())
            )
        }.getOrNull()
    }

    fun clearCrash(context: Context) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
    }

    fun resetLocalAppData(context: Context) {
        runCatching {
            context.getSharedPreferences("whatsapp_platform_store", Context.MODE_PRIVATE)
                .edit()
                .clear()
                .commit()
        }
        clearCrash(context)
    }

    fun restartApp(context: Context) {
        runCatching {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            context.startActivity(intent)
        }
    }
}
