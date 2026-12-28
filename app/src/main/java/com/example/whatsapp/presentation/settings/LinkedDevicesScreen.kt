package com.example.whatsapp.presentation.settings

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
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.presentation.chatscreen.components.formatClockTime
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkedDevicesScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme

    var showLinkDialog by remember { mutableStateOf(false) }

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
                    IconButton(onClick = { navHostController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(strings.linkedDevices, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = colorScheme.surface), shape = RoundedCornerShape(20.dp)) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Outlined.Devices, null, tint = colorScheme.primary, modifier = Modifier.size(48.dp))
                            Button(
                                onClick = { showLinkDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("link_new_device_button")
                            ) {
                                Text(strings.linkNewDevice)
                            }
                            if (snapshot.linkedDevices.any { !it.isCurrent && it.isActive }) {
                                OutlinedButton(
                                    onClick = {
                                        platformViewModel.revokeAllOtherDevices()
                                        Toast.makeText(context, strings.done, Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Outlined.Logout, null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.revokeAllDevices)
                                }
                            }
                        }
                    }
                }

                items(snapshot.linkedDevices, key = { it.id }) { dev ->
                    Surface(color = colorScheme.surface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(if (dev.isActive) colorScheme.primaryContainer else colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (dev.platform.equals("Android", true) || dev.platform.equals("iOS", true)) {
                                        Icons.Outlined.PhoneAndroid
                                    } else Icons.Outlined.Computer,
                                    contentDescription = null,
                                    tint = if (dev.isActive) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.deviceName, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${dev.platform} • ${if (dev.isActive) strings.activeSession else strings.revokedSession} • ${formatClockTime(dev.lastActiveAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (dev.isActive) colorScheme.primary else colorScheme.error
                                )
                                if (dev.pairingCode.isNotBlank() && !dev.isCurrent) {
                                    Text(
                                        text = "Code: ${dev.pairingCode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (!dev.isCurrent && dev.isActive) {
                                TextButton(onClick = { platformViewModel.revokeLinkedDevice(dev.id) }) {
                                    Text(strings.logout, color = colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLinkDialog) {
        var name by remember { mutableStateOf("") }
        var platform by remember { mutableStateOf("Web") }
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            title = { Text(strings.linkNewDevice) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.linkedDevices) },
                        placeholder = { Text("Chrome / MacBook") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Web", "Desktop", "iOS", "Android").forEach { p ->
                            FilterChip(selected = platform == p, onClick = { platform = p }, label = { Text(p) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val linked = platformViewModel.linkNewDevice(name, platform)
                    Toast.makeText(context, "Code: ${linked.pairingCode}", Toast.LENGTH_LONG).show()
                    showLinkDialog = false
                }) { Text(strings.create) }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
