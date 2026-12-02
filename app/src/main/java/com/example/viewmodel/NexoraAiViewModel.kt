package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.NexoraAiRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AiChatBubble(
    val id: String,
    val fromUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String) : AiUiState
    data class Success(val text: String) : AiUiState
    data class Error(val message: String) : AiUiState
}

class NexoraAiViewModel(
    private val aiRepository: NexoraAiRepository = NexoraAiRepository()
) : ViewModel() {
    private val _messages = MutableStateFlow<List<AiChatBubble>>(emptyList())
    val messages: StateFlow<List<AiChatBubble>> = _messages.asStateFlow()

    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    fun askNexoraAi(
        prompt: String,
        roleContextSummary: String,
        languageCode: String
    ) {
        if (prompt.isBlank()) return
        val userBubble = AiChatBubble(
            id = "u_${System.currentTimeMillis()}",
            fromUser = true,
            text = prompt.trim()
        )
        val modelBubbleId = "m_${System.currentTimeMillis()}"
        _messages.value = _messages.value + userBubble + AiChatBubble(
            id = modelBubbleId,
            fromUser = false,
            text = "",
            isStreaming = true
        )
        _uiState.value = AiUiState.Loading

        viewModelScope.launch {
            val accumulated = StringBuilder()
            try {
                aiRepository.streamResponse(prompt.trim(), roleContextSummary, languageCode)
                    .collect { chunk ->
                        accumulated.append(chunk)
                        val latest = accumulated.toString()
                        _uiState.value = AiUiState.Streaming(latest)
                        updateModelBubble(modelBubbleId, latest, streaming = true)
                    }
                val finalAnswer = accumulated.toString().trim()
                if (finalAnswer.isNotEmpty()) {
                    _uiState.value = AiUiState.Success(finalAnswer)
                    updateModelBubble(modelBubbleId, finalAnswer, streaming = false)
                } else {
                    val emptyMsg = "Model returned an empty response."
                    _uiState.value = AiUiState.Error(emptyMsg)
                    updateModelBubble(modelBubbleId, emptyMsg, streaming = false)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("NexoraAI", "AI generation timed out", e)
                val msg = "NEXORA AI timed out after 60 seconds. Please try again."
                _uiState.value = AiUiState.Error(msg)
                updateModelBubble(modelBubbleId, msg, streaming = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("NexoraAI", "Firebase AI generation failed", e)
                val msg = e.localizedMessage ?: "AI request failed."
                _uiState.value = AiUiState.Error(msg)
                updateModelBubble(modelBubbleId, msg, streaming = false)
            }
        }
    }

    private fun updateModelBubble(id: String, text: String, streaming: Boolean) {
        _messages.value = _messages.value.map { bubble ->
            if (bubble.id == id) bubble.copy(text = text, isStreaming = streaming) else bubble
        }
    }
}
