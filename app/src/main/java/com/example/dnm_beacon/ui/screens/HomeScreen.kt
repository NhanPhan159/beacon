package com.example.dnm_beacon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.ui.viewmodel.AppMode

@Composable
fun HomeScreen(
    navController: NavController,
    mapViewModel: MapViewModel,
    onNavigateToMap: () -> Unit
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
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
            Row(
                Modifier
                    .horizontalScroll(rememberScrollState())
                    .fillMaxWidth()
            ) {
                Card(
                    Modifier
                        .width(260.dp)
                        .height(140.dp)
                        .padding(end = 12.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(Modifier.fillMaxSize()) {
                        // Replace with real image
                        Box(
                            Modifier
                                .fillMaxSize()
                                .background(Color(0xFFBDBDBD))
                        )
                        Column(
                            Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        ) {
                            Text(
                                "KHÔNG GIAN KHÁNH TIẾT",
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                "Khởi đầu trang trọng - Dấu ấn một hành trình văn hóa",
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        }
                        Icon(
                            Icons.Default.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        )
                    }
                }
                // Add more cards as needed
            }
            Spacer(Modifier.height(120.dp)) // For floating nav
        }
    }
} 