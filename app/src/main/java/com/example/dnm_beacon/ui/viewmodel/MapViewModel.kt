package com.example.dnm_beacon.ui.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.example.dnm_beacon.ui.map.MapConstants
import com.example.dnm_beacon.ui.map.Floor
import com.example.dnm_beacon.ui.map.FloorData

enum class MapMode {
    NORMAL,     // Regular map view
    GUIDANCE    // Guidance mode with tour overlay
}

enum class AppMode {
    AUTO,       // Auto mode - Audio follows user steps
    EXPLORE     // Manual/Explore mode - User explores at their own pace
}

class MapViewModel : ViewModel() {
    
    // App mode state (Global state for Auto/Explore)
    private val _appMode = mutableStateOf(AppMode.AUTO)
    val appMode: State<AppMode> = _appMode
    
    // Map mode state
    private val _mapMode = mutableStateOf(MapMode.NORMAL)
    val mapMode: State<MapMode> = _mapMode
    
    // Current floor state
    private val _currentFloor = mutableStateOf(Floor.GROUND_FLOOR)
    val currentFloor: State<Floor> = _currentFloor
    
    // Current floor data (derived from current floor)
    val currentFloorData: State<FloorData> = derivedStateOf {
        MapConstants.getFloorData(_currentFloor.value)
    }
    
    // Camera position state
    private val _cameraPosition = mutableStateOf(
        CameraOptions.Builder()
            .center(MapConstants.museumCenter)
            .zoom(MapConstants.INITIAL_ZOOM)
            .build()
    )
    val cameraPosition: State<CameraOptions> = _cameraPosition
    
    // Map visibility state
    private val _isMapVisible = mutableStateOf(true)
    val isMapVisible: State<Boolean> = _isMapVisible
    
    // Floor image visibility state
    private val _isFloorImageVisible = mutableStateOf(true)
    val isFloorImageVisible: State<Boolean> = _isFloorImageVisible
    
    fun setAppMode(mode: AppMode) {
        _appMode.value = mode
    }
    
    fun toggleAppMode() {
        _appMode.value = if (_appMode.value == AppMode.AUTO) AppMode.EXPLORE else AppMode.AUTO
    }
    
    fun setMapMode(mode: MapMode) {
        _mapMode.value = mode
    }
    
    fun setCurrentFloor(floor: Floor) {
        _currentFloor.value = floor
    }
    
    fun switchToNextFloor() {
        val floors = Floor.values()
        val currentIndex = floors.indexOf(_currentFloor.value)
        val nextIndex = (currentIndex + 1) % floors.size
        _currentFloor.value = floors[nextIndex]
    }
    
    fun switchToPreviousFloor() {
        val floors = Floor.values()
        val currentIndex = floors.indexOf(_currentFloor.value)
        val previousIndex = if (currentIndex - 1 < 0) floors.size - 1 else currentIndex - 1
        _currentFloor.value = floors[previousIndex]
    }
    
    fun setCameraPosition(cameraOptions: CameraOptions) {
        _cameraPosition.value = cameraOptions
    }
    
    fun setMapVisibility(visible: Boolean) {
        _isMapVisible.value = visible
    }
    
    fun setFloorImageVisibility(visible: Boolean) {
        _isFloorImageVisible.value = visible
    }
    
    fun moveToLocation(longitude: Double, latitude: Double, zoom: Double = MapConstants.INITIAL_ZOOM) {
        _cameraPosition.value = CameraOptions.Builder()
            .center(Point.fromLngLat(longitude, latitude))
            .zoom(zoom)
            .build()
    }
    
    /**
     * Moves camera to a beacon location (using pixel coordinates on current floor)
     */
    fun moveToBeacon(beaconX: Double, beaconY: Double, zoom: Double = 19.0) {
        val point = MapConstants.convertBeaconToLngLat(beaconX, beaconY, currentFloorData.value)
        moveToLocation(point.longitude(), point.latitude(), zoom)
    }
    
    /**
     * Moves camera to a beacon location on a specific floor
     */
    fun moveToBeaconOnFloor(beaconX: Double, beaconY: Double, floor: Floor, zoom: Double = 19.0) {
        val floorData = MapConstants.getFloorData(floor)
        val point = MapConstants.convertBeaconToLngLat(beaconX, beaconY, floorData)
        
        // Switch to the floor if it's different
        if (_currentFloor.value != floor) {
            setCurrentFloor(floor)
        }
        
        moveToLocation(point.longitude(), point.latitude(), zoom)
    }
    
    /**
     * Centers camera on the museum
     */
    fun centerOnMuseum() {
        val center = MapConstants.museumCenter
        moveToLocation(center.longitude(), center.latitude(), MapConstants.INITIAL_ZOOM)
    }
} 