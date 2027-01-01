package com.example.whatsapp.presentation.bots

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.whatsapp.data.remote.BotChatMessage
import com.example.whatsapp.data.remote.BotInlineButton
import com.example.whatsapp.data.remote.BotPlatformApiClient
import com.example.whatsapp.data.remote.DigitalChatApiClient
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import com.example.whatsapp.ui.theme.LocalBubblePalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BotChatScreen(
    botId: String,
    botName: String,
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val bubblePalette = LocalBubblePalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapshot by platformViewModel.snapshot.collectAsState()

    val baseUrl = snapshot.settings.serverUrl.ifBlank { DigitalChatApiClient.DEFAULT_NGROK_FREE_DOMAIN }
    val token = remember { platformViewModel.getServerAuthToken() }

    var chatId by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf<List<BotChatMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var showCmdMenu by remember { mutableStateOf(false) }

    val quickCommands = if (botId == "system_botfather") {
        listOf("/start", "/newbot", "/mybots", "/stats", "/help", "/cancel")
    } else {
        listOf("/start", "/help", "/settings", "/cancel")
    }

    LaunchedEffect(botId, token) {
        if (token.isBlank()) return@LaunchedEffect
        BotPlatformApiClient.startBotChat(baseUrl, token, botId).onSuccess { cid ->
            chatId = cid
            BotPlatformApiClient.getBotChatMessages(baseUrl, token, cid).onSuccess { loaded ->
                messages = loaded
                if (loaded.isEmpty()) {
                    BotPlatformApiClient.sendBotChatMessage(baseUrl, token, cid, "/start")
                        .onSuccess { added -> messages = messages + added }
                }
            }
        }
    }

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || chatId.isBlank() || token.isBlank() || sending) return
        sending = true
        draft = ""
        scope.launch {
            BotPlatformApiClient.sendBotChatMessage(baseUrl, token, chatId, clean)
                .onSuccess { added -> messages = messages + added }
                .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
            sending = false
        }
    }

    fun onInlineButtonClick(btn: BotInlineButton, msgId: String) {
        when (btn.type.lowercase()) {
            "url" -> {
                if (btn.url.startsWith("http://") || btn.url.startsWith("https://")) {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(btn.url)))
                }
            }
            "copy_text" -> {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("Bot Data", btn.copyText))
                Toast.makeText(context, if (strings.isRtl) "تم النسخ" else "Copied", Toast.LENGTH_SHORT).show()
            }
            "disabled" -> Unit
            else -> {
                scope.launch {
                    BotPlatformApiClient.sendBotCallback(baseUrl, token, chatId, btn.callbackData, msgId)
                        .onSuccess { reply ->
                            if (reply != null) messages = messages + reply
                            else Toast.makeText(context, "Callback sent", Toast.LENGTH_SHORT).show()
                        }
                        .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                }
            }
        }
    }

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = { navHostController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier.size(36.dp).clip(CircleShape).background(colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.SmartToy, contentDescription = null, tint = colorScheme.onPrimaryContainer, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(botName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("BOT", style = MaterialTheme.typography.labelSmall, color = colorScheme.primary)
                        }
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.navigationBarsPadding().imePadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box {
                        IconButton(onClick = { showCmdMenu = true }, modifier = Modifier.testTag("bot_commands_menu_button")) {
                            Icon(Icons.Outlined.Menu, contentDescription = "Commands", tint = colorScheme.primary)
                        }
                        DropdownMenu(expanded = showCmdMenu, onDismissRequest = { showCmdMenu = false }) {
                            quickCommands.forEach { cmd ->
                                DropdownMenuItem(
                                    text = { Text(cmd) },
                                    onClick = {
                                        showCmdMenu = false
                                        send(cmd)
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text(if (strings.isRtl) "اكتب رسالة أو أمر /..." else "Type message or /command...") },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.weight(1f).testTag("bot_chat_input")
                    )
                    IconButton(
                        onClick = { send(draft) },
                        enabled = draft.isNotBlank() && !sending,
                        modifier = Modifier.testTag("bot_chat_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send, tint = colorScheme.primary)
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = !msg.isBot
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        color = if (isMine) bubblePalette.outgoingStart else bubblePalette.incoming,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Text(
                            text = msg.message,
                            color = if (isMine) bubblePalette.outgoingText else bubblePalette.incomingText,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                    if (!msg.inlineKeyboard.isNullOrEmpty()) {
                        Spacer(Modifier.size(4.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.widthIn(max = 310.dp)) {
                            msg.inlineKeyboard.forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.forEach { btn ->
                                        OutlinedButton(
                                            onClick = { onInlineButtonClick(btn, msg.id) },
                                            enabled = btn.type != "disabled",
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(btn.text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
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
}
