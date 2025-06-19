package com.example.dnm_beacon.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import androidx.core.content.ContextCompat
import com.mapbox.geojson.Feature
import com.mapbox.geojson.FeatureCollection
import com.mapbox.geojson.Point
import com.mapbox.maps.MapboxMap
import com.mapbox.maps.extension.style.layers.addLayer
import com.mapbox.maps.extension.style.layers.generated.SymbolLayer
import com.mapbox.maps.extension.style.layers.generated.symbolLayer
import com.mapbox.maps.extension.style.layers.properties.generated.IconAnchor
import com.mapbox.maps.extension.style.layers.properties.generated.Visibility
import com.mapbox.maps.extension.style.layers.getLayer
import com.mapbox.maps.extension.style.sources.addSource
import com.mapbox.maps.extension.style.sources.generated.GeoJsonSource
import com.mapbox.maps.extension.style.sources.generated.geoJsonSource
import com.mapbox.maps.extension.style.sources.getSource
import com.example.dnm_beacon.sync.database.Peripheral
import com.example.dnm_beacon.R

class PeripheralMarkerSource(private val context: Context) {
    
    companion object {
        private const val SOURCE_ID = "peripheral-markers-source"
        private const val LAYER_ID = "peripheral-markers-layer"
        private const val ICON_ID = "peripheral-marker-icon"
    }
    
    /**
     * Creates a bitmap from a vector drawable
     */
    private fun createMarkerBitmap(): Bitmap? {
        return try {
            val drawable = ContextCompat.getDrawable(context, R.drawable.ic_location_pin)
            if (drawable is BitmapDrawable) {
                drawable.bitmap
            } else {
                drawable?.let {
                    val bitmap = Bitmap.createBitmap(
                        it.intrinsicWidth,
                        it.intrinsicHeight,
                        Bitmap.Config.ARGB_8888
                    )
                    val canvas = Canvas(bitmap)
                    it.setBounds(0, 0, canvas.width, canvas.height)
                    it.draw(canvas)
                    bitmap
                }
            }
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Adds peripheral markers to the map for a specific floor
     */
    fun addPeripheralMarkersToMap(
        mapboxMap: MapboxMap,
        peripherals: List<Peripheral>,
        floorData: FloorData
    ) {
        mapboxMap.getStyle { style ->
            // Add marker icon to style if not already added
            if (style.getStyleImage(ICON_ID) == null) {
                val bitmap = createMarkerBitmap()
                bitmap?.let {
                    style.addImage(ICON_ID, it)
                }
            }
            
            // Convert peripherals to GeoJSON features
            val features = peripherals.map { peripheral ->
                val point = MapConstants.convertXYToLngLat(
                    peripheral.x, 
                    peripheral.y, 
                    floorData
                )
                
                Feature.fromGeometry(point).apply {
                    addStringProperty("id", peripheral.id)
                    addStringProperty("title", peripheral.id) // Will be localized later
                    addNumberProperty("x", peripheral.x)
                    addNumberProperty("y", peripheral.y)
                }
            }
            
            val featureCollection = FeatureCollection.fromFeatures(features)
            
            // Remove existing source and layer if they exist
            style.removeStyleLayer(LAYER_ID)
            style.removeStyleSource(SOURCE_ID)
            
            // Add new source
            val geoJsonSource = geoJsonSource(SOURCE_ID) {
                featureCollection(featureCollection)
            }
            style.addSource(geoJsonSource)
            
            // Add new layer
            val symbolLayer = symbolLayer(LAYER_ID, SOURCE_ID) {
                iconImage(ICON_ID)
                iconSize(0.8)
                iconAnchor(IconAnchor.BOTTOM)
                iconAllowOverlap(true)
                iconIgnorePlacement(true)
                visibility(Visibility.VISIBLE)
            }
            style.addLayer(symbolLayer)
        }
    }
    
    /**
     * Updates peripheral markers for a different floor
     */
    fun updatePeripheralMarkers(
        mapboxMap: MapboxMap,
        peripherals: List<Peripheral>,
        floorData: FloorData
    ) {
        mapboxMap.getStyle { style ->
            val source = style.getSource(SOURCE_ID) as? GeoJsonSource
            if (source != null) {
                // Convert peripherals to GeoJSON features
                val features = peripherals.map { peripheral ->
                    val point = MapConstants.convertXYToLngLat(
                        peripheral.x, 
                        peripheral.y, 
                        floorData
                    )
                    
                    Feature.fromGeometry(point).apply {
                        addStringProperty("id", peripheral.id)
                        addStringProperty("title", peripheral.id)
                        addNumberProperty("x", peripheral.x)
                        addNumberProperty("y", peripheral.y)
                    }
                }
                
                val featureCollection = FeatureCollection.fromFeatures(features)
                source.featureCollection(featureCollection)
            } else {
                // Source doesn't exist, add it
                addPeripheralMarkersToMap(mapboxMap, peripherals, floorData)
            }
        }
    }
    
    /**
     * Shows or hides peripheral markers
     */
    fun setPeripheralMarkersVisibility(mapboxMap: MapboxMap, visible: Boolean) {
        mapboxMap.getStyle { style ->
            val layer = style.getLayer(LAYER_ID) as? SymbolLayer
            layer?.visibility(if (visible) Visibility.VISIBLE else Visibility.NONE)
        }
    }
    
    /**
     * Removes peripheral markers from the map
     */
    fun removePeripheralMarkers(mapboxMap: MapboxMap) {
        mapboxMap.getStyle { style ->
            style.removeStyleLayer(LAYER_ID)
            style.removeStyleSource(SOURCE_ID)
        }
    }
} 