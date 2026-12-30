package com.example.whatsapp.presentation.chatscreen

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.LooksOne
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Videocam
import coil.compose.rememberAsyncImagePainter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.navigation.NavHostController
import com.example.whatsapp.R
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.models.Message
import com.example.whatsapp.models.MessageType
import com.example.whatsapp.presentation.chatscreen.components.ChatWallpaperBackground
import com.example.whatsapp.presentation.chatscreen.components.DateSeparatorPill
import com.example.whatsapp.presentation.chatscreen.components.MessageActionSheet
import com.example.whatsapp.presentation.chatscreen.components.RichMessageBubble
import com.example.whatsapp.presentation.chatscreen.components.VoicePlayerHelper
import com.example.whatsapp.presentation.chatscreen.components.VoiceRecorderHelper
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.BaseViewModel
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import com.example.whatsapp.ui.theme.WhatsAppDarkGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun getProfileImageDrawableForChat(contactName: String): Int {
    return when {
        contactName.contains("Ahmad", ignoreCase = true) -> R.drawable.bilal
        contactName.contains("Harib", ignoreCase = true) -> R.drawable.harib
        contactName.contains("Taimoor", ignoreCase = true) -> R.drawable.taimoor
        contactName.contains("Salam", ignoreCase = true) -> R.drawable.abdussalam
        else -> R.drawable.profile_placeholder
    }
}

private fun dateHeaderLabel(timestamp: Long, today: String, yesterday: String): String {
    val cal = Calendar.getInstance()
    val todayDay = cal.get(Calendar.DAY_OF_YEAR)
    val todayYear = cal.get(Calendar.YEAR)
    cal.timeInMillis = timestamp
    val msgDay = cal.get(Calendar.DAY_OF_YEAR)
    val msgYear = cal.get(Calendar.YEAR)
    return when {
        msgYear == todayYear && msgDay == todayDay -> today
        msgYear == todayYear && msgDay == todayDay - 1 -> yesterday
        else -> SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date(timestamp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    phoneNumber: String,
    navHostController: NavHostController,
    baseViewModel: BaseViewModel,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val snapshot by platformViewModel.snapshot.collectAsState()
    val typingUsers by platformViewModel.typingUsers.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    val chatId = phoneNumber.ifBlank { "general_chat" }
    val chatMeta = snapshot.chats[chatId]
    val group = snapshot.groups.find { it.id == chatId }
    val isGroup = group != null || (chatMeta?.isGroup == true)
    val contactName = group?.name ?: chatMeta?.name?.ifBlank { chatId } ?: chatId
    val allMessages = snapshot.messages[chatId].orEmpty()
    val canSend = platformViewModel.canCurrentUserSendInChat(chatId)

    var messageText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<Message?>(null) }
    var editingMessage by remember { mutableStateOf<Message?>(null) }
    var selectedMessage by remember { mutableStateOf<Message?>(null) }
    var infoMessage by remember { mutableStateOf<Message?>(null) }
    var forwardMessage by remember { mutableStateOf<Message?>(null) }
    var reportMessage by remember { mutableStateOf<Message?>(null) }
    var showEmojiPicker by remember { mutableStateOf(false) }
    var showFormatBar by remember { mutableStateOf(false) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showEventDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var summaryDialogText by remember { mutableStateOf<String?>(null) }
    var viewOnceMessage by remember { mutableStateOf<Message?>(null) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showProductDialog by remember { mutableStateOf(false) }
    var showLabelDialog by remember { mutableStateOf(false) }
    var showStickerMode by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var pendingVoicePath by remember { mutableStateOf<String?>(null) }
    var pendingVoiceDuration by remember { mutableIntStateOf(0) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    // Voice recording state
    val voiceRecorder = remember(context) { VoiceRecorderHelper(context) }
    val voicePlayer = remember { VoicePlayerHelper() }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }

    DisposableEffect(chatId) {
        onDispose {
            platformViewModel.sendLiveTypingSignal(chatId, false)
            voiceRecorder.cancelRecording()
            voicePlayer.stop()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingSeconds = 0
            while (isRecording) {
                delay(1000)
                recordingSeconds++
            }
        }
    }

    LaunchedEffect(chatId) {
        platformViewModel.ensureChatExists(chatId, contactName, isGroup)
        platformViewModel.markChatRead(chatId)
        val savedDraft = platformViewModel.getDraft(chatId)
        if (savedDraft.isNotBlank() && messageText.isBlank()) {
            messageText = savedDraft
        }
    }

    LaunchedEffect(messageText, chatId) {
        delay(250L)
        platformViewModel.saveDraft(chatId, messageText)
        if (messageText.isNotBlank()) {
            platformViewModel.sendLiveTypingSignal(chatId, true)
            delay(2800L)
            platformViewModel.sendLiveTypingSignal(chatId, false)
        } else {
            platformViewModel.sendLiveTypingSignal(chatId, false)
        }
    }

    val displayedMessages = remember(allMessages, searchQuery) {
        if (searchQuery.isBlank()) allMessages
        else allMessages.filter {
            it.message.contains(searchQuery, ignoreCase = true) ||
                it.translatedText?.contains(searchQuery, ignoreCase = true) == true
        }
    }
    val pinnedMessage = remember(allMessages) { allMessages.lastOrNull { it.isPinned && !it.isDeletedForEveryone } }

    val listState = rememberLazyListState()
    LaunchedEffect(displayedMessages.size) {
        if (displayedMessages.isNotEmpty()) {
            listState.animateScrollToItem(displayedMessages.size - 1)
        }
    }

    // Zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            platformViewModel.sendMessage(
                chatId = chatId,
                chatName = contactName,
                text = messageText.trim(),
                type = MessageType.IMAGE,
                replyTo = replyTarget,
                mediaUri = it.toString()
            )
            messageText = ""
            replyTarget = null
        }
    }

    val viewOncePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let {
            platformViewModel.sendRichMessage(
                chatId = chatId,
                chatName = contactName,
                type = MessageType.IMAGE,
                mediaUri = it.toString(),
                isViewOnce = true
            )
        }
    }

    // Document picker (no broad storage permission)
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val fileName = resolveDisplayName(context, it) ?: "Document"
            platformViewModel.sendMessage(
                chatId = chatId,
                chatName = contactName,
                text = fileName,
                type = MessageType.DOCUMENT,
                replyTo = replyTarget,
                mediaUri = it.toString(),
                documentName = fileName
            )
            replyTarget = null
        }
    }

    // Audio record runtime permission flow
    val recordAudioPermission = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val out = voiceRecorder.startRecording()
            if (out != null) isRecording = true
            else Toast.makeText(context, "Could not start microphone", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Microphone permission is required for voice notes", Toast.LENGTH_SHORT).show()
        }
    }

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
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { navHostController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = strings.back,
                            tint = colorScheme.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                if (isGroup && group != null) {
                                    navHostController.navigate(Routes.GroupInfoScreen.createRoute(group.id))
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(
                                if (isGroup) R.drawable.baseline_groups_24
                                else getProfileImageDrawableForChat(contactName)
                            ),
                            contentDescription = contactName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(colorScheme.primary.copy(alpha = 0.14f))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = contactName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val remoteTypingName = typingUsers[chatId]
                            Text(
                                text = when {
                                    !remoteTypingName.isNullOrBlank() ->
                                        if (strings.isRtl) "$remoteTypingName يكتب الآن..." else "$remoteTypingName is typing..."
                                    isGroup && group != null -> "${group.members.size} ${strings.members}"
                                    chatMeta?.isOnline == true -> strings.online
                                    else -> if (strings.isRtl) "اضغط لعرض التفاصيل" else "Tap for info"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!remoteTypingName.isNullOrBlank() || chatMeta?.isOnline == true)
                                    colorScheme.primary else colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            platformViewModel.logCall(contactName, isVideo = true)
                            navHostController.navigate(Routes.ActiveCallScreen.createRoute(contactName, true))
                        },
                        modifier = Modifier.testTag("chat_video_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Videocam,
                            contentDescription = strings.videoCall,
                            tint = colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = {
                            platformViewModel.logCall(contactName, isVideo = false)
                            navHostController.navigate(Routes.ActiveCallScreen.createRoute(contactName, false))
                        },
                        modifier = Modifier.testTag("chat_voice_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Call,
                            contentDescription = strings.voiceCall,
                            tint = colorScheme.onSurface
                        )
                    }

                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = strings.moreOptions,
                                tint = colorScheme.onSurface
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.search) },
                                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showSearchBar = !showSearchBar
                                }
                            )
                            if (isGroup && group != null) {
                                DropdownMenuItem(
                                    text = { Text(strings.groupInfo) },
                                    onClick = {
                                        showOverflowMenu = false
                                        navHostController.navigate(Routes.GroupInfoScreen.createRoute(group.id))
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(strings.summarizeChat) },
                                leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null) },
                                onClick = {
                                    showOverflowMenu = false
                                    platformViewModel.summarizeChat(chatId) { result ->
                                        summaryDialogText = result.getOrElse {
                                            strings.translateErrorNoKey
                                        }
                                    }
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${strings.autoTranslate}: " +
                                            if (chatMeta?.autoTranslate == true) strings.enabled else strings.disabled
                                    )
                                },
                                leadingIcon = { Icon(Icons.Outlined.Translate, null) },
                                onClick = {
                                    showOverflowMenu = false
                                    platformViewModel.toggleAutoTranslate(chatId)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.mediaVault) },
                                leadingIcon = { Icon(Icons.Outlined.PhotoLibrary, null) },
                                onClick = {
                                    showOverflowMenu = false
                                    navHostController.navigate(Routes.MediaVaultScreen.route)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.labels) },
                                leadingIcon = { Icon(Icons.Outlined.Label, null) },
                                onClick = {
                                    showOverflowMenu = false
                                    showLabelDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.exportChat) },
                                leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                onClick = {
                                    showOverflowMenu = false
                                    val transcript = allMessages
                                        .filter { !it.isDeletedForEveryone && it.message.isNotBlank() }
                                        .joinToString("\n") { m ->
                                            val sender = if (m.senderPhoneNumber == "me") "Me" else contactName
                                            "$sender: ${m.message}"
                                        }
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "$contactName\n\n$transcript")
                                    }
                                    context.startActivity(Intent.createChooser(intent, strings.exportChat))
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(strings.clearChat, color = colorScheme.error) },
                                onClick = {
                                    showOverflowMenu = false
                                    platformViewModel.clearChatMessages(chatId)
                                }
                            )
                        }
                    }
                }

                // In-chat Search Bar
                AnimatedVisibility(visible = showSearchBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(strings.searchInChat) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        IconButton(onClick = {
                            searchQuery = ""
                            showSearchBar = false
                        }) {
                            Icon(Icons.Outlined.Close, contentDescription = strings.close)
                        }
                    }
                }

                // Pinned Message Banner
                AnimatedVisibility(visible = pinnedMessage != null) {
                    pinnedMessage?.let { pin ->
                        Surface(
                            onClick = {
                                val idx = displayedMessages.indexOfFirst { it.id == pin.id }
                                if (idx >= 0) coroutineScope.launch { listState.animateScrollToItem(idx) }
                            },
                            color = colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PushPin,
                                    contentDescription = strings.pinnedMessage,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = pin.message.ifBlank { pin.pollQuestion ?: strings.pinnedMessage },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { platformViewModel.togglePinMessage(chatId, pin.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = strings.unpinMessage,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 0.5.dp)
            }
        }
    ) { paddingValues ->
        ChatWallpaperBackground(
            wallpaper = snapshot.settings.wallpaper,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Honest privacy banner
                Surface(
                    color = colorScheme.surface.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = strings.securityNotice,
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // Messages List
                if (displayedMessages.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = colorScheme.surface.copy(alpha = 0.88f)
                        ) {
                            Text(
                                text = strings.noMessagesYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp)
                    ) {
                        itemsIndexed(displayedMessages, key = { _, m -> m.id.ifBlank { "${m.timestamp}" } }) { idx, msg ->
                            val prev = displayedMessages.getOrNull(idx - 1)
                            val next = displayedMessages.getOrNull(idx + 1)
                            val isSentByMe = msg.senderPhoneNumber == "me" || msg.senderPhoneNumber == "demo_user"
                            val showTail = next == null || next.senderPhoneNumber != msg.senderPhoneNumber || next.type == MessageType.SYSTEM
                            val showSenderName = isGroup && (prev == null || prev.senderPhoneNumber != msg.senderPhoneNumber)
                            val showDateDivider = prev == null ||
                                dateHeaderLabel(prev.timestamp, strings.today, strings.yesterday) !=
                                dateHeaderLabel(msg.timestamp, strings.today, strings.yesterday)

                            if (showDateDivider) {
                                DateSeparatorPill(
                                    label = dateHeaderLabel(msg.timestamp, strings.today, strings.yesterday)
                                )
                            }

                            RichMessageBubble(
                                message = msg,
                                isSentByMe = isSentByMe,
                                showTail = showTail,
                                showSenderName = showSenderName,
                                voicePlayer = voicePlayer,
                                onLongPress = { selectedMessage = msg },
                                onSwipeReply = { replyTarget = msg },
                                onReplyQuoteClick = { refId ->
                                    val targetIdx = displayedMessages.indexOfFirst { it.id == refId }
                                    if (targetIdx >= 0) coroutineScope.launch { listState.animateScrollToItem(targetIdx) }
                                },
                                onReactionClick = { emoji ->
                                    platformViewModel.toggleReaction(chatId, msg.id, emoji)
                                },
                                onVotePoll = { option ->
                                    platformViewModel.votePoll(chatId, msg.id, option)
                                },
                                onRsvpEvent = { status ->
                                    platformViewModel.setEventRsvp(chatId, msg.id, status)
                                },
                                onHideTranslation = {
                                    platformViewModel.clearMessageTranslation(chatId, msg.id)
                                },
                                onOpenViewOnce = { opened ->
                                    viewOnceMessage = opened
                                }
                            )
                        }
                    }
                }

                // Quick Replies popup when typing "/"
                val matchingReplies = remember(messageText, snapshot.quickReplies) {
                    if (messageText.startsWith("/")) {
                        snapshot.quickReplies.filter {
                            it.shortcut.startsWith(messageText.trim().lowercase()) ||
                                messageText.trim() == "/"
                        }
                    } else emptyList()
                }
                AnimatedVisibility(visible = matchingReplies.isNotEmpty() && canSend) {
                    Surface(
                        color = colorScheme.surface,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                            matchingReplies.take(4).forEach { qr ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            messageText = qr.message.replace("{name}", contactName)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(qr.shortcut, color = colorScheme.primary, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = qr.message.replace("{name}", contactName),
                                        maxLines = 1,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Formatting toolbar (*bold*, _italic_, ~strike~, `code`)
                AnimatedVisibility(visible = showFormatBar && canSend) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colorScheme.surface)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("*" to "Bold", "_" to "Italic", "~" to "Strike", "`" to "Code").forEach { (sym, label) ->
                            Surface(
                                onClick = { messageText += "$sym$label$sym " },
                                shape = RoundedCornerShape(10.dp),
                                color = colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "$sym$label$sym",
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Reply or Edit preview strip
                AnimatedVisibility(visible = replyTarget != null || editingMessage != null) {
                    val activeReply = replyTarget
                    val activeEdit = editingMessage
                    Surface(
                        color = colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(34.dp)
                                    .background(colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (activeEdit != null) strings.edit else activeReply?.senderName.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary
                                )
                                Text(
                                    text = activeEdit?.message ?: activeReply?.message.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                replyTarget = null
                                editingMessage = null
                                messageText = ""
                            }) {
                                Icon(Icons.Outlined.Close, contentDescription = strings.cancel)
                            }
                        }
                    }
                }

                // Input Bar or Permission Restricted Notice
                if (!canSend) {
                    Surface(
                        color = colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.permissionDeniedMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else if (isRecording) {
                    // Active Voice Recording Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = colorScheme.errorContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.error)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${strings.recording}  ${String.format(Locale.US, "%d:%02d", recordingSeconds / 60, recordingSeconds % 60)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    voiceRecorder.cancelRecording()
                                    isRecording = false
                                }) {
                                    Text(strings.cancel)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = {
                                val recorded = voiceRecorder.stopRecording()
                                isRecording = false
                                recorded?.let { (file, duration) ->
                                    pendingVoicePath = file.absolutePath
                                    pendingVoiceDuration = duration
                                }
                            },
                            shape = CircleShape,
                            color = WhatsAppDarkGreen,
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("stop_voice_send_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Stop,
                                    contentDescription = strings.send,
                                    tint = Color.White
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = colorScheme.surface,
                            shadowElevation = 1.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            ) {
                                IconButton(onClick = { showEmojiPicker = !showEmojiPicker }) {
                                    Icon(
                                        imageVector = Icons.Outlined.EmojiEmotions,
                                        contentDescription = "Emoji",
                                        tint = colorScheme.onSurfaceVariant
                                    )
                                }
                                TextField(
                                    value = messageText,
                                    onValueChange = { messageText = it },
                                    placeholder = { Text(strings.messageHint, color = colorScheme.onSurfaceVariant) },
                                    maxLines = 4,
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        focusedTextColor = colorScheme.onSurface,
                                        unfocusedTextColor = colorScheme.onSurface
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("chat_message_input")
                                )
                                IconButton(onClick = { showFormatBar = !showFormatBar }) {
                                    Text(
                                        text = "Aa",
                                        fontWeight = FontWeight.Bold,
                                        color = if (showFormatBar) colorScheme.primary else colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { showScheduleDialog = true },
                                    modifier = Modifier.testTag("chat_schedule_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = if (strings.isRtl) "جدولة رسالة" else "Schedule message",
                                        tint = colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { showAttachmentSheet = true },
                                    modifier = Modifier.testTag("chat_attachment_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = strings.document,
                                        tint = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Surface(
                            onClick = {
                                if (messageText.isNotBlank()) {
                                    val editing = editingMessage
                                    if (editing != null) {
                                        platformViewModel.editMessage(chatId, editing.id, messageText)
                                        editingMessage = null
                                    } else {
                                        val remaining = platformViewModel.slowModeRemainingSeconds(chatId)
                                        if (remaining > 0) {
                                            Toast.makeText(
                                                context,
                                                if (strings.isRtl) "الوضع البطيء: انتظر $remaining ث" else "Slow mode: wait ${remaining}s",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            return@Surface
                                        }
                                        val sent = platformViewModel.sendMessage(
                                            chatId = chatId,
                                            chatName = contactName,
                                            text = messageText.trim(),
                                            replyTo = replyTarget
                                        )
                                        if (sent) {
                                            platformViewModel.markLastSentTimestampForSlowMode(chatId)
                                            platformViewModel.saveDraft(chatId, "")
                                        }
                                        replyTarget = null
                                    }
                                    messageText = ""
                                } else {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPermission) {
                                        val out = voiceRecorder.startRecording()
                                        if (out != null) isRecording = true
                                    } else {
                                        recordAudioPermission.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            shape = CircleShape,
                            color = WhatsAppDarkGreen,
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("chat_send_or_mic_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (messageText.isNotBlank()) {
                                        Icons.AutoMirrored.Outlined.Send
                                    } else {
                                        Icons.Outlined.Mic
                                    },
                                    contentDescription = if (messageText.isNotBlank()) strings.send else strings.voiceNote,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // Inline Emoji & Sticker Picker
                AnimatedVisibility(visible = showEmojiPicker) {
                    Column(modifier = Modifier.background(colorScheme.surface)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TextButton(onClick = { showStickerMode = false }) {
                                Text(
                                    text = "Emoji",
                                    fontWeight = if (!showStickerMode) FontWeight.Bold else FontWeight.Normal,
                                    color = if (!showStickerMode) colorScheme.primary else colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { showStickerMode = true }) {
                                Text(
                                    text = strings.stickers,
                                    fontWeight = if (showStickerMode) FontWeight.Bold else FontWeight.Normal,
                                    color = if (showStickerMode) colorScheme.primary else colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (!showStickerMode) {
                            EmojiPicker(
                                onEmojiSelected = { emoji -> messageText += emoji },
                                onDismiss = { showEmojiPicker = false }
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 12.dp, vertical = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                listOf("🎉", "🔥", "❤️", "🚀", "👏", "🥰", "🤩", "☕", "🌟", "💯", "🙌", "🤝").forEach { st ->
                                    Surface(
                                        color = colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clickable {
                                                platformViewModel.sendRichMessage(
                                                    chatId = chatId,
                                                    chatName = contactName,
                                                    type = MessageType.STICKER,
                                                    stickerEmoji = st,
                                                    stickerPack = "Classic"
                                                )
                                                showEmojiPicker = false
                                            }
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(st, fontSize = 34.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Message Action Sheet
    selectedMessage?.let { msg ->
        val isMine = msg.senderPhoneNumber == "me" || msg.senderPhoneNumber == "demo_user"
        MessageActionSheet(
            message = msg,
            isSentByMe = isMine,
            onDismiss = { selectedMessage = null },
            onReact = { emoji -> platformViewModel.toggleReaction(chatId, msg.id, emoji) },
            onReply = { replyTarget = msg },
            onEdit = {
                editingMessage = msg
                messageText = msg.message
            },
            onCopy = {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("message", msg.message))
                Toast.makeText(context, strings.copied, Toast.LENGTH_SHORT).show()
            },
            onStar = { platformViewModel.toggleStarMessage(chatId, msg.id) },
            onPin = { platformViewModel.togglePinMessage(chatId, msg.id) },
            onForward = { forwardMessage = msg },
            onTranslate = {
                Toast.makeText(context, strings.translating, Toast.LENGTH_SHORT).show()
                platformViewModel.translateMessage(chatId, msg.id) { err ->
                    val display = if (err.contains("401")) strings.translateErrorNoKey else err
                    Toast.makeText(context, display, Toast.LENGTH_LONG).show()
                }
            },
            onDeleteForMe = { platformViewModel.deleteMessage(chatId, msg.id, forEveryone = false) },
            onDeleteForEveryone = { platformViewModel.deleteMessage(chatId, msg.id, forEveryone = true) },
            onReport = { reportMessage = msg },
            onInfo = { infoMessage = msg }
        )
    }

    infoMessage?.let { msg ->
        val isArabic = strings.isRtl
        val fullFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()) }
        val sentAt = fullFmt.format(Date(msg.timestamp))
        val deliveredAt = msg.deliveredAt?.takeIf { it > 0L }?.let { fullFmt.format(Date(it)) } ?: "—"
        val readAt = msg.readAt?.takeIf { it > 0L }?.let { fullFmt.format(Date(it)) } ?: "—"
        AlertDialog(
            onDismissRequest = { infoMessage = null },
            title = { Text(if (isArabic) "معلومات الرسالة" else "Message Info") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (msg.message.isNotBlank()) {
                        Surface(
                            color = colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = msg.message,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Text("${if (isArabic) "النوع" else "Type"}: ${msg.type.name}", style = MaterialTheme.typography.bodySmall)
                    Text("${if (isArabic) "الحالة" else "Status"}: ${msg.status.name}", style = MaterialTheme.typography.bodySmall)
                    Text("${if (isArabic) "وقت الإرسال" else "Sent"}: $sentAt", style = MaterialTheme.typography.bodySmall)
                    Text("${if (isArabic) "وقت التوصيل" else "Delivered"}: $deliveredAt", style = MaterialTheme.typography.bodySmall)
                    Text("${if (isArabic) "وقت القراءة" else "Read"}: $readAt", style = MaterialTheme.typography.bodySmall)
                    if (msg.isEdited) {
                        Text(
                            text = "${if (isArabic) "معدّلة" else "Edited"}: ${msg.editedAt?.takeIf { it > 0L }?.let { fullFmt.format(Date(it)) } ?: "Yes"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { infoMessage = null }) {
                    Text(strings.close)
                }
            }
        )
    }

    // Attachment Sheet
    if (showAttachmentSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachmentSheet = false },
            containerColor = colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AttachmentTile(Icons.Outlined.Image, strings.photoVideo, Color(0xFF8E24AA)) {
                        showAttachmentSheet = false
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    AttachmentTile(Icons.Outlined.LooksOne, strings.viewOnce, Color(0xFF008169)) {
                        showAttachmentSheet = false
                        viewOncePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    AttachmentTile(Icons.Outlined.Description, strings.document, Color(0xFF1E88E5)) {
                        showAttachmentSheet = false
                        docPickerLauncher.launch(arrayOf("*/*"))
                    }
                    AttachmentTile(Icons.Outlined.Poll, strings.poll, Color(0xFF00897B)) {
                        showAttachmentSheet = false
                        showPollDialog = true
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AttachmentTile(Icons.Outlined.Event, strings.event, Color(0xFFFB8C00)) {
                        showAttachmentSheet = false
                        showEventDialog = true
                    }
                    AttachmentTile(Icons.Outlined.Person, strings.contactCard, Color(0xFF039BE5)) {
                        showAttachmentSheet = false
                        showContactDialog = true
                    }
                    AttachmentTile(Icons.Outlined.LocationOn, strings.location, Color(0xFFE53935)) {
                        showAttachmentSheet = false
                        showLocationDialog = true
                    }
                    AttachmentTile(Icons.Outlined.ShoppingBag, strings.sendProduct, Color(0xFF6D4C41)) {
                        showAttachmentSheet = false
                        showProductDialog = true
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    // View Once Viewer
    viewOnceMessage?.let { once ->
        AlertDialog(
            onDismissRequest = {
                platformViewModel.markViewOnceOpened(chatId, once.id)
                viewOnceMessage = null
            },
            title = { Text(strings.viewOnce) },
            text = {
                if (!once.mediaUri.isNullOrBlank()) {
                    Image(
                        painter = rememberAsyncImagePainter(once.mediaUri),
                        contentDescription = strings.viewOnce,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    platformViewModel.markViewOnceOpened(chatId, once.id)
                    viewOnceMessage = null
                }) { Text(strings.close) }
            }
        )
    }

    // Share Contact Dialog
    if (showContactDialog) {
        AlertDialog(
            onDismissRequest = { showContactDialog = false },
            title = { Text(strings.contactCard) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snapshot.contacts.forEach { c ->
                        Surface(
                            color = colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    platformViewModel.sendRichMessage(
                                        chatId = chatId,
                                        chatName = contactName,
                                        type = MessageType.CONTACT,
                                        contactName = c.name,
                                        contactPhone = c.phone.ifBlank { c.username }
                                    )
                                    showContactDialog = false
                                }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(c.name, fontWeight = FontWeight.Bold)
                                Text(c.phone.ifBlank { c.username }, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showContactDialog = false }) { Text(strings.close) }
            }
        )
    }

    // Share Location Dialog
    if (showLocationDialog) {
        var label by remember { mutableStateOf("") }
        var coords by remember { mutableStateOf("24.7136, 46.6753") }
        AlertDialog(
            onDismissRequest = { showLocationDialog = false },
            title = { Text(strings.location) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text(strings.location) }, singleLine = true)
                    OutlinedTextField(value = coords, onValueChange = { coords = it }, label = { Text("Lat, Lng") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    platformViewModel.sendRichMessage(
                        chatId = chatId,
                        chatName = contactName,
                        type = MessageType.LOCATION,
                        locationLabel = label.ifBlank { strings.location },
                        locationCoords = coords
                    )
                    showLocationDialog = false
                }) { Text(strings.send) }
            },
            dismissButton = {
                TextButton(onClick = { showLocationDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Share Catalog Product Dialog
    if (showProductDialog) {
        AlertDialog(
            onDismissRequest = { showProductDialog = false },
            title = { Text(strings.sendProduct) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snapshot.catalog.filter { it.isAvailable }.forEach { prod ->
                        Surface(
                            color = colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    platformViewModel.sendRichMessage(
                                        chatId = chatId,
                                        chatName = contactName,
                                        type = MessageType.PRODUCT,
                                        text = prod.description,
                                        product = prod
                                    )
                                    showProductDialog = false
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(prod.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Text("${"%.2f".format(prod.price)} ${prod.currency}", color = colorScheme.primary)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProductDialog = false }) { Text(strings.close) }
            }
        )
    }

    // Customer Label Assignment Dialog
    if (showLabelDialog) {
        val currentLabels = chatMeta?.labelIds.orEmpty()
        AlertDialog(
            onDismissRequest = { showLabelDialog = false },
            title = { Text(strings.labels) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snapshot.labels.forEach { lbl ->
                        val assigned = currentLabels.contains(lbl.id)
                        Surface(
                            color = if (assigned) colorScheme.primaryContainer else colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { platformViewModel.toggleChatLabel(chatId, lbl.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(lbl.colorHex)))
                                Text(lbl.name, fontWeight = if (assigned) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLabelDialog = false }) { Text(strings.done) }
            }
        )
    }

    // Poll Creation Dialog
    if (showPollDialog) {
        var question by remember { mutableStateOf("") }
        val options = remember { mutableStateListOf("", "") }
        AlertDialog(
            onDismissRequest = { showPollDialog = false },
            title = { Text(strings.createPoll) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text(strings.pollQuestion) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    options.forEachIndexed { idx, value ->
                        OutlinedTextField(
                            value = value,
                            onValueChange = { options[idx] = it },
                            label = { Text("${strings.pollOptionHint} ${idx + 1}") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (options.size < 5) {
                        TextButton(onClick = { options.add("") }) {
                            Text("+ ${strings.addOption}")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val validOpts = options.map { it.trim() }.filter { it.isNotEmpty() }
                        if (question.isNotBlank() && validOpts.size >= 2) {
                            platformViewModel.sendMessage(
                                chatId = chatId,
                                chatName = contactName,
                                text = question.trim(),
                                type = MessageType.POLL,
                                pollQuestion = question.trim(),
                                pollOptions = validOpts
                            )
                            showPollDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppDarkGreen)
                ) { Text(strings.send, color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showPollDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Event Creation Dialog
    if (showEventDialog) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf("") }
        var location by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showEventDialog = false },
            title = { Text(strings.createEvent) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.eventTitle) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text(strings.eventDate) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(strings.eventLocation) }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            platformViewModel.sendMessage(
                                chatId = chatId,
                                chatName = contactName,
                                text = title.trim(),
                                type = MessageType.EVENT,
                                eventTitle = title.trim(),
                                eventDate = date.trim(),
                                eventLocation = location.trim()
                            )
                            showEventDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppDarkGreen)
                ) { Text(strings.send, color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showEventDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Forward Dialog
    forwardMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = { forwardMessage = null },
            title = { Text(strings.forwardTo) },
            text = {
                Column {
                    snapshot.chats.values.filter { it.chatId != chatId }.forEach { target ->
                        TextButton(
                            onClick = {
                                platformViewModel.sendMessage(
                                    chatId = target.chatId,
                                    chatName = target.name,
                                    text = msg.message,
                                    type = msg.type,
                                    mediaUri = msg.mediaUri,
                                    documentName = msg.documentName,
                                    isForwarded = true
                                )
                                forwardMessage = null
                                Toast.makeText(context, "${strings.forwarded}: ${target.name}", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(target.name, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { forwardMessage = null }) { Text(strings.close) }
            }
        )
    }

    // Report Dialog
    reportMessage?.let { msg ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { reportMessage = null },
            title = { Text(strings.report) },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(strings.report) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        platformViewModel.submitReport(msg.id, "message", reason)
                        reportMessage = null
                        Toast.makeText(context, strings.done, Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.error)
                ) { Text(strings.confirm, color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { reportMessage = null }) { Text(strings.cancel) }
            }
        )
    }

    // AI Chat Summary Dialog
    summaryDialogText?.let { text ->
        AlertDialog(
            onDismissRequest = { summaryDialogText = null },
            title = { Text(strings.summarizeChat) },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = { summaryDialogText = null }) { Text(strings.close) }
            }
        )
    }

    // Voice Note Preview Dialog (listen before sending!)
    pendingVoicePath?.let { path ->
        AlertDialog(
            onDismissRequest = {
                voicePlayer.stop()
                isPreviewPlaying = false
                pendingVoicePath = null
            },
            title = { Text(if (strings.isRtl) "معاينة التسجيل الصوتي" else "Voice Note Preview") },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = {
                            isPreviewPlaying = voicePlayer.playOrPause(
                                path = path,
                                speed = 1.0f,
                                onProgress = {},
                                onCompleted = { isPreviewPlaying = false }
                            )
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(colorScheme.primaryContainer)
                    ) {
                        Icon(
                            imageVector = if (isPreviewPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (isPreviewPlaying) "Pause" else "Play",
                            tint = colorScheme.primary
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "%d:%02d", pendingVoiceDuration / 60, pendingVoiceDuration % 60),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        voicePlayer.stop()
                        isPreviewPlaying = false
                        platformViewModel.sendMessage(
                            chatId = chatId,
                            chatName = contactName,
                            text = "",
                            type = MessageType.VOICE,
                            replyTo = replyTarget,
                            mediaUri = path,
                            voiceDurationSec = pendingVoiceDuration
                        )
                        replyTarget = null
                        pendingVoicePath = null
                    },
                    modifier = Modifier.testTag("voice_preview_send_button")
                ) {
                    Text(strings.send)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        voicePlayer.stop()
                        isPreviewPlaying = false
                        runCatching { java.io.File(path).delete() }
                        pendingVoicePath = null
                    }
                ) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Schedule Message Dialog + Queued Scheduled Messages
    if (showScheduleDialog) {
        var scheduleText by remember { mutableStateOf(messageText) }
        var delayMinutes by remember { mutableIntStateOf(60) }
        val queuedForChat = snapshot.scheduledMessages.filter {
            it.chatId == chatId && it.status == com.example.whatsapp.models.ScheduledMessageStatus.SCHEDULED
        }
        AlertDialog(
            onDismissRequest = { showScheduleDialog = false },
            title = { Text(if (strings.isRtl) "جدولة رسالة" else "Schedule Message") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = scheduleText,
                        onValueChange = { scheduleText = it },
                        placeholder = { Text(strings.messageHint) },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("schedule_message_input")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            15 to if (strings.isRtl) "15 د" else "15m",
                            60 to if (strings.isRtl) "ساعة" else "1h",
                            180 to if (strings.isRtl) "3 س" else "3h",
                            1440 to if (strings.isRtl) "غدًا" else "24h"
                        ).forEach { (mins, label) ->
                            Surface(
                                color = if (delayMinutes == mins) colorScheme.primaryContainer else colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.clickable { delayMinutes = mins }
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    color = if (delayMinutes == mins) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                    if (queuedForChat.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            text = if (strings.isRtl) "المجدولة (${queuedForChat.size})" else "Scheduled (${queuedForChat.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        queuedForChat.take(3).forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = item.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { platformViewModel.sendScheduledNow(item.id) }) {
                                    Text(strings.send)
                                }
                                TextButton(onClick = { platformViewModel.cancelScheduledMessage(item.id) }) {
                                    Text(strings.cancel, color = colorScheme.error)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = scheduleText.isNotBlank(),
                    onClick = {
                        val targetTime = System.currentTimeMillis() + delayMinutes * 60_000L
                        platformViewModel.scheduleMessage(chatId, contactName, scheduleText, targetTime)
                        messageText = ""
                        platformViewModel.saveDraft(chatId, "")
                        showScheduleDialog = false
                        Toast.makeText(
                            context,
                            if (strings.isRtl) "تمت جدولة الرسالة" else "Message scheduled",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.testTag("schedule_confirm_button")
                ) {
                    Text(strings.confirm)
                }
            },
            dismissButton = {
                TextButton(onClick = { showScheduleDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun AttachmentTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = tint.copy(alpha = 0.14f),
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun resolveDisplayName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    } catch (_: Exception) {
        null
    }
}

@Composable
fun EmojiPicker(
    onEmojiSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val emojis = remember {
        listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣", "😊", "😇",
            "🙂", "😉", "😌", "😍", "🥰", "😘", "😋", "😜", "🤪", "😎",
            "🤩", "🥳", "😏", "🥺", "😢", "😭", "😤", "😠", "🤯", "🤗",
            "🤔", "🤭", "🤫", "👍", "👎", "👏", "🙌", "🤝", "🙏", "💪",
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🤍", "💔", "🔥", "✨",
            "🎉", "🎊", "🌟", "💯", "✅", "❌", "⭐", "🚀", "☕", "🌹"
        )
    }
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .padding(8.dp)
        ) {
            itemsIndexed(emojis.chunked(8)) { _, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    row.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable { onEmojiSelected(emoji) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 24.sp)
                        }
                    }
                }
            }
        }
    }
}
