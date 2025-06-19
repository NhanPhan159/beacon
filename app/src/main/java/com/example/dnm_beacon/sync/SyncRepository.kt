package com.example.dnm_beacon.sync

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.example.dnm_beacon.config.ApiConstants
import com.example.dnm_beacon.sync.database.AppConfig
import com.example.dnm_beacon.sync.database.SyncDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.internal.toLongOrDefault

class SyncRepository(
    private val context: Context,
    private val api: SyncApi
) {
    companion object {
        private const val TAG = "SyncRepository"
        private const val DATABASE_NAME = "dnm-beacon"
    }

    // Room database
    private val database = Room.databaseBuilder(
        context,
        SyncDatabase::class.java,
        DATABASE_NAME
    ).build()

    // Sync state
    private val _syncState = MutableStateFlow(SyncState.IDLE)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    /**
     * Perform sync - exactly like WatermelonDB's synchronize()
     */
    suspend fun synchronize(): Result<SyncResult> {
        return try {
            _syncState.value = SyncState.SYNCING
            Log.i(TAG, "Starting sync...")

            // Get last pulled timestamp from database
            val lastPulledAt = getLastPulledAt()
            Log.i(TAG, "Last pulled at: $lastPulledAt")

            val response = api.pullChanges(lastPulledAt, schemaVersion = 1, ApiConstants.API_TOKEN)

            if (!response.isSuccessful) {
                throw Exception("Sync failed: ${response.code()} ${response.message()}")
            }

            val syncResponse = response.body() ?: throw Exception("Empty sync response")
            
            // Apply changes to database
            applyChanges(syncResponse.changes)

            // Update last pulled timestamp
            setLastPulledAt(syncResponse.timestamp)

            _syncState.value = SyncState.COMPLETED

            Log.i(TAG, "Sync completed successfully at timestamp: ${syncResponse.timestamp}")

            Result.success(
                SyncResult(
                    success = true,
                    timestamp = syncResponse.timestamp,
                    changesApplied = countChanges(syncResponse.changes)
                )
            )

        } catch (e: Exception) {
            Log.e(TAG, "Sync failed", e)
            _syncState.value = SyncState.FAILED
            Result.failure(e)
        }
    }

    /**
     * Apply changes to local database
     */
    private suspend fun applyChanges(changes: SyncChanges) {
        Log.i(TAG, "Applying changes to local database...")

        // Apply peripherals changes
        changes.peripherals?.let { peripheralChanges ->
            if (peripheralChanges.created.isNotEmpty()) {
                database.peripheralDao().insertPeripherals(
                    peripheralChanges.created.map { it.toEntity() }
                )
                Log.d(TAG, "Created ${peripheralChanges.created.size} peripherals")
            }

            if (peripheralChanges.updated.isNotEmpty()) {
                database.peripheralDao().insertPeripherals(
                    peripheralChanges.updated.map { it.toEntity() }
                )
                Log.d(TAG, "Updated ${peripheralChanges.updated.size} peripherals")
            }

            if (peripheralChanges.deleted.isNotEmpty()) {
                database.peripheralDao().deletePeripherals(peripheralChanges.deleted)
                Log.d(TAG, "Deleted ${peripheralChanges.deleted.size} peripherals")
            }
        }

        // Apply artifacts changes
        changes.artifacts?.let { artifactChanges ->
            if (artifactChanges.created.isNotEmpty()) {
                database.artifactDao().insertArtifacts(
                    artifactChanges.created.map { it.toEntity() }
                )
                Log.d(TAG, "Created ${artifactChanges.created.size} artifacts")
            }

            if (artifactChanges.updated.isNotEmpty()) {
                database.artifactDao().insertArtifacts(
                    artifactChanges.updated.map { it.toEntity() }
                )
                Log.d(TAG, "Updated ${artifactChanges.updated.size} artifacts")
            }

            if (artifactChanges.deleted.isNotEmpty()) {
                database.artifactDao().deleteArtifacts(artifactChanges.deleted)
                Log.d(TAG, "Deleted ${artifactChanges.deleted.size} artifacts")
            }
        }

        // Apply sections changes
        changes.sections?.let { sectionChanges ->
            if (sectionChanges.created.isNotEmpty()) {
                database.sectionDao().insertSections(
                    sectionChanges.created.map { it.toEntity() }
                )
                Log.d(TAG, "Created ${sectionChanges.created.size} sections")
            }

            if (sectionChanges.updated.isNotEmpty()) {
                database.sectionDao().insertSections(
                    sectionChanges.updated.map { it.toEntity() }
                )
                Log.d(TAG, "Updated ${sectionChanges.updated.size} sections")
            }

            if (sectionChanges.deleted.isNotEmpty()) {
                database.sectionDao().deleteSections(sectionChanges.deleted)
                Log.d(TAG, "Deleted ${sectionChanges.deleted.size} sections")
            }
        }

        // Apply routes changes
        changes.routes?.let { routeChanges ->
            if (routeChanges.created.isNotEmpty()) {
                database.routeDao().insertRoutes(
                    routeChanges.created.map { it.toEntity() }
                )
                Log.d(TAG, "Created ${routeChanges.created.size} routes")
            }

            if (routeChanges.updated.isNotEmpty()) {
                database.routeDao().insertRoutes(
                    routeChanges.updated.map { it.toEntity() }
                )
                Log.d(TAG, "Updated ${routeChanges.updated.size} routes")
            }

            if (routeChanges.deleted.isNotEmpty()) {
                database.routeDao().deleteRoutes(routeChanges.deleted)
                Log.d(TAG, "Deleted ${routeChanges.deleted.size} routes")
            }
        }

        // Apply app config changes
        changes.appConfig?.let { configChanges ->
            if (configChanges.created.isNotEmpty()) {
                database.appConfigDao().setConfigs(
                    configChanges.created.map { it.toEntity() }
                )
                Log.d(TAG, "Created ${configChanges.created.size} app configs")
            }

            if (configChanges.updated.isNotEmpty()) {
                database.appConfigDao().setConfigs(
                    configChanges.updated.map { it.toEntity() }
                )
                Log.d(TAG, "Updated ${configChanges.updated.size} app configs")
            }

            if (configChanges.deleted.isNotEmpty()) {
                configChanges.deleted.forEach { configKey ->
                    database.appConfigDao().deleteConfig(configKey)
                }
                Log.d(TAG, "Deleted ${configChanges.deleted.size} app configs")
            }
        }
    }

    /**
     * Get last pulled timestamp from database
     * Always returns a Long (0 if not found or parse fails)
     */
    private suspend fun getLastPulledAt(): Long {
        val timestampStr = database.appConfigDao().getConfigValue(SyncDatabase.LAST_PULLED_AT_KEY)
        return timestampStr?.toLongOrNull() ?: 0L
    }

    /**
     * Save last pulled timestamp to database
     */
    private suspend fun setLastPulledAt(timestamp: Long) {
        database.appConfigDao().setConfig(
            AppConfig(
                key = SyncDatabase.LAST_PULLED_AT_KEY,
                value = timestamp.toString()
            )
        )
    }

    /**
     * Count total changes for reporting
     */
    private fun countChanges(changes: SyncChanges): Int {
        var count = 0
        changes.peripherals?.let { count += it.created.size + it.updated.size + it.deleted.size }
        changes.artifacts?.let { count += it.created.size + it.updated.size + it.deleted.size }
        changes.sections?.let { count += it.created.size + it.updated.size + it.deleted.size }
        changes.routes?.let { count += it.created.size + it.updated.size + it.deleted.size }
        changes.appConfig?.let { count += it.created.size + it.updated.size + it.deleted.size }
        return count
    }

    /**
     * Get all peripherals (for UI)
     */
    fun getAllPeripherals() = database.peripheralDao().getAllPeripherals()

    /**
     * Get peripheral by MAC address
     */
    suspend fun getPeripheralByMac(macAddress: String) = 
        database.peripheralDao().getPeripheralByMac(macAddress)

    /**
     * Get peripherals by floor
     */
    suspend fun getPeripheralsByFloor(floor: Int) = 
        database.peripheralDao().getPeripheralsByFloor(floor)

    /**
     * Get all sections
     */
    suspend fun getAllSections() = database.sectionDao().getAllSections()

    /**
     * Get sections by floor
     */
    suspend fun getSectionsByFloor(floor: Int) = 
        database.sectionDao().getSectionsByFloor(floor)

    /**
     * Get all routes
     */
    suspend fun getAllRoutes() = database.routeDao().getAllRoutes()

    /**
     * Get artifacts by peripheral ID
     */
    suspend fun getArtifactsByPeripheralId(peripheralId: String) = 
        database.artifactDao().getArtifactsByPeripheralId(peripheralId)

    /**
     * Get app config value
     */
    suspend fun getConfigValue(key: String) = 
        database.appConfigDao().getConfigValue(key)

    /**
     * Clear all data (for fresh sync)
     */
    suspend fun clearAllData() {
        database.peripheralDao().deleteAll()
        database.artifactDao().deleteAll()
        database.sectionDao().deleteAll()
        database.routeDao().deleteAll()
        // Don't clear app_config as it contains sync timestamp
    }
}

/**
 * Sync states
 */
enum class SyncState {
    IDLE,
    SYNCING,
    COMPLETED,
    FAILED
}

/**
 * Sync result
 */
data class SyncResult(
    val success: Boolean,
    val timestamp: Long,
    val changesApplied: Int
) 