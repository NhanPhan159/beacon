package com.example.dnm_beacon.sync

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dnm_beacon.config.ApiConstants
import com.example.dnm_beacon.models.TourRoute
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/** ViewModel for sync functionality Usage is exactly like WatermelonDB synchronize() */
class SyncViewModel(private val context: Context, private val isSyncFile: Boolean = true) :
        ViewModel() {

    companion object {
        private const val TAG = "SyncViewModel"
    }

    // Enhanced caching system for map performance
    private var _cachedPeripherals: List<com.example.dnm_beacon.sync.database.Peripheral>? = null
    private var _cachedRoutes: List<com.example.dnm_beacon.sync.database.Route>? = null
    private var _cachedSections: List<com.example.dnm_beacon.sync.database.Section>? = null
    private var _lastCacheTime = 0L
    private val CACHE_DURATION = 30_000L // 30 seconds cache

    // NEW: Localized data caches for ultra-fast access
    private val _localizedPeripheralCache =
            mutableMapOf<
                    String, List<com.example.dnm_beacon.sync.database.PeripheralLocalization>>()
    private val _floorPeripheralsCache =
            mutableMapOf<
                    String, List<com.example.dnm_beacon.sync.database.PeripheralLocalization>>()
    private var _isPreloading = false

    // NEW: Optimized floor lookup cache
    private var _peripheralFloorCache: Map<String, Int>? = null
    private var _sectionFloorCache: Map<String, Int>? = null

    // Setup networking
    private val okHttpClient =
            OkHttpClient.Builder()
                    .addInterceptor(
                            HttpLoggingInterceptor().apply {
                                level = HttpLoggingInterceptor.Level.BODY
                            }
                    )
                    .connectTimeout(ApiConstants.CONNECTION_TIMEOUT, TimeUnit.SECONDS)
                    .readTimeout(ApiConstants.READ_TIMEOUT, TimeUnit.SECONDS)
                    .writeTimeout(ApiConstants.WRITE_TIMEOUT, TimeUnit.SECONDS)
                    .build()

    private val api =
            Retrofit.Builder()
                    .baseUrl(ApiConstants.SYNC_BASE_URL)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build()
                    .create(SyncApi::class.java)

    private val syncRepository = SyncRepository(context, api, isSyncFile)

    // Expose sync state to UI
    val syncState: StateFlow<SyncState> = syncRepository.syncState

    // Expose sync progress and message to UI
    val syncProgress: StateFlow<Float> = syncRepository.syncProgress
    val syncMessage: StateFlow<String> = syncRepository.syncMessage

    /** Pre-load essential data for map performance (call when app starts) */
    fun preloadEssentialData() {
        if (_isPreloading) {
            Log.d(TAG, "Preloading already in progress, skipping")
            return
        }

        _isPreloading = true
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Log.i(TAG, "Preloading essential data for map performance...")

                // Preload all data in parallel
                val peripheralsDeferred = async { getAllPeripherals() }
                val sectionsDeferred = async { getAllSections() }
                val routesDeferred = async { getAllRoutes() }

                // Wait for all to complete
                peripheralsDeferred.await()
                sectionsDeferred.await()
                routesDeferred.await()

                // Build floor cache for fast lookups
                buildFloorCache()
                
                // Also preload common language data
                val commonLanguages = listOf("en", "vi", "vi-north", "vi-south")
                commonLanguages.forEach { langCode ->
                    try {
                        launch { getAllLocalizedPeripherals(langCode) }
                        launch { getAllLocalizedSections(langCode) }
                    } catch (e: Exception) {
                        Log.w(TAG, "Error preloading data for language $langCode: ${e.message}")
                    }
                }

                Log.i(TAG, "Essential data preloading completed successfully")
            } catch (e: Exception) {
                Log.e(TAG, "Error during essential data preloading", e)
            } finally {
                _isPreloading = false
            }
        }
    }
    
    /** Initialize for immediate navigation - call this as soon as possible */
    fun initializeForNavigation() {
        // Start preloading immediately in background
        preloadEssentialData()
        
        // Also preload floor cache
        preloadFloorCache()
    }

    /** Preload floor cache for ultra-fast floor lookups */
    fun preloadFloorCache() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Log.i(TAG, "Preloading floor cache...")
                buildFloorCache()
                Log.i(TAG, "Floor cache preloading completed")
            } catch (e: Exception) {
                Log.e(TAG, "Error during floor cache preloading", e)
            }
        }
    }

    /** Perform sync - exactly like WatermelonDB's synchronize() */
    fun synchronize() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                Log.i(TAG, "Starting synchronization...")

                val result = syncRepository.synchronize()

                result.onSuccess { syncResult ->
                    Log.i(TAG, "Sync completed: ${syncResult.changesApplied} changes applied")
                    clearCache() // Clear cache after successful sync
                }

                result.onFailure { error -> Log.e(TAG, "Sync failed", error) }
            } catch (e: Exception) {
                Log.e(TAG, "Error during sync", e)
            }
        }
    }

    /** Get all peripherals for UI - with enhanced caching (LEGACY METHOD) */
    suspend fun getAllPeripherals(): List<com.example.dnm_beacon.sync.database.Peripheral> =
            withContext(Dispatchers.IO) {
                val currentTime = System.currentTimeMillis()
                if (_cachedPeripherals == null || (currentTime - _lastCacheTime) > CACHE_DURATION) {
                    _cachedPeripherals = syncRepository.getAllPeripherals()
                    _lastCacheTime = currentTime
                    Log.d(TAG, "Loaded ${_cachedPeripherals?.size} peripherals from database")
                }
                return@withContext _cachedPeripherals!!
            }

    /** NEW: Get localized peripherals - SUPER FAST, NO JSON PARSING! */
    suspend fun getAllLocalizedPeripherals(
            languageCode: String
    ): List<com.example.dnm_beacon.sync.database.PeripheralLocalization> =
            withContext(Dispatchers.IO) {
                // Check cache first
                _localizedPeripheralCache[languageCode]?.let { cached ->
                    Log.d(
                            TAG,
                            "Using cached localized peripherals for $languageCode (${cached.size} items)"
                    )
                    return@withContext cached
                }

                // Load from database and cache
                val localizedPeripherals = syncRepository.getAllLocalizedPeripherals(languageCode)

                _localizedPeripheralCache[languageCode] = localizedPeripherals
                Log.d(
                        TAG,
                        "Loaded ${localizedPeripherals.size} localized peripherals for $languageCode from database"
                )

                return@withContext localizedPeripherals
            }

    /** Get peripheral by MAC address (for beacon matching) */
    suspend fun getPeripheralByMac(macAddress: String) =
            withContext(Dispatchers.IO) { syncRepository.getPeripheralByMac(macAddress) }

    /** Get peripherals by floor - with floor-specific caching (LEGACY METHOD) */
    suspend fun getPeripheralsByFloor(
            floor: Int
    ): List<com.example.dnm_beacon.sync.database.Peripheral> =
            withContext(Dispatchers.IO) {
                // Legacy implementation - still needed for non-UI purposes
                return@withContext syncRepository.getPeripheralsByFloor(floor)
            }

    /**
     * NEW: Get localized peripherals by floor - BLAZING FAST! Supports full language codes
     * including Vietnamese accents (vi-south, vi-north, etc.)
     */
    suspend fun getLocalizedPeripheralsByFloor(
            floor: Int,
            languageCode: String
    ): List<com.example.dnm_beacon.sync.database.PeripheralLocalization> =
            withContext(Dispatchers.IO) {
                val cacheKey = "${floor}_${languageCode}"

                // Check floor-specific cache first
                _floorPeripheralsCache[cacheKey]?.let { cached ->
                    Log.d(
                            TAG,
                            "Using cached localized peripherals for floor $floor, lang $languageCode (${cached.size} items)"
                    )
                    return@withContext cached
                }

                // Load from database and cache
                val localizedPeripherals =
                        syncRepository.getLocalizedPeripheralsByFloor(floor, languageCode)
                _floorPeripheralsCache[cacheKey] = localizedPeripherals
                Log.d(
                        TAG,
                        "Loaded ${localizedPeripherals.size} localized peripherals for floor $floor, lang $languageCode from database"
                )

                return@withContext localizedPeripherals
            }

    suspend fun getLocalizedPeripheralById(
            peripheralId: String,
            languageCode: String
    ): com.example.dnm_beacon.sync.database.PeripheralLocalization? =
            withContext(Dispatchers.IO) {
                // Try cache first (if all for this language are cached)
                _localizedPeripheralCache[languageCode]?.let { cachedList ->
                    return@withContext cachedList.find { it.peripheralId == peripheralId }
                }
                // Otherwise, fetch from repository (DB)
                return@withContext syncRepository.getLocalizedPeripheralById(
                        peripheralId,
                        languageCode
                )
            }

    /** Get peripherals for a specific tour route - optimized for background processing */
    suspend fun getPeripheralsForRoute(
            route: TourRoute
    ): List<com.example.dnm_beacon.sync.database.Peripheral> =
            withContext(Dispatchers.IO) {
                val allPeripherals = getAllPeripherals()
                val peripheralMap = allPeripherals.associateBy { it.id }

                return@withContext route.destinations.mapNotNull { destination ->
                    peripheralMap[destination.peripheralId]
                }
            }

    /** NEW: Get localized peripherals for a tour route - SUPER FAST! */
    suspend fun getLocalizedPeripheralsForRoute(
            route: TourRoute,
            languageCode: String
    ): List<com.example.dnm_beacon.sync.database.PeripheralLocalization> =
            withContext(Dispatchers.IO) {
                val allLocalizedPeripherals = getAllLocalizedPeripherals(languageCode)
                val peripheralMap = allLocalizedPeripherals.associateBy { it.peripheralId }

                return@withContext route.destinations.mapNotNull { destination ->
                    peripheralMap[destination.peripheralId]
                }
            }

    /** Get all sections - with caching */
    suspend fun getAllSections(): List<com.example.dnm_beacon.sync.database.Section> =
            withContext(Dispatchers.IO) {
                if (_cachedSections == null) {
                    _cachedSections = syncRepository.getAllSections()
                    Log.d(TAG, "Loaded ${_cachedSections?.size} sections from database")
                }
                return@withContext _cachedSections!!
            }

    /** Get sections by floor (for map display) */
    suspend fun getSectionsByFloor(floor: Int) =
            withContext(Dispatchers.IO) { syncRepository.getSectionsByFloor(floor) }

    /** NEW: Get localized sections by floor */
    suspend fun getLocalizedSectionsByFloor(floor: Int, languageCode: String) =
            withContext(Dispatchers.IO) {
                syncRepository.getLocalizedSectionsByFloor(floor, languageCode)
            }

    suspend fun getAllLocalizedSections(languageCode: String) =
            withContext(Dispatchers.IO) { syncRepository.getAllLocalizedSections(languageCode) }

    /** Get all routes - with caching */
    suspend fun getAllRoutes(): List<com.example.dnm_beacon.sync.database.Route> =
            withContext(Dispatchers.IO) {
                if (_cachedRoutes == null) {
                    _cachedRoutes = syncRepository.getAllRoutes()
                    Log.d(TAG, "Loaded ${_cachedRoutes?.size} routes from database")
                }
                return@withContext _cachedRoutes!!
            }

    /** Get all artifacts - with caching */
    suspend fun getAllArtifacts(): List<com.example.dnm_beacon.sync.database.Artifact> =
            withContext(Dispatchers.IO) { syncRepository.getAllArtifacts() }

    /** Get artifacts for a peripheral (for content display) */
    suspend fun getArtifactsByPeripheralId(peripheralId: String) =
            withContext(Dispatchers.IO) { syncRepository.getArtifactsByPeripheralId(peripheralId) }

    /** NEW: Get localized artifacts */
    suspend fun getLocalizedArtifacts(languageCode: String) =
            withContext(Dispatchers.IO) { syncRepository.getLocalizedArtifacts(languageCode) }

    /** Get localized artifacts for a peripheral */
    suspend fun getLocalizedArtifactsByPeripheralId(peripheralId: String, languageCode: String) =
            withContext(Dispatchers.IO) {
                syncRepository.getAllLocalizedArtifactsByPeripheralId(peripheralId, languageCode)
            }

    /** Clear all data and perform fresh sync */
    fun performFreshSync() {
        viewModelScope.launch(Dispatchers.IO) {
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
        _localizedPeripheralCache.clear()
        _floorPeripheralsCache.clear()
        _peripheralFloorCache = null
        _sectionFloorCache = null
        _lastCacheTime = 0L
        Log.d(TAG, "All caches cleared")
    }

    /** Manually clear cache (for testing or memory management) */
    fun clearAllCaches() {
        clearCache()
    }

    suspend fun clearAllData() {
        withContext(Dispatchers.IO) {
            syncRepository.clearAllData()
            //            clearCache() // Clear cache after data deletion
            Log.d(TAG, "All data cleared from database")
        }
        //        viewModelScope.launch(Dispatchers.IO) {
        //            try {
        //                Log.i(TAG, "Performing fresh sync...")
        //                syncRepository.clearAllData()
        //                synchronize()
        //            } catch (e: Exception) {
        //                Log.e(TAG, "Error during fresh sync", e)
        //            }
        //        }
    }

    /** Get floor for a peripheral by looking up its section - OPTIMIZED with caching */
    suspend fun getFloorForPeripheral(peripheralId: String): Int? =
            withContext(Dispatchers.IO) {
                try {
                    // Check cache first
                    _peripheralFloorCache?.let { cache ->
                        cache[peripheralId]?.let { floor ->
                            Log.d(TAG, "Cache hit: Found floor $floor for peripheral $peripheralId")
                            return@withContext floor
                        }
                    }

                    // Build cache if not available
                    buildFloorCache()

                    // Check cache again after building
                    _peripheralFloorCache?.let { cache ->
                        cache[peripheralId]?.let { floor ->
                            Log.d(
                                    TAG,
                                    "Found floor $floor for peripheral $peripheralId (after cache build)"
                            )
                            return@withContext floor
                        }
                    }

                    Log.w(TAG, "Peripheral not found in floor cache: $peripheralId")
                    return@withContext null
                } catch (e: Exception) {
                    Log.e(TAG, "Error getting floor for peripheral $peripheralId", e)
                    return@withContext null
                }
            }

    /** Build optimized floor lookup cache */
    private suspend fun buildFloorCache() {
        if (_peripheralFloorCache != null && _sectionFloorCache != null) {
            return // Cache already built
        }

        try {
            // Get all peripherals and sections in parallel
            val allPeripherals = getAllPeripherals()
            val allSections = getAllSections()

            // Build section-to-floor cache
            _sectionFloorCache = allSections.associateBy({ it.id }, { it.floor })

            // Build peripheral-to-floor cache
            _peripheralFloorCache =
                    allPeripherals
                            .mapNotNull { peripheral ->
                                val floor = _sectionFloorCache?.get(peripheral.sectionId)
                                if (floor != null) {
                                    peripheral.id to floor
                                } else {
                                    Log.w(
                                            TAG,
                                            "No floor found for peripheral ${peripheral.id} (section: ${peripheral.sectionId})"
                                    )
                                    null
                                }
                            }
                            .toMap()

            Log.d(
                    TAG,
                    "Built floor cache: ${_peripheralFloorCache?.size} peripherals mapped to floors"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error building floor cache", e)
            _peripheralFloorCache = null
            _sectionFloorCache = null
        }
    }
}
