package com.example.whatsapp.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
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
import com.example.whatsapp.models.AppThemePreset
import com.example.whatsapp.models.BubbleStyle

data class BubblePalette(
    val outgoingStart: Color,
    val outgoingEnd: Color,
    val incoming: Color,
    val outgoingText: Color,
    val incomingText: Color,
    val metaColor: Color,
    val accent: Color
)

private val EmeraldDarkScheme = darkColorScheme(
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

private val EmeraldLightScheme = lightColorScheme(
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

private val ClassicDarkScheme = darkColorScheme(
    primary = Color(0xFF25D366),
    onPrimary = Color(0xFF042214),
    primaryContainer = Color(0xFF103629),
    onPrimaryContainer = Color(0xFF25D366),
    secondary = Color(0xFF00A884),
    onSecondary = Color(0xFF032312),
    secondaryContainer = Color(0xFF202C33),
    onSecondaryContainer = Color(0xFFE9EDEF),
    tertiary = Color(0xFF53BDEB),
    background = Color(0xFF0B141A),
    onBackground = Color(0xFFE9EDEF),
    surface = Color(0xFF111B21),
    onSurface = Color(0xFFE9EDEF),
    surfaceVariant = Color(0xFF202C33),
    onSurfaceVariant = Color(0xFF8696A0),
    outlineVariant = Color(0xFF2A3942),
    error = DangerRed
)

private val ClassicLightScheme = lightColorScheme(
    primary = Color(0xFF1DAA61),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8FDD2),
    onPrimaryContainer = Color(0xFF103629),
    secondary = Color(0xFF008069),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0F2F5),
    onSecondaryContainer = Color(0xFF111B21),
    tertiary = Color(0xFF0284C7),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111B21),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111B21),
    surfaceVariant = Color(0xFFF0F2F5),
    onSurfaceVariant = Color(0xFF54656F),
    outlineVariant = Color(0xFFE2E6EA),
    error = DangerRed
)

private val OceanDarkScheme = darkColorScheme(
    primary = OceanPrimaryDark,
    onPrimary = Color(0xFF05243A),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF123247),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF60A5FA),
    background = Color(0xFF06131E),
    onBackground = Color(0xFFE6F4FE),
    surface = Color(0xFF0B1F2E),
    onSurface = Color(0xFFE6F4FE),
    surfaceVariant = Color(0xFF132D41),
    onSurfaceVariant = Color(0xFF94B9D0),
    outlineVariant = Color(0xFF1E4460),
    error = DangerRed
)

private val OceanLightScheme = lightColorScheme(
    primary = OceanPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEBF6FD),
    onSecondaryContainer = Color(0xFF075985),
    tertiary = Color(0xFF0EA5E9),
    background = Color(0xFFF4F9FC),
    onBackground = Color(0xFF082032),
    surface = Color.White,
    onSurface = Color(0xFF082032),
    surfaceVariant = Color(0xFFE5F0F7),
    onSurfaceVariant = Color(0xFF47697E),
    outlineVariant = Color(0xFFCCE0EC),
    error = DangerRed
)

private val RoyalDarkScheme = darkColorScheme(
    primary = RoyalPrimaryDark,
    onPrimary = Color(0xFF250B56),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFFC084FC),
    onSecondary = Color(0xFF2E1065),
    secondaryContainer = Color(0xFF271B44),
    onSecondaryContainer = Color(0xFFF3E8FF),
    tertiary = Color(0xFFF472B6),
    background = Color(0xFF0E0A18),
    onBackground = Color(0xFFF5F3FF),
    surface = Color(0xFF171127),
    onSurface = Color(0xFFF5F3FF),
    surfaceVariant = Color(0xFF241B3B),
    onSurfaceVariant = Color(0xFFB4A5D3),
    outlineVariant = Color(0xFF392B5C),
    error = DangerRed
)

private val RoyalLightScheme = lightColorScheme(
    primary = RoyalPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF4F0FF),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = Color(0xFFEC4899),
    background = Color(0xFFF8F6FC),
    onBackground = Color(0xFF1B1033),
    surface = Color.White,
    onSurface = Color(0xFF1B1033),
    surfaceVariant = Color(0xFFEDE8F7),
    onSurfaceVariant = Color(0xFF605180),
    outlineVariant = Color(0xFFDAD0EE),
    error = DangerRed
)

fun colorSchemeFor(preset: AppThemePreset, isDark: Boolean): ColorScheme = when (preset) {
    AppThemePreset.EMERALD -> if (isDark) EmeraldDarkScheme else EmeraldLightScheme
    AppThemePreset.CLASSIC -> if (isDark) ClassicDarkScheme else ClassicLightScheme
    AppThemePreset.OCEAN -> if (isDark) OceanDarkScheme else OceanLightScheme
    AppThemePreset.ROYAL -> if (isDark) RoyalDarkScheme else RoyalLightScheme
}

fun bubblePaletteFor(preset: AppThemePreset, isDark: Boolean): BubblePalette = when (preset) {
    AppThemePreset.EMERALD -> if (isDark) {
        BubblePalette(OutgoingBubbleDarkStart, OutgoingBubbleDarkEnd, IncomingBubbleDark, DarkText, DarkText, DarkSecondaryText, WhatsAppGreen)
    } else {
        BubblePalette(OutgoingBubbleLightStart, OutgoingBubbleLightEnd, IncomingBubbleLight, Color(0xFF0B1F19), Color(0xFF0B1F19), Color(0xFF4F6B62), WhatsAppDarkGreen)
    }
    AppThemePreset.CLASSIC -> if (isDark) {
        BubblePalette(ClassicOutgoingDarkStart, ClassicOutgoingDarkEnd, Color(0xFF1F2C33), Color(0xFFE9EDEF), Color(0xFFE9EDEF), Color(0xFF8696A0), ClassicPrimaryDark)
    } else {
        BubblePalette(ClassicOutgoingLightStart, ClassicOutgoingLightEnd, Color.White, Color(0xFF111B21), Color(0xFF111B21), Color(0xFF54656F), ClassicPrimaryLight)
    }
    AppThemePreset.OCEAN -> if (isDark) {
        BubblePalette(OceanOutgoingDarkStart, OceanOutgoingDarkEnd, Color(0xFF132D41), Color(0xFFE6F4FE), Color(0xFFE6F4FE), Color(0xFF94B9D0), OceanPrimaryDark)
    } else {
        BubblePalette(OceanOutgoingLightStart, OceanOutgoingLightEnd, Color.White, Color(0xFF082032), Color(0xFF082032), Color(0xFF47697E), OceanPrimaryLight)
    }
    AppThemePreset.ROYAL -> if (isDark) {
        BubblePalette(RoyalOutgoingDarkStart, RoyalOutgoingDarkEnd, Color(0xFF241B3B), Color(0xFFF5F3FF), Color(0xFFF5F3FF), Color(0xFFB4A5D3), RoyalPrimaryDark)
    } else {
        BubblePalette(RoyalOutgoingLightStart, RoyalOutgoingLightEnd, Color.White, Color(0xFF1B1033), Color(0xFF1B1033), Color(0xFF605180), RoyalPrimaryLight)
    }
}

val LocalThemePreference = compositionLocalOf { false }
val LocalThemePreset = compositionLocalOf { AppThemePreset.EMERALD }
val LocalBubbleStyle = compositionLocalOf { BubbleStyle.CLASSIC_TAIL }
val LocalBubblePalette = compositionLocalOf { bubblePaletteFor(AppThemePreset.EMERALD, false) }

@Composable
fun WhatsappTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    themePreset: AppThemePreset = AppThemePreset.EMERALD,
    bubbleStyle: BubbleStyle = BubbleStyle.CLASSIC_TAIL,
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
        else -> colorSchemeFor(themePreset, isDark)
    }

    val bubblePalette = bubblePaletteFor(themePreset, isDark)

    CompositionLocalProvider(
        LocalThemePreference provides isDark,
        LocalThemePreset provides themePreset,
        LocalBubbleStyle provides bubbleStyle,
        LocalBubblePalette provides bubblePalette,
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