package com.example.dnm_beacon.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.ui.components.StoryListBottomSheet
import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.ui.components.bottomsheet.BottomSheetSnapPoint
import com.example.dnm_beacon.ui.components.bottomsheet.BottomSheetContent
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.ui.viewmodel.MapMode
import com.example.dnm_beacon.ui.viewmodel.AppMode
import com.example.dnm_beacon.services.MediaPlaylistService
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    mapViewModel: MapViewModel,
    syncViewModel: SyncViewModel,
    onShowSync: () -> Unit = {},
    playlistService: MediaPlaylistService
) {
    var currentSnapPoint by remember { mutableStateOf(BottomSheetSnapPoint.MEDIUM) }
    var contentType by remember { mutableStateOf(BottomSheetContent.STORY_LIST) }
    val currentFloor by mapViewModel.currentFloor
    val currentAppMode by mapViewModel.appMode

    LaunchedEffect(Unit) {
        mapViewModel.setMapMode(MapMode.NORMAL)
    }

    // Function to cycle through snap points
    fun cycleSnapPoint() {
        currentSnapPoint = when (currentSnapPoint) {
            BottomSheetSnapPoint.EXPANDED -> BottomSheetSnapPoint.MINIMIZED
            BottomSheetSnapPoint.MEDIUM -> BottomSheetSnapPoint.MINIMIZED
            BottomSheetSnapPoint.MINIMIZED -> BottomSheetSnapPoint.MEDIUM
        }
    }

    // Function to toggle between story list and playlist
    fun toggleToPlaylist() {
        contentType = BottomSheetContent.PLAYLIST
        currentSnapPoint = BottomSheetSnapPoint.MEDIUM
    }

    // Function to toggle back to story list (for menu button)
    fun toggleToStoryList() {
        contentType = BottomSheetContent.STORY_LIST
        currentSnapPoint = BottomSheetSnapPoint.MEDIUM
        // Keep current snap point
    }

    Box(Modifier.fillMaxSize()) {
        // Top controls
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFFEE9E1),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("★", color = Color.Red, fontSize = 20.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            // Auto mode/Explore mode toggle
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.height(40.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = {
                            if (currentAppMode == AppMode.EXPLORE) {
                                mapViewModel.setAppMode(AppMode.AUTO)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentAppMode == AppMode.AUTO) Color(0xFFFFA726) else Color.Transparent,
                            contentColor = if (currentAppMode == AppMode.AUTO) Color.White else Color(0xFFFFA726)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(
                            if (currentAppMode == AppMode.AUTO) stringResource("auto_mode_short") else stringResource("explore_mode_short"),
                            color = if (currentAppMode == AppMode.AUTO) Color.White else Color(0xFFFFA726)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (currentAppMode == AppMode.AUTO) {
                                mapViewModel.setAppMode(AppMode.EXPLORE)
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = stringResource("switch_to_explore_mode"),
                            tint = if (currentAppMode == AppMode.EXPLORE) Color(0xFFFFA726) else Color.Gray
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.size(36.dp)
            ) {
                IconButton(
                    onClick = {
                        if (contentType == BottomSheetContent.PLAYLIST) {
                            toggleToStoryList()
                        } else {
                            cycleSnapPoint()
                        }
                    }
                ) {
                    Icon(
                        Icons.Default.Menu,
                        contentDescription = if (contentType == BottomSheetContent.PLAYLIST) stringResource("back_to_story_list") else stringResource("cycle_sheet_size"),
                        tint = Color(0xFFFFA726),
                        modifier = Modifier.padding(6.dp)
                    )
                }
            }
        }

        // Floating action buttons
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp, bottom = 100.dp),
            horizontalAlignment = Alignment.End
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                Button(
                    onClick = { mapViewModel.switchToNextFloor() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color(0xFFFFA726)
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        currentFloor.displayName.first().toString(), // F for Floor, G for Ground, etc.
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(
                    onClick = { toggleToPlaylist() },
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text("▶", color = Color(0xFFFFA726), fontSize = 20.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(
                    onClick = onShowSync,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        Icons.Default.Build,
                        contentDescription = "Sync Data",
                        tint = Color(0xFFFFA726),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("⚙", color = Color(0xFFFFA726), fontSize = 20.sp)
                }
            }
        }

        // Floor indicator
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 80.dp)
        ) {
            Text(
                currentFloor.displayName,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = Color(0xFFFFA726)
            )
        }

        // Bottom sheet for story list/playlist - positioned at the bottom
        Box(
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            StoryListBottomSheet(
                syncViewModel = syncViewModel,
                currentSnapPoint = currentSnapPoint,
                onSnapPointChange = { newSnapPoint -> currentSnapPoint = newSnapPoint },
                contentType = contentType,
                onContentTypeChange = { newContentType -> contentType = newContentType },
                currentFloor = currentFloor,
                playlistService = playlistService
            )
        }
    }
}