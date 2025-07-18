# Adjacency Filtering Implementation

## Overview

The beacon scanning system now implements **conditional hard filter adjacency logic** to improve spatial continuity and prevent sudden jumps to distant beacons.

## How It Works

### 1. **Conditional Hard Filter**
- **When a previous top MAC exists** AND adjacent beacons are found: Only adjacent beacons (and the beacon itself) are considered
- **When no previous top MAC exists** OR no adjacent beacons are found: All recent beacons are considered (fallback)

### 2. **Beacon Selection Process**
1. **Signal Strength Filter**: Only beacons with RSSI >= threshold (default: -70 dBm)
2. **Recency Filter**: Only beacons updated within timeout period (default: 10 seconds)
3. **Adjacency Filter**: If previous top MAC exists, only consider adjacent beacons
4. **RSSI Sorting**: Sort remaining beacons by signal strength (highest first)
5. **Update Tracking**: Store the new top MAC for next iteration

### 3. **Configuration**
```kotlin
data class ScanConfig(
    val rssiThreshold: Int = -70,           // Minimum RSSI for consideration
    val beaconTimeoutMs: Long = 10000L,     // Recent updates timeout
    val enableAdjacencyFilter: Boolean = true // Enable/disable feature
)
```

## Implementation Details

### Files Modified
- `BeaconAdjacency.kt` - Adjacency data and helper functions
- `DnmBeaconManager.kt` - Main filtering logic
- `ScanConfig.kt` - Configuration parameters

### Key Methods
- `applyAdjacencyFilter()` - Implements the conditional filtering logic
- `BeaconAdjacency.areAdjacent()` - Checks if two beacons are adjacent
- `BeaconAdjacency.getAdjacentBeacons()` - Gets all adjacent beacons for a given MAC

## Adjacency Data

### Production Environment
- Full adjacency map with all beacon relationships
- Covers both floors of the museum
- Maps each beacon MAC to its adjacent beacon MACs

### Staging Environment
- Simplified adjacency map for testing
- Uses a small set of test beacons
- Automatically selected based on `AppConstants.isDev`

## Benefits

1. **Spatial Continuity**: Prevents sudden jumps to distant beacons
2. **Stable Navigation**: Maintains consistent user experience
3. **Fallback Safety**: Never gets stuck if no adjacent beacons are found
4. **Configurable**: Can be enabled/disabled and tuned via configuration

## Logging

The system provides detailed logging for debugging:
- Number of beacons processed at each stage
- Adjacency filtering decisions
- Beacon selection results
- Top MAC updates

## Example Flow

```
1. Scan discovers 8 beacons
2. Signal filter: 5 beacons with RSSI >= -70
3. Recency filter: 4 beacons updated within 10s
4. Adjacency filter: 2 beacons adjacent to last top MAC
5. RSSI sort: Beacon A (-45 dBm), Beacon B (-52 dBm)
6. Update: Last top MAC = Beacon A
7. Result: 2 adjacent beacons returned
```

## Testing

To test the adjacency filtering:
1. Enable debug logging
2. Move between adjacent beacon areas
3. Verify only adjacent beacons are selected
4. Test fallback when no adjacent beacons are found 