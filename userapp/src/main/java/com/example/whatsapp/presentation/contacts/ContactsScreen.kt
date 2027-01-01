package com.example.whatsapp.presentation.contacts

import android.content.Intent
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
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.models.ContactEntity
import com.example.whatsapp.presentation.components.AnimatedEmptyStateCard
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsScreen(
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val colorScheme = MaterialTheme.colorScheme

    var query by remember { mutableStateOf("") }
    var favoritesOnly by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<ContactEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val favoriteCount = remember(snapshot.contacts) { snapshot.contacts.count { it.isFavorite } }

    val filtered = remember(snapshot.contacts, query, favoritesOnly) {
        snapshot.contacts.filter { c ->
            (!favoritesOnly || c.isFavorite) && (
                query.isBlank() ||
                    c.name.contains(query, ignoreCase = true) ||
                    c.username.contains(query, ignoreCase = true) ||
                    c.phone.contains(query, ignoreCase = true)
                )
        }.sortedWith(compareByDescending<ContactEntity> { it.isFavorite }.thenBy { it.name.lowercase() })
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
                        modifier = Modifier.testTag("contacts_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.back)
                    }
                },
                title = {
                    Text(
                        text = "${strings.contacts} (${snapshot.contacts.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, "Connect with me on Digital Chat!")
                            }
                            context.startActivity(Intent.createChooser(share, strings.inviteFriend))
                        },
                        modifier = Modifier.testTag("contacts_share_profile")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = strings.share)
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingContact = null
                    showAddDialog = true
                },
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
                modifier = Modifier.testTag("add_contact_fab")
            ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = strings.addContact)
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = strings.search) },
                    trailingIcon = {
                        if (query.isNotBlank()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Outlined.Close, contentDescription = strings.cancel)
                            }
                        }
                    },
                    placeholder = { Text(strings.search) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("contacts_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !favoritesOnly,
                        onClick = { favoritesOnly = false },
                        label = { Text("${strings.filterAll} (${snapshot.contacts.size})") },
                        modifier = Modifier.testTag("contacts_filter_all")
                    )
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = true },
                        label = { Text("${strings.favorites} ($favoriteCount)") },
                        modifier = Modifier.testTag("contacts_filter_favorites")
                    )
                }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AnimatedEmptyStateCard(
                            title = if (snapshot.contacts.isEmpty()) {
                                if (strings.isRtl) "أضف أول جهة اتصال" else "Add your first contact"
                            } else {
                                if (strings.isRtl) "لا توجد نتائج مطابقة" else "No matching contacts"
                            },
                            subtitle = if (snapshot.contacts.isEmpty()) {
                                if (strings.isRtl) {
                                    "ابدأ بإضافة أصدقائك للتواصل عبر الرسائل والمكالمات الصوتية والمرئية."
                                } else {
                                    "Add people to start chatting, voice calling, and video calling."
                                }
                            } else {
                                if (strings.isRtl) "جرّب تغيير البحث أو إظهار جميع الجهات." else "Try clearing your search or showing all contacts."
                            },
                            icon = Icons.Outlined.PeopleOutline,
                            actionLabel = if (snapshot.contacts.isEmpty()) strings.addContact else null,
                            actionTag = "contacts_empty_add_button",
                            onAction = if (snapshot.contacts.isEmpty()) {
                                {
                                    editingContact = null
                                    showAddDialog = true
                                }
                            } else null
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp, top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { contact ->
                            val isBlocked = snapshot.blocked.any { it.id == contact.id }
                            var showRowMenu by remember(contact.id) { mutableStateOf(false) }

                            Surface(
                                color = colorScheme.surface,
                                shape = RoundedCornerShape(18.dp),
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        platformViewModel.ensureChatExists(contact.id, contact.name)
                                        navHostController.navigate(Routes.ChatScreen.createRoute(contact.id)) {
                                            launchSingleTop = true
                                        }
                                    }
                                    .testTag("contact_row_${contact.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = contact.name.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = colorScheme.onPrimaryContainer
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sub = listOfNotNull(
                                            contact.username.takeIf { it.isNotBlank() },
                                            contact.phone.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        if (sub.isNotBlank()) {
                                            Text(
                                                text = sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (contact.bio.isNotBlank()) {
                                            Text(
                                                text = contact.bio,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    IconButton(onClick = { platformViewModel.toggleContactFavorite(contact.id) }) {
                                        Icon(
                                            imageVector = if (contact.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarOutline,
                                            contentDescription = strings.favorites,
                                            tint = if (contact.isFavorite) colorScheme.primary else colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            navHostController.navigate(
                                                Routes.ActiveCallScreen.createRoute(contact.name, false)
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Call, contentDescription = strings.voiceCall, tint = colorScheme.primary)
                                    }
                                    Box {
                                        IconButton(onClick = { showRowMenu = true }) {
                                            Icon(
                                                imageVector = Icons.Outlined.MoreVert,
                                                contentDescription = strings.moreOptions,
                                                tint = colorScheme.onSurfaceVariant
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = showRowMenu,
                                            onDismissRequest = { showRowMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text(strings.videoCall) },
                                                leadingIcon = { Icon(Icons.Outlined.Videocam, null, tint = colorScheme.primary) },
                                                onClick = {
                                                    showRowMenu = false
                                                    navHostController.navigate(
                                                        Routes.ActiveCallScreen.createRoute(contact.name, true)
                                                    )
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(strings.edit) },
                                                leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                                onClick = {
                                                    showRowMenu = false
                                                    editingContact = contact
                                                    showAddDialog = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(strings.blockedContacts) },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Outlined.Block,
                                                        null,
                                                        tint = if (isBlocked) colorScheme.error else colorScheme.onSurfaceVariant
                                                    )
                                                },
                                                onClick = {
                                                    showRowMenu = false
                                                    if (isBlocked) platformViewModel.unblockContact(contact.id)
                                                    else platformViewModel.blockContact(contact.id, contact.name)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(strings.delete, color = colorScheme.error) },
                                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = colorScheme.error) },
                                                onClick = {
                                                    showRowMenu = false
                                                    platformViewModel.deleteContact(contact.id)
                                                }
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

    if (showAddDialog) {
        val current = editingContact
        var name by remember(current) { mutableStateOf(current?.name ?: "") }
        var username by remember(current) { mutableStateOf(current?.username?.removePrefix("@") ?: "") }
        var phone by remember(current) { mutableStateOf(current?.phone ?: "") }
        var bio by remember(current) { mutableStateOf(current?.bio ?: "") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(if (current == null) strings.addContact else strings.edit) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(strings.newChat) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("contact_name_input")
                    )
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it },
                        label = { Text(strings.username) },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("${strings.phoneNumber} (${strings.optional})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text(strings.bio) },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        platformViewModel.addOrUpdateContact(name, username, phone, bio, current?.id)
                        showAddDialog = false
                    },
                    modifier = Modifier.testTag("save_contact_button")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
