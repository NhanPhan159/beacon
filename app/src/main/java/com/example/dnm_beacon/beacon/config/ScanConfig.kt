package com.example.dnm_beacon.beacon.config

data class ScanConfig(
    val expSmoothing: Double = 0.4,
    val rssiHistorySize: Int = 1,
    val updateInterval: Long = 1000L,
    val rssiSmoothingFactor: Double = 0.7,
    val defaultTxPower: Int = -59  // Default txPower for iBeacons, can be overridden
) {
    companion object {
        fun default() = ScanConfig()
    }
} 