package com.example.dnm_beacon.ui.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.example.dnm_beacon.ui.map.MapConstants
import com.example.dnm_beacon.ui.map.Floor
import com.example.dnm_beacon.ui.map.FloorData
import com.example.dnm_beacon.models.TourRoute
import com.example.dnm_beacon.models.TourProgress

enum class MapMode {
    NORMAL,     // Regular map view
    GUIDANCE    // Guidance mode with tour overlay
}

enum class AppMode {
    AUTO,       // Auto mode - Audio follows user steps
    EXPLORE     // Manual/Explore mode - User explores at their own pace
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

    // Consolidated state update methods
    fun setAppMode(mode: AppMode) {
        _appState.value = _appState.value.copy(appMode = mode)
    }

    fun toggleAppMode() {
        setAppMode(if (_appState.value.appMode == AppMode.AUTO) AppMode.EXPLORE else AppMode.AUTO)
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
    fun setCurrentFloor(floor: Floor) {
        _mapState.value = _mapState.value.copy(currentFloor = floor)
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

    fun moveToLocation(longitude: Double, latitude: Double, zoom: Double = MapConstants.INITIAL_ZOOM) {
        setCameraPosition(
            CameraOptions.Builder()
                .center(Point.fromLngLat(longitude, latitude))
                .zoom(zoom)
                .build()
        )
    }

    fun moveToBeacon(beaconX: Double, beaconY: Double, zoom: Double = 19.0) {
        val point = MapConstants.convertBeaconToLngLat(beaconX, beaconY, currentFloorData.value)
        moveToLocation(point.longitude(), point.latitude(), zoom)
    }

    fun moveToBeaconOnFloor(beaconX: Double, beaconY: Double, floor: Floor, zoom: Double = 19.0) {
        val floorData = MapConstants.getFloorData(floor)
        val point = MapConstants.convertBeaconToLngLat(beaconX, beaconY, floorData)

        if (_mapState.value.currentFloor != floor) {
            setCurrentFloor(floor)
        }

        moveToLocation(point.longitude(), point.latitude(), zoom)
    }

    fun centerOnMuseum() {
        val center = MapConstants.museumCenter
        moveToLocation(center.longitude(), center.latitude(), MapConstants.INITIAL_ZOOM)
    }

    fun setCurrentBeaconId(beaconId: String?) {
        println("Setting current beacon ID: $beaconId")
        _mapState.value = _mapState.value.copy(currentBeaconId = beaconId)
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