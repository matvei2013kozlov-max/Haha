package com.dotify.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dotify.player.R
import com.dotify.player.ui.theme.AmoledBlack
import com.dotify.player.ui.theme.DarkBorder

enum class NavigationTab(
    val title: String,
    val selectedIconRes: Int,
    val unselectedIconRes: Int
) {
    HOME("Главная", R.drawable.ic_home_selected, R.drawable.ic_home_unselected),
    SEARCH("Поиск", R.drawable.ic_search_selected, R.drawable.ic_search_unselected),
    LIBRARY("Медиатека", R.drawable.ic_library_selected, R.drawable.ic_library_unselected)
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
            val iconRes = if (isSelected) tab.selectedIconRes else tab.unselectedIconRes
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(tab) },
                icon = {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = tab.title,
                        modifier = Modifier.size(24.dp)
                    )
                },
                label = {
                    Text(
                        text = tab.title,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = Color.White,
                    unselectedIconColor = Color(0xFFB3B3B3),
                    unselectedTextColor = Color(0xFFB3B3B3),
                    indicatorColor = Color.Transparent
                )
            )
        }
    }
}
