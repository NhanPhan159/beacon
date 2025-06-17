# Floor Plan Image Setup

## How to add your actual floor plan image:

1. **Prepare your floor plan image:**
   - Export your floor plan as a PNG or JPG image
   - Recommended size: 1234x1368 pixels (as defined in MapConstants)
   - Ensure the image shows your museum layout clearly

2. **Add the image to your project:**
   - Place your floor plan image file in `app/src/main/res/drawable/`
   - Name it something like `museum_floor_plan.png`

3. **Update the code:**
   - In `MapComponent.kt`, replace:
     ```kotlin
     R.drawable.floor_plan_placeholder
     ```
   - With:
     ```kotlin
     R.drawable.museum_floor_plan  // Your actual image name
     ```

4. **Verify coordinates:**
   - Check that the coordinates in `MapConstants.kt` match your museum's location
   - Update the lat/lng values if needed:
     ```kotlin
     private const val TOP_LEFT_LAT = 21.0285     // Your museum's north latitude
     private const val TOP_LEFT_LNG = 105.8335    // Your museum's west longitude
     private const val BOTTOM_RIGHT_LAT = 21.0271 // Your museum's south latitude
     private const val BOTTOM_RIGHT_LNG = 105.835 // Your museum's east longitude
     ```

## Current setup:
- **Placeholder image**: `floor_plan_placeholder.xml` (grey rectangle)
- **Map coordinates**: Set for Da Nang Museum
- **Image dimensions**: 1234x1368 with 271px Y offset

## Testing:
- The image overlay should appear on the map at the specified coordinates
- Use the MapViewModel methods to navigate to beacon locations
- Test zoom levels (16-20) and camera bounds 