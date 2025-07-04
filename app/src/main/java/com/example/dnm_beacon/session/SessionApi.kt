package com.example.dnm_beacon.session

import retrofit2.Response
import retrofit2.http.*

/**
 * SessionApi - API interface for session logging endpoints
 * Independent from sync API system
 */
interface SessionApi {
    
    /**
     * Create a new session for a rental device
     * POST ${Config.API_URL}api/sessions?device_id={deviceId}
     */
    @POST("api/sessions")
    suspend fun createSession(
        @Query("device_id") deviceId: String,
        @Header("access-token") accessToken: String
    ): Response<CreateSessionResponse>
    
    /**
     * Log session data (peripheral visits and user actions)
     * POST ${Config.API_URL}api/sessions/{sessionId}/log
     */
    @POST("api/sessions/{sessionId}/log")
    suspend fun logSession(
        @Path("sessionId") sessionId: String,
        @Header("access-token") accessToken: String,
        @Body logData: SessionLogRequest
    ): Response<Unit>
} 