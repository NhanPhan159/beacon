# Vietnamese Language Variants Implementation

This document explains the implementation of the four Vietnamese language variants in the DNM Beacon app.

## Overview

The app now supports Vietnamese as a single language option with four accent variants:
- **vi-south** (Quảng Nam) - Southern Vietnamese accent
- **vi-north** (Miền Bắc) - Northern Vietnamese accent  
- **vi-central** (Miền Trung) - Central Vietnamese accent
- **vi-human** (Chuẩn) - Standard Vietnamese pronunciation

## Structure

### Language Data Structure

For other languages, the structure remains the same:
```kotlin
data class Language(
    val key: String,    // Language code (e.g., "en", "ja")
    val code: String,   // Language code (same as key)
    val name: String,   // Display name (e.g., "English", "日本語")
    val flagRes: Int    // Flag resource ID
)
```

For Vietnamese, there is a single language option:
```kotlin
data class Language(
    val key: String,    // "vi"
    val code: String,   // "vi"
    val name: String,   // "Tiếng Việt"
    val flagRes: Int    // Vietnamese flag resource
)
```

### Voice Accent System

Each Vietnamese accent variant is associated with a voice accent:

```kotlin
data class VoiceAccent(
    val languageCode: String,  // "vi-south", "vi-north", etc.
    val accentName: String,    // "quang_nam", "northern", etc.
    val displayName: String,   // "Quảng Nam", "Miền Bắc", etc.
    val description: String    // Description of the accent
)
```

## Usage

### 1. Language Selection

The language selector shows Vietnamese as a single option:

```kotlin
// Get all languages (Vietnamese appears as single option)
val languages = LanguageConstants.LANGUAGES

// Check if Vietnamese is selected
val isVietnamese = LanguageState.isVietnameseSelected()

// Get Vietnamese accent variants (for accent selection)
val vietnameseVariants = LanguageConstants.getVietnameseVariants()
```

### 2. State Management

The app manages language and accent separately:

```kotlin
// Set language (Vietnamese appears as single option)
LanguageState.setSelectedLanguage(language)

// Set accent (only available when Vietnamese is selected)
LanguageState.setVoiceAccentByCode("vi-south")

// Get current voice accent
val currentAccent = LanguageState.getCurrentVoiceAccent()

// Check if Vietnamese is selected
val isVietnamese = LanguageState.isVietnameseSelected()
```

### 3. Voice Utils

Use VoiceUtils for voice-related operations:

```kotlin
// Get current voice accent
val accent = VoiceUtils.getCurrentVoiceAccent()

// Get voice parameters for TTS
val params = VoiceUtils.getVoiceParameters()

// Get formatted voice selection text
val text = VoiceUtils.getVoiceSelectionText()

// Get current accent code
val accentCode = VoiceUtils.getCurrentAccentCode()
```

### 4. Text-to-Speech Integration

The VoiceService demonstrates how to use the accent system:

```kotlin
val voiceService = VoiceService(context)

// Speak with current accent
voiceService.speak("Chào mừng bạn đến với Bảo tàng Đà Nẵng")

// Speak with specific accent
voiceService.speakWithAccent("Chào mừng", "vi-south")

// Update voice settings when accent changes
voiceService.updateVoiceSettings()
```

## UI Components

### Language Selector

The language selector dropdown shows:
- **Vietnamese** as a single option with the Vietnamese flag
- **Other Languages** (English, Japanese, Korean, etc.)

Vietnamese accent selection is **not** shown in the language selector.

### Home Screen

The Home Screen includes a Vietnamese accent selector that:
1. **Only appears when Vietnamese is selected**
2. Shows current selected accent information
3. Provides buttons for all four accent variants
4. Updates the voice accent state when selected

## Localization

The localization system handles Vietnamese variants:

```kotlin
// All Vietnamese accents use the same "vi" translations
Strings.get("welcome_message", "vi") // Returns Vietnamese text
```

## Voice Characteristics

Each Vietnamese accent has different voice characteristics:

- **Quảng Nam (Southern)**: Slightly slower speech rate (0.9f), higher pitch (1.1f)
- **Miền Bắc (Northern)**: Normal speech rate (1.0f), normal pitch (1.0f)  
- **Miền Trung (Central)**: Slightly slower speech rate (0.95f), lower pitch (0.95f)
- **Chuẩn (Standard)**: Normal speech rate (1.0f), normal pitch (1.0f)

## User Flow

1. **Language Selection**: User selects "Tiếng Việt" from language selector
2. **Accent Selection**: Vietnamese accent selector appears in Home Screen
3. **Voice Configuration**: User can choose between four accent variants
4. **Voice Usage**: Selected accent is used for all text-to-speech throughout the app

## Future Enhancements

1. **Custom Voice Models**: Integrate with custom TTS models for each accent
2. **Audio Files**: Use pre-recorded audio files for each accent
3. **User Preferences**: Allow users to save preferred accent settings
4. **Regional Content**: Provide region-specific content based on accent selection

## Files Modified

- `LanguageConstants.kt` - Added Vietnamese as single language option with accent variants
- `Strings.kt` - Updated to handle Vietnamese language
- `LanguageState.kt` - Added separate accent state management
- `LanguageSelector.kt` - Simplified to show Vietnamese as single option
- `HomeScreen.kt` - Added Vietnamese accent selector (only when Vietnamese selected)
- `VoiceUtils.kt` - Updated utility class for voice operations
- `VoiceService.kt` - Updated service for TTS with accent support 