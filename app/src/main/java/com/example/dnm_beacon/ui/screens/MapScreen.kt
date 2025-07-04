package com.example.dnm_beacon.ui.screens

import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.services.MediaPlaylistService
import com.example.dnm_beacon.state.rememberLanguageCode
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.sync.database.PeripheralLocalization
import com.example.dnm_beacon.ui.components.BeaconDetailFloatingCard
import com.example.dnm_beacon.ui.components.StoryListBottomSheet
import com.example.dnm_beacon.ui.components.bottomsheet.BottomSheetContent
import com.example.dnm_beacon.ui.components.bottomsheet.BottomSheetSnapPoint
import com.example.dnm_beacon.ui.viewmodel.AppMode
import com.example.dnm_beacon.ui.viewmodel.MapMode
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
        mapViewModel: MapViewModel,
        syncViewModel: SyncViewModel,
        onShowSync: () -> Unit = {},
        playlistService: MediaPlaylistService,
        onNavigateToPeripheralDetail: (PeripheralLocalization) -> Unit = {}
) {
    var currentSnapPoint by remember { mutableStateOf(BottomSheetSnapPoint.MEDIUM) }
    var contentType by remember { mutableStateOf(BottomSheetContent.STORY_LIST) }
    val currentFloor by mapViewModel.currentFloor
    val currentAppMode by mapViewModel.appMode
    val langCode = rememberLanguageCode()
    val scope = rememberCoroutineScope()

    val currentBeaconId by remember { derivedStateOf { mapViewModel.currentBeaconId.value } }

    // State to store current beacon based on mapViewModel.currentBeaconId
    var currentBeacon by remember { mutableStateOf<PeripheralLocalization?>(null) }

    LaunchedEffect(Unit) { mapViewModel.setMapMode(MapMode.NORMAL) }

    LaunchedEffect(currentBeaconId, langCode) {
        currentBeaconId?.let { beaconId ->
            scope.launch(Dispatchers.IO) {
                try {
                    // Small delay to ensure navigation completes first
                    delay(50)
                    
                    val beacon = syncViewModel.getLocalizedPeripheralById(beaconId, langCode)
                    
                    // Update UI on main thread
                    withContext(Dispatchers.Main) {
                        currentBeacon = beacon
                        Log.d("MapScreen", "Background: Loaded beacon data for $beaconId")
                    }
                } catch (e: Exception) {
                    Log.e("MapScreen", "Background error loading beacon data: ${e.message}")
                    withContext(Dispatchers.Main) {
                        currentBeacon = null
                    }
                }
            }
        } ?: run {
            currentBeacon = null
        }
    }

    LaunchedEffect(currentBeacon) {
        currentBeacon?.let { beacon -> 
            scope.launch {
                // Small delay for smooth animation
                delay(100)
                contentType = BottomSheetContent.DETAIL
            }
        }
    }

    // Function to cycle through snap points
    fun cycleSnapPoint() {
        currentSnapPoint =
                when (currentSnapPoint) {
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
                Modifier.fillMaxWidth().padding(top = 16.dp, start = 16.dp, end = 16.dp),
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
                            onClick = { mapViewModel.setAppMode(AppMode.AUTO) },
                            colors =
                                    ButtonDefaults.buttonColors(
                                            containerColor =
                                                    if (currentAppMode == AppMode.AUTO)
                                                            Color(0xFFFFA726)
                                                    else Color.Transparent,
                                            contentColor =
                                                    if (currentAppMode == AppMode.AUTO) Color.White
                                                    else Color(0xFFFFA726)
                                    ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            modifier = Modifier.height(40.dp)
                    ) {
                        Text(
                                if (currentAppMode == AppMode.AUTO)
                                        stringResource("auto_mode_short")
                                else stringResource("explore_mode_short"),
                                color =
                                        if (currentAppMode == AppMode.AUTO) Color.White
                                        else Color(0xFFFFA726)
                        )
                    }

                    IconButton(
                            onClick = {
                                if (currentAppMode == AppMode.AUTO) {
                                    mapViewModel.setAppMode(AppMode.DISCOVERY)
                                } else {
                                    mapViewModel.setAppMode(AppMode.AUTO)
                                }
                            }
                    ) {
                        Icon(
                                Icons.Default.Search,
                                contentDescription = stringResource("switch_to_explore_mode"),
                                tint =
                                        if (currentAppMode == AppMode.DISCOVERY) Color(0xFFFFA726)
                                        else Color.Gray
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
                            if (contentType != BottomSheetContent.STORY_LIST) {
                                toggleToStoryList()
                            } else {
                                cycleSnapPoint()
                            }
                        }
                ) {
                    Icon(
                            Icons.Default.Menu,
                            contentDescription =
                                    if (contentType == BottomSheetContent.PLAYLIST)
                                            stringResource("back_to_story_list")
                                    else stringResource("cycle_sheet_size"),
                            tint = Color(0xFFFFA726),
                            modifier = Modifier.padding(6.dp)
                    )
                }
            }
        }

        // Floating action buttons
        Column(
                Modifier.align(Alignment.CenterEnd).padding(end = 16.dp, bottom = 100.dp),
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
                        colors =
                                ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        contentColor = Color(0xFFFFA726)
                                ),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                            currentFloor
                                    .displayName
                                    .first()
                                    .toString(), // F for Floor, G for Ground, etc.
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
                IconButton(onClick = { toggleToPlaylist() }, modifier = Modifier.fillMaxSize()) {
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
                IconButton(onClick = onShowSync, modifier = Modifier.fillMaxSize()) {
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
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 80.dp)
        ) {
            Text(
                    currentFloor.displayName,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = Color(0xFFFFA726)
            )
        }

        // Conditionally show bottom sheet or floating beacon detail card
        Box(modifier = Modifier.align(Alignment.BottomCenter)) {
            if (contentType == BottomSheetContent.DETAIL) {
                // Show floating beacon detail card at bottom when content type is DETAIL
                BeaconDetailFloatingCard(
                        beacon = currentBeacon,
                        playlistService = playlistService,
                        modifier =
                                Modifier.align(Alignment.BottomCenter)
                                        .padding(
                                                bottom = 104.dp
                                        ), // 88dp for floating nav (64dp height + 24dp padding) +
                        // 24dp extra space
                        onDismiss = {
                            // Reset content type when dismissed
                            contentType = BottomSheetContent.STORY_LIST
                        },
                        onNavigateToPeripheralDetail = onNavigateToPeripheralDetail
                )
            } else {
                // Show bottom sheet for story list/playlist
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
}
