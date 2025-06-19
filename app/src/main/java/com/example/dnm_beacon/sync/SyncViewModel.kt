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
    fun getAllPeripherals() = syncRepository.getAllPeripherals()

    /**
     * Get peripheral by MAC address (for beacon matching)
     */
    suspend fun getPeripheralByMac(macAddress: String) = 
        syncRepository.getPeripheralByMac(macAddress)

    /**
     * Get peripherals by floor (for story list filtering)
     */
    suspend fun getPeripheralsByFloor(floor: Int) = 
        syncRepository.getPeripheralsByFloor(floor)

    /**
     * Get all sections
     */
    suspend fun getAllSections() = syncRepository.getAllSections()

    /**
     * Get sections by floor (for map display)
     */
    suspend fun getSectionsByFloor(floor: Int) = 
        syncRepository.getSectionsByFloor(floor)

    /**
     * Get all routes (for navigation)
     */
    suspend fun getAllRoutes() = syncRepository.getAllRoutes()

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
}
