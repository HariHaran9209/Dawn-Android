package com.hari.assistant.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hari.assistant.data.ChatRepository
import com.hari.assistant.data.ChatResult
import com.hari.assistant.data.GeminiChatRepository
import com.hari.assistant.model.ChatError
import com.hari.assistant.model.Message
import com.hari.assistant.model.MessageRole
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<Message> = emptyList(),
    val isLoading: Boolean = false,
    val error: ChatError? = null,
)

class ChatViewModel(
    private val repository: ChatRepository = GeminiChatRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var inFlightJob: Job? = null

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _uiState.value.isLoading) return

        val updatedMessages = _uiState.value.messages + Message(
            role = MessageRole.USER,
            text = text,
        )

        _uiState.update { state ->
            state.copy(
                messages = updatedMessages,
                isLoading = true,
                error = null,
            )
        }

        executeRequest(conversation = updatedMessages)
    }

    fun retry() {
        val current = _uiState.value
        if (current.isLoading || current.error == null || current.messages.isEmpty()) return

        _uiState.update { it.copy(isLoading = true, error = null) }
        executeRequest(conversation = current.messages)
    }

    fun clearChat() {
        inFlightJob?.cancel()
        inFlightJob = null
        _uiState.value = ChatUiState()
    }

    private fun executeRequest(conversation: List<Message>) {
        inFlightJob?.cancel()
        inFlightJob = viewModelScope.launch {
            when (val result = repository.sendConversation(conversation)) {
                is ChatResult.Success -> {
                    val assistantMessage = Message(
                        role = MessageRole.ASSISTANT,
                        text = result.reply,
                    )
                    _uiState.update { state ->
                        state.copy(
                            messages = state.messages + assistantMessage,
                            isLoading = false,
                            error = null,
                        )
                    }
                }

                is ChatResult.Failure -> {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            error = result.error,
                        )
                    }
                }
            }
        }
    }
}
