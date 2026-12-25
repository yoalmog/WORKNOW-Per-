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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worknow.peru.auth.NativeBooking
import com.worknow.peru.auth.NativeJob
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.data.ExtraItemStatus
import com.worknow.peru.data.MarketplaceJob
import com.worknow.peru.data.WorknowMarketplaceStore
import com.worknow.peru.ui.theme.WorknowTokens
import com.worknow.peru.ui.theme.worknowCardSurface
import kotlinx.coroutines.launch

private enum class JobsFilter(val label: String) {
    ALL("Todos"), ACTIVE("Activos"), FINISHED("Finalizados")
}

private val finishedStatuses = setOf("completed", "cancelled", "disputed", "expired")

private fun MarketplaceJob.isFinished(): Boolean = status.lowercase() in finishedStatuses

private fun MarketplaceJob.statusLabel(): String = when (status.lowercase()) {
    "published" -> "Publicado"
    "searching" -> "Buscando ofertas"
    "candidate_pending" -> "Candidato pendiente"
    "confirmed" -> "Confirmado"
    "en_route" -> "En camino"
    "arrived" -> "Profesional llegó"
    "in_progress" -> "En progreso"
    "awaiting_customer_approval" -> "Esperando aprobación"
    "completed" -> "Completado"
    "cancelled" -> "Cancelado"
    else -> status.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyJobsScreen(
    auth: SupabaseAuth,
    onBack: () -> Unit,
    onOpenJob: (String) -> Unit = {}
) {
    var remoteJobs by remember { mutableStateOf<List<NativeJob>>(emptyList()) }
    var providerBookings by remember { mutableStateOf<List<NativeBooking>>(emptyList()) }
    var availableJobs by remember { mutableStateOf<List<NativeJob>>(emptyList()) }
    var bookingActionBusy by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf(JobsFilter.ALL) }
    var query by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val cardSurface = worknowCardSurface()

    fun refresh() {
        loading = true
        scope.launch {
            runCatching { auth.myJobs() }
                .onSuccess { fetched ->
                    remoteJobs = fetched
                    WorknowMarketplaceStore.syncSupabaseJobs(fetched)
                }
            providerBookings = runCatching { auth.myProviderBookings() }.getOrDefault(emptyList())
            availableJobs = runCatching { auth.availableJobs() }.getOrDefault(emptyList())
            loading = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    val allJobs = WorknowMarketplaceStore.jobs
    val activeCount = allJobs.count { !it.isFinished() }
    val finishedCount = allJobs.size - activeCount
    val visibleJobs = remember(allJobs, selectedFilter, query) {
        allJobs.filter { job ->
            val matchesFilter = when (selectedFilter) {
                JobsFilter.ALL -> true
                JobsFilter.ACTIVE -> !job.isFinished()
                JobsFilter.FINISHED -> job.isFinished()
            }
            val term = query.trim()
            matchesFilter && (term.isBlank() ||
                job.title.contains(term, ignoreCase = true) ||
                job.description.contains(term, ignoreCase = true) ||
                job.district.contains(term, ignoreCase = true) ||
                job.city.contains(term, ignoreCase = true))
        }
    }

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("Mis trabajos", fontWeight = FontWeight.ExtraBold)
                        Text(
                            "COTIZACIONES, PIN, RUTA Y FIRMA",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant,
                            letterSpacing = .7.sp
                        )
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(Modifier.padding(horizontal = WorknowTokens.ScreenHorizontalPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                    colors = CardDefaults.cardColors(containerColor = scheme.primary)
                ) {
                    Column(
                        Modifier.fillMaxWidth().background(
                            Brush.linearGradient(listOf(scheme.primaryContainer, scheme.primary))
                        ).padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = scheme.onPrimary.copy(alpha = .16f), shape = RoundedCornerShape(50)) {
                                Text(
                                    "WORKNOW  /  TRABAJOS",
                                    Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    color = scheme.onPrimary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Surface(color = scheme.onPrimary.copy(alpha = .16f), shape = RoundedCornerShape(14.dp)) {
                                Icon(Icons.Default.WorkOutline, null, tint = scheme.onPrimary, modifier = Modifier.padding(8.dp).size(20.dp))
                            }
                        }
                        Text(
                            "Gestiona ofertas, ruta en vivo y firma.",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Black,
                            color = scheme.onPrimary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryTile("TOTAL", allJobs.size.toString(), Modifier.weight(1f))
                    SummaryTile("ACTIVOS", activeCount.toString(), Modifier.weight(1f))
                    SummaryTile("FINALIZADOS", finishedCount.toString(), Modifier.weight(1f))
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Buscar por título, distrito o ciudad") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = scheme.primary) },
                    singleLine = true,
                    shape = RoundedCornerShape(50)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    JobsFilter.entries.forEach { filter ->
                        val count = when (filter) {
                            JobsFilter.ALL -> allJobs.size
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

            if (visibleJobs.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = CircleShape, color = scheme.primary.copy(alpha = .12f)) {
                        Icon(Icons.Default.WorkOutline, null, tint = scheme.primary, modifier = Modifier.padding(20.dp).size(34.dp))
                    }
                    Text("No hay trabajos en esta vista", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Prueba otro filtro o reserva un paquete desde Inicio.", color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = WorknowTokens.ScreenHorizontalPadding, end = WorknowTokens.ScreenHorizontalPadding, top = 2.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(visibleJobs, key = { it.id }) { job ->
                        val statusColor = when (job.status.lowercase()) {
                            "completed" -> WorknowTokens.Success
                            "cancelled", "disputed", "expired" -> scheme.error
                            else -> scheme.primary
                        }
                        val pendingExtras = job.extraItems.count { it.status == ExtraItemStatus.PENDING }
                        val doneChecklist = job.checklist.count { it.done }

                        Surface(
                            onClick = { onOpenJob(job.id) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                            color = cardSurface,
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f))
                        ) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(color = statusColor.copy(alpha = .14f), shape = RoundedCornerShape(50)) {
                                        Text(
                                            job.statusLabel(),
                                            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            color = statusColor,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Surface(color = scheme.surfaceContainerLow, shape = RoundedCornerShape(50)) {
                                        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Icon(Icons.Default.VerifiedUser, null, tint = scheme.primary, modifier = Modifier.size(13.dp))
                                            Text("PIN ${job.safetyPin}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(job.createdAt, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                }

                                Text(job.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                if (job.description.isNotBlank()) {
                                    Text(job.description, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (job.quotes.isNotEmpty()) {
                                        Text("${job.quotes.size} ofertas", style = MaterialTheme.typography.labelSmall, color = scheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                    if (pendingExtras > 0) {
                                        Text("$pendingExtras extra pendiente", style = MaterialTheme.typography.labelSmall, color = scheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                    if (job.checklist.isNotEmpty()) {
                                        Text("Checklist $doneChecklist/${job.checklist.size}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                                    }
                                }

                                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .4f))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocationOn, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${job.district}, ${job.city.substringBefore(',')}", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                    Spacer(Modifier.weight(1f))
                                    Text("S/ ${"%.0f".format(job.price)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = scheme.primary)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Default.ChevronRight, null, tint = scheme.primary)
                                }
                            }
                        }
                    }

                    if (providerBookings.isNotEmpty()) {
                        item {
                            Text(
                                "TRABAJOS ASIGNADOS A TI",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        items(providerBookings, key = { "booking-${it.id}" }) { booking ->
                            ProviderBookingCard(
                                booking = booking,
                                busy = bookingActionBusy == booking.jobId,
                                onAdvance = { next ->
                                    bookingActionBusy = booking.jobId
                                    scope.launch {
                                        runCatching { auth.advanceProviderJob(booking.jobId, next) }
                                        refresh()
                                        bookingActionBusy = null
                                    }
                                }
                            )
                        }
                    }

                    if (availableJobs.isNotEmpty()) {
                        item {
                            Text(
                                "OPORTUNIDADES PARA PROFESIONALES",
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.primary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        items(availableJobs, key = { "available-${it.id}" }) { job ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                                colors = CardDefaults.cardColors(containerColor = cardSurface),
                                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f))
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(job.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(job.description, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, maxLines = 3)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LocationOn, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(job.city, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                        Spacer(Modifier.weight(1f))
                                        Text("S/ ${job.offeredPrice}", color = scheme.primary, fontWeight = FontWeight.ExtraBold)
                                    }
                                    Button(
                                        onClick = {
                                            bookingActionBusy = "claim-${job.id}"
                                            scope.launch {
                                                runCatching { auth.claimJobPriority(job.id) }
                                                refresh()
                                                bookingActionBusy = null
                                            }
                                        },
                                        enabled = bookingActionBusy != "claim-${job.id}",
                                        shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                                        modifier = Modifier.fillMaxWidth().height(WorknowTokens.ControlHeight)
                                    ) {
                                        Text("Unirme a la cola", fontWeight = FontWeight.Bold)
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
        color = worknowCardSurface(),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 13.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun ProviderBookingCard(
    booking: NativeBooking,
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
        colors = CardDefaults.cardColors(containerColor = worknowCardSurface()),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(booking.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(booking.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(booking.city, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.weight(1f))
                Text("S/ ${booking.agreedPrice}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
            }
            if (next != null) {
                Button(
                    onClick = { onAdvance(next.first) },
                    enabled = !busy,
                    shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                    modifier = Modifier.fillMaxWidth().height(WorknowTokens.ControlHeight)
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(next.second, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
