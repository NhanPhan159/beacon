package com.example.dnm_beacon.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.dnm_beacon.sync.SyncState
import com.example.dnm_beacon.sync.SyncViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncScreen(
    syncViewModel: SyncViewModel,
    onSyncComplete: () -> Unit = {}
) {
    val context = LocalContext.current
    val syncState by syncViewModel.syncState.collectAsState()
    val syncProgress by syncViewModel.syncProgress.collectAsState()
    val syncMessage by syncViewModel.syncMessage.collectAsState()

    // Progress animation
    val animatedProgress by animateFloatAsState(
        targetValue = syncProgress,
        animationSpec = tween(1000, easing = LinearEasing),
        label = "progress"
    )

    // Auto-start sync when screen loads
    LaunchedEffect(Unit) {
        if (syncState == SyncState.IDLE) {
            delay(500) // Small delay for better UX
            syncViewModel.synchronize()
        }
    }

    // Handle sync completion
    LaunchedEffect(syncState) {
        if (syncState == SyncState.COMPLETED) {
            delay(1000) // Show completion message for 1 second
            onSyncComplete()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Header
            Text(
                text = "Synchronizing Data",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Please wait while we sync your data with the server",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Progress Circle
            Box(
                modifier = Modifier.size(200.dp)
            ) {
                // Background circle
                Canvas(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(CircleShape)
                ) {
                    drawCircle(
                        color = Color(0xFFE0E0E0), // Light gray background
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Progress circle
                Canvas(
                    modifier = Modifier
                        .size(200.dp)
                        .clip(CircleShape)
                ) {
                    drawArc(
                        color = when (syncState) {
                            SyncState.COMPLETED -> Color(0xFF4CAF50) // Green
                            SyncState.FAILED -> Color(0xFFF44336) // Red
                            else -> Color(0xFF2196F3) // Blue for syncing
                        },
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 3.6f, // Convert percentage to degrees
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Center content
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Icon based on state
                        Icon(
                            imageVector = when (syncState) {
                                SyncState.COMPLETED -> Icons.Default.CheckCircle
                                SyncState.FAILED -> Icons.Default.Warning
                                else -> Icons.Default.Build
                            },
                            contentDescription = null,
                            modifier = Modifier.size(48.dp),
                            tint = when (syncState) {
                                SyncState.COMPLETED -> Color(0xFF4CAF50)
                                SyncState.FAILED -> Color(0xFFF44336)
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Percentage text
                        Text(
                            text = "${animatedProgress.toInt()}%",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Status message
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (syncState) {
                                SyncState.COMPLETED -> Icons.Default.CheckCircle
                                SyncState.FAILED -> Icons.Default.Warning
                                else -> Icons.Default.Info
                            },
                            contentDescription = null,
                            tint = when (syncState) {
                                SyncState.COMPLETED -> Color(0xFF4CAF50)
                                SyncState.FAILED -> Color(0xFFF44336)
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = syncMessage,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Action buttons
            when (syncState) {
                SyncState.FAILED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { syncViewModel.synchronize() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Retry")
                        }

                        Button(
                            onClick = { onSyncComplete() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Continue")
                        }
                    }
                }
                SyncState.COMPLETED -> {
                    Button(
                        onClick = { onSyncComplete() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Continue")
                    }
                }
                else -> {
                    // Show loading indicator during sync
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Close button (top right)
        if (syncState != SyncState.SYNCING) {
            IconButton(
                onClick = { onSyncComplete() },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}