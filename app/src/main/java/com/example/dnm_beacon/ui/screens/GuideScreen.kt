package com.example.dnm_beacon.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.localization.stringResource
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.ui.viewmodel.MapMode
import com.example.dnm_beacon.ui.viewmodel.GuideState
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.sync.database.Route
import com.example.dnm_beacon.sync.database.Peripheral
import com.example.dnm_beacon.models.TourRoute
import com.example.dnm_beacon.ui.theme.delaGothicOneFamily
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.dnm_beacon.state.rememberLanguageState
import com.example.dnm_beacon.R

@Composable
fun GuideScreen(
    mapViewModel: MapViewModel,
    syncViewModel: SyncViewModel,
    onShowSync: () -> Unit = {}
) {
    val guideState by mapViewModel.guideState
    val currentRoute by mapViewModel.currentRoute
    val tourProgress by mapViewModel.tourProgress

    // Show map and set to guidance mode
    LaunchedEffect(Unit) {
        mapViewModel.setMapVisibility(true)
        mapViewModel.setMapMode(MapMode.GUIDANCE)
    }

    Box(Modifier.fillMaxSize()) {
        when (guideState) {
            GuideState.ROUTE_SELECTION -> {
                RouteSelectionView(
                    syncViewModel = syncViewModel,
                    onRouteSelected = { route ->
                        mapViewModel.selectRoute(route)
                    },
                    onShowSync = onShowSync
                )
            }
            GuideState.PERIPHERAL_LIST -> {
                currentRoute?.let { route ->
                    PeripheralListView(
                        route = route,
                        syncViewModel = syncViewModel,
                        onStartTour = {
                            mapViewModel.startTour()
                        },
                        onBack = {
                            mapViewModel.backToRouteSelection()
                        }
                    )
                }
            }
            GuideState.ACTIVE_TOUR -> {
                currentRoute?.let { route ->
                    tourProgress?.let { progress ->
                        ActiveTourView(
                            route = route,
                            progress = progress,
                            onNextStep = {
                                mapViewModel.nextTourStep()
                            },
                            onPreviousStep = {
                                mapViewModel.previousTourStep()
                            },
                            onStopTour = {
                                mapViewModel.stopTour()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteSelectionView(
    syncViewModel: SyncViewModel,
    onRouteSelected: (TourRoute) -> Unit,
    onShowSync: () -> Unit = {}
) {
    var routes by remember { mutableStateOf<List<Route>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(syncViewModel) {
        isLoading = true
        try {
            routes = withContext(Dispatchers.IO) {
                syncViewModel.getAllRoutes()
            }
        } finally {
            isLoading = false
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Museum Tour",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF333333),
                    fontFamily = delaGothicOneFamily,
                    lineHeight = 30.sp
                )
            }

            Spacer(Modifier.height(16.dp))

            if (isLoading) {
                Box(
                    Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFFFA726))
                }
            } else if (routes.isEmpty()) {
                Box(
                    Modifier.fillMaxWidth().height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No routes available",
                        fontSize = 16.sp,
                        color = Color.Gray
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 100.dp),
                ) {
                    items(routes) { route ->
                        RouteCard(
                            route = route,
                            onClick = {
                                val tourRoute = TourRoute.fromDbRoute(route)
                                onRouteSelected(tourRoute)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RouteCard(
    route: Route,
    onClick: () -> Unit
) {
    val language = rememberLanguageState()
    // Example values, replace with real data if available
    val minDuration = 180 // minutes
    val maxDuration = 240 // minutes
    val topicCount = 34
    val imageRes = R.drawable.dnm_g // Replace with route.imageRes if available

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            Modifier
                .fillMaxWidth()
        ) {
            // Top image with rounded top corners
            Image(
                painter = painterResource(id = imageRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            )
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = route.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color(0xFF222222),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Duration
                    Icon(
                        painter = painterResource(id = R.drawable.icon_mini_clock),
                        contentDescription = null,
                        tint = Color(0xFFB0B0B0),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$minDuration phút - $maxDuration phút",
                        fontSize = 13.sp,
                        color = Color(0xFFB0B0B0),
                        fontWeight = FontWeight.Normal
                    )
                    // Topics
                    Icon(
                        painter = painterResource(id = R.drawable.icon_mini_place),
                        contentDescription = null,
                        tint = Color(0xFFB0B0B0),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$topicCount chủ đề",
                        fontSize = 13.sp,
                        color = Color(0xFFB0B0B0),
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
}

@Composable
private fun PeripheralListView(
    route: TourRoute,
    syncViewModel: SyncViewModel,
    onStartTour: () -> Unit,
    onBack: () -> Unit
) {
    // Use state to hold both peripherals and loading state
    var peripheralState by remember {
        mutableStateOf(PeripheralListState())
    }

    // Single LaunchedEffect with optimized peripheral matching
    LaunchedEffect(route) {
        peripheralState = peripheralState.copy(isLoading = true)
        try {
            withContext(Dispatchers.IO) {
                val allPeripherals = syncViewModel.getAllPeripherals()
                val peripheralMap = allPeripherals.associateBy { it.id }

                val matchedPeripherals = route.destinations.mapNotNull { destination ->
                    peripheralMap[destination.peripheral_id]
                }

                peripheralState = PeripheralListState(
                    peripherals = matchedPeripherals,
                    isLoading = false
                )
            }
        } catch (e: Exception) {
            peripheralState = peripheralState.copy(isLoading = false)
        }
    }

    Surface(
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        color = Color.White,
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 100.dp)
    ) {
        Column(
            Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFFFFA726)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    route.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color(0xFFFFA726)
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                "Tour Stops (${peripheralState.peripherals.size})",
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp,
                color = Color.Black
            )

            Spacer(Modifier.height(12.dp))

            if (peripheralState.isLoading) {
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
                    items(peripheralState.peripherals.withIndex().toList()) { (index, peripheral) ->
                        PeripheralCard(
                            peripheral = peripheral,
                            index = index + 1
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Button(
                    onClick = onStartTour,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA726)),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Start Tour",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// Data class to reduce state complexity
private data class PeripheralListState(
    val peripherals: List<Peripheral> = emptyList(),
    val isLoading: Boolean = true
)

@Composable
private fun PeripheralCard(
    peripheral: Peripheral,
    index: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFFFA726),
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "$index",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = peripheral.id,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "MAC: ${peripheral.macAddress}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }
    }
}

@Composable
private fun ActiveTourView(
    route: TourRoute,
    progress: com.example.dnm_beacon.models.TourProgress,
    onNextStep: () -> Unit,
    onPreviousStep: () -> Unit,
    onStopTour: () -> Unit
) {
    // Top guidance info card
    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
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

                val currentDestination = if (progress.currentStepIndex < route.destinations.size) {
                    route.destinations[progress.currentStepIndex]
                } else null

                Text(
                    currentDestination?.let { "Next stop: ${it.peripheralId}" } ?: "Tour completed!",
                    fontSize = 14.sp,
                    color = Color.Gray
                )
            }
        }
    }

    // Bottom tour controls
    Surface(
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        color = Color.White,
        shadowElevation = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 400.dp)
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
                progress = progress.progressPercentage,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = Color(0xFFFFA726)
            )

            Spacer(Modifier.height(12.dp))
            Text(
                "${progress.completedSteps.size} of ${route.totalSteps} stops completed",
                fontSize = 14.sp,
                color = Color.Gray
            )

            Spacer(Modifier.height(16.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onPreviousStep,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF5F5F5)),
                    modifier = Modifier.weight(1f),
                    enabled = progress.currentStepIndex > 0
                ) {
                    Text("Previous", color = Color.Black)
                }

                Button(
                    onClick = onNextStep,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA726)),
                    modifier = Modifier.weight(1f),
                    enabled = progress.currentStepIndex < route.totalSteps - 1
                ) {
                    Text("Next Stop", color = Color.White)
                }
            }

            Spacer(Modifier.height(12.dp))

            TextButton(
                onClick = onStopTour,
                colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
            ) {
                Text("Stop Tour")
            }
        }
    }
}
