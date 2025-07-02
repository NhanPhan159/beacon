package com.example.dnm_beacon.ui.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.sync.database.Artifact
import com.example.dnm_beacon.sync.database.Peripheral
import com.example.dnm_beacon.sync.database.Route
import com.example.dnm_beacon.sync.database.Section
import com.example.dnm_beacon.utils.DummyData
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatabaseDataScreen(
    syncViewModel: SyncViewModel,
    onClose: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(0) }
    var peripherals by remember { mutableStateOf<List<Peripheral>>(emptyList()) }
    var artifacts by remember { mutableStateOf<List<Artifact>>(emptyList()) }
    var sections by remember { mutableStateOf<List<Section>>(emptyList()) }
    var routes by remember { mutableStateOf<List<Route>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    val tabs = listOf("Peripherals", "Artifacts", "Sections", "Routes")

    // Load data when screen opens
    LaunchedEffect(Unit) {
        scope.launch {
            try {
                // TODO: UNCOMMENT FOR REAL DATA - Database fetching code
                // val dbPeripherals = syncViewModel.getAllPeripherals()
                // val dbArtifacts = syncViewModel.getAllArtifacts()
                // val dbSections = syncViewModel.getAllSections()
                // val dbRoutes = syncViewModel.getAllRoutes()

                // TODO: UNCOMMENT FOR REAL DATA - Use dummy data if database is empty and dummy data is enabled
                // peripherals = if (dbPeripherals.isEmpty() && DummyData.DUMMY_DATA_ENABLED) {
                //     DummyData.getDummyPeripherals()
                // } else {
                //     dbPeripherals
                // }
                // 
                // artifacts = dbArtifacts
                // sections = dbSections
                // 
                // routes = if (dbRoutes.isEmpty() && DummyData.DUMMY_DATA_ENABLED) {
                //     DummyData.getDummyRoutes()
                // } else {
                //     dbRoutes
                // }

                // UI DEVELOPMENT ONLY - Using dummy data for preview
                peripherals = DummyData.getDummyPeripherals()
                artifacts = emptyList() // TODO: Add dummy artifacts if needed
                sections = emptyList() // TODO: Add dummy sections if needed
                routes = DummyData.getDummyRoutes()

                // log detail peripheral data
                peripherals.forEach { peripheral ->
                    Log.d("DatabaseDataScreen", "Peripheral: ${peripheral.itemNumber}, MAC: ${peripheral.macAddress}, Section ID: ${peripheral.sectionId} Thumnail Src: ${peripheral.thumbnailSrc}, Position: (${peripheral.x}, ${peripheral.y}), RSSI: ${peripheral.rssiThreshold}, Img Src: ${peripheral.imgSrcList}, Int ID: ${peripheral.intId}, Code ID: ${peripheral.codeId}, Localized Data: ${peripheral.localizedData}, Created At: ${peripheral.createdAt}, Updated At: ${peripheral.updatedAt}")
                }

            } catch (e: Exception) {
                // Handle error
            } finally {
                isLoading = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Database Data",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(
                        onClick = {
                            scope.launch {
                                isLoading = true
                                try {
                                    // TODO: UNCOMMENT FOR REAL DATA - Database fetching code
                                    // val dbPeripherals = syncViewModel.getAllPeripherals()
                                    // val dbArtifacts = syncViewModel.getAllArtifacts()
                                    // val dbSections = syncViewModel.getAllSections()
                                    // val dbRoutes = syncViewModel.getAllRoutes()

                                    // TODO: UNCOMMENT FOR REAL DATA - Use dummy data if database is empty and dummy data is enabled
                                    // peripherals = if (dbPeripherals.isEmpty() && DummyData.DUMMY_DATA_ENABLED) {
                                    //     DummyData.getDummyPeripherals()
                                    // } else {
                                    //     dbPeripherals
                                    // }
                                    // 
                                    // artifacts = dbArtifacts
                                    // sections = dbSections
                                    // 
                                    // routes = if (dbRoutes.isEmpty() && DummyData.DUMMY_DATA_ENABLED) {
                                    //     DummyData.getDummyRoutes()
                                    // } else {
                                    //     dbRoutes
                                    // }

                                    // UI DEVELOPMENT ONLY - Using dummy data for preview
                                    peripherals = DummyData.getDummyPeripherals()
                                    artifacts = emptyList() // TODO: Add dummy artifacts if needed
                                    sections = emptyList() // TODO: Add dummy sections if needed
                                    routes = DummyData.getDummyRoutes()
                                } finally {
                                    isLoading = false
                                }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh",
                            tint = Color.White
                        )
                    }
                }
            }

            // Tab Row
            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.fillMaxWidth()
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 14.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = when (index) {
                                    0 -> Icons.Default.LocationOn
                                    1 -> Icons.Default.Info
                                    2 -> Icons.Default.Info
                                    3 -> Icons.Default.Info
                                    else -> Icons.Default.Info
                                },
                                contentDescription = null
                            )
                        }
                    )
                }
            }

            // Content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    else -> {
                        when (selectedTab) {
                            0 -> PeripheralsList(peripherals = peripherals)
                            1 -> ArtifactsList(artifacts = artifacts)
                            2 -> SectionsList(sections = sections)
                            3 -> RoutesList(routes = routes)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeripheralsList(peripherals: List<Peripheral>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Total: ${peripherals.size} peripherals",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        items(peripherals) { peripheral ->
            PeripheralCard(peripheral = peripheral)
        }
    }
}

@Composable
private fun PeripheralCard(peripheral: Peripheral) {
    // Get metadata from dummy data
    val metadata = DummyData.getPeripheralMetadata(peripheral.id)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    // Show display name from metadata if available, otherwise use item number
                    Text(
                        text = metadata?.displayName ?: peripheral.itemNumber,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Show category from metadata if available
                    metadata?.category?.let { category ->
                        Text(
                            text = "Category: $category",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                    }

                    Text(
                        text = "MAC: ${peripheral.macAddress}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Code ID: ${peripheral.codeId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Section ID: ${peripheral.sectionId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "ID: ${peripheral.intId}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Position: (${peripheral.x}, ${peripheral.y})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "RSSI: ${peripheral.rssiThreshold}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Show description from metadata if available
            metadata?.description?.let { description ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (peripheral.thumbnailSrc.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Thumbnail: ${peripheral.thumbnailSrc}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ArtifactsList(artifacts: List<Artifact>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Total: ${artifacts.size} artifacts",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        items(artifacts) { artifact ->
            ArtifactCard(artifact = artifact)
        }
    }
}

@Composable
private fun ArtifactCard(artifact: Artifact) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Artifact ID: ${artifact.id}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Peripheral ID: ${artifact.peripheralId}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (artifact.imgSrcList.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Image: ${artifact.imgSrcList}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (artifact.imgSrcList.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Images: ${artifact.imgSrcList}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SectionsList(sections: List<Section>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Total: ${sections.size} sections",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        items(sections) { section ->
            SectionCard(section = section)
        }
    }
}

@Composable
private fun SectionCard(section: Section) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "Section ID: ${section.id}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Position: (${section.x}, ${section.y})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Floor: ${section.floor}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (section.img.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Image: ${section.img}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RoutesList(routes: List<Route>) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Text(
                text = "Total: ${routes.size} routes",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        items(routes) { route ->
            RouteCard(route = route)
        }
    }
}

@Composable
private fun RouteCard(route: Route) {
    // Get metadata from dummy data
    val metadata = DummyData.getRouteMetadata(route.id)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = route.name.ifBlank { "Route ID: ${route.id}" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Show metadata if available
            metadata?.let { meta ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${meta.minDuration}-${meta.maxDuration} phút",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${meta.topicCount} chủ đề",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                
                if (meta.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = meta.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (route.key.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Key: ${route.key}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (route.value.isNotBlank()) {
                Text(
                    text = "Value: ${route.value}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (route.destinations.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Destinations: ${route.destinations}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}