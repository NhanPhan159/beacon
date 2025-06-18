package com.example.dnm_beacon.services

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.example.dnm_beacon.utils.VoiceUtils
import com.example.dnm_beacon.constants.LanguageConstants
import java.util.*

/**
 * Service for handling text-to-speech with Vietnamese accent support
 * This is a sample implementation showing how to use the voice accent system
 */
class VoiceService(private val context: Context) {
    
    private var textToSpeech: TextToSpeech? = null
    private var isInitialized = false
    
    init {
        initializeTextToSpeech()
    }
    
    private fun initializeTextToSpeech() {
        textToSpeech = TextToSpeech(context) { status ->
            isInitialized = status == TextToSpeech.SUCCESS
            if (isInitialized) {
                setupVoiceForCurrentAccent()
            }
        }
    }
    
    /**
     * Setup voice parameters based on current selected accent
     */
    private fun setupVoiceForCurrentAccent() {
        if (!isInitialized) return
        
        val voiceParams = VoiceUtils.getVoiceParameters()
        val languageCode = voiceParams["language"] as String
        val accentName = voiceParams["accent"] as String
        
        // Set language
        val locale = when (languageCode) {
            "vi" -> Locale("vi", "VN")
            "en" -> Locale.US
            "ja" -> Locale.JAPAN
            "ko" -> Locale.KOREA
            "zh" -> Locale.CHINESE
            else -> Locale.getDefault()
        }
        
        val result = textToSpeech?.setLanguage(locale)
        
        // For Vietnamese, we can set different voice characteristics based on accent
        if (languageCode == "vi") {
            setVietnameseAccentVoice(accentName)
        }
        
        // Set speech rate and pitch based on accent
        setVoiceCharacteristics(accentName)
    }
    
    /**
     * Set voice characteristics for Vietnamese accents
     */
    private fun setVietnameseAccentVoice(accentName: String) {
        when (accentName) {
            "quang_nam" -> {
                // Southern accent characteristics
                textToSpeech?.setSpeechRate(0.9f) // Slightly slower
                textToSpeech?.setPitch(1.1f) // Slightly higher pitch
            }
            "northern" -> {
                // Northern accent characteristics
                textToSpeech?.setSpeechRate(1.0f) // Normal speed
                textToSpeech?.setPitch(1.0f) // Normal pitch
            }
            "central" -> {
                // Central accent characteristics
                textToSpeech?.setSpeechRate(0.95f) // Slightly slower
                textToSpeech?.setPitch(0.95f) // Slightly lower pitch
            }
            "standard" -> {
                // Standard pronunciation
                textToSpeech?.setSpeechRate(1.0f) // Normal speed
                textToSpeech?.setPitch(1.0f) // Normal pitch
            }
        }
    }
    
    /**
     * Set general voice characteristics
     */
    private fun setVoiceCharacteristics(accentName: String) {
        // You can customize these based on your needs
        when (accentName) {
            "quang_nam" -> {
                // Southern Vietnamese characteristics
                textToSpeech?.setSpeechRate(0.9f)
                textToSpeech?.setPitch(1.1f)
            }
            "northern" -> {
                // Northern Vietnamese characteristics
                textToSpeech?.setSpeechRate(1.0f)
                textToSpeech?.setPitch(1.0f)
            }
            "central" -> {
                // Central Vietnamese characteristics
                textToSpeech?.setSpeechRate(0.95f)
                textToSpeech?.setPitch(0.95f)
            }
            "standard" -> {
                // Standard characteristics
                textToSpeech?.setSpeechRate(1.0f)
                textToSpeech?.setPitch(1.0f)
            }
        }
    }
    
    /**
     * Speak text with current accent settings
     */
    fun speak(text: String, utteranceId: String? = null) {
        if (!isInitialized) {
            setupVoiceForCurrentAccent()
        }
        
        textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }
    
    /**
     * Speak text with specific accent
     */
    fun speakWithAccent(text: String, accentCode: String, utteranceId: String? = null) {
        // Temporarily set accent
        val accent = LanguageConstants.getVoiceAccent(accentCode)
        if (accent != null) {
            setVietnameseAccentVoice(accent.accentName)
            textToSpeech?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
            // Reset to current accent
            setupVoiceForCurrentAccent()
        }
    }
    
    /**
     * Get available voices for current language
     */
    fun getAvailableVoices(): List<Voice> {
        return textToSpeech?.voices?.filter { voice ->
            val currentLanguage = VoiceUtils.getVoiceLanguageCode()
            voice.locale.language == currentLanguage
        } ?: emptyList()
    }
    
    /**
     * Check if text-to-speech is ready
     */
    fun isReady(): Boolean {
        return isInitialized
    }
    
    /**
     * Update voice settings when language/accent changes
     */
    fun updateVoiceSettings() {
        if (isInitialized) {
            setupVoiceForCurrentAccent()
        }
    }
    
    /**
     * Clean up resources
     */
    fun shutdown() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        isInitialized = false
    }
} 