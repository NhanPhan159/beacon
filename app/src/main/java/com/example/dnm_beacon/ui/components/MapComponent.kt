package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.example.dnm_beacon.ui.viewmodel.MapViewModel

@Composable
fun MapComponent(
    mapViewModel: MapViewModel,
    modifier: Modifier = Modifier
) {
    val cameraPosition by mapViewModel.cameraPosition
    val isMapVisible by mapViewModel.isMapVisible
    
    val mapViewportState = rememberMapViewportState {
        setCameraOptions {
            center(cameraPosition.center)
            zoom(cameraPosition.zoom ?: 17.0)
            bearing(cameraPosition.bearing ?: 0.0)
            pitch(cameraPosition.pitch ?: 0.0)
        }
    }
    
    // Update viewport when camera position changes
    LaunchedEffect(cameraPosition) {
        mapViewportState.setCameraOptions {
            center(cameraPosition.center)
            zoom(cameraPosition.zoom ?: 17.0)
            bearing(cameraPosition.bearing ?: 0.0)
            pitch(cameraPosition.pitch ?: 0.0)
        }
    }
    
    if (isMapVisible) {
        MapboxMap(
            modifier = modifier.fillMaxSize(),
            mapViewportState = mapViewportState,
        )
    }
} 