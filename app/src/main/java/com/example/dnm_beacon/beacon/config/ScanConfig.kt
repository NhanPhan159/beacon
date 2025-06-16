package com.example.dnm_beacon.beacon.config

data class ScanConfig(
    val expSmoothing: Double = 0.4,
    val rssiHistorySize: Int = 1,
    val updateInterval: Long = 1000L
) {
    companion object {
        fun default() = ScanConfig()
    }
} 