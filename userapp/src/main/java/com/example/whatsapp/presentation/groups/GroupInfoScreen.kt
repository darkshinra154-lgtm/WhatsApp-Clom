package com.example.whatsapp.presentation.groups

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.models.GroupMember
import com.example.whatsapp.models.GroupRole
import com.example.whatsapp.presentation.navigation.Routes
import com.example.whatsapp.presentation.viewmodels.PlatformViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupInfoScreen(
    groupId: String,
    navHostController: NavHostController,
    platformViewModel: PlatformViewModel
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val snapshot by platformViewModel.snapshot.collectAsStateWithLifecycle()
    val group = snapshot.groups.find { it.id == groupId }
    val colorScheme = MaterialTheme.colorScheme

    var editingMember by remember { mutableStateOf<GroupMember?>(null) }
    var tagInput by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(GroupRole.MEMBER) }
    var banReason by remember { mutableStateOf("") }
    var showBanConfirm by remember { mutableStateOf(false) }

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
                        modifier = Modifier.testTag("group_info_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.back
                        )
                    }
                },
                title = {
                    Text(
                        text = strings.groupInfo,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            )
        }
    ) { innerPadding ->
        if (group == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = strings.noChatsFound,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        val inviteUrl = "https://chat.example.app/join/${group.inviteCode}"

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
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Groups,
                                    contentDescription = group.name,
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = group.name,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            if (group.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = group.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "${group.members.size} ${strings.members}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    navHostController.navigate(Routes.ChatScreen.createRoute(group.id)) {
                                        launchSingleTop = true
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("group_open_chat_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Chat,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(strings.navChats)
                            }
                        }
                    }
                }

                // Invite Link Card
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = strings.inviteLink,
                                    tint = colorScheme.primary
                                )
                                Text(
                                    text = strings.inviteLink,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Surface(
                                color = colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = inviteUrl,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText(strings.inviteLink, inviteUrl))
                                        Toast.makeText(context, strings.copied, Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("group_copy_invite_button")
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.copy, maxLines = 1)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "${group.name}: $inviteUrl")
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, strings.share))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("group_share_invite_button")
                                ) {
                                    Icon(Icons.Outlined.Share, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.share, maxLines = 1)
                                }
                            }
                            TextButton(
                                onClick = {
                                    platformViewModel.regenerateGroupInvite(group.id)
                                    Toast.makeText(context, strings.done, Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("group_regen_invite_button")
                            ) {
                                Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.regenerateLink)
                            }
                        }
                    }
                }

                // Real Permissions Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AdminPanelSettings,
                                    contentDescription = strings.groupPermissions,
                                    tint = colorScheme.primary
                                )
                                Text(
                                    text = strings.groupPermissions,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            val perms = group.permissions
                            PermissionSwitchRow(
                                label = strings.permSendMessages,
                                checked = perms.membersCanSendMessages,
                                tag = "perm_send_messages",
                                onCheckedChange = {
                                    platformViewModel.updateGroupPermissions(
                                        group.id,
                                        perms.copy(membersCanSendMessages = it)
                                    )
                                }
                            )
                            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                            PermissionSwitchRow(
                                label = strings.permEditInfo,
                                checked = perms.membersCanEditInfo,
                                tag = "perm_edit_info",
                                onCheckedChange = {
                                    platformViewModel.updateGroupPermissions(
                                        group.id,
                                        perms.copy(membersCanEditInfo = it)
                                    )
                                }
                            )
                            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                            PermissionSwitchRow(
                                label = strings.permAddMembers,
                                checked = perms.membersCanAddMembers,
                                tag = "perm_add_members",
                                onCheckedChange = {
                                    platformViewModel.updateGroupPermissions(
                                        group.id,
                                        perms.copy(membersCanAddMembers = it)
                                    )
                                }
                            )
                            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                            PermissionSwitchRow(
                                label = strings.permCreatePolls,
                                checked = perms.membersCanCreatePolls,
                                tag = "perm_create_polls",
                                onCheckedChange = {
                                    platformViewModel.updateGroupPermissions(
                                        group.id,
                                        perms.copy(membersCanCreatePolls = it)
                                    )
                                }
                            )
                            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                            PermissionSwitchRow(
                                label = strings.permPinMessages,
                                checked = perms.membersCanPinMessages,
                                tag = "perm_pin_messages",
                                onCheckedChange = {
                                    platformViewModel.updateGroupPermissions(
                                        group.id,
                                        perms.copy(membersCanPinMessages = it)
                                    )
                                }
                            )
                            HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                            PermissionSwitchRow(
                                label = if (strings.isRtl) "موافقة المشرفين قبل الانضمام" else "Require admin approval to join",
                                checked = perms.requireJoinApproval,
                                tag = "perm_require_join_approval",
                                onCheckedChange = {
                                    platformViewModel.updateGroupPermissions(
                                        group.id,
                                        perms.copy(requireJoinApproval = it)
                                    )
                                }
                            )
                        }
                    }
                }

                // Slow Mode Card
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = if (strings.isRtl) "الوضع البطيء" else "Slow mode",
                                    tint = colorScheme.primary
                                )
                                Text(
                                    text = if (strings.isRtl) "الوضع البطيء" else "Slow mode",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            val slowOptions = listOf(
                                0 to (if (strings.isRtl) "إيقاف" else "Off"),
                                10 to "10s",
                                30 to "30s",
                                60 to "1m",
                                300 to "5m"
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(slowOptions, key = { it.first }) { (sec, label) ->
                                    FilterChip(
                                        selected = group.slowModeSeconds == sec,
                                        onClick = { platformViewModel.setGroupSlowMode(group.id, sec) },
                                        label = { Text(label, maxLines = 1) },
                                        modifier = Modifier.testTag("slow_mode_chip_$sec")
                                    )
                                }
                            }
                        }
                    }
                }

                // Pending Join Requests Card (if any)
                if (group.joinRequests.isNotEmpty()) {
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PersonAdd,
                                        contentDescription = null,
                                        tint = colorScheme.primary
                                    )
                                    Text(
                                        text = "${if (strings.isRtl) "طلبات الانضمام" else "Join requests"} (${group.joinRequests.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                group.joinRequests.forEach { req ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = req.name,
                                                style = MaterialTheme.typography.bodyLarge,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            if (req.note.isNotBlank()) {
                                                Text(
                                                    text = req.note,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { platformViewModel.approveJoinRequest(group.id, req.id) },
                                            modifier = Modifier.testTag("approve_jr_${req.id}")
                                        ) {
                                            Icon(Icons.Outlined.Check, contentDescription = strings.confirm, tint = colorScheme.primary)
                                        }
                                        IconButton(
                                            onClick = { platformViewModel.rejectJoinRequest(group.id, req.id) },
                                            modifier = Modifier.testTag("reject_jr_${req.id}")
                                        ) {
                                            Icon(Icons.Outlined.Close, contentDescription = strings.cancel, tint = colorScheme.error)
                                        }
                                    }
                                    HorizontalDivider(color = colorScheme.outlineVariant.copy(alpha = 0.4f))
                                }
                            }
                        }
                    }
                }

                // Members header
                item {
                    Text(
                        text = "${strings.members} (${group.members.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                items(group.members, key = { it.id }) { member ->
                    val roleLabel = when (member.role) {
                        GroupRole.OWNER -> strings.roleOwner
                        GroupRole.ADMIN -> strings.roleAdmin
                        GroupRole.MODERATOR -> strings.roleModerator
                        GroupRole.MEMBER -> strings.roleMember
                    }
                    Surface(
                        color = colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingMember = member
                                tagInput = member.tag
                                selectedRole = member.role
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = member.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = member.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colorScheme.onSurface
                                    )
                                    if (member.tag.isNotBlank()) {
                                        Surface(
                                            color = colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = member.tag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (member.isMuted) {
                                        "$roleLabel • ${if (strings.isRtl) "مكتوم" else "Muted"}"
                                    } else roleLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (member.isMuted) {
                                        colorScheme.error
                                    } else if (member.role == GroupRole.MEMBER) {
                                        colorScheme.onSurfaceVariant
                                    } else {
                                        colorScheme.primary
                                    }
                                )
                            }
                            if (member.isMuted) {
                                Icon(
                                    imageVector = Icons.Outlined.VolumeOff,
                                    contentDescription = if (strings.isRtl) "مكتوم" else "Muted",
                                    tint = colorScheme.error,
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    editingMember = member
                                    tagInput = member.tag
                                    selectedRole = member.role
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = strings.edit,
                                    tint = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Banned Members Card
                if (group.bannedMembers.isNotEmpty()) {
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Block,
                                        contentDescription = null,
                                        tint = colorScheme.error
                                    )
                                    Text(
                                        text = "${if (strings.isRtl) "المحظورون" else "Banned members"} (${group.bannedMembers.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                group.bannedMembers.forEach { banned ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(banned.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                            if (banned.reason.isNotBlank()) {
                                                Text(
                                                    banned.reason,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        TextButton(
                                            onClick = { platformViewModel.unbanGroupMember(group.id, banned.userId) },
                                            modifier = Modifier.testTag("unban_${banned.userId}")
                                        ) {
                                            Text(if (strings.isRtl) "فك الحظر" else "Unban")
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

    editingMember?.let { member ->
        AlertDialog(
            onDismissRequest = { editingMember = null },
            title = { Text(member.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = tagInput,
                        onValueChange = { tagInput = it.take(20) },
                        label = { Text(strings.optional) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (member.role != GroupRole.OWNER) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(GroupRole.ADMIN, GroupRole.MODERATOR, GroupRole.MEMBER).forEach { role ->
                                val label = when (role) {
                                    GroupRole.ADMIN -> strings.roleAdmin
                                    GroupRole.MODERATOR -> strings.roleModerator
                                    else -> strings.roleMember
                                }
                                Surface(
                                    color = if (selectedRole == role) {
                                        colorScheme.primaryContainer
                                    } else {
                                        colorScheme.surfaceVariant
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedRole = role }
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        fontWeight = if (selectedRole == role) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedRole == role) {
                                            colorScheme.onPrimaryContainer
                                        } else {
                                            colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    group?.let { platformViewModel.toggleMemberMute(it.id, member.id) }
                                    editingMember = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("group_mute_member_button")
                            ) {
                                Icon(
                                    imageVector = if (member.isMuted) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (member.isMuted) {
                                        if (strings.isRtl) "إلغاء الكتم" else "Unmute"
                                    } else {
                                        if (strings.isRtl) "كتم" else "Mute"
                                    },
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    group?.let { platformViewModel.removeGroupMember(it.id, member.id) }
                                    editingMember = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("group_remove_member_button")
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (strings.isRtl) "إزالة" else "Remove", maxLines = 1)
                            }
                        }
                        TextButton(
                            onClick = {
                                banReason = ""
                                showBanConfirm = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("group_ban_member_button")
                        ) {
                            Icon(Icons.Outlined.Block, null, tint = colorScheme.error, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (strings.isRtl) "حظر العضو" else "Ban member",
                                color = colorScheme.error
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        group?.let { currentGroup ->
                            platformViewModel.updateMemberTag(currentGroup.id, member.id, tagInput.trim())
                            if (member.role != GroupRole.OWNER) {
                                platformViewModel.updateMemberRole(currentGroup.id, member.id, selectedRole)
                            }
                        }
                        editingMember = null
                    },
                    modifier = Modifier.testTag("group_save_member_button")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingMember = null }) {
                    Text(strings.cancel)
                }
            }
        )

        if (showBanConfirm) {
            AlertDialog(
                onDismissRequest = { showBanConfirm = false },
                title = { Text(if (strings.isRtl) "حظر ${member.name}" else "Ban ${member.name}") },
                text = {
                    OutlinedTextField(
                        value = banReason,
                        onValueChange = { banReason = it.take(120) },
                        label = { Text(if (strings.isRtl) "السبب (اختياري)" else "Reason (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            group?.let { platformViewModel.banGroupMember(it.id, member.id, banReason) }
                            showBanConfirm = false
                            editingMember = null
                        },
                        modifier = Modifier.testTag("group_confirm_ban_button")
                    ) {
                        Text(if (strings.isRtl) "حظر" else "Ban")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showBanConfirm = false }) { Text(strings.cancel) }
                }
            )
        }
    }
}

@Composable
private fun PermissionSwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}
