package com.example.whatsapp.presentation.bots

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.Webhook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.whatsapp.data.remote.BotLogEntry
import com.example.whatsapp.data.remote.BotPlatformApiClient
import com.example.whatsapp.data.remote.BotSummary
import com.example.whatsapp.data.remote.DigitalChatApiClient
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BotManagerScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val colorScheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snapshot by platformViewModel.snapshot.collectAsState()

    val baseUrl = snapshot.settings.serverUrl.ifBlank { DigitalChatApiClient.DEFAULT_NGROK_FREE_DOMAIN }
    val token = remember { platformViewModel.getServerAuthToken() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var myBots by remember { mutableStateOf<List<BotSummary>>(emptyList()) }
    var storeBots by remember { mutableStateOf<List<BotSummary>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }

    var showCreateDialog by remember { mutableStateOf(false) }
    var revealToken by remember { mutableStateOf<Pair<String, String>?>(null) } // botName to plainToken
    var webhookTargetBot by remember { mutableStateOf<BotSummary?>(null) }
    var logsTargetBot by remember { mutableStateOf<BotSummary?>(null) }
    var logsList by remember { mutableStateOf<List<BotLogEntry>>(emptyList()) }
    var deleteTargetBot by remember { mutableStateOf<BotSummary?>(null) }

    fun refresh() {
        if (token.isBlank()) {
            errorMsg = if (strings.isRtl) "سجّل الدخول إلى الخادم أولاً من إعدادات الاتصال" else "Connect and sign in to server first"
            return
        }
        scope.launch {
            loading = true
            errorMsg = ""
            BotPlatformApiClient.listMyBots(baseUrl, token)
                .onSuccess { myBots = it }
                .onFailure { errorMsg = it.localizedMessage ?: "Failed to load bots" }
            BotPlatformApiClient.listStoreBots(baseUrl, token)
                .onSuccess { storeBots = it }
            loading = false
        }
    }

    LaunchedEffect(token, baseUrl) {
        if (token.isNotBlank()) refresh()
    }

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = { navHostController.popBackStack() }, modifier = Modifier.testTag("bots_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (strings.isRtl) "منصة البوتات" else "Bot Platform",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "@botfather_dc • SDK & Webhooks",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.primary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { refresh() }, modifier = Modifier.testTag("bots_refresh_button")) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
                modifier = Modifier.testTag("create_bot_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = if (strings.isRtl) "إنشاء بوت" else "Create Bot")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(if (strings.isRtl) "بوتاتي (${myBots.size})" else "My Bots (${myBots.size})", maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(if (strings.isRtl) "متجر البوتات" else "Store", maxLines = 1) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("BotFather", maxLines = 1) }
                )
            }

            if (token.isBlank()) {
                Card(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            if (strings.isRtl) "الاتصال بالخادم مطلوب لإدارة البوتات" else "Server sign-in required for Bot Platform",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (strings.isRtl) "اتصل بخادم Node.js (أو ngrok) وسجّل الدخول لتشغيل BotFather وإنشاء البوتات وإصدار التوكنات."
                            else "Connect to your Node.js server (or ngrok URL) to use BotFather and manage bots.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { navHostController.navigate(Routes.ServerConnectionScreen.route) },
                            modifier = Modifier.testTag("bots_connect_server_button")
                        ) {
                            Text(if (strings.isRtl) "إعداد الاتصال بالخادم" else "Open Server Settings")
                        }
                    }
                }
            } else if (selectedTab == 2) {
                Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(64.dp).clip(CircleShape).background(colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.SmartToy, contentDescription = null, tint = colorScheme.primary, modifier = Modifier.size(34.dp))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Digital Bot Manager", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Icon(Icons.Outlined.Verified, contentDescription = "Verified", tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                            }
                            Text(
                                if (strings.isRtl) "تحكم ببوتاتك عبر المحادثة والأزرار التفاعلية: /newbot و/mybots و/stats و/cancel."
                                else "Manage your bots conversationally with inline buttons: /newbot, /mybots, /stats.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { navHostController.navigate(Routes.BotChatScreen.createRoute("system_botfather", "Digital Bot Manager")) },
                                modifier = Modifier.fillMaxWidth().testTag("open_botfather_chat_button")
                            ) {
                                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (strings.isRtl) "فتح محادثة BotFather" else "Open BotFather Chat")
                            }
                        }
                    }
                }
            } else {
                val list = if (selectedTab == 0) myBots else storeBots
                if (loading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (errorMsg.isNotBlank()) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(errorMsg, color = colorScheme.error)
                            Button(onClick = { refresh() }) { Text(if (strings.isRtl) "إعادة المحاولة" else "Retry") }
                        }
                    }
                } else if (list.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.SmartToy, contentDescription = null, modifier = Modifier.size(48.dp), tint = colorScheme.onSurfaceVariant)
                            Text(
                                if (selectedTab == 0) (if (strings.isRtl) "لا تملك أي بوتات بعد" else "No bots yet")
                                else (if (strings.isRtl) "لا توجد بوتات عامة متاحة حالياً" else "No public bots published yet"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (selectedTab == 0) {
                                Button(onClick = { showCreateDialog = true }) {
                                    Text(if (strings.isRtl) "إنشاء أول بوت" else "Create First Bot")
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(list, key = { it.id }) { bot ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Box(
                                            modifier = Modifier.size(44.dp).clip(CircleShape).background(colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Outlined.SmartToy, contentDescription = null, tint = colorScheme.onPrimaryContainer)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(bot.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                if (bot.isVerified) Icon(Icons.Outlined.Verified, contentDescription = null, tint = colorScheme.primary, modifier = Modifier.size(16.dp))
                                            }
                                            Text("@${bot.username} • ${bot.privacyMode}", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                                        }
                                        Surface(
                                            color = if (bot.status == "RUNNING") colorScheme.primaryContainer else colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = bot.status,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (bot.status == "RUNNING") colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (bot.description.isNotBlank()) {
                                        Text(bot.description, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant, maxLines = 2)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        OutlinedButton(
                                            onClick = { navHostController.navigate(Routes.BotChatScreen.createRoute(bot.id, bot.name)) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Text(if (strings.isRtl) "فتح" else "Open")
                                        }
                                        if (selectedTab == 0) {
                                            IconButton(onClick = {
                                                scope.launch {
                                                    BotPlatformApiClient.toggleBotPause(baseUrl, token, bot.id, bot.status == "RUNNING")
                                                        .onSuccess { refresh() }
                                                        .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                                                }
                                            }) {
                                                Icon(
                                                    if (bot.status == "RUNNING") Icons.Outlined.PauseCircle else Icons.Outlined.PlayCircle,
                                                    contentDescription = "Pause/Resume"
                                                )
                                            }
                                            IconButton(onClick = {
                                                scope.launch {
                                                    BotPlatformApiClient.listBotTokens(baseUrl, token, bot.id)
                                                        .onSuccess { tokens ->
                                                            val active = tokens.firstOrNull { it.revokedAt == null }
                                                            if (active != null) {
                                                                BotPlatformApiClient.rotateBotToken(baseUrl, token, bot.id, active.id)
                                                                    .onSuccess { newTok -> revealToken = bot.name to newTok }
                                                                    .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                                                            }
                                                        }
                                                }
                                            }) {
                                                Icon(Icons.Outlined.Key, contentDescription = "Rotate Token")
                                            }
                                            IconButton(onClick = { webhookTargetBot = bot }) {
                                                Icon(Icons.Outlined.Webhook, contentDescription = "Webhook")
                                            }
                                            IconButton(onClick = {
                                                logsTargetBot = bot
                                                scope.launch {
                                                    BotPlatformApiClient.getBotLogs(baseUrl, token, bot.id)
                                                        .onSuccess { logsList = it }
                                                }
                                            }) {
                                                Icon(Icons.Outlined.SmartToy, contentDescription = "Logs")
                                            }
                                            IconButton(onClick = { deleteTargetBot = bot }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = colorScheme.error)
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

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var username by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var allowGroups by remember { mutableStateOf(true) }
        var isPublic by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(if (strings.isRtl) "إنشاء بوت جديد" else "Create New Bot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (strings.isRtl) "اسم العرض" else "Display Name") }, singleLine = true)
                    OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("username_bot") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text(if (strings.isRtl) "الوصف" else "Description") }, maxLines = 2)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = allowGroups, onCheckedChange = { allowGroups = it })
                        Text(if (strings.isRtl) "السماح بالإضافة للمجموعات" else "Allow joining groups")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isPublic, onCheckedChange = { isPublic = it })
                        Text(if (strings.isRtl) "نشر في متجر البوتات" else "Publish in Bot Store")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        BotPlatformApiClient.createBot(baseUrl, token, name, username, desc, "UTILITY", "COMMANDS_ONLY", allowGroups, isPublic)
                            .onSuccess { res ->
                                showCreateDialog = false
                                revealToken = res.bot.name to res.token
                                refresh()
                            }
                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                    }
                }, modifier = Modifier.testTag("confirm_create_bot_button")) { Text(if (strings.isRtl) "إنشاء" else "Create") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel) } }
        )
    }

    revealToken?.let { (botName, plainToken) ->
        AlertDialog(
            onDismissRequest = { revealToken = null },
            title = { Text(if (strings.isRtl) "توكن البوت: $botName" else "Bot Token: $botName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (strings.isRtl) "يُعرض هذا التوكن مرة واحدة فقط — احفظه في ملف .env ولا تشاركه مع أي شخص."
                        else "Shown once only — store safely in .env and never share publicly.",
                        color = colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Surface(color = colorScheme.surfaceVariant, shape = RoundedCornerShape(10.dp)) {
                        Text(
                            plainToken,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Bot Token", plainToken))
                    Toast.makeText(context, if (strings.isRtl) "تم نسخ التوكن" else "Token copied", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.copy)
                }
            },
            dismissButton = { TextButton(onClick = { revealToken = null }) { Text(if (strings.isRtl) "إغلاق" else "Close") } }
        )
    }

    webhookTargetBot?.let { bot ->
        var url by remember { mutableStateOf("") }
        var secret by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { webhookTargetBot = null },
            title = { Text("Webhook • @${bot.username}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("https://your-domain/webhook") }, singleLine = true)
                    OutlinedTextField(value = secret, onValueChange = { secret = it }, label = { Text("Webhook Secret (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        BotPlatformApiClient.setWebhook(baseUrl, token, bot.id, url, secret)
                            .onSuccess {
                                webhookTargetBot = null
                                Toast.makeText(context, "Webhook saved", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_LONG).show() }
                    }
                }) { Text(if (strings.isRtl) "حفظ" else "Save") }
            },
            dismissButton = { TextButton(onClick = { webhookTargetBot = null }) { Text(strings.cancel) } }
        )
    }

    logsTargetBot?.let { bot ->
        AlertDialog(
            onDismissRequest = { logsTargetBot = null },
            title = { Text("Logs • @${bot.username}") },
            text = {
                if (logsList.isEmpty()) Text(if (strings.isRtl) "لا توجد سجلات بعد" else "No logs recorded yet")
                else Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    logsList.take(12).forEach { log ->
                        Text("[${log.level}] ${log.message}", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { logsTargetBot = null }) { Text(if (strings.isRtl) "إغلاق" else "Close") } }
        )
    }

    deleteTargetBot?.let { bot ->
        AlertDialog(
            onDismissRequest = { deleteTargetBot = null },
            title = { Text(if (strings.isRtl) "حذف البوت نهائياً؟" else "Delete Bot?") },
            text = { Text("@${bot.username} — ${if (strings.isRtl) "سيتم إبطال جميع التوكنات وحذف البوت." else "All tokens will be revoked immediately."}") },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        BotPlatformApiClient.deleteBot(baseUrl, token, bot.id)
                            .onSuccess {
                                deleteTargetBot = null
                                refresh()
                            }
                            .onFailure { Toast.makeText(context, it.message, Toast.LENGTH_SHORT).show() }
                    }
                }) { Text(if (strings.isRtl) "حذف" else "Delete") }
            },
            dismissButton = { TextButton(onClick = { deleteTargetBot = null }) { Text(strings.cancel) } }
        )
    }
}
