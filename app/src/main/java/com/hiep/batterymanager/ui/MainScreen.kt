@file:OptIn(ExperimentalMaterial3Api::class)

package com.hiep.batterymanager.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.hiep.batterymanager.data.Prefs

@Composable
fun MainScreen(prefs: Prefs) {
    var tab by rememberSaveable { mutableStateOf(0) }
    val items: List<Pair<String, ImageVector>> = listOf(
        "Trang chủ" to Icons.Filled.Home,
        "Lịch sử" to Icons.AutoMirrored.Filled.List,
        "Sức khỏe" to Icons.Filled.Favorite,
        "Cài đặt" to Icons.Filled.Settings
    )
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text(items[tab].first, fontWeight = FontWeight.SemiBold) })
        },
        bottomBar = {
            NavigationBar {
                items.forEachIndexed { i, item ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(item.second, contentDescription = item.first) },
                        label = { Text(item.first) }
                    )
                }
            }
        }
    ) { pad ->
        Box(
            Modifier
                .padding(pad)
                .fillMaxSize()
        ) {
            when (tab) {
                0 -> HomeScreen(prefs)
                1 -> HistoryScreen()
                2 -> HealthScreen(prefs)
                else -> SettingsScreen(prefs)
            }
        }
    }
}
