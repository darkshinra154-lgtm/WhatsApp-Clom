package com.example.whatsapp.presentation.settings

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.localization.WorldLanguages
import com.example.whatsapp.models.AppThemePreset
import com.example.whatsapp.models.ThemeMode
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import com.example.whatsapp.ui.theme.LocalThemePreference

private data class SettingsItemData(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val tag: String,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val serverOnline by platformViewModel.serverOnline.collectAsStateWithLifecycle()
    val isDark = LocalThemePreference.current
    val isGuest = remember(context) {
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .getBoolean("isGuestMode", false)
    }
    val colorScheme = MaterialTheme.colorScheme
    var searchQuery by remember { mutableStateOf("") }

    val currentLang = WorldLanguages.byCode(snapshot.settings.languageCode)
    val transLang = WorldLanguages.byCode(snapshot.settings.translationTargetCode)

    val allItems = listOf(
        SettingsItemData(
            icon = Icons.Outlined.Language,
            title = strings.language,
            subtitle = "${currentLang.nativeName} / ${transLang.nativeName}",
            tag = "settings_item_language",
            onClick = { navHostController.navigate(Routes.LanguagePickerScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.Cloud,
            title = if (strings.isRtl) "اتصال خادم Node.js" else "Node.js Server Connection",
            subtitle = buildString {
                append(if (serverOnline) (if (strings.isRtl) "متصل الآن" else "Connected") else (if (strings.isRtl) "غير متصل" else "Offline"))
                if (snapshot.settings.serverUrl.isNotBlank()) {
                    append(" • ")
                    append(snapshot.settings.serverUrl)
                }
            },
            tag = "settings_item_server",
            onClick = { navHostController.navigate(Routes.ServerConnectionScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.Key,
            title = strings.account,
            subtitle = strings.twoStepPin,
            tag = "settings_item_account",
            onClick = { navHostController.navigate(Routes.AccountSettingsScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.Lock,
            title = strings.privacy,
            subtitle = "${strings.blockedContacts}, ${strings.readReceipts}",
            tag = "settings_item_privacy",
            onClick = { navHostController.navigate(Routes.PrivacySettingsScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.ChatBubbleOutline,
            title = strings.chatsSettings,
            subtitle = "${strings.theme}, ${strings.wallpaper}, ${strings.fontSize}",
            tag = "settings_item_chats",
            onClick = { navHostController.navigate(Routes.ChatsSettingsScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.Notifications,
            title = strings.notifications,
            subtitle = if (snapshot.settings.messageNotifications) strings.enabled else strings.disabled,
            tag = "settings_item_notifications",
            onClick = { navHostController.navigate(Routes.NotificationsSettingsScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.DataUsage,
            title = strings.storageAndData,
            subtitle = strings.clearCache,
            tag = "settings_item_storage",
            onClick = { navHostController.navigate(Routes.StorageSettingsScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.Storefront,
            title = strings.businessTools,
            subtitle = "${strings.catalog}, ${strings.cart}, ${strings.quickReplies}",
            tag = "settings_item_business",
            onClick = { navHostController.navigate(Routes.BusinessToolsScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.SmartToy,
            title = if (strings.isRtl) "منصة البوتات (BotFather)" else "Bot Platform (BotFather)",
            subtitle = if (strings.isRtl) "إنشاء البوتات، التوكنات، SDK وWebhooks" else "Create bots, tokens, SDK & webhooks",
            tag = "settings_item_bots",
            onClick = { navHostController.navigate(Routes.BotManagerScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.Devices,
            title = strings.linkedDevices,
            subtitle = "${snapshot.linkedDevices.count { it.isActive }} ${strings.activeSession}",
            tag = "settings_item_linked_devices",
            onClick = { navHostController.navigate(Routes.LinkedDevicesScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.PhotoLibrary,
            title = strings.mediaVault,
            subtitle = "${strings.photoVideo}, ${strings.document}, ${strings.links}",
            tag = "settings_item_media_vault",
            onClick = { navHostController.navigate(Routes.MediaVaultScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.AdminPanelSettings,
            title = strings.adminDashboard,
            subtitle = "${strings.analytics}, ${strings.reportsQueue}, ${strings.auditLog}",
            tag = "settings_item_admin",
            onClick = { navHostController.navigate(Routes.AdminDashboardScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.AutoMirrored.Outlined.HelpOutline,
            title = strings.helpAndSupport,
            subtitle = strings.report,
            tag = "settings_item_help",
            onClick = { navHostController.navigate(Routes.HelpSettingsScreen.route) }
        ),
        SettingsItemData(
            icon = Icons.Outlined.Share,
            title = strings.inviteFriend,
            subtitle = strings.share,
            tag = "settings_item_invite",
            onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Join me on Digital Chat!")
                }
                context.startActivity(Intent.createChooser(shareIntent, strings.inviteFriend))
            }
        ),
        SettingsItemData(
            icon = Icons.Outlined.ManageAccounts,
            title = strings.accountCenter,
            subtitle = strings.profile,
            tag = "settings_item_account_center",
            onClick = { navHostController.navigate(Routes.AccountCenterSettingsScreen.route) }
        )
    )

    val visibleItems = remember(allItems, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) allItems
        else allItems.filter {
            it.title.contains(q, ignoreCase = true) || it.subtitle.contains(q, ignoreCase = true)
        }
    }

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
                        modifier = Modifier.testTag("settings_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(
                        text = strings.settings,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            val nextMode = if (isDark) ThemeMode.LIGHT else ThemeMode.DARK
                            platformViewModel.updateSettings { it.copy(themeMode = nextMode) }
                        },
                        modifier = Modifier.testTag("settings_quick_dark_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = strings.theme,
                            tint = colorScheme.primary
                        )
                    }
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = strings.search) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Outlined.Close, contentDescription = strings.cancel)
                                }
                            }
                        },
                        placeholder = { Text(if (strings.isRtl) "ابحث في الإعدادات..." else "Search settings...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_input")
                    )
                }

                if (searchQuery.isBlank()) {
                    // Profile card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    navHostController.navigate("${Routes.UserProfileSetScreen.route}/edit")
                                }
                                .testTag("settings_profile_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.PersonOutline,
                                        contentDescription = strings.profile,
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isGuest) strings.guestMode else strings.profile,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${currentLang.nativeName} • ${strings.translationLanguage}: ${transLang.nativeName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Quick Theme Switcher Card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Palette,
                                        contentDescription = strings.theme,
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (strings.isRtl) "تبديل الثيم السريع" else "Quick Theme",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onSurface
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val presets = listOf(
                                        Triple(AppThemePreset.EMERALD, if (strings.isRtl) "زمردي" else "Emerald", Color(0xFF008169)),
                                        Triple(AppThemePreset.CLASSIC, if (strings.isRtl) "كلاسيكي" else "Classic", Color(0xFF075E54)),
                                        Triple(AppThemePreset.OCEAN, if (strings.isRtl) "محيطي" else "Ocean", Color(0xFF0284C7)),
                                        Triple(AppThemePreset.ROYAL, if (strings.isRtl) "ملكي" else "Royal", Color(0xFF7C3AED))
                                    )
                                    presets.forEach { (preset, label, swatch) ->
                                        val selected = snapshot.settings.themePreset == preset
                                        Surface(
                                            onClick = { platformViewModel.setThemePreset(preset) },
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) swatch.copy(alpha = 0.16f) else colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .then(
                                                    if (selected) Modifier.border(1.5.dp, swatch, RoundedCornerShape(50))
                                                    else Modifier
                                                )
                                                .testTag("settings_theme_${preset.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clip(CircleShape)
                                                        .background(swatch)
                                                )
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = if (selected) swatch else colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                items(visibleItems, key = { it.tag }) { item ->
                    SettingsRow(
                        icon = item.icon,
                        title = item.title,
                        subtitle = item.subtitle,
                        tag = item.tag,
                        onClick = item.onClick
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tag: String,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        color = colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}
