package com.example.dnm_beacon.utils

import com.example.dnm_beacon.services.MediaItem
import com.example.dnm_beacon.sync.database.PeripheralLocalization

object Func {
    fun getMediaItemFromLocalizedPeripheral(peripheral: PeripheralLocalization): MediaItem? {
        val audioUrl = peripheral.descriptionAudioUrl

        if (!audioUrl.isNullOrBlank()) {
            val mediaItem = MediaItem(
                id = peripheral.peripheralId,
                url = audioUrl,
                duration = peripheral.descriptionAudioDuration,
                name = peripheral.name,
                type = "peripheral"
            )
            return mediaItem
        }
        return null
    }
}