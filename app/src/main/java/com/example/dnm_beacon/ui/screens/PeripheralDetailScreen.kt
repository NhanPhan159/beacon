package com.example.dnm_beacon.ui.screens.s

import androidx.compose.foundation.ScrollState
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.services.MediaPlaylistService
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.sync.database.ArtifactLocalization
import com.example.dnm_beacon.sync.database.PeripheralLocalization
import com.example.dnm_beacon.utils.Func
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeripheralDetailScreen(
        peripheralId: String,
        languageCode: String,
        syncViewModel: SyncViewModel,
        playlistService: MediaPlaylistService,
        mapViewModel: com.example.dnm_beacon.ui.viewmodel.MapViewModel,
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

    // Fetch peripheral data and artifacts
    LaunchedEffect(peripheralId, languageCode) {
        try {
            isLoading = true
            error = null

            val peripheralData =
                    withContext(Dispatchers.IO) {
                        syncViewModel.getLocalizedPeripheralById(peripheralId, languageCode)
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

    // Check if this peripheral's audio is currently playing
    val mediaItem =
            remember(peripheral) {
                peripheral?.let { peri -> Func.getMediaItemFromLocalizedPeripheral(peri) }
            }
    val isCurrentlyPlaying =
            currentItem?.let { current ->
                mediaItem?.let { media -> current.id == media.id && isServicePlaying }
            } == true

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        // Content with loading and error states
        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFFFA726))
                }
            }
            error != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                                text = error ?: "Unknown error",
                                color = Color.Red,
                                fontSize = 16.sp,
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
                                                containerColor = Color(0xFFFFA726)
                                        )
                        ) { Text("Retry", color = Color.White) }
                    }
                }
            }
            peripheral != null -> {
                PeripheralDetailContent(
                        peripheral = peripheral!!,
                        artifacts = artifacts,
                        playlistService = playlistService,
                        mapViewModel = mapViewModel,
                        currentItem = currentItem,
                        currentPosition = currentPosition.toLong(),
                        totalDuration = totalDuration.toLong(),
                        isServicePlaying = isServicePlaying,
                        isCurrentlyPlaying = isCurrentlyPlaying,
                        scrollState = scrollState,
                        onNavigateBack = onNavigateBack,
                        onMenuClick = onMenuClick
                )
            }
            else -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = "No data available", color = Color.Gray, fontSize = 16.sp)
                }
            }
        }
    }
}

@Composable
private fun PeripheralDetailContent(
        peripheral: PeripheralLocalization,
        artifacts: List<ArtifactLocalization>,
        playlistService: MediaPlaylistService,
        mapViewModel: com.example.dnm_beacon.ui.viewmodel.MapViewModel,
        currentItem: com.example.dnm_beacon.services.MediaItem?,
        currentPosition: Long,
        totalDuration: Long,
        isServicePlaying: Boolean,
        isCurrentlyPlaying: Boolean,
        scrollState: ScrollState,
        onNavigateBack: () -> Unit,
        onMenuClick: () -> Unit
) {
    val context = LocalContext.current
    val mediaItem = remember(peripheral) { Func.getMediaItemFromLocalizedPeripheral(peripheral) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Custom header
        Row(
                modifier =
                        Modifier.fillMaxWidth()
                                .background(Color.White)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
        ) {
            // Back button
            IconButton(
                    onClick = onNavigateBack,
            ) {
                Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFFFFA726),
                        modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Title and location
            Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                        text = peripheral.name,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black
                )
                Row(
                        verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = "Location",
                            tint = Color(0xFFFFA726),
                            modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = peripheral.sectionName, fontSize = 14.sp, color = Color(0xFF666666))
                }
            }

            // Menu button
            IconButton(onClick = { onMenuClick() }) {
                Icon(
                        imageVector = Icons.Default.Menu,
                        contentDescription = "Menu",
                        tint = Color(0xFFFFA726),
                        modifier = Modifier.size(24.dp)
                )
            }
        }

        // Scrollable content
        Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
            // Hero image with pagination dots
            Box(modifier = Modifier.fillMaxWidth().height(280.dp)) {
                AsyncImage(
                        model =
                                ImageRequest.Builder(context)
                                        .data(
                                                if (peripheral.imgSrcList.isNotBlank())
                                                        peripheral.imgSrcList
                                                else null
                                        )
                                        .crossfade(true)
                                        .build(),
                        contentDescription = peripheral.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                )

                // Pagination dots
                Row(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    repeat(3) { index ->
                        Box(
                                modifier =
                                        Modifier.size(8.dp)
                                                .background(
                                                        color =
                                                                if (index == 0) Color.White
                                                                else Color.White.copy(alpha = 0.5f),
                                                        shape = CircleShape
                                                )
                        )
                    }
                }
            }

            // Audio player section
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                // Time and progress
                Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Time display
                    val formattedCurrentTime =
                            if (isCurrentlyPlaying) formatTime(currentPosition.toInt()) else "0:00"
                    val formattedTotalTime =
                            if (isCurrentlyPlaying) formatTime(totalDuration.toInt())
                            else {
                                peripheral.descriptionAudioDuration?.let {
                                    "${it / 60}:${(it % 60).toString().padStart(2, '0')}"
                                }
                                        ?: "2:27"
                            }

                    Text(
                            text = "$formattedCurrentTime / $formattedTotalTime",
                            fontSize = 14.sp,
                            color = Color.Black,
                            fontWeight = FontWeight.Medium
                    )

                    // Progress bar
                    val progress =
                            if (totalDuration > 0 && isCurrentlyPlaying) {
                                (currentPosition.toFloat() / totalDuration.toFloat()).coerceIn(
                                        0f,
                                        1f
                                )
                            } else 0f

                    LinearProgressIndicator(
                            progress = { progress },
                            modifier =
                                    Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)),
                            color = Color(0xFF4CAF50),
                            trackColor = Color(0xFFE0E0E0)
                    )

                    // Play button
                    IconButton(
                            onClick = {
                                if (mediaItem != null) {
                                    if (isCurrentlyPlaying) {
                                        playlistService.pause()
                                    } else {
                                        playlistService.playImmediately(mediaItem)
                                    }
                                }
                            },
                            modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                                imageVector =
                                        if (isCurrentlyPlaying) Icons.Default.Refresh
                                        else Icons.Default.PlayArrow,
                                contentDescription = if (isCurrentlyPlaying) "Pause" else "Play",
                                tint = Color.Black,
                                modifier = Modifier.size(20.dp)
                        )
                    }

                    // Speed indicator
                    Text(
                            text = "1x",
                            fontSize = 14.sp,
                            color = Color.Black,
                            fontWeight = FontWeight.Medium
                    )
                }
            }

            // Representative artifacts section
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                        text = stringResource("representative_artifacts"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)
                )

                if (artifacts.isNotEmpty()) {
                    LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp)
                    ) {
                        items(artifacts) { artifact ->
                            Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.clickable {
                                        // Log artifact selection for session logging
                                        mapViewModel.logArtifactSelection(artifact.id)
                                    }
                            ) {
                                // Artifact image container
                                Box(
                                        modifier =
                                                Modifier.size(60.dp)
                                                        .background(
                                                                color = Color(0xFFD32F2F),
                                                                shape = CircleShape
                                                        )
                                                        .clip(CircleShape),
                                        contentAlignment = Alignment.Center
                                ) {
                                    if (artifact.imgSrcList.isNotBlank()) {
                                        // Display artifact image
                                        AsyncImage(
                                                model =
                                                        ImageRequest.Builder(context)
                                                                .data(artifact.imgSrcList)
                                                                .crossfade(true)
                                                                .build(),
                                                contentDescription = artifact.title,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                        )
                                    } else {
                                        // Fallback to title initial
                                        Box(
                                                modifier = Modifier.padding(12.dp),
                                                contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                    text = artifact.title.take(1).uppercase(),
                                                    color = Color.White,
                                                    fontSize = 20.sp,
                                                    fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                // Artifact title
                                Text(
                                        text = artifact.title,
                                        fontSize = 12.sp,
                                        color = Color.Black,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        modifier = Modifier.width(80.dp)
                                )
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
                                            Modifier.size(60.dp)
                                                    .background(
                                                            color = Color(0xFFD32F2F),
                                                            shape = CircleShape
                                                    )
                                                    .padding(12.dp)
                            ) {
                                // Placeholder for artifact images
                                Box(
                                        modifier =
                                                Modifier.fillMaxSize()
                                                        .background(
                                                                color =
                                                                        Color.White.copy(
                                                                                alpha = 0.3f
                                                                        ),
                                                                shape = CircleShape
                                                        )
                                )
                            }
                        }
                    }
                }
            }

            // Details section
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                        text = stringResource("details"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.padding(bottom = 16.dp)
                )

                Text(
                        text = peripheral.description.takeIf { !it.isNullOrBlank() }
                                        ?: "Lorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur. Excepteur sint occaecat cupidatat non proident, sunt in culpa qui officia deserunt mollit anim id est laborum.\n\nLorem ipsum dolor sit amet, consectetur adipiscing elit, sed do eiusmod tempor incididunt ut labore et dolore magna aliqua. Ut enim ad minim veniam, quis nostrud exercitation ullamco laboris nisi ut aliquip ex ea commodo consequat. Duis aute irure dolor in reprehenderit in voluptate velit esse cillum dolore eu fugiat nulla pariatur.",
                        fontSize = 14.sp,
                        color = Color(0xFF666666),
                        lineHeight = 20.sp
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
    val currentItem by remember { mutableStateOf<com.example.dnm_beacon.services.MediaItem?>(null) }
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
                    mapViewModel = com.example.dnm_beacon.ui.viewmodel.MapViewModel(),
                    currentItem = currentItem,
                    currentPosition = currentPosition.toLong(),
                    totalDuration = totalDuration.toLong(),
                    isServicePlaying = isServicePlaying,
                    isCurrentlyPlaying = false,
                    scrollState = rememberScrollState(),
                    artifacts = mockArtifacts,
                    onNavigateBack = { /* Preview - no action */},
                    onMenuClick = { /* Preview - no action */ }
            )
        }
    }
}
