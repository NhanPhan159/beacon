package com.example.dnm_beacon.utils

import com.example.dnm_beacon.constants.LanguageConstants
import com.example.dnm_beacon.constants.VoiceAccent
import com.example.dnm_beacon.state.LanguageState

object VoiceUtils {
    
    /**
     * Get the current voice accent for text-to-speech or audio playback
     */
    fun getCurrentVoiceAccent(): VoiceAccent? {
        return LanguageState.getCurrentVoiceAccent()
    }
    
    /**
     * Get the voice accent name for the current language
     */
    fun getCurrentAccentName(): String {
        val accent = getCurrentVoiceAccent()
        return accent?.accentName ?: "northern"
    }
    
    /**
     * Get the display name for the current voice accent
     */
    fun getCurrentAccentDisplayName(): String {
        val accent = getCurrentVoiceAccent()
        return accent?.displayName ?: "Miền Bắc"
    }
    
    /**
     * Check if Vietnamese is currently selected
     */
    fun isVietnameseSelected(): Boolean {
        return LanguageState.isVietnameseSelected()
    }
    
    /**
     * Get the language code for voice synthesis
     * For Vietnamese, returns "vi" with accent information
     */
    fun getVoiceLanguageCode(): String {
        val currentLanguage = LanguageState.selectedLanguage
        return if (currentLanguage.code == "vi") {
            "vi" // Base Vietnamese language code
        } else {
            currentLanguage.code
        }
    }
    
    /**
     * Get voice parameters for text-to-speech
     * This can be extended to include pitch, rate, and other voice characteristics
     */
    fun getVoiceParameters(): Map<String, Any> {
        val accent = getCurrentVoiceAccent()
        return mapOf(
            "language" to getVoiceLanguageCode(),
            "accent" to (accent?.accentName ?: "northern"),
            "displayName" to (accent?.displayName ?: "Miền Bắc"),
            "description" to (accent?.description ?: "Northern Vietnamese accent")
        )
    }
    
    /**
     * Get a formatted string for voice selection display
     */
    fun getVoiceSelectionText(): String {
        val accent = getCurrentVoiceAccent()
        return if (accent != null) {
            "🎤 ${accent.displayName} - ${accent.description}"
        } else {
            "🎤 Miền Bắc - Northern Vietnamese accent"
        }
    }
    
    /**
     * Get the current accent code (e.g., "vi-south", "vi-north", etc.)
     */
    fun getCurrentAccentCode(): String {
        return LanguageState.getCurrentAccentCode()
    }
} 
 