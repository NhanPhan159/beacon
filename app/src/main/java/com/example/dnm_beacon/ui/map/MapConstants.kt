package com.example.dnm_beacon.ui.map

import com.mapbox.geojson.Point
import com.example.dnm_beacon.R

object MapConstants {
    const val INITIAL_ZOOM = 18.0
    const val MIN_ZOOM = 16.0
    const val MAX_ZOOM = 20.0
    const val MAP_STYLE_EMPTY = """{
        "version": 8,
        "name": "Empty",
        "metadata": {
            "mapbox:autocomposite": true,
            "mapbox:type": "template"
        },
        "glyphs": "mapbox://fonts/mapbox/{fontstack}/{range}.pbf",
        "sources": {},
        "layers": [
        {
            "id": "background",
            "type": "background",
            "paint": {
            "background-color": "#ffffff"
        }
        }
        ]
    }"""
    
    // Museum center point
    val museumCenter = Point.fromLngLat(105.8342, 21.0278)
    
    // Available floors with their images
    val availableFloors = listOf(
        FloorData(
            floor = Floor.GROUND_FLOOR,
            imageResId = R.drawable.dnm_g
        ),
        FloorData(
            floor = Floor.FIRST_FLOOR, 
            imageResId = R.drawable.dnm_f1
        ),
        FloorData(
            floor = Floor.SECOND_FLOOR,
            imageResId = R.drawable.dnm_f2
        )
    )
    
    /**
     * Gets floor data by floor enum
     */
    fun getFloorData(floor: Floor): FloorData {
        return availableFloors.find { it.floor == floor } 
            ?: availableFloors.first()
    }
    
    /**
     * Gets image overlay coordinates for a specific floor
     */
    fun getImageCoordinates(floorData: FloorData): List<List<Double>> {
        return listOf(
            listOf(floorData.topLeftLng, floorData.topLeftLat),        // Top-left
            listOf(floorData.bottomRightLng, floorData.topLeftLat),    // Top-right
            listOf(floorData.bottomRightLng, floorData.bottomRightLat), // Bottom-right
            listOf(floorData.topLeftLng, floorData.bottomRightLat)     // Bottom-left
        )
    }
    
    /**
     * Converts pixel coordinates (x, y) to [longitude, latitude] for a specific floor
     */
    fun convertXYToLngLat(x: Double, y: Double, floorData: FloorData): Point {
        val fractionX = x / floorData.imageWidth
        val fractionY = (y + floorData.offsetY) / floorData.imageHeight
        val latitude = floorData.topLeftLat - fractionY * (floorData.topLeftLat - floorData.bottomRightLat)
        val longitude = floorData.topLeftLng + fractionX * (floorData.bottomRightLng - floorData.topLeftLng)
        return Point.fromLngLat(longitude, latitude)
    }
    
    /**
     * Converts beacon coordinates to map coordinates for a specific floor
     */
    fun convertBeaconToLngLat(beaconX: Double, beaconY: Double, floorData: FloorData): Point {
        return convertXYToLngLat(beaconX, beaconY, floorData)
    }
    
    /**
     * Gets camera bounds for the museum area
     */
    fun getMuseumBounds(floorData: FloorData): Pair<Point, Point> {
        return Pair(
            Point.fromLngLat(floorData.topLeftLng, floorData.bottomRightLat),  // Southwest
            Point.fromLngLat(floorData.bottomRightLng, floorData.topLeftLat) // Northeast
        )
    }
} 