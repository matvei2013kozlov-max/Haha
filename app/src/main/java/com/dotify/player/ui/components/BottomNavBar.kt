package com.dotify.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dotify.player.ui.theme.AmoledBlack
import com.dotify.player.ui.theme.DarkBorder
import com.dotify.player.ui.theme.DotifyGreen
import com.dotify.player.ui.theme.TextSecondary
import com.dotify.player.ui.theme.TextTertiary

enum class NavigationTab(val title: String, val icon: ImageVector) {
    HOME("Главная", Icons.Default.Home),
    SEARCH("Поиск", Icons.Default.Search),
    LIBRARY("Медиатека", Icons.Default.LibraryMusic)
}

@Composable
fun DotifyBottomNavBar(
    selectedTab: NavigationTab,
    onTabSelected: (NavigationTab) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .background(AmoledBlack)
            .border(width = 0.5.dp, color = DarkBorder),
        containerColor = AmoledBlack,
        tonalElevation = 0.dp
    ) {
        NavigationTab.values().forEach { tab ->
            val isSelected = selectedTab == tab
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.title
                    )
                },
                label = {
                    Text(
                        text = tab.title,
                        fontSize = 11.sp
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = DotifyGreen,
                    selectedTextColor = DotifyGreen,
                    unselectedIconColor = TextTertiary,
                    unselectedTextColor = TextTertiary,
                    indicatorColor = Color.Transparent
                )
            )
        }
    }
}
