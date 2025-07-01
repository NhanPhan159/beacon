package com.example.dnm_beacon.assistant.repository

import android.content.Context
import android.content.SharedPreferences
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.example.dnm_beacon.assistant.api.AssistantApi
import com.example.dnm_beacon.config.ApiConstants
import kotlinx.coroutines.*

/**
 * Singleton manager for handling client ID initialization
 * 
 * SOLUTION TO CLIENTID REGENERATION ISSUE:
 * Before: ClientId was generated every time the chatbot UI was opened
 * After: ClientId is initialized ONCE when the app starts in MainActivity
 * 
 * This ensures the clientId remains fixed throughout the entire app session,
 * not regenerated every time the user opens the chatbot.
 */
object ClientIdManager {
    private const val TAG = "ClientIdManager"
    private const val PREFS_NAME = "assistant_prefs"
    private const val KEY_CLIENT_ID = "client_id"
    
    private var _clientId: String? = null
    private var _isInitialized = false
    private val initScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    /**
     * Initialize client ID once when app starts
     */
    @RequiresApi(Build.VERSION_CODES.M)
    fun initializeClientId(context: Context, api: AssistantApi) {
        if (_isInitialized) {
            Log.d(TAG, "Client ID already initialized, skipping")
            return
        }
        
        initScope.launch {
            try {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val clientId = fetchNewClientId(context, api, prefs)
                
                _clientId = clientId
                _isInitialized = true
                Log.d(TAG, "Client ID initialization completed: $clientId")
                
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing client ID", e)
                _isInitialized = true // Mark as initialized even on error to prevent retry loops
            }
        }
    }
    
    /**
     * Get the initialized client ID
     * This should only be called after initialization is complete
     */
    suspend fun getClientId(): String {
        // Wait for initialization to complete
        while (!_isInitialized) {
            delay(100)
        }
        
        return _clientId ?: throw Exception("Client ID not available")
    }
    
    /**
     * Get the initialized client ID synchronously
     * Use this only when you're sure initialization is complete
     */
    fun getClientIdSync(): String? {
        return if (_isInitialized) _clientId else null
    }
    
    /**
     * Check if client ID is initialized
     */
    fun isInitialized(): Boolean = _isInitialized
    
    /**
     * Fetch new client ID from server
     */
    @RequiresApi(Build.VERSION_CODES.M)
    private suspend fun fetchNewClientId(
        context: Context, 
        api: AssistantApi, 
        prefs: SharedPreferences
    ): String {
        if (!isInternetAvailable(context)) {
            throw Exception("No internet connection available")
        }
        
        try {
            val response = api.getClientId(ApiConstants.CHATBOT_ACCESS_TOKEN)
            
            if (response.isSuccessful) {
                val clientIdResponse = response.body()
                if (clientIdResponse != null) {
                    // Store client ID
                    prefs.edit().putString(KEY_CLIENT_ID, clientIdResponse.clientId).apply()
                    Log.d(TAG, "New client ID fetched and stored: ${clientIdResponse.clientId}")
                    return clientIdResponse.clientId
                }
            }
            
            throw Exception("Failed to get client ID: ${response.code()}")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching new client ID", e)
            throw e
        }
    }
    
    /**
     * Check if device has internet connectivity
     */
    @RequiresApi(Build.VERSION_CODES.M)
    private fun isInternetAvailable(context: Context): Boolean {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = connectivityManager.activeNetwork ?: return false
        val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
        
        return activeNetwork.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
               activeNetwork.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
    
    /**
     * Clear stored client ID (for testing purposes)
     */
    fun clearClientId(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_CLIENT_ID).apply()
        _clientId = null
        _isInitialized = false
        Log.d(TAG, "Client ID cleared")
    }
} 