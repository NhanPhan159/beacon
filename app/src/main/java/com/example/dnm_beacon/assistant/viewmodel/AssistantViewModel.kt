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

    /**
     * Load initial recommendations (client ID is already initialized globally)
     */
    fun initialize() {
        viewModelScope.launch {
            try {
                // Get the already initialized client ID from global manager
                val clientId = repository.getClientId()
                _currentClientId.value = clientId
                
                // Load initial recommendations
                val voiceCode = LanguageState.getCurrentAccentCode()
                repository.getInitialRecommendations(voiceCode)
                
                Log.d(TAG, "Assistant UI initialized with existing client ID: $clientId")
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
     * Send visited point for contextual recommendations
     */
    fun sendVisitedPoint(macAddress: String) {
        viewModelScope.launch {
            try {
                val voiceCode = LanguageState.getCurrentAccentCode()
                repository.sendVisitedPoint(macAddress, voiceCode)
                
                Log.d(TAG, "Visited point sent: $macAddress")
            } catch (e: Exception) {
                Log.e(TAG, "Error sending visited point", e)
            }
        }
    }

    /**
     * Refresh recommendations
     */
    fun refreshRecommendations() {
        viewModelScope.launch {
            try {
                val voiceCode = LanguageState.getCurrentAccentCode()
                repository.getInitialRecommendations(voiceCode)
                
                Log.d(TAG, "Recommendations refreshed")
            } catch (e: Exception) {
                Log.e(TAG, "Error refreshing recommendations", e)
            }
        }
    }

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