package com.example.whatsapp.presentation.bottomnavigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.example.whatsapp.localization.LocalAppStrings
import com.example.whatsapp.ui.theme.LocalThemePreference

@Composable
fun BottomNavigationBar(
    navHostController: NavHostController,
    onClick: (index: Int) -> Unit,
    selectedItem: Int
) {
    val strings = LocalAppStrings.current
    val isDark = LocalThemePreference.current
    val colorScheme = MaterialTheme.colorScheme

    val items = listOf(
        NavTabItem(strings.navChats, Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline),
        NavTabItem(strings.navUpdates, Icons.Filled.RadioButtonChecked, Icons.Outlined.RadioButtonChecked),
        NavTabItem(strings.navCommunities, Icons.Filled.Groups, Icons.Outlined.Groups),
        NavTabItem(strings.navCalls, Icons.Filled.Call, Icons.Outlined.Call)
    )

    androidx.compose.foundation.layout.Column(
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        androidx.compose.material3.HorizontalDivider(
            thickness = 0.5.dp,
            color = colorScheme.outlineVariant
        )
        NavigationBar(
            containerColor = colorScheme.surface,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets(0, 0, 0, 0)
        ) {
            items.forEachIndexed { index, item ->
                val selected = selectedItem == index
                NavigationBarItem(
                    selected = selected,
                    onClick = { onClick(index) },
                    label = {
                        Text(
                            text = item.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = item.label,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        indicatorColor = colorScheme.primaryContainer,
                        selectedIconColor = colorScheme.onPrimaryContainer,
                        selectedTextColor = colorScheme.onSurface,
                        unselectedIconColor = colorScheme.onSurfaceVariant,
                        unselectedTextColor = colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

private data class NavTabItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)