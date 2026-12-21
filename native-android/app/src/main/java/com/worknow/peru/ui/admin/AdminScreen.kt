package com.worknow.peru.ui.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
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
            item {
                Card {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Centro de confianza y operaciones", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("La autorización se comprueba con user_roles y Supabase RLS. Las operaciones sensibles se ejecutan mediante RPC del servidor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (loading) item { Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
            error?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.error) } }
            notice?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.primary) } }
            item {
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
            item { Text("Solicitudes pendientes · ${applications.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (!loading && applications.isEmpty()) item { Text("No hay solicitudes pendientes.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(applications, key = { it.id }) { application ->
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
            item { Text("Verificación de profesionales · ${providers.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (!loading && providers.isEmpty()) item { Text("Aún no hay perfiles profesionales registrados.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(providers, key = { it.userId }) { provider ->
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
            item { Text("Documentos de profesionales · ${documents.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (!loading && documents.isEmpty()) item { Text("No hay documentos enviados.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(documents, key = { "document-${it.id}" }) { document ->
                Card {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(document.documentType.ifBlank { "Documento profesional" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Profesional: ${document.providerId.take(8)} · ${document.createdAt.take(10)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Estado: ${document.verificationState}", style = MaterialTheme.typography.bodySmall)
                        Text("La revisión del archivo requiere un visor privado y auditado; por ahora esta lista es de solo lectura.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item { Text("Disputas y reportes · ${disputes.size}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            if (!loading && disputes.isEmpty()) item { Text("No hay disputas ni reportes registrados.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(disputes, key = { it.id }) { dispute ->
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
            item { Text("Los pagos permanecen fuera de este panel nativo hasta validar conciliación y permisos de lectura.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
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
