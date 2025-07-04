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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.dnm_beacon.R
import com.example.dnm_beacon.services.MediaPlaylistService
import com.example.dnm_beacon.sync.database.PeripheralLocalization
import com.example.dnm_beacon.ui.theme.SlateBlue400
import com.example.dnm_beacon.ui.theme.SlateBlue500
import com.example.dnm_beacon.ui.theme.WoodBrown500
import com.example.dnm_beacon.ui.viewmodel.AppMode
import com.example.dnm_beacon.utils.Func

@Composable
fun BeaconDetailFloatingCard(
        beacon: PeripheralLocalization?,
        playlistService: MediaPlaylistService,
        modifier: Modifier = Modifier,
        appMode: AppMode,
        onAppModeChange: (AppMode) -> Unit,
        onDismiss: () -> Unit = {},
        onNavigateToPeripheralDetail: (PeripheralLocalization) -> Unit = {},
        onClickBackCurrentAudio: () -> Unit
) {
        val context = LocalContext.current

        val density = LocalDensity.current

        // Get real-time data from playlist service
        val currentItem by playlistService.currentItem.collectAsState()
        val currentPosition by playlistService.currentPosition.collectAsState()
        val totalDuration by playlistService.totalDuration.collectAsState()
        val isServicePlaying by playlistService.isPlayingFlow.collectAsState()
        val playbackSpeed by playlistService.playbackSpeed.collectAsState()

        beacon?.let { beaconData ->
                Box(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        val isCurrentlyPlaying =
                                currentItem?.let { current ->
                                        val mediaItem =
                                                Func.getMediaItemFromLocalizedPeripheral(beaconData)
                                        current.id == mediaItem?.id && isServicePlaying
                                } == true

                        Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                                if (!isCurrentlyPlaying && isServicePlaying) {
                                        BackAudioButton(onClick = onClickBackCurrentAudio)
                                }

                                Card(
                                        modifier =
                                                Modifier.clickable {
                                                        onNavigateToPeripheralDetail(beaconData)
                                                },
                                        shape = RoundedCornerShape(24.dp),
                                        elevation =
                                                CardDefaults.cardElevation(defaultElevation = 8.dp),
                                        colors =
                                                CardDefaults.cardColors(
                                                        containerColor = Color.White
                                                )
                                ) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                                // Header image
                                                AsyncImage(
                                                        model =
                                                                ImageRequest.Builder(context)
                                                                        .data(
                                                                                if (beaconData
                                                                                                .imgSrcList
                                                                                                .isNotBlank()
                                                                                )
                                                                                        beaconData
                                                                                                .imgSrcList
                                                                                else null
                                                                        )
                                                                        .crossfade(true)
                                                                        .build(),
                                                        contentDescription = beaconData.name,
                                                        modifier =
                                                                Modifier.fillMaxWidth()
                                                                        .height(140.dp)
                                                                        .clip(
                                                                                RoundedCornerShape(
                                                                                        topStart =
                                                                                                16.dp,
                                                                                        topEnd =
                                                                                                16.dp
                                                                                )
                                                                        )
                                                                        .background(
                                                                                Color(0xFFF5F5F5)
                                                                        ),
                                                        contentScale = ContentScale.Crop
                                                )

                                                // Content section
                                                Column(
                                                        modifier =
                                                                Modifier.fillMaxWidth()
                                                                        .padding(vertical = 8.dp)
                                                                        .padding(
                                                                                horizontal = 16.dp
                                                                        ),
                                                        horizontalAlignment =
                                                                Alignment.CenterHorizontally,
                                                ) {
                                                        // Title
                                                        Text(
                                                                text =
                                                                        "${beaconData.intId}.${beaconData.name}",
                                                                style =
                                                                        MaterialTheme.typography
                                                                                .titleSmall
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        // Location with pin icon
                                                        if (beaconData.sectionName.isNotBlank()) {
                                                                Row(
                                                                        verticalAlignment =
                                                                                Alignment
                                                                                        .CenterVertically
                                                                ) {
                                                                        Icon(
                                                                                imageVector =
                                                                                        Icons.Default
                                                                                                .LocationOn,
                                                                                contentDescription =
                                                                                        "Location Icon",
                                                                                tint =
                                                                                        Color(
                                                                                                0xFFFFA726
                                                                                        ),
                                                                                modifier =
                                                                                        Modifier.size(
                                                                                                14.dp
                                                                                        )
                                                                        )
                                                                        Spacer(
                                                                                modifier =
                                                                                        Modifier.width(
                                                                                                4.dp
                                                                                        )
                                                                        )
                                                                        Text(
                                                                                text =
                                                                                        beaconData
                                                                                                .sectionName,
                                                                                style =
                                                                                        MaterialTheme
                                                                                                .typography
                                                                                                .bodySmall,
                                                                                color = SlateBlue500
                                                                                //
                                                                                //  fontSize =
                                                                                // 14.sp,
                                                                                //
                                                                                //  color =
                                                                                // Color(0xFF666666),
                                                                                )
                                                                }
                                                        }

                                                        //                    Spacer(modifier =
                                                        // Modifier.size(4.dp))

                                                        // Audio controls section - all in one row
                                                        Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                verticalAlignment =
                                                                        Alignment.CenterVertically,
                                                                horizontalArrangement =
                                                                        Arrangement.spacedBy(8.dp)
                                                        ) {
                                                                // Time display
                                                                val formattedCurrentTime =
                                                                        formatTime(currentPosition)
                                                                val formattedTotalTime =
                                                                        formatTime(totalDuration)

                                                                Text(
                                                                        text =
                                                                                "$formattedCurrentTime / $formattedTotalTime",
                                                                        style =
                                                                                MaterialTheme
                                                                                        .typography
                                                                                        .bodySmall,
                                                                        color = SlateBlue400
                                                                )

                                                                // Progress bar

                                                                val progress =
                                                                        if (!isCurrentlyPlaying) {
                                                                                0f
                                                                        } else if (totalDuration > 0
                                                                        ) {
                                                                                (currentPosition
                                                                                                .toFloat() /
                                                                                                totalDuration
                                                                                                        .toFloat())
                                                                                        .coerceIn(
                                                                                                0f,
                                                                                                1f
                                                                                        )
                                                                        } else 0f

                                                                LinearProgressIndicator(
                                                                        progress = { progress },
                                                                        modifier =
                                                                                Modifier.weight(1f)
                                                                                        .height(
                                                                                                4.dp
                                                                                        )
                                                                                        .clip(
                                                                                                RoundedCornerShape(
                                                                                                        2.dp
                                                                                                )
                                                                                        ),
                                                                        color = Color(0xFFFFA726),
                                                                        trackColor =
                                                                                Color(0xFFE0E0E0),
                                                                )

                                                                // Play/Pause button
                                                                IconButton(
                                                                        onClick = {
                                                                                val mediaItem =
                                                                                        Func.getMediaItemFromLocalizedPeripheral(
                                                                                                beaconData
                                                                                        )
                                                                                if (mediaItem !=
                                                                                                null
                                                                                ) {
                                                                                        if (!isCurrentlyPlaying
                                                                                        ) {
                                                                                                if (appMode ==
                                                                                                                AppMode.AUTO
                                                                                                ) {
                                                                                                        onAppModeChange(
                                                                                                                AppMode.DISCOVERY
                                                                                                        )
                                                                                                }
                                                                                                playlistService
                                                                                                        .playImmediately(
                                                                                                                item =
                                                                                                                        mediaItem,
                                                                                                        )
                                                                                        } else if (currentItem
                                                                                                        ?.id ==
                                                                                                        mediaItem
                                                                                                                .id &&
                                                                                                        isServicePlaying
                                                                                        ) {
                                                                                                playlistService
                                                                                                        .pause()
                                                                                        } else {
                                                                                                playlistService
                                                                                                        .resume()
                                                                                        }
                                                                                }
                                                                        },
                                                                        modifier =
                                                                                Modifier.width(
                                                                                                20.dp
                                                                                        )
                                                                                        .height(
                                                                                                20.dp
                                                                                        )
                                                                ) {
                                                                        Icon(
                                                                                painter =
                                                                                        if (isCurrentlyPlaying
                                                                                        )
                                                                                                painterResource(
                                                                                                        R.drawable
                                                                                                                .pause
                                                                                                )
                                                                                        else
                                                                                                painterResource(
                                                                                                        R.drawable
                                                                                                                .play_icon
                                                                                                ),
                                                                                contentDescription =
                                                                                        if (isCurrentlyPlaying
                                                                                        )
                                                                                                "Pause"
                                                                                        else "Play",
                                                                                tint = WoodBrown500,
                                                                                modifier =
                                                                                        Modifier.size(
                                                                                                16.dp
                                                                                        )
                                                                        )
                                                                }

                                                                // Next button
                                                                IconButton(
                                                                        onClick = {
                                                                                playlistService
                                                                                        .skipToNext()
                                                                        },
                                                                        modifier =
                                                                                Modifier.width(
                                                                                                20.dp
                                                                                        )
                                                                                        .height(
                                                                                                20.dp
                                                                                        )
                                                                ) {
                                                                        Icon(
                                                                                painter =
                                                                                        painterResource(
                                                                                                R.drawable
                                                                                                        .skip
                                                                                        ),
                                                                                contentDescription =
                                                                                        "Next",
                                                                                modifier =
                                                                                        Modifier.size(
                                                                                                16.dp
                                                                                        ),
                                                                                tint = WoodBrown500
                                                                        )
                                                                }

                                                                // Speed indicator
                                                                val displaySpeed =
                                                                        if (playbackSpeed == 1.0f)
                                                                                "1x"
                                                                        else if (playbackSpeed ==
                                                                                        1.5f
                                                                        )
                                                                                "1.5x"
                                                                        else if (playbackSpeed ==
                                                                                        2.0f
                                                                        )
                                                                                "2x"
                                                                        else "${playbackSpeed}x"
                                                                Text(
                                                                        text = displaySpeed,
                                                                        fontSize = 14.sp,
                                                                        color = WoodBrown500,
                                                                        fontWeight =
                                                                                FontWeight.Bold,
                                                                        modifier =
                                                                                Modifier.width(
                                                                                                30.dp
                                                                                        )
                                                                                        .clickable {
                                                                                                playlistService
                                                                                                        .cyclePlaybackSpeed()
                                                                                        },
                                                                        textAlign = TextAlign.Center
                                                                )
                                                        }
                                                }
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
                        modifier =
                                Modifier.fillMaxSize().background(Color(0xFFF5F5F5)).padding(16.dp),
                        contentAlignment = Alignment.Center
                ) {
                        BeaconDetailFloatingCard(
                                beacon = sampleBeacon,
                                playlistService = mockPlaylistService,
                                modifier = Modifier.fillMaxWidth(),
                                appMode = AppMode.DISCOVERY,
                                onAppModeChange = {},
                                onClickBackCurrentAudio = {}
                        )
                }
        }
}
