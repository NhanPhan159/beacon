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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import com.example.dnm_beacon.sync.SyncState
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.session.SessionViewModel
import com.example.dnm_beacon.session.ValidationResult

@Composable
fun SecretSyncModal(
    isVisible: Boolean,
    syncViewModel: SyncViewModel,
    sessionViewModel: SessionViewModel,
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

                    Spacer(modifier = Modifier.height(24.dp))

                    // Session Management Section
                    SessionManagementSection(sessionViewModel = sessionViewModel)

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
private fun SessionManagementSection(sessionViewModel: SessionViewModel) {
    var showDeviceSetup by remember { mutableStateOf(false) }
    val deviceConfig by sessionViewModel.deviceConfig.collectAsState()
    val sessionState by sessionViewModel.sessionState.collectAsState()
    val isLoading by sessionViewModel.isLoading.collectAsState()
    val errorMessage by sessionViewModel.errorMessage.collectAsState()
    val successMessage by sessionViewModel.successMessage.collectAsState()
    
    Column {
        // Section Title
        Text(
            text = "📱 Session Logging",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Device Configuration Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    deviceConfig != null -> Color(0xFFE8F5E8)
                    else -> Color(0xFFFFEBEE)
                }
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Device ID: ${deviceConfig?.deviceId ?: "Not Set"}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (deviceConfig != null) "✅ Configured" else "❌ Needs Setup",
                            fontSize = 12.sp,
                            color = if (deviceConfig != null) Color(0xFF4CAF50) else Color(0xFFF44336)
                        )
                    }
                    
                    Button(
                        onClick = { showDeviceSetup = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (deviceConfig != null)
                                MaterialTheme.colorScheme.secondary
                            else
                                MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(if (deviceConfig != null) "Change ID" else "Set Device ID")
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Session Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    sessionState.currentSession != null -> Color(0xFFF0F8FF)
                    else -> Color(0xFFF5F5F5)
                }
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (sessionState.currentSession != null) Icons.Default.Check else Icons.Default.Info,
                        contentDescription = null,
                        tint = if (sessionState.currentSession != null) Color(0xFF4CAF50) else Color(0xFF9E9E9E)
                    )
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    Column {
                        val currentSession = sessionState.currentSession
                        Text(
                            text = if (currentSession != null) 
                                "Active Session: ${currentSession.sessionId.take(8)}..." 
                                else "No Active Session",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Logs: ${sessionState.logs.size} | Visits: ${sessionState.peripheralVisitList.size}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Session Control Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (sessionState.currentSession == null) {
                Button(
                    onClick = { sessionViewModel.startRentalSession() },
                    enabled = !isLoading && deviceConfig != null,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("▶️ Start Rental")
                    }
                }
            } else {
                Button(
                    onClick = { sessionViewModel.endRentalSession() },
                    enabled = !isLoading,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("⏹️ End Rental", color = Color.White)
                    }
                }
            }
        }
        
        // Error/Success Messages
        errorMessage?.let { message ->
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = Color(0xFFF44336)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = message,
                        fontSize = 12.sp,
                        color = Color(0xFFC62828)
                    )
                }
            }
            
            LaunchedEffect(message) {
                kotlinx.coroutines.delay(5000)
                sessionViewModel.clearErrorMessage()
            }
        }
        
        successMessage?.let { message ->
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E8))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF4CAF50)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = message,
                        fontSize = 12.sp,
                        color = Color(0xFF2E7D32)
                    )
                }
            }
            
            LaunchedEffect(message) {
                kotlinx.coroutines.delay(3000)
                sessionViewModel.clearSuccessMessage()
            }
        }
    }
    
    // Device Setup Dialog
    if (showDeviceSetup) {
        DeviceSetupDialog(
            currentDeviceId = deviceConfig?.deviceId,
            onDismiss = { showDeviceSetup = false },
            onDeviceIdSet = { deviceId ->
                sessionViewModel.setDeviceId(deviceId)
                showDeviceSetup = false
            }
        )
    }
}

@Composable
private fun DeviceSetupDialog(
    currentDeviceId: String?,
    onDismiss: () -> Unit,
    onDeviceIdSet: (String) -> Unit
) {
    var inputDeviceId by remember { mutableStateOf(currentDeviceId ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🏛️ Museum Device Setup",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Text(
                    text = "Enter device number (1-40):",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = inputDeviceId,
                    onValueChange = { 
                        inputDeviceId = it
                        errorMessage = null
                    },
                    label = { Text("Device ID") },
                    placeholder = { Text("e.g., 1, 2, 3...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = errorMessage != null,
                    supportingText = {
                        errorMessage?.let { 
                            Text(text = it, color = MaterialTheme.colorScheme.error)
                        }
                    }
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }
                    
                    Button(
                        onClick = {
                            val validation = validateDeviceId(inputDeviceId)
                            if (validation.isValid) {
                                onDeviceIdSet(inputDeviceId)
                            } else {
                                errorMessage = validation.error
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Set Device ID")
                    }
                }
            }
        }
    }
}

private fun validateDeviceId(input: String): ValidationResult {
    if (input.isBlank()) {
        return ValidationResult(false, "Device ID cannot be empty")
    }
    
    val deviceId = input.toIntOrNull()
    if (deviceId == null) {
        return ValidationResult(false, "Device ID must be a number")
    }
    
    if (deviceId < 1 || deviceId > 40) {
        return ValidationResult(false, "Device ID must be between 1 and 40")
    }
    
    return ValidationResult(true, null)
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