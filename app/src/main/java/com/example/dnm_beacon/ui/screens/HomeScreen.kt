package com.example.dnm_beacon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.ui.viewmodel.AppMode
import com.example.dnm_beacon.ui.components.SecretTapHeader
import com.example.dnm_beacon.ui.components.SecretSyncModal
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.sync.database.Section

import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.constants.LanguageConstants
import com.example.dnm_beacon.state.LanguageState
import com.example.dnm_beacon.state.rememberLanguageCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Data class to combine section info with localized data
private data class LocalizedSectionData(
    val id: String,
    val floor: Int,
    val x: Double,
    val y: Double,
    val name: String,
    val description: String
)

@Composable
fun HomeScreen(
    navController: NavController,
    mapViewModel: MapViewModel,
    syncViewModel: SyncViewModel,
    onNavigateToMap: () -> Unit
) {
    var isSecretModalVisible by remember { mutableStateOf(false) }
    var localizedSections by remember { mutableStateOf<List<LocalizedSectionData>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val langCode = rememberLanguageCode()
    
    LaunchedEffect(syncViewModel, langCode) {
        isLoading = true
        try {
            val localizedSectionsList = withContext(Dispatchers.IO) {
                val allSections = syncViewModel.getAllSections()
                val sectionMap = allSections.associateBy { it.id }
                val allLocalizations = syncViewModel.getAllLocalizedSections(langCode)
                
                allLocalizations.mapNotNull { localization ->
                    val section = sectionMap[localization.sectionId]
                    if (section != null) {
                        LocalizedSectionData(
                            id = section.id,
                            floor = section.floor,
                            x = section.x,
                            y = section.y,
                            name = localization.name.ifEmpty { "Section ${section.id}" },
                            description = localization.description ?: "Floor ${section.floor} • (${section.x.toInt()}, ${section.y.toInt()})"
                        )
                    } else {
                        null
                    }
                }
            }
            localizedSections = localizedSectionsList
            println("HomeScreen: Loaded ${localizedSectionsList.size} localized sections for language $langCode")
        } catch (e: Exception) {
            // Handle error gracefully - fallback to basic section data
            println("HomeScreen: Error loading localized sections: ${e.message}")
            val fallbackSections = withContext(Dispatchers.IO) {
                syncViewModel.getAllSections().map { section ->
                    LocalizedSectionData(
                        id = section.id,
                        floor = section.floor,
                        x = section.x,
                        y = section.y,
                        name = "Section ${section.id}",
                        description = "Floor ${section.floor} • (${section.x.toInt()}, ${section.y.toInt()})"
                    )
                }
            }
            localizedSections = fallbackSections
        } finally {
            isLoading = false
        }
    }
    
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            Modifier.fillMaxSize()
        ) {
            // Sticky header
            SecretTapHeader(
                onSecretActivated = {
                    isSecretModalVisible = true
                },
                modifier = Modifier
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
            
            // Scrollable content
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(8.dp))
            
            Text(
                stringResource("welcome_message"),
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource("experience_description"),
                fontSize = 15.sp,
                color = Color.Gray
            )
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth()) {
                Card(
                    Modifier
                        .weight(1f)
                        .padding(end = 4.dp)
                        .clickable {
                            mapViewModel.setAppMode(AppMode.AUTO)
                            onNavigateToMap()
                            navController.navigate("map") {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFEE9E1))
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFFFFA726))
                        Text(stringResource("auto_mode"), fontWeight = FontWeight.Bold)
                        Text(stringResource("auto_mode_desc"), fontSize = 13.sp, color = Color.Gray)
                    }
                }
                Card(
                    Modifier
                        .weight(1f)
                        .padding(start = 4.dp)
                        .clickable {
                            mapViewModel.setAppMode(AppMode.EXPLORE)
                            onNavigateToMap()
                            navController.navigate("map") {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF3FB))
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Icon(Icons.Default.Place, contentDescription = null, tint = Color(0xFF42A5F5))
                        Text(stringResource("explore_mode"), fontWeight = FontWeight.Bold)
                        Text(stringResource("explore_mode_desc"), fontSize = 13.sp, color = Color.Gray)
                    }
                }
            }

            // Vietnamese language variant selector
            VietnameseVariantSelector()
            
            Spacer(Modifier.height(24.dp))
            Text(stringResource("spaces"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            
            // Display sections from database
            if (isLoading) {
                Card(
                    Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                ) {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFFFFA726))
                    }
                }
            } else if (localizedSections.isEmpty()) {
                Card(
                    Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
                ) {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                stringResource("no_data"),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Gray
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stringResource("please_sync"),
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(end = 16.dp)
                ) {
                    items(
                        items = localizedSections,
                        key = { it.id } // Proper key for performance
                    ) { localizedSection ->
                        LocalizedSectionCard(localizedSection = localizedSection)
                    }
                }
            }
                Spacer(Modifier.height(120.dp)) // For floating nav
            }
        }
        
        // Secret sync modal
        SecretSyncModal(
            isVisible = isSecretModalVisible,
            syncViewModel = syncViewModel,
            onDismiss = {
                isSecretModalVisible = false
            }
        )
    }
}

@Composable
private fun VietnameseVariantSelector() {
    val currentLanguage = LanguageState.selectedLanguage
    val currentVoiceAccent = LanguageState.selectedVoiceAccent
    val vietnameseVariants = LanguageConstants.getVietnameseVariants()
    
    // Only show Vietnamese accent selector if Vietnamese is selected
    if (currentLanguage.code != "vi") {
        return
    }
    
    // Ensure Northern accent is set when Vietnamese is selected but no accent is set
    LaunchedEffect(currentLanguage.code) {
        if (currentLanguage.code == "vi" && currentVoiceAccent == null) {
            LanguageState.setVoiceAccentByCode("vi-north")
        }
    }
    
    Column {
        Spacer(Modifier.height(24.dp))
        Text(stringResource("voice_narration"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))

        // Show current selected accent info
        val accentToShow = currentVoiceAccent ?: LanguageConstants.getVoiceAccent("vi-north")
        if (accentToShow != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E5F5)),
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎤 ${accentToShow.displayName} - ${accentToShow.description}",
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = Color(0xFF7B1FA2)
                    )
                }
            }
        }
        
        // Vietnamese variant buttons
        Row(Modifier.fillMaxWidth()) {
            vietnameseVariants.forEachIndexed { index, variant ->
                val isSelected = (currentVoiceAccent?.languageCode == variant.code) || 
                               (currentVoiceAccent == null && variant.code == "vi-north")
                
                Button(
                    onClick = { 
                        LanguageState.setVoiceAccentByCode(variant.code)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) Color(0xFFFFA726) else Color(0xFFF5F5F5),
                        contentColor = if (isSelected) Color.White else Color.Black
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = when (variant.code) {
                            "vi-south" -> "Quảng Nam"
                            "vi-north" -> "Miền Bắc"
                            "vi-central" -> "Miền Trung"
                            "vi-human" -> "Chuẩn"
                            else -> variant.name
                        },
                        fontSize = 12.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalizedSectionCard(localizedSection: LocalizedSectionData) {
    Card(
        Modifier
            .width(260.dp)
            .height(140.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(Modifier.fillMaxSize()) {
            // Background with gradient based on floor
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        when (localizedSection.floor) {
                            1 -> Color(0xFF4CAF50)
                            2 -> Color(0xFF2196F3)
                            3 -> Color(0xFF9C27B0)
                            else -> Color(0xFF607D8B)
                        }
                    )
            )
            
            // Content overlay
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = localizedSection.name.uppercase(),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = localizedSection.description,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            // Floor indicator
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .background(
                        Color.White.copy(alpha = 0.2f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "F${localizedSection.floor}",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            
            // Arrow icon
            Icon(
                Icons.Default.ArrowForward,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(20.dp)
            )
        }
    }
} 