package com.example.dnm_beacon.ui.components.bottomsheet

enum class BottomSheetSnapPoint(val percentage: Float) {
    MINIMIZED(0.25f),    // 25%
    MEDIUM(0.40f),       // 40%
    EXPANDED(0.80f)      // 80%
}

enum class BottomSheetContent {
    STORY_LIST,
    PLAYLIST
}

data class PlaylistItem(
    val title: String,
    val status: String,
    val duration: String,
    val progress: Float,
    val isPlaying: Boolean
)

data class LocalizedStoryItem(
    val id: String,
    val title: String,
    val sectionName: String,
    val duration: String
) 