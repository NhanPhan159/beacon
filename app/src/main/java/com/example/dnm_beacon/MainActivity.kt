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
import com.example.dnm_beacon.assistant.api.AssistantApi
import com.example.dnm_beacon.assistant.repository.ClientIdManager
import com.example.dnm_beacon.beacon.DnmBeaconManager
import com.example.dnm_beacon.beacon.models.BeaconResult
import com.example.dnm_beacon.config.ApiConstants
import com.example.dnm_beacon.ui.screens.MainNavScreen
import com.example.dnm_beacon.ui.theme.MyAppTheme
import com.example.dnm_beacon.session.SessionManager
import com.example.dnm_beacon.sync.SyncViewModel
import com.example.dnm_beacon.ui.theme.MyAppTheme
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class MainActivity : ComponentActivity() {

    private lateinit var beaconManager: DnmBeaconManager
    private var bluetoothAdapter: BluetoothAdapter? = null

    // State to store beacon data
    private var currentBeacons: List<BeaconResult> = emptyList()

    private val permissionLauncher =
            registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
                    permissions ->
                val allGranted = permissions.values.all { it }
                if (allGranted) {
                    startBeaconScanning()
                }
            }

    private val bluetoothLauncher =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                if (result.resultCode == RESULT_OK) {
                    checkPermissionsAndStart()
                }
            }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Bluetooth
        val bluetoothManager = getSystemService(BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter

        // Initialize session logging first
        SessionManager.initialize(this)

        // Initialize the global client ID for AI assistant
        initializeAssistantClientId()

        // Initialize navigation optimization immediately for smooth navigation
        val syncViewModel = SyncViewModel(this, true)
        syncViewModel.initializeForNavigation()

        // Initialize beacon manager
        beaconManager = DnmBeaconManager(this)

        // Observe beaconsLiveData and log changes
        beaconManager.beaconsLiveData.observe(
                this,
                Observer { beacons ->
                    // Save to state
                    currentBeacons = beacons
                }
        )

        setContent { MyAppTheme { MainNavScreen(beaconManager = beaconManager) } }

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
        val permissions =
                mutableListOf<String>().apply {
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

        val missingPermissions =
                permissions.filter {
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

    private fun initializeAssistantClientId() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                // Setup networking for assistant API
                val okHttpClient =
                        OkHttpClient.Builder()
                                .addInterceptor(
                                        HttpLoggingInterceptor().apply {
                                            level = HttpLoggingInterceptor.Level.BODY
                                        }
                                )
                                .connectTimeout(ApiConstants.CONNECTION_TIMEOUT, TimeUnit.SECONDS)
                                .readTimeout(ApiConstants.READ_TIMEOUT, TimeUnit.SECONDS)
                                .writeTimeout(ApiConstants.WRITE_TIMEOUT, TimeUnit.SECONDS)
                                .build()

                val api =
                        Retrofit.Builder()
                                .baseUrl(ApiConstants.CHATBOT_BASE_URL)
                                .client(okHttpClient)
                                .addConverterFactory(GsonConverterFactory.create())
                                .build()
                                .create(AssistantApi::class.java)

                // Initialize client ID once when app starts
                ClientIdManager.initializeClientId(this, api)
                Log.d("MainActivity", "Assistant client ID initialization started")
            } catch (e: Exception) {
                Log.e("MainActivity", "Error initializing assistant client ID", e)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("MainActivity", "Destroying MainActivity, cleaning up beacon manager")
        beaconManager.destroy()
    }

    // Getter for current beacons state
    fun getCurrentBeacons(): List<BeaconResult> = currentBeacons
}
