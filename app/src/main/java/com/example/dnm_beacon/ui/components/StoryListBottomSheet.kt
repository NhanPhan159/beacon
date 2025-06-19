package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import kotlin.math.abs

enum class BottomSheetSnapPoint(val percentage: Float) {
    MINIMIZED(0.25f),    // 25%
    MEDIUM(0.40f),       // 40%
    EXPANDED(0.80f)      // 80%
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryListBottomSheet(
    currentSnapPoint: BottomSheetSnapPoint,
    onSnapPointChange: (BottomSheetSnapPoint) -> Unit
) {
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeight = with(density) { configuration.screenHeightDp.dp }
    
    // Pre-calculate snap heights to avoid repeated calculations
    val snapHeights = remember(screenHeight) {
        mapOf(
            BottomSheetSnapPoint.MINIMIZED to screenHeight * BottomSheetSnapPoint.MINIMIZED.percentage,
            BottomSheetSnapPoint.MEDIUM to screenHeight * BottomSheetSnapPoint.MEDIUM.percentage,
            BottomSheetSnapPoint.EXPANDED to screenHeight * BottomSheetSnapPoint.EXPANDED.percentage
        )
    }
    
    // Track dragging state and absolute height during drag
    var isDragging by remember { mutableStateOf(false) }
    var dragHeight by remember { mutableStateOf(snapHeights[currentSnapPoint]!!) }

    // Use drag height when dragging, snap height when not
    val currentHeight = if (isDragging) dragHeight else snapHeights[currentSnapPoint]!!
    
    // Update drag height when snap point changes externally (from button)
    LaunchedEffect(currentSnapPoint) {
        if (!isDragging) {
            dragHeight = snapHeights[currentSnapPoint]!!
        }
    }
    
    // Use animation only when not dragging
    val animatedHeight by animateDpAsState(
        targetValue = currentHeight,
        animationSpec = if (isDragging) tween(0) else tween(300),
        label = "sheet_height"
    )
    
    LaunchedEffect(isDragging, currentHeight, animatedHeight, dragHeight) {
        println("DEBUG: isDragging=$isDragging, currentHeight=$currentHeight, animatedHeight=$animatedHeight, dragHeight=$dragHeight")
    }

    // Optimized snap point calculation - find truly closest point
    val findClosestSnapPoint = remember(density) {
        { height: Dp ->
            val heightPx = with(density) { height.toPx() }
            val minHeightPx = with(density) { snapHeights[BottomSheetSnapPoint.MINIMIZED]!!.toPx() }
            val mediumHeightPx = with(density) { snapHeights[BottomSheetSnapPoint.MEDIUM]!!.toPx() }
            val expandedHeightPx = with(density) { snapHeights[BottomSheetSnapPoint.EXPANDED]!!.toPx() }
            
            val minDistance = kotlin.math.abs(heightPx - minHeightPx)
            val mediumDistance = kotlin.math.abs(heightPx - mediumHeightPx)
            val expandedDistance = kotlin.math.abs(heightPx - expandedHeightPx)
            
            when {
                minDistance <= mediumDistance && minDistance <= expandedDistance -> BottomSheetSnapPoint.MINIMIZED
                mediumDistance <= expandedDistance -> BottomSheetSnapPoint.MEDIUM
                else -> BottomSheetSnapPoint.EXPANDED
            }
        }
    }

    // Sample story data
    val storyItems = remember {
        listOf(
            Triple("Bức tường ảnh", "2 phút 27 giây", "Mở đầu"),
            Triple("Thiên nhiên", "2 phút 27 giây", "Thiên nhiên và Con người"),
            Triple("Lịch sử", "3 phút 15 giây", "Câu chuyện lịch sử"),
            Triple("Văn hóa", "2 phút 45 giây", "Di sản văn hóa"),
            Triple("Nghệ thuật", "4 phút 10 giây", "Tác phẩm nghệ thuật"),
            Triple("Khảo cổ", "3 phút 30 giây", "Khám phá khảo cổ"),
            Triple("Truyền thống", "2 phút 55 giây", "Giá trị truyền thống"),
            Triple("Hiện đại", "3 phút 20 giây", "Thời đại hiện đại")
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(animatedHeight),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Column {
            // Drag handle - optimized for performance
            Box(
                Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 16.dp, bottom = 8.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = {
                                isDragging = true
                            },
                            onDragEnd = {
                                // Find closest snap point and update
                                val closestSnapPoint = findClosestSnapPoint(dragHeight)
                                isDragging = false
                                onSnapPointChange(closestSnapPoint)
                            }
                        ) { _, dragAmount ->
                            // Convert drag amount to dp using proper density context
                            val dragDelta = with(density) { dragAmount.y.toDp() }
                            dragHeight = (dragHeight - dragDelta).coerceIn(
                                snapHeights[BottomSheetSnapPoint.MINIMIZED]!!,
                                snapHeights[BottomSheetSnapPoint.EXPANDED]!!
                            )
                        }
                    }
            ) {
                Box(
                    Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .background(Color(0xFFE0E0E0), RoundedCornerShape(2.dp))
                )
            }
            
            // Header - stable composable
            Text(
                "Danh sách câu chuyện", 
                fontWeight = FontWeight.Bold, 
                fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            
            Spacer(Modifier.height(8.dp))
            
            // Scrollable content with optimized item count
            val itemsToShow = remember(currentSnapPoint) {
                when (currentSnapPoint) {
                    BottomSheetSnapPoint.MINIMIZED -> 1
                    BottomSheetSnapPoint.MEDIUM -> 3
                    BottomSheetSnapPoint.EXPANDED -> storyItems.size
                }
            }
            
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(
                    items = storyItems.take(itemsToShow),
                    key = { (title, _, _) -> title } // Add key for better performance
                ) { (title, duration, subtitle) ->
                    StoryListItem(
                        title = title,
                        duration = duration,
                        subtitle = subtitle
                    )
                }
            }
            
            Spacer(Modifier.height(16.dp))
        }
    }
}

// Optimized StoryListItem with stable parameters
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
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(Color(0xFFBDBDBD), RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = duration,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = Color(0xFFFFA726)
                    )
                }
            }
        }
    }
} 