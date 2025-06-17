package com.example.dnm_beacon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.ui.viewmodel.MapMode
import com.example.dnm_beacon.ui.viewmodel.AppMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(mapViewModel: MapViewModel) {
    var showSheet by remember { mutableStateOf(true) }
    val currentFloor by mapViewModel.currentFloor
    val currentAppMode by mapViewModel.appMode
    
    LaunchedEffect(Unit) {
        mapViewModel.setMapMode(MapMode.NORMAL)
    }

    Box(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, start = 16.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFFEE9E1),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("★", color = Color.Red, fontSize = 20.sp)
                }
            }
            Spacer(Modifier.weight(1f))
            // Auto mode/Explore mode toggle
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.height(40.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { 
                            if (currentAppMode == AppMode.EXPLORE) {
                                mapViewModel.setAppMode(AppMode.AUTO)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (currentAppMode == AppMode.AUTO) Color(0xFFFFA726) else Color.Transparent,
                            contentColor = if (currentAppMode == AppMode.AUTO) Color.White else Color(0xFFFFA726)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Text(
                            if (currentAppMode == AppMode.AUTO) "Tự động" else "Khám phá",
                            color = if (currentAppMode == AppMode.AUTO) Color.White else Color(0xFFFFA726)
                        )
                    }
                    IconButton(
                        onClick = { 
                            if (currentAppMode == AppMode.AUTO) {
                                mapViewModel.setAppMode(AppMode.EXPLORE)
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.Search, 
                            contentDescription = "Switch to Explore Mode",
                            tint = if (currentAppMode == AppMode.EXPLORE) Color(0xFFFFA726) else Color.Gray
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(Icons.Default.Menu, contentDescription = "Menu", tint = Color(0xFFFFA726), modifier = Modifier.padding(6.dp))
            }
        }

        // Floating action buttons
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp, top = 100.dp),
            horizontalAlignment = Alignment.End
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                Button(
                    onClick = { mapViewModel.switchToNextFloor() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color(0xFFFFA726)
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        currentFloor.displayName.first().toString(), // F for Floor, G for Ground, etc.
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("▶", color = Color(0xFFFFA726), fontSize = 20.sp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("⚙", color = Color(0xFFFFA726), fontSize = 20.sp)
                }
            }
        }

        // Floor indicator
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 80.dp)
        ) {
            Text(
                currentFloor.displayName,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                color = Color(0xFFFFA726)
            )
        }

        // Bottom sheet for story list
        if (showSheet) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = Color.White,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(320.dp)
            ) {
                Column(Modifier.padding(top = 16.dp, start = 16.dp, end = 16.dp)) {
                    Box(Modifier.align(Alignment.CenterHorizontally)) {
                        Box(
                            Modifier
                                .width(40.dp)
                                .height(4.dp)
                                .background(Color(0xFFE0E0E0), RoundedCornerShape(2.dp))
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Danh sách câu chuyện", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 16.sp)
                    Spacer(Modifier.height(12.dp))
                    // Placeholder story list
                    StoryListItem(title = "Bức tường ảnh", duration = "2 phút 27 giây", subtitle = "Mở đầu")
                    StoryListItem(title = "Thiên nhiên", duration = "2 phút 27 giây", subtitle = "Thiên nhiên và Con người")
                }
            }
        }
    }
}

@Composable
fun StoryListItem(title: String, duration: String, subtitle: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF5F5F5),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .background(Color(0xFFBDBDBD), RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(duration, fontSize = 12.sp, color = Color.Gray)
                    Spacer(Modifier.width(8.dp))
                    Text(subtitle, fontSize = 12.sp, color = Color(0xFFFFA726))
                }
            }
        }
    }
} 