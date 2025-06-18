package com.example.dnm_beacon.constants

import com.example.dnm_beacon.R

data class Language(
    val key: String,
    val code: String,
    val name: String,
    val flagRes: Int
)

data class VoiceAccent(
    val languageCode: String,
    val accentName: String,
    val displayName: String,
    val description: String
)

object LanguageConstants {
    
    val LANGUAGE_NAMES = mapOf(
        // Vietnamese (single option for language selector)
        "vi" to "Tiếng Việt",
        // Other languages
        "en" to "English",
        "ja" to "日本語",
        "ko" to "한국어",
        "zh" to "中文",
        "pl" to "Polski",
        "de" to "Deutsch",
        "it" to "Italiano",
        "fi" to "Suomi",
        "fr" to "Français",
        "th" to "ไทย",
        "ru" to "Русский",
        "es" to "Español",
        "hi" to "हिन्दी",
        "pt" to "Português"
    )
    
    val LANGUAGE_FLAGS = mapOf(
        // Vietnamese
        "vi" to R.drawable.vi,
        // Other languages
        "en" to R.drawable.en,
        "ja" to R.drawable.ja,
        "ko" to R.drawable.ko,
        "zh" to R.drawable.zh,
        "pl" to R.drawable.pl,
        "de" to R.drawable.de,
        "it" to R.drawable.it,
        "fi" to R.drawable.fi,
        "fr" to R.drawable.fr,
        "th" to R.drawable.th,
        "ru" to R.drawable.ru,
        "es" to R.drawable.es,
        "hi" to R.drawable.hi,
        "pt" to R.drawable.pt
    )
    
    val LANGUAGES = LANGUAGE_NAMES.map { (code, name) ->
        Language(
            key = code,
            code = code,
            name = name,
            flagRes = LANGUAGE_FLAGS[code] ?: R.drawable.vi
        )
    }
    
    val DEFAULT_LANGUAGE = LANGUAGES.first { it.code == "vi" }
    
    // Vietnamese variants for accent selection (not shown in language selector)
    val VIETNAMESE_VARIANTS = listOf(
        "vi-south",
        "vi-north", 
        "vi-central",
        "vi-human"
    )
    
    // Voice accent definitions for Vietnamese variants
    val VIETNAMESE_ACCENTS = listOf(
        VoiceAccent(
            languageCode = "vi-south",
            accentName = "quang_nam",
            displayName = "Quảng Nam",
            description = "Southern Vietnamese accent (Quảng Nam region)"
        ),
        VoiceAccent(
            languageCode = "vi-north",
            accentName = "northern",
            displayName = "Miền Bắc",
            description = "Northern Vietnamese accent"
        ),
        VoiceAccent(
            languageCode = "vi-central",
            accentName = "central",
            displayName = "Miền Trung",
            description = "Central Vietnamese accent"
        ),
        VoiceAccent(
            languageCode = "vi-human",
            accentName = "standard",
            displayName = "Chuẩn",
            description = "Standard Vietnamese pronunciation"
        )
    )
    
    fun getLanguageByCode(code: String): Language {
        return LANGUAGES.find { it.code == code } ?: DEFAULT_LANGUAGE
    }
    
    // Helper function to get Vietnamese variants (for accent selection)
    fun getVietnameseVariants(): List<Language> {
        return VIETNAMESE_VARIANTS.map { variantCode ->
            val accent = getVoiceAccent(variantCode)
            Language(
                key = variantCode,
                code = variantCode,
                name = accent?.displayName ?: variantCode,
                flagRes = R.drawable.vi
            )
        }
    }
    
    // Helper function to check if a language code is Vietnamese
    fun isVietnamese(code: String): Boolean {
        return code == "vi" || code.startsWith("vi-")
    }
    
    // Helper function to get voice accent for a language code
    fun getVoiceAccent(languageCode: String): VoiceAccent? {
        return VIETNAMESE_ACCENTS.find { it.languageCode == languageCode }
    }
    
    // Helper function to get all voice accents
    fun getAllVoiceAccents(): List<VoiceAccent> {
        return VIETNAMESE_ACCENTS
    }
} 