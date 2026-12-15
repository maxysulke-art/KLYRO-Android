package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class KlyroTab { HOME, DOWNLOADER, TRANSCRIPT, EDITOR, SETTINGS }

@Composable
fun NavDock(selected: KlyroTab, onSelect: (KlyroTab) -> Unit) {
  NavigationBar(containerColor = Color(0xFFF7F8FC)) {
    listOf(
      Triple(KlyroTab.HOME, Icons.Rounded.Home, "Home"),
      Triple(KlyroTab.DOWNLOADER, Icons.Rounded.Download, "Downloader"),
      Triple(KlyroTab.TRANSCRIPT, Icons.Rounded.Article, "Transcript"),
      Triple(KlyroTab.EDITOR, Icons.Rounded.Movie, "Editor"),
      Triple(KlyroTab.SETTINGS, Icons.Rounded.Settings, "Settings"),
    ).forEach { (tab, icon, label) ->
      NavigationBarItem(
        selected = selected == tab,
        onClick = { onSelect(tab) },
        icon = { Icon(icon, contentDescription = label) },
        label = { Text(label) },
        colors = NavigationBarItemDefaults.colors(
          selectedIconColor = Color(0xFF5E5CE6),
          selectedTextColor = Color(0xFF5E5CE6),
          indicatorColor = Color(0xFFE4E3FF),
          unselectedIconColor = Color(0xFF7D8296),
          unselectedTextColor = Color(0xFF7D8296),
        ),
      )
    }
  }
}
