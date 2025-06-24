package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.dnm_beacon.sync.SyncState
import com.example.dnm_beacon.sync.SyncViewModel

@Composable
fun SecretSyncModal(
    isVisible: Boolean,
    syncViewModel: SyncViewModel,
    onDismiss: () -> Unit,
    onSync: () -> Unit,
    onClearAndSync: () -> Unit = {},
    onShowData: () -> Unit = {}
) {
    if (isVisible) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Title
                    Text(
                        text = "🔧 Developer Mode",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Sync status
                    val syncState by syncViewModel.syncState.collectAsState()

                    SyncStatusCard(syncState = syncState)

                    Spacer(modifier = Modifier.height(20.dp))

                    // Sync button
                    Button(
                        onClick = onSync,
                        enabled = syncState == SyncState.IDLE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        when (syncState) {
                            SyncState.SYNCING -> {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Syncing...", color = Color.White)
                            }
                            else -> {
                                Text("🔄 Sync Data", color = Color.White, fontSize = 16.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Fresh sync button
                    OutlinedButton(
                        onClick = onClearAndSync,
                        enabled = syncState == SyncState.IDLE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("🗑️ Clear & Fresh Sync", fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Show data button
                    OutlinedButton(
                        onClick = onShowData,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text("📊 Show Database Data", fontSize = 16.sp)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Close button
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Close", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncStatusCard(syncState: SyncState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = when (syncState) {
                SyncState.COMPLETED -> Color(0xFFE8F5E8)
                SyncState.FAILED -> Color(0xFFFFEBEE)
                SyncState.SYNCING -> Color(0xFFF3E5F5)
                SyncState.IDLE -> Color(0xFFF5F5F5)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status indicator
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(
                        color = when (syncState) {
                            SyncState.COMPLETED -> Color(0xFF4CAF50)
                            SyncState.FAILED -> Color(0xFFF44336)
                            SyncState.SYNCING -> Color(0xFF9C27B0)
                            SyncState.IDLE -> Color(0xFF9E9E9E)
                        },
                        shape = RoundedCornerShape(6.dp)
                    )
            )

            Spacer(modifier = Modifier.width(12.dp))

            // Status text
            Column {
                Text(
                    text = when (syncState) {
                        SyncState.IDLE -> "Ready to sync"
                        SyncState.SYNCING -> "Synchronizing..."
                        SyncState.COMPLETED -> "Sync completed successfully"
                        SyncState.FAILED -> "Sync failed"
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = when (syncState) {
                        SyncState.COMPLETED -> Color(0xFF2E7D32)
                        SyncState.FAILED -> Color(0xFFC62828)
                        SyncState.SYNCING -> Color(0xFF6A1B9A)
                        SyncState.IDLE -> Color(0xFF424242)
                    }
                )

                if (syncState == SyncState.SYNCING) {
                    Text(
                        text = "Please wait...",
                        fontSize = 12.sp,
                        color = Color(0xFF6A1B9A).copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}