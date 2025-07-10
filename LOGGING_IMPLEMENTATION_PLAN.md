# Logging Implementation Plan

## Overview
This document outlines the implementation of user action logging for the DNM Beacon App. The logging system tracks four key user actions for analytics and session management.

## Logging Actions Implemented

### 1. **CHANGE_MODE** - Switch between Auto & Manual modes
- **Action Type**: `ELogModeAction.CHANGE_MODE`
- **Value**: "Auto" or "Discovery"
- **Location**: `MapViewModel.setAppMode()`
- **Trigger**: User clicks on mode selection cards in HomeScreen
- **Status**: ✅ **IMPLEMENTED**

### 2. **SELECT_ARTIFACT** - Select artifact on press
- **Action Type**: `ELogModeAction.SELECT_ARTIFACT`
- **Value**: Artifact ID
- **Location**: `PeripheralDetailScreen.handleArtifactClick()`
- **Trigger**: User clicks on artifact in peripheral detail view
- **Status**: ✅ **IMPLEMENTED**

### 3. **SELECT_SECTION** - Select section in homepage
- **Action Type**: `ELogModeAction.SELECT_SECTION`
- **Value**: Section ID
- **Location**: `HomeScreen.LocalizedSectionCard`
- **Trigger**: User clicks on section card in home screen
- **Behavior**: 
  - Logs the section selection
  - Navigates to map screen
  - Switches to the correct floor
  - Focuses camera on section coordinates (x, y)
- **Status**: ✅ **IMPLEMENTED**

### 4. **SELECT_PERIPHERAL** - Select beacon
- **Action Type**: `ELogModeAction.SELECT_PERIPHERAL`
- **Value**: Peripheral/Beacon ID
- **Location**: `MainNavScreen` marker clicks
- **Trigger**: User clicks on map markers or navigates to peripheral detail
- **Status**: ✅ **IMPLEMENTED**

## Technical Implementation Details

### Core Components
- **SessionManager**: Central logging service with `logAction()` method
- **SessionStorage**: Local storage for log entries using SharedPreferences
- **MapViewModel**: Contains logging methods and context management
- **ELogModeAction**: Enum defining all action types

### Data Flow
1. User performs action in UI
2. UI component calls appropriate logging method
3. `SessionManager.logAction()` creates log entry with timestamp and language
4. Log entry stored locally via `SessionStorage`
5. Logs sent to backend when session ends

### Context Setup
All screens that use logging must set up MapViewModel context:
```kotlin
LaunchedEffect(Unit) {
    mapViewModel.setContext(LocalContext.current)
}
```

## Testing Checklist

### 1. Mode Switching (CHANGE_MODE)
- [ ] Navigate to HomeScreen
- [ ] Click "Auto Mode" card
- [ ] Verify log entry created with value "Auto"
- [ ] Click "Discovery Mode" card  
- [ ] Verify log entry created with value "Discovery"
- [ ] Check logs in SessionStorage

### 2. Section Selection (SELECT_SECTION)
- [ ] Navigate to HomeScreen
- [ ] Click on any section card
- [ ] Verify log entry created with section ID
- [ ] Verify navigation to map screen occurs
- [ ] Verify map switches to correct floor
- [ ] Verify camera focuses on section coordinates
- [ ] Check logs in SessionStorage

### 3. Peripheral Selection (SELECT_PERIPHERAL)
- [ ] Navigate to MapScreen
- [ ] Click on map marker
- [ ] Verify log entry created with peripheral ID
- [ ] Navigate to peripheral detail screen
- [ ] Verify log entry created with peripheral ID
- [ ] Check logs in SessionStorage

### 4. Artifact Selection (SELECT_ARTIFACT)
- [ ] Navigate to peripheral detail screen
- [ ] Click on artifact in the artifact list
- [ ] Verify log entry created with artifact ID
- [ ] Click on same artifact again (should not create duplicate)
- [ ] Click on different artifact
- [ ] Verify log entry created with new artifact ID
- [ ] Check logs in SessionStorage

### 5. Session Management
- [ ] Start a new rental session
- [ ] Perform various actions
- [ ] End the rental session
- [ ] Verify logs are sent to backend
- [ ] Verify local logs are cleared

## Debugging

### View Current Logs
```kotlin
// In development, you can access logs via SessionStorage
val logs = SessionStorage.getSessionLogs(context)
logs.forEach { log ->
    Log.d("LOGS", "${log.action.value}: ${log.value} at ${log.time}")
}
```

### Check Session State
```kotlin
val sessionState = SessionManager.sessionState.value
Log.d("SESSION", "Active session: ${sessionState.currentSession?.sessionId}")
Log.d("SESSION", "Log count: ${sessionState.logs.size}")
```

## Files Modified

1. **PeripheralDetailScreen.kt**
   - Added SessionManager and ELogModeAction imports
   - Added artifact selection logging in `handleArtifactClick()`
   - Added MapViewModel context setup

2. **MapScreen.kt**
   - Added MapViewModel context setup for logging

3. **SessionModels.kt** (already existed)
   - Contains ELogModeAction enum and data models

4. **SessionManager.kt** (already existed)
   - Contains core logging functionality

5. **MapViewModel.kt** (already existed)
   - Contains logging methods and context management

## Notes

- All logging requires Android API level 26+ (Android 8.0)
- Logs include current language code and ISO timestamp
- Logs are stored locally until session ends
- Duplicate artifact selections are handled gracefully
- Session logging is independent of sync system
- Logs are automatically sent to backend when rental session ends

## Future Enhancements

1. Add logging for additional user actions (e.g., audio controls, language changes)
2. Implement real-time log streaming to backend
3. Add log analytics dashboard
4. Implement log retention policies
5. Add log export functionality for debugging 