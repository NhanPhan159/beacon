package com.example.dnm_beacon.ui.screens

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.dnm_beacon.R
import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.services.MediaPlaylistService
import com.example.dnm_beacon.state.rememberLanguageCode
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.sync.database.PeripheralLocalization
import com.example.dnm_beacon.ui.components.BeaconChangeAlertModal
import com.example.dnm_beacon.ui.components.BeaconDetailFloatingCard
import com.example.dnm_beacon.ui.components.LanguageSelector
import com.example.dnm_beacon.ui.components.StoryListBottomSheet
import com.example.dnm_beacon.ui.components.bottomsheet.BottomSheetContent
import com.example.dnm_beacon.ui.components.bottomsheet.BottomSheetSnapPoint
import com.example.dnm_beacon.ui.theme.Primary500
import com.example.dnm_beacon.ui.viewmodel.AppMode
import com.example.dnm_beacon.ui.viewmodel.MapMode
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.utils.DevUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
        mapViewModel: MapViewModel,
        syncViewModel: SyncViewModel,
        onShowSync: () -> Unit = {},
        playlistService: MediaPlaylistService,
        topBeacon: PeripheralLocalization?,
        onNavigateToPeripheralDetail: (PeripheralLocalization) -> Unit = {}
) {
        val scope = rememberCoroutineScope()

        val configuration = LocalConfiguration.current
        val screenHeight = configuration.screenHeightDp

        var currentSnapPoint by remember { mutableStateOf(BottomSheetSnapPoint.MEDIUM) }
        var contentType by remember { mutableStateOf(BottomSheetContent.STORY_LIST) }
        val currentFloor by mapViewModel.currentFloor
        val currentAppMode by mapViewModel.appMode
        val langCode = rememberLanguageCode()

        val currentBeaconId by remember { derivedStateOf { mapViewModel.currentBeaconId.value } }
        val currentItemAudio by playlistService.currentItem.collectAsState()

        // State to store current beacon based on mapViewModel.currentBeaconId
        var currentBeacon by remember { mutableStateOf<PeripheralLocalization?>(null) }
        var currentAudioBeacon by remember { mutableStateOf<PeripheralLocalization?>(null) }
        var focusBeacon by remember { mutableStateOf<PeripheralLocalization?>(null) }

        // Beacon change alert modal state
        var showBeaconChangeAlert by remember { mutableStateOf(false) }
        var previousBeacon by remember { mutableStateOf<PeripheralLocalization?>(null) }

        DisposableEffect(topBeacon) {
                val beacon = topBeacon?.copy()
                beacon?.let {
                        return@let
                }

                scope.launch(Dispatchers.Main) {
                        beacon?.let {beacon ->
                                previousBeacon.let { prevBeacon ->
                                        DevUtils.logI("MapScreen", "Top beacon: ${topBeacon?.intId} - Prev beacon: ${prevBeacon?.intId}")
                                        if(beacon.peripheralId != prevBeacon?.peripheralId && prevBeacon != null) {
                                                showBeaconChangeAlert = true
                                        }
                                }
                        }
                }

                onDispose {
                        previousBeacon = beacon
                }
        }

        LaunchedEffect(currentItemAudio) {
                if(currentItemAudio == null) {
                        previousBeacon = null
                }
        }

        LaunchedEffect(Unit) { mapViewModel.setMapMode(MapMode.NORMAL) }

        LaunchedEffect(currentBeaconId, langCode) {
                currentBeaconId?.let { beaconId ->
                        scope.launch(Dispatchers.IO) {
                                try {
                                        // Small delay to ensure navigation completes first
                                        delay(50)

                                        val beacon =
                                                syncViewModel.getLocalizedPeripheralById(
                                                        beaconId,
                                                        langCode
                                                )

                                        // Update UI on main thread
                                        withContext(Dispatchers.Main) {
                                                currentBeacon = beacon
                                                Log.d(
                                                        "MapScreen",
                                                        "Background: Loaded beacon data for $beaconId"
                                                )
                                        }
                                } catch (e: Exception) {
                                        Log.e(
                                                "MapScreen",
                                                "Background error loading beacon data: ${e.message}"
                                        )
                                        withContext(Dispatchers.Main) { currentBeacon = null }
                                }
                        }
                }
                        ?: run { currentBeacon = null }
        }

        LaunchedEffect(currentBeacon) {
                currentBeacon?.let { beacon ->
                        scope.launch {
                                delay(100)
                                contentType = BottomSheetContent.DETAIL
                                focusBeacon = beacon
                        }
                }
        }

        LaunchedEffect(currentItemAudio, langCode) {
                currentItemAudio?.let { itemAudio ->
                        scope.launch {
                                val localizedItem =
                                        syncViewModel.getLocalizedPeripheralById(
                                                itemAudio.id,
                                                langCode
                                        )
                                localizedItem?.let { item -> currentAudioBeacon = item }
                        }
                }
        }

        // Function to cycle through snap points
        fun cycleSnapPoint() {
                currentSnapPoint =
                        when (currentSnapPoint) {
                                BottomSheetSnapPoint.EXPANDED -> BottomSheetSnapPoint.MINIMIZED
                                BottomSheetSnapPoint.MEDIUM -> BottomSheetSnapPoint.MINIMIZED
                                BottomSheetSnapPoint.MINIMIZED -> BottomSheetSnapPoint.MEDIUM
                        }
        }

        // Function to toggle between story list and playlist
        fun toggleToPlaylist() {
                contentType = BottomSheetContent.PLAYLIST
                currentSnapPoint = BottomSheetSnapPoint.MEDIUM
        }

        // Function to toggle back to story list (for menu button)
        fun toggleToStoryList() {
                contentType = BottomSheetContent.STORY_LIST
                currentSnapPoint = BottomSheetSnapPoint.MEDIUM
                // Keep current snap point
        }

        Box(Modifier.fillMaxSize()) {
                // Top controls
                Row(
                        Modifier.fillMaxWidth().padding(top = 16.dp, start = 16.dp, end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                        // Left menu button
                        Surface(
                                color = Color(0xFFFFA726),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Primary500),
                                modifier = Modifier.size(40.dp)
                        ) {
                                IconButton(
                                        onClick = {
                                                if (contentType != BottomSheetContent.STORY_LIST) {
                                                        toggleToStoryList()
                                                } else {
                                                        cycleSnapPoint()
                                                }
                                        },
                                        modifier =
                                                Modifier.background(
                                                        color =
                                                                if (contentType ==
                                                                                BottomSheetContent
                                                                                        .STORY_LIST
                                                                )
                                                                        Primary500
                                                                else Color.White,
                                                )
                                ) {
                                        Icon(
                                                //                            Icons.Default.Menu,
                                                painter = painterResource(R.drawable.list),
                                                contentDescription =
                                                        if (contentType ==
                                                                        BottomSheetContent
                                                                                .STORY_LIST
                                                        )
                                                                stringResource("cycle_sheet_size")
                                                        else stringResource("back_to_story_list"),
                                                tint =
                                                        if (contentType ==
                                                                        BottomSheetContent
                                                                                .STORY_LIST
                                                        )
                                                                Color.White
                                                        else Primary500,
                                                modifier = Modifier.size(24.dp)
                                        )
                                }
                        }

                        Spacer(Modifier.weight(1f))

                        // Center animated toggle switch between auto and explore modes
                        val toggleAnimation by
                                animateFloatAsState(
                                        targetValue =
                                                if (currentAppMode == AppMode.AUTO) 0f else 1f,
                                        animationSpec = tween(durationMillis = 300),
                                        label = "toggle_animation"
                                )

                        Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Primary500),
                                color = Color.White,
                                shadowElevation = 4.dp,
                                modifier = Modifier.height(40.dp).width(160.dp)
                        ) {
                                Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                                        // Background sliding indicator
                                        Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Primary500,
                                                modifier =
                                                        Modifier.height(32.dp)
                                                                .width(96.dp)
                                                                .offset(
                                                                        x =
                                                                                (toggleAnimation *
                                                                                                56)
                                                                                        .dp
                                                                )
                                        ) {}

                                        // Toggle content
                                        Row(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalAlignment = Alignment.CenterVertically
                                        ) {
                                                Box(
                                                        modifier =
                                                                Modifier.weight(if (currentAppMode == AppMode.AUTO) 3f else 2f)
                                                                        .height(32.dp)
                                                                        .clickable {
                                                                                if (currentAppMode !=
                                                                                                AppMode.AUTO
                                                                                ) {
                                                                                        mapViewModel
                                                                                                .setAppMode(
                                                                                                        AppMode.AUTO
                                                                                                )
                                                                                }
                                                                        },
                                                        contentAlignment = Alignment.Center
                                                ) {
                                                        if (currentAppMode == AppMode.AUTO) {
                                                                Text(
                                                                        text =
                                                                                stringResource(
                                                                                        "auto_mode_short"
                                                                                ),
                                                                        color =
                                                                                if (currentAppMode ==
                                                                                                AppMode.AUTO
                                                                                )
                                                                                        Color.White
                                                                                else Primary500,
                                                                        style =
                                                                                MaterialTheme
                                                                                        .typography
                                                                                        .labelSmall
                                                                )
                                                        } else {
                                                                Icon(
                                                                        painter =
                                                                                painterResource(
                                                                                        R.drawable
                                                                                                .headphone
                                                                                ),
                                                                        contentDescription =
                                                                                stringResource(
                                                                                        "switch_to_explore_mode"
                                                                                ),
                                                                        modifier =
                                                                                Modifier.size(
                                                                                        24.dp
                                                                                ),
                                                                        tint = null
                                                                )
                                                        }
                                                }

                                                Box(
                                                        modifier =
                                                                Modifier.weight(if (currentAppMode == AppMode.AUTO) 2f else 3f)
                                                                        .height(32.dp)
                                                                        .clickable {
                                                                                if (currentAppMode !=
                                                                                                AppMode.DISCOVERY
                                                                                ) {
                                                                                        mapViewModel
                                                                                                .setAppMode(
                                                                                                        AppMode.DISCOVERY
                                                                                                )
                                                                                }
                                                                        },
                                                        contentAlignment = Alignment.Center
                                                ) {
                                                        if (currentAppMode == AppMode.DISCOVERY) {
                                                                Text(
                                                                        text =
                                                                                stringResource(
                                                                                        "explore_mode_short"
                                                                                ),
                                                                        color =
                                                                                if (currentAppMode ==
                                                                                                AppMode.DISCOVERY
                                                                                )
                                                                                        Color.White
                                                                                else Primary500,
                                                                        style =
                                                                                MaterialTheme
                                                                                        .typography
                                                                                        .labelSmall
                                                                )
                                                        } else {
                                                                Icon(
                                                                        painter =
                                                                                painterResource(
                                                                                        R.drawable
                                                                                                .discover_icon
                                                                                ),
                                                                        contentDescription =
                                                                                stringResource(
                                                                                        "switch_to_explore_mode"
                                                                                ),
                                                                        modifier =
                                                                                Modifier.size(
                                                                                        24.dp
                                                                                ),
                                                                        tint = null
                                                                )
                                                        }
                                                }
                                        }
                                }
                        }

                        Spacer(Modifier.weight(1f))

                        // Right star button
                        Surface() {
                                LanguageSelector(showArrow = false)
                        }
                }

                // Floating action buttons
                Column(
                        Modifier.align(Alignment.CenterEnd)
                                .padding(end = 16.dp, bottom = (screenHeight * 0.3).dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                        Surface(
                                shape = CircleShape,
                                color = Color.White,
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(44.dp)
                        ) {
                                Button(
                                        onClick = { mapViewModel.switchToNextFloor() },
                                        colors =
                                                ButtonDefaults.buttonColors(
                                                        containerColor = Color.Transparent,
                                                        contentColor = Primary500
                                                ),
                                        contentPadding = PaddingValues(0.dp),
                                        modifier = Modifier.fillMaxSize()
                                ) {
                                        val floorName =
                                                when (currentFloor.level) {
                                                        1 -> "G"
                                                        else -> "L${currentFloor.level - 1}"
                                                }

                                        Text(
                                                floorName,
                                                style = MaterialTheme.typography.headlineLarge,
                                                fontWeight = FontWeight.ExtraBold
                                        )
                                }
                        }
                        Surface(
                                shape = CircleShape,
                                color = Color.White,
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(44.dp)
                        ) {
                                IconButton(
                                        modifier = Modifier.then(
                                                if (contentType == BottomSheetContent.PLAYLIST)
                                                        Modifier.background(
                                                                color = Primary500
                                                        )
                                                else Modifier
                                        ),
                                        onClick = { toggleToPlaylist() }) {
                                        Icon(
                                                painter = painterResource(R.drawable.playlist_item),
                                                contentDescription = "Switch to Playlist",
//                                                tint = Primary500,
                                                tint =
                                                        if (contentType == BottomSheetContent.PLAYLIST)
                                                                Color.White
                                                        else Primary500,
                                                modifier = Modifier.size(24.dp)
                                        )
                                }
                        }
                        Surface(
                                shape = CircleShape,
                                color = Color.White,
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(44.dp)
                        ) {
                                IconButton(onClick = { toggleToPlaylist() }) {
                                        Icon(
                                                painter = painterResource(R.drawable.map_location),
                                                contentDescription = "Map Location",
                                                tint = Primary500,
                                                modifier = Modifier.size(28.dp)
                                        )
                                }
                        }
                }

                // DEMO: BackAudioButton below top controls

                // Conditionally show bottom sheet or floating beacon detail card
                Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                        if (contentType == BottomSheetContent.DETAIL) {
                                // Show floating beacon detail card at bottom when content type is
                                // DETAIL
                                BeaconDetailFloatingCard(
                                        beacon = focusBeacon,
                                        playlistService = playlistService,
                                        modifier =
                                                Modifier.align(Alignment.BottomCenter)
                                                        .padding(
                                                                bottom = 104.dp
                                                        ), // 88dp for floating nav (64dp height +
                                        // 24dp padding) +  24dp extra space
                                        appMode = currentAppMode,
                                        onDismiss = {
                                                // Reset content type when dismissed
                                                contentType = BottomSheetContent.STORY_LIST
                                        },
                                        onNavigateToPeripheralDetail = onNavigateToPeripheralDetail,
                                        onAppModeChange = { appMode ->
                                                mapViewModel.setAppMode(appMode)
                                        },
                                        onClickBackCurrentAudio = {
                                                // find localized peripheral by
                                                // currentAudioItem.value.id
                                                contentType = BottomSheetContent.DETAIL
                                                focusBeacon = currentAudioBeacon
                                        }
                                )
                        } else {
                                // Show bottom sheet for story list/playlist
                                StoryListBottomSheet(
                                        mapViewModel = mapViewModel,
                                        syncViewModel = syncViewModel,
                                        currentSnapPoint = currentSnapPoint,
                                        contentType = contentType,
                                        currentFloor = currentFloor,
                                        playlistService = playlistService,
                                        onSnapPointChange = { newSnapPoint ->
                                                currentSnapPoint = newSnapPoint
                                        },
                                        onContentTypeChange = { newContentType ->
                                                contentType = newContentType
                                        },
                                        onFocusBeaconChange = { focusBeacon = it }
                                )
                        }
                }
        }

        DevUtils.logI("MapScreen", "showBeaconChangeAlert: $showBeaconChangeAlert")

        // Beacon change alert modal
        BeaconChangeAlertModal(
                isVisible = showBeaconChangeAlert,
                newBeacon = topBeacon,
                currentBeacon = previousBeacon,
                newContentCount = 5,
                onListenToNewContent = {
                        showBeaconChangeAlert = false
                        playlistService.skipToNext()
                },
                onContinueListening = {
                        showBeaconChangeAlert = false
                },
                onDismiss = {
                        showBeaconChangeAlert = false
                }
        )
}

@Preview(showBackground = true)
@Composable
fun MapScreenPreview() {
        val context = LocalContext.current

        // Create instances with proper constructors for preview
        val mockMapViewModel = remember { MapViewModel() }
        val mockSyncViewModel = remember { SyncViewModel(context, isSyncFile = false) }
        val mockPlaylistService = remember { MediaPlaylistService(context) }

        MapScreen(
                mapViewModel = mockMapViewModel,
                syncViewModel = mockSyncViewModel,
                onShowSync = {},
                playlistService = mockPlaylistService,
                topBeacon = null,
                onNavigateToPeripheralDetail = {}
        )
}
