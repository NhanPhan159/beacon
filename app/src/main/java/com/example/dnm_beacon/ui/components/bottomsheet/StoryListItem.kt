package com.example.dnm_beacon.ui.components.bottomsheet

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.dnm_beacon.R
import com.example.dnm_beacon.ui.theme.SlateBlue500

@Composable
fun StoryListItem(
        title: String,
        duration: String,
        sectionName: String,
        imageUrl: String? = null,
        isSelected: Boolean = false,
        isActive: Boolean = false,
        number: Int? = null,
        onClick: (() -> Unit)? = null
) {
        val borderColor =
                when {
                        isActive -> Color(0xFFFFA726) // Orange border for active
                        isSelected -> Color(0xFF9C4DFF) // Purple border for selected
                        else -> Color.Transparent
                }
        val borderWidth = if (isActive || isSelected) 2.dp else 0.dp
        val shadowColor =
                when {
                        isActive -> Color(0x33FFA726)
                        isSelected -> Color(0x339C4DFF)
                        else -> Color(0x1A000000)
                }
        //    val shadowElevation = when {
        //        isActive -> 12.dp
        //        isSelected -> 10.dp
        //        else -> 6.dp
        //    }
        val glowColor by
                animateColorAsState(
                        if (isActive) Color(0x1AFFA726) else Color.Transparent,
                        label = "glowColor"
                )
        Box(modifier = Modifier.background(glowColor, RoundedCornerShape(20.dp))) {
                Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        //            shadowElevation = shadowElevation,
                        shadowElevation = 6.dp,
                        modifier =
                                Modifier.fillMaxWidth()
                                        .then(
                                                if (onClick != null)
                                                        Modifier.clickable { onClick() }
                                                else Modifier
                                        )
                        //                .then(if (borderWidth > 0.dp) Modifier.border(borderWidth,
                        // borderColor, RoundedCornerShape(20.dp)) else Modifier)
                        ) {
                        Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                        ) {
                                // Thumbnail
                                if (!imageUrl.isNullOrBlank()) {
                                        AsyncImage(
                                                model = imageUrl,
                                                contentDescription = null,
                                                modifier =
                                                        Modifier.clip(RoundedCornerShape(12.dp))
                                                                .size(64.dp),
                                                contentScale = ContentScale.Crop
                                        )
                                } else {
                                        Box(
                                                Modifier.size(64.dp)
                                                        .background(
                                                                Color(0xFFBDBDBD),
                                                                RoundedCornerShape(12.dp)
                                                        )
                                        )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(
                                        Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                        // Number and Title Row
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                if (number != null) {
                                                        Text(
                                                                text = "$number.",
                                                                style =
                                                                        MaterialTheme.typography
                                                                                .titleSmall
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                }
                                                Text(
                                                        text = title,
                                                        style = MaterialTheme.typography.titleSmall
                                                )
                                        }
                                        // Details Row
                                        Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth()
                                        ) {
                                                Row(
                                                        verticalAlignment =
                                                                Alignment.CenterVertically,
                                                        modifier = Modifier.weight(1f)
                                                ) {
                                                        Icon(
                                                                //
                                                                // Icons.Default.DateRange,
                                                                painter =
                                                                        painterResource(
                                                                                R.drawable.clock
                                                                        ),
                                                                contentDescription = "Duration",
                                                                tint = SlateBlue500,
                                                                modifier = Modifier.size(8.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                                text = duration,
                                                                color = SlateBlue500,
                                                                style =
                                                                        MaterialTheme.typography
                                                                                .bodySmall
                                                                //
                                                                // fontSize = 14.sp,
                                                                //
                                                                // color = Color(0xFF90A4AE),
                                                                //
                                                                // maxLines = 1
                                                                )
                                                }
                                                Row(
                                                        verticalAlignment =
                                                                Alignment.CenterVertically,
                                                        modifier = Modifier.weight(3f),
                                                        horizontalArrangement = Arrangement.Start
                                                ) {
                                                        Icon(
                                                                painter =
                                                                        painterResource(
                                                                                R.drawable
                                                                                        .localtion_outline
                                                                        ),
                                                                contentDescription = "location",
                                                                tint = SlateBlue500,
                                                                modifier = Modifier.size(8.dp)
                                                        )
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(
                                                                text = sectionName,
                                                                color = SlateBlue500,
                                                                style =
                                                                        MaterialTheme.typography
                                                                                .bodySmall,
                                                        )
                                                }
                                        }
                                }
                        }
                }
        }
}

@Composable
fun StoryListItemSkeleton() {
        // Smooth shimmer animation
        val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
        val shimmerProgress by
                infiniteTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec =
                                infiniteRepeatable(
                                        animation = tween(1200, easing = LinearEasing),
                                        repeatMode = RepeatMode.Restart
                                ),
                        label = "shimmer_progress"
                )

        val shimmerColors = listOf(Color(0xFFE0E0E0), Color(0xFFF0F0F0), Color(0xFFE0E0E0))

        val brush =
                Brush.linearGradient(
                        colors = shimmerColors,
                        start = Offset(shimmerProgress * 300f - 100f, 0f),
                        end = Offset(shimmerProgress * 300f + 100f, 100f)
                )

        Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF5F5F5),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
                Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                ) {
                        // Skeleton thumbnail
                        Box(Modifier.size(48.dp).background(brush, RoundedCornerShape(12.dp)))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                                // Skeleton title
                                Box(
                                        Modifier.fillMaxWidth(0.7f)
                                                .height(16.dp)
                                                .background(brush, RoundedCornerShape(8.dp))
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                        // Skeleton duration
                                        Box(
                                                Modifier.width(60.dp)
                                                        .height(12.dp)
                                                        .background(brush, RoundedCornerShape(6.dp))
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        // Skeleton section name
                                        Box(
                                                Modifier.width(80.dp)
                                                        .height(12.dp)
                                                        .background(brush, RoundedCornerShape(6.dp))
                                        )
                                }
                        }
                }
        }
}

@Preview(showBackground = true)
@Composable
fun PreviewStoryListItemStates() {
        Column(Modifier.padding(16.dp)) {
                StoryListItem(
                        title = "Bức tường ảnh",
                        duration = "2 phút 27 giây",
                        sectionName = "Mở đầu",
                        imageUrl = null,
                        isSelected = false,
                        isActive = false,
                        number = 1
                )
                Spacer(Modifier.height(12.dp))
                StoryListItem(
                        title = "Thiên nhiên",
                        duration = "2 phút 27 giây asdsda",
                        sectionName = "Thiên nhiên và Con người",
                        imageUrl = null,
                        isSelected = true,
                        isActive = false,
                        number = 2
                )
                Spacer(Modifier.height(12.dp))
                StoryListItem(
                        title = "Hệ sinh thái rừng",
                        duration = "2 phút 27 giây",
                        sectionName = "Thiên nhiên và Con người",
                        imageUrl = null,
                        isSelected = false,
                        isActive = true,
                        number = 3
                )
        }
}
