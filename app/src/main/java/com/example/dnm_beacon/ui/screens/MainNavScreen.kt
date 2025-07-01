package com.example.dnm_beacon.ui.screens

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.dnm_beacon.R
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.dnm_beacon.beacon.DnmBeaconManager
import com.example.dnm_beacon.beacon.models.BeaconResult
import com.example.dnm_beacon.ui.components.BottomNavBar
import com.example.dnm_beacon.ui.components.BottomSheetContent
import com.example.dnm_beacon.ui.components.MapComponent
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.constants.AppConstants
import com.example.dnm_beacon.sync.database.PeripheralLocalization
import com.example.dnm_beacon.state.rememberLanguageCode
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.ui.platform.LocalConfiguration
import com.example.dnm_beacon.services.MediaItem
import com.example.dnm_beacon.services.MediaPlaylistService
import com.example.dnm_beacon.utils.DevUtils
import kotlinx.coroutines.processNextEventInCurrentThread
import kotlinx.coroutines.launch
import com.example.dnm_beacon.assistant.viewmodel.AssistantViewModel

val isSyncFile = true // Set to false to disable file syncing

// Simulation mapping for specific MAC addresses (only in development mode)
private fun getSimulatedBeaconId(macAddress: String): String? {
    // Only apply simulation in development mode
    if (!AppConstants.isDev) {
        return null
    }

    return when (macAddress) {
        "E0:99:1C:7C:C4:2C" -> "67da7cbf521c3591bbea1a6f"
        "E3:3A:AC:3B:1D:6C" -> "67da7cef521c3591bbea1a70"
        "DF:37:F1:78:7B:30" -> "67da7d29521c3591bbea1a72"
        else -> null
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavScreen(beaconManager: DnmBeaconManager? = null) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = false, // Always fully expand, skip the half-expanded state
        confirmValueChange = { false } // Prevent dismiss by drag
    )
    var isSheetVisible by remember { mutableStateOf(false) }
    var selectedNav by remember { mutableStateOf(0) }
    var showSyncScreen by remember { mutableStateOf(false) }
    var showDatabaseDataScreen by remember { mutableStateOf(false) }
    val navController = rememberNavController()
    val mapViewModel = remember { MapViewModel() }
    val syncViewModel = remember { SyncViewModel(context, isSyncFile) }
    val assistantViewModel = remember { AssistantViewModel(context) }
    val scope = rememberCoroutineScope()
    val langCode = rememberLanguageCode()

    // State for beacon data - now using PeripheralLocalization
    var currentBeacons by remember { mutableStateOf<List<PeripheralLocalization>>(emptyList()) }
    var rawBeaconResults by remember { mutableStateOf<List<BeaconResult>>(emptyList()) }
    var allLocalizedPeripherals by remember { mutableStateOf<List<PeripheralLocalization>>(emptyList()) }
    
    // Track last visited beacon for AI assistant
    var lastVisitedBeaconId by remember { mutableStateOf<String?>(null) }

    val navItems = listOf("home", "map", "guide")

    val playlistService = remember { MediaPlaylistService(context) }
    DisposableEffect(Unit) {
        onDispose {
            playlistService.release()
        }
    }

    val currentItemAudio = playlistService.currentItem.collectAsState()

    // Debug log for current audio changes
    LaunchedEffect(currentItemAudio.value) {
        currentItemAudio.value?.let { item ->
            Log.d("MainNavScreen", "Current audio changed to: ${item.name} (${item.id})")
        } ?: run {
            Log.d("MainNavScreen", "Current audio cleared")
        }
    }

    // Debug log for MapComponent currentAudioId parameter
    LaunchedEffect(currentItemAudio.value) {
        val audioId = currentItemAudio.value?.id
        Log.d("MainNavScreen", "MapComponent currentAudioId parameter: $audioId")
    }

    // Observe beacon data if beaconManager is provided
    beaconManager?.let { manager ->
        LaunchedEffect(manager) {
            manager.beaconsLiveData.observeForever { beacons ->
                // Log.d("MainNavScreen", "Beacons updated in UI: ${beacons.size} beacons")
                // beacons.forEach { beacon ->
                //     Log.d("MainNavScreen", "UI Beacon: ID=${beacon.id}, Name=${beacon.name}, RSSI=${beacon.rssi}, Distance=${beacon.distance}m")
                // }
                rawBeaconResults = beacons
            }
        }
    }

    // Fetch all localized peripherals when language changes
    LaunchedEffect(langCode) {
        try {
            allLocalizedPeripherals = syncViewModel.getAllLocalizedPeripherals(langCode)
        } catch (e: Exception) {
            Log.e("MainNavScreen", "Error fetching allLocalizedPeripherals: ${e.message}")
            allLocalizedPeripherals = emptyList()
        }
    }

    // Fetch localized peripheral data when beacons change or language changes
    LaunchedEffect(rawBeaconResults, allLocalizedPeripherals) {
        if (rawBeaconResults.isNotEmpty()) {
            try {
                // Match beacons with localized peripherals by MAC address
                val matchedLocalizations = mutableListOf<PeripheralLocalization>()

                rawBeaconResults.forEach { beacon ->
                    val simulatedBeaconId = getSimulatedBeaconId(beacon.macAddress)
                    val beaconIdToSet = simulatedBeaconId ?: beacon.id

                    // Find matching peripheral by MAC address
                    val matchingPeripheral = allLocalizedPeripherals.find {
                        it.peripheralId.equals(beaconIdToSet, ignoreCase = true)
                    }

                    if (matchingPeripheral != null) {
                        matchedLocalizations.add(matchingPeripheral)
                    } else {
                        // Log.d("MainNavScreen", "No matching peripheral found for beacon: ${beacon.macAddress}")
                    }
                }

                currentBeacons = matchedLocalizations
            } catch (e: Exception) {
                Log.e("MainNavScreen", "Error matching localized peripherals: ${e.message}")
                e.printStackTrace()
            }
        } else {
            currentBeacons = emptyList()
        }
    }

    // Logic to set top beacon as currentBeaconId when beacons change
    LaunchedEffect(currentBeacons) {
        if (currentBeacons.isNotEmpty()) {
            // Get the first beacon (highest RSSI) from raw results
            val topRssiBeacon = currentBeacons.firstOrNull()
            Log.d("MainNavScreen", "Top RSSI Beacon: ${topRssiBeacon?.peripheralId}")

            if (topRssiBeacon != null) {
                val beaconIdToSet = topRssiBeacon.peripheralId

                DevUtils.logI("MainNavScreen", "Setting current beacon ID to: $beaconIdToSet")
                mapViewModel.setCurrentBeaconId(beaconIdToSet)
                
                // Fetch suggestions for the nearest beacon
                if (beaconIdToSet != lastVisitedBeaconId) {
                    lastVisitedBeaconId = beaconIdToSet
                    assistantViewModel.fetchSuggestionsForBeacon(beaconIdToSet, topRssiBeacon.macAddress)
                    Log.d("MainNavScreen", "Fetching suggestions for beacon: $beaconIdToSet")
                }
            }
        } else {
            // Clear current beacon if no beacons are found
            Log.d("MainNavScreen", "No beacons found, clearing current beacon ID")
            mapViewModel.setCurrentBeaconId(null)
            assistantViewModel.clearCurrentBeacon()
        }
    }

    // Playlist queue UI (simple, for demo)
    // val queue by playlistService.queueFlow.collectAsState()

    // LaunchedEffect(queue) {
    //     Log.d("MainNavScreen", "Playlist queue updated: ${queue.size} items")
    //     queue.forEachIndexed { index, item ->
    //         Log.d("MainNavScreen", "Queue Item $index: ${item.name} (${item.id})")
    //     }
    // }

//    if (queue.isNotEmpty()) {
//        Column(
//            Modifier
////                .align(Alignment.BottomCenter)
//                .padding(bottom = 100.dp)
//                .fillMaxWidth()
//        ) {
//            Text(
//                text = "Playlist Queue:",
//                style = MaterialTheme.typography.titleMedium,
//                modifier = Modifier.padding(8.dp)
//            )
//            queue.forEachIndexed { idx, item ->
//                Text(
//                    text = "${idx + 1}. ${item.name} (${item.id})",
//                    style = MaterialTheme.typography.bodyMedium,
//                    modifier = Modifier.padding(start = 16.dp, bottom = 2.dp)
//                )
//            }
//        }
//    }

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp

    Box(
        Modifier
            .fillMaxSize()
            .background(
                if (isSheetVisible) Color.Black.copy(alpha = 0.4f) else Color.Transparent
            )
    ) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(0.8f)) {
            MapComponent(
                mapViewModel = mapViewModel,
                syncViewModel = syncViewModel,
                modifier = Modifier.fillMaxSize(),
                 currentAudioId = currentItemAudio.value?.id,
                onMarkerClick = { peripheral ->
                    println("Marker clicked: \\${peripheral.intId}")

                    mapViewModel.setCurrentBeaconId(peripheral.id)

                    // Add the audio to the playlist queue as a MediaItem
                    val localized = allLocalizedPeripherals.find { it.peripheralId == peripheral.id }
                    val audioUrl = localized?.descriptionAudioUrl
                    if (!audioUrl.isNullOrBlank()) {
                        val mediaItem = MediaItem(
                            id = localized.peripheralId,
                            url = audioUrl,
                            duration = localized.descriptionAudioDuration,
                            name = localized.name,
                            type = "peripheral"
                        )
                        playlistService.addToQueue(mediaItem)
                    }

                    // Send visited point to AI assistant when marker is clicked
                    assistantViewModel.sendVisitedPoint(peripheral.id)
                    Log.d("MainNavScreen", "Sent visited point to AI assistant from marker click: ${peripheral.id}")

                }
            )
        }

        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize(),
            enterTransition = { fadeIn(animationSpec = tween(0)) },
            exitTransition = { fadeOut(animationSpec = tween(0)) }
        ) {
            composable("home") {
                HomeScreen(
                    navController = navController,
                    mapViewModel = mapViewModel,
                    syncViewModel = syncViewModel,
                    onNavigateToMap = { selectedNav = 1 },
                    onShowSync = { showSyncScreen = true },
                    onShowData = { showDatabaseDataScreen = true }
                )
            }
            composable("map") {
                MapScreen(
                    mapViewModel = mapViewModel,
                    syncViewModel = syncViewModel,
                    onShowSync = { showSyncScreen = true },
                    playlistService = playlistService
                )
            }
            composable("guide") {
                GuideScreen(
                    mapViewModel = mapViewModel,
                    syncViewModel = syncViewModel,
                    onShowSync = { showSyncScreen = true }
                )
            }
        }

        // Floating bottom nav + FAB
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp, start = 40.dp, end = 40.dp)
                .height(64.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp)
            ) {
                BottomNavBar(
                    selected = selectedNav,
                    onItemSelected = {
                        selectedNav = it
                        navController.navigate(navItems[it]) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    modifier = Modifier.padding(horizontal = 0.dp)
                )
            }
            Spacer(Modifier.width(16.dp))
            Surface(
                onClick = { isSheetVisible = true },
                modifier = Modifier.size(64.dp),
                shape = androidx.compose.foundation.shape.CircleShape,
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Box(
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.chatbot_icon),
                        contentDescription = "Open Chatbot",
                        modifier = Modifier.size(32.dp),
                        tint = Color.Unspecified
                    )
                }
            }
        }

        // Bottom sheet always present, only animates in/out
        AnimatedVisibility (
            visible = isSheetVisible,
            enter = slideInVertically(animationSpec = tween(300)) { it },
            exit = slideOutVertically(animationSpec = tween(300)) { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(screenHeight * 1f)
            ) {
                BottomSheetContent(
                    onClose = { isSheetVisible = false },
                    assistantViewModel = assistantViewModel
                )
            }
        }

        // Sync Screen overlay
        if (showSyncScreen) {
            SyncScreen(
                syncViewModel = syncViewModel,
                onSyncComplete = { showSyncScreen = false }
            )
        }

        // Database Data Screen overlay
        if (showDatabaseDataScreen) {
            DatabaseDataScreen(
                syncViewModel = syncViewModel,
                onClose = { showDatabaseDataScreen = false }
            )
        }
    }
}

@Preview
@Composable
fun MainPreview() {
    val context = LocalContext.current
    val mapViewModel = remember { MapViewModel() }
    val syncViewModel = remember { SyncViewModel(context, isSyncFile) }
    var showSyncScreen by remember { mutableStateOf(false) }

    GuideScreen(
        mapViewModel = mapViewModel,
        syncViewModel = syncViewModel,
        onShowSync = { showSyncScreen = true }
    )
}
