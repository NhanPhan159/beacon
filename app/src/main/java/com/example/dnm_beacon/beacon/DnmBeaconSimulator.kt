package com.example.dnm_beacon.beacon

import android.util.Log
import org.altbeacon.beacon.Beacon
import org.altbeacon.beacon.simulator.BeaconSimulator

/**
 * Custom BeaconSimulator for testing purposes This class simulates beacon detection when running in
 * emulator or on devices without BluetoothLE
 */
class DnmBeaconSimulator : BeaconSimulator {

    companion object {
        private const val TAG = "DnmBeaconSimulator"
    }

    private val simulatedBeacons = mutableListOf<Beacon>()
    private val lastRssiUpdateTimes = mutableMapOf<String, Long>()
    private var rssiUpdateIntervalMs = 10000L // Update RSSI every 2 seconds (configurable)

    init {
        setupSimulatedBeacons()
        Log.d(TAG, "DnmBeaconSimulator initialized with ${simulatedBeacons.size} simulated beacons")
    }

    /**
     * Required method that returns the list of simulated beacons This method is called by the
     * Android Beacon Library to get simulated beacons
     */
    override fun getBeacons(): List<Beacon> {
        val currentTime = System.currentTimeMillis()

        // Add realistic randomness to RSSI with delay to simulate real-world variation
        simulatedBeacons.forEach { beacon ->
            val macAddress = beacon.bluetoothAddress
            val lastUpdateTime = lastRssiUpdateTimes[macAddress] ?: 0L

            // Only update RSSI if enough time has passed since last update
            if (currentTime - lastUpdateTime >= rssiUpdateIntervalMs) {
                val newRssi = generateRandomRssi(macAddress)
                beacon.rssi = newRssi
                lastRssiUpdateTimes[macAddress] = currentTime

                Log.d(
                        TAG,
                        "Updated Beacon ${beacon.bluetoothName} (${macAddress}): RSSI = ${newRssi} dBm"
                )
            }
        }

        return simulatedBeacons.toList()
    }

    /** Generate realistic random RSSI values to simulate real-world beacon behavior */
    private fun generateRandomRssi(macAddress: String): Int {
        val currentTime = System.currentTimeMillis()

        // Define base RSSI and characteristics for each beacon
        val (baseRssi, variationRange, dropoutChance) =
                when (macAddress) {
                    "E0:99:1C:7C:C4:2C" ->
                            Triple(-55, 15, 0.02) // Close beacon: more stable, less dropout
                    "E3:3A:AC:3B:1D:6C" ->
                            Triple(-55, 20, 0.05) // Medium beacon: moderate variation
                    "DF:37:F1:78:7B:30" ->
                            Triple(-55, 20, 0.05) // Far beacon: more variation, more dropouts
                    else -> Triple(-55, 20, 0.05) // Default
                }

        // Occasionally simulate beacon "dropout" (very weak signal)
        if (Math.random() < dropoutChance) {
            return (-80..-70).random() // Very weak signal
        }

        // Create time-based slow drift (simulates environmental changes)
        val driftCycle = (currentTime / 10000) % 360 // 10-second cycle
        val drift = (Math.sin(Math.toRadians(driftCycle.toDouble())) * 5).toInt()

        // Add fast random fluctuation (simulates RF interference, movement)
        val fastVariation = (Math.random() * variationRange - variationRange / 2).toInt()

        // Add occasional spike (simulates reflections, interference)
        val spike =
                if (Math.random() < 0.1) {
                    (Math.random() * 10 - 15).toInt() // Occasional -15 to +5 dBm spike
                } else {
                    0
                }

        // Combine all factors
        val finalRssi = baseRssi + drift + fastVariation + spike

        // Clamp to realistic BLE range (-30 to -100 dBm)
        return finalRssi.coerceIn(-100, -30)
    }

    /**
     * Setup predefined simulated beacons for testing These match the MAC addresses used in your
     * MainNavScreen mappingMac function
     */
    private fun setupSimulatedBeacons() {
        try {
            // Create simulated beacons matching your existing MAC addresses
            val beacon1 =
                    createSimulatedBeacon(
                            macAddress = "E0:99:1C:7C:C4:2C",
                            uuid = "550e8400-e29b-41d4-a716-446655440001",
                            major = 1,
                            minor = 1,
                            rssi = -55,
                            name = "DNM Beacon 1"
                    )

            val beacon2 =
                    createSimulatedBeacon(
                            macAddress = "E3:3A:AC:3B:1D:6C",
                            uuid = "550e8400-e29b-41d4-a716-446655440002",
                            major = 1,
                            minor = 2,
                            rssi = -70,
                            name = "DNM Beacon 2"
                    )

            val beacon3 =
                    createSimulatedBeacon(
                            macAddress = "DF:37:F1:78:7B:30",
                            uuid = "550e8400-e29b-41d4-a716-446655440003",
                            major = 1,
                            minor = 3,
                            rssi = -85,
                            name = "DNM Beacon 3"
                    )

            simulatedBeacons.addAll(listOf(beacon1, beacon2, beacon3))

            // Initialize update times for all beacons
            val currentTime = System.currentTimeMillis()
            simulatedBeacons.forEach { beacon ->
                lastRssiUpdateTimes[beacon.bluetoothAddress] = currentTime
            }

            Log.d(TAG, "Successfully created ${simulatedBeacons.size} simulated beacons")
        } catch (e: Exception) {
            Log.e(TAG, "Error setting up simulated beacons", e)
        }
    }

    /** Helper method to create a simulated iBeacon */
    private fun createSimulatedBeacon(
            macAddress: String,
            uuid: String,
            major: Int,
            minor: Int,
            rssi: Int,
            name: String
    ): Beacon {
        val beacon =
                Beacon.Builder()
                        .setId1(uuid) // UUID
                        .setId2(major.toString()) // Major
                        .setId3(minor.toString()) // Minor
                        .setRssi(rssi)
                        .setTxPower(-59) // Default iBeacon tx power
                        .setBluetoothAddress(macAddress)
                        .setBluetoothName(name)
                        .setManufacturer(0x004C) // Apple manufacturer ID for iBeacon
                        .setServiceUuid(-1)
                        .setBeaconTypeCode(0x0215) // iBeacon type code
                        .build()

        Log.d(TAG, "Created simulated beacon: $name ($macAddress) with RSSI: $rssi")
        return beacon
    }

    /** Add a new simulated beacon dynamically */
    fun addSimulatedBeacon(
            macAddress: String,
            uuid: String,
            major: Int,
            minor: Int,
            rssi: Int,
            name: String
    ) {
        val beacon = createSimulatedBeacon(macAddress, uuid, major, minor, rssi, name)
        simulatedBeacons.add(beacon)
        lastRssiUpdateTimes[macAddress] = System.currentTimeMillis()
        Log.d(TAG, "Added new simulated beacon: $name ($macAddress)")
    }

    /** Remove a simulated beacon by MAC address */
    fun removeSimulatedBeacon(macAddress: String) {
        simulatedBeacons.removeAll { it.bluetoothAddress == macAddress }
        lastRssiUpdateTimes.remove(macAddress)
        Log.d(TAG, "Removed simulated beacon with MAC: $macAddress")
    }

    /** Clear all simulated beacons */
    fun clearAllBeacons() {
        simulatedBeacons.clear()
        lastRssiUpdateTimes.clear()
        Log.d(TAG, "Cleared all simulated beacons")
    }

    /** Update RSSI for a specific beacon (useful for simulating movement) */
    fun updateBeaconRssi(macAddress: String, newRssi: Int) {
        simulatedBeacons.find { it.bluetoothAddress == macAddress }?.let { beacon ->
            beacon.rssi = newRssi
            lastRssiUpdateTimes[macAddress] = System.currentTimeMillis()
            Log.d(TAG, "Manually updated RSSI for beacon $macAddress to $newRssi")
        }
    }

    /** Force immediate RSSI update for all beacons (bypasses delay) */
    fun forceRssiUpdate() {
        val currentTime = System.currentTimeMillis()
        simulatedBeacons.forEach { beacon ->
            val newRssi = generateRandomRssi(beacon.bluetoothAddress)
            beacon.rssi = newRssi
            lastRssiUpdateTimes[beacon.bluetoothAddress] = currentTime
            Log.d(TAG, "Force updated ${beacon.bluetoothName}: RSSI = $newRssi dBm")
        }
    }

    /** Set custom RSSI update interval in milliseconds */
    fun setRssiUpdateInterval(intervalMs: Long) {
        val oldInterval = rssiUpdateIntervalMs
        rssiUpdateIntervalMs = intervalMs
        Log.d(TAG, "RSSI update interval changed from ${oldInterval}ms to ${intervalMs}ms")
    }

    /** Simulate different scenarios for testing */
    fun simulateScenario(scenario: String) {
        when (scenario.lowercase()) {
            "close_all" -> {
                // Simulate all beacons very close
                simulatedBeacons.forEach { beacon -> beacon.rssi = (-35..-45).random() }
                Log.d(TAG, "Simulated scenario: All beacons close")
            }
            "far_all" -> {
                // Simulate all beacons far away
                simulatedBeacons.forEach { beacon -> beacon.rssi = (-85..-95).random() }
                Log.d(TAG, "Simulated scenario: All beacons far")
            }
            "interference" -> {
                // Simulate heavy interference (very unstable RSSI)
                simulatedBeacons.forEach { beacon -> beacon.rssi = (-40..-90).random() }
                Log.d(TAG, "Simulated scenario: Heavy interference")
            }
            "normal" -> {
                // Reset to normal random behavior (this will happen on next getBeacons() call)
                Log.d(TAG, "Simulated scenario: Reset to normal random behavior")
            }
        }
    }

    /** Get current simulator status and settings */
    fun getSimulatorStatus(): String {
        val status = buildString {
            appendLine("=== DnmBeaconSimulator Status ===")
            appendLine("Total beacons: ${simulatedBeacons.size}")
            appendLine("RSSI update interval: ${rssiUpdateIntervalMs}ms")
            appendLine("Beacons:")
            simulatedBeacons.forEach { beacon ->
                val lastUpdate = lastRssiUpdateTimes[beacon.bluetoothAddress] ?: 0L
                val timeSinceUpdate = System.currentTimeMillis() - lastUpdate
                appendLine("  - ${beacon.bluetoothName} (${beacon.bluetoothAddress})")
                appendLine("    Current RSSI: ${beacon.rssi} dBm")
                appendLine("    Last updated: ${timeSinceUpdate}ms ago")
            }
        }
        Log.d(TAG, status)
        return status
    }
}
