package com.example.whatsapp.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.localization.stringsForLanguage

private val DarkColorScheme = darkColorScheme(
    primary = WhatsAppGreen,
    onPrimary = Color(0xFF042219),
    primaryContainer = Color(0xFF0B3B2E),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = EmeraldGlowAccent,
    onSecondary = Color(0xFF042219),
    secondaryContainer = Color(0xFF14352B),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = ReadTickBlue,
    background = DarkBackground,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkSecondaryText,
    outlineVariant = DarkHairline,
    error = DangerRed
)

private val LightColorScheme = lightColorScheme(
    primary = WhatsAppDarkGreen,
    onPrimary = Color.White,
    primaryContainer = WhatsAppMintGreen,
    onPrimaryContainer = Color(0xFF022C22),
    secondary = WhatsAppGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F7F0),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = ReadTickBlue,
    background = LightBackground,
    onBackground = Color(0xFF0B1F19),
    surface = LightSurface,
    onSurface = Color(0xFF0B1F19),
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = Color(0xFF4F6B62),
    outlineVariant = LightHairline,
    error = DangerRed
)

val LocalThemePreference = compositionLocalOf { false }

@Composable
fun WhatsappTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    languageCode: String = "en",
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val isDark = darkTheme
    val appStrings = stringsForLanguage(languageCode)
    val layoutDirection = if (appStrings.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(
        LocalThemePreference provides isDark,
        LocalAppStrings provides appStrings,
        LocalLayoutDirection provides layoutDirection
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(isRtl = appStrings.isRtl, fontScale = fontScale),
            content = content
        )
    }
}