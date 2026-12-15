package com.hari.assistant.model

import java.util.UUID

enum class MessageRole {
    USER,
    ASSISTANT,
}

data class Message(
    val id: String = UUID.randomUUID().toString(),
    val role: MessageRole,
    val text: String,
)

sealed interface ChatError {
    val message: String

    data class NoInternet(
        override val message: String =
            "No internet connection. Check your network and try again.",
    ) : ChatError

    data class Timeout(
        override val message: String =
            "Request timed out after waiting for Gemini to respond.",
    ) : ChatError

    data class Auth(
        val statusCode: Int?,
        override val message: String,
    ) : ChatError

    data class RateLimit(
        override val message: String,
    ) : ChatError

    data class Other(
        val statusCode: Int? = null,
        override val message: String,
    ) : ChatError
}
