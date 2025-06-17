package com.example.dnm_beacon.ui.map

import android.content.Context
import android.graphics.BitmapFactory
import com.mapbox.maps.MapboxMap
import com.mapbox.maps.extension.style.layers.addLayer
import com.mapbox.maps.extension.style.sources.generated.ImageSource
import com.mapbox.maps.extension.style.sources.generated.imageSource
import com.mapbox.maps.extension.style.layers.generated.RasterLayer
import com.mapbox.maps.extension.style.layers.generated.rasterLayer
import com.mapbox.maps.extension.style.layers.getLayer
import com.mapbox.maps.extension.style.layers.properties.generated.Visibility
import com.mapbox.maps.extension.style.sources.addSource
import com.mapbox.maps.extension.style.sources.getSource
import com.mapbox.maps.extension.style.sources.updateImage

class FloorImageSource(private val context: Context) {
    
    companion object {
        private const val SOURCE_ID = "floor-image-source"
        private const val LAYER_ID = "floor-image-layer"
    }
    
    /**
     * Adds floor image overlay to the map
     */
    fun addFloorImageToMap(
        mapboxMap: MapboxMap,
        floorData: FloorData
    ) {
        mapboxMap.getStyle { style ->
            // Load image from drawable resources
            val bitmap = BitmapFactory.decodeResource(context.resources, floorData.imageResId)
            
            // Create image source with floor-specific coordinates
            val imageSource = imageSource(SOURCE_ID) {
                coordinates(MapConstants.getImageCoordinates(floorData))
            }
            
            // Add source to style
            style.addSource(imageSource)
            
            // Update image source with the bitmap
            imageSource.updateImage(bitmap)
            
            // Create raster layer
            val rasterLayer = rasterLayer(LAYER_ID, SOURCE_ID) {
                rasterOpacity(1.0)
                visibility(Visibility.VISIBLE)
            }
            
            // Add layer to style
            style.addLayer(rasterLayer)
        }
    }
    
    /**
     * Switches to a different floor image
     */
    fun switchFloor(
        mapboxMap: MapboxMap,
        newFloorData: FloorData
    ) {
        mapboxMap.getStyle { style ->
            val imageSource = style.getSource(SOURCE_ID) as? ImageSource
            if (imageSource != null) {
                // Update coordinates for new floor
                imageSource.coordinates(MapConstants.getImageCoordinates(newFloorData))
                
                // Update image
                val bitmap = BitmapFactory.decodeResource(context.resources, newFloorData.imageResId)
                imageSource.updateImage(bitmap)
            } else {
                // If source doesn't exist, add it
                addFloorImageToMap(mapboxMap, newFloorData)
            }
        }
    }
    
    /**
     * Shows or hides the floor image overlay
     */
    fun setFloorImageVisibility(mapboxMap: MapboxMap, visible: Boolean) {
        mapboxMap.getStyle { style ->
            style.getLayer(LAYER_ID)?.let { layer ->
                if (layer is RasterLayer) {
                    layer.visibility(if (visible) Visibility.VISIBLE else Visibility.NONE)
                }
            }
        }
    }
    
    /**
     * Removes the floor image overlay from the map
     */
    fun removeFloorImage(mapboxMap: MapboxMap) {
        mapboxMap.getStyle { style ->
            style.removeStyleLayer(LAYER_ID)
            style.removeStyleSource(SOURCE_ID)
        }
    }
} 