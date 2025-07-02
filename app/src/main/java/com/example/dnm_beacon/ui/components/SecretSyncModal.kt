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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Lock
import com.example.dnm_beacon.sync.SyncState
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.session.SessionViewModel
import com.example.dnm_beacon.session.ValidationResult

// Hardcoded password for developer access
private const val DEVELOPER_PASSWORD = "0108"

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
    // Password state - reset when modal is closed/opened
    var isAuthenticated by remember { mutableStateOf(false) }
    
    // Reset authentication when modal visibility changes
    LaunchedEffect(isVisible) {
        if (!isVisible) {
            isAuthenticated = false
        }
    }
    
    if (isVisible) {
        Dialog(
            onDismissRequest = {
                isAuthenticated = false // Reset on dismiss
                onDismiss()
            },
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
                if (!isAuthenticated) {
                    // Show password input screen
                    PasswordInputScreen(
                        onPasswordCorrect = { isAuthenticated = true },
                        onDismiss = {
                            isAuthenticated = false
                            onDismiss()
                        }
                    )
                } else {
                    // Show developer features
                    DeveloperFeaturesContent(
                        syncViewModel = syncViewModel,
                        sessionViewModel = sessionViewModel,
                        onSync = onSync,
                        onClearAndSync = onClearAndSync,
                        onShowData = onShowData,
                        onDismiss = {
                            isAuthenticated = false
                            onDismiss()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PasswordInputScreen(
    onPasswordCorrect: () -> Unit,
    onDismiss: () -> Unit
) {
    var password by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Lock icon
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Text(
            text = "🔐 Developer Access",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            text = "Enter developer password to continue",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(20.dp))
        
        OutlinedTextField(
            value = password,
            onValueChange = { 
                password = it
                showError = false
            },
            label = { Text("Password") },
            placeholder = { Text("Enter password") },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            isError = showError,
            supportingText = {
                if (showError) {
                    Text(
                        text = "Incorrect password",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(20.dp))
        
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
                    if (password == DEVELOPER_PASSWORD) {
                        onPasswordCorrect()
                    } else {
                        showError = true
                        password = "" // Clear incorrect password
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = password.isNotEmpty()
            ) {
                Text("Enter")
            }
        }
    }
}

@Composable
private fun DeveloperFeaturesContent(
    syncViewModel: SyncViewModel,
    sessionViewModel: SessionViewModel,
    onSync: () -> Unit,
    onClearAndSync: () -> Unit,
    onShowData: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("🔄 Sync", "📱 Session")
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        // Title
        Text(
            text = "🔧 Developer Mode",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Tab Row
        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.fillMaxWidth()
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { 
                        Text(
                            text = title,
                            fontSize = 14.sp
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Tab Content
        when (selectedTab) {
            0 -> SyncTabContent(syncViewModel, onSync, onClearAndSync, onShowData)
            1 -> SessionTabContent(sessionViewModel)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Close button
        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Close", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

@Composable
private fun SyncTabContent(
    syncViewModel: SyncViewModel,
    onSync: () -> Unit,
    onClearAndSync: () -> Unit,
    onShowData: () -> Unit
) {
    val syncState by syncViewModel.syncState.collectAsState()

    Column {
        // Compact Status Indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = when (syncState) {
                            SyncState.COMPLETED -> Color(0xFF4CAF50)
                            SyncState.FAILED -> Color(0xFFF44336)
                            SyncState.SYNCING -> Color(0xFF9C27B0)
                            SyncState.IDLE -> Color(0xFF9E9E9E)
                        },
                        shape = RoundedCornerShape(4.dp)
                    )
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            Text(
                text = when (syncState) {
                    SyncState.IDLE -> "Ready to sync"
                    SyncState.SYNCING -> "Synchronizing..."
                    SyncState.COMPLETED -> "Sync completed"
                    SyncState.FAILED -> "Sync failed"
                },
                fontSize = 12.sp,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Compact Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onSync,
                enabled = syncState == SyncState.IDLE,
                modifier = Modifier.weight(1f).height(36.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                if (syncState == SyncState.SYNCING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = onClearAndSync,
                enabled = syncState == SyncState.IDLE,
                modifier = Modifier.weight(1f).height(36.dp)
            ) {
                Text("Fresh", fontSize = 12.sp)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = onShowData,
            modifier = Modifier.fillMaxWidth().height(36.dp)
        ) {
            Text("📊 Show Data", fontSize = 12.sp)
        }
    }
}

@Composable
private fun SessionTabContent(sessionViewModel: SessionViewModel) {
    var showDeviceSetup by remember { mutableStateOf(false) }
    val deviceConfig by sessionViewModel.deviceConfig.collectAsState()
    val sessionState by sessionViewModel.sessionState.collectAsState()
    val isLoading by sessionViewModel.isLoading.collectAsState()
    val errorMessage by sessionViewModel.errorMessage.collectAsState()
    val successMessage by sessionViewModel.successMessage.collectAsState()
    
    Column {
        // Compact Device Status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Device: ${deviceConfig?.deviceId ?: "Not Set"}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (deviceConfig != null) "✅ Ready" else "❌ Setup needed",
                    fontSize = 10.sp,
                    color = if (deviceConfig != null) Color(0xFF4CAF50) else Color(0xFFF44336)
                )
            }
            
            IconButton(
                onClick = { showDeviceSetup = true },
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Setup",
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Compact Session Status
        val currentSession = sessionState.currentSession
        Text(
            text = if (currentSession != null) 
                "Session: ${currentSession.sessionId.take(8)}..." 
                else "No active session",
            fontSize = 12.sp
        )
        Text(
            text = "${sessionState.logs.size} logs, ${sessionState.peripheralVisitList.size} visits",
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Compact Session Controls
        if (sessionState.currentSession == null) {
            Button(
                onClick = { sessionViewModel.startRentalSession() },
                enabled = !isLoading && deviceConfig != null,
                modifier = Modifier.fillMaxWidth().height(36.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("▶️ Start Session", fontSize = 12.sp)
                }
            }
        } else {
            Button(
                onClick = { sessionViewModel.endRentalSession() },
                enabled = !isLoading,
                modifier = Modifier.fillMaxWidth().height(36.dp),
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
                    Text("⏹️ End Session", fontSize = 12.sp, color = Color.White)
                }
            }
        }

        // Compact Messages
        errorMessage?.let { message ->
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFEBEE), RoundedCornerShape(8.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = Color(0xFFF44336),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = message,
                    fontSize = 10.sp,
                    color = Color(0xFFC62828)
                )
            }
            
            LaunchedEffect(message) {
                kotlinx.coroutines.delay(4000)
                sessionViewModel.clearErrorMessage()
            }
        }
        
        successMessage?.let { message ->
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE8F5E8), RoundedCornerShape(8.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = message,
                    fontSize = 10.sp,
                    color = Color(0xFF2E7D32)
                )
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
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "🏛️ Device Setup",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Text(
                    text = "Device number (1-40):",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = inputDeviceId,
                    onValueChange = { 
                        inputDeviceId = it
                        errorMessage = null
                    },
                    label = { Text("Device ID", fontSize = 12.sp) },
                    placeholder = { Text("e.g., 1, 2, 3...", fontSize = 12.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = errorMessage != null,
                    supportingText = {
                        errorMessage?.let { 
                            Text(text = it, color = MaterialTheme.colorScheme.error, fontSize = 10.sp)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(36.dp)
                    ) {
                        Text("Cancel", fontSize = 12.sp)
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
                        modifier = Modifier.weight(1f).height(36.dp)
                    ) {
                        Text("Set", fontSize = 12.sp)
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