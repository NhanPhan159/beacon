package com.example.dnm_beacon.services

data class MediaItem(
    val id: String,
    val url: String,
    val duration: Int?,
    val name: String,
    val type: String, // "peripheral" or "artifact"
    val imageUrl: String? = null
)