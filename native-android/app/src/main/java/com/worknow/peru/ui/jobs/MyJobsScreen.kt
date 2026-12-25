package com.worknow.peru.ui.jobs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worknow.peru.auth.NativeJob
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private enum class JobsFilter(val label: String) {
    ALL("Todos"), ACTIVE("Activos"), FINISHED("Finalizados")
}

private val finishedStatuses = setOf("completed", "cancelled", "disputed", "expired")

private fun NativeJob.isFinished(): Boolean = status.lowercase() in finishedStatuses

private fun NativeJob.statusLabel(): String = when (status.lowercase()) {
    "published" -> "Publicado"
    "searching" -> "Buscando profesional"
    "candidate_pending" -> "Candidato pendiente"
    "confirmed" -> "Confirmado"
    "en_route" -> "En camino"
    "arrived" -> "Profesional llegó"
    "in_progress" -> "En progreso"
    "awaiting_customer_approval" -> "Esperando aprobación"
    "completed" -> "Completado"
    "cancelled" -> "Cancelado"
    "disputed" -> "En disputa"
    "expired" -> "Vencido"
    else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

private fun NativeJob.formattedDate(): String {
    return runCatching {
        val instant = runCatching { Instant.parse(createdAt) }.getOrElse {
            OffsetDateTime.parse(createdAt).toInstant()
        }
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale("es", "PE"))
            .withZone(ZoneId.systemDefault()).format(instant)
    }.getOrDefault("")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyJobsScreen(auth: SupabaseAuth, onBack: () -> Unit) {
    var jobs by remember { mutableStateOf<List<NativeJob>>(emptyList()) }
    var providerBookings by remember { mutableStateOf<List<com.worknow.peru.auth.NativeBooking>>(emptyList()) }
    var availableJobs by remember { mutableStateOf<List<NativeJob>>(emptyList()) }
    var activeCandidates by remember { mutableStateOf<Map<String, org.json.JSONObject>>(emptyMap()) }
    var bookingActionBusy by remember { mutableStateOf<String?>(null) }
    var bookingActionError by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var selectedFilter by remember { mutableStateOf(JobsFilter.ALL) }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    var editingJob by remember { mutableStateOf<NativeJob?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editDescription by remember { mutableStateOf("") }
    var editPrice by remember { mutableStateOf("") }
    var editCity by remember { mutableStateOf("") }
    var savingEdit by remember { mutableStateOf(false) }
    var editError by remember { mutableStateOf<String?>(null) }
    var cancellingJob by remember { mutableStateOf<NativeJob?>(null) }
    var cancellationReason by remember { mutableStateOf("") }
    var cancellationBusy by remember { mutableStateOf(false) }

    fun refresh() {
        loading = true
        error = null
        scope.launch {
            try {
                jobs = auth.myJobs()
                activeCandidates = jobs.mapNotNull { job ->
                    runCatching { auth.activeCandidate(job) }.getOrNull()?.let { job.id to it }
                }.toMap()
                providerBookings = runCatching { auth.myProviderBookings() }.getOrDefault(emptyList())
                availableJobs = runCatching { auth.availableJobs() }.getOrDefault(emptyList())
            } catch (e: Exception) {
                error = e.message ?: "No se pudieron cargar tus trabajos."
            } finally {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val activeCount = jobs.count { !it.isFinished() }
    val finishedCount = jobs.size - activeCount
    val visibleJobs = jobs.filter { job ->
        val matchesFilter = when (selectedFilter) {
            JobsFilter.ALL -> true
            JobsFilter.ACTIVE -> !job.isFinished()
            JobsFilter.FINISHED -> job.isFinished()
        }
        val term = query.trim()
        matchesFilter && (term.isBlank() ||
            job.title.contains(term, ignoreCase = true) ||
            job.description.contains(term, ignoreCase = true) ||
            job.city.contains(term, ignoreCase = true))
    }

    if (cancellingJob != null) {
        AlertDialog(
            onDismissRequest = { if (!cancellationBusy) cancellingJob = null },
            title = { Text("Cancelar solicitud") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Indica el motivo de la cancelación.")
                    OutlinedTextField(
                        value = cancellationReason,
                        onValueChange = { if (it.length <= 1000) cancellationReason = it },
                        label = { Text("Motivo (3–1.000 caracteres)") },
                        minLines = 3,
                        maxLines = 5
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !cancellationBusy && cancellationReason.trim().length in 3..1000,
                    onClick = {
                        val selected = cancellingJob ?: return@TextButton
                        cancellationBusy = true
                        scope.launch {
                            try {
                                auth.cancelJob(selected.id, cancellationReason)
                                cancellingJob = null
                                cancellationReason = ""
                                refresh()
                            } catch (e: Exception) {
                                error = e.message ?: "No se pudo cancelar la solicitud."
                            } finally { cancellationBusy = false }
                        }
                    }
                ) { if (cancellationBusy) CircularProgressIndicator(Modifier.size(18.dp)) else Text("Confirmar cancelación") }
            },
            dismissButton = {
                TextButton(enabled = !cancellationBusy, onClick = { cancellingJob = null }) { Text("Volver") }
            }
        )
    }
    if (editingJob != null) {
        AlertDialog(
            onDismissRequest = { if (!savingEdit) editingJob = null },
            title = { Text("Editar solicitud") },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(editTitle, { editTitle = it }, label = { Text("Título") }, singleLine = true)
                OutlinedTextField(editDescription, { editDescription = it }, label = { Text("Descripción") }, minLines = 3)
                OutlinedTextField(editPrice, { editPrice = it }, label = { Text("Precio (S/)") }, singleLine = true)
                OutlinedTextField(editCity, { editCity = it }, label = { Text("Ciudad") }, singleLine = true)
                editError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            } },
            confirmButton = { TextButton(enabled = !savingEdit, onClick = {
                val selected = editingJob ?: return@TextButton
                val price = editPrice.trim().replace(",", ".").toDoubleOrNull()
                if (price == null) { editError = "Introduce un precio válido."; return@TextButton }
                savingEdit = true
                scope.launch { try { auth.updateJob(selected, editTitle, editDescription, price, editCity); editingJob = null; refresh() }
                    catch (e: Exception) { editError = e.message ?: "No se pudo guardar." }
                    finally { savingEdit = false } }
            }) { if (savingEdit) CircularProgressIndicator(Modifier.size(18.dp)) else Text("Guardar") } },
            dismissButton = { TextButton(enabled = !savingEdit, onClick = { editingJob = null }) { Text("Cancelar") } }
        )
    }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("Mis trabajos", fontWeight = FontWeight.ExtraBold)
                        Text("GESTIONA TUS SOLICITUDES", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = .7.sp)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { refresh() }, enabled = !loading) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(Modifier.padding(horizontal = WorknowTokens.ScreenHorizontalPadding), verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(50)) {
                                Text("WORKNOW  /  TRABAJOS", Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            }
                            Spacer(Modifier.weight(1f))
                            Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(14.dp)) {
                                Icon(Icons.Default.WorkOutline, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(10.dp).size(22.dp))
                            }
                        }
                        Text("Tus solicitudes,\nsiempre al día.", style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onPrimary, lineHeight = 29.sp)
                        Text("Consulta el estado y los detalles de cada trabajo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .85f))
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryTile("TOTAL", jobs.size.toString(), Modifier.weight(1f))
                    SummaryTile("ACTIVOS", activeCount.toString(), Modifier.weight(1f))
                    SummaryTile("FINALIZADOS", finishedCount.toString(), Modifier.weight(1f))
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Buscar por título o ciudad") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                    singleLine = true,
                    shape = RoundedCornerShape(WorknowTokens.RadiusControl)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JobsFilter.values().forEach { filter ->
                        val count = when (filter) {
                            JobsFilter.ALL -> jobs.size
                            JobsFilter.ACTIVE -> activeCount
                            JobsFilter.FINISHED -> finishedCount
                        }
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = { Text("${filter.label}  $count", fontWeight = FontWeight.SemiBold) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
            }

            when {
                loading && jobs.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                error != null && jobs.isEmpty() -> Column(
                    Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("No pudimos cargar tus trabajos", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold)
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    Button(onClick = { refresh() }, shape = RoundedCornerShape(WorknowTokens.RadiusControl)) {
                        Icon(Icons.Default.Refresh, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Reintentar", fontWeight = FontWeight.Bold)
                    }
                }
                visibleJobs.isEmpty() -> Column(
                    Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary.copy(alpha = .12f)) {
                        Icon(Icons.Default.WorkOutline, null, tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(20.dp).size(34.dp))
                    }
                    Text(
                        if (jobs.isEmpty()) "Aún no tienes trabajos" else "No hay resultados",
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (jobs.isEmpty()) "Cuando publiques una solicitud, aparecerá aquí."
                        else "Prueba con otro filtro o término de búsqueda.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = WorknowTokens.ScreenHorizontalPadding, end = WorknowTokens.ScreenHorizontalPadding, top = 2.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (error != null) item {
                        Text(error.orEmpty(), color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall)
                    }
                    items(visibleJobs, key = { it.id }) {
                        job -> JobCard(
                            job,
                            onEdit = { editingJob = job; editTitle = job.title; editDescription = job.description; editPrice = job.offeredPrice; editCity = job.city; editError = null },
                            candidate = activeCandidates[job.id],
                            candidateBusy = bookingActionBusy == "candidate-${job.id}",
                            onApproveCandidate = {
                                bookingActionBusy = "candidate-${job.id}"
                                bookingActionError = null
                                scope.launch {
                                    try { auth.approveJobCandidate(job.id); refresh() }
                                    catch (e: Exception) { bookingActionError = e.message ?: "No se pudo aprobar al profesional." }
                                    finally { bookingActionBusy = null }
                                }
                            },
                            onRejectCandidate = {
                                bookingActionBusy = "candidate-${job.id}"
                                bookingActionError = null
                                scope.launch {
                                    try { auth.rejectJobCandidate(job.id); refresh() }
                                    catch (e: Exception) { bookingActionError = e.message ?: "No se pudo rechazar al profesional." }
                                    finally { bookingActionBusy = null }
                                }
                            },
                            onConfirmCompletion = {
                                bookingActionBusy = job.id
                                bookingActionError = null
                                scope.launch {
                                    try { auth.confirmJobCompletion(job.id); refresh() }
                                    catch (e: Exception) { bookingActionError = e.message ?: "No se pudo confirmar la finalización." }
                                    finally { bookingActionBusy = null }
                                }
                            },
                            completionBusy = bookingActionBusy == job.id,
                            onCancel = { cancellingJob = job; cancellationReason = "" }
                        )
                    }
                    if (providerBookings.isNotEmpty()) {
                        item {
                            Text("TRABAJOS ASIGNADOS A TI", style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                            bookingActionError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                        items(providerBookings, key = { "booking-${it.id}" }) { booking ->
                            ProviderBookingCard(
                                booking = booking,
                                busy = bookingActionBusy == booking.jobId,
                                onAdvance = { next ->
                                    bookingActionBusy = booking.jobId
                                    bookingActionError = null
                                    scope.launch {
                                        try { auth.advanceProviderJob(booking.jobId, next); refresh() }
                                        catch (e: Exception) { bookingActionError = e.message ?: "No se pudo actualizar el trabajo." }
                                        finally { bookingActionBusy = null }
                                    }
                                }
                            )
                        }
                    }
                    if (availableJobs.isNotEmpty()) {
                        item {
                            Text("OPORTUNIDADES PARA PROFESIONALES", style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                            Text("Trabajos visibles según tu perfil verificado y las reglas de coincidencia.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        items(availableJobs, key = { "available-${it.id}" }) { job ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(job.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(job.description, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(job.city, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                        Spacer(Modifier.weight(1f))
                                        Text("S/ ${job.offeredPrice}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Button(
                                        onClick = {
                                            bookingActionBusy = "claim-${job.id}"
                                            bookingActionError = null
                                            scope.launch {
                                                try { auth.claimJobPriority(job.id); refresh() }
                                                catch (e: Exception) { bookingActionError = e.message ?: "No se pudo ingresar a la cola." }
                                                finally { bookingActionBusy = null }
                                            }
                                        },
                                        enabled = bookingActionBusy != "claim-${job.id}",
                                        shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                                        modifier = Modifier.fillMaxWidth().height(WorknowTokens.ControlHeight)
                                    ) {
                                        if (bookingActionBusy == "claim-${job.id}") CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                        else Text("Unirme a la cola", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun JobCard(job: NativeJob, onEdit: () -> Unit, candidate: org.json.JSONObject?, candidateBusy: Boolean, onApproveCandidate: () -> Unit, onRejectCandidate: () -> Unit, onConfirmCompletion: () -> Unit, completionBusy: Boolean, onCancel: () -> Unit) {
    val finished = job.isFinished()
    val statusColor = when (job.status.lowercase()) {
        "completed" -> WorknowTokens.Success
        "cancelled", "disputed", "expired" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = statusColor.copy(alpha = .13f), shape = RoundedCornerShape(50)) {
                    Text(job.statusLabel(), Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                        color = statusColor, style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                if (job.formattedDate().isNotBlank()) {
                    Icon(Icons.Default.CalendarToday, null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp))
                    Text(job.formattedDate(), style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Text(job.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
            if (job.description.isNotBlank()) {
                Text(job.description, style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .55f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(job.city.ifBlank { "Perú" }, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Text(
                    "S/ ${job.offeredPrice}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (job.status.lowercase() in setOf("published", "searching")) {
                OutlinedButton(onClick = onEdit, modifier = Modifier.fillMaxWidth()) { Text("Editar solicitud") }
            }
            if (job.status.lowercase() == "candidate_pending" && candidate != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("PROFESIONAL EN ESPERA DE TU APROBACIÓN",
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text("Posición en la cola: ${candidate.optInt("queue_position", 1)}",
                            color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Text("Tienes 120 segundos para aprobar o rechazar al candidato.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onApproveCandidate, enabled = !candidateBusy, modifier = Modifier.weight(1f)) {
                                if (candidateBusy) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                else Text("Aprobar")
                            }
                            OutlinedButton(onClick = onRejectCandidate, enabled = !candidateBusy, modifier = Modifier.weight(1f)) {
                                Text("Rechazar")
                            }
                        }
                    }
                }
            }
            if (job.status.lowercase() == "awaiting_customer_approval") {
                Button(onClick = onConfirmCompletion, enabled = !completionBusy, modifier = Modifier.fillMaxWidth()) {
                    if (completionBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text("CONFIRMAR TRABAJO COMPLETADO")
                }
            }
            if (job.status.lowercase() !in finishedStatuses) {
                TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancelar solicitud", color = MaterialTheme.colorScheme.error)
                }
            }

        }
    }
}


@Composable
private fun ProviderBookingCard(
    booking: com.worknow.peru.auth.NativeBooking,
    busy: Boolean,
    onAdvance: (String) -> Unit
) {
    val next = when (booking.jobStatus.lowercase()) {
        "confirmed" -> "en_route" to "Iniciar traslado"
        "en_route" -> "arrived" to "Confirmar llegada"
        "arrived" -> "in_progress" to "Iniciar trabajo"
        "in_progress" -> "awaiting_customer_approval" to "Solicitar aprobación del cliente"
        else -> null
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(booking.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(booking.description, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(booking.city, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.weight(1f))
                Text("S/ ${booking.agreedPrice}", color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.ExtraBold)
            }
            Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = .1f), shape = RoundedCornerShape(50)) {
                Text(booking.jobStatus.replace('_', ' ').replaceFirstChar { it.uppercase() },
                    Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold)
            }
            if (next != null) {
                Button(onClick = { onAdvance(next.first) }, enabled = !busy,
                    shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                    modifier = Modifier.fillMaxWidth().height(WorknowTokens.ControlHeight)) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(next.second, fontWeight = FontWeight.Bold)
                }
            } else if (booking.jobStatus == "awaiting_customer_approval") {
                Text("Esperando que el cliente confirme la finalización.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            } else if (booking.jobStatus == "completed") {
                Text("Trabajo completado", color = WorknowTokens.Success, fontWeight = FontWeight.Bold)
            }
        }
    }
}
