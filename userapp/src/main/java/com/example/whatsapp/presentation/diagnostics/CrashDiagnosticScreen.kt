package com.example.whatsapp.presentation.diagnostics

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme
import com.example.whatsapp.diagnostics.CrashReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val SafeLightColors = lightColorScheme(
    primary = Color(0xFF008169),
    onPrimary = Color.White,
    background = Color(0xFFF6F7F8),
    surface = Color.White,
    onBackground = Color(0xFF111B21),
    onSurface = Color(0xFF111B21),
    surfaceVariant = Color(0xFFECEFF1),
    onSurfaceVariant = Color(0xFF54656F),
    error = Color(0xFFD32F2F),
    onError = Color.White
)

private val SafeDarkColors = darkColorScheme(
    primary = Color(0xFF19AB60),
    onPrimary = Color.White,
    background = Color(0xFF0B141A),
    surface = Color(0xFF1F2C33),
    onBackground = Color(0xFFE9EDEF),
    onSurface = Color(0xFFE9EDEF),
    surfaceVariant = Color(0xFF182229),
    onSurfaceVariant = Color(0xFF99ABB5),
    error = Color(0xFFEF5350),
    onError = Color.Black
)

/**
 * Self-contained fallback diagnostic screen that does NOT depend on custom fonts,
 * Hilt ViewModels, HybridStore, or Navigation so it always renders even during startup failures.
 */
@Composable
fun CrashDiagnosticScreen(
    report: CrashReport,
    onRetry: () -> Unit,
    onResetAndRestart: () -> Unit
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val isArabic = remember { Locale.getDefault().language.startsWith("ar") }
    var showResetConfirm by remember { mutableStateOf(false) }

    val formattedTime = remember(report.timestampMs) {
        runCatching {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(report.timestampMs))
        }.getOrDefault(report.timestampMs.toString())
    }

    val title = if (isArabic) "تعذّر فتح التطبيق بشكل طبيعي" else "App startup error"
    val subtitle = if (isArabic) {
        "تم التقاط سبب التوقف بدل إغلاق التطبيق. يمكنك نسخ التفاصيل أو إعادة المحاولة أو مسح البيانات المحلية."
    } else {
        "The crash details were captured instead of closing the app. You can copy the report, retry, or reset local cached data."
    }
    val typeLabel = if (isArabic) "نوع الخطأ" else "Exception type"
    val messageLabel = if (isArabic) "رسالة الخطأ" else "Message"
    val sourceLabel = if (isArabic) "المصدر" else "Source"
    val timeLabel = if (isArabic) "الوقت" else "Time"
    val stackLabel = if (isArabic) "تفاصيل التتبع (Stack Trace)" else "Stack trace"
    val copyLabel = if (isArabic) "نسخ تفاصيل الخطأ" else "Copy error details"
    val shareLabel = if (isArabic) "مشاركة التقرير" else "Share report"
    val copiedToast = if (isArabic) "تم نسخ تقرير الخطأ" else "Crash report copied"
    val retryLabel = if (isArabic) "إعادة المحاولة" else "Retry launch"
    val resetLabel = if (isArabic) "مسح البيانات المؤقتة وإعادة التشغيل" else "Reset local data & restart"
    val diagnosisHint = remember(report.type, report.message, report.stackTrace, isArabic) {
        val combined = "${report.type} ${report.message} ${report.stackTrace}"
        when {
            combined.contains("ProfileInstaller", true) || combined.contains("AbstractResolvableFuture", true) ->
                if (isArabic) "تلميح: هذا الخطأ مرتبط بمثبّت ملف التعريف الخلفي وتم تعطيله في الإصدار المحدّث. أعد المحاولة أو حدّث التثبيت."
                else "Hint: This came from the background profile installer and is disabled in the updated build. Retry or reinstall."
            combined.contains("OutOfMemory", true) ->
                if (isArabic) "تلميح: الذاكرة ممتلئة مؤقتاً. أغلق التطبيقات الأخرى وأعد فتح التطبيق."
                else "Hint: Low device memory. Close background apps and relaunch."
            combined.contains("Network", true) || combined.contains("UnknownHost", true) || combined.contains("Timeout", true) ->
                if (isArabic) "تلميح: تعذر الاتصال بالشبكة أو الخادم. تحقق من الإنترنت أو رابط ngrok."
                else "Hint: Network or server unreachable. Check your connection or ngrok URL."
            combined.contains("SecurityException", true) || combined.contains("Permission", true) ->
                if (isArabic) "تلميح: يرجى منح الصلاحية المطلوبة من إعدادات النظام ثم إعادة المحاولة."
                else "Hint: Grant the required permission in system settings and retry."
            else -> null
        }
    }
    val confirmTitle = if (isArabic) "تأكيد مسح البيانات المحلية" else "Reset local data?"
    val confirmBody = if (isArabic) {
        "سيتم مسح البيانات المحلية المخزّنة فقط (الإعدادات واللقطة المحلية) ثم إعادة فتح التطبيق بحالة نظيفة."
    } else {
        "This clears only the local cached app snapshot and restarts with clean default data."
    }
    val confirmAction = if (isArabic) "مسح وإعادة التشغيل" else "Reset & restart"
    val cancelLabel = if (isArabic) "إلغاء" else "Cancel"

    CompositionLocalProvider(
        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        MaterialTheme(
            colorScheme = if (isDark) SafeDarkColors else SafeLightColors
        ) {
            val colors = MaterialTheme.colorScheme
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                color = colors.background
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(colors.error.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = title,
                                tint = colors.error,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onBackground,
                                modifier = Modifier.testTag("crash_screen_title")
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DiagnosticRow(label = sourceLabel, value = report.source)
                            DiagnosticRow(label = timeLabel, value = formattedTime)
                            DiagnosticRow(
                                label = if (isArabic) "الجهاز والنظام" else "Device & OS",
                                value = "${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
                            )
                            DiagnosticRow(label = typeLabel, value = report.type, isMonospace = true)
                            DiagnosticRow(label = messageLabel, value = report.message, isError = true)
                        }
                    }

                    if (diagnosisHint != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colors.primary.copy(alpha = 0.12f)),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lightbulb,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = diagnosisHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface
                                )
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.surface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stackLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 120.dp, max = 260.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surfaceVariant)
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = report.stackTrace.ifBlank { report.type },
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = colors.onSurface
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            runCatching {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("CrashReport", report.formatForCopy()))
                                Toast.makeText(context, copiedToast, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("copy_crash_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = copyLabel, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Digital Chat Crash Report")
                                    putExtra(Intent.EXTRA_TEXT, report.formatForCopy())
                                }
                                context.startActivity(Intent.createChooser(share, shareLabel))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("share_crash_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = shareLabel, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onRetry,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("retry_launch_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = retryLabel, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("reset_data_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.error)
                    ) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = resetLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (showResetConfirm) {
                AlertDialog(
                    onDismissRequest = { showResetConfirm = false },
                    title = { Text(confirmTitle) },
                    text = { Text(confirmBody) },
                    confirmButton = {
                        Button(
                            onClick = {
                                showResetConfirm = false
                                onResetAndRestart()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = colors.error)
                        ) {
                            Text(confirmAction)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showResetConfirm = false }) {
                            Text(cancelLabel)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun DiagnosticRow(
    label: String,
    value: String,
    isMonospace: Boolean = false,
    isError: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
            fontWeight = if (isError) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}
