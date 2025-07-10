package com.example.dnm_beacon.ui.screens

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.dnm_beacon.R
import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.services.MediaPlaylistService
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.sync.database.ArtifactLocalization
import com.example.dnm_beacon.sync.database.PeripheralLocalization
import com.example.dnm_beacon.ui.theme.Black100
import com.example.dnm_beacon.ui.theme.Primary300
import com.example.dnm_beacon.ui.theme.Primary500
import com.example.dnm_beacon.ui.theme.SlateBlue400
import com.example.dnm_beacon.ui.theme.SlateBlue500
import com.example.dnm_beacon.ui.theme.WoodBrown400
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.utils.Func
import com.example.dnm_beacon.session.SessionManager
import com.example.dnm_beacon.session.ELogModeAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeripheralDetailScreen(
        peripheralId: String,
        languageCode: String,
        syncViewModel: SyncViewModel,
        mapViewModel: MapViewModel,
        playlistService: MediaPlaylistService,
        onNavigateBack: () -> Unit,
        onMenuClick: () -> Unit
) {
        val context = LocalContext.current
        val scrollState = rememberScrollState()

        // State to hold the peripheral data
        var peripheral by remember { mutableStateOf<PeripheralLocalization?>(null) }
        var artifacts by remember { mutableStateOf<List<ArtifactLocalization>>(emptyList()) }
        var isLoading by remember { mutableStateOf(true) }
        var error by remember { mutableStateOf<String?>(null) }

        // State to track currently selected artifact (null means showing peripheral content)
        var selectedArtifact by remember { mutableStateOf<ArtifactLocalization?>(null) }

        // State to save previous audio state
        var savedAudioState by remember { mutableStateOf<SavedAudioState?>(null) }

        // Set context for session logging in MapViewModel
        LaunchedEffect(Unit) {
                mapViewModel.setContext(context)
        }

        // Fetch peripheral data and artifacts
        LaunchedEffect(peripheralId, languageCode) {
                try {
                        isLoading = true
                        error = null
                        selectedArtifact = null // Reset selected artifact when peripheral changes
                        savedAudioState = null // Reset saved audio state

                        val peripheralData =
                                withContext(Dispatchers.IO) {
                                        syncViewModel.getLocalizedPeripheralById(
                                                peripheralId,
                                                languageCode
                                        )
                                }
                        peripheral = peripheralData

                        // Load artifacts for this peripheral
                        if (peripheralData != null) {
                                val artifactsData =
                                        withContext(Dispatchers.IO) {
                                                syncViewModel.getLocalizedArtifactsByPeripheralId(
                                                        peripheralId,
                                                        languageCode
                                                )
                                        }
                                artifacts = artifactsData
                        }
                } catch (e: Exception) {
                        error = "Failed to load peripheral: ${e.message}"
                } finally {
                        isLoading = false
                }
        }

        // Get real-time data from playlist service
        val currentItem by playlistService.currentItem.collectAsState()
        val currentPosition by playlistService.currentPosition.collectAsState()
        val totalDuration by playlistService.totalDuration.collectAsState()
        val isServicePlaying by playlistService.isPlayingFlow.collectAsState()

        // Check if current content's audio is playing
        val currentMediaItem =
                remember(peripheral, selectedArtifact) {
                        selectedArtifact?.let { artifact ->
                                Func.getMediaItemFromLocalizedArtifact(artifact)
                        }
                                ?: peripheral?.let { peri ->
                                        Func.getMediaItemFromLocalizedPeripheral(peri)
                                }
                }
        val isCurrentlyPlaying =
                currentItem?.let { current ->
                        currentMediaItem?.let { media ->
                                current.id == media.id && isServicePlaying
                        }
                } == true

        // Handle back to peripheral with audio restoration
        val handleBackToPeripheral = {
                selectedArtifact = null
                savedAudioState?.let { savedState ->
                        // Restore the peripheral audio with saved position
                        val mediaItem = savedState.mediaItem
                        if (savedState.wasPlaying) {
                                playlistService.playImmediatelyWithPosition(
                                        mediaItem,
                                        savedState.position
                                )
                        } else {
                                playlistService.playImmediatelyWithPosition(
                                        mediaItem,
                                        savedState.position
                                )
                                playlistService.pause()
                        }
                }
                savedAudioState = null
        }

        // Handle artifact selection with audio state management
        val handleArtifactClick = { artifact: ArtifactLocalization ->
                if (selectedArtifact?.id == artifact.id) {
                        handleBackToPeripheral()
                } else {
                        // Log artifact selection for session logging
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                SessionManager.logAction(context, ELogModeAction.SELECT_ARTIFACT, artifact.id)
                        }

                        // Switching to artifact - save current audio state
                        val peripheralMediaItem =
                                peripheral?.let { peri ->
                                        Func.getMediaItemFromLocalizedPeripheral(peri)
                                }
                        if (peripheralMediaItem != null && currentItem?.id == peripheralMediaItem.id
                        ) {
                                // Save current peripheral audio state
                                savedAudioState =
                                        SavedAudioState(
                                                mediaItem = peripheralMediaItem,
                                                position = currentPosition,
                                                wasPlaying = isServicePlaying
                                        )
                        }

                        // Play artifact audio
                        selectedArtifact = artifact
                        val artifactMediaItem = Func.getMediaItemFromLocalizedArtifact(artifact)
                        if (artifactMediaItem != null) {
                                playlistService.playImmediately(item = artifactMediaItem)
                        }
                }
        }

        // Monitor artifact audio completion and auto-return to peripheral
        // LaunchedEffect(selectedArtifact, currentItem, currentPosition, totalDuration) {
        //         selectedArtifact?.let { artifact ->
        //                 val artifactMediaItem = Func.getMediaItemFromLocalizedArtifact(artifact)
        //                 if (currentItem?.id == artifactMediaItem?.id && totalDuration > 0) {
        //                         // Check if artifact audio has finished playing
        //                         if (currentPosition >= totalDuration - 100) { // 100ms buffer
        //                                 // Artifact audio finished, return to peripheral
        //                                 handleBackToPeripheral()
        //                         }
        //                 }
        //         }
        // }
        LaunchedEffect(selectedArtifact, currentPosition, totalDuration) {
                selectedArtifact?.let { _ ->
                        if (totalDuration > 0 && currentPosition >= totalDuration - 100) {
                                handleBackToPeripheral()
                        }
                }
        }

        Column(modifier = Modifier
                .fillMaxSize()
                .background(Color.White)) {
                // Content with loading and error states
                when {
                        isLoading -> {
                                Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                ) { CircularProgressIndicator(color = Primary500) }
                        }
                        error != null -> {
                                Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                ) {
                                        Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                                Text(
                                                        text = error ?: "Unknown error",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = Color.Red,
                                                        textAlign = TextAlign.Center
                                                )
                                                Button(
                                                        onClick = {
                                                                peripheral = null
                                                                isLoading = true
                                                                error = null
                                                        },
                                                        colors =
                                                                ButtonDefaults.buttonColors(
                                                                        containerColor = Primary500
                                                                )
                                                ) { Text("Retry", color = Color.White) }
                                        }
                                }
                        }
                        peripheral != null -> {
                                PeripheralDetailContent(
                                        peripheral = peripheral!!,
                                        artifacts = artifacts,
                                        selectedArtifact = selectedArtifact,
                                        onArtifactClick = handleArtifactClick,
                                        onBackToPeripheral = handleBackToPeripheral,
                                        playlistService = playlistService,
                                        currentItem = currentItem,
                                        currentPosition = currentPosition,
                                        totalDuration = totalDuration,
                                        isServicePlaying = isServicePlaying,
                                        isCurrentlyPlaying = isCurrentlyPlaying,
                                        scrollState = scrollState,
                                        onNavigateBack = onNavigateBack,
                                        onMenuClick = onMenuClick
                                )
                        }
                        else -> {
                                Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                ) {
                                        Text(
                                                text = "No data available",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = SlateBlue400
                                        )
                                }
                        }
                }
        }
}

@Composable
private fun PeripheralDetailContent(
        peripheral: PeripheralLocalization,
        artifacts: List<ArtifactLocalization>,
        selectedArtifact: ArtifactLocalization?,
        onArtifactClick: (ArtifactLocalization) -> Unit,
        onBackToPeripheral: () -> Unit,
        playlistService: MediaPlaylistService,
        currentItem: com.example.dnm_beacon.services.MediaItem?,
        currentPosition: Int,
        totalDuration: Int,
        isServicePlaying: Boolean,
        isCurrentlyPlaying: Boolean,
        scrollState: ScrollState,
        onNavigateBack: () -> Unit,
        onMenuClick: () -> Unit
) {
        val context = LocalContext.current

        // Determine which content to display
        val displayContent = selectedArtifact ?: peripheral
        val isShowingArtifact = selectedArtifact != null

        val mediaItem =
                remember(displayContent) {
                        if (isShowingArtifact) {
                                Func.getMediaItemFromLocalizedArtifact(selectedArtifact!!)
                        } else {
                                Func.getMediaItemFromLocalizedPeripheral(peripheral)
                        }
                }

        val playbackSpeed by playlistService.playbackSpeed.collectAsState()

        Column(modifier = Modifier.fillMaxSize()) {
                // Custom header
                Row(
                        modifier =
                                Modifier
                                        .fillMaxWidth()
                                        .background(Color.White)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                        // Back button
                        IconButton(
                                onClick =
                                        if (isShowingArtifact) onBackToPeripheral
                                        else onNavigateBack,
                        ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                        Icon(
                                                //                    imageVector =
                                                // Icons.Default.ArrowBack,
                                                painter = painterResource(R.drawable.left_arrow),
                                                contentDescription = "Back",
                                                tint = Primary500,
                                                modifier = Modifier.size(20.dp)
                                        )
                                }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Title and location
                        Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                                Text(
                                        text =
                                                if (isShowingArtifact) {
                                                        selectedArtifact!!.title
                                                } else {
                                                        "${peripheral.intId}. ${peripheral.name}"
                                                },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Black100
                                )
                                if (!isShowingArtifact) {
                                        Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                                Icon(
                                                        imageVector = Icons.Default.LocationOn,
                                                        contentDescription = "Location",
                                                        tint = Primary500,
                                                        modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                        text = peripheral.sectionName,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = SlateBlue500
                                                )
                                        }
                                }
                        }

                        // Menu button
                        IconButton(onClick = { onMenuClick() }) {
                                Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.End,
                                ) {
                                        Icon(
                                                imageVector = Icons.Default.Menu,
                                                contentDescription = "Menu",
                                                tint = Primary500,
                                                modifier = Modifier.size(20.dp)
                                        )
                                }
                        }
                }

                // Scrollable content
                Column(
                        modifier =
                                Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scrollState)
                                        .padding(bottom = 48.dp)
                ) {
                        // Hero image with pagination dots
                        Box(
                                modifier =
                                        Modifier
                                                .fillMaxWidth()
                                                .height(200.dp)
                                                .padding(horizontal = 16.dp)
                                                .clip(RoundedCornerShape(12.dp))
                        ) {
                                val imageSrcList =
                                        if (isShowingArtifact) {
                                                selectedArtifact!!.imgSrcList
                                        } else {
                                                peripheral.imgSrcList
                                        }

                                if (imageSrcList.isBlank()) {
                                        // Placeholder image if no image source is provided
                                        Box(
                                                modifier =
                                                        Modifier
                                                                .fillMaxSize()
                                                                .background(Color.LightGray)
                                                                .clip(RoundedCornerShape(8.dp)),
                                                contentAlignment = Alignment.Center
                                        ) {
                                                Text(
                                                        text = "No Image Available",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = Color.DarkGray
                                                )
                                        }
                                } else {
                                        AsyncImage(
                                                model =
                                                        ImageRequest.Builder(context)
                                                                .data(
                                                                        if (imageSrcList
                                                                                        .isNotBlank()
                                                                        )
                                                                                imageSrcList
                                                                        else null
                                                                )
                                                                .crossfade(true)
                                                                .build(),
                                                contentDescription =
                                                        if (isShowingArtifact)
                                                                selectedArtifact!!.title
                                                        else peripheral.name,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                        )
                                }

                                // Pagination dots
                                //                                Row(
                                //                                        modifier =
                                //
                                // Modifier.align(Alignment.BottomCenter)
                                //
                                // .padding(16.dp),
                                //                                        horizontalArrangement =
                                // Arrangement.spacedBy(8.dp)
                                //                                ) {
                                //                                        repeat(3) { index ->
                                //                                                Box(
                                //                                                        modifier =
                                //
                                // Modifier.size(8.dp)
                                //
                                //      .background(
                                //
                                //              color =
                                //
                                //                      if (index ==
                                //
                                //                                      0
                                //
                                //                      )
                                //
                                //                              Color.White
                                //
                                //                      else
                                //
                                //                              Color.White
                                //
                                //                                      .copy(
                                //
                                //                                              alpha =
                                //
                                //                                                      0.5f
                                //
                                //                                      ),
                                //
                                //              shape = CircleShape
                                //
                                //      )
                                //                                                )
                                //                                        }
                                //                                }
                        }

                        // Audio player section
                        Column(
                                modifier =
                                        Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 16.dp)
                        ) {
                                // Time and progress
                                Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                        // Time display
                                        val formattedCurrentTime =
                                                if (isCurrentlyPlaying) formatTime(currentPosition)
                                                else "0:00"
                                        val formattedTotalTime =
                                                if (isCurrentlyPlaying) formatTime(totalDuration)
                                                else {
                                                        val duration =
                                                                if (isShowingArtifact) {
                                                                        selectedArtifact!!
                                                                                .descriptionAudioDuration
                                                                } else {
                                                                        peripheral
                                                                                .descriptionAudioDuration
                                                                }
                                                        duration?.let {
                                                                "${it / 60}:${(it % 60).toString().padStart(2, '0')}"
                                                        }
                                                                ?: "2:27"
                                                }

                                        Text(
                                                text =
                                                        "$formattedCurrentTime / $formattedTotalTime",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SlateBlue400,
                                        )

                                        // Progress bar
                                        val progress =
                                                if (totalDuration > 0 && isCurrentlyPlaying) {
                                                        (currentPosition.toFloat() /
                                                                        totalDuration.toFloat())
                                                                .coerceIn(0f, 1f)
                                                } else 0f

                                        LinearProgressIndicator(
                                                progress = { progress },
                                                modifier =
                                                        Modifier
                                                                .weight(1f)
                                                                .height(4.dp)
                                                                .clip(RoundedCornerShape(2.dp)),
                                                color = SlateBlue500,
                                                trackColor = Color(0xFFE0E0E0)
                                        )

                                        // Play button
                                        IconButton(
                                                onClick = {
                                                        if (mediaItem != null) {
                                                                if (isCurrentlyPlaying) {
                                                                        playlistService.pause()
                                                                } else {
                                                                        playlistService.resume()
                                                                }
                                                        }
                                                },
                                                modifier = Modifier
                                                        .width(20.dp)
                                                        .height(20.dp)
                                        ) {
                                                Icon(
                                                        painter =
                                                                if (isCurrentlyPlaying)
                                                                        painterResource(
                                                                                R.drawable.pause
                                                                        )
                                                                else
                                                                        painterResource(
                                                                                R.drawable.play_icon
                                                                        ),
                                                        contentDescription =
                                                                if (isCurrentlyPlaying) "Pause"
                                                                else "Play",
                                                        tint = SlateBlue500,
                                                        modifier = Modifier.size(16.dp)
                                                )
                                        }

                                        // Speed indicator
                                        val displaySpeed =
                                                if (playbackSpeed == 1.0f) "1x"
                                                else if (playbackSpeed == 1.5f) "1.5x"
                                                else if (playbackSpeed == 2.0f) "2x"
                                                else "${playbackSpeed}x"
                                        Text(
                                                text = displaySpeed,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SlateBlue500,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                modifier =
                                                        Modifier.clickable {
                                                                playlistService.cyclePlaybackSpeed()
                                                        }
                                        )
                                }
                        }

                        // Representative artifacts section - always visible
                        Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                        text = stringResource("representative_artifacts"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black,
                                        modifier =
                                                Modifier
                                                        .padding(horizontal = 16.dp)
                                                        .padding(bottom = 8.dp)
                                )

                                if (artifacts.isNotEmpty()) {
                                        LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                contentPadding = PaddingValues(horizontal = 16.dp)
                                        ) {
                                                items(artifacts) { artifact ->
                                                        val isSelected =
                                                                selectedArtifact?.id == artifact.id
                                                        Column(
                                                                modifier = Modifier.width(64.dp),
                                                                horizontalAlignment =
                                                                        Alignment
                                                                                .CenterHorizontally,
                                                                verticalArrangement =
                                                                        Arrangement.spacedBy(8.dp)
                                                        ) {
                                                                // Artifact image container
                                                                Box(
                                                                        modifier =
                                                                                Modifier
                                                                                        .size(60.dp)
                                                                                        .background(
                                                                                                color =
                                                                                                        if (isSelected
                                                                                                        )
                                                                                                                Primary300
                                                                                                        else
                                                                                                                WoodBrown400,
                                                                                                shape =
                                                                                                        CircleShape
                                                                                        )
                                                                                        .border(
                                                                                                width =
                                                                                                        if (isSelected
                                                                                                        )
                                                                                                                4.dp
                                                                                                        else
                                                                                                                0.dp,
                                                                                                color =
                                                                                                        if (isSelected
                                                                                                        )
                                                                                                                Primary300
                                                                                                        else
                                                                                                                Color.Transparent,
                                                                                                shape =
                                                                                                        CircleShape
                                                                                        )
                                                                                        .clip(
                                                                                                CircleShape
                                                                                        )
                                                                                        .clickable {
                                                                                                if (isSelected
                                                                                                ) {
                                                                                                        // If already selected, go back to peripheral
                                                                                                        onBackToPeripheral()
                                                                                                } else {
                                                                                                        // Select this artifact
                                                                                                        onArtifactClick(
                                                                                                                artifact
                                                                                                        )
                                                                                                }
                                                                                        },
                                                                        contentAlignment =
                                                                                Alignment.Center
                                                                ) {
                                                                        if (artifact.imgSrcList
                                                                                        .isNotBlank()
                                                                        ) {
                                                                                // Display artifact
                                                                                // image
                                                                                AsyncImage(
                                                                                        model =
                                                                                                ImageRequest
                                                                                                        .Builder(
                                                                                                                context
                                                                                                        )
                                                                                                        .data(
                                                                                                                artifact.imgSrcList
                                                                                                        )
                                                                                                        .crossfade(
                                                                                                                true
                                                                                                        )
                                                                                                        .build(),
                                                                                        contentDescription =
                                                                                                artifact.title,
                                                                                        modifier =
                                                                                                Modifier.fillMaxSize(),
                                                                                        contentScale =
                                                                                                ContentScale
                                                                                                        .Crop
                                                                                )
                                                                        } else {
                                                                                // Fallback to title
                                                                                // initial
                                                                                Box(
                                                                                        modifier =
                                                                                                Modifier.padding(
                                                                                                        12.dp
                                                                                                ),
                                                                                        contentAlignment =
                                                                                                Alignment
                                                                                                        .Center
                                                                                ) {
                                                                                        Text(
                                                                                                text =
                                                                                                        artifact.title
                                                                                                                .take(
                                                                                                                        1
                                                                                                                )
                                                                                                                .uppercase(),
                                                                                                color =
                                                                                                        Color.White,
                                                                                                style =
                                                                                                        MaterialTheme
                                                                                                                .typography
                                                                                                                .titleLarge,
                                                                                                fontWeight =
                                                                                                        FontWeight
                                                                                                                .Bold
                                                                                        )
                                                                                }
                                                                        }
                                                                }

                                                                // Artifact title
//                                                                Text(
//                                                                        text = artifact.title,
//                                                                        style =
//                                                                                MaterialTheme
//                                                                                        .typography
//                                                                                        .bodySmall,
//                                                                        color =
//                                                                                if (isSelected)
//                                                                                        Primary500
//                                                                                else SlateBlue400,
//                                                                        textAlign =
//                                                                                TextAlign.Center,
//                                                                        maxLines = 2,
//                                                                        fontWeight =
//                                                                                if (isSelected)
//                                                                                        FontWeight
//                                                                                                .Bold
//                                                                                else
//                                                                                        FontWeight
//                                                                                                .Normal
//                                                                )
                                                        }
                                                }
                                        }
                                } else {
                                        // Fallback to placeholder if no artifacts
                                        LazyRow(
                                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                                contentPadding = PaddingValues(horizontal = 16.dp)
                                        ) {
                                                items(2) { index ->
                                                        Box(
                                                                modifier =
                                                                        Modifier
                                                                                .size(60.dp)
                                                                                .background(
                                                                                        color =
                                                                                                WoodBrown400,
                                                                                        shape =
                                                                                                CircleShape
                                                                                )
                                                                                .padding(12.dp)
                                                        ) {
                                                                // Placeholder for artifact images
                                                                Box(
                                                                        modifier =
                                                                                Modifier
                                                                                        .fillMaxSize()
                                                                                        .background(
                                                                                                color =
                                                                                                        Color.White
                                                                                                                .copy(
                                                                                                                        alpha =
                                                                                                                                0.3f
                                                                                                                ),
                                                                                                shape =
                                                                                                        CircleShape
                                                                                        )
                                                                )
                                                        }
                                                }
                                        }
                                }
                        }

                        // Details section
                        Column(modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)) {
                                Text(
                                        text = stringResource("details"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                )

                                val description =
                                        if (isShowingArtifact) {
                                                selectedArtifact!!.description
                                        } else {
                                                peripheral.description
                                        }

                                Text(
                                        text = description.takeIf { !it.isNullOrBlank() }
                                                        ?: "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.\n\nLorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SlateBlue400,
                                )
                        }

                        // Bottom padding
                        Spacer(modifier = Modifier.height(32.dp))
                }
        }
}

private fun formatTime(milliseconds: Int): String {
        val seconds = milliseconds / 1000
        val minutes = seconds / 60
        val remainingSeconds = seconds % 60
        return "${minutes}:${remainingSeconds.toString().padStart(2, '0')}"
}

// Data class to save audio state
data class SavedAudioState(
        val mediaItem: com.example.dnm_beacon.services.MediaItem,
        val position: Int,
        val wasPlaying: Boolean
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun PeripheralDetailScreenPreview() {
        val context = LocalContext.current

        // Create mock peripheral data
        val mockPeripheral =
                PeripheralLocalization(
                        id = "1",
                        peripheralId = "sample-peripheral-id",
                        intId = 6,
                        macAddress = "AA:BB:CC:DD:EE:FF",
                        name = "Địa chất khoáng sản",
                        sectionName = "Thiên Nhiên và Con Người Đà Nẵng",
                        languageCode = "vi",
                        description =
                                "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.\n\nLorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur.",
                        descriptionAudioDuration = 147,
                        thumbnailSrc = "https://via.placeholder.com/400x280",
                        x = 100.0,
                        y = 200.0,
                        descriptionAudioUrl = "https://example.com/audio.mp3",
                        descriptionVideoUrl = "https://example.com/video.mp4",
                        welcomingText = "Welcome to the geology and mineral resources section!",
                        welcomingAudioUrl = "https://example.com/welcome.mp3",
                        suggestions = listOf("Suggestion 1", "Suggestion 2").toString(),
                        duration = "120"
                )

        // Create mock services
        val mockPlaylistService = remember { MediaPlaylistService(context) }

        // Mock playlist states
        val currentItem by remember {
                mutableStateOf<com.example.dnm_beacon.services.MediaItem?>(null)
        }
        val currentPosition by remember { mutableStateOf(67000) } // 1:07
        val totalDuration by remember { mutableStateOf(147000) } // 2:27
        val isServicePlaying by remember { mutableStateOf(false) }

        // Create mock artifact data
        val mockArtifacts =
                listOf(
                        ArtifactLocalization(
                                id = "1_vi",
                                artifactId = "artifact1",
                                languageCode = "vi",
                                title = "Mẫu đá granite",
                                description = "Mẫu đá granite có tuổi thọ 2.5 tỷ năm",
                                descriptionAudioUrl = "https://example.com/artifact1.mp3",
                                descriptionVideoUrl = null,
                                descriptionAudioDuration = 45,
                                thumbnailSrc = "https://via.placeholder.com/120x120",
                                imgSrcList =
                                        """["https://via.placeholder.com/400x300", "https://via.placeholder.com/400x300"]"""
                        ),
                        ArtifactLocalization(
                                id = "2_vi",
                                artifactId = "artifact2",
                                languageCode = "vi",
                                title = "Tinh thể thạch anh",
                                description = "Tinh thể thạch anh trong suốt từ núi Ngũ Hành Sơn",
                                descriptionAudioUrl = "https://example.com/artifact2.mp3",
                                descriptionVideoUrl = null,
                                descriptionAudioDuration = 38,
                                thumbnailSrc = "https://via.placeholder.com/120x120",
                                imgSrcList = """["https://via.placeholder.com/400x300"]"""
                        )
                )

        DisposableEffect(Unit) { onDispose { mockPlaylistService.release() } }

        MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.White) {
                        PeripheralDetailContent(
                                peripheral = mockPeripheral,
                                playlistService = mockPlaylistService,
                                currentItem = currentItem,
                                currentPosition = currentPosition,
                                totalDuration = totalDuration,
                                isServicePlaying = isServicePlaying,
                                isCurrentlyPlaying = false,
                                scrollState = rememberScrollState(),
                                artifacts = mockArtifacts,
                                selectedArtifact = null,
                                onArtifactClick = { /* Preview - no action */},
                                onBackToPeripheral = { /* Preview - no action */},
                                onNavigateBack = { /* Preview - no action */},
                                onMenuClick = { /* Preview - no action */}
                        )
                }
        }
}