package com.example.whatsapp.presentation.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.whatsapp.data.ai.GeminiAiService
import com.example.whatsapp.models.Message
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TAG = "AiChatViewModel"

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String, val failedPrompt: String? = null) : AiUiState
}

@HiltViewModel
class AiChatViewModel @Inject constructor() : ViewModel() {

    private val _messages = MutableStateFlow<List<Pair<String, Message>>>(emptyList())
    val messages: StateFlow<List<Pair<String, Message>>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var messageIdCounter = 0

    fun sendMessage(messageText: String) {
        val trimmed = messageText.trim()
        if (trimmed.isEmpty()) return

        activeJob?.cancel()

        val priorHistory = _messages.value
        val userMessage = Message(
            id = "ai_u_$messageIdCounter",
            senderPhoneNumber = "user",
            message = trimmed,
            timestamp = System.currentTimeMillis()
        )
        _messages.value = priorHistory + ("user_${messageIdCounter++}" to userMessage)
        _uiState.value = AiUiState.Loading

        activeJob = viewModelScope.launch {
            try {
                val result = GeminiAiService.streamChat(
                    userMessage = trimmed,
                    conversationHistory = priorHistory,
                    onDelta = { accumulated ->
                        _uiState.value = AiUiState.Streaming(accumulated)
                    }
                )
                result.onSuccess { finalReply ->
                    addAiMessage(finalReply)
                    _uiState.value = AiUiState.Success(finalReply)
                }.onFailure { error ->
                    val realMessage = formatActionableError(error)
                    Log.e(TAG, "Gemini chat request failed", error)
                    _uiState.value = AiUiState.Error(message = realMessage, failedPrompt = trimmed)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error in AiChatViewModel", e)
                _uiState.value = AiUiState.Error(
                    message = formatActionableError(e),
                    failedPrompt = trimmed
                )
            }
        }
    }

    fun retryLastFailed() {
        val failed = (_uiState.value as? AiUiState.Error)?.failedPrompt ?: return
        // Avoid duplicating the failed user turn when retrying
        val last = _messages.value.lastOrNull()
        if (last?.second?.senderPhoneNumber == "user" && last.second.message == failed) {
            _messages.value = _messages.value.dropLast(1)
        }
        sendMessage(failed)
    }

    fun stopGeneration() {
        activeJob?.cancel()
        val partial = (_uiState.value as? AiUiState.Streaming)?.text
        if (!partial.isNullOrBlank()) {
            addAiMessage(partial)
        }
        _uiState.value = AiUiState.Idle
    }

    private fun addAiMessage(messageText: String) {
        val aiMessage = Message(
            id = "ai_m_$messageIdCounter",
            senderPhoneNumber = "ai",
            message = messageText,
            timestamp = System.currentTimeMillis()
        )
        _messages.value = _messages.value + ("ai_${messageIdCounter++}" to aiMessage)
    }

    private fun formatActionableError(error: Throwable): String {
        val raw = error.localizedMessage ?: error.message ?: "Unknown AI error"
        return when {
            raw.contains("App Check", ignoreCase = true) || raw.contains("403") ->
                "App Check verification failed (403): $raw"
            raw.contains("timed out", ignoreCase = true) || raw.contains("timeout", ignoreCase = true) ->
                "Request timed out. Please try again."
            raw.contains("quota", ignoreCase = true) || raw.contains("429") ->
                "Rate limit reached (429). Please wait a moment and retry."
            else -> raw
        }
    }

    fun clearMessages() {
        activeJob?.cancel()
        _messages.value = emptyList()
        _uiState.value = AiUiState.Idle
        messageIdCounter = 0
    }
}