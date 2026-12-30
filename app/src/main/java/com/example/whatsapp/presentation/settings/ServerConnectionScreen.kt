package com.example.whatsapp.presentation.settings

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.whatsapp.data.remote.DigitalChatApiClient
import com.example.whatsapp.data.remote.ServerHealthResult
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerConnectionScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val isArabic = strings.isRtl
    val colorScheme = MaterialTheme.colorScheme
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var serverUrlInput by remember(snapshot.settings.serverUrl) {
        mutableStateOf(snapshot.settings.serverUrl)
    }
    var checking by remember { mutableStateOf(false) }
    var healthResult by remember { mutableStateOf<ServerHealthResult?>(null) }

    var authTab by remember { mutableIntStateOf(0) } // 0 = Sign in, 1 = Register
    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var connectedEmail by remember { mutableStateOf(platformViewModel.getServerUserEmail()) }

    val titleText = if (isArabic) "اتصال خادم Node.js" else "Node.js Server Connection"
    val urlLabel = if (isArabic) "رابط الخادم (https://...)" else "Server URL (https://...)"
    val testLabel = if (isArabic) "اختبار الاتصال" else "Test Connection"
    val saveLabel = if (isArabic) "حفظ الرابط" else "Save URL"
    val syncLabel = if (isArabic) "مزامنة الرسائل مع الخادم" else "Sync messages with server"
    val signedInLabel = if (isArabic) "متصل بالحساب:" else "Signed in as:"
    val signOutLabel = if (isArabic) "تسجيل خروج من الخادم" else "Sign out of server"
    val signInTab = if (isArabic) "تسجيل الدخول" else "Sign In"
    val registerTab = if (isArabic) "إنشاء حساب" else "Register"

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
                        modifier = Modifier.testTag("server_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(
                        text = titleText,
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
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Server URL & health check card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Outlined.Cloud,
                                        contentDescription = titleText,
                                        tint = colorScheme.primary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isArabic) "خادم ديجيتال شات" else "Digital Chat Server",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (isArabic)
                                            "يعمل بجانب Firebase للرسائل والمكالمات والأعمال"
                                        else
                                            "Runs alongside Firebase for sync, calls & business API",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = serverUrlInput,
                                onValueChange = { serverUrlInput = it },
                                label = { Text(urlLabel) },
                                placeholder = { Text(DigitalChatApiClient.DEFAULT_NGROK_FREE_DOMAIN) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("server_url_input")
                            )

                            OutlinedButton(
                                onClick = {
                                    serverUrlInput = DigitalChatApiClient.DEFAULT_NGROK_FREE_DOMAIN
                                    platformViewModel.updateServerUrl(DigitalChatApiClient.DEFAULT_NGROK_FREE_DOMAIN)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("server_ngrok_preset_button")
                            ) {
                                Text(
                                    text = if (isArabic)
                                        "استخدام دومين ngrok المجاني"
                                    else
                                        "Use reserved ngrok free domain"
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        val normalized = DigitalChatApiClient.normalizeAndValidateBaseUrl(serverUrlInput)
                                        if (normalized != null) {
                                            platformViewModel.updateServerUrl(normalized)
                                            serverUrlInput = normalized
                                        } else {
                                            healthResult = ServerHealthResult(
                                                ok = false,
                                                error = if (isArabic) "أدخل رابطًا يبدأ بـ https:// أو http://" else "Enter a valid https:// or http:// URL"
                                            )
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("server_save_url_button")
                                ) {
                                    Text(saveLabel)
                                }

                                Button(
                                    enabled = !checking && serverUrlInput.isNotBlank(),
                                    onClick = {
                                        checking = true
                                        healthResult = null
                                        scope.launch {
                                            val result = DigitalChatApiClient.checkHealth(serverUrlInput)
                                            healthResult = result
                                            checking = false
                                            if (result.ok) {
                                                DigitalChatApiClient.normalizeAndValidateBaseUrl(serverUrlInput)?.let {
                                                    platformViewModel.updateServerUrl(it)
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("server_test_button")
                                ) {
                                    if (checking) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = colorScheme.onPrimary
                                        )
                                    } else {
                                        Text(testLabel)
                                    }
                                }
                            }

                            healthResult?.let { res ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (res.ok) colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    else colorScheme.errorContainer.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (res.ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (res.ok) colorScheme.primary else colorScheme.error
                                        )
                                        Text(
                                            text = if (res.ok) {
                                                if (isArabic) "متصل بنجاح • v${res.version} • ${res.latencyMs}ms"
                                                else "Connected • v${res.version} • ${res.latencyMs}ms"
                                            } else {
                                                res.error.ifBlank { if (isArabic) "تعذر الاتصال" else "Connection failed" }
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = if (res.ok) colorScheme.onPrimaryContainer else colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Outlined.Sync, contentDescription = null, tint = colorScheme.primary)
                                    Text(syncLabel, style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(
                                    checked = snapshot.settings.serverSyncEnabled,
                                    onCheckedChange = { platformViewModel.setServerSyncEnabled(it) },
                                    modifier = Modifier.testTag("server_sync_switch")
                                )
                            }
                        }
                    }
                }

                // Server account authentication card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (connectedEmail.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(signedInLabel, style = MaterialTheme.typography.labelMedium, color = colorScheme.onSurfaceVariant)
                                        Text(connectedEmail, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        platformViewModel.clearServerSession()
                                        connectedEmail = ""
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("server_signout_button")
                                ) {
                                    Icon(Icons.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(signOutLabel)
                                }
                            } else {
                                TabRow(selectedTabIndex = authTab) {
                                    Tab(
                                        selected = authTab == 0,
                                        onClick = { authTab = 0; authError = null },
                                        text = { Text(signInTab) }
                                    )
                                    Tab(
                                        selected = authTab == 1,
                                        onClick = { authTab = 1; authError = null },
                                        text = { Text(registerTab) }
                                    )
                                }
                                if (authTab == 1) {
                                    OutlinedTextField(
                                        value = nameInput,
                                        onValueChange = { nameInput = it },
                                        label = { Text(if (isArabic) "الاسم" else "Name") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                OutlinedTextField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it },
                                    label = { Text(if (isArabic) "البريد الإلكتروني" else "Email") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = passwordInput,
                                    onValueChange = { passwordInput = it },
                                    label = { Text(if (isArabic) "كلمة المرور" else "Password") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                authError?.let {
                                    Text(it, color = colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    enabled = !authLoading && serverUrlInput.isNotBlank() && emailInput.isNotBlank() && passwordInput.length >= 6,
                                    onClick = {
                                        authLoading = true
                                        authError = null
                                        scope.launch {
                                            val result = if (authTab == 0) {
                                                DigitalChatApiClient.login(serverUrlInput, emailInput, passwordInput)
                                            } else {
                                                DigitalChatApiClient.register(serverUrlInput, nameInput, emailInput, passwordInput)
                                            }
                                            authLoading = false
                                            result.onSuccess { session ->
                                                platformViewModel.saveServerSession(session.token, session.email)
                                                connectedEmail = session.email
                                                passwordInput = ""
                                            }.onFailure { err ->
                                                authError = err.localizedMessage ?: "Auth failed"
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("server_auth_submit_button")
                                ) {
                                    if (authLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = colorScheme.onPrimary
                                        )
                                    } else {
                                        Text(if (authTab == 0) signInTab else registerTab)
                                    }
                                }
                            }
                        }
                    }
                }

                // Deployment guidance card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = colorScheme.primary)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (isArabic) "طريقة تشغيل الخادم" else "How to run the backend",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isArabic)
                                        "خادم Node.js داخل مجلد /backend يدعم الآن نفق ngrok المجاني تلقائياً. ضع التوكن الخاص بك في ملف backend/.env تحت المتغير NGROK_AUTHTOKEN وشغّل npm start ليفتح الدومين مباشرة، ويرسل التطبيق ترويسة ngrok-skip-browser-warning تلقائياً."
                                    else
                                        "The Node.js backend in /backend now starts an optional ngrok free-domain tunnel automatically. Add your private NGROK_AUTHTOKEN in backend/.env and run npm start. The app automatically sends the ngrok-skip-browser-warning header on REST and SSE calls.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
