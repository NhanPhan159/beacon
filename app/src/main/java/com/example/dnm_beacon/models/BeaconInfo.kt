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

// Tour-related data models
data class RouteDestination(
    val peripheral_id: String,
    val beaconMacAddr: String,
    val steps: List<RouteStep> = emptyList()
) {
    // Helper property for backward compatibility
    val peripheralId: String get() = peripheral_id
}

data class RouteStep(
    val x: Double,
    val y: Double,
    val floor: Int = 0
)

data class TourRoute(
    val id: String,
    val name: String,
    val destinations: List<RouteDestination>,
    val totalSteps: Int
) {
    companion object {
        fun fromDbRoute(
            route: com.example.dnm_beacon.sync.database.Route,
            gson: com.google.gson.Gson = com.google.gson.Gson()
        ): TourRoute {
            val destinationsJson = route.destinations
            println("DEBUG: Parsing route ${route.name} with destinations JSON: $destinationsJson")
            
            val destinationsList = try {
                // Parse as the actual JSON structure from database
                val type = object : com.google.gson.reflect.TypeToken<List<RouteDestination>>() {}.type
                val parsed = gson.fromJson<List<RouteDestination>>(destinationsJson, type)
                if (parsed != null && parsed.isNotEmpty()) {
                    println("DEBUG: Successfully parsed ${parsed.size} destinations")
                    parsed
                } else {
                    println("DEBUG: Parsed destinations was null or empty")
                    emptyList()
                }
            } catch (e: Exception) {
                println("DEBUG: Failed to parse destinations: ${e.message}")
                emptyList()
            }
            
            return TourRoute(
                id = route.id,
                name = route.name,
                destinations = destinationsList,
                totalSteps = destinationsList.size
            )
        }
    }
}

data class TourProgress(
    val routeId: String,
    val currentStepIndex: Int = 0,
    val completedSteps: Set<Int> = emptySet(),
    val isActive: Boolean = false
) {
    val progressPercentage: Float
        get() = if (completedSteps.isEmpty()) 0f 
                else completedSteps.size.toFloat() / (currentStepIndex + completedSteps.size).toFloat()
} 