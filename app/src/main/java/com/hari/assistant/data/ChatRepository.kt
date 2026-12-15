package com.hari.assistant.data

import com.hari.assistant.BuildConfig
import com.hari.assistant.model.ChatError
import com.hari.assistant.model.Message
import com.hari.assistant.model.MessageRole
import kotlinx.serialization.json.Json
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import kotlin.coroutines.cancellation.CancellationException

sealed interface ChatResult {
    data class Success(val reply: String) : ChatResult
    data class Failure(val error: ChatError) : ChatResult
}

interface ChatRepository {
    suspend fun sendConversation(messages: List<Message>): ChatResult
}

class GeminiChatRepository(
    private val api: GeminiApi = GeminiNetwork.createApi(),
    private val json: Json = GeminiNetwork.json,
) : ChatRepository {

    override suspend fun sendConversation(messages: List<Message>): ChatResult {
        if (BuildConfig.GEMINI_API_KEY.isBlank()) {
            return ChatResult.Failure(
                ChatError.Auth(
                    statusCode = null,
                    message = "Missing GEMINI_API_KEY. Add it to local.properties and rebuild.",
                ),
            )
        }

        val request = GenerateContentRequest(
            systemInstruction = SystemInstructionDto(
                parts = listOf(PartDto(text = GEMINI_SYSTEM_INSTRUCTION)),
            ),
            contents = messages.map { message ->
                ContentDto(
                    role = when (message.role) {
                        MessageRole.USER -> "user"
                        MessageRole.ASSISTANT -> "model"
                    },
                    parts = listOf(PartDto(text = message.text)),
                )
            },
        )

        return try {
            var response = api.generateContent(request, model = GEMINI_MODEL)
            if (!response.isSuccessful && (response.code() == 429 || response.code() == 503)) {
                response = api.generateContent(request, model = GEMINI_FALLBACK_MODEL)
            }
            if (response.isSuccessful) {
                val replyText = response.body()
                    ?.candidates
                    ?.firstOrNull()
                    ?.content
                    ?.parts
                    ?.firstOrNull { !it.text.isNullOrBlank() }
                    ?.text

                if (!replyText.isNullOrBlank()) {
                    ChatResult.Success(replyText)
                } else {
                    ChatResult.Failure(
                        ChatError.Other(
                            statusCode = response.code(),
                            message = "Gemini returned an empty response.",
                        ),
                    )
                }
            } else {
                val code = response.code()
                val apiMessage = parseApiErrorMessage(response.errorBody()?.string())
                ChatResult.Failure(mapHttpError(code = code, apiMessage = apiMessage))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SocketTimeoutException) {
            ChatResult.Failure(ChatError.Timeout())
        } catch (e: InterruptedIOException) {
            if (e.message?.contains("timeout", ignoreCase = true) == true) {
                ChatResult.Failure(ChatError.Timeout())
            } else {
                ChatResult.Failure(ChatError.NoInternet())
            }
        } catch (_: IOException) {
            ChatResult.Failure(ChatError.NoInternet())
        } catch (e: Exception) {
            ChatResult.Failure(
                ChatError.Other(
                    message = e.message ?: "Unexpected error while calling Gemini.",
                ),
            )
        }
    }

    private fun mapHttpError(code: Int, apiMessage: String?): ChatError {
        return when (code) {
            400, 403 -> ChatError.Auth(
                statusCode = code,
                message = apiMessage
                    ?: "Invalid or missing Gemini API key (HTTP $code). Check GEMINI_API_KEY in local.properties.",
            )

            429 -> ChatError.RateLimit(
                message = if (apiMessage != null) {
                    "Rate limit reached — please wait a moment before retrying.\n$apiMessage"
                } else {
                    "Rate limit reached — please wait a moment before retrying."
                },
            )

            else -> ChatError.Other(
                statusCode = code,
                message = apiMessage ?: "Request failed with HTTP $code.",
            )
        }
    }

    private fun parseApiErrorMessage(rawBody: String?): String? {
        if (rawBody.isNullOrBlank()) return null
        return runCatching {
            json.decodeFromString<GeminiErrorResponse>(rawBody)
                .error
                ?.message
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }
}
