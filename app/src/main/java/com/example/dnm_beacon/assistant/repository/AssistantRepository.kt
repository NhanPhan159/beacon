package com.example.dnm_beacon.assistant.repository

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.dnm_beacon.assistant.api.AssistantApi
import com.example.dnm_beacon.assistant.models.*
import com.example.dnm_beacon.config.ApiConstants
import com.example.dnm_beacon.utils.DummyData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

class AssistantRepository(
    private val context: Context,
    private val api: AssistantApi
) {
    companion object {
        private const val TAG = "AssistantRepository"
        private const val PREFS_NAME = "assistant_prefs"
        private const val KEY_CLIENT_ID = "client_id"
        private const val RECOMMENDATION_DEBOUNCE_DELAY = 5000L // 5 seconds
    }

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    
    // State management
    private val _messages = MutableStateFlow<List<MessageEntity>>(emptyList())
    val messages: StateFlow<List<MessageEntity>> = _messages.asStateFlow()
    
    private val _recommendations = MutableStateFlow<List<String>>(emptyList())
    val recommendations: StateFlow<List<String>> = _recommendations.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()
    
    // Cache for recommendations to prevent spam
    private val recommendationCache = ConcurrentHashMap<String, Long>()
    
    /**
     * Check if device has internet connectivity
     */
    @RequiresApi(Build.VERSION_CODES.M)
    private fun isInternetAvailable(): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        
        return activeNetwork.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
               activeNetwork.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
    
    /**
     * Get stored client ID or initialize new one
     */
    @RequiresApi(Build.VERSION_CODES.M)
    suspend fun getClientId(): String {
        var clientId = prefs.getString(KEY_CLIENT_ID, null)
        
        if (clientId == null) {
            clientId = initializeClientId()
        }
        
        return clientId
    }
    
    /**
     * Initialize new client ID from server
     */
    @RequiresApi(Build.VERSION_CODES.M)
    private suspend fun initializeClientId(): String {
        if (!isInternetAvailable()) {
            throw Exception("No internet connection available")
        }
        
        try {
            _isLoading.value = true
            _error.value = null
            
            val response = api.getClientId(ApiConstants.CHATBOT_ACCESS_TOKEN)
            
            if (response.isSuccessful) {
                val clientIdResponse = response.body()
                if (clientIdResponse != null) {
                    // Store client ID
                    prefs.edit().putString(KEY_CLIENT_ID, clientIdResponse.clientId).apply()
                    Log.d(TAG, "Client ID initialized: ${clientIdResponse.clientId}")
                    return clientIdResponse.clientId
                }
            }
            
            throw Exception("Failed to get client ID: ${response.code()}")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing client ID", e)
            _error.value = e.message ?: "Failed to initialize client ID"
            throw e
        } finally {
            _isLoading.value = false
        }
    }
    
    /**
     * Send user message and get AI response
     */
    @RequiresApi(Build.VERSION_CODES.M)
    suspend fun sendMessage(userQuery: String, voiceCode: String): MessageEntity {
        if (userQuery.isBlank()) {
            throw Exception("Message cannot be empty")
        }
        
        // Use dummy data for testing if enabled
        if (DummyData.DUMMY_DATA_ENABLED) {
            return sendDummyMessage(userQuery, voiceCode)
        }
        
        if (!isInternetAvailable()) {
            throw Exception("No internet connection available")
        }
        
        try {
            _isLoading.value = true
            _error.value = null
            
            val clientId = getClientId()
            val request = AskRequest(userQuery, voiceCode)
            
            Log.d(TAG, "Calling ask with clientId: '$clientId'")
            // Add user message immediately
            val userMessage = MessageEntity(
                conversationId = generateConversationId(),
                content = userQuery,
                role = MessageRole.USER
            )
            addMessage(userMessage)
            
            // Get AI response
            val response = api.getResponse(ApiConstants.CHATBOT_ACCESS_TOKEN, clientId, request)
            
            if (response.isSuccessful) {
                val assistantResponse = response.body()
                if (assistantResponse != null) {
                    val assistantMessage = MessageEntity(
                        conversationId = assistantResponse.conversationId,
                        content = assistantResponse.assistantReply.content,
                        role = MessageRole.ASSISTANT
                    )
                    
                    // Add assistant message
                    addMessage(assistantMessage)
                    
                    // Check if response has images
                    if (assistantResponse.hasImages) {
                        fetchImages(assistantResponse.conversationId, clientId)
                    }
                    
                    return assistantMessage
                }
            }
            
            throw Exception("Failed to get response: ${response.code()}")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error sending message", e)
            _error.value = e.message ?: "Failed to send message"
            throw e
        } finally {
            _isLoading.value = false
        }
    }
    
    /**
     * Send dummy message for testing
     */
    private suspend fun sendDummyMessage(userQuery: String, voiceCode: String): MessageEntity {
        try {
            _isLoading.value = true
            _error.value = null
            
            // Add user message immediately
            val userMessage = MessageEntity(
                conversationId = generateConversationId(),
                content = userQuery,
                role = MessageRole.USER
            )
            addMessage(userMessage)
            
            // Simulate network delay
            kotlinx.coroutines.delay(1000)
            
            // Get dummy response
            val dummyResponse = DummyData.getDummyAssistantResponse()
            val assistantMessage = MessageEntity(
                conversationId = dummyResponse.conversationId,
                content = dummyResponse.assistantReply.content,
                role = MessageRole.ASSISTANT
            )
            
            // Add assistant message
            addMessage(assistantMessage)
            
            // Check if response has images
            if (dummyResponse.hasImages) {
                fetchDummyImages(dummyResponse.conversationId)
            }
            
            return assistantMessage
            
        } catch (e: Exception) {
            Log.e(TAG, "Error sending dummy message", e)
            _error.value = e.message ?: "Failed to send dummy message"
            throw e
        } finally {
            _isLoading.value = false
        }
    }
    
    /**
     * Fetch dummy images for testing
     */
    private suspend fun fetchDummyImages(conversationId: String) {
        try {
            // Simulate network delay
            kotlinx.coroutines.delay(500)
            
            val dummyImagesResponse = DummyData.getDummyImagesResponse()
            // Update the assistant message with image paths
            updateMessageWithImages(conversationId, dummyImagesResponse.imagePaths)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching dummy images", e)
        }
    }
    
    /**
     * Fetch images for a conversation
     */
    private suspend fun fetchImages(conversationId: String, clientId: String) {
        try {
            val response = api.getImages(ApiConstants.CHATBOT_ACCESS_TOKEN, clientId, conversationId)
            
            if (response.isSuccessful) {
                val imagesResponse = response.body()
                if (imagesResponse != null) {
                    // Update the assistant message with image paths
                    updateMessageWithImages(conversationId, imagesResponse.imagePaths)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching images", e)
        }
    }
    
    /**
     * Get initial recommendations
     */
    @RequiresApi(Build.VERSION_CODES.M)
    suspend fun getInitialRecommendations(voiceCode: String): List<String> {
        if (!isInternetAvailable()) {
            return emptyList()
        }
        
        try {
            val clientId = getClientId()
            val response = api.getSuggestions(
                accessToken = ApiConstants.CHATBOT_ACCESS_TOKEN,
                accessTokenParam = ApiConstants.CHATBOT_ACCESS_TOKEN,
                clientId = clientId,
                beaconId = null,
                beaconMacAddress = null,
                languageCode = voiceCode
            )
            
            if (response.isSuccessful) {
                val suggestionsResponse = response.body()
                if (suggestionsResponse != null) {
                    _recommendations.value = suggestionsResponse.suggestions
                    return suggestionsResponse.suggestions
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting initial recommendations", e)
        }
        
        return emptyList()
    }
    
    /**
     * Send visited point and get contextual recommendations
     */
    @RequiresApi(Build.VERSION_CODES.M)
    suspend fun sendVisitedPoint(macAddress: String, voiceCode: String): List<String> {
        if (!isInternetAvailable()) {
            return emptyList()
        }
        
        // Check debounce cache
        val cacheKey = "${macAddress}_${voiceCode}"
        val lastCall = recommendationCache[cacheKey]
        val currentTime = System.currentTimeMillis()
        
        if (lastCall != null && (currentTime - lastCall) < RECOMMENDATION_DEBOUNCE_DELAY) {
            Log.d(TAG, "Skipping recommendation call due to debounce: $cacheKey")
            return _recommendations.value
        }
        
        try {
            val response = api.sendVisitedPoint(
                macAddress = macAddress,
                accessToken = ApiConstants.CHATBOT_ACCESS_TOKEN,
                languageCode = voiceCode,
                suggestionCount = 5
            )
            
            if (response.isSuccessful) {
                val suggestionsResponse = response.body()
                if (suggestionsResponse != null) {
                    _recommendations.value = suggestionsResponse.suggestions
                    recommendationCache[cacheKey] = currentTime
                    return suggestionsResponse.suggestions
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error sending visited point", e)
        }
        
        return emptyList()
    }
    
    /**
     * Add message to the list
     */
    private fun addMessage(message: MessageEntity) {
        val currentMessages = _messages.value.toMutableList()
        currentMessages.add(0, message) // Add to beginning for reverse layout
        _messages.value = currentMessages
    }
    
    /**
     * Update message with image paths
     */
    private fun updateMessageWithImages(conversationId: String, imagePaths: List<String>) {
        val currentMessages = _messages.value.toMutableList()
        val messageIndex = currentMessages.indexOfFirst { it.conversationId == conversationId }
        
        if (messageIndex != -1) {
            val updatedMessage = currentMessages[messageIndex].copy(imagePaths = imagePaths)
            currentMessages[messageIndex] = updatedMessage
            _messages.value = currentMessages
        }
    }
    
    /**
     * Generate unique conversation ID
     */
    private fun generateConversationId(): String {
        return "conv_${System.currentTimeMillis()}_${(0..9999).random()}"
    }
    
    /**
     * Clear all messages
     */
    fun clearMessages() {
        _messages.value = emptyList()
    }
    
    /**
     * Clear error
     */
    fun clearError() {
        _error.value = null
    }
} 