package com.moonlit.dreams.ai

/** A model exactly as the provider reported it. Nothing is fabricated. */
data class AiModel(
    val id: String,
    val displayName: String,
    val contextLength: Int? = null,
    val providerId: String,
)

class AiException(
    message: String,
    val statusCode: Int? = null,
    val retryable: Boolean = false,
) : Exception(message)

data class ChatTurn(val role: String, val content: String)

data class ChatResult(
    val text: String,
    val modelId: String,
)
