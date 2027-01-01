package com.example.digitalchat.owner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.digitalchat.owner.data.AuditItem
import com.example.digitalchat.owner.data.BackupEntry
import com.example.digitalchat.owner.data.LiveEvent
import com.example.digitalchat.owner.data.ManagedBot
import com.example.digitalchat.owner.data.ManagedChannel
import com.example.digitalchat.owner.data.ManagedChat
import com.example.digitalchat.owner.data.ManagedGroup
import com.example.digitalchat.owner.data.ManagedReport
import com.example.digitalchat.owner.data.ManagedUser
import com.example.digitalchat.owner.data.OwnerApiClient
import com.example.digitalchat.owner.data.OwnerChatMessage
import com.example.digitalchat.owner.data.OwnerOverview
import com.example.digitalchat.owner.data.OwnerSession
import kotlinx.coroutines.launch

@Composable
fun OwnerLoginScreen(onAuthenticated: (OwnerSession) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var serverUrl by remember { mutableStateOf(OwnerApiClient.DEFAULT_SERVER_URL) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var ownerPasscode by remember { mutableStateOf("") }
    var pendingSession by remember { mutableStateOf<OwnerSession?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    Box(
        modifier = Modifier.fillMaxSize().background(cs.background).statusBarsPadding().navigationBarsPadding().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = cs.surface),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape).background(cs.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, tint = cs.primary, modifier = Modifier.size(28.dp))
                    }
                    Column {
                        Text("لوحة المالك — Digital Chat", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("تحكم شامل ومراقبة حية", style = MaterialTheme.typography.labelMedium, color = cs.primary)
                    }
                }

                if (pendingSession == null) {
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("رابط الخادم (ngrok أو محلي)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("owner_server_url_input")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("بريد المالك") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("owner_email_input")
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("كلمة المرور") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("owner_password_input")
                    )
                    if (error.isNotBlank()) Text(error, color = cs.error, style = MaterialTheme.typography.bodySmall)
                    Button(
                        enabled = !loading && email.isNotBlank() && password.isNotBlank(),
                        onClick = {
                            scope.launch {
                                loading = true
                                error = ""
                                OwnerApiClient.login(serverUrl, email, password)
                                    .onSuccess { session ->
                                        if (session.role == "OWNER" || session.role == "ADMIN") {
                                            onAuthenticated(session)
                                        } else {
                                            pendingSession = session
                                        }
                                    }
                                    .onFailure { error = it.localizedMessage ?: "فشل تسجيل الدخول" }
                                loading = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("owner_login_button")
                    ) {
                        Text(if (loading) "جارٍ التحقق..." else "دخول المالك")
                    }
                } else {
                    Text(
                        "هذا الحساب ليس مالكاً بعد. أدخل رمز تهيئة المالك الأول (8 أحرف على الأقل) لتفعيل الصلاحية لمرة واحدة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = ownerPasscode,
                        onValueChange = { ownerPasscode = it },
                        label = { Text("رمز المالك") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (error.isNotBlank()) Text(error, color = cs.error, style = MaterialTheme.typography.bodySmall)
                    Button(
                        enabled = !loading && ownerPasscode.length >= 8,
                        onClick = {
                            scope.launch {
                                loading = true
                                error = ""
                                OwnerApiClient.claimOwnerRole(pendingSession!!, ownerPasscode)
                                    .onSuccess { onAuthenticated(it) }
                                    .onFailure { error = it.localizedMessage ?: "رفض الصلاحية" }
                                loading = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("تفعيل صلاحية المالك") }
                    TextButton(onClick = { pendingSession = null }) { Text("رجوع") }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDashboardApp(session: OwnerSession, onSignOut: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    var tab by remember { mutableIntStateOf(0) }
    var sseLive by remember { mutableStateOf(false) }
    var overview by remember { mutableStateOf(OwnerOverview()) }
    var audits by remember { mutableStateOf<List<AuditItem>>(emptyList()) }
    val liveEvents = remember { mutableStateListOf<LiveEvent>() }
    var users by remember { mutableStateOf<List<ManagedUser>>(emptyList()) }
    var chats by remember { mutableStateOf<List<ManagedChat>>(emptyList()) }
    var bots by remember { mutableStateOf<List<ManagedBot>>(emptyList()) }
    var groups by remember { mutableStateOf<List<ManagedGroup>>(emptyList()) }
    var channels by remember { mutableStateOf<List<ManagedChannel>>(emptyList()) }
    var reports by remember { mutableStateOf<List<ManagedReport>>(emptyList()) }
    var backups by remember { mutableStateOf<List<BackupEntry>>(emptyList()) }

    var activeChat by remember { mutableStateOf<ManagedChat?>(null) }
    var activeChatMsgs by remember { mutableStateOf<List<OwnerChatMessage>>(emptyList()) }
    var editingUser by remember { mutableStateOf<ManagedUser?>(null) }
    var statusBanner by remember { mutableStateOf("") }

    fun refreshAll() {
        scope.launch {
            OwnerApiClient.fetchOverview(session).onSuccess { (ov, au) -> overview = ov; audits = au }
                .onFailure { statusBanner = it.message ?: "خطأ في التحديث" }
            OwnerApiClient.fetchUsers(session).onSuccess { users = it }
            OwnerApiClient.fetchChats(session).onSuccess { chats = it }
            OwnerApiClient.fetchBots(session).onSuccess { bots = it }
            OwnerApiClient.fetchGroups(session).onSuccess { groups = it }
            OwnerApiClient.fetchChannels(session).onSuccess { channels = it }
            OwnerApiClient.fetchReports(session).onSuccess { reports = it }
            OwnerApiClient.fetchBackups(session).onSuccess { backups = it }
        }
    }

    LaunchedEffect(session.token) {
        refreshAll()
        OwnerApiClient.streamLiveEvents(
            s = session,
            onConnected = { sseLive = it },
            onEvent = { ev ->
                liveEvents.add(0, ev)
                if (liveEvents.size > 60) liveEvents.removeAt(liveEvents.lastIndex)
            }
        )
    }

    if (activeChat != null) {
        val chat = activeChat!!
        var msgText by remember { mutableStateOf("") }
        LaunchedEffect(chat.chatId) {
            OwnerApiClient.fetchChatMessages(session, chat.chatId).onSuccess { activeChatMsgs = it }
        }
        Scaffold(
            containerColor = cs.background,
            topBar = {
                TopAppBar(
                    modifier = Modifier.statusBarsPadding(),
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surface),
                    navigationIcon = {
                        IconButton(onClick = { activeChat = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                    },
                    title = {
                        Column {
                            Text(chat.name.ifBlank { chat.chatId }, fontWeight = FontWeight.Bold, maxLines = 1)
                            Text("معاينة وتحكم المالك • ${chat.type}", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                        }
                    }
                )
            },
            bottomBar = {
                Surface(color = cs.surface, modifier = Modifier.navigationBarsPadding().imePadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = msgText,
                            onValueChange = { msgText = it },
                            placeholder = { Text("أرسل رسالة كمالك...") },
                            singleLine = true,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            enabled = msgText.isNotBlank(),
                            onClick = {
                                val text = msgText.trim()
                                msgText = ""
                                scope.launch {
                                    OwnerApiClient.sendOwnerMessage(session, chat.chatId, text).onSuccess {
                                        OwnerApiClient.fetchChatMessages(session, chat.chatId).onSuccess { activeChatMsgs = it }
                                    }
                                }
                            }
                        ) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "إرسال", tint = cs.primary) }
                    }
                }
            }
        ) { pad ->
            LazyColumn(modifier = Modifier.fillMaxSize().padding(pad), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(activeChatMsgs, key = { it.id }) { m ->
                    Surface(
                        color = if (m.isOwnerAction) cs.primaryContainer else cs.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = m.senderName + if (m.isBot) " [BOT]" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (m.isOwnerAction) cs.primary else cs.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(m.message, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        return
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.statusBarsPadding(),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surface),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("DC Owner", fontWeight = FontWeight.Bold, color = cs.primary)
                        Surface(
                            color = if (sseLive) cs.secondaryContainer else cs.surfaceVariant,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                if (sseLive) "● بث حي" else "○ غير متصل",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sseLive) cs.secondary else cs.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { refreshAll() }) { Icon(Icons.Outlined.Refresh, contentDescription = "تحديث") }
                    IconButton(onClick = onSignOut) { Icon(Icons.Outlined.Logout, contentDescription = "خروج") }
                }
            )
        },
        bottomBar = {
            Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                HorizontalDivider(thickness = 0.5.dp, color = cs.outlineVariant)
                NavigationBar(containerColor = cs.surface, tonalElevation = 0.dp, windowInsets = WindowInsets(0, 0, 0, 0)) {
                    NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Outlined.Dashboard, null) }, label = { Text("مباشر", maxLines = 1) })
                    NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Outlined.People, null) }, label = { Text("المستخدمون", maxLines = 1) })
                    NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Outlined.Chat, null) }, label = { Text("المحادثات", maxLines = 1) })
                    NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Outlined.SmartToy, null) }, label = { Text("التحكم", maxLines = 1) })
                    NavigationBarItem(selected = tab == 4, onClick = { tab = 4 }, icon = { Icon(Icons.Outlined.Settings, null) }, label = { Text("النظام", maxLines = 1) })
                }
            }
        }
    ) { pad ->
        Box(modifier = Modifier.fillMaxSize().padding(pad)) {
            when (tab) {
                0 -> {
                    val cards = listOf(
                        "المستخدمون" to "${overview.totalUsers}",
                        "متصل الآن" to "${overview.onlineUsers}",
                        "المحادثات" to "${overview.totalChats}",
                        "المجموعات" to "${overview.totalGroups}",
                        "البوتات النشطة" to "${overview.runningBots}",
                        "البلاغات" to "${overview.openReports}"
                    )
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (statusBanner.isNotBlank()) {
                            item { Text(statusBanner, color = cs.error, style = MaterialTheme.typography.bodySmall) }
                        }
                        item {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                modifier = Modifier.height(250.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(cards) { (label, value) ->
                                    Card(colors = CardDefaults.cardColors(containerColor = cs.surface)) {
                                        Column(modifier = Modifier.padding(14.dp)) {
                                            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = cs.primary)
                                            Text(label, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                        item { Text("التدفق الحي (Live Stream)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                        if (liveEvents.isEmpty()) {
                            item { Text("في انتظار الأحداث المباشرة من userapp...", color = cs.onSurfaceVariant) }
                        } else {
                            items(liveEvents, key = { it.id }) { ev ->
                                Card(colors = CardDefaults.cardColors(containerColor = cs.surfaceVariant)) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(ev.event, fontWeight = FontWeight.Bold, color = cs.secondary, style = MaterialTheme.typography.labelMedium)
                                        Text(ev.summary, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(users, key = { it.id }) { u ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = cs.surface),
                                modifier = Modifier.fillMaxWidth().clickable { editingUser = u }
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(10.dp).clip(CircleShape).background(if (u.isOnline) cs.secondary else cs.onSurfaceVariant.copy(alpha = 0.4f))
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.name, fontWeight = FontWeight.Bold)
                                        Text("${u.email} • ${u.role} • ${u.status}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    }
                                    Text("تعديل", color = cs.primary, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(chats, key = { it.chatId }) { c ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = cs.surface),
                                modifier = Modifier.fillMaxWidth().clickable { activeChat = c }
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(c.name.ifBlank { c.chatId }, fontWeight = FontWeight.Bold)
                                        Text("${c.type} (${c.participantCount})", style = MaterialTheme.typography.labelSmall, color = cs.primary)
                                    }
                                    Text(c.lastMessage.ifBlank { "بدون رسائل" }, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
                                }
                            }
                        }
                    }
                }
                3 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item { Text("البوتات (${bots.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
                        items(bots, key = { it.id }) { b ->
                            Card(colors = CardDefaults.cardColors(containerColor = cs.surface)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("${b.name} (@${b.username})", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        if (b.isVerified) Icon(Icons.Outlined.Verified, null, tint = cs.secondary, modifier = Modifier.size(16.dp))
                                        Text(b.status, style = MaterialTheme.typography.labelSmall, color = cs.primary)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(onClick = {
                                            scope.launch {
                                                OwnerApiClient.updateBot(session, b.id, status = if (b.status == "SUSPENDED") "RUNNING" else "SUSPENDED")
                                                    .onSuccess { refreshAll() }
                                            }
                                        }) { Text(if (b.status == "SUSPENDED") "تفعيل" else "إيقاف") }
                                        OutlinedButton(onClick = {
                                            scope.launch {
                                                OwnerApiClient.updateBot(session, b.id, isVerified = !b.isVerified)
                                                    .onSuccess { refreshAll() }
                                            }
                                        }) { Text(if (b.isVerified) "إلغاء توثيق" else "توثيق") }
                                    }
                                }
                            }
                        }
                        item { Text("المجموعات (${groups.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
                        items(groups, key = { it.id }) { g ->
                            Card(colors = CardDefaults.cardColors(containerColor = cs.surface)) {
                                Row(modifier = Modifier.padding(12.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(g.name, fontWeight = FontWeight.Bold)
                                        Text("بطء: ${g.slowModeSeconds}ث • مجمّدة: ${g.isFrozen}", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                                    }
                                    OutlinedButton(onClick = {
                                        scope.launch {
                                            OwnerApiClient.updateGroup(session, g.id, g.slowModeSeconds, !g.isFrozen).onSuccess { refreshAll() }
                                        }
                                    }) { Text(if (g.isFrozen) "فك" else "تجميد") }
                                }
                            }
                        }
                        item { Text("القنوات (${channels.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
                        items(channels, key = { it.id }) { ch ->
                            Card(colors = CardDefaults.cardColors(containerColor = cs.surface)) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Groups, null, tint = cs.secondary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("${ch.name} (${ch.category})", modifier = Modifier.weight(1f))
                                    Text(if (ch.isVerified) "موثّقة" else "عادية", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        item { Text("البلاغات (${reports.size})", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium) }
                        items(reports, key = { it.id }) { r ->
                            Card(colors = CardDefaults.cardColors(containerColor = cs.surface)) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("${r.targetType}: ${r.targetId} — ${r.status}", fontWeight = FontWeight.Bold)
                                    Text(r.reason, style = MaterialTheme.typography.bodySmall)
                                    if (r.status != "RESOLVED") {
                                        TextButton(onClick = {
                                            scope.launch { OwnerApiClient.resolveReport(session, r.id, "RESOLVED").onSuccess { refreshAll() } }
                                        }) { Text("تم الحل") }
                                    }
                                }
                            }
                        }
                    }
                }
                4 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = cs.surface)) {
                                Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("وضع الصيانة", fontWeight = FontWeight.Bold)
                                        Text("إيقاف مؤقت لتطبيق المستخدمين", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    }
                                    Switch(checked = overview.maintenanceMode, onCheckedChange = { en ->
                                        scope.launch { OwnerApiClient.setMaintenanceMode(session, en).onSuccess { refreshAll() } }
                                    })
                                }
                            }
                        }
                        item {
                            Button(
                                onClick = {
                                    scope.launch {
                                        OwnerApiClient.createBackup(session).onSuccess {
                                            statusBanner = "تم إنشاء النسخة: ${it.backupId}"
                                            refreshAll()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.Backup, null)
                                Spacer(Modifier.width(8.dp))
                                Text("أخذ نسخة احتياطية JSON الآن")
                            }
                        }
                        item { Text("النسخ الاحتياطية (${backups.size})", fontWeight = FontWeight.Bold) }
                        items(backups.take(6), key = { it.backupId }) { b ->
                            Text("${b.backupId} • ${b.sizeBytes / 1024} KB", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                        }
                        item { Text("سجل التدقيق الإداري (Audit Log)", fontWeight = FontWeight.Bold) }
                        items(audits.take(15), key = { it.id }) { a ->
                            Text("${a.action} → ${a.target}", fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    editingUser?.let { u ->
        var newName by remember { mutableStateOf(u.name) }
        var banned by remember { mutableStateOf(u.status == "BANNED") }
        AlertDialog(
            onDismissRequest = { editingUser = null },
            title = { Text("تعديل المستخدم: ${u.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("الاسم") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("حظر الحساب")
                        Switch(checked = banned, onCheckedChange = { banned = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        OwnerApiClient.updateUser(session, u.id, newName, if (banned) "BANNED" else "ACTIVE", u.role)
                            .onSuccess {
                                editingUser = null
                                refreshAll()
                            }
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { editingUser = null }) { Text("إلغاء") } }
        )
    }
}
