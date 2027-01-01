package com.example.whatsapp.presentation.settings

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.models.AppFontScale
import com.example.whatsapp.models.AppThemePreset
import com.example.whatsapp.models.BubbleStyle
import com.example.whatsapp.models.ChatWallpaper
import com.example.whatsapp.models.ThemeMode
import com.example.whatsapp.presentation.chatscreen.components.ChatWallpaperBackground
import com.example.whatsapp.presentation.chatscreen.components.formatClockTime
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.PhoneAuthViewModel
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import com.example.whatsapp.ui.theme.bubblePaletteFor
import com.example.whatsapp.ui.theme.colorSchemeFor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubSettingsShell(
    title: String,
    navHostController: NavHostController,
    content: @Composable (PaddingValues) -> Unit
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.surface,
                    titleContentColor = colorScheme.onSurface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = { navHostController.popBackStack() },
                        modifier = Modifier.testTag("subsettings_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            content(PaddingValues(16.dp))
        }
    }
}

@Composable
private fun SettingSwitchTile(
    title: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

@Composable
fun AccountSettingsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val authViewModel: PhoneAuthViewModel = hiltViewModel()
    var showPinDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    SubSettingsShell(strings.account, navHostController) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    navHostController.navigate("${Routes.UserProfileSetScreen.route}/edit")
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.PersonOutline, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(strings.profile, style = MaterialTheme.typography.bodyLarge)
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showPinDialog = true }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Lock, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(strings.twoStepPin, style = MaterialTheme.typography.bodyLarge)
                            }
                            Text(
                                text = if (snapshot.settings.twoStepPin.isBlank()) strings.disabled else strings.enabled,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val json = platformViewModel.exportBackup()
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, json.take(4000))
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, strings.backupNow))
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Backup, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(strings.backupNow, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("account_logout_button")
                ) {
                    Text(strings.logout, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf(snapshot.settings.twoStepPin) }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(strings.twoStepPin) },
            text = {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                    label = { Text(strings.enterPinPrompt) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    platformViewModel.setTwoStepPin(pin)
                    showPinDialog = false
                    Toast.makeText(context, strings.done, Toast.LENGTH_SHORT).show()
                }) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text(strings.logout) },
            text = { Text(strings.confirm) },
            confirmButton = {
                Button(onClick = {
                    showLogoutDialog = false
                    authViewModel.signOut(context)
                    navHostController.navigate(Routes.WelcomeScreen.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }) { Text(strings.logout) }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
fun PrivacySettingsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val settings = snapshot.settings
    var showAppLockPinDialog by remember { mutableStateOf(false) }

    SubSettingsShell(strings.privacy, navHostController) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SettingSwitchTile(
                            title = strings.readReceipts,
                            checked = settings.readReceipts,
                            tag = "privacy_read_receipts",
                            onCheckedChange = { platformViewModel.updateSettings { s -> s.copy(readReceipts = it) } }
                        )
                        HorizontalDivider()
                        SettingSwitchTile(
                            title = strings.silenceUnknown,
                            checked = settings.silenceUnknownCallers,
                            tag = "privacy_silence_unknown",
                            onCheckedChange = {
                                platformViewModel.updateSettings { s -> s.copy(silenceUnknownCallers = it) }
                            }
                        )
                        HorizontalDivider()
                        SettingSwitchTile(
                            title = if (strings.isRtl) "قفل بالبصمة للدردشات المقفلة" else "Biometric lock for locked chats",
                            checked = settings.biometricLockEnabled,
                            tag = "privacy_biometric_lock",
                            onCheckedChange = { platformViewModel.setBiometricLockEnabled(it) }
                        )
                        HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showAppLockPinDialog = true }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(strings.lockChat, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "PIN ••••",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = strings.blockedContacts,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (snapshot.blocked.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Block, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(strings.noBlockedContacts, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                items(snapshot.blocked, key = { it.id }) { contact ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(contact.name, style = MaterialTheme.typography.bodyLarge)
                            TextButton(onClick = { platformViewModel.unblockContact(contact.id) }) {
                                Text(strings.unlockChat)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAppLockPinDialog) {
        var newPin by remember { mutableStateOf(settings.appLockPin) }
        AlertDialog(
            onDismissRequest = { showAppLockPinDialog = false },
            title = { Text(strings.enterPinPrompt) },
            text = {
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) newPin = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = newPin.length >= 4,
                    onClick = {
                        platformViewModel.setAppLockPin(newPin)
                        showAppLockPinDialog = false
                        Toast.makeText(context, strings.done, Toast.LENGTH_SHORT).show()
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAppLockPinDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
fun ChatsSettingsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val settings = snapshot.settings

    SubSettingsShell(strings.chatsSettings, navHostController) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Theme & Bubble Preview Card
            item {
                val isArabic = strings.isRtl
                val isDarkPreview = settings.themeMode == ThemeMode.DARK
                val previewPalette = bubblePaletteFor(settings.themePreset, isDarkPreview)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "معاينة مباشرة للمحادثة" else "Live Chat Preview",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        ChatWallpaperBackground(
                            wallpaper = settings.wallpaper,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .padding(0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val incomingShape = when (settings.bubbleStyle) {
                                    BubbleStyle.GRADIENT -> RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                                    BubbleStyle.GLASS_OUTLINE -> RoundedCornerShape(16.dp)
                                    BubbleStyle.CLASSIC_TAIL -> RoundedCornerShape(4.dp, 14.dp, 14.dp, 14.dp)
                                }
                                val outgoingShape = when (settings.bubbleStyle) {
                                    BubbleStyle.GRADIENT -> RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
                                    BubbleStyle.GLASS_OUTLINE -> RoundedCornerShape(16.dp)
                                    BubbleStyle.CLASSIC_TAIL -> RoundedCornerShape(14.dp, 4.dp, 14.dp, 14.dp)
                                }
                                Surface(
                                    shape = incomingShape,
                                    color = if (settings.bubbleStyle == BubbleStyle.GLASS_OUTLINE)
                                        previewPalette.incoming.copy(alpha = 0.65f) else previewPalette.incoming,
                                    border = if (settings.bubbleStyle == BubbleStyle.GLASS_OUTLINE)
                                        BorderStroke(1.dp, previewPalette.accent.copy(alpha = 0.4f)) else null
                                ) {
                                    Text(
                                        text = if (isArabic) "أهلاً! كيف يبدو الثيم الجديد؟" else "Hey! How does this theme look?",
                                        color = previewPalette.incomingText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.CenterEnd
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(outgoingShape)
                                            .background(
                                                if (settings.bubbleStyle == BubbleStyle.GLASS_OUTLINE) {
                                                    Brush.linearGradient(
                                                        listOf(
                                                            previewPalette.outgoingStart.copy(alpha = 0.65f),
                                                            previewPalette.outgoingEnd.copy(alpha = 0.50f)
                                                        )
                                                    )
                                                } else {
                                                    Brush.linearGradient(
                                                        listOf(previewPalette.outgoingStart, previewPalette.outgoingEnd)
                                                    )
                                                }
                                            )
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "رائع وأنيق جداً ✨" else "Super clean and crisp ✨",
                                            color = previewPalette.outgoingText,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4 Complete Theme Presets
            item {
                val isArabic = strings.isRtl
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "الألوان والثيمات (4 ثيمات)" else "Color Theme (4 Presets)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        AppThemePreset.entries.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                pair.forEach { preset ->
                                    val selected = settings.themePreset == preset
                                    val swatchScheme = colorSchemeFor(preset, isDark = false)
                                    Surface(
                                        onClick = { platformViewModel.setThemePreset(preset) },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        border = BorderStroke(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) swatchScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_preset_${preset.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(swatchScheme.primary, swatchScheme.secondary)
                                                        )
                                                    )
                                            )
                                            Text(
                                                text = if (isArabic) preset.labelAr else preset.labelEn,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3 Bubble Styles
            item {
                val isArabic = strings.isRtl
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isArabic) "شكل فقاعات الدردشة" else "Bubble Style",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BubbleStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = settings.bubbleStyle == style,
                                    onClick = { platformViewModel.setBubbleStyle(style) },
                                    label = {
                                        Text(
                                            text = if (isArabic) style.labelAr else style.labelEn,
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bubble_style_${style.id}")
                                )
                            }
                        }
                    }
                }
            }

            // Theme Mode
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.theme, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ThemeMode.LIGHT to strings.themeLight,
                                ThemeMode.DARK to strings.themeDark,
                                ThemeMode.SYSTEM to strings.themeSystem
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { platformViewModel.setThemeMode(mode) },
                                    label = { Text(label, maxLines = 1) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Font Scale
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.fontSize, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                AppFontScale.SMALL to strings.fontSmall,
                                AppFontScale.NORMAL to strings.fontNormal,
                                AppFontScale.LARGE to strings.fontLarge
                            ).forEach { (scale, label) ->
                                FilterChip(
                                    selected = settings.fontScale == scale,
                                    onClick = { platformViewModel.setFontScale(scale) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            // Wallpapers
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.wallpaper, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        ChatWallpaper.entries.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { wp ->
                                    FilterChip(
                                        selected = settings.wallpaper == wp,
                                        onClick = { platformViewModel.setWallpaper(wp) },
                                        label = { Text(wp.label) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Backup & Restore
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (settings.lastBackupAt > 0L) {
                            Text(
                                text = "${strings.backupExported}: ${formatClockTime(settings.lastBackupAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    platformViewModel.exportBackup()
                                    Toast.makeText(context, strings.backupExported, Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Backup, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.backupNow, maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = {
                                    val ok = platformViewModel.restoreLatestBackup()
                                    Toast.makeText(context, if (ok) strings.done else strings.retry, Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Restore, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.retry, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsSettingsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val s = snapshot.settings

    SubSettingsShell(strings.notifications, navHostController) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = padding
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SettingSwitchTile(
                            title = strings.navChats,
                            checked = s.messageNotifications,
                            tag = "notif_messages",
                            onCheckedChange = { platformViewModel.updateSettings { c -> c.copy(messageNotifications = it) } }
                        )
                        HorizontalDivider()
                        SettingSwitchTile(
                            title = strings.filterGroups,
                            checked = s.groupNotifications,
                            tag = "notif_groups",
                            onCheckedChange = { platformViewModel.updateSettings { c -> c.copy(groupNotifications = it) } }
                        )
                        HorizontalDivider()
                        SettingSwitchTile(
                            title = strings.navCalls,
                            checked = s.callNotifications,
                            tag = "notif_calls",
                            onCheckedChange = { platformViewModel.updateSettings { c -> c.copy(callNotifications = it) } }
                        )
                        HorizontalDivider()
                        SettingSwitchTile(
                            title = strings.react,
                            checked = s.reactionNotifications,
                            tag = "notif_reactions",
                            onCheckedChange = { platformViewModel.updateSettings { c -> c.copy(reactionNotifications = it) } }
                        )
                        HorizontalDivider()
                        SettingSwitchTile(
                            title = strings.enabled,
                            checked = s.vibrationEnabled,
                            tag = "notif_vibration",
                            onCheckedChange = { platformViewModel.updateSettings { c -> c.copy(vibrationEnabled = it) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StorageSettingsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    var bytes by remember { mutableLongStateOf(platformViewModel.getStorageBytes()) }
    val kb = (bytes / 1024.0).coerceAtLeast(0.0)

    SubSettingsShell(strings.storageAndData, navHostController) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "${strings.storageAndData}: ${"%.1f".format(kb)} KB",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        SettingSwitchTile(
                            title = "HD Media Upload",
                            checked = snapshot.settings.hdMediaUpload,
                            tag = "storage_hd_media",
                            onCheckedChange = { platformViewModel.updateSettings { s -> s.copy(hdMediaUpload = it) } }
                        )
                        Button(
                            onClick = {
                                bytes = platformViewModel.clearCache()
                                Toast.makeText(context, strings.cacheCleared, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("storage_clear_cache_button")
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.clearCache)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HelpSettingsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var showReportDialog by remember { mutableStateOf(false) }

    SubSettingsShell(strings.helpAndSupport, navHostController) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.primary)
                            Text(strings.helpAndSupport, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = strings.securityNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = strings.webrtcNotice,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FilledTonalButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Flag, null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.report)
                        }
                    }
                }
            }
        }
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(strings.report) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(strings.report) },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = reason.isNotBlank(),
                    onClick = {
                        platformViewModel.submitReport("app", "feedback", reason)
                        showReportDialog = false
                        Toast.makeText(context, strings.done, Toast.LENGTH_SHORT).show()
                    }
                ) { Text(strings.send) }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
fun InviteSettingsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    SubSettingsShell(strings.inviteFriend, navHostController) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Join me on Digital Chat!")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, strings.inviteFriend))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Share, null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.share)
            }
        }
    }
}

@Composable
fun AccountCenterSettingsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    SubSettingsShell(strings.accountCenter, navHostController) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = padding,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(strings.accountCenter, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("${strings.navChats}: ${snapshot.chats.size}")
                        Text("${strings.filterGroups}: ${snapshot.groups.size}")
                        Text("${strings.communitiesTitle}: ${snapshot.communities.size}")
                        Text("${strings.channels}: ${snapshot.channels.size}")
                        Text("${strings.navCalls}: ${snapshot.calls.size}")
                    }
                }
            }
        }
    }
}
