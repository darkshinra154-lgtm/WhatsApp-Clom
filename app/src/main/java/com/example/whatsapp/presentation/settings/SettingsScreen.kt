package com.example.whatsapp.presentation.settings

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.localization.WorldLanguages
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val isGuest = remember(context) {
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
            .getBoolean("isGuestMode", false)
    }
    val colorScheme = MaterialTheme.colorScheme

    val currentLang = WorldLanguages.byCode(snapshot.settings.languageCode)
    val transLang = WorldLanguages.byCode(snapshot.settings.translationTargetCode)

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
                        }
                    }
                }

                item {
                    SettingsRow(
                        icon = Icons.Outlined.Language,
                        title = strings.language,
                        subtitle = "${currentLang.nativeName} / ${transLang.nativeName}",
                        tag = "settings_item_language",
                        onClick = { navHostController.navigate(Routes.LanguagePickerScreen.route) }
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.Cloud,
                        title = if (strings.isRtl) "اتصال خادم Node.js" else "Node.js Server Connection",
                        subtitle = snapshot.settings.serverUrl.ifBlank {
                            if (strings.isRtl) "اختياري • ربط الخادم الخارجي" else "Optional • Connect /backend server"
                        },
                        tag = "settings_item_server",
                        onClick = { navHostController.navigate(Routes.ServerConnectionScreen.route) }
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.Key,
                        title = strings.account,
                        subtitle = strings.twoStepPin,
                        tag = "settings_item_account",
                        onClick = { navHostController.navigate(Routes.AccountSettingsScreen.route) }
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.Lock,
                        title = strings.privacy,
                        subtitle = "${strings.blockedContacts}, ${strings.readReceipts}",
                        tag = "settings_item_privacy",
                        onClick = { navHostController.navigate(Routes.PrivacySettingsScreen.route) }
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        title = strings.chatsSettings,
                        subtitle = "${strings.theme}, ${strings.wallpaper}, ${strings.fontSize}",
                        tag = "settings_item_chats",
                        onClick = { navHostController.navigate(Routes.ChatsSettingsScreen.route) }
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.Notifications,
                        title = strings.notifications,
                        subtitle = if (snapshot.settings.messageNotifications) strings.enabled else strings.disabled,
                        tag = "settings_item_notifications",
                        onClick = { navHostController.navigate(Routes.NotificationsSettingsScreen.route) }
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.DataUsage,
                        title = strings.storageAndData,
                        subtitle = strings.clearCache,
                        tag = "settings_item_storage",
                        onClick = { navHostController.navigate(Routes.StorageSettingsScreen.route) }
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.ChatBubbleOutline,
                        title = strings.businessTools,
                        subtitle = "${strings.catalog}, ${strings.cart}, ${strings.quickReplies}",
                        tag = "settings_item_business",
                        onClick = { navHostController.navigate(Routes.BusinessToolsScreen.route) }
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.ManageAccounts,
                        title = strings.linkedDevices,
                        subtitle = "${snapshot.linkedDevices.count { it.isActive }} ${strings.activeSession}",
                        tag = "settings_item_linked_devices",
                        onClick = { navHostController.navigate(Routes.LinkedDevicesScreen.route) }
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.DataUsage,
                        title = strings.mediaVault,
                        subtitle = "${strings.photoVideo}, ${strings.document}, ${strings.links}",
                        tag = "settings_item_media_vault",
                        onClick = { navHostController.navigate(Routes.MediaVaultScreen.route) }
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.ManageAccounts,
                        title = strings.adminDashboard,
                        subtitle = "${strings.analytics}, ${strings.reportsQueue}, ${strings.auditLog}",
                        tag = "settings_item_admin",
                        onClick = { navHostController.navigate(Routes.AdminDashboardScreen.route) }
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        title = strings.helpAndSupport,
                        subtitle = strings.report,
                        tag = "settings_item_help",
                        onClick = { navHostController.navigate(Routes.HelpSettingsScreen.route) }
                    )
                }
                item {
                    SettingsRow(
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
                    )
                }
                item {
                    SettingsRow(
                        icon = Icons.Outlined.ManageAccounts,
                        title = strings.accountCenter,
                        subtitle = strings.profile,
                        tag = "settings_item_account_center",
                        onClick = { navHostController.navigate(Routes.AccountCenterSettingsScreen.route) }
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
        }
    }
}
