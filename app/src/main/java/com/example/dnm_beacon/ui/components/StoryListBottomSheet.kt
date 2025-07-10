package com.example.dnm_beacon.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.dnm_beacon.services.MediaPlaylistService
import com.example.dnm_beacon.state.rememberLanguageCode
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.sync.database.PeripheralLocalization
import com.example.dnm_beacon.ui.components.bottomsheet.BottomSheetContent
import com.example.dnm_beacon.ui.components.bottomsheet.BottomSheetSnapPoint
import com.example.dnm_beacon.ui.components.bottomsheet.PlaylistItem
import com.example.dnm_beacon.ui.components.bottomsheet.PlaylistItemView
import com.example.dnm_beacon.ui.components.bottomsheet.StoryListItem
import com.example.dnm_beacon.ui.components.bottomsheet.StoryListItemSkeleton
import com.example.dnm_beacon.ui.map.Floor
import com.example.dnm_beacon.ui.theme.WoodBrown700
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.utils.Func
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import androidx.compose.foundation.lazy.rememberLazyListState

@Composable
fun StoryListBottomSheet(
    mapViewModel: MapViewModel,
    syncViewModel: SyncViewModel,
    currentSnapPoint: BottomSheetSnapPoint,
    contentType: BottomSheetContent = BottomSheetContent.STORY_LIST,
    currentFloor: Floor,
    playlistService: MediaPlaylistService,
    onSnapPointChange: (BottomSheetSnapPoint) -> Unit,
    onContentTypeChange: (BottomSheetContent) -> Unit = {},
    onFocusBeaconChange: (PeripheralLocalization) -> Unit = { _ -> }
) {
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

    var localizedStoryItems by remember {
        mutableStateOf<List<PeripheralLocalization>>(emptyList())
    }
    var isLoading by remember { mutableStateOf(true) }
    var showContent by remember { mutableStateOf(false) }

    var selectedDetailItem by remember { mutableStateOf<PeripheralLocalization?>(null) }

    LaunchedEffect(syncViewModel, currentFloor, langCode) {
        // Small delay to ensure navigation animation completes first
        kotlinx.coroutines.delay(100)

        try {
            val localizedPeripherals =
                withContext(Dispatchers.IO) {
                    syncViewModel.getLocalizedPeripheralsByFloor(currentFloor.level, langCode)
                }
            localizedStoryItems = localizedPeripherals
        } catch (e: Exception) {
            // Handle error gracefully
            println("StoryListBottomSheet: Error loading localized peripherals: ${e.message}")
            e.printStackTrace()
        } finally {
            isLoading = false
            delay(300)
            showContent = true
        }
    }

    // Get localized status strings
    val statusPlaying = stringResource("playlist_status_playing")
    val statusWaiting = stringResource("playlist_status_waiting")

    // Get header strings
    val storyListTitle = stringResource("story_list_title") // As in the image
    val playlistTitle = stringResource("playlist_title")

    // Get real-time data from playlist service
    val queue by playlistService.queueFlow.collectAsState()
    val currentItem by playlistService.currentItem.collectAsState()
    val currentPosition by playlistService.currentPosition.collectAsState()
    val totalDuration by playlistService.totalDuration.collectAsState()
    val progress by playlistService.progress.collectAsState()
    val isServicePlaying by playlistService.isPlayingFlow.collectAsState()
    val playbackSpeed by playlistService.playbackSpeed.collectAsState()

    val playlistItems =
        remember(
            queue,
            currentItem,
            currentPosition,
            totalDuration,
            progress,
            isServicePlaying,
            playbackSpeed,
            statusPlaying,
            statusWaiting
        ) {
            queue.mapIndexed { idx, item ->
                val isCurrentlyPlaying =
                    currentItem?.id == item.id &&
                            currentItem?.url == item.url &&
                            isServicePlaying
                val displaySpeed =
                    if (playbackSpeed == 1.0f) "1x"
                    else if (playbackSpeed == 1.5f) "1.5x"
                    else if (playbackSpeed == 2.0f) "2x" else "${playbackSpeed}x"
                PlaylistItem(
                    title = item.name,
                    status = if (isCurrentlyPlaying) statusPlaying else statusWaiting,
                    duration =
                        if (isCurrentlyPlaying) {
                            val seconds = currentPosition / 1000
                            val minutes = seconds / 60
                            val remainingSeconds = seconds % 60
                            "${minutes}:${remainingSeconds.toString().padStart(2, '0')}"
                        } else "0:00",
                    totalDuration =
                        if (isCurrentlyPlaying) {
                            val seconds = totalDuration / 1000
                            val minutes = seconds / 60
                            val remainingSeconds = seconds % 60
                            "${minutes}:${remainingSeconds.toString().padStart(2, '0')}"
                        } else {
                            item.duration?.let {
                                "${it / 60}:${(it % 60).toString().padStart(2, '0')}"
                            }
                                ?: ""
                        },
                    progress = if (isCurrentlyPlaying) progress else 0.0f,
                    isPlaying = isCurrentlyPlaying,
                    imageUrl = item.imageUrl,
                    speedText = displaySpeed,
                    peripheralId = item.id
                )
            }
        }

    LaunchedEffect(playlistItems) {
        // Log playlist items for debugging
        println("StoryListBottomSheet: Loaded ${playlistItems.size} playlist items")
        playlistItems.forEachIndexed { index, item ->
            println(
                "StoryListBottomSheet: Item $index: ${item.title}, Status: ${item.status}, Duration: ${item.duration}"
            )
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(animatedHeight),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = Color.White,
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
                text = when (contentType) {
                    BottomSheetContent.STORY_LIST -> storyListTitle
                    BottomSheetContent.PLAYLIST -> playlistTitle
                    BottomSheetContent.DETAIL -> ""
                },
                style = MaterialTheme.typography.titleSmall,
                color = WoodBrown700,
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentWidth(Alignment.CenterHorizontally)
                    .padding(bottom = 8.dp)
            )

            // Content based on contentType
            when (contentType) {
                BottomSheetContent.STORY_LIST -> {
                    val listState = rememberLazyListState()

                    // Show skeleton items while loading
                    if (isLoading || !showContent) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 96.dp)
                        ) {
                            items(2) { index ->
                                AnimatedVisibility(
                                    visible = true,
                                    exit = fadeOut(animationSpec = tween(300))
                                ) {
                                    StoryListItemSkeleton()
                                }
                            }
                        }
                    }

                    // Show all story items
                    if (localizedStoryItems.isNotEmpty()) {
                        AnimatedVisibility(
                            visible = showContent,
                            enter = fadeIn(animationSpec = tween(600))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .pointerInput(
                                        listState.firstVisibleItemIndex,
                                        listState.firstVisibleItemScrollOffset,
                                        isDragging
                                    ) {
                                        detectDragGestures(
                                            onDragStart = {
                                                val layoutInfo = listState.layoutInfo
                                                val isAtTop = listState.firstVisibleItemIndex == 0 &&
                                                        listState.firstVisibleItemScrollOffset == 0
                                                val isAtBottom =
                                                    layoutInfo.visibleItemsInfo.lastOrNull()?.index ==
                                                            layoutInfo.totalItemsCount - 1
                                                if (isAtTop || isAtBottom) {
                                                    isDragging = true
                                                }
                                            },
                                            onDragEnd = {
                                                if (isDragging) {
                                                    val closestSnapPoint = findClosestSnapPoint(dragHeight)
                                                    isDragging = false
                                                    onSnapPointChange(closestSnapPoint)
                                                }
                                            }
                                        ) { _, dragAmount ->
                                            if (isDragging) {
                                                val dragDelta = with(density) { dragAmount.y.toDp() }
                                                dragHeight = (dragHeight - dragDelta).coerceIn(
                                                    snapHeights[BottomSheetSnapPoint.MINIMIZED]!!,
                                                    snapHeights[BottomSheetSnapPoint.EXPANDED]!!
                                                )
                                            }
                                        }
                                    }
                            ) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    contentPadding = PaddingValues(bottom = 96.dp)
                                ) {
                                    items(
                                        items = localizedStoryItems,
                                        key = { item -> "${item.peripheralId}" }
                                    ) { localizedItem ->
                                        val index = localizedStoryItems.indexOf(localizedItem)
                                        val imageUrl = if (localizedItem.imgSrcList.isNotBlank())
                                            localizedItem.imgSrcList else null

                                        StoryListItem(
                                            title = localizedItem.name,
                                            duration = Func.formatDuration(
                                                localizedItem.descriptionAudioDuration ?: 60,
                                                langCode
                                            ),
                                            sectionName = localizedItem.sectionName,
                                            imageUrl = imageUrl,
                                            isSelected = index == 0,
                                            isActive = index == 2,
                                            number = index + 1,
                                            onClick = {
                                                onContentTypeChange(BottomSheetContent.DETAIL)
                                                onFocusBeaconChange(localizedItem)
                                                mapViewModel.moveToBeacon(
                                                    localizedItem.x,
                                                    localizedItem.y,
                                                    20.0
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                BottomSheetContent.PLAYLIST -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        items(items = playlistItems, key = { it.title }) { item ->
                            Spacer(Modifier.height(8.dp))
                            PlaylistItemView(
                                item = item,
                                onPlayPause = {
                                    if (item.isPlaying) {
                                        playlistService.pause()
                                    } else {
                                        // Find the corresponding MediaItem in the queue by title (name)
                                        val mediaItem = queue.find { it.name == item.title }
                                        if (mediaItem != null) {
                                            // Check if this is the current item or if nothing is playing
                                            val canPlay = currentItem == null ||
                                                    (currentItem?.id == mediaItem.id &&
                                                            currentItem?.url == mediaItem.url)
                                            if (canPlay) {
                                                playlistService.resume()
                                            }
                                        }
                                    }
                                },
                                onNext = {
                                    // Only allow skip if this is the currently playing item
                                    if (item.isPlaying) {
                                        playlistService.skipToNext()
                                    }
                                },
                                onPrevious = { /* Handle previous */ },
                                onSeek = { seekPosition ->
                                    if (item.isPlaying) {
                                        val seekPositionMs = (seekPosition * totalDuration).toInt()
                                        playlistService.seekTo(seekPositionMs)
                                    }
                                },
                                onSpeedChange = {
                                    if (item.isPlaying) {
                                        playlistService.cyclePlaybackSpeed()
                                    }
                                },
                                onClick = {
                                    // When clicked, switch to detail view for this item
                                    onContentTypeChange(BottomSheetContent.DETAIL)
                                    // Focus the corresponding beacon
                                    val focusedItem = localizedStoryItems.find {
                                        it.peripheralId == item.peripheralId
                                    }
                                    if (focusedItem != null) {
                                        onFocusBeaconChange(focusedItem)
                                        mapViewModel.moveToBeacon(
                                            focusedItem.x,
                                            focusedItem.y,
                                            20.0
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                BottomSheetContent.DETAIL -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 96.dp)
                    ) {
                        item {
                            Text(
                                text = stringResource("beacon_detail_active"),
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp,
                                color = Color(0xFF666666),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentWidth(Alignment.CenterHorizontally)
                                    .padding(vertical = 32.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
