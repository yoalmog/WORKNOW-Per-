package com.worknow.peru.ui.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.worknow.peru.auth.NativeChatMessage
import com.worknow.peru.auth.NativeConversation
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(auth: SupabaseAuth, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var conversations by remember { mutableStateOf<List<NativeConversation>>(emptyList()) }
    var selected by remember { mutableStateOf<NativeConversation?>(null) }
    var messages by remember { mutableStateOf<List<NativeChatMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun refreshConversations() {
        loading = true
        error = null
        scope.launch {
            try { conversations = auth.myConversations() }
            catch (e: Exception) { error = e.message ?: "No se pudieron cargar las conversaciones." }
            finally { loading = false }
        }
    }

    fun openConversation(conversation: NativeConversation) {
        selected = conversation
        messages = emptyList()
        error = null
        loading = true
        scope.launch {
            try { messages = auth.bookingMessages(conversation.bookingId) }
            catch (e: Exception) { error = e.message ?: "No se pudo abrir el chat." }
            finally { loading = false }
        }
    }

    fun sendMessage() {
        val conversation = selected ?: return
        val text = draft.trim()
        if (text.isEmpty() || sending) return
        sending = true
        error = null
        scope.launch {
            try {
                auth.sendBookingMessage(conversation.bookingId, text)
                draft = ""
                messages = auth.bookingMessages(conversation.bookingId)
                refreshConversations()
            } catch (e: Exception) {
                error = e.message ?: "No se pudo enviar el mensaje."
            } finally { sending = false }
        }
    }

    LaunchedEffect(Unit) { refreshConversations() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (selected == null) "Mensajes" else "Chat de trabajo", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selected != null) { selected = null; messages = emptyList(); refreshConversations() }
                        else onBack()
                    }) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(WorknowTokens.CardPadding)) {
            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
            }
            if (selected == null) {
                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    conversations.isEmpty() -> Column(
                        Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Chat, null, modifier = Modifier.size(42.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(12.dp))
                        Text("Todavía no tienes conversaciones", fontWeight = FontWeight.Bold)
                        Text("El chat estará disponible cuando una solicitud tenga una reserva confirmada.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(conversations, key = { it.bookingId }) { conversation ->
                            ElevatedCard(onClick = { openConversation(conversation) }, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Trabajo · ${conversation.bookingId.take(8).uppercase()}", fontWeight = FontWeight.Bold)
                                    Text(conversation.status.replace('_', ' '), color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.labelMedium)
                                    Text(conversation.lastMessage.ifBlank { "Abre la conversación para enviar un mensaje." },
                                        maxLines = 2, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            } else {
                if (loading && messages.isEmpty()) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        reverseLayout = false,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(messages, key = { it.id }) { message ->
                            val mine = message.senderId == auth.currentUserIdOrNull()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                                Surface(
                                    color = if (mine) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                                    modifier = Modifier.widthIn(max = 300.dp)
                                ) {
                                    Text(message.body, Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft, onValueChange = { if (it.length <= 4000) draft = it },
                        modifier = Modifier.weight(1f), placeholder = { Text("Escribe un mensaje…") },
                        maxLines = 4, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendMessage() })
                    )
                    FilledIconButton(onClick = { sendMessage() }, enabled = draft.isNotBlank() && !sending) {
                        if (sending) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Icon(Icons.Default.Send, contentDescription = "Enviar")
                    }
                }
            }
        }
    }
}
