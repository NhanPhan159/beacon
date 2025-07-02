package com.example.dnm_beacon.session

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.example.dnm_beacon.config.ApiConstants
import com.example.dnm_beacon.state.LanguageState
import com.example.dnm_beacon.sync.database.DeviceConfig
import com.example.dnm_beacon.sync.database.SyncDatabase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.Instant
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * SessionManager - Singleton for managing session logging
 * Handles session lifecycle, logging, and API communication
 * Independent from sync system
 */
object SessionManager {
    private const val TAG = "SessionManager"
    
    // Internal state
    private val _sessionState = MutableStateFlow(SessionState())
    val sessionState: StateFlow<SessionState> = _sessionState.asStateFlow()
    
    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()
    
    // Coroutine scope for session operations
    private val sessionScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    
    // Retrofit setup for session API
    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .connectTimeout(ApiConstants.CONNECTION_TIMEOUT, TimeUnit.SECONDS)
        .readTimeout(ApiConstants.READ_TIMEOUT, TimeUnit.SECONDS)
        .writeTimeout(ApiConstants.WRITE_TIMEOUT, TimeUnit.SECONDS)
        .build()
    
    private val sessionApi = Retrofit.Builder()
        .baseUrl(ApiConstants.SYNC_BASE_URL) // Using same base URL
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SessionApi::class.java)
    
    /**
     * Get database instance
     */
    private fun getDatabase(context: Context): SyncDatabase {
        return Room.databaseBuilder(
            context,
            SyncDatabase::class.java,
            "dnm-beacon"
        ).fallbackToDestructiveMigration().build()
    }
    
    /**
     * Initialize session manager and load current state
     */
    fun initialize(context: Context) {
        sessionScope.launch {
            try {
                val currentState = SessionStorage.getSessionState(context)
                _sessionState.value = currentState
                Log.d(TAG, "SessionManager initialized. Active session: ${currentState.currentSession?.sessionId}")
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing SessionManager", e)
            }
        }
    }
    
    /**
     * Start a new rental session
     */
    suspend fun startRentalSession(context: Context): Result<Session> {
        return try {
            _isLoading.value = true
            Log.i(TAG, "Starting new rental session...")
            
            // 1. Clear previous rental data
            clearPreviousRentalData(context)
            
            // 2. Get device ID
            val deviceId = getDeviceId(context)
            if (deviceId == null) {
                throw Exception("Device ID not configured. Please set device ID first.")
            }
            
            // 3. Create session via API
            val session = createSessionViaAPI(deviceId)
            
            // 4. Store session locally
            SessionStorage.storeCurrentSession(context, session)
            
            // 5. Update state
            updateSessionState(context)
            
            Log.i(TAG, "Rental session started: ${session.sessionId}")
            Result.success(session)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error starting rental session", e)
            Result.failure(e)
        } finally {
            _isLoading.value = false
        }
    }
    
    /**
     * End rental session and send logs to backend
     */
    suspend fun endRentalSession(context: Context): Result<Unit> {
        return try {
            _isLoading.value = true
            Log.i(TAG, "Ending rental session...")
            
            val currentSession = SessionStorage.getCurrentSession(context)
            if (currentSession == null) {
                throw Exception("No active session to end")
            }
            
            // 1. Send logs to backend
            sendLogsToBackend(context, currentSession)
            
            // 2. Clear all session data
            clearPreviousRentalData(context)
            
            // 3. Update state
            updateSessionState(context)
            
            Log.i(TAG, "Rental session ended: ${currentSession.sessionId}")
            Result.success(Unit)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error ending rental session", e)
            Result.failure(e)
        } finally {
            _isLoading.value = false
        }
    }
    
    /**
     * Log user action
     */
    fun logAction(context: Context, action: ELogModeAction, value: String) {
        if (!SessionStorage.hasActiveSession(context)) {
            Log.d(TAG, "No active session - skipping action log: ${action.value}")
            return
        }
        
        sessionScope.launch {
            try {
                val currentLanguage = LanguageState.getCurrentLanguageCode()
                val logEntry = LogEntry(
                    lang = currentLanguage,
                    time = Instant.now().toString(),
                    action = action,
                    value = value
                )
                
                SessionStorage.addLogEntry(context, logEntry)
                updateSessionState(context)
                
                Log.d(TAG, "Logged action: ${action.value} - $value")
            } catch (e: Exception) {
                Log.e(TAG, "Error logging action", e)
            }
        }
    }
    
    /**
     * Log peripheral visit
     */
    fun logPeripheralVisit(context: Context, macAddress: String) {
        if (!SessionStorage.hasActiveSession(context)) {
            Log.d(TAG, "No active session - skipping peripheral visit: $macAddress")
            return
        }
        
        sessionScope.launch {
            try {
                val currentLanguage = LanguageState.getCurrentLanguageCode()
                val visit = PeripheralVisit(
                    macAddress = macAddress,
                    time = Instant.now().toString(),
                    lang = currentLanguage
                )
                
                SessionStorage.addPeripheralVisit(context, visit)
                updateSessionState(context)
                
                Log.d(TAG, "Logged peripheral visit: $macAddress")
            } catch (e: Exception) {
                Log.e(TAG, "Error logging peripheral visit", e)
            }
        }
    }
    
    /**
     * Get device ID from database
     */
    private suspend fun getDeviceId(context: Context): String? {
        return withContext(Dispatchers.IO) {
            try {
                val database = getDatabase(context)
                database.deviceConfigDao().getDeviceId()
            } catch (e: Exception) {
                Log.e(TAG, "Error getting device ID", e)
                null
            }
        }
    }
    
    /**
     * Set device ID (for admin setup)
     */
    suspend fun setDeviceId(context: Context, deviceId: String): Result<Unit> {
        return try {
            withContext(Dispatchers.IO) {
                val database = getDatabase(context)
                val config = DeviceConfig(
                    deviceId = deviceId,
                    deviceName = "Museum Device $deviceId"
                )
                database.deviceConfigDao().setDeviceConfig(config)
                Log.i(TAG, "Device ID set to: $deviceId")
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error setting device ID", e)
            Result.failure(e)
        }
    }
    
    /**
     * Get device config for UI
     */
    suspend fun getDeviceConfig(context: Context): DeviceConfig? {
        return withContext(Dispatchers.IO) {
            try {
                val database = getDatabase(context)
                database.deviceConfigDao().getDeviceConfig()
            } catch (e: Exception) {
                Log.e(TAG, "Error getting device config", e)
                null
            }
        }
    }
    
    /**
     * Create session via API
     */
    private suspend fun createSessionViaAPI(deviceId: String): Session {
        val response = sessionApi.createSession(
            deviceId = deviceId,
            accessToken = ApiConstants.API_TOKEN
        )
        
        if (response.isSuccessful) {
            val sessionResponse = response.body()
            if (sessionResponse != null) {
                return Session(
                    sessionId = sessionResponse.sessionId,
                    createdAt = sessionResponse.createdAt
                )
            }
        }
        
        throw Exception("Failed to create session: ${response.code()} - ${response.message()}")
    }
    
    /**
     * Send logs to backend
     */
    private suspend fun sendLogsToBackend(context: Context, session: Session) {
        val logs = SessionStorage.getSessionLogs(context)
        val visits = SessionStorage.getPeripheralVisits(context)
        
        val logRequest = SessionLogRequest(
            peripheralVisitList = visits,
            userActionList = logs
        )
        
        val response = sessionApi.logSession(
            sessionId = session.sessionId,
            accessToken = ApiConstants.API_TOKEN,
            logData = logRequest
        )
        
        if (!response.isSuccessful) {
            throw Exception("Failed to send logs: ${response.code()} - ${response.message()}")
        }
        
        Log.i(TAG, "Successfully sent ${logs.size} logs and ${visits.size} visits to backend")
    }
    
    /**
     * Clear previous rental data
     */
    private fun clearPreviousRentalData(context: Context) {
        SessionStorage.clearAllSessionData(context)
        Log.d(TAG, "Cleared previous rental data")
    }
    
    /**
     * Update session state for UI
     */
    private suspend fun updateSessionState(context: Context) {
        val newState = SessionStorage.getSessionState(context)
        _sessionState.value = newState
    }
    
    /**
     * Get session summary for debugging
     */
    fun getSessionSummary(context: Context): String {
        return SessionStorage.getSessionSummary(context)
    }
    
    /**
     * Check if session is active
     */
    fun hasActiveSession(context: Context): Boolean {
        return SessionStorage.hasActiveSession(context)
    }
    
    /**
     * Validate device ID input
     */
    fun validateDeviceId(input: String): ValidationResult {
        if (input.isBlank()) {
            return ValidationResult(false, "Device ID cannot be empty")
        }
        
        val deviceId = input.toIntOrNull()
        if (deviceId == null) {
            return ValidationResult(false, "Device ID must be a number")
        }
        
        if (deviceId < 1 || deviceId > 40) {
            return ValidationResult(false, "Device ID must be between 1 and 40")
        }
        
        return ValidationResult(true, null)
    }
} 