package com.example.dnm_beacon.ui.components.bottomsheet

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun StoryListItem(
    title: String,
    duration: String,
    sectionName: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF5F5F5),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(Color(0xFFBDBDBD), RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = duration,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = sectionName,
                        fontSize = 12.sp,
                        color = Color(0xFFFFA726)
                    )
                }
            }
        }
    }
}

@Composable
fun StoryListItemSkeleton() {
    // Smooth shimmer animation
    val infiniteTransition = rememberInfiniteTransition(label = "shimmer")
    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_progress"
    )
    
    val shimmerColors = listOf(
        Color(0xFFE0E0E0),
        Color(0xFFF0F0F0),
        Color(0xFFE0E0E0)
    )
    
    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(shimmerProgress * 300f - 100f, 0f),
        end = Offset(shimmerProgress * 300f + 100f, 100f)
    )
    
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF5F5F5),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Skeleton thumbnail
            Box(
                Modifier
                    .size(48.dp)
                    .background(brush, RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                // Skeleton title
                Box(
                    Modifier
                        .fillMaxWidth(0.7f)
                        .height(16.dp)
                        .background(brush, RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Skeleton duration
                    Box(
                        Modifier
                            .width(60.dp)
                            .height(12.dp)
                            .background(brush, RoundedCornerShape(6.dp))
                    )
                    Spacer(Modifier.width(8.dp))
                    // Skeleton section name
                    Box(
                        Modifier
                            .width(80.dp)
                            .height(12.dp)
                            .background(brush, RoundedCornerShape(6.dp))
                    )
                }
            }
        }
    }
} 