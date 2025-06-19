package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.mapbox.maps.CoordinateBounds
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.style.MapStyle
import com.mapbox.maps.extension.compose.MapEffect
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.ui.map.FloorImageSource
import com.example.dnm_beacon.ui.map.PeripheralMarkerSource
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
    val cameraPosition by mapViewModel.cameraPosition
    val isMapVisible by mapViewModel.isMapVisible
    val currentFloor by mapViewModel.currentFloor
    val currentFloorData by mapViewModel.currentFloorData
    val isFloorImageVisible by mapViewModel.isFloorImageVisible
    
    val floorImageSource = remember { FloorImageSource(context) }
    val peripheralMarkerSource = remember { PeripheralMarkerSource(context) }
    var isMapInitialized by remember { mutableStateOf(false) }
    
    // Track peripherals for current floor
    var currentFloorPeripherals by remember { mutableStateOf<List<Peripheral>>(emptyList()) }
    
    // Load peripherals for current floor
    LaunchedEffect(currentFloor) {
        currentFloorPeripherals = withContext(Dispatchers.IO) {
            syncViewModel.getPeripheralsByFloor(currentFloor.level)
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
    
    // Update viewport when camera position changes
    LaunchedEffect(cameraPosition) {
        mapViewportState.setCameraOptions {
            center(cameraPosition.center)
            zoom(cameraPosition.zoom ?: MapConstants.INITIAL_ZOOM)
            bearing(cameraPosition.bearing ?: 0.0)
            pitch(cameraPosition.pitch ?: 0.0)
        }
    }
    
    if (isMapVisible) {
        MapboxMap(
            modifier = modifier.fillMaxSize(),
            mapViewportState = mapViewportState,
            mapState = rememberMapState{
                gesturesSettings = GesturesSettings { rotateEnabled = false }
            },
            attribution = {},
            logo = {},
            scaleBar = {},
            style = {
                MapStyle(style = MapConstants.MAP_STYLE_EMPTY)
            },
            onMapClickListener = { point ->
                // Handle map clicks if needed
                false
            }
        ) {
            // Initialize map on first load
            MapEffect(Unit) { mapView ->
                if (!isMapInitialized) {
                    val mapboxMap = mapView.mapboxMap
                    
                    // Set camera bounds to restrict panning
                    val (southwest, northeast) = MapConstants.getMuseumBounds(currentFloorData)
                    val coordinateBounds = CoordinateBounds(southwest, northeast)
                    
                    // Set bounds with zoom constraints
                    mapboxMap.setBounds(
                        com.mapbox.maps.CameraBoundsOptions.Builder()
                            .bounds(coordinateBounds)
                            .minZoom(MapConstants.MIN_ZOOM)
                            .maxZoom(MapConstants.MAX_ZOOM)
                            .build()
                    )
                    
                    // Add initial floor image overlay
                    floorImageSource.addFloorImageToMap(mapboxMap, currentFloorData)
                    
                    // Add initial peripheral markers
                    peripheralMarkerSource.addPeripheralMarkersToMap(
                        mapboxMap, 
                        currentFloorPeripherals, 
                        currentFloorData
                    )
                    
                    isMapInitialized = true
                }
            }
            
            // React to floor changes
            MapEffect(currentFloor) { mapView ->
                if (isMapInitialized) {
                    floorImageSource.switchFloor(mapView.mapboxMap, currentFloorData)
                }
            }
            
            // React to peripheral changes
            MapEffect(currentFloorPeripherals, currentFloorData) { mapView ->
                if (isMapInitialized) {
                    peripheralMarkerSource.updatePeripheralMarkers(
                        mapView.mapboxMap, 
                        currentFloorPeripherals, 
                        currentFloorData
                    )
                }
            }
            
            // React to floor image visibility changes
            MapEffect(isFloorImageVisible) { mapView ->
                if (isMapInitialized) {
                    floorImageSource.setFloorImageVisibility(mapView.mapboxMap, isFloorImageVisible)
                }
            }
        }
    }
} 