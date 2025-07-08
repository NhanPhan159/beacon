# Beacon States Documentation

## Overview

The `MapScreen` component manages three distinct beacon states that handle different aspects of beacon interaction and audio playback in the museum navigation app. These states work together to provide a seamless user experience across different app modes (AUTO and DISCOVERY).

## State Definitions

### 1. `currentBeacon` - Primary Beacon Detection State

**Type:** `PeripheralLocalization?`

**Purpose:** Represents the currently detected beacon based on proximity and RSSI threshold.

**Data Source:**
- Derived from `mapViewModel.currentBeaconId.value`
- Fetched from database using `syncViewModel.getLocalizedPeripheralById()`

**Lifecycle:**
```kotlin
LaunchedEffect(currentBeaconId, langCode) {
    currentBeaconId?.let { beaconId ->
        // Fetch localized peripheral data from database
        val beacon = syncViewModel.getLocalizedPeripheralById(beaconId, langCode)
        currentBeacon = beacon
    } ?: run { currentBeacon = null }
}
```

**Key Characteristics:**
- **Real-time updates:** Changes when user moves between beacons
- **Language-aware:** Fetched with current language code for localization
- **Auto-mode trigger:** When set, automatically switches to DETAIL content type
- **Floor switching:** In AUTO mode, triggers automatic floor switching to beacon's location
- **Null state:** Set to null when no beacons are detected

**Usage:**
- Primary source for beacon information display
- Triggers UI state changes (content type, focus beacon)
- Used for automatic navigation in AUTO mode

---

### 2. `currentAudioBeacon` - Audio Playback State

**Type:** `PeripheralLocalization?`

**Purpose:** Represents the beacon whose audio content is currently playing or was last played.

**Data Source:**
- Derived from `playlistService.currentItem.collectAsState()`
- Fetched from database using the audio item's ID

**Lifecycle:**
```kotlin
LaunchedEffect(currentItemAudio, langCode) {
    currentItemAudio?.let { itemAudio ->
        val localizedItem = syncViewModel.getLocalizedPeripheralById(itemAudio.id, langCode)
        localizedItem?.let { item -> currentAudioBeacon = item }
    }
}
```

**Key Characteristics:**
- **Audio-driven:** Updates based on what's currently playing in the media service
- **Independent of proximity:** Can be different from `currentBeacon` when user manually selects audio
- **Playlist integration:** Tracks the currently playing item from the playlist service
- **Back navigation:** Used for "back to current audio" functionality

**Usage:**
- Enables users to return to the beacon associated with currently playing audio
- Provides context for audio playback controls
- Used in the "back to current audio" button functionality

---

### 3. `focusBeacon` - UI Focus State

**Type:** `PeripheralLocalization?`

**Purpose:** Represents the beacon currently focused in the UI, typically shown in detail cards or bottom sheets.

**Data Source:**
- Set by user interactions (marker clicks, list selections)
- Can be derived from `currentBeacon` or `currentAudioBeacon`

**Lifecycle:**
```kotlin
LaunchedEffect(currentBeacon) {
    currentBeacon?.let { beacon ->
        contentType = BottomSheetContent.DETAIL
        focusBeacon = beacon
    }
}
```

**Key Characteristics:**
- **User-driven:** Primarily set by explicit user actions
- **UI-focused:** Controls what's displayed in detail views
- **Temporary:** Can be different from both `currentBeacon` and `currentAudioBeacon`
- **Dismissible:** Can be cleared when detail views are dismissed

**Usage:**
- Controls the content of `BeaconDetailFloatingCard`
- Manages detail view visibility and content
- Enables users to focus on specific beacons regardless of proximity or audio state

---

## State Relationships and Interactions

### State Hierarchy

```
currentBeacon (Proximity-based)
    ↓ (Auto-trigger)
focusBeacon (UI-focused)
    ↓ (User interaction)
currentAudioBeacon (Audio-based)
```

### Common Scenarios

#### 1. Normal AUTO Mode Operation
```
User approaches beacon → currentBeacon updates → focusBeacon set → detail card shows
```

#### 2. Manual Beacon Selection (DISCOVERY Mode)
```
User clicks marker → focusBeacon set → audio starts → currentAudioBeacon updates
```

#### 3. Audio Navigation
```
Audio playing → currentAudioBeacon set → user clicks "back to audio" → focusBeacon = currentAudioBeacon
```

#### 4. State Synchronization
```
currentBeacon changes → focusBeacon automatically updates (in AUTO mode)
currentAudioBeacon changes → available for "back to audio" functionality
```

### State Transitions

| Trigger | currentBeacon | currentAudioBeacon | focusBeacon | UI Action |
|---------|---------------|-------------------|-------------|-----------|
| Beacon detected | ✅ Updates | ❌ No change | ✅ Auto-set | Show detail card |
| Audio starts | ❌ No change | ✅ Updates | ❌ No change | Update audio controls |
| User clicks marker | ✅ Updates | ❌ No change | ✅ Set to clicked | Show detail card |
| User clicks "back to audio" | ❌ No change | ❌ No change | ✅ Set to currentAudioBeacon | Show detail card |
| User dismisses detail | ❌ No change | ❌ No change | ❌ Cleared | Hide detail card |

## Technical Implementation Details

### Data Structure

All three states use `PeripheralLocalization` which contains:
- **Basic info:** ID, name, section, coordinates
- **Localized content:** Description, audio URLs, welcoming text
- **Metadata:** Duration, suggestions, thumbnail images
- **Technical data:** MAC address, RSSI threshold, floor information

### Performance Considerations

- **Caching:** `currentBeacon` and `currentAudioBeacon` are fetched from database with language-specific caching
- **Background processing:** Database operations run on IO dispatcher
- **UI updates:** State changes are applied on Main dispatcher
- **Memory management:** States are nullable to handle edge cases

### Error Handling

- **Database failures:** States are set to null on database errors
- **Network issues:** Graceful degradation when audio URLs are unavailable
- **Invalid data:** Null checks prevent crashes from malformed beacon data

## Best Practices

1. **State consistency:** Always validate state relationships before UI updates
2. **Language handling:** Ensure all states use the same language code
3. **Performance:** Use background processing for database operations
4. **User experience:** Provide clear visual feedback for state changes
5. **Error recovery:** Handle null states gracefully in UI components

## Related Components

- **MapViewModel:** Manages `currentBeaconId` state
- **MediaPlaylistService:** Provides audio playback state
- **BeaconDetailFloatingCard:** Displays focused beacon details
- **StoryListBottomSheet:** Manages beacon list and selection
- **SyncViewModel:** Provides database access for beacon data