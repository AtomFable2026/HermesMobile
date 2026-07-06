package com.hermes.mobile.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hermes.mobile.data.ChatMessage
import com.hermes.mobile.data.ConnectionState
import com.hermes.mobile.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(viewModel: ChatViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var showSettings by remember { mutableStateOf(false) }

    // 自动滚动到底部
    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Hermes Mobile", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        when (state.connectionState) {
                            is ConnectionState.Connected -> {
                                Surface(
                                    color = HermesSecondary,
                                    shape = RoundedCornerShape(4.dp)
                                ) { Text(" 在线", fontSize = 11.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) }
                            }
                            is ConnectionState.Connecting -> {
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            }
                            is ConnectionState.Error -> {
                                Surface(color = MaterialTheme.colorScheme.error, shape = RoundedCornerShape(4.dp)) {
                                    Text(" 离线", fontSize = 11.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            else -> {}
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = !showSettings }) {
                        Icon(Icons.Default.Settings, "设置")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SurfaceDark
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(SurfaceDark)
        ) {
            if (showSettings) {
                SettingsPanel(
                    serverUrl = state.serverUrl,
                    connectionState = state.connectionState,
                    onUrlChange = { viewModel.updateServerUrl(it) },
                    onConnect = { viewModel.connect() },
                    onDisconnect = { viewModel.disconnect() },
                    onClose = { showSettings = false }
                )
            } else if (state.connectionState !is ConnectionState.Connected) {
                // 未连接时显示连接按钮
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Wifi,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = HermesPrimary
                        )
                        Spacer(Modifier.height(16.dp))
                        Text("未连接到服务器", color = OnSurfaceDark)
                        Spacer(Modifier.height(8.dp))
                        Text(state.serverUrl, fontSize = 12.sp, color = OnSurfaceDark.copy(alpha = 0.5f))
                        Spacer(Modifier.height(24.dp))
                        Button(
                            onClick = { viewModel.connect() },
                            enabled = state.connectionState !is ConnectionState.Connecting,
                            colors = ButtonDefaults.buttonColors(containerColor = HermesPrimary)
                        ) {
                            if (state.connectionState is ConnectionState.Connecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = OnSurfaceDark
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("连接")
                        }
                    }
                }
            } else {
                // 消息列表
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.messages, key = { it.id }) { msg ->
                        MessageBubble(msg)
                    }
                }
            }

            // 输入栏
            if (state.connectionState is ConnectionState.Connected) {
                InputBar(
                    text = state.inputText,
                    onTextChange = { viewModel.updateInput(it) },
                    onSend = { viewModel.sendMessage(state.inputText) }
                )
            }
        }
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp, topEnd = 16.dp,
                bottomStart = if (msg.isUser) 16.dp else 4.dp,
                bottomEnd = if (msg.isUser) 4.dp else 16.dp
            ),
            color = if (msg.isUser) MessageBubbleUser else MessageBubbleAI,
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Text(
                text = msg.content.ifEmpty { if (msg.isStreaming) "..." else "" },
                modifier = Modifier.padding(12.dp),
                color = OnSurfaceDark,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun InputBar(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit
) {
    Surface(
        color = SurfaceVariantDark,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier.weight(1f),
                placeholder = { Text("输入消息...", color = OnSurfaceDark.copy(alpha = 0.5f)) },
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = OnSurfaceDark,
                    unfocusedTextColor = OnSurfaceDark,
                    focusedBorderColor = HermesPrimary,
                    unfocusedBorderColor = OnSurfaceDark.copy(alpha = 0.3f)
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                singleLine = true
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = onSend,
                enabled = text.isNotBlank(),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = HermesPrimary
                )
            ) {
                Icon(Icons.Default.Send, "发送")
            }
        }
    }
}

@Composable
private fun SettingsPanel(
    serverUrl: String,
    connectionState: ConnectionState,
    onUrlChange: (String) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = SurfaceVariantDark,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("服务器设置", color = OnSurfaceDark, fontWeight = FontWeight.Bold)
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, "关闭", tint = OnSurfaceDark)
                }
            }
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = serverUrl,
                onValueChange = onUrlChange,
                label = { Text("WebSocket 地址") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = OnSurfaceDark,
                    unfocusedTextColor = OnSurfaceDark,
                    focusedBorderColor = HermesPrimary
                )
            )
            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onConnect,
                    enabled = connectionState !is ConnectionState.Connected,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = HermesPrimary)
                ) { Text("连接") }

                OutlinedButton(
                    onClick = onDisconnect,
                    enabled = connectionState is ConnectionState.Connected,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) { Text("断开") }
            }
        }
    }
}
