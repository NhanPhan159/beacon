package com.example.dnm_beacon.sync

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import com.example.dnm_beacon.config.ApiConstants
import com.example.dnm_beacon.models.TourRoute
import java.util.concurrent.TimeUnit

/**
 * ViewModel for sync functionality
 * Usage is exactly like WatermelonDB synchronize()
 */
class SyncViewModel(
    private val context: Context
) : ViewModel() {

    companion object {
        private const val TAG = "SyncViewModel"
    }

    // Simple in-memory caches to reduce database calls
    private var _cachedPeripherals: List<com.example.dnm_beacon.sync.database.Peripheral>? = null
    private var _cachedRoutes: List<com.example.dnm_beacon.sync.database.Route>? = null
    private var _cachedSections: List<com.example.dnm_beacon.sync.database.Section>? = null
    private var _lastCacheTime = 0L
    private val CACHE_DURATION = 30_000L // 30 seconds cache

    // Setup networking
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .connectTimeout(ApiConstants.CONNECTION_TIMEOUT, TimeUnit.SECONDS)
        .readTimeout(ApiConstants.READ_TIMEOUT, TimeUnit.SECONDS)
        .writeTimeout(ApiConstants.WRITE_TIMEOUT, TimeUnit.SECONDS)
        .build()

    private val api = Retrofit.Builder()
        .baseUrl(ApiConstants.SYNC_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SyncApi::class.java)

    private val syncRepository = SyncRepository(context, api)

    // Expose sync state to UI
    val syncState: StateFlow<SyncState> = syncRepository.syncState

    /**
     * Perform sync - exactly like WatermelonDB's synchronize()
     */
    fun synchronize() {
        viewModelScope.launch {
            try {
                Log.i(TAG, "Starting synchronization...")
                
                val result = syncRepository.synchronize()
                
                result.onSuccess { syncResult ->
                    Log.i(TAG, "Sync completed: ${syncResult.changesApplied} changes applied")
                    clearCache() // Clear cache after successful sync
                }
                
                result.onFailure { error ->
                    Log.e(TAG, "Sync failed", error)
                }
                
            } catch (e: Exception) {
                Log.e(TAG, "Error during sync", e)
            }
        }
    }

    /**
     * Get all peripherals for UI
     */
    suspend fun getAllPeripherals(): List<com.example.dnm_beacon.sync.database.Peripheral> {
        val currentTime = System.currentTimeMillis()
        if (_cachedPeripherals == null || (currentTime - _lastCacheTime) > CACHE_DURATION) {
            _cachedPeripherals = syncRepository.getAllPeripherals()
            _lastCacheTime = currentTime
        }
        return _cachedPeripherals!!
    }

    /**
     * Get peripheral by MAC address (for beacon matching)
     */
    suspend fun getPeripheralByMac(macAddress: String) = 
        syncRepository.getPeripheralByMac(macAddress)

    /**
     * Get peripherals by floor (for story list filtering)
     */
    suspend fun getPeripheralsByFloor(floor: Int): List<com.example.dnm_beacon.sync.database.Peripheral> {
        return syncRepository.getPeripheralsByFloor(floor)
    }

    /**
     * Get peripherals for a specific tour route
     */
    suspend fun getPeripheralsForRoute(route: TourRoute): List<com.example.dnm_beacon.sync.database.Peripheral> {
        val allPeripherals = getAllPeripherals()
        val peripheralMap = allPeripherals.associateBy { it.id }
        
        return route.destinations.mapNotNull { destination ->
            peripheralMap[destination.peripheralId]
        }
    }

    /**
     * Get all sections
     */
    suspend fun getAllSections(): List<com.example.dnm_beacon.sync.database.Section> {
        if (_cachedSections == null) {
            _cachedSections = syncRepository.getAllSections()
        }
        return _cachedSections!!
    }

    /**
     * Get sections by floor (for map display)
     */
    suspend fun getSectionsByFloor(floor: Int) = 
        syncRepository.getSectionsByFloor(floor)

    /**
     * Get all routes (for navigation)
     */
    suspend fun getAllRoutes(): List<com.example.dnm_beacon.sync.database.Route> {
        if (_cachedRoutes == null) {
            _cachedRoutes = syncRepository.getAllRoutes()
        }
        return _cachedRoutes!!
    }

    /**
     * Get artifacts for a peripheral (for content display)
     */
    suspend fun getArtifactsByPeripheralId(peripheralId: String) = 
        syncRepository.getArtifactsByPeripheralId(peripheralId)

    /**
     * Clear all data and perform fresh sync
     */
    fun performFreshSync() {
        viewModelScope.launch {
            try {
                Log.i(TAG, "Performing fresh sync...")
                syncRepository.clearAllData()
                synchronize()
            } catch (e: Exception) {
                Log.e(TAG, "Error during fresh sync", e)
            }
        }
    }

    // Clear cache when sync completes
    private fun clearCache() {
        _cachedPeripherals = null
        _cachedRoutes = null
        _cachedSections = null
        _lastCacheTime = 0L
    }
}
