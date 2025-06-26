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
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt

class PeripheralMarkerSource(private val context: Context) {

    companion object {
        private const val SOURCE_ID = "peripheral-markers-source"
        private const val LAYER_ID = "peripheral-markers-layer"
        private const val ICON_ID = "peripheral-marker-icon"
    }

    /**
     * Creates a custom bitmap for the marker, matching the UI image style
     */
    private fun createCurrentPositionMarkerBitmap(number: String): Bitmap {
        val size = 32 // px, adjust as needed for your map scale
        val bitmap = androidx.core.graphics.createBitmap(size, size + 16)
        val canvas = Canvas(bitmap)

        val orange = "#FFA94D".toColorInt() // outer
        val white = android.graphics.Color.WHITE
        val brown = "#6B4B36".toColorInt() // text
        val border = "#F6B26B".toColorInt() // border

        val centerX = size / 2f
        val centerY = size / 2f
        val radius = size / 2.2f

        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.FILL
            color = orange
        }
        // Draw circle
        canvas.drawCircle(centerX, centerY, radius, paint)
        // Draw triangle (pointer)
        val path = android.graphics.Path().apply {
            moveTo(centerX - radius * 0.6f, size * 0.85f)
            lineTo(centerX + radius * 0.6f, size * 0.85f)
            lineTo(centerX, size.toFloat() + 12f)
            close()
        }
        canvas.drawPath(path, paint)

        // Draw white inner circle
        paint.color = white
        canvas.drawCircle(centerX, centerY, radius * 0.82f, paint)

        // Draw border
        paint.style = android.graphics.Paint.Style.STROKE
        paint.color = border
        paint.strokeWidth = 2f
        canvas.drawCircle(centerX, centerY, radius * 0.82f, paint)
        paint.style = android.graphics.Paint.Style.FILL

        // Draw number (centered)
        paint.color = brown
        paint.textAlign = android.graphics.Paint.Align.CENTER
        paint.textSize = size * 0.4f
        paint.isFakeBoldText = true
        val textBounds = android.graphics.Rect()
        paint.getTextBounds(number, 0, number.length, textBounds)
        val textY = centerY + textBounds.height() / 2f - textBounds.bottom
        canvas.drawText(number, centerX, textY, paint)

        return bitmap
    }

    /**
     * Creates a simple beacon marker bitmap: brown border, white fill, brown number in center (no pointer)
     */
    fun createBeaconMarkerBitmap(number: String): Bitmap {
        val size = 32 // px, adjust as needed
        val bitmap = androidx.core.graphics.createBitmap(size, size)
        val canvas = Canvas(bitmap)

        val white = android.graphics.Color.WHITE
        val brown = "#6B4B36".toColorInt()

        val centerX = size / 2f
        val centerY = size / 2f
        val radius = size / 2.2f

        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.FILL
            color = white
        }
        // Draw white circle
        canvas.drawCircle(centerX, centerY, radius, paint)

        // Draw brown border
        paint.style = android.graphics.Paint.Style.STROKE
        paint.color = brown
        paint.strokeWidth = 2f
        canvas.drawCircle(centerX, centerY, radius, paint)
        paint.style = android.graphics.Paint.Style.FILL

        // Draw number (centered)
        paint.color = brown
        paint.textAlign = android.graphics.Paint.Align.CENTER
        paint.textSize = size * 0.4f
        paint.isFakeBoldText = true
        val textBounds = android.graphics.Rect()
        paint.getTextBounds(number, 0, number.length, textBounds)
        val textY = centerY + textBounds.height() / 2f - textBounds.bottom
        canvas.drawText(number, centerX, textY, paint)

        return bitmap
    }

    /**
     * Creates a current audio marker bitmap: blue border, light blue fill, white number in center, with audio wave indicator
     */
    fun createCurrentAudioMarkerBitmap(number: String): Bitmap {
        val size = 32 // px, adjust as needed
        val bitmap = androidx.core.graphics.createBitmap(size, size)
        val canvas = Canvas(bitmap)

        val lightBlue = "#E3F2FD".toColorInt() // light blue fill
        val blue = "#2196F3".toColorInt() // blue border
        val white = android.graphics.Color.WHITE

        val centerX = size / 2f
        val centerY = size / 2f
        val radius = size / 2.2f

        val paint = android.graphics.Paint().apply {
            isAntiAlias = true
            style = android.graphics.Paint.Style.FILL
            color = lightBlue
        }
        // Draw light blue circle
        canvas.drawCircle(centerX, centerY, radius, paint)

        // Draw blue border
        paint.style = android.graphics.Paint.Style.STROKE
        paint.color = blue
        paint.strokeWidth = 3f
        canvas.drawCircle(centerX, centerY, radius, paint)
        paint.style = android.graphics.Paint.Style.FILL

        // Draw audio wave indicator (3 small bars)
        paint.color = blue
        val barWidth = 2f
        val barHeight = 8f
        val barSpacing = 3f
        val totalWidth = barWidth * 3 + barSpacing * 2
        val startX = centerX - totalWidth / 2

        for (i in 0..2) {
            val barX = startX + i * (barWidth + barSpacing)
            val barY = centerY - barHeight / 2
            canvas.drawRect(barX, barY, barX + barWidth, barY + barHeight, paint)
        }

        // Draw number (centered, white)
        paint.color = white
        paint.textAlign = android.graphics.Paint.Align.CENTER
        paint.textSize = size * 0.35f
        paint.isFakeBoldText = true
        val textBounds = android.graphics.Rect()
        paint.getTextBounds(number, 0, number.length, textBounds)
        val textY = centerY + textBounds.height() / 2f - textBounds.bottom + 4f // Slightly below center due to audio bars
        canvas.drawText(number, centerX, textY, paint)

        return bitmap
    }

    /**
     * Adds peripheral markers to the map for a specific floor
     */
    fun addPeripheralMarkersToMap(
        mapboxMap: MapboxMap,
        peripherals: List<Peripheral>,
        floorData: FloorData,
        currentBeaconId: String? = null,
        currentAudioId: String? = null
    ) {
        println("PeripheralMarkerSource: Adding markers with currentBeaconId: $currentBeaconId, currentAudioId: $currentAudioId")
        mapboxMap.getStyle { style ->
            // Remove existing source and layer if they exist
            style.removeStyleLayer(LAYER_ID)
            style.removeStyleSource(SOURCE_ID)

            // Add marker icons for each peripheral (by itemNumber)
            peripherals.forEach { peripheral ->
                val iconId = ICON_ID + "-" + peripheral.id
                // Remove existing image if it exists to ensure proper update
                style.removeStyleImage(iconId)

                val bitmap = when {
                    currentAudioId != null && peripheral.id == currentAudioId -> {
                        println("PeripheralMarkerSource: Creating current audio marker for peripheral: ${peripheral.id}")
                        createCurrentAudioMarkerBitmap(peripheral.intId.toString())
                    }
                    currentBeaconId != null && peripheral.id == currentBeaconId -> {
                        println("PeripheralMarkerSource: Creating highlighted marker for peripheral: ${peripheral.id}")
                        createCurrentPositionMarkerBitmap(peripheral.intId.toString())
                    }
                    else -> {
                        createBeaconMarkerBitmap(peripheral.intId.toString())
                    }
                }
                style.addImage(iconId, bitmap)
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
                    addStringProperty("title", peripheral.id)
                    addStringProperty("iconId", ICON_ID + "-" + peripheral.id)
                    addNumberProperty("x", peripheral.x)
                    addNumberProperty("y", peripheral.y)
                }
            }
            val featureCollection = FeatureCollection.fromFeatures(features)

            // Add new source
            val geoJsonSource = geoJsonSource(SOURCE_ID) {
                featureCollection(featureCollection)
            }
            style.addSource(geoJsonSource)

            // Add new layer
            val symbolLayer = symbolLayer(LAYER_ID, SOURCE_ID) {
                iconImage("{iconId}")
                iconSize(1.0)
                iconAnchor(IconAnchor.BOTTOM)
                iconAllowOverlap(true)
                iconIgnorePlacement(true)
                visibility(Visibility.VISIBLE)
            }
            style.addLayer(symbolLayer)
            println("PeripheralMarkerSource: Added ${peripherals.size} markers")
        }
    }

    /**
     * Updates peripheral markers for a different floor
     */
    fun updatePeripheralMarkers(
        mapboxMap: MapboxMap,
        peripherals: List<Peripheral>,
        floorData: FloorData,
        currentBeaconId: String? = null,
        currentAudioId: String? = null
    ) {
        println("PeripheralMarkerSource: Updating markers with currentBeaconId: $currentBeaconId, currentAudioId: $currentAudioId")
        mapboxMap.getStyle { style ->
            val source = style.getSource(SOURCE_ID) as? GeoJsonSource
            if (source != null) {
                // Always update marker icons when currentBeaconId or currentAudioId changes
                peripherals.forEach { peripheral ->
                    val iconId = ICON_ID + "-" + peripheral.id
                    // Remove existing image if it exists to force update
                    style.removeStyleImage(iconId)

                    val bitmap = when {
                        currentAudioId != null && peripheral.id == currentAudioId -> {
                            println("PeripheralMarkerSource: Creating current audio marker for peripheral: ${peripheral.id}")
                            createCurrentAudioMarkerBitmap(peripheral.intId.toString())
                        }
                        currentBeaconId != null && peripheral.id == currentBeaconId -> {
                            println("PeripheralMarkerSource: Creating highlighted marker for peripheral: ${peripheral.id}")
                            createCurrentPositionMarkerBitmap(peripheral.intId.toString())
                        }
                        else -> {
                            createBeaconMarkerBitmap(peripheral.intId.toString())
                        }
                    }
                    style.addImage(iconId, bitmap)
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
                        addStringProperty("title", peripheral.id)
                        addStringProperty("iconId", ICON_ID + "-" + peripheral.id)
                        addNumberProperty("x", peripheral.x)
                        addNumberProperty("y", peripheral.y)
                    }
                }
                val featureCollection = FeatureCollection.fromFeatures(features)
                source.featureCollection(featureCollection)
                println("PeripheralMarkerSource: Updated ${peripherals.size} markers")
            } else {
                addPeripheralMarkersToMap(mapboxMap, peripherals, floorData, currentBeaconId, currentAudioId)
            }
        }
    }

    /**
     * Updates only the marker icons when currentBeaconId or currentAudioId changes (more efficient than full update)
     */
    fun updateMarkerIcons(
        mapboxMap: MapboxMap,
        peripherals: List<Peripheral>,
        currentBeaconId: String? = null,
        currentAudioId: String? = null
    ) {
        println("PeripheralMarkerSource: Updating marker icons with currentBeaconId: $currentBeaconId, currentAudioId: $currentAudioId")
        println("PeripheralMarkerSource: Number of peripherals to update: ${peripherals.size}")
        mapboxMap.getStyle { style ->
            // Update marker icons for each peripheral
            peripherals.forEach { peripheral ->
                val iconId = ICON_ID + "-" + peripheral.id
                // Remove existing image to force update
                style.removeStyleImage(iconId)

                val bitmap = when {
                    currentAudioId != null && peripheral.id == currentAudioId -> {
                        println("PeripheralMarkerSource: Creating current audio marker for peripheral: ${peripheral.id}")
                        createCurrentAudioMarkerBitmap(peripheral.intId.toString())
                    }
                    currentBeaconId != null && peripheral.id == currentBeaconId -> {
                        println("PeripheralMarkerSource: Creating highlighted marker for peripheral: ${peripheral.id}")
                        createCurrentPositionMarkerBitmap(peripheral.intId.toString())
                    }
                    else -> {
                        println("PeripheralMarkerSource: Creating regular marker for peripheral: ${peripheral.id}")
                        createBeaconMarkerBitmap(peripheral.intId.toString())
                    }
                }
                style.addImage(iconId, bitmap)
            }
            println("PeripheralMarkerSource: Updated icons for ${peripherals.size} markers")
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

    /**
     * Handles click events on the map. If a marker is clicked, returns the closest Peripheral within a threshold (meters). Otherwise, returns null.
     */
    fun handleMarkerClick(
        point: com.mapbox.geojson.Point,
        peripherals: List<com.example.dnm_beacon.sync.database.Peripheral>,
        floorData: FloorData
    ): com.example.dnm_beacon.sync.database.Peripheral? {
        val thresholdMeters = 20.0 // Only select if within 20 meters
        var closestPeripheral: com.example.dnm_beacon.sync.database.Peripheral? = null
        var minDistance = Double.MAX_VALUE
        peripherals.forEach { peripheral ->
            val markerPoint = MapConstants.convertXYToLngLat(peripheral.x, peripheral.y, floorData)
            val distance = haversineDistance(
                markerPoint.latitude(), markerPoint.longitude(),
                point.latitude(), point.longitude()
            )
            if (distance < thresholdMeters && distance < minDistance) {
                minDistance = distance
                closestPeripheral = peripheral
            }
        }
        return closestPeripheral
    }

    // Haversine formula to calculate distance between two lat/lng points in meters
    private fun haversineDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2) * Math.sin(dLon / 2)
        val c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))
        return R * c
    }
}