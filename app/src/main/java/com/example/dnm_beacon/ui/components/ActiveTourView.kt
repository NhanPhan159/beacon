package com.example.dnm_beacon.ui.components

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
import com.example.dnm_beacon.models.TourRoute

@Composable
fun ActiveTourView(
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