package com.example.whatsapp.presentation.homescreen

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.example.whatsapp.R
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.models.ChatMeta
import com.example.whatsapp.presentation.bottomnavigation.BottomNavigationBar
import com.example.whatsapp.presentation.components.AnimatedEmptyStateCard
import com.example.whatsapp.presentation.chatscreen.components.formatClockTime
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.BaseViewModel
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import com.example.whatsapp.security.BiometricAuthHelper
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.delay

private enum class ChatFilter {
    ALL, UNREAD, FAVORITES, GROUPS, ARCHIVED, LOCKED
}

private fun avatarForChat(name: String, isGroup: Boolean): Int {
    if (isGroup) return R.drawable.baseline_groups_24
    return when {
        name.contains("Ahmad", ignoreCase = true) -> R.drawable.bilal
        name.contains("Harib", ignoreCase = true) -> R.drawable.harib
        name.contains("Taimoor", ignoreCase = true) -> R.drawable.taimoor
        name.contains("Salam", ignoreCase = true) -> R.drawable.abdussalam
        else -> R.drawable.profile_placeholder
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    navHostController: NavHostController,
    homeBaseViewModel: BaseViewModel,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val snapshot by platformViewModel.snapshot.collectAsState()
    val typingUsers by platformViewModel.typingUsers.collectAsState()
    val serverOnline by platformViewModel.serverOnline.collectAsState()

    var searchText by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ChatFilter.ALL) }
    var lockedFolderUnlocked by remember { mutableStateOf(false) }
    var pendingLockedFolderUnlock by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showNewChatDialog by remember { mutableStateOf(false) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var actionChat by remember { mutableStateOf<ChatMeta?>(null) }
    var lockedTargetChat by remember { mutableStateOf<ChatMeta?>(null) }
    var pinEntry by remember { mutableStateOf("") }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        while (true) {
            platformViewModel.dispatchDueScheduledMessages()
            delay(15_000L)
        }
    }

    val blockedIds = remember(snapshot.blocked) { snapshot.blocked.map { it.id }.toSet() }

    val filteredChats = remember(snapshot.chats, searchText, activeFilter, blockedIds) {
        snapshot.chats.values
            .filter { !blockedIds.contains(it.chatId) }
            .filter { chat ->
                when (activeFilter) {
                    ChatFilter.ALL -> !chat.isArchived && !chat.isLocked
                    ChatFilter.UNREAD -> !chat.isArchived && !chat.isLocked && chat.unreadCount > 0
                    ChatFilter.FAVORITES -> !chat.isArchived && !chat.isLocked && chat.isFavorite
                    ChatFilter.GROUPS -> !chat.isArchived && !chat.isLocked && chat.isGroup
                    ChatFilter.ARCHIVED -> chat.isArchived
                    ChatFilter.LOCKED -> chat.isLocked
                }
            }
            .filter { chat ->
                searchText.isBlank() ||
                    chat.name.contains(searchText, ignoreCase = true) ||
                    chat.lastMessage.contains(searchText, ignoreCase = true)
            }
            .sortedWith(compareByDescending<ChatMeta> { it.isPinned }.thenByDescending { it.lastTime })
    }

    val globalMessageMatches = remember(snapshot.messages, snapshot.chats, searchText, blockedIds) {
        val q = searchText.trim()
        if (q.isBlank()) emptyList()
        else snapshot.messages.flatMap { (chatId, list) ->
            if (blockedIds.contains(chatId)) emptyList()
            else list.filter { !it.isDeletedForEveryone && it.message.contains(q, ignoreCase = true) }
                .map { chatId to it }
        }.sortedByDescending { it.second.timestamp }.take(20)
    }

    val globalContactMatches = remember(snapshot.contacts, searchText) {
        val q = searchText.trim()
        if (q.isBlank()) emptyList()
        else snapshot.contacts.filter { c ->
            c.name.contains(q, ignoreCase = true) ||
                c.username.contains(q, ignoreCase = true) ||
                c.phone.contains(q, ignoreCase = true)
        }.take(10)
    }

    val globalChannelMatches = remember(snapshot.channels, searchText) {
        val q = searchText.trim()
        if (q.isBlank()) emptyList()
        else snapshot.channels.filter { ch ->
            ch.name.contains(q, ignoreCase = true) ||
                ch.description.contains(q, ignoreCase = true) ||
                ch.category.contains(q, ignoreCase = true)
        }.take(10)
    }

    val hasAnyGlobalSearchResult = filteredChats.isNotEmpty() ||
        globalMessageMatches.isNotEmpty() ||
        globalContactMatches.isNotEmpty() ||
        globalChannelMatches.isNotEmpty()

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colorScheme.surface)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            onClick = { navHostController.navigate(Routes.ServerConnectionScreen.route) },
                            shape = RoundedCornerShape(50),
                            color = if (serverOnline) colorScheme.primary.copy(alpha = 0.14f) else colorScheme.surfaceVariant,
                            modifier = Modifier.testTag("home_server_status_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (serverOnline) colorScheme.primary else colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                                )
                                Text(
                                    text = if (serverOnline) {
                                        if (strings.isRtl) "متصل" else "Live"
                                    } else {
                                        if (strings.isRtl) "محلي" else "Local"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (serverOnline) colorScheme.primary else colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { navHostController.navigate(Routes.LanguagePickerScreen.route) },
                        modifier = Modifier.testTag("home_language_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = strings.language,
                            tint = colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { navHostController.navigate(Routes.BotManagerScreen.route) },
                        modifier = Modifier.testTag("home_bots_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SmartToy,
                            contentDescription = if (strings.isRtl) "البوتات" else "Bots",
                            tint = colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = { navHostController.navigate(Routes.AiChatScreen.route) },
                        modifier = Modifier.testTag("home_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = strings.askAi,
                            tint = colorScheme.primary
                        )
                    }
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = strings.moreOptions,
                                tint = colorScheme.onSurface
                            )
                        }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(strings.newGroup) },
                                leadingIcon = { Icon(Icons.Outlined.GroupAdd, null) },
                                onClick = {
                                    showMenu = false
                                    showNewGroupDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.starredMessages) },
                                leadingIcon = { Icon(Icons.Outlined.Star, null) },
                                onClick = {
                                    showMenu = false
                                    navHostController.navigate(Routes.StarredMessagesScreen.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.contacts) },
                                onClick = {
                                    showMenu = false
                                    navHostController.navigate(Routes.ContactsScreen.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.broadcasts) },
                                onClick = {
                                    showMenu = false
                                    navHostController.navigate(Routes.BroadcastsScreen.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.businessTools) },
                                onClick = {
                                    showMenu = false
                                    navHostController.navigate(Routes.BusinessToolsScreen.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.eventsHub) },
                                onClick = {
                                    showMenu = false
                                    navHostController.navigate(Routes.EventsHubScreen.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.linkedDevices) },
                                onClick = {
                                    showMenu = false
                                    navHostController.navigate(Routes.LinkedDevicesScreen.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.mediaVault) },
                                onClick = {
                                    showMenu = false
                                    navHostController.navigate(Routes.MediaVaultScreen.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.adminDashboard) },
                                onClick = {
                                    showMenu = false
                                    navHostController.navigate(Routes.AdminDashboardScreen.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.language) },
                                leadingIcon = { Icon(Icons.Outlined.Language, null) },
                                onClick = {
                                    showMenu = false
                                    navHostController.navigate(Routes.LanguagePickerScreen.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.profile) },
                                onClick = {
                                    showMenu = false
                                    navHostController.navigate("${Routes.UserProfileSetScreen.route}/edit")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.settings) },
                                onClick = {
                                    showMenu = false
                                    navHostController.navigate(Routes.SettingScreen.route)
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(strings.logout, color = colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    FirebaseAuth.getInstance().signOut()
                                    val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
                                    prefs.edit()
                                        .putBoolean("isSignedIn", false)
                                        .putBoolean("isGuestMode", false)
                                        .apply()
                                    navHostController.navigate(Routes.WelcomeScreen.route) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                }
                            )
                        }
                    }
                }

                // Global Search Bar
                TextField(
                    value = searchText,
                    onValueChange = { searchText = it },
                    placeholder = {
                        Text(
                            if (strings.isRtl) "بحث في الدردشات والرسائل وجهات الاتصال..." else "Search chats, messages, contacts...",
                            color = colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = strings.search,
                            tint = colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (searchText.isNotBlank()) {
                            IconButton(
                                onClick = { searchText = "" },
                                modifier = Modifier.testTag("home_search_clear_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.cancel,
                                    tint = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = colorScheme.surfaceVariant,
                        unfocusedContainerColor = colorScheme.surfaceVariant,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("home_search_input")
                )

                // Filter Chips Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val visibleChats = snapshot.chats.values.filter { !blockedIds.contains(it.chatId) }
                    val unreadCount = visibleChats.count { !it.isArchived && !it.isLocked && it.unreadCount > 0 }
                    val favCount = visibleChats.count { !it.isArchived && !it.isLocked && it.isFavorite }
                    val groupCount = visibleChats.count { !it.isArchived && !it.isLocked && it.isGroup }
                    val archivedCount = visibleChats.count { it.isArchived }
                    val lockedCount = visibleChats.count { it.isLocked }
                    val chips = listOf(
                        ChatFilter.ALL to strings.filterAll,
                        ChatFilter.UNREAD to (if (unreadCount > 0) "${strings.filterUnread} ($unreadCount)" else strings.filterUnread),
                        ChatFilter.FAVORITES to (if (favCount > 0) "${strings.filterFavorites} ($favCount)" else strings.filterFavorites),
                        ChatFilter.GROUPS to (if (groupCount > 0) "${strings.filterGroups} ($groupCount)" else strings.filterGroups),
                        ChatFilter.ARCHIVED to (if (archivedCount > 0) "${strings.filterArchived} ($archivedCount)" else strings.filterArchived),
                        ChatFilter.LOCKED to (if (lockedCount > 0) "${strings.filterLocked} ($lockedCount)" else strings.filterLocked)
                    )
                    chips.forEach { (filter, label) ->
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = {
                                if (filter == ChatFilter.LOCKED && !lockedFolderUnlocked) {
                                    if (snapshot.settings.biometricLockEnabled) {
                                        BiometricAuthHelper.authenticate(
                                            context = context,
                                            title = strings.filterLocked,
                                            subtitle = strings.enterPinPrompt,
                                            cancelLabel = strings.cancel,
                                            onSuccess = {
                                                lockedFolderUnlocked = true
                                                activeFilter = ChatFilter.LOCKED
                                            },
                                            onUnavailable = {
                                                pendingLockedFolderUnlock = true
                                            },
                                            onError = {
                                                pendingLockedFolderUnlock = true
                                            }
                                        )
                                    } else {
                                        pendingLockedFolderUnlock = true
                                    }
                                } else {
                                    activeFilter = filter
                                }
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorScheme.primary.copy(alpha = 0.16f),
                                selectedLabelColor = colorScheme.primary
                            )
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp)
            }
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FloatingActionButton(
                    onClick = { navHostController.navigate(Routes.AiChatScreen.route) },
                    containerColor = colorScheme.surfaceVariant,
                    contentColor = colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = strings.askAi)
                }
                FloatingActionButton(
                    onClick = { showNewChatDialog = true },
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    modifier = Modifier.testTag("new_chat_fab")
                ) {
                    Icon(Icons.Outlined.Chat, contentDescription = strings.newChat)
                }
            }
        },
        bottomBar = {
            BottomNavigationBar(
                navHostController = navHostController,
                selectedItem = 0,
                onClick = { index ->
                    when (index) {
                        0 -> Unit
                        1 -> navHostController.navigate(Routes.UpdateScreen.route)
                        2 -> navHostController.navigate(Routes.CommunitiesScreen.route)
                        3 -> navHostController.navigate(Routes.CallScreen.route)
                    }
                }
            )
        }
    ) { paddingValues ->
        if (searchText.isBlank() && filteredChats.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                AnimatedEmptyStateCard(
                    title = if (strings.isRtl) "ابدأ أول محادثة حقيقية" else "Start your first real chat",
                    subtitle = if (strings.isRtl) {
                        "لا توجد بيانات تجريبية. أضف محادثة أو مجموعة جديدة أو اربط خادم Node.js للمزامنة الفورية."
                    } else {
                        "No demo data here. Start a conversation, create a group, or connect your Node.js server to sync live."
                    },
                    artworkRes = R.drawable.img_digital_chat_empty,
                    actionLabel = strings.newChat,
                    actionTag = "empty_new_chat_button",
                    onAction = { showNewChatDialog = true }
                )
            }
        } else if (searchText.isNotBlank() && !hasAnyGlobalSearchResult) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                AnimatedEmptyStateCard(
                    title = if (strings.isRtl) "لا توجد نتائج بحث" else "No results found",
                    subtitle = if (strings.isRtl) {
                        "لم نعثر على دردشات أو رسائل أو جهات اتصال أو قنوات مطابقة."
                    } else {
                        "No matching chats, messages, contacts, or channels were found."
                    },
                    icon = Icons.Outlined.Search
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (searchText.isNotBlank() && filteredChats.isNotEmpty()) {
                    item(key = "hdr_chats") {
                        Text(
                            text = "${strings.navChats} (${filteredChats.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }
                items(filteredChats, key = { it.chatId }) { chat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (chat.isLocked) {
                                        lockedTargetChat = chat
                                    } else {
                                        navHostController.navigate(Routes.ChatScreen.createRoute(chat.chatId))
                                    }
                                },
                                onLongClick = { actionChat = chat }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(54.dp)) {
                            Image(
                                painter = painterResource(avatarForChat(chat.name, chat.isGroup)),
                                contentDescription = chat.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(colorScheme.primary.copy(alpha = 0.14f))
                            )
                            if (chat.isOnline) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(colorScheme.surface)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.primary)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = chat.name.ifBlank { chat.chatId },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (chat.isFavorite) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Outlined.Favorite,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = formatClockTime(chat.lastTime),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (chat.unreadCount > 0) colorScheme.primary else colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val typingName = typingUsers[chat.chatId]
                                val previewText = when {
                                    !typingName.isNullOrBlank() -> if (strings.isRtl) "يكتب الآن..." else "typing..."
                                    chat.draftText.isNotBlank() -> {
                                        val prefix = if (strings.isRtl) "مسودة: " else "Draft: "
                                        prefix + chat.draftText
                                    }
                                    else -> chat.lastMessage.ifBlank { strings.noMessagesYet }
                                }
                                val previewColor = when {
                                    !typingName.isNullOrBlank() -> colorScheme.primary
                                    chat.draftText.isNotBlank() -> colorScheme.primary
                                    else -> colorScheme.onSurfaceVariant
                                }
                                Text(
                                    text = previewText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = previewColor,
                                    fontWeight = if (!typingName.isNullOrBlank() || chat.draftText.isNotBlank()) FontWeight.Medium else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (chat.isMuted) {
                                        Icon(
                                            imageVector = Icons.Outlined.NotificationsOff,
                                            contentDescription = strings.muteChat,
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (chat.isPinned) {
                                        Icon(
                                            imageVector = Icons.Outlined.PushPin,
                                            contentDescription = strings.pinChat,
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (chat.isLocked) {
                                        Icon(
                                            imageVector = Icons.Outlined.Lock,
                                            contentDescription = strings.lockChat,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (chat.isArchived) {
                                        Icon(
                                            imageVector = Icons.Outlined.Archive,
                                            contentDescription = strings.archiveChat,
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (chat.unreadCount > 0) {
                                        Surface(
                                            shape = CircleShape,
                                            color = colorScheme.primary
                                        ) {
                                            Text(
                                                text = "${chat.unreadCount}",
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(
                        thickness = 0.4.dp,
                        color = colorScheme.onSurface.copy(alpha = 0.06f),
                        modifier = Modifier.padding(start = 84.dp)
                    )
                }

                if (searchText.isNotBlank() && globalMessageMatches.isNotEmpty()) {
                    item(key = "hdr_messages") {
                        Text(
                            text = if (strings.isRtl) "الرسائل (${globalMessageMatches.size})" else "Messages (${globalMessageMatches.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    items(globalMessageMatches, key = { "msg_${it.first}_${it.second.id}" }) { (chatId, msg) ->
                        val chatTitle = snapshot.chats[chatId]?.name?.ifBlank { chatId } ?: chatId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { navHostController.navigate(Routes.ChatScreen.createRoute(chatId)) }
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.primaryContainer.copy(alpha = 0.6f),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Chat, contentDescription = null, tint = colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(chatTitle, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatClockTime(msg.timestamp), style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                                }
                                Text(msg.message, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        HorizontalDivider(thickness = 0.4.dp, color = colorScheme.onSurface.copy(alpha = 0.06f), modifier = Modifier.padding(start = 68.dp))
                    }
                }

                if (searchText.isNotBlank() && globalContactMatches.isNotEmpty()) {
                    item(key = "hdr_contacts") {
                        Text(
                            text = "${strings.contacts} (${globalContactMatches.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    items(globalContactMatches, key = { "cnt_${it.id}" }) { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = {
                                        platformViewModel.ensureChatExists(contact.id, contact.name)
                                        navHostController.navigate(Routes.ChatScreen.createRoute(contact.id))
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.secondaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Person, contentDescription = null, tint = colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.name, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val subtitle = listOfNotNull(contact.username.takeIf { it.isNotBlank() }, contact.phone.takeIf { it.isNotBlank() }).joinToString(" • ")
                                if (subtitle.isNotBlank()) {
                                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.4.dp, color = colorScheme.onSurface.copy(alpha = 0.06f), modifier = Modifier.padding(start = 68.dp))
                    }
                }

                if (searchText.isNotBlank() && globalChannelMatches.isNotEmpty()) {
                    item(key = "hdr_channels") {
                        Text(
                            text = "${strings.channels} (${globalChannelMatches.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                    items(globalChannelMatches, key = { "chn_${it.id}" }) { channel ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { navHostController.navigate(Routes.UpdateScreen.route) }
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colorScheme.tertiaryContainer,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Campaign, contentDescription = null, tint = colorScheme.onTertiaryContainer, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(channel.name, fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    channel.description.ifBlank { channel.category },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.4.dp, color = colorScheme.onSurface.copy(alpha = 0.06f), modifier = Modifier.padding(start = 68.dp))
                    }
                }
            }
        }
    }

    // Long-press chat actions sheet
    actionChat?.let { chat ->
        ModalBottomSheet(
            onDismissRequest = { actionChat = null },
            containerColor = colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = chat.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                HorizontalDivider()
                listOf(
                    (if (chat.isPinned) strings.unpinChat else strings.pinChat) to { platformViewModel.toggleChatPin(chat.chatId) },
                    (if (chat.isArchived) strings.unarchiveChat else strings.archiveChat) to { platformViewModel.toggleChatArchive(chat.chatId) },
                    (if (chat.isMuted) strings.unmuteChat else strings.muteChat) to { platformViewModel.toggleChatMute(chat.chatId) },
                    (if (chat.isFavorite) strings.unfavoriteChat else strings.favoriteChat) to { platformViewModel.toggleChatFavorite(chat.chatId) },
                    (if (chat.unreadCount > 0) strings.markRead else strings.markUnread) to { platformViewModel.toggleChatUnread(chat.chatId) },
                    (if (chat.isLocked) strings.unlockChat else strings.lockChat) to { platformViewModel.toggleChatLock(chat.chatId) },
                    strings.clearChat to { platformViewModel.clearChatMessages(chat.chatId) }
                ).forEach { (label, action) ->
                    TextButton(
                        onClick = {
                            action()
                            actionChat = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(label, modifier = Modifier.fillMaxWidth(), color = colorScheme.onSurface)
                    }
                }
                TextButton(
                    onClick = {
                        platformViewModel.deleteChat(chat.chatId)
                        actionChat = null
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.deleteChat, modifier = Modifier.fillMaxWidth(), color = colorScheme.error)
                }
            }
        }
    }

    // Unlock locked folder or locked chat dialog (constant-time PIN fallback)
    if (lockedTargetChat != null || pendingLockedFolderUnlock) {
        val targetChat = lockedTargetChat
        AlertDialog(
            onDismissRequest = {
                lockedTargetChat = null
                pendingLockedFolderUnlock = false
                pinEntry = ""
            },
            title = { Text(if (targetChat != null) strings.lockChat else strings.filterLocked) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pinEntry,
                        onValueChange = { pinEntry = it },
                        label = { Text(strings.enterPinPrompt) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("locked_pin_input")
                    )
                    if (snapshot.settings.biometricLockEnabled && BiometricAuthHelper.canUseBiometrics(context)) {
                        TextButton(
                            onClick = {
                                BiometricAuthHelper.authenticate(
                                    context = context,
                                    title = strings.lockChat,
                                    subtitle = strings.enterPinPrompt,
                                    cancelLabel = strings.cancel,
                                    onSuccess = {
                                        pinEntry = ""
                                        if (targetChat != null) {
                                            lockedTargetChat = null
                                            navHostController.navigate(Routes.ChatScreen.createRoute(targetChat.chatId))
                                        } else {
                                            pendingLockedFolderUnlock = false
                                            lockedFolderUnlocked = true
                                            activeFilter = ChatFilter.LOCKED
                                        }
                                    },
                                    onUnavailable = {},
                                    onError = {}
                                )
                            }
                        ) {
                            Text(if (strings.isRtl) "استخدام البصمة" else "Use Biometrics")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (BiometricAuthHelper.verifyPinConstantTime(pinEntry, snapshot.settings.appLockPin)) {
                            pinEntry = ""
                            if (targetChat != null) {
                                lockedTargetChat = null
                                navHostController.navigate(Routes.ChatScreen.createRoute(targetChat.chatId))
                            } else {
                                pendingLockedFolderUnlock = false
                                lockedFolderUnlocked = true
                                activeFilter = ChatFilter.LOCKED
                            }
                        } else {
                            Toast.makeText(context, strings.wrongPin, Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary, contentColor = colorScheme.onPrimary),
                    modifier = Modifier.testTag("locked_pin_confirm_button")
                ) { Text(strings.confirm) }
            },
            dismissButton = {
                TextButton(onClick = {
                    lockedTargetChat = null
                    pendingLockedFolderUnlock = false
                    pinEntry = ""
                }) { Text(strings.cancel) }
            }
        )
    }

    // New Chat Dialog
    if (showNewChatDialog) {
        var name by remember { mutableStateOf("") }
        var contactId by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewChatDialog = false },
            title = { Text(strings.newChat) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = contactId, onValueChange = { contactId = it }, label = { Text("Username / Phone / Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    TextButton(onClick = {
                        showNewChatDialog = false
                        showNewGroupDialog = true
                    }) {
                        Text("+ ${strings.newGroup}")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = contactId.trim().ifEmpty { name.trim().replace(" ", "_") }
                        if (id.isNotEmpty()) {
                            platformViewModel.ensureChatExists(id, name.trim().ifEmpty { id })
                            showNewChatDialog = false
                            navHostController.navigate(Routes.ChatScreen.createRoute(id))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary, contentColor = colorScheme.onPrimary)
                ) { Text(strings.create) }
            },
            dismissButton = {
                TextButton(onClick = { showNewChatDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // New Group Dialog
    if (showNewGroupDialog) {
        var groupName by remember { mutableStateOf("") }
        var groupDesc by remember { mutableStateOf("") }
        var membersInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNewGroupDialog = false },
            title = { Text(strings.newGroup) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = groupName, onValueChange = { groupName = it }, label = { Text(strings.groupName) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = groupDesc, onValueChange = { groupDesc = it }, label = { Text(strings.groupDescription) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = membersInput, onValueChange = { membersInput = it }, label = { Text("${strings.members} (comma separated)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (groupName.isNotBlank()) {
                            val members = membersInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                            val created = platformViewModel.createGroup(groupName, groupDesc, members)
                            showNewGroupDialog = false
                            navHostController.navigate(Routes.ChatScreen.createRoute(created.id))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary, contentColor = colorScheme.onPrimary)
                ) { Text(strings.create) }
            },
            dismissButton = {
                TextButton(onClick = { showNewGroupDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
