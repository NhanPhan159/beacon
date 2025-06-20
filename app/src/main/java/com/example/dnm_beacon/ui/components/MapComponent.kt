package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.*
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

@Composable
fun MapComponent(
    mapViewModel: MapViewModel,
    syncViewModel: com.example.dnm_beacon.sync.SyncViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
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
    
    // Consolidated peripheral data state
    var peripheralData by remember { 
        mutableStateOf(PeripheralData()) 
    }
    
    // Single LaunchedEffect for all data loading - reduces database calls
    LaunchedEffect(mapState.currentFloor, mapState.currentRoute) {
        withContext(Dispatchers.IO) {
            val newFloorPeripherals = syncViewModel.getPeripheralsByFloor(mapState.currentFloor.level)
            
                         val (newTourPeripherals, newAllPeripherals) = if (mapState.currentRoute != null) {
                 val currentRoute = mapState.currentRoute // Capture for smart cast
                 val allPeripherals = syncViewModel.getAllPeripherals()
                 val peripheralMap = allPeripherals.associateBy { it.id }
                 val tourPeripherals = currentRoute?.destinations?.mapNotNull { destination ->
                     peripheralMap[destination.peripheralId]
                 }
                 Pair(tourPeripherals, allPeripherals)
             } else {
                 Pair(emptyList(), emptyList())
             }
            
            peripheralData = PeripheralData(
                floorBased = newFloorPeripherals,
                tourBased = newTourPeripherals ?: emptyList(),
                all = newAllPeripherals
            )
        }
    }
    
    // Memoized current peripherals calculation
    val currentPeripherals = remember(peripheralData, mapState.peripheralRenderingMode) {
        when (mapState.peripheralRenderingMode) {
            PeripheralRenderingMode.FLOOR_BASED -> peripheralData.floorBased
            PeripheralRenderingMode.TOUR_BASED -> peripheralData.tourBased
        }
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
            // Single MapEffect for initialization
            MapEffect(Unit) { mapView ->
                if (!isMapInitialized) {
                    val mapboxMap = mapView.mapboxMap
                    
                    // Set camera bounds
                    val (southwest, northeast) = MapConstants.getMuseumBounds(mapState.currentFloorData)
                    val coordinateBounds = CoordinateBounds(southwest, northeast)
                    
                    mapboxMap.setBounds(
                        com.mapbox.maps.CameraBoundsOptions.Builder()
                            .bounds(coordinateBounds)
                            .minZoom(MapConstants.MIN_ZOOM)
                            .maxZoom(MapConstants.MAX_ZOOM)
                            .build()
                    )
                    
                    // Add initial overlays
                    mapSources.floorImageSource.addFloorImageToMap(mapboxMap, mapState.currentFloorData)
                    mapSources.peripheralMarkerSource.addPeripheralMarkersToMap(
                        mapboxMap, 
                        currentPeripherals, 
                        mapState.currentFloorData
                    )
                    
                    isMapInitialized = true
                }
            }
            
            // Consolidated MapEffect for floor and peripheral updates
            MapEffect(mapState.currentFloor, currentPeripherals, mapState.isFloorImageVisible) { mapView ->
                if (isMapInitialized) {
                    mapSources.floorImageSource.switchFloor(mapView.mapboxMap, mapState.currentFloorData)
                    mapSources.peripheralMarkerSource.updatePeripheralMarkers(
                        mapView.mapboxMap, 
                        currentPeripherals, 
                        mapState.currentFloorData
                    )
                    mapSources.floorImageSource.setFloorImageVisibility(mapView.mapboxMap, mapState.isFloorImageVisible)
                }
            }
            
            // Consolidated MapEffect for route visualization
            MapEffect(
                mapState.shouldShowRouteLines, 
                mapState.shouldShowRouteProgress, 
                mapState.currentRoute, 
                mapState.tourProgress,
                peripheralData.all
            ) { mapView ->
                if (isMapInitialized) {
                    val route = mapState.currentRoute
                    if (mapState.shouldShowRouteLines && route != null && peripheralData.all.isNotEmpty()) {
                        mapSources.routeLineSource.addRouteLinesToMap(
                            mapView.mapboxMap,
                            route,
                            peripheralData.all,
                            mapState.currentFloorData
                        )
                        
                                                 // Update progress if needed
                         if (mapState.shouldShowRouteProgress && mapState.tourProgress != null) {
                             val tourProgress = mapState.tourProgress // Capture for smart cast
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