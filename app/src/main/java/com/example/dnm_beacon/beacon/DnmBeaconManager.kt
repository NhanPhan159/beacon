package com.example.dnm_beacon.beacon

import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.MutableLiveData
import com.example.dnm_beacon.beacon.config.ScanConfig
import com.example.dnm_beacon.beacon.models.BeaconResult
import com.example.dnm_beacon.beacon.processor.RssiProcessor
import org.altbeacon.beacon.*
import kotlin.math.pow

class DnmBeaconManager(
    private val context: Context,
    private val config: ScanConfig = ScanConfig.default()
) : BeaconConsumer {
    
    private var beaconManager: BeaconManager = BeaconManager.getInstanceForApplication(context)
    private val rssiProcessor = RssiProcessor(config)
    private val handler = Handler(Looper.getMainLooper())
    
    // Public LiveData for UI
    val beaconsLiveData = MutableLiveData<List<BeaconResult>>()
    
    private var updateRunnable: Runnable? = null
    
    init {
        setupBeaconParsers()
        beaconManager.bind(this)
    }
    
    private fun setupBeaconParsers() {
        beaconManager.beaconParsers.apply {
            clear()
            // iBeacon
            add(BeaconParser().setBeaconLayout("m:2-3=0215,i:4-19,i:20-21,i:22-23,p:24-24"))
            // Eddystone UID
            add(BeaconParser().setBeaconLayout("s:0-1=feaa,m:2-2=00,p:3-3:-41,i:4-13,i:14-19"))
            // Eddystone URL
            add(BeaconParser().setBeaconLayout("s:0-1=feaa,m:2-2=10,p:3-3:-41,i:4-20v"))
        }
    }
    
    override fun onBeaconServiceConnect() {
        val region = Region("all-beacons", null, null, null)
        beaconManager.startMonitoring(region)
        beaconManager.startRangingBeacons(region)
        
        beaconManager.addRangeNotifier { beacons, _ ->
            handleBeaconDiscovery(beacons)
        }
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
        updateRunnable?.let { handler.removeCallbacks(it) }
        
        updateRunnable = Runnable {
            updateBeaconResults()
        }
        
        handler.postDelayed(updateRunnable!!, config.updateInterval)
    }
    
    private fun updateBeaconResults() {
        val allBeacons = rssiProcessor.getAllBeacons()
        
        val results = allBeacons.map { beaconData ->
            BeaconResult.fromBeaconData(
                beaconData = beaconData,
                macAddress = beaconData.id,
                distance = calculateDistance(beaconData.filteredRssi, config.defaultTxPower),
                txPower = config.defaultTxPower
            )
        }
        
        // Update LiveData
        beaconsLiveData.postValue(results)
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
        if (!beaconManager.isBound(this)) {
            beaconManager.bind(this)
        }
    }
    
    fun stopScanning() {
        try {
            beaconManager.unbind(this)
        } catch (e: Exception) {
            // Ignore errors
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
        stopScanning()
        updateRunnable?.let { handler.removeCallbacks(it) }
    }
} 