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

@Composable
fun PlaylistItemView(
    item: PlaylistItem,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF5F5F5),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Thumbnail
                Box(
                    Modifier
                        .size(48.dp)
                        .background(Color(0xFFBDBDBD), RoundedCornerShape(12.dp))
                )
                
                Spacer(Modifier.width(12.dp))
                
                // Content
                Column(Modifier.weight(1f)) {
                    Text(
                        text = item.status,
                        fontSize = 12.sp,
                        color = Color(0xFFFFA726),
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = item.duration,
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
                
                // Play button indicator
                if (item.isPlaying) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF4CAF50),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "P",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            
            // Progress bar
            if (item.progress > 0) {
                Spacer(Modifier.height(8.dp))
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Color(0xFFE0E0E0), RoundedCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(item.progress)
                            .background(Color(0xFFFFA726), RoundedCornerShape(2.dp))
                    )
                }
            }
            
            // Controls row
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Previous button
                IconButton(
                    onClick = onPrevious,
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("⏮", fontSize = 16.sp)
                }
                
                // Play/Pause button
                IconButton(
                    onClick = onPlayPause,
                    modifier = Modifier.size(32.dp)
                ) {
                    Text(if (item.isPlaying) "⏸" else "▶", fontSize = 16.sp)
                }
                
                // Next button
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.size(32.dp)
                ) {
                    Text("⏭", fontSize = 16.sp)
                }
            }
        }
    }
} 