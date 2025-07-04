package com.example.dnm_beacon.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.dnm_beacon.ui.viewmodel.MapViewModel
import com.example.dnm_beacon.ui.viewmodel.MapMode
import com.example.dnm_beacon.ui.viewmodel.GuideState
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.ui.components.RouteSelectionView
import com.example.dnm_beacon.ui.components.PeripheralListView
import com.example.dnm_beacon.ui.components.ActiveTourView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GuideScreen(
    mapViewModel: MapViewModel,
    syncViewModel: SyncViewModel,
    onShowSync: () -> Unit = {}
) {
    val guideState by mapViewModel.guideState
    val currentRoute by mapViewModel.currentRoute
    val tourProgress by mapViewModel.tourProgress
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        // Fire and forget - don't block navigation
        scope.launch {
            // Small delay to ensure navigation completes first
            delay(50)
            mapViewModel.setMapVisibility(true)
            mapViewModel.setMapMode(MapMode.GUIDANCE)
        }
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
//                        onStartTour = {
//                            mapViewModel.startTour()
//                        },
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

