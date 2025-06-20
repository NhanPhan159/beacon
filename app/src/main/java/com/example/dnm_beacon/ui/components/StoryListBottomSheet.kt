package com.example.dnm_beacon.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.state.rememberLanguageCode
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.sync.database.Peripheral
import com.example.dnm_beacon.ui.components.bottomsheet.*
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryListBottomSheet(
    syncViewModel: SyncViewModel,
    currentSnapPoint: BottomSheetSnapPoint,
    onSnapPointChange: (BottomSheetSnapPoint) -> Unit,
    contentType: BottomSheetContent = BottomSheetContent.STORY_LIST,
    onContentTypeChange: (BottomSheetContent) -> Unit = {},
    currentFloor: com.example.dnm_beacon.ui.map.Floor
) {
    val gson = remember { Gson() }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenHeight = with(density) { configuration.screenHeightDp.dp }
    val langCode = rememberLanguageCode()

    // Pre-calculate snap heights to avoid repeated calculations
    val snapHeights =
        remember(screenHeight) {
            mapOf(
                BottomSheetSnapPoint.MINIMIZED to
                        screenHeight * BottomSheetSnapPoint.MINIMIZED.percentage,
                BottomSheetSnapPoint.MEDIUM to
                        screenHeight * BottomSheetSnapPoint.MEDIUM.percentage,
                BottomSheetSnapPoint.EXPANDED to
                        screenHeight * BottomSheetSnapPoint.EXPANDED.percentage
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
    val animatedHeight by
    animateDpAsState(
        targetValue = currentHeight,
        animationSpec = if (isDragging) tween(0) else tween(300),
        label = "sheet_height"
    )

    // Optimized snap point calculation - find truly closest point
    val findClosestSnapPoint =
        remember(density) {
            { height: Dp ->
                val heightPx = with(density) { height.toPx() }
                val minHeightPx =
                    with(density) { snapHeights[BottomSheetSnapPoint.MINIMIZED]!!.toPx() }
                val mediumHeightPx =
                    with(density) { snapHeights[BottomSheetSnapPoint.MEDIUM]!!.toPx() }
                val expandedHeightPx =
                    with(density) { snapHeights[BottomSheetSnapPoint.EXPANDED]!!.toPx() }

                val minDistance = kotlin.math.abs(heightPx - minHeightPx)
                val mediumDistance = kotlin.math.abs(heightPx - mediumHeightPx)
                val expandedDistance = kotlin.math.abs(heightPx - expandedHeightPx)

                when {
                    minDistance <= mediumDistance && minDistance <= expandedDistance ->
                        BottomSheetSnapPoint.MINIMIZED
                    mediumDistance <= expandedDistance -> BottomSheetSnapPoint.MEDIUM
                    else -> BottomSheetSnapPoint.EXPANDED
                }
            }
        }

    // Get peripherals from database filtered by current floor
    var storyList by remember { mutableStateOf<List<Peripheral>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(syncViewModel, currentFloor) {
        // Small delay to ensure navigation animation completes first
        kotlinx.coroutines.delay(100)
        
        isLoading = true
        try {
            // Load data completely in background without blocking
            val peripherals = withContext(Dispatchers.IO) { 
                syncViewModel.getPeripheralsByFloor(currentFloor.level) 
            }
            storyList = peripherals
        } catch (e: Exception) {
            // Handle error gracefully
            println("StoryListBottomSheet: Error loading peripherals: ${e.message}")
        } finally {
            isLoading = false
        }
    }

        // Pre-parse localized story data for performance
    val localizedStoryItems = remember(storyList, langCode, gson) {
        storyList.map { peripheral ->
            val localizedData = try {
                gson.fromJson(peripheral.localizedData, JsonObject::class.java)
                    ?.get(langCode)?.asJsonObject
            } catch (e: Exception) {
                null
            }
            
            LocalizedStoryItem(
                id = peripheral.id,
                title = localizedData?.get("name")?.asString ?: "",
                sectionName = localizedData?.get("sectionName")?.asString ?: "",
                duration = "2 phút 27 giây" // Default duration
            )
        }
    }

    // Get localized status strings
    val statusPlaying = stringResource("playlist_status_playing")
    val statusWaiting = stringResource("playlist_status_waiting")
    
    // Get header strings
    val storyListTitle = stringResource("story_list_title")
    val playlistTitle = stringResource("playlist_title")
    
    // Sample playlist data (will be replaced with server data)
    val playlistItems = remember(statusPlaying, statusWaiting) {
        listOf(
            PlaylistItem(
                "6. Địa chất khoáng sản",
                statusPlaying,
                "0:40 / 2:27",
                0.30f,
                true
            ),
            PlaylistItem(
                "7. Đà Nẵng thời tiền - sơ sử",
                statusWaiting,
                "0:00 / 2:27",
                0.0f,
                false
            )
        )
    }

    // Calculate items to show based on snap point (moved outside LazyColumn)
    val storyItemsToShow = remember(currentSnapPoint, localizedStoryItems.size) {
        when (currentSnapPoint) {
            BottomSheetSnapPoint.MINIMIZED -> 3
            BottomSheetSnapPoint.MEDIUM -> localizedStoryItems.size
            BottomSheetSnapPoint.EXPANDED -> localizedStoryItems.size
        }
    }
    
    val playlistItemsToShow = remember(currentSnapPoint, playlistItems.size) {
        when (currentSnapPoint) {
            BottomSheetSnapPoint.MINIMIZED -> 1
            BottomSheetSnapPoint.MEDIUM -> playlistItems.size
            BottomSheetSnapPoint.EXPANDED -> playlistItems.size
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth().height(animatedHeight),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp
    ) {
        Column {
            // Drag handle - optimized for performance
            Box(
                Modifier.align(Alignment.CenterHorizontally)
                    .padding(top = 16.dp, bottom = 8.dp)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { isDragging = true },
                            onDragEnd = {
                                // Find closest snap point and update
                                val closestSnapPoint = findClosestSnapPoint(dragHeight)
                                isDragging = false
                                onSnapPointChange(closestSnapPoint)
                            }
                        ) { _, dragAmount ->
                            // Convert drag amount to dp using proper density context
                            val dragDelta = with(density) { dragAmount.y.toDp() }
                            dragHeight =
                                (dragHeight - dragDelta).coerceIn(
                                    snapHeights[BottomSheetSnapPoint.MINIMIZED]!!,
                                    snapHeights[BottomSheetSnapPoint.EXPANDED]!!
                                )
                        }
                    }
            ) {
                Box(
                    Modifier.width(40.dp)
                        .height(4.dp)
                        .background(Color(0xFFE0E0E0), RoundedCornerShape(2.dp))
                )
            }

            // Header - stable composable
            Text(
                text =
                    when (contentType) {
                        BottomSheetContent.STORY_LIST -> storyListTitle
                        BottomSheetContent.PLAYLIST -> playlistTitle
                    },
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(8.dp))

            // Scrollable content with optimized item count
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                when (contentType) {
                    BottomSheetContent.STORY_LIST -> {
                        if (isLoading) {
                            // Show 2 skeleton items instead of spinner
                            items(2) { index ->
                                StoryListItemSkeleton()
                            }
                        } else {
                            items(
                                items = localizedStoryItems.take(storyItemsToShow),
                                key = { item -> item.id }
                            ) { storyItem ->
                                StoryListItem(
                                    title = storyItem.title,
                                    duration = storyItem.duration,
                                    sectionName = storyItem.sectionName
                                )
                            }
                        }
                    }
                    BottomSheetContent.PLAYLIST -> {
                        items(
                            items = playlistItems.take(playlistItemsToShow), 
                            key = { it.title }
                        ) { item ->
                            PlaylistItemView(
                                item = item,
                                onPlayPause = { /* Handle play/pause */ },
                                onNext = { /* Handle next */ },
                                onPrevious = { /* Handle previous */ }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
