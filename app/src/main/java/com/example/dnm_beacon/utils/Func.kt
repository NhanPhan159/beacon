package com.example.dnm_beacon.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.example.dnm_beacon.constants.LanguageConstants
import com.example.dnm_beacon.services.MediaItem
import com.example.dnm_beacon.sync.database.ArtifactLocalization
import com.example.dnm_beacon.sync.database.PeripheralLocalization

object Func {
    fun getMediaItemFromLocalizedPeripheral(peripheral: PeripheralLocalization): MediaItem? {
        val audioUrl = peripheral.descriptionAudioUrl

        if (!audioUrl.isNullOrBlank()) {
            val mediaItem =
                    MediaItem(
                            id = peripheral.peripheralId,
                            url = audioUrl,
                            duration = peripheral.descriptionAudioDuration,
                            name = peripheral.name,
                            type = "peripheral",
                            imageUrl = peripheral.imgSrcList
                    )
            return mediaItem
        }
        return null
    }

    fun getMediaItemFromLocalizedArtifact(artifact: ArtifactLocalization): MediaItem? {
        val audioUrl = artifact.descriptionAudioUrl

        if (!audioUrl.isNullOrBlank()) {
            val mediaItem =
                    MediaItem(
                            id = artifact.artifactId,
                            url = audioUrl,
                            duration = artifact.descriptionAudioDuration,
                            name = artifact.title,
                            type = "artifact",
                            imageUrl = artifact.imgSrcList
                    )
            return mediaItem
        }
        return null
    }

    /**
     * Formats duration in seconds to a human-readable string based on language
     * @param seconds Duration in seconds
     * @param locale Language code (e.g., "vi", "en", "ja", "ko", etc.)
     * @return Formatted duration string
     */
    fun formatDuration(seconds: Int?, locale: String): String {
        if (seconds == null) return "--"

        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60

        val result = mutableListOf<String>()

        // Handle Vietnamese variants by mapping them to base "vi"
        val effectiveLocale =
                if (LanguageConstants.isVietnamese(locale)) {
                    "vi"
                } else {
                    locale
                }

        when (effectiveLocale) {
            "vi" -> {
                if (hours > 0) result.add("${hours}h")
                if (minutes > 0) result.add("${minutes}m")
                if (secs > 0) result.add("${secs}s")
            }
            "en" -> {
                if (hours > 0) result.add("${hours}h")
                if (minutes > 0) result.add("${minutes}m")
                if (secs > 0) result.add("${secs}s")
            }
            "ja" -> {
                if (hours > 0) result.add("${hours}時間")
                if (minutes > 0) result.add("${minutes}分")
                if (secs > 0) result.add("${secs}秒")
            }
            "ko" -> {
                if (hours > 0) result.add("${hours}시간")
                if (minutes > 0) result.add("${minutes}분")
                if (secs > 0) result.add("${secs}초")
            }
            "ar" -> {
                if (hours > 0) result.add("${hours} س")
                if (minutes > 0) result.add("${minutes} د")
                if (secs > 0) result.add("${secs} ث")
            }
            "es", "fr", "it", "pl", "de" -> {
                if (hours > 0) result.add("${hours}h")
                if (minutes > 0) result.add("${minutes}m")
                if (secs > 0) result.add("${secs}s")
            }
            "zh" -> {
                if (hours > 0) result.add("${hours}小时")
                if (minutes > 0) result.add("${minutes}分钟")
                if (secs > 0) result.add("${secs}秒")
            }
            "hi" -> {
                if (hours > 0) result.add("${hours} घ")
                if (minutes > 0) result.add("${minutes} मि")
                if (secs > 0) result.add("${secs} से")
            }
            "fi" -> {
                if (hours > 0) result.add("${hours}t")
                if (minutes > 0) result.add("${minutes}min")
                if (secs > 0) result.add("${secs}s")
            }
            "th" -> {
                if (hours > 0) result.add("${hours} ชม")
                if (minutes > 0) result.add("${minutes} น")
                if (secs > 0) result.add("${secs} ว")
            }
            "ru" -> {
                if (hours > 0) result.add("${hours}ч")
                if (minutes > 0) result.add("${minutes}м")
                if (secs > 0) result.add("${secs}с")
            }
            "pt" -> {
                if (hours > 0) result.add("${hours}h")
                if (minutes > 0) result.add("${minutes}m")
                if (secs > 0) result.add("${secs}s")
            }
            else -> return "Unsupported language"
        }

        return if (result.isEmpty()) {
            "0s"
        } else {
            val separator = if (effectiveLocale == "ja" || effectiveLocale == "zh") "" else " "
            result.joinToString(separator)
        }
    }

    fun formatTime(milliseconds: Int): String {
        val seconds = milliseconds / 1000
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return "${minutes}:${remainingSeconds.toString().padStart(2, '0')}"
    }
}

inline val Int.dp: Dp
    @Composable get() = with(LocalDensity.current) { this@dp.toDp() }

inline val Dp.px: Float
    @Composable get() = with(LocalDensity.current) { this@px.toPx() }

inline val Int.px: Dp
    @Composable get() = with(LocalDensity.current) { this@px.toDp() }
