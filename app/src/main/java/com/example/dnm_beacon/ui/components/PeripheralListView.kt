package com.example.dnm_beacon.ui.components

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.sync.database.Peripheral
import com.example.dnm_beacon.models.TourRoute
import com.example.dnm_beacon.sync.SyncViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PeripheralListView(
    route: TourRoute,
    syncViewModel: SyncViewModel,
    onBack: () -> Unit
) {
    var peripherals by remember { mutableStateOf<List<Peripheral>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(route) {
        scope.launch(Dispatchers.IO) {
            try {
                delay(100)
                
                withContext(Dispatchers.Main) {
                    isLoading = true
                }
                
                val allPeripherals = syncViewModel.getAllPeripherals()
                val peripheralMap = allPeripherals.associateBy { it.id }
                val routePeripherals = route.destinations.mapNotNull { destination -> 
                    peripheralMap[destination.peripheral_id] 
                }
                
                withContext(Dispatchers.Main) {
                    peripherals = routePeripherals
                    isLoading = false
                    Log.d("PeripheralListView", "Background: Loaded ${routePeripherals.size} peripherals for route")
                }
            } catch (e: Exception) {
                Log.e("PeripheralListView", "Background error loading peripherals: ${e.message}")
                withContext(Dispatchers.Main) {
                    isLoading = false
                }
            }
        }
    }

    Surface(
        color = Color.White,
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxSize()
    ) {
        Column(
            Modifier.padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    route.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color(0xFF6B4C3B),
                    modifier = Modifier.align(Alignment.Center)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Back",
                    tint = Color(0xFF6B4C3B),
                    modifier = Modifier
                        .size(24.dp)
                        .align(Alignment.CenterStart)
                        .clickable(onClick = onBack)
                )
            }

            Spacer(Modifier.height(32.dp))

            if (isLoading) {
                Box(
                    Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFFFA726))
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(peripherals.withIndex().toList()) { (index, peripheral) ->
                        PeripheralCard(
                            peripheral = peripheral,
                            index = index + 1
                        )
                    }
                }
            }
        }
    }
}