package com.example.dnm_beacon

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.dnm_beacon.beacon.DnmBeaconManager
import com.example.dnm_beacon.models.BeaconInfo
import com.example.dnm_beacon.ui.screens.MainNavScreen
import com.example.dnm_beacon.ui.theme.DnmBeaconTheme

class MainActivity : ComponentActivity() {
    
    private lateinit var beaconManager: DnmBeaconManager
    private var bluetoothAdapter: BluetoothAdapter? = null
    
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            startBeaconScanning()
        }
    }
    
    private val bluetoothLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            checkPermissionsAndStart()
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize Bluetooth
        val bluetoothManager = getSystemService(BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter
        
        // Initialize simple beacon manager
        beaconManager = DnmBeaconManager(this)
        
        setContent {
            MainNavScreen()
        }
        
        checkPermissionsAndStart()
    }
    
    private fun checkPermissionsAndStart() {
        // Check if Bluetooth is enabled
        if (bluetoothAdapter?.isEnabled != true) {
            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            bluetoothLauncher.launch(enableBtIntent)
            return
        }
        
        // Check permissions
        val permissions = mutableListOf<String>().apply {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            add(Manifest.permission.ACCESS_COARSE_LOCATION)
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        
        val missingPermissions = permissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        
        if (missingPermissions.isNotEmpty()) {
            permissionLauncher.launch(missingPermissions.toTypedArray())
        } else {
            startBeaconScanning()
        }
    }
    
    private fun startBeaconScanning() {
        // Simple continuous scanning - no callbacks needed
        beaconManager.startScanning()
    }
    
    @Composable
    fun BeaconScannerScreen() {
        // Observe the beacon results and convert to BeaconInfo for UI
        val beaconResults by beaconManager.beaconsLiveData.observeAsState(emptyList())
        
        // Convert BeaconResult to BeaconInfo for UI compatibility
        val beacons = beaconResults.map { result ->
            BeaconInfo(
                name = result.name,
                macAddress = result.macAddress,
                rssi = result.rssi.toInt(),
                id1 = result.id,
                id2 = null,
                id3 = null,
                distance = result.distance,
                txPower = result.txPower
            )
        }
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "DNM Beacon Scanner",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Found ${beacons.size} beacon(s) • RSSI Smoothed",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Beacon List
            if (beacons.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Scanning continuously...",
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(beacons) { beacon ->
                        BeaconCard(beacon = beacon)
                    }
                }
            }
        }
    }
    
    @Composable
    fun BeaconCard(beacon: BeaconInfo) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Name and RSSI
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = beacon.name ?: "Unknown Device",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${beacon.rssi} dBm",
                        fontSize = 16.sp,
                        color = when {
                            beacon.rssi > -50 -> Color(0xFF4CAF50) // Strong signal - Green
                            beacon.rssi > -70 -> Color(0xFFFF9800) // Medium signal - Orange
                            else -> Color(0xFFF44336) // Weak signal - Red
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // MAC Address
                InfoRow(label = "MAC Address", value = beacon.macAddress)
                
                // Distance
                InfoRow(label = "Distance", value = "%.2f m".format(beacon.distance))
                
                // TX Power
                InfoRow(label = "TX Power", value = "${beacon.txPower} dBm")
                
                // Show that this uses RSSI smoothing
                InfoRow(label = "Processing", value = "RSSI Smoothed")
            }
        }
    }
    
    @Composable
    fun InfoRow(label: String, value: String) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "$label:",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        beaconManager.destroy()
    }
}