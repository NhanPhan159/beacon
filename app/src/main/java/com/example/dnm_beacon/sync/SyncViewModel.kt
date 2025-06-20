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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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

    // Enhanced caching system for map performance
    private var _cachedPeripherals: List<com.example.dnm_beacon.sync.database.Peripheral>? = null
    private var _cachedRoutes: List<com.example.dnm_beacon.sync.database.Route>? = null
    private var _cachedSections: List<com.example.dnm_beacon.sync.database.Section>? = null
    private var _lastCacheTime = 0L
    private val CACHE_DURATION = 30_000L // 30 seconds cache
    
    // Map-specific caches for better performance
    private val _floorPeripheralsCache = mutableMapOf<Int, List<com.example.dnm_beacon.sync.database.Peripheral>>()
    private var _isPreloading = false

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
     * Pre-load essential data for map performance (call when app starts)
     */
    fun preloadMapData() {
        if (_isPreloading) return
        
        viewModelScope.launch(Dispatchers.IO) {
            try {
                _isPreloading = true
                Log.i(TAG, "Pre-loading map data...")
                
                // Pre-load all peripherals
                getAllPeripherals()
                
                // Pre-load peripherals for common floors
                listOf(1, 2, 3).forEach { floor ->
                    getPeripheralsByFloor(floor)
                }
                
                Log.i(TAG, "Map data pre-loading completed")
            } catch (e: Exception) {
                Log.e(TAG, "Error pre-loading map data", e)
            } finally {
                _isPreloading = false
            }
        }
    }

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
     * Get all peripherals for UI - with enhanced caching
     */
    suspend fun getAllPeripherals(): List<com.example.dnm_beacon.sync.database.Peripheral> = withContext(Dispatchers.IO) {
        val currentTime = System.currentTimeMillis()
        if (_cachedPeripherals == null || (currentTime - _lastCacheTime) > CACHE_DURATION) {
            _cachedPeripherals = syncRepository.getAllPeripherals()
            _lastCacheTime = currentTime
            Log.d(TAG, "Loaded ${_cachedPeripherals?.size} peripherals from database")
        }
        return@withContext _cachedPeripherals!!
    }

    /**
     * Get peripheral by MAC address (for beacon matching)
     */
    suspend fun getPeripheralByMac(macAddress: String) = withContext(Dispatchers.IO) {
        syncRepository.getPeripheralByMac(macAddress)
    }

    /**
     * Get peripherals by floor - with floor-specific caching
     */
    suspend fun getPeripheralsByFloor(floor: Int): List<com.example.dnm_beacon.sync.database.Peripheral> = withContext(Dispatchers.IO) {
        // Check floor-specific cache first
        _floorPeripheralsCache[floor]?.let { cached ->
            Log.d(TAG, "Using cached peripherals for floor $floor (${cached.size} items)")
            return@withContext cached
        }
        
        // Load from database and cache
        val peripherals = syncRepository.getPeripheralsByFloor(floor)
        _floorPeripheralsCache[floor] = peripherals
        Log.d(TAG, "Loaded ${peripherals.size} peripherals for floor $floor from database")
        
        return@withContext peripherals
    }

    /**
     * Get peripherals for a specific tour route - optimized for background processing
     */
    suspend fun getPeripheralsForRoute(route: TourRoute): List<com.example.dnm_beacon.sync.database.Peripheral> = withContext(Dispatchers.IO) {
        val allPeripherals = getAllPeripherals()
        val peripheralMap = allPeripherals.associateBy { it.id }
        
        return@withContext route.destinations.mapNotNull { destination ->
            peripheralMap[destination.peripheralId]
        }
    }

    /**
     * Get all sections - with caching
     */
    suspend fun getAllSections(): List<com.example.dnm_beacon.sync.database.Section> = withContext(Dispatchers.IO) {
        if (_cachedSections == null) {
            _cachedSections = syncRepository.getAllSections()
            Log.d(TAG, "Loaded ${_cachedSections?.size} sections from database")
        }
        return@withContext _cachedSections!!
    }

    /**
     * Get sections by floor (for map display)
     */
    suspend fun getSectionsByFloor(floor: Int) = withContext(Dispatchers.IO) {
        syncRepository.getSectionsByFloor(floor)
    }

    /**
     * Get all routes - with caching
     */
    suspend fun getAllRoutes(): List<com.example.dnm_beacon.sync.database.Route> = withContext(Dispatchers.IO) {
        if (_cachedRoutes == null) {
            _cachedRoutes = syncRepository.getAllRoutes()
            Log.d(TAG, "Loaded ${_cachedRoutes?.size} routes from database")
        }
        return@withContext _cachedRoutes!!
    }

    /**
     * Get artifacts for a peripheral (for content display)
     */
    suspend fun getArtifactsByPeripheralId(peripheralId: String) = withContext(Dispatchers.IO) {
        syncRepository.getArtifactsByPeripheralId(peripheralId)
    }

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

    // Enhanced cache clearing
    private fun clearCache() {
        _cachedPeripherals = null
        _cachedRoutes = null
        _cachedSections = null
        _floorPeripheralsCache.clear()
        _lastCacheTime = 0L
        Log.d(TAG, "All caches cleared")
    }
    
    /**
     * Manually clear cache (for testing or memory management)
     */
    fun clearAllCaches() {
        clearCache()
    }
}
