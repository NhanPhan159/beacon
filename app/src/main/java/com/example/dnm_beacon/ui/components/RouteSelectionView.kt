package com.example.dnm_beacon.ui.components

import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.sync.database.Route
import com.example.dnm_beacon.models.TourRoute
import com.example.dnm_beacon.ui.theme.delaGothicOneFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun RouteSelectionView(
    syncViewModel: SyncViewModel,
    onRouteSelected: (TourRoute) -> Unit,
    onShowSync: () -> Unit = {}
) {
    var routes by remember { mutableStateOf<List<Route>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showContent by remember { mutableStateOf(false) } // Control fade-in animation
    val scope = rememberCoroutineScope()

    LaunchedEffect(syncViewModel) {
        scope.launch(Dispatchers.IO) {
            try {
                delay(100)

                val loadedRoutes = syncViewModel.getAllRoutes()
                
                withContext(Dispatchers.Main) {
                    routes = loadedRoutes
                    isLoading = false
                    delay(300)
                    showContent = true
                    Log.d("RouteSelectionView", "Background: Loaded ${loadedRoutes.size} routes")
                }
            } catch (e: Exception) {
                Log.e("RouteSelectionView", "Background error loading routes: ${e.message}")
                withContext(Dispatchers.Main) {
                    isLoading = false
                    delay(300)
                    showContent = true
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

            if (isLoading || !showContent) {
                AnimatedVisibility(
                    visible = true,
                    exit = fadeOut(animationSpec = tween(300))
                ) {
                    Column (
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        repeat(2) {
                            RouteCardSkeleton()
                        }
                    }
                }
            }

            if (routes.isEmpty() && !isLoading) {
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
                AnimatedVisibility(
                    visible = showContent,
                    enter = fadeIn(animationSpec = tween(600))
                ) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 100.dp),
                    ) {
                        items(routes) { route ->
                            RouteCard(
                                route = route,
                                syncViewModel = syncViewModel,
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
} 