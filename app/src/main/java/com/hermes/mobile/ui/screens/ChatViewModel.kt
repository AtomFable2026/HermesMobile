package com.hermes.mobile.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hermes.mobile.data.ChatMessage
import com.hermes.mobile.data.ConnectionState
import com.hermes.mobile.data.HermesClient
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val connectionState: ConnectionState = ConnectionState.Disconnected,
    val serverUrl: String = "wss://hermes-bridge.atomfable.com",
    val inputText: String = ""
)

class ChatViewModel : ViewModel() {
    private val client = HermesClient()
    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            client.messages.collect { msg ->
                _uiState.update { state ->
                    val msgs = if (msg.isStreaming) {
                        // 替换上一条占位
                        state.messages.toMutableList().also {
                            if (it.lastOrNull()?.isStreaming == true) {
                                it.removeLast()
                            }
                            it.add(msg)
                        }
                    } else {
                        // 更新流式消息为完整消息
                        state.messages.toMutableList().also {
                            val last = it.lastOrNull()
                            if (last?.isStreaming == true) {
                                it[it.lastIndex] = last.copy(
                                    content = msg.content,
                                    isStreaming = false
                                )
                            } else {
                                it.add(msg)
                            }
                        }
                    }
                    it.copy(messages = msgs)
                }
            }
        }
        viewModelScope.launch {
            client.connectionState.collect { state ->
                _uiState.update { it.copy(connectionState = state) }
            }
        }
    }

    fun connect() {
        client.connect(_uiState.value.serverUrl)
    }

    fun disconnect() {
        client.disconnect()
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        client.sendMessage(text)
        _uiState.update { it.copy(inputText = "") }
    }

    fun updateInput(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun updateServerUrl(url: String) {
        _uiState.update { it.copy(serverUrl = url) }
    }

    override fun onCleared() {
        client.disconnect()
        super.onCleared()
    }
}
