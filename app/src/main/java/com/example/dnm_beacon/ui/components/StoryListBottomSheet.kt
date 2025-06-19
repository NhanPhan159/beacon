package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import kotlin.math.abs

enum class BottomSheetSnapPoint(val percentage: Float) {
    MINIMIZED(0.20f),    // 20%
    MEDIUM(0.40f),       // 40%
    EXPANDED(0.80f)      // 80%
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryListBottomSheet(
    currentSnapPoint: BottomSheetSnapPoint,
    onSnapPointChange: (BottomSheetSnapPoint) -> Unit,
) {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeight = with(density) { configuration.screenHeightDp.dp }
    
    // Track if we're currently dragging
    var isDragging by remember { mutableStateOf(false) }
    var dragHeight by remember { mutableStateOf(0.dp) }
    
    // Calculate target height based on snap point
    val targetHeight = screenHeight * currentSnapPoint.percentage
    val animatedHeight by animateDpAsState(
        targetValue = if (isDragging) dragHeight else targetHeight,
        label = "sheet_height"
    )
    
    // Find closest snap point
    fun findClosestSnapPoint(currentHeight: Dp): BottomSheetSnapPoint {
        val heightPx = with(density) { currentHeight.toPx() }
        val screenHeightPx = with(density) { screenHeight.toPx() }
        val percentage = heightPx / screenHeightPx
        
        return when {
            abs(percentage - BottomSheetSnapPoint.MINIMIZED.percentage) < 0.1f -> BottomSheetSnapPoint.MINIMIZED
            abs(percentage - BottomSheetSnapPoint.MEDIUM.percentage) < 0.15f -> BottomSheetSnapPoint.MEDIUM
            else -> BottomSheetSnapPoint.EXPANDED
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(animatedHeight)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        dragHeight = targetHeight
                    },
                    onDragEnd = {
                        isDragging = false
                        // Snap to closest snap point when drag ends
                        val closestSnapPoint = findClosestSnapPoint(dragHeight)
                        onSnapPointChange(closestSnapPoint)
                    }
                ) { _, dragAmount ->
                    if (isDragging) {
                        // Calculate new height during drag
                        val currentHeightPx = with(density) { dragHeight.toPx() }
                        val newHeightPx = currentHeightPx - dragAmount.y
                        val newHeight = with(density) { newHeightPx.toDp() }
                        
                        // Constrain between min and max snap points
                        val minHeight = screenHeight * BottomSheetSnapPoint.MINIMIZED.percentage
                        val maxHeight = screenHeight * BottomSheetSnapPoint.EXPANDED.percentage
                        dragHeight = newHeight.coerceIn(minHeight, maxHeight)
                    }
                }
            },
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Column(Modifier.padding(top = 16.dp, start = 16.dp, end = 16.dp)) {
            // Drag handle
            Box(Modifier.align(Alignment.CenterHorizontally)) {
                Box(
                    Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(Color(0xFFE0E0E0), RoundedCornerShape(2.dp))
                )
            }
            Spacer(Modifier.height(8.dp))
            Text("Danh sách câu chuyện", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            
            // Show different content based on snap point (use current snap point, not drag height)
            when (currentSnapPoint) {
                BottomSheetSnapPoint.MINIMIZED -> {
                    // Just show title and first story
                    StoryListItem(title = "Bức tường ảnh", duration = "2 phút 27 giây", subtitle = "Mở đầu")
                }
                BottomSheetSnapPoint.MEDIUM -> {
                    // Show both stories
                    StoryListItem(title = "Bức tường ảnh", duration = "2 phút 27 giây", subtitle = "Mở đầu")
                    StoryListItem(title = "Thiên nhiên", duration = "2 phút 27 giây", subtitle = "Thiên nhiên và Con người")
                }
                BottomSheetSnapPoint.EXPANDED -> {
                    // Show all content including controls
                    StoryListItem(title = "Bức tường ảnh", duration = "2 phút 27 giây", subtitle = "Mở đầu")
                    StoryListItem(title = "Thiên nhiên", duration = "2 phút 27 giây", subtitle = "Thiên nhiên và Con người")
                    
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
fun StoryListItem(title: String, duration: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF5F5F5),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(Color(0xFFBDBDBD), RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(duration, fontSize = 12.sp, color = Color.Gray)
                    Spacer(Modifier.width(8.dp))
                    Text(subtitle, fontSize = 12.sp, color = Color(0xFFFFA726))
                }
            }
        }
    }
} 