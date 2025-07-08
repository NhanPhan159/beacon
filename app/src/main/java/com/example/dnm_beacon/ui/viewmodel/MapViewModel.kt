package com.example.dnm_beacon.ui.viewmodel

import android.content.Context
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.example.dnm_beacon.models.TourProgress
import com.example.dnm_beacon.models.TourRoute
import com.example.dnm_beacon.session.ELogModeAction
import com.example.dnm_beacon.session.SessionManager
import com.example.dnm_beacon.ui.map.Floor
import com.example.dnm_beacon.ui.map.FloorData
import com.example.dnm_beacon.ui.map.MapConstants
import com.example.dnm_beacon.utils.DevUtils
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.dsl.cameraOptions
import com.mapbox.maps.plugin.animation.MapAnimationOptions
import com.mapbox.maps.plugin.animation.easeTo
import com.mapbox.maps.plugin.animation.flyTo

enum class MapMode {
    NORMAL,     // Regular map view
    GUIDANCE    // Guidance mode with tour overlay
}

enum class AppMode {
    AUTO,       // Auto mode - Audio follows user steps
    DISCOVERY   // Discovery mode - User explores at their own pace
}

enum class GuideState {
    ROUTE_SELECTION,    // Showing list of available routes
    PERIPHERAL_LIST,    // Showing peripherals in selected route
    ACTIVE_TOUR        // Tour is active, showing progress
}

enum class PeripheralRenderingMode {
    FLOOR_BASED,    // Show peripherals based on current floor
    TOUR_BASED     // Show peripherals from selected tour (all floors)
}

class MapViewModel : ViewModel() {

    // MapboxMap reference for animations (will be set from UI)
    private var mapboxMap: com.mapbox.maps.MapboxMap? = null
    
    // Context for session logging (will be set from UI)
    private var context: Context? = null

    // Consolidated app state to reduce recomposition
    private val _appState = mutableStateOf(
        AppState(
            appMode = AppMode.AUTO,
            mapMode = MapMode.NORMAL,
            guideState = GuideState.ROUTE_SELECTION,
            peripheralRenderingMode = PeripheralRenderingMode.FLOOR_BASED
        )
    )
    val appState: State<AppState> = _appState

    // Convenience getters for backward compatibility
    val appMode: State<AppMode> = derivedStateOf { _appState.value.appMode }
    val mapMode: State<MapMode> = derivedStateOf { _appState.value.mapMode }
    val guideState: State<GuideState> = derivedStateOf { _appState.value.guideState }
    val peripheralRenderingMode: State<PeripheralRenderingMode> = derivedStateOf { _appState.value.peripheralRenderingMode }

    // Tour state
    private val _tourState = mutableStateOf(TourState())
    val tourState: State<TourState> = _tourState

    // Convenience getters for tour state
    val currentRoute: State<TourRoute?> = derivedStateOf { _tourState.value.currentRoute }
    val tourProgress: State<TourProgress?> = derivedStateOf { _tourState.value.tourProgress }

    // Map state
    private val _mapState = mutableStateOf(
        MapDisplayState(
            currentFloor = Floor.GROUND_FLOOR,
            cameraPosition = CameraOptions.Builder()
                .center(MapConstants.museumCenter)
                .zoom(MapConstants.INITIAL_ZOOM)
                .build(),
            isMapVisible = true,
            isFloorImageVisible = true,
            currentBeaconId = null
        )
    )
    val mapDisplayState: State<MapDisplayState> = _mapState

    // Convenience getters for map state
    val currentFloor: State<Floor> = derivedStateOf { _mapState.value.currentFloor }
    val cameraPosition: State<CameraOptions> = derivedStateOf { _mapState.value.cameraPosition }
    val isMapVisible: State<Boolean> = derivedStateOf { _mapState.value.isMapVisible }
    val isFloorImageVisible: State<Boolean> = derivedStateOf { _mapState.value.isFloorImageVisible }
    val currentBeaconId: State<String?> = derivedStateOf { _mapState.value.currentBeaconId }

    // Current floor data (derived from current floor)
    val currentFloorData: State<FloorData> = derivedStateOf {
        MapConstants.getFloorData(_mapState.value.currentFloor)
    }

    // Optimized derived states with fewer dependencies
    val shouldShowRouteLines: State<Boolean> = derivedStateOf {
        val route = _tourState.value.currentRoute
        val guide = _appState.value.guideState
        route != null && (guide == GuideState.PERIPHERAL_LIST || guide == GuideState.ACTIVE_TOUR)
    }

    val shouldShowRouteProgress: State<Boolean> = derivedStateOf {
        _tourState.value.tourProgress != null && _appState.value.guideState == GuideState.ACTIVE_TOUR
    }

    // Set context for session logging
    fun setContext(ctx: Context) {
        context = ctx
    }
    
    // Session logging methods
    fun logPeripheralSelection(peripheralId: String) {
        context?.let { ctx ->
            SessionManager.logAction(ctx, ELogModeAction.SELECT_PERIPHERAL, peripheralId)
        }
    }
    
    fun logSectionSelection(sectionId: String) {
        context?.let { ctx ->
            SessionManager.logAction(ctx, ELogModeAction.SELECT_SECTION, sectionId)
        }
    }
    
    fun logArtifactSelection(artifactId: String) {
        context?.let { ctx ->
            SessionManager.logAction(ctx, ELogModeAction.SELECT_ARTIFACT, artifactId)
        }
    }

    // Consolidated state update methods
    fun setAppMode(mode: AppMode) {
        _appState.value = _appState.value.copy(appMode = mode)
        
        // Log mode change for session logging
        context?.let { ctx ->
            val modeValue = when (mode) {
                AppMode.AUTO -> "Auto"
                AppMode.DISCOVERY -> "Discovery"
            }
            SessionManager.logAction(ctx, ELogModeAction.CHANGE_MODE, modeValue)
        }
    }

    fun toggleAppMode() {
        setAppMode(if (_appState.value.appMode == AppMode.AUTO) AppMode.DISCOVERY else AppMode.AUTO)
    }

    fun setMapMode(mode: MapMode) {
        _appState.value = _appState.value.copy(mapMode = mode)
    }

    fun setGuideState(state: GuideState) {
        val newPeripheralMode = when (state) {
            GuideState.ROUTE_SELECTION -> PeripheralRenderingMode.FLOOR_BASED
            GuideState.PERIPHERAL_LIST, GuideState.ACTIVE_TOUR -> PeripheralRenderingMode.TOUR_BASED
        }

        _appState.value = _appState.value.copy(
            guideState = state,
            peripheralRenderingMode = newPeripheralMode
        )
    }

    fun selectRoute(route: TourRoute) {
        _tourState.value = _tourState.value.copy(currentRoute = route)
        setGuideState(GuideState.PERIPHERAL_LIST)
    }

    fun startTour() {
        _tourState.value.currentRoute?.let { route ->
            _tourState.value = _tourState.value.copy(
                tourProgress = TourProgress(
                    routeId = route.id,
                    currentStepIndex = 0,
                    completedSteps = emptySet(),
                    isActive = true
                )
            )
            setGuideState(GuideState.ACTIVE_TOUR)
        }
    }

    fun stopTour() {
        _tourState.value = TourState() // Reset tour state
        setGuideState(GuideState.ROUTE_SELECTION)
    }

    fun nextTourStep() {
        val currentTour = _tourState.value
        val progress = currentTour.tourProgress ?: return
        val route = currentTour.currentRoute ?: return

        if (progress.currentStepIndex < route.totalSteps - 1) {
            val newCompletedSteps = progress.completedSteps + progress.currentStepIndex
            _tourState.value = currentTour.copy(
                tourProgress = progress.copy(
                    currentStepIndex = progress.currentStepIndex + 1,
                    completedSteps = newCompletedSteps
                )
            )
        }
    }

    fun previousTourStep() {
        val currentTour = _tourState.value
        val progress = currentTour.tourProgress ?: return

        if (progress.currentStepIndex > 0) {
            val newCompletedSteps = progress.completedSteps - progress.currentStepIndex
            _tourState.value = currentTour.copy(
                tourProgress = progress.copy(
                    currentStepIndex = progress.currentStepIndex - 1,
                    completedSteps = newCompletedSteps
                )
            )
        }
    }

    fun backToRouteSelection() {
        _tourState.value = TourState() // Reset tour state
        setGuideState(GuideState.ROUTE_SELECTION)
    }

    // Map-related methods
    fun setMapboxMap(map: com.mapbox.maps.MapboxMap) {
        mapboxMap = map
    }

    fun setCurrentFloor(floor: Floor) {
        _mapState.value = _mapState.value.copy(currentFloor = floor)
        
        // Note: Floor changes are not section selections - 
        // Section selections should be logged when users click on actual section cards in the UI
    }

    fun switchToNextFloor() {
        val floors = Floor.values()
        val currentIndex = floors.indexOf(_mapState.value.currentFloor)
        val nextIndex = (currentIndex + 1) % floors.size
        setCurrentFloor(floors[nextIndex])
    }

    fun switchToPreviousFloor() {
        val floors = Floor.values()
        val currentIndex = floors.indexOf(_mapState.value.currentFloor)
        val previousIndex = if (currentIndex - 1 < 0) floors.size - 1 else currentIndex - 1
        setCurrentFloor(floors[previousIndex])
    }

    fun setCameraPosition(cameraOptions: CameraOptions) {
        _mapState.value = _mapState.value.copy(cameraPosition = cameraOptions)
    }

    fun setMapVisibility(visible: Boolean) {
        _mapState.value = _mapState.value.copy(isMapVisible = visible)
    }

    fun setFloorImageVisibility(visible: Boolean) {
        _mapState.value = _mapState.value.copy(isFloorImageVisible = visible)
    }

    fun moveToLocation(longitude: Double, latitude: Double, zoom: Double = MapConstants.INITIAL_ZOOM, animate: Boolean = true) {
        val cameraOptions = cameraOptions {
            center(Point.fromLngLat(longitude, latitude))
            zoom(zoom)
        }

        if (animate && mapboxMap != null) {
            // Use flyTo for smooth animation with curved path
            mapboxMap?.flyTo(
                cameraOptions,
                MapAnimationOptions.mapAnimationOptions {
                    duration(2000) // 2 seconds animation
                }
            )
        } else {
            // Fallback to immediate camera position update
            setCameraPosition(cameraOptions)
        }
    }

    fun moveToBeacon(beaconX: Double, beaconY: Double, zoom: Double = 19.0, animate: Boolean = true) {
        val point = MapConstants.convertBeaconToLngLat(beaconX, beaconY, currentFloorData.value)
        moveToLocation(point.longitude(), point.latitude(), zoom, animate)
    }

    fun moveToBeaconOnFloor(beaconX: Double, beaconY: Double, floor: Floor, zoom: Double = 19.0, animate: Boolean = true) {
        val floorData = MapConstants.getFloorData(floor)
        val point = MapConstants.convertBeaconToLngLat(beaconX, beaconY, floorData)

        if (_mapState.value.currentFloor != floor) {
            setCurrentFloor(floor)
        }

        moveToLocation(point.longitude(), point.latitude(), zoom, animate)
    }

    fun centerOnMuseum(animate: Boolean = true) {
        val center = MapConstants.museumCenter
        moveToLocation(center.longitude(), center.latitude(), MapConstants.INITIAL_ZOOM, animate)
    }

    /**
     * Smooth ease to location (gentler animation than flyTo)
     */
    fun easeToLocation(longitude: Double, latitude: Double, zoom: Double = MapConstants.INITIAL_ZOOM) {
        val cameraOptions = cameraOptions {
            center(Point.fromLngLat(longitude, latitude))
            zoom(zoom)
        }

        mapboxMap?.easeTo(
            cameraOptions,
            MapAnimationOptions.mapAnimationOptions {
                duration(1500) // 1.5 seconds for gentler animation
            }
        )
    }

    /**
     * Smooth ease to beacon location
     */
    fun easeToBeacon(beaconX: Double, beaconY: Double, zoom: Double = 19.0) {
        val point = MapConstants.convertBeaconToLngLat(beaconX, beaconY, currentFloorData.value)
        easeToLocation(point.longitude(), point.latitude(), zoom)
    }

    fun setCurrentBeaconId(beaconId: String?) {
        _mapState.value = _mapState.value.copy(currentBeaconId = beaconId)
    }

    /**
     * Convert floor number to Floor enum
     */
    private fun getFloorByNumber(floorNumber: Int): Floor {
        return when (floorNumber) {
            1 -> Floor.GROUND_FLOOR
            2 -> Floor.FIRST_FLOOR
            3 -> Floor.SECOND_FLOOR
            else -> Floor.GROUND_FLOOR // Default fallback
        }
    }

    /**
     * Switch to floor by number (for automatic floor switching)
     */
    fun switchToFloorByNumber(floorNumber: Int) {
        val targetFloor = getFloorByNumber(floorNumber)
        DevUtils.logD("MapViewModel", "Target floor $targetFloor")
        if (_mapState.value.currentFloor != targetFloor) {
            DevUtils.logI("MapViewModel", "Auto-switching to floor $floorNumber (${targetFloor.displayName})")
            setCurrentFloor(targetFloor)
        }
    }

    /**
     * Move to location with custom animation duration
     */
    fun moveToLocationWithDuration(
        longitude: Double,
        latitude: Double,
        zoom: Double = MapConstants.INITIAL_ZOOM,
        duration: Long = 2000,
        useFlyTo: Boolean = true
    ) {
        val cameraOptions = cameraOptions {
            center(Point.fromLngLat(longitude, latitude))
            zoom(zoom)
        }

        if (mapboxMap != null) {
            val animationOptions = MapAnimationOptions.mapAnimationOptions {
                duration(duration)
            }

            if (useFlyTo) {
                mapboxMap?.flyTo(cameraOptions, animationOptions)
            } else {
                mapboxMap?.easeTo(cameraOptions, animationOptions)
            }
        } else {
            // Fallback to immediate camera position update
            setCameraPosition(cameraOptions)
        }
    }

    /**
     * Move to beacon with custom animation duration
     */
    fun moveToBeaconWithDuration(
        beaconX: Double,
        beaconY: Double,
        zoom: Double = 19.0,
        duration: Long = 2000,
        useFlyTo: Boolean = true
    ) {
        val point = MapConstants.convertBeaconToLngLat(beaconX, beaconY, currentFloorData.value)
        moveToLocationWithDuration(point.longitude(), point.latitude(), zoom, duration, useFlyTo)
    }

    /**
     * Quick move to location (short duration)
     */
    fun quickMoveToLocation(longitude: Double, latitude: Double, zoom: Double = MapConstants.INITIAL_ZOOM) {
        moveToLocationWithDuration(longitude, latitude, zoom, 800, false) // Use easeTo for quick moves
    }

    /**
     * Quick move to beacon (short duration)
     */
    fun quickMoveToBeacon(beaconX: Double, beaconY: Double, zoom: Double = 19.0) {
        val point = MapConstants.convertBeaconToLngLat(beaconX, beaconY, currentFloorData.value)
        quickMoveToLocation(point.longitude(), point.latitude(), zoom)
    }
}

// Consolidated state data classes
data class AppState(
    val appMode: AppMode = AppMode.AUTO,
    val mapMode: MapMode = MapMode.NORMAL,
    val guideState: GuideState = GuideState.ROUTE_SELECTION,
    val peripheralRenderingMode: PeripheralRenderingMode = PeripheralRenderingMode.FLOOR_BASED
)

data class TourState(
    val currentRoute: TourRoute? = null,
    val tourProgress: TourProgress? = null
)

data class MapDisplayState(
    val currentFloor: Floor = Floor.GROUND_FLOOR,
    val cameraPosition: CameraOptions = CameraOptions.Builder()
        .center(MapConstants.museumCenter)
        .zoom(MapConstants.INITIAL_ZOOM)
        .build(),
    val isMapVisible: Boolean = true,
    val isFloorImageVisible: Boolean = true,
    val currentBeaconId: String? = null
)