package com.example.whatsapp.presentation.updatescreen

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Visibility
import androidx.core.content.ContextCompat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.models.StatusEntity
import com.example.whatsapp.presentation.bottomnavigation.BottomNavigationBar
import com.example.whatsapp.presentation.chatscreen.components.VoicePlayerHelper
import com.example.whatsapp.presentation.chatscreen.components.VoiceRecorderHelper
import com.example.whatsapp.presentation.chatscreen.components.formatClockTime
import com.example.whatsapp.presentation.components.AnimatedEmptyStateCard
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme

    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var showTextStatusDialog by remember { mutableStateOf(false) }
    var showVoiceStatusDialog by remember { mutableStateOf(false) }
    var showCreateChannelDialog by remember { mutableStateOf(false) }
    var viewerStartIndex by remember { mutableStateOf<Int?>(null) }

    val channelCategories = remember { listOf("All", "General", "News", "Tech", "Business", "Lifestyle") }

    val activeStatuses = remember(snapshot.statuses) {
        val now = System.currentTimeMillis()
        snapshot.statuses.filter { it.expiresAt > now }
    }

    val filteredChannels = remember(snapshot.channels, searchQuery, selectedCategoryFilter) {
        snapshot.channels.filter { ch ->
            val matchesCategory = selectedCategoryFilter == "All" ||
                ch.category.equals(selectedCategoryFilter, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                ch.name.contains(searchQuery, ignoreCase = true) ||
                ch.description.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showVoiceStatusDialog = true
        } else {
            Toast.makeText(
                context,
                if (strings.isRtl) "يلزم إذن الميكروفون لتسجيل حالة صوتية" else "Microphone permission is required for voice status",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            platformViewModel.addStatus(
                text = "",
                imageUri = uri.toString(),
                audience = "contacts"
            )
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
                title = {
                    if (searchVisible) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(strings.search) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("updates_search_input")
                        )
                    } else {
                        Text(
                            text = strings.navUpdates,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            searchVisible = !searchVisible
                            if (!searchVisible) searchQuery = ""
                        },
                        modifier = Modifier.testTag("updates_search_toggle")
                    ) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Outlined.Close else Icons.Outlined.Search,
                            contentDescription = strings.search
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.End
            ) {
                FloatingActionButton(
                    onClick = {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            showVoiceStatusDialog = true
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    containerColor = colorScheme.tertiaryContainer,
                    contentColor = colorScheme.onTertiaryContainer,
                    modifier = Modifier.testTag("add_voice_status_fab")
                ) {
                    Icon(
                        Icons.Outlined.Mic,
                        contentDescription = if (strings.isRtl) "حالة صوتية" else "Voice status"
                    )
                }
                FloatingActionButton(
                    onClick = { showTextStatusDialog = true },
                    containerColor = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer,
                    modifier = Modifier.testTag("add_text_status_fab")
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = strings.addTextStatus)
                }
                FloatingActionButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_photo_status_fab")
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = strings.addPhotoStatus)
                }
            }
        },
        bottomBar = {
            BottomNavigationBar(
                navHostController = navHostController,
                selectedItem = 1,
                onClick = { index ->
                    when (index) {
                        0 -> navHostController.navigate(Routes.HomeScreen.route) {
                            popUpTo(Routes.HomeScreen.route) { inclusive = false }
                            launchSingleTop = true
                        }
                        2 -> navHostController.navigate(Routes.CommunitiesScreen.route) { launchSingleTop = true }
                        3 -> navHostController.navigate(Routes.CallScreen.route) { launchSingleTop = true }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(bottom = 140.dp, top = 12.dp, start = 16.dp, end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Status section header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.status,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onBackground
                        )
                        Text(
                            text = "24h",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.primary
                        )
                    }
                }

                // My Status card
                item {
                    val myStatuses = activeStatuses.filter { it.authorId == "me" }
                    Surface(
                        color = colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (myStatuses.isNotEmpty()) {
                                    viewerStartIndex = activeStatuses.indexOfFirst { it.authorId == "me" }
                                } else {
                                    showTextStatusDialog = true
                                }
                            }
                            .testTag("my_status_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(56.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.primaryContainer)
                                        .then(
                                            if (myStatuses.isNotEmpty()) {
                                                Modifier.border(2.5.dp, colorScheme.primary, CircleShape)
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "ME",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colorScheme.onPrimaryContainer
                                    )
                                }
                                if (myStatuses.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .align(Alignment.BottomEnd)
                                            .clip(CircleShape)
                                            .background(colorScheme.primary)
                                            .border(2.dp, colorScheme.surface, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.Add,
                                            contentDescription = strings.addTextStatus,
                                            tint = colorScheme.onPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.myStatus,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colorScheme.onSurface
                                )
                                Text(
                                    text = if (myStatuses.isEmpty()) {
                                        strings.tapToAddStatus
                                    } else {
                                        "${myStatuses.size} • ${formatClockTime(myStatuses.first().createdAt)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Story cards strip
                if (activeStatuses.isNotEmpty()) {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(activeStatuses.size, key = { activeStatuses[it].id }) { idx ->
                                val st = activeStatuses[idx]
                                StatusStoryCard(
                                    status = st,
                                    onClick = { viewerStartIndex = idx }
                                )
                            }
                        }
                    }
                }

                // Channels header
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.channels,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.onBackground
                        )
                        FilledTonalButton(
                            onClick = { showCreateChannelDialog = true },
                            modifier = Modifier.testTag("create_channel_button")
                        ) {
                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.createChannel, maxLines = 1)
                        }
                    }
                    if (snapshot.channels.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(channelCategories, key = { it }) { cat ->
                                FilterChip(
                                    selected = selectedCategoryFilter == cat,
                                    onClick = { selectedCategoryFilter = cat },
                                    label = { Text(cat, maxLines = 1) },
                                    modifier = Modifier.testTag("channel_filter_${cat.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Channels list
                if (filteredChannels.isEmpty()) {
                    item {
                        AnimatedEmptyStateCard(
                            title = strings.channels,
                            subtitle = strings.createChannel,
                            icon = Icons.Outlined.Campaign,
                            actionLabel = strings.createChannel,
                            actionTag = "empty_channels_create_button",
                            onAction = { showCreateChannelDialog = true }
                        )
                    }
                } else {
                    items(filteredChannels, key = { it.id }) { channel ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                navHostController.navigate(Routes.ChannelFeedScreen.createRoute(channel.id)) {
                                    launchSingleTop = true
                                }
                            }
                            .testTag("channel_card_${channel.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Campaign,
                                    contentDescription = channel.name,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = channel.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = colorScheme.onSurface
                                    )
                                    if (channel.isVerified) {
                                        Icon(
                                            imageVector = Icons.Outlined.Verified,
                                            contentDescription = if (strings.isRtl) "موثقة" else "Verified",
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    if (channel.isMuted) {
                                        Icon(
                                            imageVector = Icons.Outlined.NotificationsOff,
                                            contentDescription = strings.muteChat,
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${channel.category} • ${channel.followersCount} ${strings.followers}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                                if (channel.posts.isNotEmpty()) {
                                    Text(
                                        text = channel.posts.first().text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (channel.isFollowing) {
                                OutlinedButton(
                                    onClick = { platformViewModel.toggleFollowChannel(channel.id) },
                                    modifier = Modifier.testTag("channel_follow_${channel.id}")
                                ) {
                                    Text(strings.following, maxLines = 1)
                                }
                            } else {
                                Button(
                                    onClick = { platformViewModel.toggleFollowChannel(channel.id) },
                                    modifier = Modifier.testTag("channel_follow_${channel.id}")
                                ) {
                                    Text(strings.follow, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    // Create text status dialog
    if (showTextStatusDialog) {
        var text by remember { mutableStateOf("") }
        var audience by remember { mutableStateOf("contacts") }
        val palette = listOf(0xFF008169L, 0xFF1D4ED8L, 0xFF7C3AEDL, 0xFFBE185DL, 0xFFB45309L, 0xFF1F2937L)
        var selectedColor by remember { mutableLongStateOf(palette.first()) }

        AlertDialog(
            onDismissRequest = { showTextStatusDialog = false },
            title = { Text(strings.addTextStatus) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.imePadding()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(selectedColor))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = text.ifBlank { strings.statusPlaceholder },
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text(strings.statusPlaceholder) },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("status_text_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        palette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selectedColor == hex) 3.dp else 0.dp,
                                        color = if (selectedColor == hex) colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = hex }
                            )
                        }
                    }
                    Text(
                        text = strings.statusAudience,
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "contacts" to strings.audienceContacts,
                            "except" to strings.audienceExcept,
                            "only" to strings.audienceOnly
                        ).forEach { (key, label) ->
                            Surface(
                                color = if (audience == key) colorScheme.primaryContainer else colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { audience = key }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    color = if (audience == key) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = text.isNotBlank(),
                    onClick = {
                        platformViewModel.addStatus(
                            text = text,
                            backgroundHex = selectedColor,
                            audience = audience
                        )
                        showTextStatusDialog = false
                    },
                    modifier = Modifier.testTag("publish_status_button")
                ) {
                    Text(strings.send)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTextStatusDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Create channel dialog
    if (showCreateChannelDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var selectedCategory by remember { mutableStateOf("General") }
        val categories = listOf("General", "News", "Tech", "Business", "Lifestyle")
        AlertDialog(
            onDismissRequest = { showCreateChannelDialog = false },
            title = { Text(strings.createChannel) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.channelName) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("channel_name_input")
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(strings.channelDescription) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.take(3).forEach { cat ->
                            Surface(
                                color = if (selectedCategory == cat) colorScheme.primaryContainer else colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { selectedCategory = cat }
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedCategory == cat) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.drop(3).forEach { cat ->
                            Surface(
                                color = if (selectedCategory == cat) colorScheme.primaryContainer else colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.clickable { selectedCategory = cat }
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedCategory == cat) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        platformViewModel.createChannel(name, desc, selectedCategory)
                        showCreateChannelDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_channel_button")
                ) {
                    Text(strings.create)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateChannelDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    // Voice status recorder dialog
    if (showVoiceStatusDialog) {
        VoiceStatusRecorderDialog(
            onDismiss = { showVoiceStatusDialog = false },
            onPublish = { audioPath, durationSec, bgHex, audience ->
                platformViewModel.addVoiceStatus(
                    audioUri = audioPath,
                    durationSec = durationSec,
                    backgroundHex = bgHex,
                    audience = audience
                )
                showVoiceStatusDialog = false
            }
        )
    }

    // Fullscreen Status Viewer
    viewerStartIndex?.let { startIdx ->
        if (activeStatuses.isNotEmpty()) {
            StatusViewerDialog(
                statuses = activeStatuses,
                startIndex = startIdx.coerceIn(0, activeStatuses.lastIndex),
                onDismiss = { viewerStartIndex = null },
                onMarkViewed = { platformViewModel.markStatusViewed(it) },
                onReact = { id, emoji -> platformViewModel.reactToStatus(id, emoji) },
                onReply = { id, reply -> platformViewModel.replyToStatus(id, reply) },
                onDelete = { id ->
                    platformViewModel.deleteStatus(id)
                    viewerStartIndex = null
                }
            )
        }
    }
}

@Composable
private fun VoiceStatusRecorderDialog(
    onDismiss: () -> Unit,
    onPublish: (audioPath: String, durationSec: Int, bgHex: Long, audience: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val recorder = remember { VoiceRecorderHelper(context) }
    val palette = listOf(0xFF065F46L, 0xFF047857L, 0xFF1D4ED8L, 0xFF7C3AEDL)
    var selectedColor by remember { mutableLongStateOf(palette.first()) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var recordedPath by remember { mutableStateOf<String?>(null) }
    var recordedDuration by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecording) recorder.cancelRecording()
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            elapsedSec = 0
            while (isRecording && elapsedSec < 30) {
                delay(1000L)
                elapsedSec += 1
            }
            if (isRecording && elapsedSec >= 30) {
                recorder.stopRecording()?.let { (file, dur) ->
                    recordedPath = file.absolutePath
                    recordedDuration = dur
                }
                isRecording = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = {
            if (isRecording) recorder.cancelRecording()
            onDismiss()
        },
        title = { Text(if (strings.isRtl) "حالة صوتية" else "Voice Status") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(selectedColor)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                isRecording -> "${elapsedSec}s / 30s"
                                recordedPath != null -> "${recordedDuration}s ${if (strings.isRtl) "جاهز للنشر" else "ready"}"
                                else -> if (strings.isRtl) "اضغط لبدء التسجيل" else "Tap to start recording"
                            },
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    palette.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selectedColor == hex) 3.dp else 0.dp,
                                    color = if (selectedColor == hex) colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
                FilledTonalButton(
                    onClick = {
                        if (!isRecording) {
                            val file = recorder.startRecording()
                            if (file != null) {
                                recordedPath = null
                                isRecording = true
                            } else {
                                Toast.makeText(
                                    context,
                                    if (strings.isRtl) "تعذّر بدء التسجيل" else "Unable to start recording",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } else {
                            recorder.stopRecording()?.let { (file, dur) ->
                                recordedPath = file.absolutePath
                                recordedDuration = dur
                            }
                            isRecording = false
                        }
                    },
                    modifier = Modifier.testTag("voice_status_record_toggle")
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (isRecording) {
                            if (strings.isRtl) "إيقاف" else "Stop"
                        } else {
                            if (strings.isRtl) "تسجيل" else "Record"
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isRecording && recordedPath != null,
                onClick = {
                    recordedPath?.let { path ->
                        onPublish(path, recordedDuration.coerceAtLeast(1), selectedColor, "contacts")
                    }
                },
                modifier = Modifier.testTag("publish_voice_status_button")
            ) {
                Text(strings.send)
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (isRecording) recorder.cancelRecording()
                onDismiss()
            }) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun StatusStoryCard(
    status: StatusEntity,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (status.isViewedByMe) 1.dp else 2.5.dp,
            color = if (status.isViewedByMe) colorScheme.outlineVariant else colorScheme.primary
        ),
        modifier = Modifier
            .width(112.dp)
            .height(152.dp)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!status.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = status.imageUri,
                    contentDescription = status.authorName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!status.audioUri.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(status.backgroundHex))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = status.authorName,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${status.audioDurationSec}s",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(status.backgroundHex))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = status.text,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
                    .padding(8.dp)
            ) {
                Text(
                    text = status.authorName,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StatusViewerDialog(
    statuses: List<StatusEntity>,
    startIndex: Int,
    onDismiss: () -> Unit,
    onMarkViewed: (String) -> Unit,
    onReact: (String, String) -> Unit,
    onReply: (String, String) -> Unit,
    onDelete: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var currentIndex by remember { mutableIntStateOf(startIndex) }
    var progress by remember { mutableFloatStateOf(0f) }
    var paused by remember { mutableStateOf(false) }
    var replyText by remember { mutableStateOf("") }
    val voicePlayer = remember { VoicePlayerHelper() }
    var isVoicePlaying by remember { mutableStateOf(false) }

    val current = statuses.getOrNull(currentIndex) ?: return

    DisposableEffect(Unit) {
        onDispose { voicePlayer.stop() }
    }

    LaunchedEffect(current.id) {
        voicePlayer.stop()
        isVoicePlaying = false
        onMarkViewed(current.id)
        progress = 0f
    }

    LaunchedEffect(currentIndex, paused) {
        while (!paused && progress < 1f) {
            delay(60L)
            progress += 0.012f
        }
        if (progress >= 1f) {
            if (currentIndex < statuses.lastIndex) {
                currentIndex += 1
                progress = 0f
            } else {
                onDismiss()
            }
        }
    }

    val animatedProgress by animateFloatAsState(targetValue = progress.coerceIn(0f, 1f), label = "status_progress")

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(current.backgroundHex))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            if (!current.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = current.imageUri,
                    contentDescription = current.authorName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Tap zones prev / pause / next
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(0.3f)
                        .fillMaxHeight()
                        .clickable {
                            if (currentIndex > 0) {
                                currentIndex -= 1
                                progress = 0f
                            }
                        }
                )
                Box(
                    modifier = Modifier
                        .weight(0.4f)
                        .fillMaxHeight()
                        .clickable { paused = !paused }
                )
                Box(
                    modifier = Modifier
                        .weight(0.3f)
                        .fillMaxHeight()
                        .clickable {
                            if (currentIndex < statuses.lastIndex) {
                                currentIndex += 1
                                progress = 0f
                            } else onDismiss()
                        }
                )
            }

            // Top bars & author info
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    statuses.forEachIndexed { idx, _ ->
                        val p = when {
                            idx < currentIndex -> 1f
                            idx == currentIndex -> animatedProgress
                            else -> 0f
                        }
                        LinearProgressIndicator(
                            progress = { p },
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.35f),
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = current.authorName,
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = formatClockTime(current.createdAt),
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (current.authorId == "me") {
                        IconButton(onClick = { onDelete(current.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, strings.delete, tint = Color.White)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, strings.close, tint = Color.White)
                    }
                }
            }

            // Center text or voice status playback pill
            if (!current.audioUri.isNullOrBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val path = current.audioUri
                                val playing = voicePlayer.playOrPause(
                                    path = path,
                                    onProgress = {},
                                    onCompleted = { isVoicePlaying = false }
                                )
                                isVoicePlaying = playing
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.22f))
                                .testTag("status_voice_play_button")
                        ) {
                            Icon(
                                imageVector = if (isVoicePlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (isVoicePlaying) "Pause" else "Play",
                                tint = Color.White
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = null,
                            tint = Color.White
                        )
                        Text(
                            text = "${current.audioDurationSec}s",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else if (current.text.isNotBlank()) {
                Text(
                    text = current.text,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp)
                )
            }

            // Bottom reactions & views
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("❤️", "🔥", "😂", "👏", "😮").forEach { emoji ->
                        Surface(
                            color = Color.Black.copy(alpha = 0.35f),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { onReact(current.id, emoji) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Visibility,
                        contentDescription = strings.views,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${current.viewsCount} ${strings.views}" +
                            (if (current.reactions.isNotEmpty()) " • ${current.reactions.takeLast(5).joinToString(" ")}" else "") +
                            (if (current.replies.isNotEmpty()) " • ${current.replies.size} ${if (strings.isRtl) "رد" else "replies"}" else ""),
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = {
                            replyText = it
                            paused = it.isNotBlank()
                        },
                        placeholder = { Text(if (strings.isRtl) "رد على الحالة..." else "Reply to status...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                            .testTag("status_reply_input")
                    )
                    Button(
                        enabled = replyText.isNotBlank(),
                        onClick = {
                            onReply(current.id, replyText)
                            replyText = ""
                            paused = false
                        },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("status_reply_send_button")
                    ) {
                        Text(strings.send)
                    }
                }
            }
        }
    }
}