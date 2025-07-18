package com.example.dnm_beacon.beacon

import com.example.dnm_beacon.beacon.config.BeaconAdjacency
import com.example.dnm_beacon.beacon.models.BeaconData

fun main() {
    // Helper to create a beacon
    fun beacon(id: String, rssi: Double, lastUpdated: Long = System.currentTimeMillis()): BeaconData {
        return BeaconData(id = id, name = id, filteredRssi = rssi, lastUpdated = lastUpdated)
    }

    val now = System.currentTimeMillis()
    val timeout = 10_000L

    // Simulate a set of beacons
    val beacons = listOf(
        beacon("E7:ED:5D:CE:14:7F", -60.0, now), // Not adjacent to any in test
        beacon("C4:16:BA:47:45:13", -50.0, now), // Adjacent to CB:DB:46:B0:8F:9D
        beacon("CB:DB:46:B0:8F:9D", -45.0, now), // Will be used as lastTopMac
        beacon("DF:63:BF:89:72:8B", -80.0, now), // Weak signal
        beacon("F6:49:8F:F3:3C:80", -55.0, now - timeout - 1000), // Expired
    )

    // Test 1: No previous top MAC (should select all recent beacons)
    println("\nTest 1: No previous top MAC (should select all recent beacons)")
    val result1 = applyAdjacencyFilterSim(beacons, null)
    println("Selected: ${result1.map { it.id }}")

    // Test 2: Previous top MAC with adjacent beacons present (CB:DB:46:B0:8F:9D)
    println("\nTest 2: Previous top MAC with adjacent beacons present (CB:DB:46:B0:8F:9D)")
    val result2 = applyAdjacencyFilterSim(beacons, "CB:DB:46:B0:8F:9D")
    println("Selected: ${result2.map { it.id }}")

    // Test 3: Previous top MAC with NO adjacent beacons present (use a MAC with no adjacents)
    println("\nTest 3: Previous top MAC with NO adjacent beacons present (ZZ:ZZ:ZZ:ZZ:ZZ:ZZ)")
    val result3 = applyAdjacencyFilterSim(beacons, "ZZ:ZZ:ZZ:ZZ:ZZ:ZZ")
    println("Selected: ${result3.map { it.id }}")

    // Test 4: Only self is present
    println("\nTest 4: Only self is present (CB:DB:46:B0:8F:9D)")
    val onlySelf = listOf(beacon("CB:DB:46:B0:8F:9D", -45.0, now))
    val result4 = applyAdjacencyFilterSim(onlySelf, "CB:DB:46:B0:8F:9D")
    println("Selected: ${result4.map { it.id }}")

    // Test 5: All beacons expired
    println("\nTest 5: All beacons expired")
    val expired = beacons.map { it.copy(lastUpdated = now - timeout - 1000) }
    val result5 = applyAdjacencyFilterSim(expired, "CB:DB:46:B0:8F:9D")
    println("Selected: ${result5.map { it.id }}")
}

/**
 * Standalone version of the adjacency filter logic for simulation/testing
 */
fun applyAdjacencyFilterSim(
    recentBeacons: List<BeaconData>,
    lastTopMac: String?
): List<BeaconData> {
    if (lastTopMac == null) {
        println("[Sim] No previous top MAC, using all ${recentBeacons.size} recent beacons")
        return recentBeacons
    }
    val adjacentBeacons = recentBeacons.filter { beacon ->
        val isAdjacent = BeaconAdjacency.areAdjacent(lastTopMac, beacon.id)
        val isSelf = beacon.id == lastTopMac
        val isValid = isAdjacent || isSelf
        if (isValid) {
            println("[Sim] Beacon ${beacon.id} is ${if (isSelf) "self" else "adjacent"} to last top MAC $lastTopMac")
        }
        isValid
    }
    println("[Sim] Found ${adjacentBeacons.size} adjacent beacons to last top MAC: $lastTopMac")
    if (adjacentBeacons.isNotEmpty()) {
        println("[Sim] Using adjacency filter: ${adjacentBeacons.size} adjacent beacons")
        return adjacentBeacons
    }
    println("[Sim] No adjacent beacons found, falling back to all ${recentBeacons.size} recent beacons")
    return recentBeacons
} 