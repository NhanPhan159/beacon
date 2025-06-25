package com.example.dnm_beacon

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.Observer
import com.example.dnm_beacon.beacon.DnmBeaconManager
import com.example.dnm_beacon.beacon.models.BeaconResult
import com.example.dnm_beacon.ui.screens.MainNavScreen

class MainActivity : ComponentActivity() {

    private lateinit var beaconManager: DnmBeaconManager
    private var bluetoothAdapter: BluetoothAdapter? = null

    // State to store beacon data
    private var currentBeacons: List<BeaconResult> = emptyList()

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

        // Observe beaconsLiveData and log changes
        beaconManager.beaconsLiveData.observe(this, Observer { beacons ->
            Log.d("MainActivity", "Beacons updated: ${beacons.size} beacons found")
//            beacons.forEach { beacon ->
//                Log.d("MainActivity", "Beacon: ID=${beacon.id}, Name=${beacon.name}, RSSI=${beacon.rssi}, Distance=${beacon.distance}m, MAC=${beacon.macAddress}")
//            }

            // Save to state
            currentBeacons = beacons

            // Log state change
            Log.i("MainActivity", "Beacon state updated: ${currentBeacons.size} beacons in state")
        })

        setContent {
            MainNavScreen(beaconManager = beaconManager)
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
        Log.d("MainActivity", "Starting beacon scanning...")
        // Simple continuous scanning - no callbacks needed
        beaconManager.startScanning()
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("MainActivity", "Destroying MainActivity, cleaning up beacon manager")
        beaconManager.destroy()
    }

    // Getter for current beacons state
    fun getCurrentBeacons(): List<BeaconResult> = currentBeacons
}