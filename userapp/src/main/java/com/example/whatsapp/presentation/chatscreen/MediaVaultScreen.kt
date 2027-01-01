package com.example.whatsapp.presentation.chatscreen

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.models.MessageType
import com.example.whatsapp.presentation.chatscreen.components.FullscreenImageViewerDialog
import com.example.whatsapp.presentation.chatscreen.components.formatClockTime
import com.example.whatsapp.presentation.components.AnimatedEmptyStateCard
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaVaultScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme
    var selectedTab by remember { mutableIntStateOf(0) }
    var previewImage by remember { mutableStateOf<Pair<String, String>?>(null) }

    val allMessages = remember(snapshot.messages) {
        snapshot.messages.flatMap { (chatId, list) ->
            list.filter { !it.isDeletedForEveryone && !it.isViewOnce }.map { chatId to it }
        }.sortedByDescending { it.second.timestamp }
    }

    val mediaItems = remember(allMessages) { allMessages.filter { it.second.type == MessageType.IMAGE && !it.second.mediaUri.isNullOrBlank() } }
    val docItems = remember(allMessages) { allMessages.filter { it.second.type == MessageType.DOCUMENT } }
    val voiceItems = remember(allMessages) { allMessages.filter { it.second.type == MessageType.VOICE } }
    val linkItems = remember(allMessages) {
        allMessages.filter { it.second.message.contains("http://") || it.second.message.contains("https://") }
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
                        modifier = Modifier.testTag("media_vault_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(
                        text = strings.mediaVault,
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
            ) {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.testTag("media_tab_photos"),
                        text = { Text("${strings.photoVideo} (${mediaItems.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.testTag("media_tab_docs"),
                        text = { Text("${strings.document} (${docItems.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.testTag("media_tab_voice"),
                        text = { Text("${strings.voiceNote} (${voiceItems.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        modifier = Modifier.testTag("media_tab_links"),
                        text = { Text("${strings.links} (${linkItems.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }

                when (selectedTab) {
                    0 -> if (mediaItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AnimatedEmptyStateCard(
                                title = if (strings.isRtl) "لا توجد صور بعد" else "No photos yet",
                                subtitle = if (strings.isRtl) {
                                    "ستظهر هنا جميع الصور المشاركة في محادثاتك."
                                } else {
                                    "Photos shared in your chats will appear here."
                                },
                                icon = Icons.Outlined.PhotoLibrary
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 110.dp),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(mediaItems, key = { it.second.id }) { (_, msg) ->
                                val uri = msg.mediaUri ?: return@items
                                AsyncImage(
                                    model = uri,
                                    contentDescription = msg.message.ifBlank { strings.photoVideo },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(colorScheme.surfaceVariant)
                                        .clickable { previewImage = uri to msg.message }
                                        .testTag("media_image_${msg.id}")
                                )
                            }
                        }
                    }

                    1 -> if (docItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AnimatedEmptyStateCard(
                                title = if (strings.isRtl) "لا توجد مستندات بعد" else "No documents yet",
                                subtitle = if (strings.isRtl) {
                                    "ستظهر هنا الملفات والمستندات المرسلة في الدردشات."
                                } else {
                                    "Files and documents sent in chats will appear here."
                                },
                                icon = Icons.Outlined.Description
                            )
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(docItems, key = { it.second.id }) { (chatId, msg) ->
                                Surface(
                                    color = colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            navHostController.navigate(Routes.ChatScreen.createRoute(chatId)) {
                                                launchSingleTop = true
                                            }
                                        }
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Description, contentDescription = strings.document, tint = colorScheme.primary, modifier = Modifier.size(28.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(msg.documentName ?: strings.document, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${snapshot.chats[chatId]?.name ?: chatId} • ${formatClockTime(msg.timestamp)}", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> if (voiceItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AnimatedEmptyStateCard(
                                title = if (strings.isRtl) "لا توجد رسائل صوتية بعد" else "No voice notes yet",
                                subtitle = if (strings.isRtl) {
                                    "ستظهر هنا جميع التسجيلات الصوتية المتبادلة."
                                } else {
                                    "Voice messages shared across your chats will show up here."
                                },
                                icon = Icons.Outlined.Mic
                            )
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(voiceItems, key = { it.second.id }) { (chatId, msg) ->
                                Surface(
                                    color = colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            navHostController.navigate(Routes.ChatScreen.createRoute(chatId)) {
                                                launchSingleTop = true
                                            }
                                        }
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Mic, contentDescription = strings.voiceNote, tint = colorScheme.primary, modifier = Modifier.size(28.dp))
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${strings.voiceNote} (${msg.voiceDurationSec}s)", fontWeight = FontWeight.SemiBold)
                                            Text("${snapshot.chats[chatId]?.name ?: chatId} • ${formatClockTime(msg.timestamp)}", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> if (linkItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AnimatedEmptyStateCard(
                                title = if (strings.isRtl) "لا توجد روابط بعد" else "No links yet",
                                subtitle = if (strings.isRtl) {
                                    "الروابط المشاركة في رسائلك ستتجمع هنا لسهولة الوصول."
                                } else {
                                    "Links shared in your messages will be collected here."
                                },
                                icon = Icons.Outlined.Link
                            )
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(linkItems, key = { it.second.id }) { (chatId, msg) ->
                                val urlRegex = remember { Regex("https?://\\S+") }
                                val url = remember(msg.message) { urlRegex.find(msg.message)?.value }
                                Surface(
                                    color = colorScheme.surface,
                                    shape = RoundedCornerShape(16.dp),
                                    tonalElevation = 1.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = url != null) {
                                            url?.let {
                                                try {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it)))
                                                } catch (_: ActivityNotFoundException) {
                                                    Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Link, contentDescription = strings.links, tint = colorScheme.primary)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(url ?: msg.message, maxLines = 2, overflow = TextOverflow.Ellipsis, color = colorScheme.primary, fontWeight = FontWeight.Medium)
                                            Text(
                                                "${snapshot.chats[chatId]?.name ?: chatId} • ${formatClockTime(msg.timestamp)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.onSurfaceVariant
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

    previewImage?.let { (uri, caption) ->
        FullscreenImageViewerDialog(
            imageUri = uri,
            caption = caption,
            onDismiss = { previewImage = null }
        )
    }
}
