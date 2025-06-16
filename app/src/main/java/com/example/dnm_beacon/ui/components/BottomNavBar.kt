package com.example.dnm_beacon.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Favorite

sealed class BottomNavItem(val label: String, val icon: ImageVector) {
    object Home : BottomNavItem("Home", Icons.Filled.Home)
    object Map : BottomNavItem("Map", Icons.Filled.Place)
    object Guide : BottomNavItem("Guide", Icons.Filled.Favorite)
}

@Composable
fun BottomNavBar(selected: Int, onItemSelected: (Int) -> Unit, modifier: Modifier = Modifier) {
    NavigationBar(modifier = modifier) {
        listOf(BottomNavItem.Home, BottomNavItem.Map, BottomNavItem.Guide).forEachIndexed { index, item ->
            NavigationBarItem(
                selected = selected == index,
                onClick = { onItemSelected(index) },
                icon = { Icon(item.icon, contentDescription = item.label) },
                label = { Text(item.label) }
            )
        }
    }
} 