package com.example.dnm_beacon.beacon.config

/**
 * Beacon adjacency configuration for production environment
 * Maps each beacon MAC address to its adjacent beacon MAC addresses
 */
object BeaconAdjacency {
    
    // Production adjacency data
    private val PRODUCTION_ADJACENCY = mapOf(
        "E7:ED:5D:CE:14:7F" to listOf("C4:16:BA:47:45:13"),
        "C4:16:BA:47:45:13" to listOf("CB:DB:46:B0:8F:9D"),
        "CB:DB:46:B0:8F:9D" to listOf("C4:16:BA:47:45:13", "DF:63:BF:89:72:8B", "F6:49:8F:F3:3C:80"),
        "DF:63:BF:89:72:8B" to listOf("CB:DB:46:B0:8F:9D", "F6:49:8F:F3:3C:80"),
        "F6:49:8F:F3:3C:80" to listOf("DF:63:BF:89:72:8B", "F7:7F:0E:25:07:35", "F7:9A:D7:44:7E:65", "EB:34:84:61:BC:B3"),
        "F7:7F:0E:25:07:35" to listOf("F7:9A:D7:44:7E:65", "EB:34:84:61:BC:B3", "F6:49:8F:F3:3C:80"),
        "F7:9A:D7:44:7E:65" to listOf("F7:7F:0E:25:07:35", "F6:49:8F:F3:3C:80", "EB:34:84:61:BC:B3", "D2:6C:B2:4A:F7:BE"),
        "EB:34:84:61:BC:B3" to listOf("F7:9A:D7:44:7E:65", "D2:6C:B2:4A:F7:BE", "F7:7F:0E:25:07:35", "F6:49:8F:F3:3C:80"),
        "D2:6C:B2:4A:F7:BE" to listOf("F4:50:DA:3C:EE:88", "EB:34:84:61:BC:B3"),
        "F4:50:DA:3C:EE:88" to listOf("D2:6C:B2:4A:F7:BE", "DF:6C:08:F1:13:B1"),
        "DF:6C:08:F1:13:B1" to listOf("F4:50:DA:3C:EE:88", "F8:08:17:11:D7:10", "D7:9A:22:5C:3A:10"),
        "F8:08:17:11:D7:10" to listOf("DF:6C:08:F1:13:B1", "FF:8E:8E:93:19:04", "D7:9A:22:5C:3A:10"),
        "FF:8E:8E:93:19:04" to listOf("F8:08:17:11:D7:10", "D7:9A:22:5C:3A:10"),
        "D7:9A:22:5C:3A:10" to listOf("FF:8E:8E:93:19:04", "F8:08:17:11:D7:10", "D5:08:2D:80:99:26"),
        "D5:08:2D:80:99:26" to listOf("D7:9A:22:5C:3A:10", "F4:6F:1B:97:21:4E"),
        "F4:6F:1B:97:21:4E" to listOf("D5:08:2D:80:99:26", "D0:28:F6:74:D2:5F"),
        "D0:28:F6:74:D2:5F" to listOf("F0:C1:1D:C7:A0:08", "EB:B4:8D:11:06:8B"),
        "F0:C1:1D:C7:A0:08" to listOf("D0:28:F6:74:D2:5F", "EB:B4:8D:11:06:8B"),
        "EB:B4:8D:11:06:8B" to listOf("D0:28:F6:74:D2:5F", "E3:B6:7F:F0:6E:1F", "C5:1A:2A:7B:AA:CE"),
        "E3:B6:7F:F0:6E:1F" to listOf("D0:28:F6:74:D2:5F", "EB:B4:8D:11:06:8B", "C5:1A:2A:7B:AA:CE"),
        "C5:1A:2A:7B:AA:CE" to listOf("E3:B6:7F:F0:6E:1F", "F1:86:72:C8:CD:CF"),
        "F1:86:72:C8:CD:CF" to listOf("C5:1A:2A:7B:AA:CE", "C0:48:AB:C6:EE:C6", "EB:37:91:EF:D0:9A"),
        "C0:48:AB:C6:EE:C6" to listOf("F1:86:72:C8:CD:CF", "EB:37:91:EF:D0:9A"),
        "EB:37:91:EF:D0:9A" to listOf("C0:48:AB:C6:EE:C6", "F1:9C:21:73:0D:AD", "D1:61:54:FC:CD:FD"),
        "F1:9C:21:73:0D:AD" to listOf("D1:61:54:FC:CD:FD", "EB:37:91:EF:D0:9A", "CC:93:28:22:94:7E"),
        "D1:61:54:FC:CD:FD" to listOf("F1:9C:21:73:0D:AD", "CC:93:28:22:94:7E"),
        "CC:93:28:22:94:7E" to listOf("D1:61:54:FC:CD:FD", "D3:B3:C9:6F:75:8E", "ED:92:AE:34:EF:D1"),
        "D3:B3:C9:6F:75:8E" to listOf("CC:93:28:22:94:7E", "ED:92:AE:34:EF:D1", "C7:A0:23:64:78:2F", "E3:79:C9:8C:A1:F8", "CC:E5:1F:DC:74:22"),
        "ED:92:AE:34:EF:D1" to listOf("D6:6C:2F:6F:05:A1", "F9:1B:FD:20:49:43", "EB:12:34:64:5A:09", "C7:A0:23:64:78:2F"),
        "D6:6C:2F:6F:05:A1" to listOf("ED:92:AE:34:EF:D1", "F9:1B:FD:20:49:43"),
        "F9:1B:FD:20:49:43" to listOf("D6:6C:2F:6F:05:A1", "ED:92:AE:34:EF:D1", "EB:12:34:64:5A:09", "C7:A0:23:64:78:2F"),
        "EB:12:34:64:5A:09" to listOf("C7:A0:23:64:78:2F", "ED:92:AE:34:EF:D1"),
        "C7:A0:23:64:78:2F" to listOf("EB:12:34:64:5A:09", "ED:92:AE:34:EF:D1", "E3:79:C9:8C:A1:F8"),
        "E3:79:C9:8C:A1:F8" to listOf("C7:A0:23:64:78:2F", "CE:94:AE:9D:4A:78", "D4:A9:C0:81:37:2A"),
        "CE:94:AE:9D:4A:78" to listOf("E3:79:C9:8C:A1:F8", "F5:F5:86:69:95:A4"),
        "F5:F5:86:69:95:A4" to listOf("CE:94:AE:9D:4A:78", "E3:79:C9:8C:A1:F8"),
        "CC:E5:1F:DC:74:22" to listOf("E3:79:C9:8C:A1:F8", "C7:A0:23:64:78:2F", "EF:18:40:FC:0B:01", "E0:9B:BE:E9:3A:93"),
        "EF:18:40:FC:0B:01" to listOf("CC:E5:1F:DC:74:22"),
        "E0:9B:BE:E9:3A:93" to listOf("CC:E5:1F:DC:74:22", "C4:16:BA:47:45:13", "F4:5D:39:97:81:E2"),
        
        // Floor 2
        "F4:5D:39:97:81:E2" to listOf("E8:EB:7F:BB:70:E5", "E3:6D:9A:26:B4:9D", "F5:4F:BD:6E:68:0E", "E0:9B:BE:E9:3A:93"),
        "F5:4F:BD:6E:68:0E" to listOf("F4:5D:39:97:81:E2", "EC:2E:5F:C7:10:AC", "D2:F5:86:42:53:40", "E3:6D:9A:26:B4:9D"),
        "EC:2E:5F:C7:10:AC" to listOf("F5:4F:BD:6E:68:0E", "D2:F5:86:42:53:40", "D0:3F:9C:FB:58:F0", "EA:17:73:0F:0F:A0"),
        "EA:17:73:0F:0F:A0" to listOf("EC:2E:5F:C7:10:AC", "D0:3F:9C:FB:58:F0", "DB:73:B0:D8:94:AB"),
        "D0:3F:9C:FB:58:F0" to listOf("EA:17:73:0F:0F:A0", "EC:2E:5F:C7:10:AC", "DB:73:B0:D8:94:AB"),
        "DB:73:B0:D8:94:AB" to listOf("D0:3F:9C:FB:58:F0", "D2:F5:86:42:53:40", "FD:14:5D:D3:6F:3D"),
        "E3:6D:9A:26:B4:9D" to listOf("F4:5D:39:97:81:E2", "F5:4F:BD:6E:68:0E"),
        "E5:4E:4F:C0:AC:43" to listOf("E8:EB:7F:BB:70:E5", "E3:C3:09:40:FD:EC"),
        "E8:EB:7F:BB:70:E5" to listOf("F4:5D:39:97:81:E2", "E5:4E:4F:C0:AC:43", "E3:C3:09:40:FD:EC"),
        "E3:C3:09:40:FD:EC" to listOf("E5:4E:4F:C0:AC:43", "E8:EB:7F:BB:70:E5", "F8:9E:09:D6:66:31", "FC:6F:7B:9B:C3:93"),
        "F8:9E:09:D6:66:31" to listOf("E3:C3:09:40:FD:EC", "FC:6F:7B:9B:C3:93", "D9:39:2B:20:DF:EE", "E3:2B:19:48:C4:12"),
        "FC:6F:7B:9B:C3:93" to listOf("D9:39:2B:20:DF:EE", "F8:9E:09:D6:66:31", "E3:C3:09:40:FD:EC", "F9:56:60:D8:7A:F3"),
        "D9:39:2B:20:DF:EE" to listOf("F8:9E:09:D6:66:31", "FC:6F:7B:9B:C3:93", "E3:2B:19:48:C4:12", "F9:56:60:D8:7A:F3"),
        "F9:56:60:D8:7A:F3" to listOf("D9:39:2B:20:DF:EE", "FC:6F:7B:9B:C3:93", "FD:14:5D:D3:6F:3D", "C9:06:89:45:CB:2E"),
        "FD:14:5D:D3:6F:3D" to listOf("DB:73:B0:D8:94:AB", "F9:56:60:D8:7A:F3", "C9:06:89:45:CB:2E"),
        "C9:06:89:45:CB:2E" to listOf("FD:14:5D:D3:6F:3D", "F9:56:60:D8:7A:F3", "D9:39:2B:20:DF:EE", "E3:2B:19:48:C4:12"),
        "E3:2B:19:48:C4:12" to listOf("C9:06:89:45:CB:2E", "F8:9E:09:D6:66:31", "D9:39:2B:20:DF:EE")
    )
    
    // Staging adjacency data (simplified for testing)
    private val STAGING_ADJACENCY = mapOf(
        "E0:99:1C:7C:C4:2C" to listOf("DF:37:F1:78:7B:30", "E3:3A:AC:3B:1D:6C"),
        "DF:37:F1:78:7B:30" to listOf("E3:3A:AC:3B:1D:6C", "E0:99:1C:7C:C4:2C"),
        "E3:3A:AC:3B:1D:6C" to listOf("E0:99:1C:7C:C4:2C", "DF:37:F1:78:7B:30"),
    )
    
    /**
     * Get the adjacency map based on the current environment
     * @return Map of beacon MAC address to list of adjacent MAC addresses
     */
    fun getAdjacencyMap(): Map<String, List<String>> {
        return if (com.example.dnm_beacon.constants.AppConstants.isDev) {
            STAGING_ADJACENCY
        } else {
            PRODUCTION_ADJACENCY
        }
    }
    
    /**
     * Check if two beacons are adjacent
     * @param beaconMac The MAC address of the first beacon
     * @param adjacentMac The MAC address to check for adjacency
     * @return True if the beacons are adjacent
     */
    fun areAdjacent(beaconMac: String, adjacentMac: String): Boolean {
        val adjacencyMap = getAdjacencyMap()
        return adjacencyMap[beaconMac]?.contains(adjacentMac) == true
    }
    
    /**
     * Get all adjacent beacons for a given beacon
     * @param beaconMac The MAC address of the beacon
     * @return List of adjacent MAC addresses, or empty list if not found
     */
    fun getAdjacentBeacons(beaconMac: String): List<String> {
        val adjacencyMap = getAdjacencyMap()
        return adjacencyMap[beaconMac] ?: emptyList()
    }
} 