package com.example.dnm_beacon.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.sync.database.Route
import com.example.dnm_beacon.state.rememberLanguageState
import com.example.dnm_beacon.R
import com.example.dnm_beacon.sync.SyncViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun RouteCard(
    route: Route,
    syncViewModel: SyncViewModel,
    onClick: () -> Unit
) {
    val language = rememberLanguageState()
    
    // Get metadata from dummy data or use defaults
    val minDuration = 180
    val maxDuration = 240
    val topicCount = route.destinations.length
    val imageRes = R.drawable.dnm_g

//    LaunchedEffect(syncViewModel) {
//        try {
//            routes = withContext(Dispatchers.IO) {
//                syncViewModel.getpe()
//            }
//        } finally {
//            isLoading = false
//        }
//    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                    .height(100.dp)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            )
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = route.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF222222),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Duration
                    Icon(
                        painter = painterResource(id = R.drawable.icon_mini_clock),
                        contentDescription = null,
                        tint = Color(0xFFB0B0B0),
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = "$minDuration phút - $maxDuration phút",
                        fontSize = 11.sp,
                        color = Color(0xFFB0B0B0),
                        fontWeight = FontWeight.Normal,
                    )
                    Spacer(Modifier.width(10.dp))
                    // Topics
                    Icon(
                        painter = painterResource(id = R.drawable.icon_mini_place),
                        contentDescription = null,
                        tint = Color(0xFFB0B0B0),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "$topicCount chủ đề",
                        fontSize = 11.sp,
                        color = Color(0xFFB0B0B0),
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }
} 