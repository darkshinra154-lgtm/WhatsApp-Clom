package com.example.whatsapp.presentation.broadcasts

import android.widget.Toast
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PostAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.models.BroadcastList
import com.example.whatsapp.presentation.chatscreen.components.formatClockTime
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BroadcastsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme

    var showCreateDialog by remember { mutableStateOf(false) }
    var sendTarget by remember { mutableStateOf<BroadcastList?>(null) }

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
                        modifier = Modifier.testTag("broadcasts_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(
                        text = strings.broadcasts,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
                modifier = Modifier.testTag("new_broadcast_fab")
            ) {
                Icon(Icons.Outlined.PostAdd, contentDescription = strings.newBroadcast)
            }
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
                items(snapshot.broadcasts, key = { it.id }) { bc ->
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Campaign, null, tint = colorScheme.primary)
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bc.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${bc.recipientIds.size} ${strings.recipients}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { platformViewModel.deleteBroadcastList(bc.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, strings.delete, tint = colorScheme.onSurfaceVariant)
                                }
                            }

                            if (bc.history.isNotEmpty()) {
                                bc.history.take(3).forEach { log ->
                                    Surface(
                                        color = colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = log.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "${log.recipientCount} • ${formatClockTime(log.sentAt)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            FilledTonalButton(
                                onClick = { sendTarget = bc },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("broadcast_send_${bc.id}")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.sendBroadcast)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        val selected = remember { mutableStateListOf<String>() }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.newBroadcast) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.broadcastName) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("broadcast_name_input")
                    )
                    snapshot.contacts.forEach { contact ->
                        val checked = selected.contains(contact.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selected.remove(contact.id) else selected.add(contact.id)
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    if (it) selected.add(contact.id) else selected.remove(contact.id)
                                }
                            )
                            Text(contact.name, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank() && selected.isNotEmpty(),
                    onClick = {
                        platformViewModel.createBroadcastList(name, selected.toList())
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_broadcast")
                ) { Text(strings.create) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    sendTarget?.let { bc ->
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { sendTarget = null },
            title = { Text(bc.name) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(strings.messageHint) },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("broadcast_message_input")
                )
            },
            confirmButton = {
                Button(
                    enabled = text.isNotBlank(),
                    onClick = {
                        val count = platformViewModel.sendBroadcastMessage(bc.id, text)
                        Toast.makeText(context, "${strings.broadcastSent} ($count)", Toast.LENGTH_SHORT).show()
                        sendTarget = null
                    },
                    modifier = Modifier.testTag("confirm_send_broadcast")
                ) { Text(strings.send) }
            },
            dismissButton = {
                TextButton(onClick = { sendTarget = null }) { Text(strings.cancel) }
            }
        )
    }
}
