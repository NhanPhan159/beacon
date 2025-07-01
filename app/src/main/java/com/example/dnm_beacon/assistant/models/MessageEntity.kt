package com.example.dnm_beacon.assistant.models

data class MessageEntity(
    val conversationId: String,
    val content: String,
    val role: MessageRole,
    val imagePaths: List<String> = emptyList(),
    val timestamp: Long = System.currentTimeMillis()
)

enum class MessageRole {
    USER, ASSISTANT
} 