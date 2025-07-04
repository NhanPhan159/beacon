package com.example.dnm_beacon.ui.components.bottomsheet

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.dnm_beacon.ui.theme.WoodBrown500
import com.example.dnm_beacon.utils.DevUtils

// PlaylistItem data class for playlist UI
data class PlaylistItem(
        val title: String,
        val status: String,
        val duration: String,
        val totalDuration: String = "",
        val progress: Float,
        val isPlaying: Boolean,
        val imageUrl: String? = null,
        val speedText: String = "1x",
        val peripheralId: String? = null
)

@Composable
fun PlaylistItemView(
        item: PlaylistItem,
        onPlayPause: () -> Unit,
        onNext: () -> Unit,
        onPrevious: () -> Unit,
        onSeek: ((Float) -> Unit)? = null,
        onSpeedChange: (() -> Unit)? = null,
        onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current

    val glowColor by
            animateColorAsState(
                    if (item.isPlaying) Color(0x1AFFA726) else Color.Transparent,
                    label = "glowColor"
            )

    LaunchedEffect(item) {
        DevUtils.logI("PlaylistItemView", "item: $item" )
    }

    Box(modifier = Modifier.background(glowColor, RoundedCornerShape(20.dp)).clickable {
        onClick?.invoke()
    }) {
        Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                // Thumbnail
                if (!item.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model =
                            ImageRequest.Builder(context)
                                .data(
                                    if (item.imageUrl.isNotBlank()) {
                                        item.imageUrl
                                    } else {
                                        null
                                    }
                                )
                                .crossfade(true)
                                .build(),
                        contentDescription = null,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp)).size(64.dp),
                            contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                            Modifier.size(64.dp)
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
                        Text(text = item.duration, fontSize = 14.sp, color = Color(0xFF607D8B))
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
                                modifier =
                                        Modifier.weight(1f)
                                                .height(4.dp)
                                                .background(
                                                        Color(0xFFE0E0E0),
                                                        RoundedCornerShape(2.dp)
                                                )
                                                .then(
                                                        if (onSeek != null && item.isPlaying) {
                                                            Modifier.pointerInput(Unit) {
                                                                detectTapGestures { offset ->
                                                                    val progressBarWidth =
                                                                            size.width
                                                                    val clickPosition =
                                                                            offset.x /
                                                                                    progressBarWidth
                                                                    onSeek(
                                                                            clickPosition.coerceIn(
                                                                                    0f,
                                                                                    1f
                                                                            )
                                                                    )
                                                                }
                                                            }
                                                        } else Modifier
                                                )
                        ) {
                            Box(
                                    modifier =
                                            Modifier.fillMaxHeight()
                                                    .fillMaxWidth(item.progress)
                                                    .background(
                                                            Color(0xFFFFA726),
                                                            RoundedCornerShape(2.dp)
                                                    )
                            )
                        }
                        Spacer(Modifier.width(4.dp))

                        // Play/Pause button
                        IconButton(
                            onClick = onPlayPause,
                            modifier = Modifier.width(20.dp).height(20.dp)
                        ) {
                            Icon(
                                painter =
                                    if (item.isPlaying)
                                        painterResource(R.drawable.pause)
                                    else painterResource(R.drawable.play_icon),
                                contentDescription =
                                    if (item.isPlaying) "Pause" else "Play",
                                tint = WoodBrown500,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))

                        // Next button
                        IconButton(
                            onClick = { onNext() },
                            modifier = Modifier.width(20.dp).height(20.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.skip),
                                contentDescription = "Next",
                                modifier = Modifier.size(16.dp),
                                tint = WoodBrown500
                            )
                        }

                        // Speed indicator
                        Text(
                            text = item.speedText,
                            fontSize = 14.sp,
                            color = WoodBrown500,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(30.dp).clickable {
                                onSpeedChange?.invoke()
                            },
                            textAlign = TextAlign.Center
                        )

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
                item =
                        PlaylistItem(
                                title = "6. Địa chất khoáng sản",
                                status = "Đang phát",
                                duration = "0:40",
                                totalDuration = "2:27",
                                progress = 0.3f,
                                isPlaying = true,
                                imageUrl = null, // Replace with a real image URL to test
                                speedText = "1x"
                        ),
                onPlayPause = { println("Play/Pause clicked") },
                onNext = { println("Next clicked") },
                onPrevious = { println("Previous clicked") },
                onSeek = { progress -> println("Seek to: $progress") },
                onSpeedChange = { println("Speed changed") }
        )
        Spacer(Modifier.height(16.dp))
        PlaylistItemView(
                item =
                        PlaylistItem(
                                title = "7. Đà Nẵng thời tiền - sơ sử",
                                status = "Đang chờ",
                                duration = "0:00",
                                totalDuration = "2:27",
                                progress = 0.0f,
                                isPlaying = false,
                                imageUrl = null, // Replace with a real image URL to test
                                speedText = "1x"
                        ),
                onPlayPause = { println("Play/Pause clicked") },
                onNext = { println("Next clicked") },
                onPrevious = { println("Previous clicked") },
                onSeek = null,
                onSpeedChange = null
        )
    }
}
