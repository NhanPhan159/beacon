package com.example.dnm_beacon.ui.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions

enum class MapMode {
    NORMAL,     // Regular map view
    GUIDANCE    // Guidance mode with tour overlay
}

class MapViewModel : ViewModel() {
    
    // Map mode state
    private val _mapMode = mutableStateOf(MapMode.NORMAL)
    val mapMode: State<MapMode> = _mapMode
    
    // Camera position state
    private val _cameraPosition = mutableStateOf(
        CameraOptions.Builder()
            .center(Point.fromLngLat(108.2208, 16.0758)) // Da Nang coordinates
            .zoom(17.0)
            .build()
    )
    val cameraPosition: State<CameraOptions> = _cameraPosition
    
    // Map visibility state
    private val _isMapVisible = mutableStateOf(true)
    val isMapVisible: State<Boolean> = _isMapVisible
    
    fun setMapMode(mode: MapMode) {
        _mapMode.value = mode
    }
    
    fun setCameraPosition(cameraOptions: CameraOptions) {
        _cameraPosition.value = cameraOptions
    }
    
    fun setMapVisibility(visible: Boolean) {
        _isMapVisible.value = visible
    }
    
    fun moveToLocation(longitude: Double, latitude: Double, zoom: Double = 17.0) {
        _cameraPosition.value = CameraOptions.Builder()
            .center(Point.fromLngLat(longitude, latitude))
            .zoom(zoom)
            .build()
    }
} 