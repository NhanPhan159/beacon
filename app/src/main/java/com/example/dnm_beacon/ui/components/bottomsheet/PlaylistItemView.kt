package com.example.dnm_beacon.ui.components.bottomsheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.services.MediaItem
import coil.compose.AsyncImage
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon

// PlaylistItem data class for playlist UI
data class PlaylistItem(
    val title: String,
    val status: String,
    val duration: String,
    val totalDuration: String = "",
    val progress: Float,
    val isPlaying: Boolean,
    val imageUrl: String? = null
)

@Composable
fun PlaylistItemView(
    item: PlaylistItem,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: ((Float) -> Unit)? = null
) {
    val glowColor by  animateColorAsState(
        if (item.isPlaying) Color(0x1AFFA726) else Color.Transparent,
        label = "glowColor"
    )
    Box(
        modifier = Modifier.background(glowColor, RoundedCornerShape(20.dp))
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Thumbnail
                if (!item.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.imageUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .clip(RectangleShape)
                            .size(64.dp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Box(
                        Modifier
                            .size(64.dp)
                            .background(Color(0xFFBDBDBD), RoundedCornerShape(12.dp))
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    // Status and Title
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = item.status,
                            fontWeight = FontWeight.Light,
                            fontSize = 12.sp,
                            color = if (item.isPlaying) Color(0xFF7CB342) else Color(0xFF607D8B)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFF222222)
                    )
                    Spacer(Modifier.height(2.dp))
                    // Duration row
                    Row(verticalAlignment = Alignment.CenterVertically) {

                        Text(
                            text = item.duration,
                            fontSize = 14.sp,
                            color = Color(0xFF607D8B)
                        )
                        if (item.totalDuration.isNotBlank()) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "/ ${item.totalDuration}",
                                fontSize = 14.sp,
                                color = Color(0xFFB0BEC5)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .background(Color(0xFFE0E0E0), RoundedCornerShape(2.dp))
                                .then(
                                    if (onSeek != null && item.isPlaying) {
                                        Modifier.pointerInput(Unit) {
                                            detectTapGestures { offset ->
                                                val progressBarWidth = size.width
                                                val clickPosition = offset.x / progressBarWidth
                                                onSeek(clickPosition.coerceIn(0f, 1f))
                                            }
                                        }
                                    } else Modifier
                                )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(item.progress)
                                    .background(Color(0xFFFFA726), RoundedCornerShape(2.dp))
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        // Play/Pause button
                        IconButton(
                            onClick = onPlayPause,
                            modifier = Modifier.size(16.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isPlaying) Icons.Default.Refresh else Icons.Default.PlayArrow,
                                contentDescription = if (item.isPlaying) "Pause" else "Play",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        IconButton(onClick = onNext, modifier = Modifier.size(16.dp)) {
                            Text("⏭")
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun PreviewPlaylistItemView() {
    Column(Modifier.padding(16.dp)) {
        PlaylistItemView(
            item = PlaylistItem(
                title = "6. Địa chất khoáng sản",
                status = "Đang phát",
                duration = "0:40",
                totalDuration = "2:27",
                progress = 0.3f,
                isPlaying = true,
                imageUrl = null // Replace with a real image URL to test
            ),
            onPlayPause = { println("Play/Pause clicked") },
            onNext = { println("Next clicked") },
            onPrevious = { println("Previous clicked") },
            onSeek = { progress -> println("Seek to: $progress") }
        )
        Spacer(Modifier.height(16.dp))
        PlaylistItemView(
            item = PlaylistItem(
                title = "7. Đà Nẵng thời tiền - sơ sử",
                status = "Đang chờ",
                duration = "0:00",
                totalDuration = "2:27",
                progress = 0.0f,
                isPlaying = false,
                imageUrl = null // Replace with a real image URL to test
            ),
            onPlayPause = { println("Play/Pause clicked") },
            onNext = { println("Next clicked") },
            onPrevious = { println("Previous clicked") },
            onSeek = null
        )
    }
}