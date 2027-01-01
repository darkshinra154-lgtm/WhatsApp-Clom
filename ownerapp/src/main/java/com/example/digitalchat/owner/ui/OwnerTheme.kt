package com.example.digitalchat.owner.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val OwnerDarkScheme = darkColorScheme(
    primary = Color(0xFFF59E0B),           // Distinct Amber accent so Owner never confuses with userapp
    onPrimary = Color(0xFF1F1300),
    primaryContainer = Color(0xFF3E2A06),
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = Color(0xFF25D366),         // Live connected green matching Digital Chat ecosystem
    onSecondary = Color(0xFF042214),
    secondaryContainer = Color(0xFF103629),
    onSecondaryContainer = Color(0xFF86EFAC),
    background = Color(0xFF0B141A),
    onBackground = Color(0xFFE9EDEF),
    surface = Color(0xFF111B21),
    onSurface = Color(0xFFE9EDEF),
    surfaceVariant = Color(0xFF202C33),
    onSurfaceVariant = Color(0xFF8696A0),
    outlineVariant = Color(0xFF2A3942),
    error = Color(0xFFEF4444)
)

@Composable
fun OwnerTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(colorScheme = OwnerDarkScheme, content = content)
    }
}
