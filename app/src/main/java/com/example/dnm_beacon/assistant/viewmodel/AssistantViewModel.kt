package com.example.dnm_beacon.assistant.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dnm_beacon.assistant.api.AssistantApi
import com.example.dnm_beacon.assistant.models.MessageEntity
import com.example.dnm_beacon.assistant.repository.AssistantRepository
import com.example.dnm_beacon.config.ApiConstants
import com.example.dnm_beacon.state.LanguageState
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class AssistantViewModel(
    private val context: Context
) : ViewModel() {

    companion object {
        private const val TAG = "AssistantViewModel"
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
        .baseUrl(ApiConstants.CHATBOT_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(AssistantApi::class.java)

    private val repository = AssistantRepository(context, api)

    // Expose repository state
    val messages: StateFlow<List<MessageEntity>> = repository.messages
    val recommendations: StateFlow<List<String>> = repository.recommendations
    val isLoading: StateFlow<Boolean> = repository.isLoading
    val error: StateFlow<String?> = repository.error

    // Local state for UI
    private val _isGettingResponse = MutableStateFlow(false)
    val isGettingResponse: StateFlow<Boolean> = _isGettingResponse.asStateFlow()

    private val _currentClientId = MutableStateFlow("")
    val currentClientId: StateFlow<String> = _currentClientId.asStateFlow()
    
    private val _currentBeaconId = MutableStateFlow<String?>(null)
    val currentBeaconId: StateFlow<String?> = _currentBeaconId.asStateFlow()
    
    private val _currentBeaconMacAddress = MutableStateFlow<String?>(null)
    val currentBeaconMacAddress: StateFlow<String?> = _currentBeaconMacAddress.asStateFlow()

    /**
     * Initialize assistant (client ID is already initialized globally)
     */
    fun initialize() {
        viewModelScope.launch {
            try {
                // Get the already initialized client ID from global manager
                val clientId = repository.getClientId()
                _currentClientId.value = clientId
                
                Log.d(TAG, "Assistant UI initialized with existing client ID: $clientId")
                // Note: Suggestions will be fetched when beacon is detected
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing assistant UI", e)
            }
        }
    }

    /**
     * Send a message to the AI assistant
     */
    fun sendMessage(message: String) {
        if (message.isBlank()) return
        
        viewModelScope.launch {
            try {
                _isGettingResponse.value = true
                repository.clearError()
                
                val voiceCode = LanguageState.getCurrentAccentCode()
                repository.sendMessage(message, voiceCode)
                
                Log.d(TAG, "Message sent successfully: $message")
            } catch (e: Exception) {
                Log.e(TAG, "Error sending message", e)
            } finally {
                _isGettingResponse.value = false
            }
        }
    }

    /**
     * Send a recommendation as a message
     */
    fun sendRecommendation(recommendation: String) {
        sendMessage(recommendation)
    }

    /**
     * Fetch suggestions for a specific beacon
     * Only fetches new suggestions if beacon has changed
     */
    fun fetchSuggestionsForBeacon(beaconId: String, beaconMacAddress: String) {
        viewModelScope.launch {
            try {
                // Only fetch new suggestions if beacon has changed
                if (_currentBeaconId.value != beaconId) {
                    _currentBeaconId.value = beaconId
                    
                    val voiceCode = LanguageState.getCurrentAccentCode()
                    repository.getBeaconRecommendations(beaconId, beaconMacAddress, voiceCode)
                    
                    Log.d(TAG, "Fetched suggestions for beacon (beacon changed): $beaconId")
                } else {
                    Log.d(TAG, "Beacon unchanged, keeping current suggestions: $beaconId")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching suggestions for beacon", e)
            }
        }
    }
    
    /**
     * Send visited point for contextual recommendations (legacy method)
     * Only fetches new suggestions if beacon has changed
     */
    fun sendVisitedPoint(macAddress: String) {
        viewModelScope.launch {
            try {
                // Only fetch new suggestions if beacon has changed
                if (_currentBeaconId.value != macAddress) {
                    _currentBeaconId.value = macAddress
                    
                    val voiceCode = LanguageState.getCurrentAccentCode()
                    repository.sendVisitedPoint(macAddress, voiceCode)
                    
                    Log.d(TAG, "Visited point sent (beacon changed): $macAddress")
                } else {
                    Log.d(TAG, "Beacon unchanged, keeping current suggestions: $macAddress")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error sending visited point", e)
            }
        }
    }

    /**
     * Refresh recommendations for current beacon
     */
    // fun refreshRecommendations() {
    //     viewModelScope.launch {
    //         try {
    //             val currentBeacon = _currentBeaconId.value
    //             val currentBeaconMacAddress = _currentBeaconMacAddress.value
    //             if (currentBeacon != null && currentBeaconMacAddress != null) {
    //                 val voiceCode = LanguageState.getCurrentAccentCode()
    //                 repository.getBeaconRecommendations(currentBeacon, currentBeaconMacAddress, voiceCode)
    //                 Log.d(TAG, "Recommendations refreshed for beacon: $currentBeacon")
    //             } else {
    //                 Log.d(TAG, "No current beacon, cannot refresh recommendations")
    //             }
    //         } catch (e: Exception) {
    //             Log.e(TAG, "Error refreshing recommendations", e)
    //         }
    //     }
    // }

    /**
     * Clear all messages
     */
    fun clearMessages() {
        repository.clearMessages()
    }

    /**
     * Clear error
     */
    fun clearError() {
        repository.clearError()
    }

    /**
     * Get current voice code
     */
    fun getCurrentVoiceCode(): String {
        return LanguageState.getCurrentAccentCode()
    }

    /**
     * Check if Vietnamese is selected
     */
    fun isVietnameseSelected(): Boolean {
        return LanguageState.isVietnameseSelected()
    }
    
    /**
     * Get current beacon ID
     */
    fun getCurrentBeaconId(): String? {
        return _currentBeaconId.value
    }
    
    /**
     * Get current beacon MAC address
     */
    fun getCurrentBeaconMacAddress(): String? {
        return _currentBeaconMacAddress.value
    }
    
    /**
     * Clear current beacon (useful when no beacons are detected)
     */
    fun clearCurrentBeacon() {
        _currentBeaconId.value = null
        _currentBeaconMacAddress.value = null
        // Also clear recommendations when no beacon is detected
        repository.clearRecommendations()
        Log.d(TAG, "Current beacon and recommendations cleared")
    }
    
    /**
     * Test dummy response (for development)
     */
    fun testDummyResponse() {
        viewModelScope.launch {
            try {
                _isGettingResponse.value = true
                repository.clearError()
                
                val voiceCode = LanguageState.getCurrentAccentCode()
                repository.sendMessage("giới thiệu về bảo tàng đà nẵng", voiceCode)
                
                Log.d(TAG, "Dummy response test completed")
            } catch (e: Exception) {
                Log.e(TAG, "Error testing dummy response", e)
            } finally {
                _isGettingResponse.value = false
            }
        }
    }
} 