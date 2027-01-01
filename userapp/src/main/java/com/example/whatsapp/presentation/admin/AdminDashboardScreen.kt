package com.example.whatsapp.presentation.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
fun AdminDashboardScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme
    var selectedTab by remember { mutableIntStateOf(0) }

    val totalMessages = remember(snapshot.messages) { snapshot.messages.values.sumOf { it.size } }
    val storageKb = remember(snapshot) { platformViewModel.getStorageBytes() / 1024.0 }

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
                    Text(strings.adminDashboard, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(strings.analytics) })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("${strings.reportsQueue} (${snapshot.reports.size})") })
                    Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text(strings.auditLog) })
                }

                when (selectedTab) {
                    0 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            val metrics = listOf(
                                strings.navChats to snapshot.chats.size.toString(),
                                "Messages" to totalMessages.toString(),
                                strings.contacts to snapshot.contacts.size.toString(),
                                strings.filterGroups to snapshot.groups.size.toString(),
                                strings.communitiesTitle to snapshot.communities.size.toString(),
                                strings.channels to snapshot.channels.size.toString(),
                                strings.catalog to snapshot.catalog.size.toString(),
                                strings.orders to snapshot.orders.size.toString(),
                                strings.linkedDevices to snapshot.linkedDevices.count { it.isActive }.toString(),
                                strings.storageAndData to "${"%.1f".format(storageKb)} KB"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                metrics.chunked(2).forEach { pair ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        pair.forEach { (label, value) ->
                                            Card(
                                                colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                                                shape = RoundedCornerShape(18.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(modifier = Modifier.padding(16.dp)) {
                                                    Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = colorScheme.primary)
                                                    Text(label, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Card(colors = CardDefaults.cardColors(containerColor = colorScheme.surface), shape = RoundedCornerShape(18.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(strings.maintenanceMode, fontWeight = FontWeight.Bold)
                                        Text("v${snapshot.adminSettings.appVersion}", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = snapshot.adminSettings.maintenanceMode,
                                        onCheckedChange = { enabled ->
                                            platformViewModel.updateAdminSettings { it.copy(maintenanceMode = enabled) }
                                        },
                                        modifier = Modifier.testTag("admin_maintenance_switch")
                                    )
                                }
                            }
                        }
                    }

                    1 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (snapshot.reports.isEmpty()) {
                            item {
                                Text(strings.noReports, color = colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                            }
                        } else {
                            items(snapshot.reports, key = { it.id }) { rep ->
                                Card(colors = CardDefaults.cardColors(containerColor = colorScheme.surface), shape = RoundedCornerShape(16.dp)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${rep.targetType}: ${rep.targetId}", fontWeight = FontWeight.Bold)
                                            Surface(color = colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                                                Text(rep.status, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                            }
                                        }
                                        Text(rep.reason, style = MaterialTheme.typography.bodyMedium)
                                        Text(formatClockTime(rep.createdAt), style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(onClick = { platformViewModel.updateReportStatus(rep.id, "RESOLVED") }, modifier = Modifier.weight(1f)) {
                                                Text(strings.resolve)
                                            }
                                            OutlinedButton(onClick = { platformViewModel.updateReportStatus(rep.id, "DISMISSED") }, modifier = Modifier.weight(1f)) {
                                                Text(strings.dismiss)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(snapshot.auditLogs, key = { it.id }) { log ->
                            Surface(color = colorScheme.surface, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(log.action, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                        Text("${log.actor} • ${log.target}", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                                    }
                                    Text(formatClockTime(log.timestamp), style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
