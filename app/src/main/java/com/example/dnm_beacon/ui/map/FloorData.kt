package com.example.dnm_beacon.ui.map

import androidx.annotation.DrawableRes

/**
 * Represents different floors in the museum
 */
enum class Floor(val displayName: String, val level: Int) {
    GROUND_FLOOR("Ground Floor", 1),
    FIRST_FLOOR("1st Floor", 2),
    SECOND_FLOOR("2nd Floor", 3)
}

/**
 * Data class containing floor-specific information
 */
data class FloorData(
    val floor: Floor,
    @DrawableRes val imageResId: Int,
    val topLeftLat: Double = 21.0285,
    val topLeftLng: Double = 105.8335,
    val bottomRightLat: Double = 21.0271,
    val bottomRightLng: Double = 105.835,
    val imageWidth: Int = 1234,
    val imageHeight: Int = 1368,
    val offsetY: Int = 271
) 