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

    NavigationBar(
        containerColor = colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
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
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        modifier = Modifier.size(23.dp)
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    indicatorColor = if (isDark) {
                        colorScheme.primary.copy(alpha = 0.24f)
                    } else {
                        colorScheme.secondary.copy(alpha = 0.72f)
                    },
                    selectedIconColor = colorScheme.primary,
                    selectedTextColor = colorScheme.onSurface,
                    unselectedIconColor = colorScheme.onSurfaceVariant,
                    unselectedTextColor = colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

private data class NavTabItem(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)