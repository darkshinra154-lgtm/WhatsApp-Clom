package com.example.whatsapp.presentation.updatescreen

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.presentation.chatscreen.components.formatClockTime
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelFeedScreen(
    channelId: String,
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val channel = snapshot.channels.find { it.id == channelId }
    val colorScheme = MaterialTheme.colorScheme

    var draftPost by remember { mutableStateOf("") }
    var showPollDialog by remember { mutableStateOf(false) }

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
                        modifier = Modifier.testTag("channel_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Campaign,
                                contentDescription = null,
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = channel?.name ?: strings.channels,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (channel?.isVerified == true) {
                                    Icon(
                                        imageVector = Icons.Outlined.Verified,
                                        contentDescription = "Verified",
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (channel != null) {
                                Text(
                                    text = "${channel.category} • ${channel.followersCount} ${strings.followers}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (channel != null) {
                        IconButton(
                            onClick = { platformViewModel.toggleMuteChannel(channel.id) },
                            modifier = Modifier.testTag("channel_mute_button")
                        ) {
                            Icon(
                                imageVector = if (channel.isMuted) {
                                    Icons.Outlined.NotificationsOff
                                } else {
                                    Icons.Outlined.NotificationsActive
                                },
                                contentDescription = strings.muteChat
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (channel?.isOwner == true) {
                Surface(
                    color = colorScheme.surface,
                    tonalElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { showPollDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("channel_new_poll_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Poll,
                                contentDescription = if (strings.isRtl) "إنشاء استطلاع" else "Create Poll",
                                tint = colorScheme.primary
                            )
                        }
                        OutlinedTextField(
                            value = draftPost,
                            onValueChange = { draftPost = it },
                            placeholder = { Text(strings.postPlaceholder) },
                            maxLines = 3,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("channel_post_input")
                        )
                        IconButton(
                            enabled = draftPost.isNotBlank(),
                            onClick = {
                                platformViewModel.publishChannelPost(channel.id, draftPost)
                                draftPost = ""
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (draftPost.isNotBlank()) colorScheme.primary else colorScheme.surfaceVariant
                                )
                                .testTag("channel_publish_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = strings.publishPost,
                                tint = if (draftPost.isNotBlank()) colorScheme.onPrimary else colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (channel == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(strings.noChatsFound, color = colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }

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
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (channel.description.isNotBlank()) {
                                Text(
                                    text = channel.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (channel.isFollowing) {
                                    OutlinedButton(onClick = { platformViewModel.toggleFollowChannel(channel.id) }) {
                                        Text(strings.following)
                                    }
                                } else {
                                    Button(onClick = { platformViewModel.toggleFollowChannel(channel.id) }) {
                                        Text(strings.follow)
                                    }
                                }
                            }
                        }
                    }
                }

                if (channel.posts.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.postPlaceholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(channel.posts, key = { it.id }) { post ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = post.pollQuestion ?: post.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = if (post.pollOptions.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                                    color = colorScheme.onSurface
                                )
                                if (post.pollOptions.isNotEmpty()) {
                                    val totalVotes = post.pollVotes.values.sumOf { it.size }.coerceAtLeast(1)
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        post.pollOptions.forEach { opt ->
                                            val voters = post.pollVotes[opt].orEmpty()
                                            val votedByMe = voters.contains("me")
                                            val pct = voters.size.toFloat() / totalVotes.toFloat()
                                            Surface(
                                                color = if (votedByMe) colorScheme.primaryContainer.copy(alpha = 0.6f)
                                                else colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        platformViewModel.voteChannelPoll(channel.id, post.id, opt)
                                                    }
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(opt, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                                        Text("${voters.size}", style = MaterialTheme.typography.labelMedium, color = colorScheme.primary)
                                                    }
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    LinearProgressIndicator(
                                                        progress = { pct },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = formatClockTime(post.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    listOf("👍", "❤️", "🔥", "🎉").forEach { emoji ->
                                        val count = post.reactions[emoji] ?: 0
                                        val selected = post.userReaction == emoji
                                        Surface(
                                            color = if (selected) {
                                                colorScheme.primaryContainer
                                            } else {
                                                colorScheme.surfaceVariant
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier.clickable {
                                                platformViewModel.reactToChannelPost(channel.id, post.id, emoji)
                                            }
                                        ) {
                                            Text(
                                                text = if (count > 0) "$emoji $count" else emoji,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) {
                                                    colorScheme.onPrimaryContainer
                                                } else {
                                                    colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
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

    if (showPollDialog && channel != null) {
        var question by remember { mutableStateOf("") }
        var optionsRaw by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPollDialog = false },
            title = { Text(if (strings.isRtl) "استطلاع رأي للقناة" else "Channel Poll") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = question,
                        onValueChange = { question = it },
                        label = { Text(if (strings.isRtl) "السؤال" else "Question") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = optionsRaw,
                        onValueChange = { optionsRaw = it },
                        label = { Text(if (strings.isRtl) "الخيارات (كل خيار بسطر)" else "Options (one per line)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = question.isNotBlank() && optionsRaw.lines().count { it.isNotBlank() } >= 2,
                    onClick = {
                        platformViewModel.publishChannelPoll(channel.id, question, optionsRaw.lines())
                        showPollDialog = false
                    }
                ) {
                    Text(strings.publishPost)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPollDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
