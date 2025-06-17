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
import com.google.gson.Gson
import com.google.gson.JsonObject

@Composable
fun HomeScreen(
    navController: NavController,
    mapViewModel: MapViewModel,
    syncViewModel: SyncViewModel,
    onNavigateToMap: () -> Unit
) {
    var isSecretModalVisible by remember { mutableStateOf(false) }
    
    // Get sections from database
    var sections by remember { mutableStateOf<List<Section>>(emptyList()) }
    
    LaunchedEffect(Unit) {
        sections = syncViewModel.getAllSections()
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
                "Chào mừng bạn đến với Bảo tàng Đà Nẵng",
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Hãy chọn chế độ phù hợp với phong cách trải nghiệm của bạn – hệ thống sẽ đồng hành cùng bạn trên mọi bước đường.",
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
                        Text("Auto Mode", fontWeight = FontWeight.Bold)
                        Text("Âm thanh theo từng bước chân.", fontSize = 13.sp, color = Color.Gray)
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
                        Text("Explore Mode", fontWeight = FontWeight.Bold)
                        Text("Khám phá theo cách của bạn.", fontSize = 13.sp, color = Color.Gray)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("Giọng thuyết minh", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                val tabs = listOf("Quảng Nam", "Miền Bắc", "Miền Trung")
                var selectedTab by remember { mutableStateOf(1) }
                tabs.forEachIndexed { i, tab ->
                    Button(
                        onClick = { selectedTab = i },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selectedTab == i) Color(0xFFFFA726) else Color(0xFFF5F5F5),
                            contentColor = if (selectedTab == i) Color.White else Color.Black
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                    ) {
                        Text(tab)
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("Không gian", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            
            // Display sections from database
            if (sections.isEmpty()) {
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
                                "📄 Chưa có dữ liệu",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Gray
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Vui lòng đồng bộ dữ liệu trước",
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
                    items(sections) { section ->
                        SectionCard(section = section)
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
private fun SectionCard(section: Section) {
    val gson = remember { Gson() }
    
    // Parse localized data to get title
    val localizedData = try {
        gson.fromJson(section.localizedData, JsonObject::class.java)
    } catch (e: Exception) {
        null
    }
    
    val title = localizedData?.get("vi")?.asJsonObject?.get("name")?.asString 
        ?: localizedData?.get("en")?.asJsonObject?.get("name")?.asString 
        ?: "Section ${section.id}"
    
    val description = localizedData?.get("vi")?.asJsonObject?.get("description")?.asString 
        ?: localizedData?.get("en")?.asJsonObject?.get("description")?.asString 
        ?: "Floor ${section.floor} • (${section.x.toInt()}, ${section.y.toInt()})"
    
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
                        when (section.floor) {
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
                    text = title.uppercase(),
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontSize = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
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
                    text = "F${section.floor}",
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