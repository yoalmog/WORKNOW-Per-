package com.worknow.peru.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(auth: SupabaseAuth, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var applications by remember { mutableStateOf<List<SupabaseAuth.AdminApplication>>(emptyList()) }
    var providers by remember { mutableStateOf<List<SupabaseAuth.AdminProvider>>(emptyList()) }
    var disputes by remember { mutableStateOf<List<SupabaseAuth.AdminDispute>>(emptyList()) }
    var documents by remember { mutableStateOf<List<SupabaseAuth.AdminProviderDocument>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var workingId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    var selectedSection by remember { mutableStateOf("Resumen") }
    var searchQuery by remember { mutableStateOf("") }
    val sections = listOf("Resumen", "Solicitudes", "Profesionales", "Documentos", "Disputas")
    val normalizedQuery = searchQuery.trim().lowercase()
    val visibleApplications = applications.filter { normalizedQuery.isBlank() || listOf(it.headline, it.bio, it.providerId, it.status).any { value -> value.lowercase().contains(normalizedQuery) } }
    val visibleProviders = providers.filter { normalizedQuery.isBlank() || listOf(it.displayName, it.headline, it.userId, it.approvalState).any { value -> value.lowercase().contains(normalizedQuery) } }
    val visibleDocuments = documents.filter { normalizedQuery.isBlank() || listOf(it.documentType, it.providerId, it.verificationState).any { value -> value.lowercase().contains(normalizedQuery) } }
    val visibleDisputes = disputes.filter { normalizedQuery.isBlank() || listOf(it.reason, it.description, it.bookingId, it.status).any { value -> value.lowercase().contains(normalizedQuery) } }

    fun refresh() {
        scope.launch {
            loading = true
            error = null
            try {
                // Every read independently verifies the admin role on the server.
                applications = auth.adminApplications()
                providers = auth.adminProviders()
                disputes = auth.adminDisputes()
                documents = auth.adminProviderDocuments()
            } catch (e: Exception) {
                error = e.message ?: "No se pudo cargar el panel de administración."
            } finally { loading = false }
        }
    }
    LaunchedEffect(Unit) { refresh() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Administración", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") } },
                actions = { IconButton(onClick = { refresh() }) { Icon(Icons.Default.Refresh, contentDescription = "Actualizar") } }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(WorknowTokens.ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (selectedSection == "Resumen") item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("WORKNOW · CONTROL CENTER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text("Centro de operaciones", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text("Supervisa solicitudes, profesionales, documentación e incidencias desde un único lugar.", style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surface) {
                                Text(if (loading) " Sincronizando " else " Conectado · datos de Supabase ", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), style = MaterialTheme.typography.labelSmall)
                            }
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = { refresh() }, enabled = !loading) { Text("Sincronizar") }
                        }
                    }
                }
            }
            if (loading) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            notice?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.primary) } }
            item {
                OutlinedTextField(value = searchQuery, onValueChange = { searchQuery = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) }, placeholder = { Text("Buscar por nombre, ID, estado o descripción") })
            }
            item {
                ScrollableTabRow(selectedTabIndex = sections.indexOf(selectedSection).coerceAtLeast(0), edgePadding = 0.dp) {
                    sections.forEach { section -> Tab(selected = selectedSection == section, onClick = { selectedSection = section }, text = { Text(section) }) }
                }
            }
            if (selectedSection == "Resumen") item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Resumen operativo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminMetricCard("Solicitudes", applications.size.toString(), "Pendientes", Modifier.weight(1f))
                        AdminMetricCard("Profesionales", providers.size.toString(), "Registrados", Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminMetricCard("Disputas", disputes.count { it.status != "resolved" && it.status != "closed" }.toString(), "Por atender", Modifier.weight(1f))
                        AdminMetricCard("Documentos", documents.size.toString(), "Recibidos", Modifier.weight(1f))
                    }
                    Text("Actualizado al consultar el servidor. Los contadores reflejan los registros disponibles para administración.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Acciones prioritarias", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            when {
                                applications.isNotEmpty() -> "Hay ${applications.size} solicitudes profesionales esperando revisión."
                                disputes.any { it.status != "resolved" && it.status != "closed" } -> "Hay disputas abiertas que requieren seguimiento."
                                documents.any { it.verificationState == "pending" } -> "Hay documentos pendientes de verificación."
                                else -> "No hay tareas pendientes en las colas actuales. Usa Actualizar para consultar los últimos datos."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            if (selectedSection == "Solicitudes") item { Text("Solicitudes pendientes · ${visibleApplications.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (selectedSection == "Solicitudes" && !loading && visibleApplications.isEmpty()) item { AdminEmptyState("Bandeja despejada", "No hay solicitudes que coincidan con la búsqueda.") }
            if (selectedSection == "Solicitudes") items(visibleApplications, key = { it.id }) { application ->
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Text(application.headline.ifBlank { "Solicitud profesional" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("ID: ${application.providerId.take(8)} · ${application.createdAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(application.bio, style = MaterialTheme.typography.bodyMedium, maxLines = 5)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(enabled = workingId == null, onClick = {
                                scope.launch {
                                    workingId = application.id
                                    try {
                                        auth.reviewProviderApplication(application.id, true)
                                        notice = "Solicitud aprobada."
                                        refresh()
                                    } catch (e: Exception) { error = e.message }
                                    finally { workingId = null }
                                }
                            }) { Text(if (workingId == application.id) "Procesando…" else "Aprobar") }
                            OutlinedButton(enabled = workingId == null, onClick = {
                                scope.launch {
                                    workingId = application.id
                                    try {
                                        auth.reviewProviderApplication(application.id, false)
                                        notice = "Solicitud rechazada."
                                        refresh()
                                    } catch (e: Exception) { error = e.message }
                                    finally { workingId = null }
                                }
                            }) { Text("Rechazar") }
                        }
                    }
                }
            }
            if (selectedSection == "Profesionales") item { Text("Directorio de profesionales · ${visibleProviders.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (selectedSection == "Profesionales" && !loading && visibleProviders.isEmpty()) item { AdminEmptyState("Sin resultados", "No hay profesionales que coincidan con la búsqueda.") }
            if (selectedSection == "Profesionales") items(visibleProviders, key = { it.userId }) { provider ->
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(provider.displayName.ifBlank { "Profesional ${provider.userId.take(8)}" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("${provider.headline} · ★ ${"%.1f".format(provider.rating)} · ${provider.completedJobs} trabajos · ${provider.approvalState}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (provider.approvalState != "verified") Button(enabled = workingId == null, onClick = {
                                scope.launch {
                                    workingId = provider.userId
                                    try { auth.setProviderApprovalState(provider.userId, "verified"); notice = "Profesional verificado."; refresh() }
                                    catch (e: Exception) { error = e.message }
                                    finally { workingId = null }
                                }
                            }) { Text("Verificar") }
                            if (provider.approvalState != "suspended") OutlinedButton(enabled = workingId == null, onClick = {
                                scope.launch {
                                    workingId = provider.userId
                                    try { auth.setProviderApprovalState(provider.userId, "suspended"); notice = "Profesional suspendido."; refresh() }
                                    catch (e: Exception) { error = e.message }
                                    finally { workingId = null }
                                }
                            }) { Text("Suspender") }
                        }
                    }
                }
            }
            if (selectedSection == "Documentos") item { Text("Centro de verificación documental · ${visibleDocuments.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (selectedSection == "Documentos" && !loading && visibleDocuments.isEmpty()) item { AdminEmptyState("Sin documentos", "No hay documentos que coincidan con la búsqueda.") }
            if (selectedSection == "Documentos") items(visibleDocuments, key = { "document-${it.id}" }) { document ->
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(document.documentType.ifBlank { "Documento profesional" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Profesional: ${document.providerId.take(8)} · ${document.createdAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Estado: ${document.verificationState}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (document.verificationState != "approved") Button(enabled = workingId == null, onClick = {
                                scope.launch {
                                    workingId = document.id
                                    try { auth.reviewProviderDocument(document.id, "approved"); notice = "Documento aprobado."; refresh() }
                                    catch (e: Exception) { error = e.message ?: "No se pudo aprobar el documento." }
                                    finally { workingId = null }
                                }
                            }) { Text(if (workingId == document.id) "Procesando…" else "Aprobar") }
                            if (document.verificationState != "rejected") OutlinedButton(enabled = workingId == null, onClick = {
                                scope.launch {
                                    workingId = document.id
                                    try { auth.reviewProviderDocument(document.id, "rejected"); notice = "Documento rechazado."; refresh() }
                                    catch (e: Exception) { error = e.message ?: "No se pudo rechazar el documento." }
                                    finally { workingId = null }
                                }
                            }) { Text("Rechazar") }
                        }
                    }
                }
            }
            if (selectedSection == "Disputas") item { Text("Gestión de incidencias · ${visibleDisputes.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (selectedSection == "Disputas" && !loading && visibleDisputes.isEmpty()) item { AdminEmptyState("Sin incidencias", "No hay disputas que coincidan con la búsqueda.") }
            if (selectedSection == "Disputas") items(visibleDisputes, key = { it.id }) { dispute ->
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("${dispute.reason} · ${dispute.status}", fontWeight = FontWeight.Bold)
                        Text("Booking: ${dispute.bookingId.take(8)} · ${dispute.createdAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(dispute.description.ifBlank { "Sin descripción" }, style = MaterialTheme.typography.bodySmall)
                        if (dispute.status != "resolved" && dispute.status != "closed") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (dispute.status != "under_review") OutlinedButton(
                                    enabled = workingId == null,
                                    onClick = {
                                        scope.launch {
                                            workingId = dispute.id
                                            try {
                                                auth.updateAdminDispute(dispute.id, "under_review")
                                                notice = "Disputa marcada para revisión."
                                                refresh()
                                            } catch (e: Exception) { error = e.message }
                                            finally { workingId = null }
                                        }
                                    }
                                ) { Text("Revisar") }
                                Button(
                                    enabled = workingId == null,
                                    onClick = {
                                        scope.launch {
                                            workingId = dispute.id
                                            try {
                                                auth.updateAdminDispute(dispute.id, "resolved")
                                                notice = "Disputa resuelta."
                                                refresh()
                                            } catch (e: Exception) { error = e.message }
                                            finally { workingId = null }
                                        }
                                    }
                                ) { Text("Resolver") }
                                OutlinedButton(
                                    enabled = workingId == null,
                                    onClick = {
                                        scope.launch {
                                            workingId = dispute.id
                                            try {
                                                auth.updateAdminDispute(dispute.id, "closed")
                                                notice = "Disputa rechazada."
                                                refresh()
                                            } catch (e: Exception) { error = e.message }
                                            finally { workingId = null }
                                        }
                                    }
                                ) { Text("Rechazar") }
                            }
                        }
                    }
                }
            }
            if (selectedSection == "Resumen") item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Seguridad y trazabilidad", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("El acceso administrativo se valida en el servidor. Las decisiones sensibles se ejecutan mediante funciones RPC protegidas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Los pagos siguen siendo exclusivamente en efectivo y no se modifican desde este panel.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMetricCard(title: String, value: String, caption: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

 
@Composable
private fun AdminEmptyState(title: String, description: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
