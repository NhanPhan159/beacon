package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.mapbox.maps.CoordinateBounds
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.style.MapStyle
import com.mapbox.maps.extension.compose.MapEffect
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.ui.viewmodel.PeripheralRenderingMode
import com.example.dnm_beacon.ui.map.FloorImageSource
import com.example.dnm_beacon.ui.map.PeripheralMarkerSource
import com.example.dnm_beacon.ui.map.RouteLineSource
import com.example.dnm_beacon.ui.map.MapConstants
import com.example.dnm_beacon.sync.database.Peripheral
import com.mapbox.maps.extension.compose.rememberMapState
import com.mapbox.maps.plugin.gestures.generated.GesturesSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.graphics.Color

@Composable
fun MapComponent(
    mapViewModel: MapViewModel,
    syncViewModel: com.example.dnm_beacon.sync.SyncViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // Capture all states at once to minimize recomposition
    val mapState by remember {
        derivedStateOf {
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
                shouldShowRouteProgress = mapViewModel.shouldShowRouteProgress.value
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
    
    var isMapInitialized by remember { mutableStateOf(false) }
    
    // Background data loading state
    var peripheralData by remember { mutableStateOf(PeripheralData()) }
    var isLoadingData by remember { mutableStateOf(false) }
    
    // Pre-load all peripherals and initial floor data together
    LaunchedEffect(Unit) {
        isLoadingData = true
        scope.launch(Dispatchers.Default) { // Use Default instead of IO to avoid blocking navigation
            try {
                // Load both all peripherals and current floor peripherals
                val allPeripherals = syncViewModel.getAllPeripherals()
                val floorPeripherals = syncViewModel.getPeripheralsByFloor(mapState.currentFloor.level)
                
                // Debug logging
                println("MapComponent: Loaded ${allPeripherals.size} total peripherals")
                println("MapComponent: Loaded ${floorPeripherals.size} peripherals for floor ${mapState.currentFloor.level}")
                
                withContext(Dispatchers.Main) {
                    peripheralData = peripheralData.copy(
                        all = allPeripherals,
                        floorBased = floorPeripherals
                    )
                    isLoadingData = false
                    println("MapComponent: Initial data loading completed")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isLoadingData = false
                }
            }
        }
    }
    
    // Background floor data loading - when floor changes after initial load
    LaunchedEffect(mapState.currentFloor) {
        // Only load if this is not the initial load (we have some peripherals already)
        if (peripheralData.all.isNotEmpty()) {
            scope.launch(Dispatchers.Default) {
                try {
                    val floorPeripherals = syncViewModel.getPeripheralsByFloor(mapState.currentFloor.level)
                    println("MapComponent: Floor changed to ${mapState.currentFloor.displayName}, loaded ${floorPeripherals.size} peripherals")
                    withContext(Dispatchers.Main) {
                        peripheralData = peripheralData.copy(floorBased = floorPeripherals)
                    }
                } catch (e: Exception) {
                    println("MapComponent: Error loading floor peripherals: ${e.message}")
                }
            }
        }
    }
    
    // Background tour data loading - only when route changes
    LaunchedEffect(mapState.currentRoute) {
        if (peripheralData.all.isNotEmpty()) {
            val currentRoute = mapState.currentRoute
            scope.launch(Dispatchers.Default) { // Use Default instead of IO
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
                    // Handle error silently or log
                }
            }
        }
    }
    
    // Memoized current peripherals calculation - no database calls here
    val currentPeripherals = remember(peripheralData, mapState.peripheralRenderingMode) {
        val result = when (mapState.peripheralRenderingMode) {
            PeripheralRenderingMode.FLOOR_BASED -> peripheralData.floorBased
            PeripheralRenderingMode.TOUR_BASED -> peripheralData.tourBased
        }
        println("MapComponent: Current peripherals for ${mapState.peripheralRenderingMode}: ${result.size}")
        result
    }
    
    val mapViewportState = rememberMapViewportState {
        setCameraOptions {
            center(MapConstants.museumCenter)
            zoom(MapConstants.INITIAL_ZOOM)
            bearing(0.0)
            pitch(0.0)
        }
    }
    
    // Optimized camera update - only when actually changed
    LaunchedEffect(mapState.cameraPosition) {
        mapViewportState.setCameraOptions {
            center(mapState.cameraPosition.center)
            zoom(mapState.cameraPosition.zoom ?: MapConstants.INITIAL_ZOOM)
            bearing(mapState.cameraPosition.bearing ?: 0.0)
            pitch(mapState.cameraPosition.pitch ?: 0.0)
        }
    }
    
    if (mapState.isMapVisible) {
        MapboxMap(
            modifier = modifier
                .fillMaxWidth()
                .fillMaxHeight(0.7f),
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
                false
            }
        ) {
            // Single MapEffect for initialization - runs in background
            MapEffect(Unit) { mapView ->
                if (!isMapInitialized) {
                    scope.launch(Dispatchers.Default) {
                        try {
                            val mapboxMap = mapView.mapboxMap
                            
                            // Set camera bounds in background
                            val (southwest, northeast) = MapConstants.getMuseumBounds(mapState.currentFloorData)
                            val coordinateBounds = CoordinateBounds(southwest, northeast)
                            
                            withContext(Dispatchers.Main) {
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
                                    mapState.currentFloorData
                                )
                                
                                isMapInitialized = true
                            }
                        } catch (e: Exception) {
                            // Handle initialization error
                        }
                    }
                }
            }
            
            // Consolidated MapEffect for updates - debounced and background processed
            MapEffect(mapState.currentFloor, currentPeripherals, mapState.isFloorImageVisible) { mapView ->
                if (isMapInitialized) {
                    println("MapComponent: MapEffect triggered - floor: ${mapState.currentFloor.displayName}, peripherals: ${currentPeripherals.size}")
                    scope.launch(Dispatchers.Default) {
                        try {
                            // Process updates in background thread
                            withContext(Dispatchers.Main) {
                                mapSources.floorImageSource.switchFloor(mapView.mapboxMap, mapState.currentFloorData)
                                mapSources.peripheralMarkerSource.updatePeripheralMarkers(
                                    mapView.mapboxMap, 
                                    currentPeripherals, 
                                    mapState.currentFloorData
                                )
                                mapSources.floorImageSource.setFloorImageVisibility(mapView.mapboxMap, mapState.isFloorImageVisible)
                                println("MapComponent: Map updated with ${currentPeripherals.size} peripherals")
                            }
                        } catch (e: Exception) {
                            // Handle update error
                        }
                    }
                }
            }
            
            // Route visualization - background processed
            MapEffect(
                mapState.shouldShowRouteLines, 
                mapState.shouldShowRouteProgress, 
                mapState.currentRoute, 
                mapState.tourProgress,
                peripheralData.all
            ) { mapView ->
                if (isMapInitialized) {
                    scope.launch(Dispatchers.Default) {
                        try {
                            val route = mapState.currentRoute
                            
                            // Process route data in background
                            withContext(Dispatchers.Main) {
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
                            }
                        } catch (e: Exception) {
                            // Handle route error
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
    val shouldShowRouteProgress: Boolean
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