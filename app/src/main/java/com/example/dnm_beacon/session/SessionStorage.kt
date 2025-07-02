package com.example.dnm_beacon.session

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * SessionStorage - Manages SharedPreferences storage for session logging
 * Uses JSON serialization for storing lists and objects
 * Optimized for rental device use case - easy to clear between rentals
 */
object SessionStorage {
    private const val TAG = "SessionStorage"
    private const val PREFS_NAME = "session_logging"
    
    // Storage keys matching React Native implementation
    private const val KEY_CURRENT_SESSION = "@current_session"
    private const val KEY_SESSION_LOGS = "@session_logs"
    private const val KEY_PERIPHERAL_VISITS = "@peripheral_visit_list"
    
    private val gson = Gson()
    
    /**
     * Get SharedPreferences instance
     */
    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    
    /**
     * Store current session
     */
    fun storeCurrentSession(context: Context, session: Session?) {
        val editor = getPrefs(context).edit()
        if (session != null) {
            val sessionJson = gson.toJson(session)
            editor.putString(KEY_CURRENT_SESSION, sessionJson)
            Log.d(TAG, "Stored current session: ${session.sessionId}")
        } else {
            editor.remove(KEY_CURRENT_SESSION)
            Log.d(TAG, "Cleared current session")
        }
        editor.apply()
    }
    
    /**
     * Get current session
     */
    fun getCurrentSession(context: Context): Session? {
        val sessionJson = getPrefs(context).getString(KEY_CURRENT_SESSION, null)
        return if (sessionJson != null) {
            try {
                val session = gson.fromJson(sessionJson, Session::class.java)
                Log.d(TAG, "Retrieved current session: ${session.sessionId}")
                session
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing current session JSON", e)
                null
            }
        } else {
            Log.d(TAG, "No current session found")
            null
        }
    }
    
    /**
     * Store session logs
     */
    fun storeSessionLogs(context: Context, logs: List<LogEntry>) {
        val editor = getPrefs(context).edit()
        val logsJson = gson.toJson(logs)
        editor.putString(KEY_SESSION_LOGS, logsJson)
        editor.apply()
        Log.d(TAG, "Stored ${logs.size} session logs")
    }
    
    /**
     * Get session logs
     */
    fun getSessionLogs(context: Context): List<LogEntry> {
        val logsJson = getPrefs(context).getString(KEY_SESSION_LOGS, null)
        return if (logsJson != null) {
            try {
                val type = object : TypeToken<List<LogEntry>>() {}.type
                val logs = gson.fromJson<List<LogEntry>>(logsJson, type)
                Log.d(TAG, "Retrieved ${logs.size} session logs")
                logs
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing session logs JSON", e)
                emptyList()
            }
        } else {
            Log.d(TAG, "No session logs found")
            emptyList()
        }
    }
    
    /**
     * Add a single log entry
     */
    fun addLogEntry(context: Context, logEntry: LogEntry) {
        val currentLogs = getSessionLogs(context).toMutableList()
        currentLogs.add(logEntry)
        storeSessionLogs(context, currentLogs)
        Log.d(TAG, "Added log entry: ${logEntry.action.value} - ${logEntry.value}")
    }
    
    /**
     * Store peripheral visits
     */
    fun storePeripheralVisits(context: Context, visits: List<PeripheralVisit>) {
        val editor = getPrefs(context).edit()
        val visitsJson = gson.toJson(visits)
        editor.putString(KEY_PERIPHERAL_VISITS, visitsJson)
        editor.apply()
        Log.d(TAG, "Stored ${visits.size} peripheral visits")
    }
    
    /**
     * Get peripheral visits
     */
    fun getPeripheralVisits(context: Context): List<PeripheralVisit> {
        val visitsJson = getPrefs(context).getString(KEY_PERIPHERAL_VISITS, null)
        return if (visitsJson != null) {
            try {
                val type = object : TypeToken<List<PeripheralVisit>>() {}.type
                val visits = gson.fromJson<List<PeripheralVisit>>(visitsJson, type)
                Log.d(TAG, "Retrieved ${visits.size} peripheral visits")
                visits
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing peripheral visits JSON", e)
                emptyList()
            }
        } else {
            Log.d(TAG, "No peripheral visits found")
            emptyList()
        }
    }
    
    /**
     * Add a single peripheral visit with deduplication
     * Prevents duplicate entries based on MAC address (checks last 5 visits)
     */
    fun addPeripheralVisit(context: Context, visit: PeripheralVisit) {
        val currentVisits = getPeripheralVisits(context).toMutableList()
        
        // Check for duplicates in last 5 visits to prevent spam
        val recentVisits = currentVisits.takeLast(5)
        val isDuplicate = recentVisits.any { it.macAddress.equals(visit.macAddress, ignoreCase = true) }
        
        if (!isDuplicate) {
            currentVisits.add(visit)
            storePeripheralVisits(context, currentVisits)
            Log.d(TAG, "Added peripheral visit: ${visit.macAddress}")
        } else {
            Log.d(TAG, "Skipped duplicate peripheral visit: ${visit.macAddress}")
        }
    }
    
    /**
     * Get current session state for UI
     */
    fun getSessionState(context: Context): SessionState {
        return SessionState(
            currentSession = getCurrentSession(context),
            logs = getSessionLogs(context),
            peripheralVisitList = getPeripheralVisits(context),
            loading = false
        )
    }
    
    /**
     * Clear all session data (for rental device cleanup)
     * Keeps device config in database intact
     */
    fun clearAllSessionData(context: Context) {
        val editor = getPrefs(context).edit()
        editor.clear()
        editor.apply()
        Log.i(TAG, "Cleared all session data - ready for next rental")
    }
    
    /**
     * Check if there's an active session
     */
    fun hasActiveSession(context: Context): Boolean {
        return getCurrentSession(context) != null
    }
    
    /**
     * Get session summary for debugging
     */
    fun getSessionSummary(context: Context): String {
        val session = getCurrentSession(context)
        val logs = getSessionLogs(context)
        val visits = getPeripheralVisits(context)
        
        return if (session != null) {
            "Session: ${session.sessionId}\n" +
            "Created: ${session.createdAt}\n" +
            "Logs: ${logs.size} entries\n" +
            "Visits: ${visits.size} peripherals"
        } else {
            "No active session"
        }
    }
} 