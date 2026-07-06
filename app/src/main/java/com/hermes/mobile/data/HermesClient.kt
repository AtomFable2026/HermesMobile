package com.hermes.mobile.data

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import okhttp3.*
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class ChatMessage(
    val id: Long,
    val content: String,
    val isUser: Boolean,
    val isStreaming: Boolean = false
)

sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data object Connecting : ConnectionState()
    data object Connected : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}

class HermesClient {

    private var webSocket: WebSocket? = null
    private val client = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS) // 无超时（流式）
        .build()

    private val _connectionState = Channel<ConnectionState>(Channel.CONFLATED)
    val connectionState: Flow<ConnectionState> = _connectionState.receiveAsFlow()

    private val _messages = Channel<ChatMessage>(Channel.BUFFERED)
    val messages: Flow<ChatMessage> = _messages.receiveAsFlow()

    private var messageId = 0L
    private var currentResponse = StringBuilder()

    /** 连接 Hermes Server */
    fun connect(serverUrl: String) {
        _connectionState.trySend(ConnectionState.Connecting)

        val request = Request.Builder()
            .url(serverUrl.replace("http://", "ws://").replace("https://", "wss://")
                .trimEnd('/') + "/ws")
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                _connectionState.trySend(ConnectionState.Connected)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val json = JSONObject(text)
                    when (json.optString("type")) {
                        "token" -> {
                            // 流式 token
                            val content = json.optString("content", "")
                            currentResponse.append(content)
                            // 实时更新最后一条消息
                        }
                        "done" -> {
                            // 回复完成
                            val fullText = currentResponse.toString()
                            currentResponse = StringBuilder()
                            _messages.trySend(ChatMessage(
                                id = messageId++,
                                content = fullText,
                                isUser = false
                            ))
                        }
                        "error" -> {
                            _messages.trySend(ChatMessage(
                                id = messageId++,
                                content = "⚠️ " + json.optString("content", "未知错误"),
                                isUser = false
                            ))
                        }
                    }
                } catch (_: Exception) {}
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _connectionState.trySend(ConnectionState.Error(
                    t.localizedMessage ?: "连接失败"
                ))
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _connectionState.trySend(ConnectionState.Disconnected)
            }
        })
    }

    /** 发送消息 */
    fun sendMessage(text: String) {
        _messages.trySend(ChatMessage(
            id = messageId++,
            content = text,
            isUser = true
        ))

        // 占位响应（流式更新）
        currentResponse = StringBuilder()
        _messages.trySend(ChatMessage(
            id = messageId,
            content = "",
            isUser = false,
            isStreaming = true
        ))

        val payload = JSONObject().apply {
            put("type", "message")
            put("content", text)
        }
        webSocket?.send(payload.toString())
    }

    fun disconnect() {
        webSocket?.close(1000, "用户断开")
        webSocket = null
        _connectionState.trySend(ConnectionState.Disconnected)
    }
}
