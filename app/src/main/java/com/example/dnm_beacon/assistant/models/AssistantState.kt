package com.example.dnm_beacon.assistant.models

import com.google.gson.annotations.SerializedName

interface AssistantState {
    val currentClientId: String
    val messageData: List<MessageEntity>
    val recommendations: List<String>
    val isLoading: Boolean
    val isGettingResponse: Boolean
    val error: String?
}

data class AssistantResponse(
    @SerializedName("conversation_id") val conversationId: String,
    @SerializedName("assistant_reply") val assistantReply: AssistantReply,
    @SerializedName("hasImages") val hasImages: Boolean = false
)

data class AssistantReply(
    @SerializedName("role") val role: String,
    @SerializedName("user_query") val userQuery: String?,
    @SerializedName("content") val content: String
)

data class ClientIdResponse(
    @SerializedName("client_id") val clientId: String
)

data class ImagesResponse(
    @SerializedName("conversation_id") val conversationId: String,
    @SerializedName("image_paths") val imagePaths: List<String>
)

data class SuggestionsResponse(
    val suggestions: List<String>
)

data class AskRequest(
    @SerializedName("user_query") val userQuery: String,
    @SerializedName("voice_code") val voiceCode: String
) 