package com.example.dnm_beacon.models

data class BeaconInfo(
    val name: String?,
    val macAddress: String,
    val rssi: Int,
    val id1: String?,
    val id2: String?,
    val id3: String?,
    val distance: Double,
    val txPower: Int
) 