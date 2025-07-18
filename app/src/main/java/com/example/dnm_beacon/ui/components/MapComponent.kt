package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.dnm_beacon.sync.database.Peripheral
import com.example.dnm_beacon.ui.map.FloorImageSource
import com.example.dnm_beacon.ui.map.MapConstants
import com.example.dnm_beacon.ui.map.PeripheralMarkerSource
import com.example.dnm_beacon.ui.map.RouteLineSource
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.ui.viewmodel.PeripheralRenderingMode
import com.example.dnm_beacon.utils.DevUtils
import com.mapbox.maps.CoordinateBounds
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.rememberMapState
import com.mapbox.maps.extension.compose.style.MapStyle
import com.mapbox.maps.plugin.gestures.generated.GesturesSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MapComponent(
    mapViewModel: MapViewModel,
    syncViewModel: com.example.dnm_beacon.sync.SyncViewModel,
    modifier: Modifier = Modifier,
    onMarkerClick: (Peripheral) -> Unit,
    currentAudioId: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Capture all states at once to minimize recomposition
    val mapState by remember {
        derivedStateOf {
            // Explicitly read currentBeaconId to ensure dependency tracking
            val beaconId = mapViewModel.currentBeaconId.value
            MapComponentState(
                cameraPosition = mapViewModel.cameraPosition.value,
                isMapVisible = mapViewModel.isMapVisible.value,
                currentFloor = mapViewModel.currentFloor.value,
                currentFloorData = mapViewModel.currentFloorData.value,
                isFloorImageVisible = mapViewModel.isFloorImageVisible.value,
                currentRoute = mapViewModel.currentRoute.value,
                tourProgress = mapViewModel.tourProgress.value,
                peripheralRenderingMode = mapViewModel.peripheralRenderingMode.value,
                shouldShowRouteLines = mapViewModel.shouldShowRouteLines.value,
                shouldShowRouteProgress = mapViewModel.shouldShowRouteProgress.value,
                currentBeaconId = beaconId,
                currentAudioId = currentAudioId
            )
        }
    }


    // Map sources - create once and reuse
    val mapSources = remember {
        MapSources(
            floorImageSource = FloorImageSource(context),
            peripheralMarkerSource = PeripheralMarkerSource(context),
            routeLineSource = RouteLineSource(context)
        )
    }

    LaunchedEffect(mapState) {
        // Log current state for debugging only in development mode
        DevUtils.println("Current beacon ID: ${mapState.currentBeaconId}")
    }

    // Specific effect to watch currentBeaconId changes
    LaunchedEffect(mapState.currentBeaconId) {
        DevUtils.println("MapComponent: currentBeaconId changed to: ${mapState.currentBeaconId}")
    }

    // Specific effect to watch currentAudioId changes
    LaunchedEffect(currentAudioId) {
        DevUtils.println("MapComponent: currentAudioId changed to: $currentAudioId")
    }

    var isMapInitialized by remember { mutableStateOf(false) }

    // Create a separate state for currentAudioId to ensure proper tracking
    var currentAudioIdState by remember { mutableStateOf(currentAudioId) }

    // Update currentAudioIdState when currentAudioId parameter changes
    LaunchedEffect(currentAudioId) {
        currentAudioIdState = currentAudioId
        DevUtils.println("MapComponent: currentAudioIdState updated to: $currentAudioId")
    }

    // Background data loading state
    var peripheralData by remember { mutableStateOf(PeripheralData()) }
    var isLoadingFloorData by remember { mutableStateOf(false) }

    // Pre-load all peripherals and initial floor data - completely non-blocking
    LaunchedEffect(Unit) {
        // Launch immediately without waiting - don't block UI
        scope.launch(Dispatchers.IO) {
            try {
                // Load both all peripherals and current floor peripherals in parallel
                val allPeripheralsDeferred = async { syncViewModel.getAllPeripherals() }
                val floorPeripheralsDeferred = async { syncViewModel.getPeripheralsByFloor(mapState.currentFloor.level) }

                val allPeripherals = allPeripheralsDeferred.await()
                val floorPeripherals = floorPeripheralsDeferred.await()

                // Log loaded peripherals for debugging
                allPeripherals.forEach { peripheral ->
                    println("[MapComponent] ALL Peripheral: id=${peripheral.id}, intId=${peripheral.intId}, itemNumber=${peripheral.itemNumber}, MAC=${peripheral.macAddress}, Section=${peripheral.sectionId}, Pos=(${peripheral.x},${peripheral.y}), Floor=?")
                }
                floorPeripherals.forEach { peripheral ->
                    println("[MapComponent] FLOOR Peripheral: id=${peripheral.id}, intId=${peripheral.intId}, itemNumber=${peripheral.itemNumber}, MAC=${peripheral.macAddress}, Section=${peripheral.sectionId}, Pos=(${peripheral.x},${peripheral.y}), Floor=${mapState.currentFloor.level}")
                }

                // Only update if we actually got data
                if (allPeripherals.isNotEmpty() || floorPeripherals.isNotEmpty()) {
                    withContext(Dispatchers.Main) {
                        peripheralData = peripheralData.copy(
                            all = allPeripherals,
                            floorBased = floorPeripherals
                        )
                    }
                }
            } catch (e: Exception) {
                // Handle error silently
                println("MapComponent: Initial data loading error: ${e.message}")
            }
        }
        // Return immediately without waiting for the coroutine to complete
    }

    // Background floor data loading - when floor changes
    LaunchedEffect(mapState.currentFloor) {
        // Immediately clear current floor data and set loading state
        isLoadingFloorData = true
        peripheralData = peripheralData.copy(floorBased = emptyList())

        // Fire and forget with small delay to not interfere with navigation
        scope.launch(Dispatchers.IO) {
            kotlinx.coroutines.delay(50) // Small delay to let navigation complete

            try {
                val floorPeripherals = syncViewModel.getPeripheralsByFloor(mapState.currentFloor.level)
                withContext(Dispatchers.Main) {
                    peripheralData = peripheralData.copy(floorBased = floorPeripherals)
                    isLoadingFloorData = false
                }
            } catch (e: Exception) {
                println("MapComponent: Floor data loading error: ${e.message}")
                withContext(Dispatchers.Main) {
                    isLoadingFloorData = false
                }
            }
        }
    }

    // Background tour data loading - only when route changes
    LaunchedEffect(mapState.currentRoute) {
        if (peripheralData.all.isNotEmpty()) {
            val currentRoute = mapState.currentRoute
            scope.launch(Dispatchers.Default) {
                kotlinx.coroutines.delay(50) // Small delay

                try {
                    val tourPeripherals = if (currentRoute != null) {
                        // Use cached all peripherals and filter in background
                        val peripheralMap = peripheralData.all.associateBy { it.id }
                        currentRoute.destinations.mapNotNull { destination ->
                            peripheralMap[destination.peripheral_id]
                        }
                    } else {
                        emptyList()
                    }

                    withContext(Dispatchers.Main) {
                        peripheralData = peripheralData.copy(tourBased = tourPeripherals)
                    }
                } catch (e: Exception) {
                    println("MapComponent: Tour data loading error: ${e.message}")
                }
            }
        }
    }

    // Memoized current peripherals calculation - no database calls here
    val currentPeripherals = remember(peripheralData, mapState.peripheralRenderingMode, isLoadingFloorData) {
        val result = when (mapState.peripheralRenderingMode) {
            PeripheralRenderingMode.FLOOR_BASED -> {
                // Don't show any markers while loading floor data
                if (isLoadingFloorData) emptyList() else peripheralData.floorBased
            }
            PeripheralRenderingMode.TOUR_BASED -> peripheralData.tourBased
        }
        println("MapComponent: Current peripherals for ${mapState.peripheralRenderingMode}: ${result.size} (loading: $isLoadingFloorData)")
        // Log each peripheral in the result for debugging
        result.forEach { p ->
            println("[MapComponent] CURRENT Peripheral: id=${p.id}, intId=${p.intId}, itemNumber=${p.itemNumber}, MAC=${p.macAddress}, Section=${p.sectionId}, Pos=(${p.x},${p.y})")
        }
        result
    }

    // log curent peripherals for debugging
    LaunchedEffect(currentPeripherals) {
        DevUtils.println("MapComponent: Current peripherals updated: ${currentPeripherals.size}")
    }

    val mapViewportState = rememberMapViewportState {
        setCameraOptions {
            center(MapConstants.museumCenter)
            zoom(MapConstants.INITIAL_ZOOM)
            bearing(0.0)
            pitch(0.0)
        }
    }


    // Optimized camera update - only when actually changed and with delay
    LaunchedEffect(mapState.cameraPosition) {
        // Small delay to ensure navigation animation completes first
        kotlinx.coroutines.delay(50)

        scope.launch(Dispatchers.Main) {
            try {
                mapViewportState.setCameraOptions {
                    center(mapState.cameraPosition.center)
                    zoom(mapState.cameraPosition.zoom ?: MapConstants.INITIAL_ZOOM)
                    bearing(mapState.cameraPosition.bearing ?: 0.0)
                    pitch(mapState.cameraPosition.pitch ?: 0.0)
                }
            } catch (e: Exception) {
                println("MapComponent: Camera update error: ${e.message}")
            }
        }
    }

    if (mapState.isMapVisible) {
        MapboxMap(
            modifier = modifier.fillMaxSize(),
//                .fillMaxWidth()
//                .fillMaxHeight(0.7f),
            mapViewportState = mapViewportState,
            mapState = rememberMapState {
                gesturesSettings = GesturesSettings { rotateEnabled = false }
            },
            attribution = {},
            logo = {},
            scaleBar = {},
            style = {
                MapStyle(style = MapConstants.MAP_STYLE_EMPTY)
            },
            onMapClickListener = { point ->
                // Handle marker click
                val clickedPeripheral = mapSources.peripheralMarkerSource.handleMarkerClick(
                    point,
                    currentPeripherals,
                    mapState.currentFloorData
                )
                if (clickedPeripheral != null) {
                    onMarkerClick(clickedPeripheral)
                    println("MapComponent: Marker click handled: true, peripheral: ${clickedPeripheral.id}")
                    true
                } else {
                    println("MapComponent: Marker click handled: false")
                    false
                }
            }
        ) {
            // Single MapEffect for initialization - runs in background
            MapEffect(Unit) { mapView ->
                if (!isMapInitialized) {
                    // Use launch without waiting - completely non-blocking
                    scope.launch(Dispatchers.Default) {
                        try {
                            val mapboxMap = mapView.mapboxMap

                            // Set the MapboxMap reference in the ViewModel for animations
                            mapViewModel.setMapboxMap(mapboxMap)

                            // Set camera bounds in background
                            val (southwest, northeast) = MapConstants.getMuseumBounds(mapState.currentFloorData)
                            val coordinateBounds = CoordinateBounds(southwest, northeast)

                            withContext(Dispatchers.Main) {
                                try {
                                    mapboxMap.setBounds(
                                        com.mapbox.maps.CameraBoundsOptions.Builder()
                                            .bounds(coordinateBounds)
                                            .minZoom(MapConstants.MIN_ZOOM)
                                            .maxZoom(MapConstants.MAX_ZOOM)
                                            .build()
                                    )

                                    // Add initial overlays on main thread
                                    mapSources.floorImageSource.addFloorImageToMap(mapboxMap, mapState.currentFloorData)
                                    mapSources.peripheralMarkerSource.addPeripheralMarkersToMap(
                                        mapboxMap,
                                        currentPeripherals,
                                        mapState.currentFloorData,
                                        mapState.currentBeaconId,
                                        currentAudioIdState
                                    )

                                    isMapInitialized = true
                                } catch (e: Exception) {
                                    // Silently handle map setup errors
                                    println("MapComponent: Map initialization error: ${e.message}")
                                }
                            }
                        } catch (e: Exception) {
                            // Handle initialization error
                            println("MapComponent: Background initialization error: ${e.message}")
                        }
                    }
                    // Return immediately without waiting
                }
            }

            // Consolidated MapEffect for updates - immediate for peripheral clearing, deferred for other updates
            MapEffect(mapState.currentFloor, currentPeripherals, mapState.isFloorImageVisible, isLoadingFloorData, mapState.currentBeaconId, currentAudioIdState) { mapView ->
                if (isMapInitialized) {
                    // If we're loading floor data, immediately clear markers
                    if (isLoadingFloorData) {
                        scope.launch(Dispatchers.Main) {
                            try {
                                mapSources.peripheralMarkerSource.updatePeripheralMarkers(
                                    mapView.mapboxMap,
                                    emptyList(),
                                    mapState.currentFloorData,
                                    mapState.currentBeaconId,
                                    currentAudioIdState
                                )
                            } catch (e: Exception) {
                                println("MapComponent: Clear markers error: "+e.message)
                            }
                        }
                    } else {
                        // Fire and forget for normal updates
                        scope.launch(Dispatchers.Default) {
                            // Small delay to ensure navigation completes first (only for non-clearing updates)
                            kotlinx.coroutines.delay(16) // One frame delay

                            try {
                                withContext(Dispatchers.Main) {
                                    try {
                                        mapSources.floorImageSource.switchFloor(mapView.mapboxMap, mapState.currentFloorData)
                                        mapSources.peripheralMarkerSource.updatePeripheralMarkers(
                                            mapView.mapboxMap,
                                            currentPeripherals,
                                            mapState.currentFloorData,
                                            mapState.currentBeaconId,
                                            currentAudioIdState
                                        )
                                        mapSources.floorImageSource.setFloorImageVisibility(mapView.mapboxMap, mapState.isFloorImageVisible)
                                    } catch (e: Exception) {
                                        // Silently handle update errors
                                        println("MapComponent: Map update error: "+e.message)
                                    }
                                }
                            } catch (e: Exception) {
                                println("MapComponent: Background update error: "+e.message)
                            }
                        }
                    }
                }
            }

            // Route visualization - completely deferred
            MapEffect(
                mapState.shouldShowRouteLines,
                mapState.shouldShowRouteProgress,
                mapState.currentRoute,
                mapState.tourProgress,
                peripheralData.all
            ) { mapView ->
                if (isMapInitialized) {
                    // Fire and forget with small delay
                    scope.launch(Dispatchers.Default) {
                        kotlinx.coroutines.delay(16) // One frame delay

                        try {
                            val route = mapState.currentRoute

                            withContext(Dispatchers.Main) {
                                try {
                                    if (mapState.shouldShowRouteLines && route != null) {
                                        mapSources.routeLineSource.addRouteLinesToMap(
                                            mapView.mapboxMap,
                                            route,
                                            peripheralData.all,
                                            mapState.currentFloorData
                                        )

                                        // Update progress if needed
                                        if (mapState.shouldShowRouteProgress && mapState.tourProgress != null) {
                                            val tourProgress = mapState.tourProgress
                                            mapSources.routeLineSource.updateRouteProgress(
                                                mapView.mapboxMap,
                                                route,
                                                peripheralData.all,
                                                mapState.currentFloorData,
                                                tourProgress?.completedSteps ?: emptySet(),
                                                tourProgress?.currentStepIndex ?: 0
                                            )
                                        }
                                    } else {
                                        mapSources.routeLineSource.removeRouteLines(mapView.mapboxMap)
                                    }
                                } catch (e: Exception) {
                                    // Silently handle route errors
                                    println("MapComponent: Route update error: ${e.message}")
                                }
                            }
                        } catch (e: Exception) {
                            println("MapComponent: Background route error: ${e.message}")
                        }
                    }
                }
            }

            // Separate MapEffect for currentBeaconId and currentAudioId changes - more efficient icon-only update
            MapEffect(mapState.currentBeaconId, currentAudioIdState, currentPeripherals) { mapView ->
                if (isMapInitialized && currentPeripherals.isNotEmpty()) {
                    println("MapComponent: currentBeaconId or currentAudioId changed, updating marker icons")
                    scope.launch(Dispatchers.Main) {
                        try {
                            mapSources.peripheralMarkerSource.updateMarkerIcons(
                                mapView.mapboxMap,
                                currentPeripherals,
                                mapState.currentBeaconId,
                                currentAudioIdState
                            )
                        } catch (e: Exception) {
                            println("MapComponent: Marker icon update error: ${e.message}")
                        }
                    }
                }
            }
        }
    }
}

// Data classes to reduce recomposition
private data class MapComponentState(
    val cameraPosition: com.mapbox.maps.CameraOptions,
    val isMapVisible: Boolean,
    val currentFloor: com.example.dnm_beacon.ui.map.Floor,
    val currentFloorData: com.example.dnm_beacon.ui.map.FloorData,
    val isFloorImageVisible: Boolean,
    val currentRoute: com.example.dnm_beacon.models.TourRoute?,
    val tourProgress: com.example.dnm_beacon.models.TourProgress?,
    val peripheralRenderingMode: PeripheralRenderingMode,
    val shouldShowRouteLines: Boolean,
    val shouldShowRouteProgress: Boolean,
    val currentBeaconId: String?,
    val currentAudioId: String?
)

private data class PeripheralData(
    val floorBased: List<Peripheral> = emptyList(),
    val tourBased: List<Peripheral> = emptyList(),
    val all: List<Peripheral> = emptyList()
)

private data class MapSources(
    val floorImageSource: FloorImageSource,
    val peripheralMarkerSource: PeripheralMarkerSource,
    val routeLineSource: RouteLineSource
)