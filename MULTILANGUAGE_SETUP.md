# Multilanguage Support Documentation

## Overview
This project uses the existing Kotlin-based localization system with the `Strings.kt` file. Only UI elements are localized, while content (stories, playlist items) will be fetched from the server in the appropriate language.

## Localization System
- **File**: `app/src/main/java/com/example/dnm_beacon/localization/Strings.kt`
- **Usage**: `stringResource("key")` composable function
- **Languages Supported**: Vietnamese, English, Japanese, Korean, Chinese, French, German, Spanish, Thai

## Localized UI Elements

### MapScreen
- **Mode toggles**: Auto/Explore mode button text
- **Content descriptions**: For accessibility (search icon, menu button)
- **Sheet titles**: Story List / Playlist headers

### Bottom Sheet Components
- **Titles**: "Danh sách câu chuyện" / "Story List" and "Danh sách phát" / "Playlist"
- **Status labels**: "Đang phát" / "Playing" and "Chờ" / "Waiting" for playlist items

## What's NOT Localized
Content that will be fetched from the server:
- Story titles, subtitles, and durations
- Playlist item titles and durations  
- Any dynamic content from the backend

Symbols that are universal:
- Icons (★, ▶, ⚙, ⏮, ⏭, etc.)
- Playing indicator "P"

## Added Strings in Strings.kt

```kotlin
// MapScreen UI strings
"auto_mode_short" -> "Tự động"/"Auto"/etc.
"explore_mode_short" -> "Khám phá"/"Explore"/etc.
"switch_to_explore_mode" -> accessibility description
"back_to_story_list" -> accessibility description  
"cycle_sheet_size" -> accessibility description

// Bottom sheet titles
"story_list_title" -> "Danh sách câu chuyện"/"Story List"/etc.
"playlist_title" -> "Danh sách phát"/"Playlist"/etc.

// Playlist status (UI elements only)
"playlist_status_playing" -> "Đang phát"/"Playing"/etc.
"playlist_status_waiting" -> "Chờ"/"Waiting"/etc.
```

## Usage Examples

```kotlin
// In MapScreen
Text(
    if (currentAppMode == AppMode.AUTO) 
        stringResource("auto_mode_short") 
    else 
        stringResource("explore_mode_short")
)

// In StoryListBottomSheet
Text(
    text = when (contentType) {
        BottomSheetContent.STORY_LIST -> stringResource("story_list_title")
        BottomSheetContent.PLAYLIST -> stringResource("playlist_title")
    }
)

// Hardcoded content (will be replaced with server data)
val storyItems = listOf(
    Triple("Bức tường ảnh", "2 phút 27 giây", "Mở đầu"), // From server
    // ...
)
```

## Language Detection
The system automatically detects language from:
1. Current language state in the app
2. Falls back to English, then Vietnamese if translation not available
3. Supports Vietnamese variants mapping to base "vi" translations

## Benefits of This Approach
1. **Consistent with existing system**: Uses the established Strings.kt pattern
2. **Efficient**: Only localizes UI elements, not server content
3. **Scalable**: Easy to add new UI strings
4. **Performance**: No unnecessary localization of dynamic content
5. **Maintainable**: Clear separation between UI and content strings

## Testing
Change the app language state and verify:
- Mode toggle buttons show correct text
- Bottom sheet titles update properly
- Content remains in original language (will be handled by server)
- Accessibility descriptions are properly translated

 