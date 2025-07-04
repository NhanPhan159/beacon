package com.example.dnm_beacon.state

import androidx.compose.runtime.*
import com.example.dnm_beacon.constants.Language
import com.example.dnm_beacon.constants.LanguageConstants
import com.example.dnm_beacon.constants.VoiceAccent

object LanguageState {
    private var _selectedLanguage by mutableStateOf(LanguageConstants.DEFAULT_LANGUAGE)
    private var _selectedVoiceAccent by mutableStateOf<VoiceAccent?>(null)
    
    val selectedLanguage: Language
        get() = _selectedLanguage
    
    val selectedVoiceAccent: VoiceAccent?
        get() = _selectedVoiceAccent
    
    fun setSelectedLanguage(language: Language) {
        _selectedLanguage = language
        
        // If Vietnamese is selected and no accent is set, set default accent to Northern
        if (language.code == "vi" && _selectedVoiceAccent == null) {
            _selectedVoiceAccent = LanguageConstants.getVoiceAccent("vi-north")
        }
        
        // Clear accent if non-Vietnamese language is selected
        if (language.code != "vi") {
            _selectedVoiceAccent = null
        }
    }
    
    fun setSelectedLanguageByCode(code: String) {
        _selectedLanguage = LanguageConstants.getLanguageByCode(code)
        
        // If Vietnamese is selected and no accent is set, set default accent to Northern
        if (code == "vi" && _selectedVoiceAccent == null) {
            _selectedVoiceAccent = LanguageConstants.getVoiceAccent("vi-north")
        }
        
        // Clear accent if non-Vietnamese language is selected
        if (code != "vi") {
            _selectedVoiceAccent = null
        }
    }
    
    fun setVoiceAccent(accent: VoiceAccent) {
        _selectedVoiceAccent = accent
        // Don't change the language - keep it as "vi"
    }
    
    fun setVoiceAccentByCode(accentCode: String) {
        val accent = LanguageConstants.getVoiceAccent(accentCode)
        if (accent != null) {
            _selectedVoiceAccent = accent
        }
    }
    
    fun getCurrentVoiceAccent(): VoiceAccent? {
        return _selectedVoiceAccent
    }
    
    fun isVietnameseSelected(): Boolean {
        return _selectedLanguage.code == "vi"
    }
    
    fun getCurrentAccentCode(): String {
        return _selectedVoiceAccent?.languageCode ?: "vi-north"
    }
    
    /**
     * Get the current language code for API requests
     * Returns voice accent code for Vietnamese (e.g., "vi-south"), simple code for others
     */
    fun getCurrentLanguageCode(): String {
        return if (isVietnameseSelected()) {
            getCurrentAccentCode()
        } else {
            selectedLanguage.code
        }
    }
}

@Composable
fun rememberLanguageState(): Language {
    return LanguageState.selectedLanguage
}

@Composable
fun rememberVoiceAccentState(): VoiceAccent? {
    return LanguageState.selectedVoiceAccent
}

@Composable
fun rememberLanguageCode(): String {
    return LanguageState.getCurrentLanguageCode()
}