package com.example.dnm_beacon.session

import com.google.gson.annotations.SerializedName

/**
 * Session logging data models
 * Independent from sync and client ID systems
 */

// Core session data
data class Session(
    val sessionId: String,
    val createdAt: String  // ISO format
)

// User action log entry
data class LogEntry(
    val lang: String,
    val time: String,      // ISO format
    val action: ELogModeAction,
    val value: String      // mode name | section id | peripheral mac | artifact id
)

// Peripheral visit tracking
data class PeripheralVisit(
    @SerializedName("mac_address") val macAddress: String,
    val time: String,      // ISO format
    val lang: String
)

// Action types for logging
enum class ELogModeAction(val value: String) {
    @SerializedName("change-mode")
    CHANGE_MODE("change-mode"),
    @SerializedName("select-section")
    SELECT_SECTION("select-section"),
    @SerializedName("select-peripheral")
    SELECT_PERIPHERAL("select-peripheral"),
    @SerializedName("select-artifact")
    SELECT_ARTIFACT("select-artifact")
}

// Session state for UI
data class SessionState(
    val currentSession: Session? = null,
    val logs: List<LogEntry> = emptyList(),
    val peripheralVisitList: List<PeripheralVisit> = emptyList(),
    val loading: Boolean = false
)

// API request/response models
data class CreateSessionResponse(
    @SerializedName("session_id") val sessionId: String,
    @SerializedName("created_at") val createdAt: String
)

data class SessionLogRequest(
    @SerializedName("peripheral_visit_list") val peripheralVisitList: List<PeripheralVisit>,
    @SerializedName("user_action_list") val userActionList: List<LogEntry>
)

// Device configuration (persisted in database)
data class DeviceConfigData(
    val deviceId: String,
    val deviceName: String,
    val setupDate: Long,
    val setupBy: String = "Museum Staff"
)

// Validation result for device ID input
data class ValidationResult(
    val isValid: Boolean, 
    val error: String?
) 