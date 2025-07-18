package com.example.dnm_beacon.beacon

import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.MutableLiveData
import com.example.dnm_beacon.beacon.config.BeaconAdjacency
import com.example.dnm_beacon.beacon.config.ScanConfig
import com.example.dnm_beacon.beacon.models.BeaconResult
import com.example.dnm_beacon.beacon.processor.RssiProcessor
import com.example.dnm_beacon.constants.AppConstants
import org.altbeacon.beacon.Beacon
import org.altbeacon.beacon.BeaconConsumer
import org.altbeacon.beacon.BeaconManager
import org.altbeacon.beacon.BeaconParser
import org.altbeacon.beacon.Region
import kotlin.math.pow

const val isSimulating = false

class DnmBeaconManager(
        private val context: Context,
        private val config: ScanConfig = ScanConfig.default()
) : BeaconConsumer {

    private var beaconManager: BeaconManager = BeaconManager.getInstanceForApplication(context)
    private val rssiProcessor = RssiProcessor(config)
    private val handler = Handler(Looper.getMainLooper())
    private val beaconSimulator = DnmBeaconSimulator()

    // Public LiveData for UI
    val beaconsLiveData = MutableLiveData<List<BeaconResult>>()

    private var updateRunnable: Runnable? = null
    
    // Adjacency tracking
    private var lastTopMac: String? = null
    private val adjacencyMap = BeaconAdjacency.getAdjacencyMap()

    init {
        Log.d("DnmBeaconManager", "Initializing DnmBeaconManager")
        setupBeaconParsers()
        beaconManager.bind(this)

        // Set up beacon simulator for testing (especially useful in emulator)
        if (AppConstants.isDev && isSimulating) {
            BeaconManager.setBeaconSimulator(beaconSimulator)
        }
    }

    private fun setupBeaconParsers() {
        beaconManager.beaconParsers.apply {
            clear()
            // iBeacon
            add(BeaconParser().setBeaconLayout("m:2-3=0215,i:4-19,i:20-21,i:22-23,p:24-24"))
        }
        Log.d("DnmBeaconManager", "Beacon parsers configured")
    }

    override fun onBeaconServiceConnect() {
        Log.d("DnmBeaconManager", "Beacon service connected")
        val region = Region("all-beacons", null, null, null)
        beaconManager.startMonitoring(region)
        beaconManager.startRangingBeacons(region)

        beaconManager.addRangeNotifier { beacons, _ -> handleBeaconDiscovery(beacons) }
        Log.d("DnmBeaconManager", "Started monitoring and ranging beacons")
    }

    private fun handleBeaconDiscovery(beacons: Collection<Beacon>) {
        if (beacons.isEmpty()) return

        beacons.forEach { beacon ->
            // Process RSSI with smoothing - that's it!
            rssiProcessor.processRssi(
                    beaconId = beacon.bluetoothAddress,
                    rawRssi = beacon.rssi,
                    beaconName = beacon.bluetoothName
            )
        }

        // Schedule update with debouncing
        scheduleUpdate()
    }

    private fun scheduleUpdate() {
        if (updateRunnable != null) {
            return
        }

        updateRunnable = Runnable {
            updateBeaconResults()
            updateRunnable = null
        }

        handler.postDelayed(updateRunnable!!, config.updateInterval)
        // Log.d("DnmBeaconManager", "Scheduled beacon update in ${config.updateInterval}ms")
    }

    private fun updateBeaconResults() {
        val allBeacons = rssiProcessor.getAllBeacons()
        Log.d("DnmBeaconManager", "Processing ${allBeacons.size} beacons for adjacency filtering")

        // Filter beacons with sufficient signal strength and recent updates
        val now = System.currentTimeMillis()
        val recentBeacons = allBeacons.filter { beacon ->
            beacon.filteredRssi >= config.rssiThreshold && // RSSI threshold from config
            (now - beacon.lastUpdated) < config.beaconTimeoutMs // Recent updates timeout from config
        }

        Log.d("DnmBeaconManager", "Found ${recentBeacons.size} recent beacons with good signal strength")

        // Apply conditional adjacency filtering (if enabled)
        val validBeacons = if (config.enableAdjacencyFilter) {
            applyAdjacencyFilter(recentBeacons)
        } else {
            recentBeacons
        }

        val results = validBeacons.map { beaconData ->
            val distance = calculateDistance(beaconData.filteredRssi, config.defaultTxPower)
            BeaconResult.fromBeaconData(
                    beaconData = beaconData,
                    macAddress = beaconData.id,
                    distance = distance,
                    txPower = config.defaultTxPower
            )
        }

        // Sort beacons by RSSI (highest first) before posting to LiveData
        val sortedResults = results.sortedByDescending { it.rssi }

        // Update last top MAC if we have results
        if (sortedResults.isNotEmpty()) {
            lastTopMac = sortedResults[0].macAddress
            Log.d("DnmBeaconManager", "Updated last top MAC to: ${lastTopMac}")
        }

        Log.d("DnmBeaconManager", "Posting ${sortedResults.size} filtered and sorted beacon results to LiveData")
        beaconsLiveData.postValue(sortedResults)
    }

    /**
     * Apply conditional adjacency filtering
     * If we have a previous top MAC and adjacent beacons are found, only consider adjacent beacons
     * Otherwise, fallback to all recent beacons
     */
    private fun applyAdjacencyFilter(recentBeacons: List<com.example.dnm_beacon.beacon.models.BeaconData>): List<com.example.dnm_beacon.beacon.models.BeaconData> {
        // If no previous top MAC, use all recent beacons
        if (lastTopMac == null) {
            Log.d("DnmBeaconManager", "No previous top MAC, using all ${recentBeacons.size} recent beacons")
            return recentBeacons
        }

        // Check if any of the recent beacons are adjacent to the last top MAC
        val adjacentBeacons = recentBeacons.filter { beacon ->
            val isAdjacent = BeaconAdjacency.areAdjacent(lastTopMac!!, beacon.id)
            val isSelf = beacon.id == lastTopMac
            val isValid = isAdjacent || isSelf
            
            if (isValid) {
                Log.d("DnmBeaconManager", "Beacon ${beacon.id} is ${if (isSelf) "self" else "adjacent"} to last top MAC $lastTopMac")
            }
            
            isValid
        }

        Log.d("DnmBeaconManager", "Found ${adjacentBeacons.size} adjacent beacons to last top MAC: $lastTopMac")

        // If we found adjacent beacons, use only those
        if (adjacentBeacons.isNotEmpty()) {
            Log.d("DnmBeaconManager", "Using adjacency filter: ${adjacentBeacons.size} adjacent beacons")
            return adjacentBeacons
        }

        // Fallback: no adjacent beacons found, use all recent beacons
        Log.d("DnmBeaconManager", "No adjacent beacons found, falling back to all ${recentBeacons.size} recent beacons")
        return recentBeacons
    }

    private fun calculateDistance(rssi: Double, txPower: Int): Double {
        if (rssi == 0.0) return -1.0

        // Use a more accurate path loss model
        val ratio = txPower.toDouble() / rssi
        return if (ratio < 1.0) {
            ratio.pow(10.0)
        } else {
            val accuracy = 0.89976 * ratio.pow(7.7095) + 0.111
            accuracy
        }
    }

    fun startScanning() {
        Log.d("DnmBeaconManager", "Starting beacon scanning")
        if (!beaconManager.isBound(this)) {
            beaconManager.bind(this)
        }
    }

    fun stopScanning() {
        Log.d("DnmBeaconManager", "Stopping beacon scanning")
        try {
            beaconManager.unbind(this)
        } catch (e: Exception) {
            Log.e("DnmBeaconManager", "Error stopping scanning", e)
        }

        // Clear pending updates
        updateRunnable?.let { handler.removeCallbacks(it) }
    }

    override fun getApplicationContext(): Context = context

    override fun unbindService(connection: ServiceConnection) {
        context.unbindService(connection)
    }

    override fun bindService(intent: Intent, connection: ServiceConnection, flags: Int): Boolean {
        return context.bindService(intent, connection, flags)
    }

    fun destroy() {
        Log.d("DnmBeaconManager", "Destroying DnmBeaconManager")
        stopScanning()
        updateRunnable?.let { handler.removeCallbacks(it) }
    }

    /** Get access to the beacon simulator for testing and configuration */
    fun getBeaconSimulator(): DnmBeaconSimulator = beaconSimulator
}
