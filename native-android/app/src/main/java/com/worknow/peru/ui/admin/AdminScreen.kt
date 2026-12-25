package com.worknow.peru.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens
import com.worknow.peru.ui.theme.worknowCardSurface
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
    var selected by remember { mutableStateOf("Resumen") }
    var search by remember { mutableStateOf("") }
    val tabs = listOf("Resumen", "Solicitudes", "Profesionales", "Documentos", "Disputas")
    val q = search.trim().lowercase()
    val openDisputes = disputes.filter { it.status != "resolved" && it.status != "rejected" }
    val apps = applications.filter { q.isBlank() || listOf(it.headline,it.bio,it.providerId,it.status).any { v -> v.lowercase().contains(q) } }
    val pros = providers.filter { q.isBlank() || listOf(it.displayName,it.headline,it.userId,it.approvalState).any { v -> v.lowercase().contains(q) } }
    val docs = documents.filter { q.isBlank() || listOf(it.documentType,it.providerId,it.verificationState).any { v -> v.lowercase().contains(q) } }
    val cases = disputes.filter { q.isBlank() || listOf(it.reason,it.description,it.bookingId,it.status).any { v -> v.lowercase().contains(q) } }

    fun refresh() {
        scope.launch {
            loading = true; error = null
            try {
                applications = auth.adminApplications()
                providers = auth.adminProviders()
                disputes = auth.adminDisputes()
                documents = auth.adminProviderDocuments()
            } catch (e: Exception) { error = e.message ?: "No se pudo cargar el panel." }
            finally { loading = false }
        }
    }
    LaunchedEffect(Unit) { refresh() }

    val cardSurface = worknowCardSurface()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text("Panel de Administración", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                            Text("WORKNOW PERÚ", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                        }
                    },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Volver", tint = MaterialTheme.colorScheme.onSurface) } },
                    actions = { IconButton(onClick = { refresh() }, enabled = !loading) { Icon(Icons.Default.Refresh, "Actualizar", tint = MaterialTheme.colorScheme.primary) } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cardSurface)
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .4f))
            }
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.size(44.dp)) {
                        Box(contentAlignment = Alignment.Center) { Text("YA", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black) }
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Administrador", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        Text("yoalmog@gmail.com", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(30.dp)) {
                        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                            Spacer(Modifier.width(6.dp))
                            Text(if (loading) "Sincronizando" else "Conectado", color = MaterialTheme.colorScheme.onSecondaryContainer, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item {
                Text("Resumen Operativo", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
                Text("Supervisa la actividad y gestiona la calidad de WORKNOW.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            item {
                ScrollableTabRow(selectedTabIndex = tabs.indexOf(selected).coerceAtLeast(0), edgePadding = 0.dp,
                    containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.primary) {
                    tabs.forEach { tab -> Tab(selected == tab, onClick = { selected = tab }, text = { Text(tab, fontWeight = if (selected == tab) FontWeight.Bold else FontWeight.Medium) }) }
                }
            }
            if (selected == "Resumen") {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminMetric("Profesionales activos", providers.count { it.approvalState == "verified" }.toString(), "Directorio verificado", Icons.Default.Engineering, Modifier.weight(1f))
                            AdminMetric("Solicitudes pendientes", applications.size.toString(), "Requieren revisión", Icons.Default.PersonAdd, Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AdminMetric("Trabajos / disputas", openDisputes.size.toString(), "Incidencias abiertas", Icons.Default.Gavel, Modifier.weight(1f))
                            AdminMetric("Documentos", documents.size.toString(), "En revisión", Icons.Default.FactCheck, Modifier.weight(1f))
                        }
                    }
                }
                item {
                    AdminSectionTitle("Solicitudes de ingreso", "Verificación de profesionales")
                    if (applications.isEmpty() && !loading) AdminEmpty("Todo al día", "No hay solicitudes pendientes.")
                }
                items(applications.take(4), key = { "dash-${it.id}" }) { app ->
                    AdminRequestCard(app, workingId, onApprove = {
                        scope.launch { workingId = app.id; try { auth.reviewProviderApplication(app.id,true); notice = "Solicitud aprobada."; refresh() } catch(e:Exception){ error=e.message } finally { workingId=null } }
                    }, onReject = {
                        scope.launch { workingId = app.id; try { auth.reviewProviderApplication(app.id,false); notice = "Solicitud rechazada."; refresh() } catch(e:Exception){ error=e.message } finally { workingId=null } }
                    })
                }
                item {
                    AdminSectionTitle("Disputas y reportes", "${openDisputes.size} activas")
                    if (openDisputes.isEmpty() && !loading) AdminEmpty("Sin incidencias abiertas", "Las nuevas disputas aparecerán aquí.")
                }
                items(openDisputes.take(3), key = { "dash-case-${it.id}" }) { d ->
                    AdminDisputeCard(d, workingId, onInvestigate = {
                        scope.launch { workingId=d.id; try { auth.updateAdminDispute(d.id,"investigating"); notice="Disputa en investigación."; refresh() } catch(e:Exception){error=e.message} finally{workingId=null} }
                    }, onResolve = {
                        scope.launch { workingId=d.id; try { auth.updateAdminDispute(d.id,"resolved"); notice="Disputa resuelta."; refresh() } catch(e:Exception){error=e.message} finally{workingId=null} }
                    })
                }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Seguridad y pagos", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("Las acciones administrativas se validan en el servidor. Los pagos de la plataforma continúan siendo exclusivamente en efectivo.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            if (selected != "Resumen") item {
                OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, null) }, placeholder = { Text("Buscar por nombre, ID o estado") },
                    shape = RoundedCornerShape(16.dp), colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest, focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest))
            }
            if (selected == "Solicitudes") {
                item { AdminSectionTitle("Solicitudes de ingreso", "${apps.size} resultados") }
                if (apps.isEmpty() && !loading) item { AdminEmpty("Sin solicitudes", "No hay solicitudes que coincidan con la búsqueda.") }
                items(apps, key = { it.id }) { app -> AdminRequestCard(app, workingId,
                    onApprove = { scope.launch { workingId=app.id; try { auth.reviewProviderApplication(app.id,true); notice="Solicitud aprobada."; refresh() } catch(e:Exception){error=e.message} finally{workingId=null} } },
                    onReject = { scope.launch { workingId=app.id; try { auth.reviewProviderApplication(app.id,false); notice="Solicitud rechazada."; refresh() } catch(e:Exception){error=e.message} finally{workingId=null} } }) }
            }
            if (selected == "Profesionales") {
                item { AdminSectionTitle("Profesionales", "${pros.size} perfiles") }
                if (pros.isEmpty() && !loading) item { AdminEmpty("Sin resultados", "No hay profesionales para mostrar.") }
                items(pros, key = { it.userId }) { p ->
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(p.displayName.ifBlank { "Profesional ${p.userId.take(8)}" }, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text(p.headline, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("★ ${"%.1f".format(p.rating)}", color = WorknowTokens.RatingGold, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(10.dp)); Text("${p.completedJobs} trabajos · ${p.approvalState}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (p.approvalState != "verified") Button(enabled=workingId==null, onClick={ scope.launch { workingId=p.userId; try{auth.setProviderApprovalState(p.userId,"verified");notice="Profesional verificado.";refresh()}catch(e:Exception){error=e.message}finally{workingId=null} } }) { Text("Verificar") }
                                if (p.approvalState != "suspended") OutlinedButton(enabled=workingId==null, onClick={ scope.launch { workingId=p.userId; try{auth.setProviderApprovalState(p.userId,"suspended");notice="Profesional suspendido.";refresh()}catch(e:Exception){error=e.message}finally{workingId=null} } }) { Text("Suspender") }
                            }
                        }
                    }
                }
            }
            if (selected == "Documentos") {
                item { AdminSectionTitle("Documentos", "${docs.size} archivos recibidos") }
                if (docs.isEmpty() && !loading) item { AdminEmpty("Sin documentos", "No hay documentos para revisar.") }
                items(docs, key = { "doc-${it.id}" }) { d ->
                    Card(shape=RoundedCornerShape(18.dp), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLowest)) {
                        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(6.dp)) {
                            Text(d.documentType.ifBlank { "Documento profesional" }, fontWeight=FontWeight.Bold)
                            Text("Profesional: ${d.providerId.take(8)} · ${d.createdAt.take(10)}", style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                            AdminStatus(d.verificationState)
                            Text("El archivo se mantiene en almacenamiento privado; esta vista muestra metadatos y estado de verificación.", style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            if (selected == "Disputas") {
                item { AdminSectionTitle("Disputas y reportes", "${cases.size} casos") }
                if (cases.isEmpty() && !loading) item { AdminEmpty("Sin incidencias", "No hay disputas que coincidan.") }
                items(cases, key = { it.id }) { d -> AdminDisputeCard(d,workingId,
                    onInvestigate={ scope.launch { workingId=d.id; try{auth.updateAdminDispute(d.id,"investigating");notice="Disputa en investigación.";refresh()}catch(e:Exception){error=e.message}finally{workingId=null} } },
                    onResolve={ scope.launch { workingId=d.id; try{auth.updateAdminDispute(d.id,"resolved");notice="Disputa resuelta.";refresh()}catch(e:Exception){error=e.message}finally{workingId=null} } }) }
            }
            if (loading) item { Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment=Alignment.Center) { CircularProgressIndicator(color=MaterialTheme.colorScheme.primary) } }
            error?.let { item { Text(it, color=MaterialTheme.colorScheme.error) } }
            notice?.let { item { Text(it, color=MaterialTheme.colorScheme.primary, fontWeight=FontWeight.SemiBold) } }
        }
    }
}

@Composable
private fun AdminMetric(title:String, value:String, subtitle:String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier:Modifier) {
    Card(modifier=modifier, shape=RoundedCornerShape(18.dp), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint=MaterialTheme.colorScheme.primary, modifier=Modifier.size(22.dp))
            Text(value, style=MaterialTheme.typography.headlineMedium, fontWeight=FontWeight.ExtraBold, color=MaterialTheme.colorScheme.onSurface)
            Text(title, style=MaterialTheme.typography.labelLarge, fontWeight=FontWeight.Bold, color=MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable
private fun AdminSectionTitle(title:String, subtitle:String) {
    Column(verticalArrangement=Arrangement.spacedBy(3.dp)) {
        Text(title, style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.ExtraBold, color=MaterialTheme.colorScheme.onSurface)
        Text(subtitle, style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable
private fun AdminStatus(value:String) {
    Surface(color=if(value=="verified" || value=="approved") MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh, shape=RoundedCornerShape(30.dp)) {
        Text(value.replace('_',' ').uppercase(), Modifier.padding(horizontal=10.dp,vertical=5.dp), style=MaterialTheme.typography.labelSmall, color=if(value=="verified" || value=="approved") MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight=FontWeight.Bold)
    }
}
@Composable
private fun AdminRequestCard(app:SupabaseAuth.AdminApplication, workingId:String?, onApprove:()->Unit, onReject:()->Unit) {
    Card(shape=RoundedCornerShape(18.dp), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(app.headline.ifBlank { "Solicitud profesional" }, Modifier.weight(1f), style=MaterialTheme.typography.titleMedium, fontWeight=FontWeight.Bold)
                AdminStatus(app.status)
            }
            Text("ID ${app.providerId.take(8)} · ${app.createdAt.take(10)}", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
            Text(app.bio, style=MaterialTheme.typography.bodyMedium, maxLines=4)
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Button(enabled=workingId==null, onClick=onApprove, colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.primary)) { Text(if(workingId==app.id) "Procesando…" else "Aprobar") }
                OutlinedButton(enabled=workingId==null, onClick=onReject) { Text("Rechazar") }
            }
        }
    }
}
@Composable
private fun AdminDisputeCard(d:SupabaseAuth.AdminDispute, workingId:String?, onInvestigate:()->Unit, onResolve:()->Unit) {
    Card(shape=RoundedCornerShape(18.dp), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.padding(16.dp), verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(d.reason, Modifier.weight(1f), fontWeight=FontWeight.Bold)
                AdminStatus(d.status)
            }
            Text("Caso #${d.id.take(8)} · ${d.createdAt.take(10)}", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
            Text(d.description.ifBlank { "Sin descripción" }, style=MaterialTheme.typography.bodyMedium)
            if(d.status!="resolved" && d.status!="rejected") Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                if(d.status!="investigating") OutlinedButton(enabled=workingId==null,onClick=onInvestigate) { Text("Gestionar") }
                Button(enabled=workingId==null,onClick=onResolve,colors=ButtonDefaults.buttonColors(containerColor=MaterialTheme.colorScheme.primary)) { Text("Resolver") }
            }
        }
    }
}
@Composable
private fun AdminEmpty(title:String, body:String) {
    Card(shape=RoundedCornerShape(18.dp), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceContainerLowest)) {
        Column(Modifier.padding(18.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight=FontWeight.Bold); Text(body, color=MaterialTheme.colorScheme.onSurfaceVariant, style=MaterialTheme.typography.bodySmall)
        }
    }
}
