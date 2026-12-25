package com.worknow.peru.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            if (selected == null) "Mensajes" else "Trabajo · ${selected!!.bookingId.take(8).uppercase()}",
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            if (selected == null) "CONVERSACIONES ACTIVAS"
                            else selected!!.status.replace('_', ' ').uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            letterSpacing = .7.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selected != null) { selected = null; messages = emptyList(); refreshConversations() }
                        else onBack()
                    }) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            error?.let {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                    color = MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(it, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            if (selected == null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        Modifier.fillMaxWidth().background(
                            Brush.linearGradient(
                                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = .88f))
                            )
                        ).padding(horizontal = 20.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(50)) {
                                Text("WORKNOW  /  MENSAJES", Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            }
                            Spacer(Modifier.weight(1f))
                            Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(14.dp)) {
                                Icon(Icons.Default.Chat, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(10.dp).size(22.dp))
                            }
                        }
                        Text("Coordina cada detalle\ncon seguridad.", style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Black, lineHeight = 29.sp)
                        Text("Mensajes privados asociados a tus reservas confirmadas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .85f))
                    }
                }
                when {
                    loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                    conversations.isEmpty() -> Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = .12f)) {
                                Icon(Icons.Default.Chat, null, modifier = Modifier.padding(18.dp).size(32.dp),
                                    tint = MaterialTheme.colorScheme.primary)
                            }
                            Text("Todavía no tienes conversaciones", style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                            Text("El chat estará disponible cuando una solicitud tenga una reserva confirmada.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    }
                    else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(conversations, key = { it.bookingId }) { conversation ->
                            Card(
                                onClick = { openConversation(conversation) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = .12f)) {
                                        Icon(Icons.Default.Chat, contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(11.dp).size(22.dp))
                                    }
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Trabajo · ${conversation.bookingId.take(8).uppercase()}", fontWeight = FontWeight.Bold)
                                            Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = .1f), shape = RoundedCornerShape(50)) {
                                                Text(conversation.status.replace('_', ' '),
                                                    Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    color = MaterialTheme.colorScheme.primary,
                                                    style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        Text(conversation.lastMessage.ifBlank { "Abre la conversación para enviar un mensaje." },
                                            maxLines = 2, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(messages, key = { it.id }) { message ->
                            val mine = message.senderId == auth.currentUserIdOrNull()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                                Surface(
                                    color = if (mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    contentColor = if (mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    border = if (mine) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f)),
                                    shape = RoundedCornerShape(
                                        topStart = 16.dp, topEnd = 16.dp,
                                        bottomStart = if (mine) 16.dp else 4.dp,
                                        bottomEnd = if (mine) 4.dp else 16.dp
                                    ),
                                    modifier = Modifier.widthIn(max = 300.dp)
                                ) {
                                    Text(message.body, Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().imePadding().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draft, onValueChange = { if (it.length <= 4000) draft = it },
                        modifier = Modifier.weight(1f), placeholder = { Text("Escribe un mensaje…") },
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendMessage() })
                    )
                    FilledIconButton(
                        onClick = { sendMessage() },
                        enabled = draft.isNotBlank() && !sending,
                        modifier = Modifier.size(48.dp)
                    ) {
                        if (sending) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        else Icon(Icons.Default.Send, contentDescription = "Enviar")
                    }
                }
            }
        }
    }
}
