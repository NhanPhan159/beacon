package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.dnm_beacon.services.MediaPlaylistService
import com.example.dnm_beacon.sync.database.PeripheralLocalization
import com.example.dnm_beacon.utils.DevUtils
import com.example.dnm_beacon.utils.Func

@Composable
fun BeaconDetailFloatingCard(
        beacon: PeripheralLocalization?,
        playlistService: MediaPlaylistService,
        modifier: Modifier = Modifier,
        onDismiss: () -> Unit = {},
        onNavigateToPeripheralDetail: (PeripheralLocalization) -> Unit = {}
) {
    val context = LocalContext.current

    // Get real-time data from playlist service
    val currentItem by playlistService.currentItem.collectAsState()
    val currentPosition by playlistService.currentPosition.collectAsState()
    val totalDuration by playlistService.totalDuration.collectAsState()
    val isServicePlaying by playlistService.isPlayingFlow.collectAsState()

    DevUtils.logI("BeaconDetailFloatingCard", "Current Item: $beacon")

    beacon?.let { beaconData ->
        Card(
                modifier =
                        modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable {
                            onNavigateToPeripheralDetail(beaconData)
                        },
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                // Header image
                AsyncImage(
                        model =
                                ImageRequest.Builder(context)
                                        .data(
                                                if (beaconData.thumbnailSrc.isNotBlank())
                                                        beaconData.thumbnailSrc
                                                else null
                                        )
                                        .crossfade(true)
                                        .build(),
                        contentDescription = beaconData.name,
                        modifier =
                                Modifier.fillMaxWidth()
                                        .height(120.dp)
                                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                        .background(Color(0xFFF5F5F5)),
                        contentScale = ContentScale.Crop
                )

                // Content section
                Column(
                        modifier =
                                Modifier.fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Title
                    Text(
                            text = beaconData.name,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            fontSize = 16.sp
                    )

                    // Location with pin icon
                    if (beaconData.sectionName.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            //                            Text(
                            //                                text = "📍",
                            //                                fontSize = 16.sp,
                            //                                color = Color(0xFFFFA726)
                            //                            )
                            Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = "Location Icon",
                                    tint = Color(0xFFFFA726),
                                    modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                    text = beaconData.sectionName,
                                    fontSize = 14.sp,
                                    color = Color(0xFF666666),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.size(4.dp))

                    // Audio controls section - all in one row
                    Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Time display
                        val formattedCurrentTime = formatTime(currentPosition)
                        val formattedTotalTime = formatTime(totalDuration)

                        Text(
                                text = "$formattedCurrentTime / $formattedTotalTime",
                                fontSize = 12.sp,
                                color = Color(0xFF666666),
                                fontWeight = FontWeight.Medium,
                        )

                        // Progress bar
                        val progress =
                                if (totalDuration > 0) {
                                    (currentPosition.toFloat() / totalDuration.toFloat()).coerceIn(
                                            0f,
                                            1f
                                    )
                                } else 0f

                        LinearProgressIndicator(
                                progress = { progress },
                                modifier =
                                        Modifier.weight(1f)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp)),
                                color = Color(0xFFFFA726),
                                trackColor = Color(0xFFE0E0E0),
                        )

                        // Play/Pause button
                        IconButton(
                                onClick = {
                                    val mediaItem =
                                            Func.getMediaItemFromLocalizedPeripheral(beaconData)
                                    if (mediaItem != null) {
                                        if (currentItem?.id == mediaItem.id && isServicePlaying) {
                                            playlistService.pause()
                                        } else {
                                            playlistService.playImmediately(mediaItem)
                                        }
                                    }
                                },
                                modifier = Modifier.size(20.dp)
                        ) {
                            val isCurrentlyPlaying =
                                    currentItem?.let { current ->
                                        val mediaItem =
                                                Func.getMediaItemFromLocalizedPeripheral(beaconData)
                                        current.id == mediaItem?.id && isServicePlaying
                                    } == true

                            Icon(
                                    imageVector =
                                            if (isCurrentlyPlaying) Icons.Default.Refresh
                                            else Icons.Default.PlayArrow,
                                    contentDescription =
                                            if (isCurrentlyPlaying) "Pause" else "Play",
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                            )
                        }

                        // Next button
                        IconButton(
                                onClick = { playlistService.skipToNext() },
                                modifier = Modifier.size(20.dp)
                        ) {
                            Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Next",
                                    tint = Color.Black,
                                    modifier = Modifier.size(20.dp)
                            )
                        }

                        // Speed indicator
                        Text(
                                text = "1x",
                                fontSize = 12.sp,
                                color = Color.Black,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.width(16.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun formatTime(milliseconds: Int): String {
    val seconds = milliseconds / 1000
    val minutes = seconds / 60
    val remainingSeconds = seconds % 60
    return "${minutes}:${remainingSeconds.toString().padStart(2, '0')}"
}

@Preview(showBackground = true)
@Composable
fun BeaconDetailFloatingCardPreview() {
    // Sample beacon data
    val sampleBeacon =
            PeripheralLocalization(
                    id = "1", // Assuming id is String
                    peripheralId = "sample-peripheral-id",
                    intId = 1, // Assuming intId is Int
                    macAddress = "AA:BB:CC:DD:EE:FF",
                    name = "Địa chất khoáng sản",
                    sectionName = "Thiên Nhiên và Con Người Đà Nẵng",
                    languageCode = "vi",
                    description = "Sample description of the beacon location",
                    descriptionAudioDuration = 147,
                    thumbnailSrc = "https://example.com/image.jpg",
                    x = 100.0,
                    y = 200.0,
                    descriptionAudioUrl = "https://example.com/audio.mp3",
                    descriptionVideoUrl = "https://example.com/video.mp4",
                    welcomingText = "Welcome to the beacon!",
                    welcomingAudioUrl = "https://example.com/welcome.mp3",
                    suggestions = listOf("Suggestion 1", "Suggestion 2").toString(),
                    duration = "120"
            )

    // Create a composable function that provides a mock service for preview
    @Composable
    fun rememberMockPlaylistService(): MediaPlaylistService {
        val context = LocalContext.current
        val service = remember { MediaPlaylistService(context) }

        // Use remember and DisposableEffect to set up the mock values
        DisposableEffect(Unit) {
            // These are example values for preview purposes

            //            service.currentPosition = MutableStateFlow(67000) // 1:07
            //            service.totalDuration = MutableStateFlow(147000) // 2:27
            //            service.isPlayingFlow = MutableStateFlow(false)

            onDispose {}
        }

        return service
    }

    val mockPlaylistService = rememberMockPlaylistService()

    MaterialTheme {
        Box(
                modifier = Modifier.fillMaxSize().background(Color(0xFFF5F5F5)).padding(16.dp),
                contentAlignment = Alignment.Center
        ) {
            BeaconDetailFloatingCard(
                    beacon = sampleBeacon,
                    playlistService = mockPlaylistService,
                    modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
