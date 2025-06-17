package com.example.dnm_beacon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
fun GuideScreen(mapViewModel: MapViewModel) {
    // Show map and set to guidance mode
    LaunchedEffect(Unit) {
        mapViewModel.setMapVisibility(true)
        mapViewModel.setMapMode(MapMode.GUIDANCE)
    }
    
    Box(Modifier.fillMaxSize()) {
        // Guidance overlay UI
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp)
        ) {
            // Guidance info card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        "Tour Guide Mode",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color(0xFFFFA726)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Following the museum tour path. Next stop: Không gian Khánh Tiết",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            }
        }
        
        // Bottom guidance controls
        Surface(
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            color = Color.White,
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(200.dp)
        ) {
            Column(
                Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "Current Tour Progress",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Spacer(Modifier.height(12.dp))
                
                // Progress indicator
                LinearProgressIndicator(
                    progress = 0.3f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = Color(0xFFFFA726)
                )
                
                Spacer(Modifier.height(12.dp))
                Text("3 of 10 stops completed", fontSize = 14.sp, color = Color.Gray)
                
                Spacer(Modifier.height(16.dp))
                
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Button(
                        onClick = { /* Previous stop */ },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF5F5F5)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Previous", color = Color.Black)
                    }
                    Spacer(Modifier.width(16.dp))
                    Button(
                        onClick = { /* Next stop */ },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA726)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Next Stop", color = Color.White)
                    }
                }
            }
        }
    }
} 