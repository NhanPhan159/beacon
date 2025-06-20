package com.example.dnm_beacon.ui.map

import android.content.Context
import androidx.core.content.ContextCompat
import com.mapbox.geojson.Feature
import com.mapbox.geojson.FeatureCollection
import com.mapbox.geojson.LineString
import com.mapbox.geojson.Point
import com.mapbox.maps.MapboxMap
import com.mapbox.maps.extension.style.layers.addLayer
import com.mapbox.maps.extension.style.layers.generated.LineLayer
import com.mapbox.maps.extension.style.layers.generated.lineLayer
import com.mapbox.maps.extension.style.layers.properties.generated.LineCap
import com.mapbox.maps.extension.style.layers.properties.generated.LineJoin
import com.mapbox.maps.extension.style.layers.properties.generated.Visibility
import com.mapbox.maps.extension.style.layers.getLayer
import com.mapbox.maps.extension.style.sources.addSource
import com.mapbox.maps.extension.style.sources.generated.GeoJsonSource
import com.mapbox.maps.extension.style.sources.generated.geoJsonSource
import com.mapbox.maps.extension.style.sources.getSource
import com.example.dnm_beacon.models.TourRoute
import com.example.dnm_beacon.models.RouteDestination
import com.example.dnm_beacon.models.RouteStep
import com.example.dnm_beacon.sync.database.Peripheral

class RouteLineSource(private val context: Context) {
    
    companion object {
        private const val ROUTE_SOURCE_ID = "route-line-source"
        private const val ROUTE_LAYER_ID = "route-line-layer"
        private const val PROGRESS_SOURCE_ID = "route-progress-source"
        private const val PROGRESS_LAYER_ID = "route-progress-layer"
    }
    
    /**
     * Adds route lines to the map showing the tour path
     */
    fun addRouteLinesToMap(
        mapboxMap: MapboxMap,
        route: TourRoute,
        peripherals: List<Peripheral>,
        floorData: FloorData
    ) {
        mapboxMap.getStyle { style ->
            // Create line features for the route
            val routeFeatures = createRouteLineFeatures(route, peripherals, floorData)
            
            val routeFeatureCollection = FeatureCollection.fromFeatures(routeFeatures)
            
            // Remove existing route source and layer if they exist
            style.removeStyleLayer(ROUTE_LAYER_ID)
            style.removeStyleSource(ROUTE_SOURCE_ID)
            
            // Add route source
            val routeSource = geoJsonSource(ROUTE_SOURCE_ID) {
                featureCollection(routeFeatureCollection)
            }
            style.addSource(routeSource)
            
            // Add route layer
            val routeLayer = lineLayer(ROUTE_LAYER_ID, ROUTE_SOURCE_ID) {
                lineColor("#FFA726") // Orange color
                lineWidth(4.0)
                lineCap(LineCap.ROUND)
                lineJoin(LineJoin.ROUND)
                lineOpacity(0.8)
                visibility(Visibility.VISIBLE)
            }
            style.addLayer(routeLayer)
        }
    }
    
    /**
     * Updates the route progress by showing completed segments in a different color
     */
    fun updateRouteProgress(
        mapboxMap: MapboxMap,
        route: TourRoute,
        peripherals: List<Peripheral>,
        floorData: FloorData,
        completedSteps: Set<Int>,
        currentStepIndex: Int
    ) {
        mapboxMap.getStyle { style ->
            // Create progress line features (completed segments)
            val progressFeatures = createProgressLineFeatures(
                route, 
                peripherals, 
                floorData, 
                completedSteps,
                currentStepIndex
            )
            
            val progressFeatureCollection = FeatureCollection.fromFeatures(progressFeatures)
            
            // Remove existing progress source and layer if they exist
            style.removeStyleLayer(PROGRESS_LAYER_ID)
            style.removeStyleSource(PROGRESS_SOURCE_ID)
            
            if (progressFeatures.isNotEmpty()) {
                // Add progress source
                val progressSource = geoJsonSource(PROGRESS_SOURCE_ID) {
                    featureCollection(progressFeatureCollection)
                }
                style.addSource(progressSource)
                
                // Add progress layer (green for completed)
                val progressLayer = lineLayer(PROGRESS_LAYER_ID, PROGRESS_SOURCE_ID) {
                    lineColor("#4CAF50") // Green color for completed segments
                    lineWidth(5.0)
                    lineCap(LineCap.ROUND)
                    lineJoin(LineJoin.ROUND)
                    lineOpacity(1.0)
                    visibility(Visibility.VISIBLE)
                }
                style.addLayer(progressLayer)
            }
        }
    }
    
    /**
     * Creates line features for the entire route
     */
    private fun createRouteLineFeatures(
        route: TourRoute,
        peripherals: List<Peripheral>,
        floorData: FloorData
    ): List<Feature> {
        val features = mutableListOf<Feature>()
        val peripheralMap = peripherals.associateBy { it.id }
        
        for (i in 0 until route.destinations.size - 1) {
            val currentDestination = route.destinations[i]
            val nextDestination = route.destinations[i + 1]
            
            val currentPeripheral = peripheralMap[currentDestination.peripheralId]
            val nextPeripheral = peripheralMap[nextDestination.peripheralId]
            
            if (currentPeripheral != null && nextPeripheral != null) {
                val linePoints = mutableListOf<Point>()
                
                // Start point
                val startPoint = MapConstants.convertXYToLngLat(
                    currentPeripheral.x,
                    currentPeripheral.y,
                    floorData
                )
                linePoints.add(startPoint)
                
                // Add intermediate steps if any
                currentDestination.steps.forEach { step ->
                    val stepPoint = MapConstants.convertXYToLngLat(
                        step.x,
                        step.y,
                        floorData
                    )
                    linePoints.add(stepPoint)
                }
                
                // End point
                val endPoint = MapConstants.convertXYToLngLat(
                    nextPeripheral.x,
                    nextPeripheral.y,
                    floorData
                )
                linePoints.add(endPoint)
                
                if (linePoints.size >= 2) {
                    val lineString = LineString.fromLngLats(linePoints)
                    val feature = Feature.fromGeometry(lineString)
                    feature.addNumberProperty("segment", i)
                    features.add(feature)
                }
            }
        }
        
        return features
    }
    
    /**
     * Creates line features for completed route segments
     */
    private fun createProgressLineFeatures(
        route: TourRoute,
        peripherals: List<Peripheral>,
        floorData: FloorData,
        completedSteps: Set<Int>,
        currentStepIndex: Int
    ): List<Feature> {
        val features = mutableListOf<Feature>()
        val peripheralMap = peripherals.associateBy { it.id }
        
        // Show all completed segments
        completedSteps.forEach { stepIndex ->
            if (stepIndex < route.destinations.size - 1) {
                val currentDestination = route.destinations[stepIndex]
                val nextDestination = route.destinations[stepIndex + 1]
                
                val currentPeripheral = peripheralMap[currentDestination.peripheralId]
                val nextPeripheral = peripheralMap[nextDestination.peripheralId]
                
                if (currentPeripheral != null && nextPeripheral != null) {
                    val linePoints = mutableListOf<Point>()
                    
                    // Start point
                    val startPoint = MapConstants.convertXYToLngLat(
                        currentPeripheral.x,
                        currentPeripheral.y,
                        floorData
                    )
                    linePoints.add(startPoint)
                    
                    // Add intermediate steps if any
                    currentDestination.steps.forEach { step ->
                        val stepPoint = MapConstants.convertXYToLngLat(
                            step.x,
                            step.y,
                            floorData
                        )
                        linePoints.add(stepPoint)
                    }
                    
                    // End point
                    val endPoint = MapConstants.convertXYToLngLat(
                        nextPeripheral.x,
                        nextPeripheral.y,
                        floorData
                    )
                    linePoints.add(endPoint)
                    
                    if (linePoints.size >= 2) {
                        val lineString = LineString.fromLngLats(linePoints)
                        val feature = Feature.fromGeometry(lineString)
                        feature.addNumberProperty("segment", stepIndex)
                        feature.addBooleanProperty("completed", true)
                        features.add(feature)
                    }
                }
            }
        }
        
        return features
    }
    
    /**
     * Shows or hides route lines
     */
    fun setRouteLineVisibility(mapboxMap: MapboxMap, visible: Boolean) {
        mapboxMap.getStyle { style ->
            val routeLayer = style.getLayer(ROUTE_LAYER_ID) as? LineLayer
            val progressLayer = style.getLayer(PROGRESS_LAYER_ID) as? LineLayer
            
            val visibility = if (visible) Visibility.VISIBLE else Visibility.NONE
            routeLayer?.visibility(visibility)
            progressLayer?.visibility(visibility)
        }
    }
    
    /**
     * Removes route lines from the map
     */
    fun removeRouteLines(mapboxMap: MapboxMap) {
        mapboxMap.getStyle { style ->
            style.removeStyleLayer(ROUTE_LAYER_ID)
            style.removeStyleSource(ROUTE_SOURCE_ID)
            style.removeStyleLayer(PROGRESS_LAYER_ID)
            style.removeStyleSource(PROGRESS_SOURCE_ID)
        }
    }
} 