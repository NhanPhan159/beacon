package com.example.dnm_beacon.assistant.api

import com.example.dnm_beacon.assistant.models.*
import retrofit2.Response
import retrofit2.http.*

interface AssistantApi {
    
    @GET("api/getClientId/{accessToken}")
    suspend fun getClientId(
        @Path("accessToken") accessToken: String
    ): Response<ClientIdResponse>
    
    @POST("api/ask/{accessToken}")
    suspend fun getResponse(
        @Path("accessToken") accessToken: String,
        @Header("ClientId") clientId: String,
        @Body request: AskRequest
    ): Response<AssistantResponse>
    
    @GET("api/getImages/{accessToken}")
    suspend fun getImages(
        @Path("accessToken") accessToken: String,
        @Query("client_id") clientId: String,
        @Query("conversation_id") conversationId: String
    ): Response<ImagesResponse>
    
    @GET("api/getSuggestions/{accessToken}")
    suspend fun getSuggestions(
        @Path("accessToken") accessToken: String,
        @Query("access_token") accessTokenParam: String,
        @Query("client_id") clientId: String,
        @Query("beacon_id") beaconId: String?,
        @Query("beacon_mac_address") beaconMacAddress: String?,
        @Query("language_code") languageCode: String
    ): Response<SuggestionsResponse>
    
    @GET("api/peripherals/{macAddress}/suggestions")
    suspend fun sendVisitedPoint(
        @Path("macAddress") macAddress: String,
        @Header("access-token") accessToken: String,
        @Query("lang") languageCode: String,
        @Query("suggestion_count") suggestionCount: Int = 5
    ): Response<SuggestionsResponse>
} 