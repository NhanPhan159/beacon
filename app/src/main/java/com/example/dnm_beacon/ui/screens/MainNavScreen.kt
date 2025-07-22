package com.example.dnm_beacon.ui.screens

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.dnm_beacon.R
import com.example.dnm_beacon.assistant.viewmodel.AssistantViewModel
import com.example.dnm_beacon.beacon.DnmBeaconManager
import com.example.dnm_beacon.beacon.models.BeaconResult
import com.example.dnm_beacon.services.MediaPlaylistService
import com.example.dnm_beacon.session.SessionManager
import com.example.dnm_beacon.state.rememberLanguageCode
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.sync.database.PeripheralLocalization
import com.example.dnm_beacon.ui.components.BottomNavBar
import com.example.dnm_beacon.ui.components.BottomSheetContent
import com.example.dnm_beacon.ui.components.MapComponent
import com.example.dnm_beacon.ui.viewmodel.AppMode
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.utils.DevUtils
import com.example.dnm_beacon.utils.Func
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Import the PeripheralDetailScreen that's defined in the same package
// Since it's in the same package, it should be accessible
val isSyncFile = false // Set to false to disable file syncing

/**
 * Mode-based beacon interaction behavior:
 *
 * AUTO mode:
 * - Automatically updates current beacon ID when top beacon changes
 * - Automatically adds audio to playlist when beacon changes
 * - User clicks on markers only set the beacon ID (audio handled by auto logic)
 *
 * DISCOVERY mode:
 * - Does NOT automatically update beacon or play audio when top beacon changes
 * - User clicks on markers immediately set beacon ID and play audio
 * - Audio plays immediately, clearing any current queue
 */

// Simulation mapping for specific MAC addresses (only in development mode)
private fun mappingMac(macAddress: String): String? {
    return when (macAddress) {
        "E0:99:1C:7C:C4:2C" -> "DF:37:F1:78:7B:30"
        "DF:37:F1:78:7B:30" -> "E3:3A:AC:3B:1D:6C"
        "E3:3A:AC:3B:1D:6C" -> "E0:99:1C:7C:C4:2C"
        else -> macAddress
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavScreen(beaconManager: DnmBeaconManager? = null) {
    val context = LocalContext.current
    var isSheetVisible by remember { mutableStateOf(false) }
    var selectedNav by remember { mutableStateOf(0) }
    var showSyncScreen by remember { mutableStateOf(false) }
    var showDatabaseDataScreen by remember { mutableStateOf(false) }
    val navController = rememberNavController()
    val mapViewModel = remember { MapViewModel() }
    val syncViewModel = remember { SyncViewModel(context, isSyncFile) }
    val assistantViewModel = remember { AssistantViewModel(context) }

    // Set context for session logging in MapViewModel
    LaunchedEffect(Unit) {
        mapViewModel.setContext(context)

        // Preload essential data in background without blocking navigation
        launch(Dispatchers.IO) {
            try {
                syncViewModel.preloadEssentialData()
            } catch (e: Exception) {
                Log.e("MainNavScreen", "Error preloading essential data", e)
            }
        }
    }

    val scope = rememberCoroutineScope()
    val langCode = rememberLanguageCode()

    // State for beacon data - now using PeripheralLocalization
    var currentBeacons by remember { mutableStateOf<List<PeripheralLocalization>>(emptyList()) }
    var rawBeaconResults by remember { mutableStateOf<List<BeaconResult>>(emptyList()) }
    var allLocalizedPeripherals by remember {
        mutableStateOf<List<PeripheralLocalization>>(emptyList())
    }

    val navItems = listOf("home", "map", "guide")

    val playlistService = remember { MediaPlaylistService(context) }
    DisposableEffect(Unit) { onDispose { playlistService.release() } }

    val currentItemAudio = playlistService.currentItem.collectAsState()

    var topBeacon by remember { mutableStateOf<PeripheralLocalization?>(null) }

    // Beacon change alert modal state
    var showBeaconChangeAlert by remember { mutableStateOf(false) }
    var previousBeacon by remember { mutableStateOf<PeripheralLocalization?>(null) }

    // Observe beacon data if beaconManager is provided
    beaconManager?.let { manager ->
        LaunchedEffect(manager) {
            manager.beaconsLiveData.observeForever { beacons -> rawBeaconResults = beacons }
        }
    }

    LaunchedEffect(langCode) {
        scope.launch(Dispatchers.IO) {
            try {
                val localizedPeripherals = syncViewModel.getAllLocalizedPeripherals(langCode)

                withContext(Dispatchers.Main) {
                    allLocalizedPeripherals = localizedPeripherals
                    Log.d(
                            "MainNavScreen",
                            "Background: Loaded ${localizedPeripherals.size} localized peripherals"
                    )
                }
            } catch (e: Exception) {
                Log.e(
                        "MainNavScreen",
                        "Background error fetching allLocalizedPeripherals: ${e.message}"
                )
            }
        }
    }

    LaunchedEffect(rawBeaconResults, langCode) {
        scope.launch(Dispatchers.IO) {
            try {
                delay(50)

                val localizedBeacons = mutableListOf<PeripheralLocalization>()

                for (rawBeacon in rawBeaconResults) {
                    try {
//                        val mappedMac = mappingMac(rawBeacon.id) ?: rawBeacon.id
                        val mappedMac = rawBeacon.id
                        val peripheral = syncViewModel.getPeripheralByMac(mappedMac)

                        if (peripheral != null) {
                            val localizedPeripheral =
                                    syncViewModel.getLocalizedPeripheralById(
                                            peripheral.id,
                                            langCode
                                    )
                            localizedPeripheral?.let { localizedBeacons.add(it) }
                        }
                    } catch (e: Exception) {
                        Log.w(
                                "MainNavScreen",
                                "Background error processing beacon ${rawBeacon.id}: ${e.message}"
                        )
                    }
                }

                // Update on main thread
                withContext(Dispatchers.Main) {
                    currentBeacons = localizedBeacons
                    Log.d(
                            "MainNavScreen",
                            "Background: Processed ${localizedBeacons.size} localized beacons"
                    )
                }
            } catch (e: Exception) {
                Log.e("MainNavScreen", "Background error processing beacons: ${e.message}")
            }
        }
    }

    LaunchedEffect(currentBeacons) {
        scope.launch(Dispatchers.Default) {
            try {
                if (currentBeacons.isNotEmpty()) {
                    val beacon = currentBeacons.firstOrNull()

                    if (beacon != null && topBeacon?.id !== beacon.id) {
                        // Update UI immediately
                        withContext(Dispatchers.Main) {
                            topBeacon = beacon
                        }

                        // Add audio to playlist if available
                        Func.getMediaItemFromLocalizedPeripheral(beacon)?.let { mediaItem ->
                            playlistService.addToQueue(mediaItem)
                        }
                            ?: run {
                                DevUtils.logW(
                                    "MainNavScreen",
                                    "No media item found for beacon: ${beacon.intId}"
                                )
                            }

                        // Handle beacon floor switching for AUTO mode
                        if (mapViewModel.appMode.value == AppMode.AUTO) {
                            val beaconIdToSet = beacon.peripheralId
                            mapViewModel.setCurrentBeaconId(beaconIdToSet)

                            try {
                                val beaconFloor = syncViewModel.getFloorForPeripheral(beaconIdToSet)

                                // Update UI on main thread
                                withContext(Dispatchers.Main) {
                                    if (beaconFloor != null) {
                                        mapViewModel.switchToFloorByNumber(beaconFloor)
                                    }
                                    mapViewModel.moveToBeacon(beacon.x, beacon.y, 20.0)
                                }
                            } catch (e: Exception) {
                                DevUtils.logE(
                                        "MainNavScreen",
                                        "Background error getting floor for beacon ${beacon.intId}: ${e.message}"
                                )
                            }
                        }

                        // Process in background
                        assistantViewModel.fetchSuggestionsForBeacon(beacon.id, beacon.macAddress)
                        SessionManager.logPeripheralVisit(context, beacon.macAddress)
                    }
                } else {
                    // Clear current beacon if no beacons are found
                    withContext(Dispatchers.Main) {
                        Log.d(
                                "MainNavScreen",
                                "Background: No beacons found, clearing current beacon ID"
                        )
                        mapViewModel.setCurrentBeaconId(null)
                        assistantViewModel.clearCurrentBeacon()
                    }
                }
            } catch (e: Exception) {
                DevUtils.logE(
                        "MainNavScreen",
                        "Background error processing top beacon: ${e.message}"
                )
            }
        }

    }



    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp

    Box(
            Modifier.fillMaxSize()
                    .background(
                            if (isSheetVisible) Color.Black.copy(alpha = 0.4f)
                            else Color.Transparent
                    )
    ) {
        Box(Modifier.fillMaxWidth().fillMaxHeight(0.8f)) {
            MapComponent(
                    mapViewModel = mapViewModel,
                    syncViewModel = syncViewModel,
                    modifier = Modifier.fillMaxSize(),
                    currentAudioId = currentItemAudio.value?.id,
                    onMarkerClick = { peripheral ->
                        println("Marker clicked: ${peripheral.intId}")

                        // Log peripheral selection for session logging
                        mapViewModel.logPeripheralSelection(peripheral.id)

                        // In DISCOVERY mode, immediately set beacon and play audio
                        if (mapViewModel.appMode.value == AppMode.DISCOVERY) {
                            mapViewModel.setCurrentBeaconId(peripheral.id)

                            val localizedPeri =
                                    allLocalizedPeripherals.find {
                                        it.peripheralId == peripheral.id
                                    }
                            if (localizedPeri !== null) {
                                val mediaItem =
                                        Func.getMediaItemFromLocalizedPeripheral(localizedPeri)

                                if (mediaItem !== null) {
                                    // Play immediately in DISCOVERY mode
                                    playlistService.playImmediately(mediaItem)
                                }
                            }
                        } else {
                            // In AUTO mode, just set the beacon ID (audio will be handled by auto
                            // logic)
                            mapViewModel.setCurrentBeaconId(peripheral.id)
                        }

                        // Auto-switch to beacon's floor for both modes when marker is clicked
                        scope.launch {
                            try {
                                val beaconFloor = syncViewModel.getFloorForPeripheral(peripheral.id)
                                if (beaconFloor != null) {
                                    mapViewModel.switchToFloorByNumber(beaconFloor)
                                } else {
                                    DevUtils.logW(
                                            "MainNavScreen",
                                            "Could not determine floor for peripheral ${peripheral.intId}"
                                    )
                                }
                            } catch (e: Exception) {
                                DevUtils.logE(
                                        "MainNavScreen",
                                        "Error getting floor for peripheral ${peripheral.intId}: ${e.message}"
                                )
                            }
                        }

                        // Send visited point to AI assistant when marker is clicked
                        assistantViewModel.sendVisitedPoint(peripheral.id)
                        Log.d(
                                "MainNavScreen",
                                "Sent visited point to AI assistant from marker click: ${peripheral.id}"
                        )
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
                        playlistService = playlistService,
                        topBeacon = topBeacon,
                        onNavigateToPeripheralDetail = { peripheral ->
                            // Log peripheral selection for session logging
                            mapViewModel.logPeripheralSelection(peripheral.peripheralId)

                            // Store only the peripheral ID instead of the entire object
                            navController.currentBackStackEntry?.savedStateHandle?.set(
                                    "peripheralId",
                                    peripheral.peripheralId
                            )
                            navController.currentBackStackEntry?.savedStateHandle?.set(
                                    "languageCode",
                                    peripheral.languageCode
                            )
                            navController.navigate("peripheral_detail")
                        }
                )
            }
            composable("guide") {
                GuideScreen(
                        mapViewModel = mapViewModel,
                        syncViewModel = syncViewModel,
                        onShowSync = { showSyncScreen = true }
                )
            }
            composable("peripheral_detail") {
                val peripheralId =
                        navController.previousBackStackEntry?.savedStateHandle?.get<String>(
                                "peripheralId"
                        )
                val languageCode =
                        navController.previousBackStackEntry?.savedStateHandle?.get<String>(
                                "languageCode"
                        )
                if (peripheralId != null && languageCode != null) {
                    PeripheralDetailScreen(
                            peripheralId = peripheralId,
                            languageCode = languageCode,
                            syncViewModel = syncViewModel,
                            playlistService = playlistService,
                            mapViewModel = mapViewModel,
                            onNavigateBack = { navController.popBackStack() },
                            onMenuClick = { navController.popBackStack() }
                    )
                }
            }
        }

        // Floating bottom nav + FAB
        Row(
                Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp, start = 40.dp, end = 40.dp)
                        .height(64.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                    shape = RoundedCornerShape(30.dp),
                    shadowElevation = 8.dp,
                    color = Color.White,
                    modifier = Modifier.weight(1f).height(64.dp)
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
        AnimatedVisibility(
                visible = isSheetVisible,
                enter = slideInVertically(animationSpec = tween(300)) { it },
                exit = slideOutVertically(animationSpec = tween(300)) { it },
                modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    color = Color.White,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth().height(screenHeight * 1f)
            ) {
                BottomSheetContent(
                        onClose = { isSheetVisible = false },
                        assistantViewModel = assistantViewModel
                )
            }
        }

        // Sync Screen overlay
        if (showSyncScreen) {
            SyncScreen(syncViewModel = syncViewModel, onSyncComplete = { showSyncScreen = false })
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
