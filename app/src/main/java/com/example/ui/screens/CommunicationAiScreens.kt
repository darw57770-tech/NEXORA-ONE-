package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.i18n.LocalAppLanguage
import com.example.i18n.LocalNexoraStrings
import com.example.ui.components.StatusPill
import com.example.ui.theme.IceBlueContainer
import com.example.ui.theme.NavyPrimary
import com.example.viewmodel.AiChatBubble
import com.example.viewmodel.AiUiState

@Composable
fun MessagesScreen(
    conversations: List<Conversation>,
    onOpenConversation: (String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(strings.navMessages, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        if (conversations.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No messages yet. Tap 'Chat with Seller' on any marketplace listing to start a secure thread.",
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(conversations, key = { it.id }) { conv ->
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenConversation(conv.id) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(conv.title, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(conv.lastMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun ChatThreadScreen(
    conversation: Conversation?,
    messages: List<ChatMessage>,
    currentUserId: String,
    onLoadThread: (String) -> Unit,
    onSendMessage: (Conversation, String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    if (conversation == null) {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Conversation not found")
        }
        return
    }
    LaunchedEffect(conversation.id) { onLoadThread(conversation.id) }

    var draft by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Text(conversation.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == currentUserId
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isMine) MaterialTheme.colorScheme.primary else IceBlueContainer
                    ) {
                        Text(
                            text = msg.text,
                            color = if (isMine) MaterialTheme.colorScheme.onPrimary else NavyPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Type a message...") },
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSendMessage(conversation, draft)
                        draft = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.send)
            }
        }
    }
}

@Composable
fun NexoraAiScreen(
    messages: List<AiChatBubble>,
    uiState: AiUiState,
    roleContextSummary: String,
    isBusinessRole: Boolean,
    onAskAi: (prompt: String, context: String, langCode: String) -> Unit,
    onNavigateToOrders: () -> Unit
) {
    val strings = LocalNexoraStrings.current
    val lang = LocalAppLanguage.current
    var prompt by remember { mutableStateOf("") }
    var showActionConfirm by remember { mutableStateOf(false) }

    val quickPrompts = if (isBusinessRole) {
        listOf(
            "Analyze my sales & expense P&L",
            "Suggest top inventory growth ideas",
            "Draft a customer quotation follow-up"
        )
    } else {
        listOf(
            "Recommend Kashmiri local products",
            "Compare services & home repair options",
            "Check how my orders & refunds work"
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = strings.nexoraAiGuardrail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickPrompts) { suggestion ->
                AssistChip(
                    onClick = { onAskAi(suggestion, roleContextSummary, lang.code) },
                    leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(shape = RoundedCornerShape(18.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strings.nexoraAiTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Powered by Firebase AI Logic. Ask about marketplace products, Kashmir suppliers, or your authorized business analytics.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            items(messages, key = { it.id }) { bubble ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (bubble.fromUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (bubble.fromUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        tonalElevation = if (bubble.fromUser) 0.dp else 2.dp
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = bubble.text.ifBlank { "..." },
                                color = if (bubble.fromUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (bubble.isStreaming) {
                                Spacer(modifier = Modifier.height(4.dp))
                                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                }
            }
        }

        if (uiState is AiUiState.Error) {
            Text(
                text = uiState.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text(strings.nexoraAiPlaceholder) },
                modifier = Modifier.weight(1f).testTag("nexora_ai_input")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    val lower = prompt.lowercase()
                    if (lower.contains("refund") || lower.contains("transfer") || lower.contains("delete")) {
                        showActionConfirm = true
                    } else {
                        onAskAi(prompt, roleContextSummary, lang.code)
                        prompt = ""
                    }
                },
                enabled = prompt.isNotBlank() && uiState !is AiUiState.Loading,
                modifier = Modifier.testTag("nexora_ai_send")
            ) {
                Text(strings.send)
            }
        }
    }

    if (showActionConfirm) {
        AlertDialog(
            onDismissRequest = { showActionConfirm = false },
            title = { Text(strings.confirmAction) },
            text = {
                Text("NEXORA AI cannot independently transfer funds, approve refunds, or delete records. Would you like AI guidance only, or open Orders to manage refunds manually?")
            },
            confirmButton = {
                Button(onClick = {
                    showActionConfirm = false
                    onAskAi(prompt, roleContextSummary, lang.code)
                    prompt = ""
                }) { Text("Guidance Only") }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    showActionConfirm = false
                    onNavigateToOrders()
                }) { Text(strings.orderHistory) }
            }
        )
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit
) {
    val strings = LocalNexoraStrings.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(strings.notifications, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        if (notifications.isEmpty()) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                    Text("All caught up! Order, booking, and payment updates appear here.", modifier = Modifier.padding(20.dp))
                }
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                ElevatedCard(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(notif.type, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                                if (notif.unread) StatusPill("NEW", MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.onSecondary)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(notif.title, style = MaterialTheme.typography.titleSmall)
                            Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (notif.unread) {
                            IconButton(onClick = { onMarkRead(notif.id) }) {
                                Icon(Icons.Filled.MarkEmailRead, contentDescription = "Mark read")
                            }
                        }
                    }
                }
            }
        }
    }
}
