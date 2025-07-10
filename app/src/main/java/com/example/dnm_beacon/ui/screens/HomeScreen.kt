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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.example.dnm_beacon.R
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.ui.viewmodel.AppMode
import com.example.dnm_beacon.ui.components.SecretTapHeader
import com.example.dnm_beacon.ui.components.SecretSyncModal
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.session.SessionViewModel
import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.constants.LanguageConstants
import com.example.dnm_beacon.state.LanguageState
import com.example.dnm_beacon.state.rememberLanguageCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.example.dnm_beacon.sync.database.Section
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.animation.core.*
import androidx.compose.animation.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset

// Data class to combine section info with localized data
private data class LocalizedSectionData(
    val id: String,
    val floor: Int,
    val x: Double,
    val y: Double,
    val name: String,
    val description: String,
    val imageUrl: String
)

@Composable
fun HomeScreen(
    navController: NavController,
    mapViewModel: MapViewModel,
    syncViewModel: SyncViewModel,
    onNavigateToMap: () -> Unit,
    onShowSync: () -> Unit = {},
    onShowData: () -> Unit = {}
) {
    val context = LocalContext.current
    var isSecretModalVisible by remember { mutableStateOf(false) }
    var localizedSections by remember { mutableStateOf<List<LocalizedSectionData>>(emptyList()) }
    var sections by remember { mutableStateOf<List<Section>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) } // Start as loading to show skeletons first
    var showContent by remember { mutableStateOf(false) } // Control fade-in animation
    val langCode = rememberLanguageCode()

    // Create SessionViewModel for session logging
    val sessionViewModel = remember { SessionViewModel(context) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(syncViewModel, langCode) {
        scope.launch(Dispatchers.IO) {
            try {
                // Small delay to ensure navigation animation completes
                delay(100)

                val allSections = syncViewModel.getAllSections()

                allSections.forEach { section ->
                    println("HomeScreen: Section ${section.id} - Floor: ${section.floor}, Img: ${section.img}")
                }

                val localizedSectionsList = run {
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
                                description = localization.description ?: "Floor ${section.floor} • (${section.x.toInt()}, ${section.y.toInt()})",
                                imageUrl = section.img
                            )
                        } else {
                            null
                        }
                    }
                }

                // Update UI on main thread
                withContext(Dispatchers.Main) {
                    sections = allSections
                    localizedSections = localizedSectionsList
                    isLoading = false
                    // Trigger fade-in animation after a short delay
                    delay(300)
                    showContent = true
                    println("HomeScreen: Background loaded ${localizedSectionsList.size} localized sections for language $langCode")
                }

            } catch (e: Exception) {
                // Handle error gracefully - fallback to basic section data
                try {
                    println("HomeScreen: Error loading localized sections: ${e.message}")
                    val fallbackSections = syncViewModel.getAllSections().map { section ->
                        LocalizedSectionData(
                            id = section.id,
                            floor = section.floor,
                            x = section.x,
                            y = section.y,
                            name = "Section ${section.id}",
                            description = "Floor ${section.floor} • (${section.x.toInt()}, ${section.y.toInt()})",
                            imageUrl = section.img
                        )
                    }

                    // Update UI on main thread
                    withContext(Dispatchers.Main) {
                        localizedSections = fallbackSections
                        isLoading = false
                        // Trigger fade-in animation after a short delay
                        delay(300)
                        showContent = true
                    }
                } catch (fallbackError: Exception) {
                    println("HomeScreen: Fallback error: ${fallbackError.message}")
                    withContext(Dispatchers.Main) {
                        isLoading = false
                        showContent = true
                    }
                }
            }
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
                    .padding(horizontal = 16.dp )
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
                    fontSize = 20.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource("experience_description"),
                    fontSize = 14.sp,
                    color = Color.Gray
                )
                Spacer(Modifier.height(20.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        Modifier
                            .fillMaxWidth()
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.auto_icon),
                                contentDescription = "Auto mode",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(35.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource("auto_mode"), fontSize = 16.sp, color = Color(0xFF522605), fontWeight = FontWeight.Bold)
                                Text(stringResource("auto_mode_desc"), fontSize = 12.sp, color = Color(0xFF28251F))
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Navigate",
                                tint = Color(0xFF522605),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                mapViewModel.setAppMode(AppMode.DISCOVERY)
                                onNavigateToMap()
                                navController.navigate("map") {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFEAF3FB))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.discover_icon),
                                contentDescription = "Discover mode",
                                tint = Color.Unspecified,
                                modifier = Modifier.size(35.dp)
                            )

                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource("explore_mode"), fontSize = 16.sp, color = Color(0xFF343E47), fontWeight = FontWeight.Bold)
                                Text(stringResource("explore_mode_desc"), fontSize = 12.sp, color = Color(0xFF28251F))
                            }

                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Navigate",
                                tint = Color(0xFF522605),
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }

                // Vietnamese language variant selector
                VietnameseVariantSelector()

                Spacer(Modifier.height(16.dp))
                Text(stringResource("spaces"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(8.dp))

                // Display sections from database
                if (isLoading || !showContent) {
                    // Show skeleton while loading or until content is ready to show
                    AnimatedVisibility(
                        visible = true,
                        exit = fadeOut(animationSpec = tween(300))
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            repeat(2) {
                                SectionCardSkeleton()
                            }
                        }
                    }
                }
                // Show real content when ready
                if (localizedSections.isEmpty()) {
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(animationSpec = tween(600))
                    ) {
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
                    }
                } else {
                    AnimatedVisibility(
                        visible = showContent,
                        enter = fadeIn(animationSpec = tween(800))
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            localizedSections.forEach { localizedSection ->
                                LocalizedSectionCard(localizedSection = localizedSection, mapViewModel = mapViewModel, onNavigateToMap = onNavigateToMap, navController = navController)
                            }
                        }
                    }
                    Spacer(Modifier.height(100.dp)) // For bottom tab navigator
                }
            }
        }
    }

    // Secret sync modal
    SecretSyncModal(
        isVisible = isSecretModalVisible,
        syncViewModel = syncViewModel,
        sessionViewModel = sessionViewModel,
        onDismiss = {
            isSecretModalVisible = false
        },
        onSync = {
            isSecretModalVisible = false
            onShowSync()
        },
        onClearAndSync = {
            isSecretModalVisible = false
            // Clear data first, then show sync screen
            syncViewModel.performFreshSync()
            onShowSync()
        },
        onShowData = {
            isSecretModalVisible = false
            onShowData()
        }
    )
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
        Spacer(Modifier.height(16.dp))
        Text(stringResource("voice_narration"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Spacer(Modifier.height(8.dp))

        // Vietnamese variant buttons - scrollable
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 16.dp)
        ) {
            items(vietnameseVariants) { variant ->
                val isSelected = (currentVoiceAccent?.languageCode == variant.code) ||
                        (currentVoiceAccent == null && variant.code == "vi-north")

                Button(
                    onClick = {
                        LanguageState.setVoiceAccentByCode(variant.code)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) Color(0xFFE47E19) else Color(0xFFF5EBDD),
                        contentColor = if (isSelected) Color.White else Color(0xFFE47E19)
                    ),
                    modifier = Modifier
                        .wrapContentWidth()
                        .height(32.dp),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp)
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
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun LocalizedSectionCard(
    localizedSection: LocalizedSectionData,
    mapViewModel: MapViewModel,
    onNavigateToMap: () -> Unit,
    navController: NavController
) {
    Card(
        Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clickable {
                // Log section selection for session logging
                mapViewModel.logSectionSelection(localizedSection.id)
                
                // Navigate to map screen and focus on section coordinates
                onNavigateToMap()
                navController.navigate("map") {
                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
                
                // Focus on section coordinates after navigation
                // Use a small delay to ensure navigation completes first
                kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
                    kotlinx.coroutines.delay(300) // Wait for navigation animation
                    
                    // Switch to the correct floor first
                    mapViewModel.switchToFloorByNumber(localizedSection.floor)
                    
                    // Then move to the section coordinates
                    mapViewModel.moveToBeacon(
                        localizedSection.x,
                        localizedSection.y,
                        19.0, // Zoom level for section focus
                        true // Animate the movement
                    )
                }
            },
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(Modifier.fillMaxSize()) {
            if (localizedSection.imageUrl.isNotEmpty()) {
                AsyncImage(
                    model = localizedSection.imageUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Dark overlay for better text readability
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                )
            } else {
                // Fallback background with gradient based on floor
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
            }
            // Background with gradient based on floor
//            Box(
//                Modifier
//                    .fillMaxSize()
//                    .background(
//                        when (localizedSection.floor) {
//                            1 -> Color(0xFF4CAF50)
//                            2 -> Color(0xFF2196F3)
//                            3 -> Color(0xFF9C27B0)
//                            else -> Color(0xFF607D8B)
//                        }
//                    )
//            )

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
                Icons.AutoMirrored.Filled.ArrowForward,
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

@Composable
private fun SectionCardSkeleton() {
    // Smooth shimmer animation
    val infiniteTransition = rememberInfiniteTransition(label = "section_shimmer")
    val shimmerProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "section_shimmer_progress"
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

    Card(
        Modifier
            .fillMaxWidth()
            .height(120.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5))
    ) {
        Box(Modifier.fillMaxSize()) {
            // Skeleton background
            Box(
                Modifier
                    .fillMaxSize()
                    .background(brush)
            )

            // Content overlay skeleton
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                // Skeleton title
                Box(
                    Modifier
                        .width(120.dp)
                        .height(16.dp)
                        .background(brush, RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.height(4.dp))
                // Skeleton description
                Box(
                    Modifier
                        .width(80.dp)
                        .height(12.dp)
                        .background(brush, RoundedCornerShape(6.dp))
                )
            }

            // Skeleton floor indicator
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .background(brush, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Box(
                    Modifier
                        .width(20.dp)
                        .height(12.dp)
                        .background(brush, RoundedCornerShape(4.dp))
                )
            }

            // Skeleton arrow icon
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(20.dp)
                    .background(brush, RoundedCornerShape(10.dp))
            )
        }
    }
}
