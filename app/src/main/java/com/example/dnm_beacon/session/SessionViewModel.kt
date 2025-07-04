package com.example.dnm_beacon.session

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dnm_beacon.sync.database.DeviceConfig
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * SessionViewModel - Manages UI state for session logging
 * Independent from sync ViewModels
 */
class SessionViewModel(private val context: Context) : ViewModel() {
    
    companion object {
        private const val TAG = "SessionViewModel"
    }
    
    // Device configuration state
    private val _deviceConfig = MutableStateFlow<DeviceConfig?>(null)
    val deviceConfig: StateFlow<DeviceConfig?> = _deviceConfig.asStateFlow()
    
    // Session state from SessionManager
    val sessionState: StateFlow<SessionState> = SessionManager.sessionState
    val isLoading: StateFlow<Boolean> = SessionManager.isLoading
    
    // UI state
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()
    
    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage.asStateFlow()
    
    init {
        // Initialize SessionManager and load device config
        SessionManager.initialize(context)
        loadDeviceConfig()
    }
    
    /**
     * Load device configuration
     */
    private fun loadDeviceConfig() {
        viewModelScope.launch {
            try {
                val config = SessionManager.getDeviceConfig(context)
                _deviceConfig.value = config
                Log.d(TAG, "Device config loaded: ${config?.deviceId}")
            } catch (e: Exception) {
                Log.e(TAG, "Error loading device config", e)
                _errorMessage.value = "Error loading device configuration"
            }
        }
    }
    
    /**
     * Set device ID (admin function)
     */
    fun setDeviceId(deviceId: String) {
        viewModelScope.launch {
            try {
                // Validate input
                val validation = SessionManager.validateDeviceId(deviceId)
                if (!validation.isValid) {
                    _errorMessage.value = validation.error
                    return@launch
                }
                
                // Set device ID
                val result = SessionManager.setDeviceId(context, deviceId)
                result.onSuccess {
                    loadDeviceConfig() // Reload config
                    _successMessage.value = "Device ID set to $deviceId"
                    Log.i(TAG, "Device ID set successfully: $deviceId")
                }.onFailure { error ->
                    _errorMessage.value = "Failed to set device ID: ${error.message}"
                    Log.e(TAG, "Failed to set device ID", error)
                }
                
            } catch (e: Exception) {
                _errorMessage.value = "Error setting device ID: ${e.message}"
                Log.e(TAG, "Error setting device ID", e)
            }
        }
    }
    
    /**
     * Start rental session
     */
    fun startRentalSession() {
        viewModelScope.launch {
            try {
                if (_deviceConfig.value == null) {
                    _errorMessage.value = "Please set device ID first"
                    return@launch
                }
                
                val result = SessionManager.startRentalSession(context)
                result.onSuccess { session ->
                    _successMessage.value = "Rental session started: ${session.sessionId}"
                    Log.i(TAG, "Rental session started successfully")
                }.onFailure { error ->
                    _errorMessage.value = "Failed to start session: ${error.message}"
                    Log.e(TAG, "Failed to start rental session", error)
                }
                
            } catch (e: Exception) {
                _errorMessage.value = "Error starting session: ${e.message}"
                Log.e(TAG, "Error starting rental session", e)
            }
        }
    }
    
    /**
     * End rental session
     */
    fun endRentalSession() {
        viewModelScope.launch {
            try {
                val result = SessionManager.endRentalSession(context)
                result.onSuccess {
                    _successMessage.value = "Rental session ended and logs sent to server"
                    Log.i(TAG, "Rental session ended successfully")
                }.onFailure { error ->
                    _errorMessage.value = "Failed to end session: ${error.message}"
                    Log.e(TAG, "Failed to end rental session", error)
                }
                
            } catch (e: Exception) {
                _errorMessage.value = "Error ending session: ${e.message}"
                Log.e(TAG, "Error ending rental session", e)
            }
        }
    }
    
    /**
     * Clear error message
     */
    fun clearErrorMessage() {
        _errorMessage.value = null
    }
    
    /**
     * Clear success message
     */
    fun clearSuccessMessage() {
        _successMessage.value = null
    }
    
    /**
     * Get session summary for debugging
     */
    fun getSessionSummary(): String {
        return SessionManager.getSessionSummary(context)
    }
    
    /**
     * Check if session is active
     */
    fun hasActiveSession(): Boolean {
        return SessionManager.hasActiveSession(context)
    }
    
    /**
     * Validate device ID input
     */
    fun validateDeviceId(input: String): ValidationResult {
        return SessionManager.validateDeviceId(input)
    }
} 