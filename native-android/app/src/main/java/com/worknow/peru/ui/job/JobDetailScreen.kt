package com.worknow.peru.ui.job

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worknow.peru.data.WorknowMarketplaceStore
import com.worknow.peru.ui.components.*
import com.worknow.peru.ui.theme.WorknowTokens
import com.worknow.peru.ui.theme.worknowCardSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobDetailScreen(
    jobId: String,
    onBack: () -> Unit,
    customerName: String = "Cliente WORKNOW"
) {
    val job = WorknowMarketplaceStore.jobs.firstOrNull { it.id == jobId }
        ?: WorknowMarketplaceStore.jobs.firstOrNull()
    val scheme = MaterialTheme.colorScheme
    val cardSurface = worknowCardSurface()
    val isProviderMode = WorknowMarketplaceStore.isProviderMode
    var showReceipt by remember { mutableStateOf(false) }
    var selectedPayMethod by remember(job?.id) { mutableStateOf(job?.paymentMethod ?: "yape") }
    var payRef by remember(job?.id) { mutableStateOf("") }

    if (job == null) {
        Scaffold(
            containerColor = scheme.background,
            topBar = {
                TopAppBar(
                    title = { Text("Detalle del trabajo", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Volver") }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cardSurface)
                )
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No se encontró el trabajo solicitado.", color = scheme.onSurfaceVariant)
            }
        }
        return
    }

    if (showReceipt) {
        JobReceiptDialog(
            job = job,
            customerName = customerName,
            onDismiss = { showReceipt = false }
        )
    }

    val statusLabel = when (job.status.lowercase()) {
        "searching", "published" -> "Buscando ofertas"
        "confirmed" -> "Profesional confirmado"
        "en_route" -> "En camino"
        "arrived" -> "Profesional llegó"
        "in_progress" -> "En progreso"
        "awaiting_customer_approval" -> "Esperando aprobación"
        "completed" -> "Completado"
        else -> job.status.replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    val nextAction = when {
        isProviderMode && job.status == "confirmed" -> "en_route" to "Salir hacia el domicilio"
        isProviderMode && job.status == "en_route" -> "arrived" to "Confirmar llegada"
        isProviderMode && job.status == "arrived" -> "in_progress" to "Iniciar trabajo"
        isProviderMode && job.status == "in_progress" -> "awaiting_customer_approval" to "Solicitar aprobación del cliente"
        !isProviderMode && job.status == "awaiting_customer_approval" -> "completed" to "Confirmar servicio completado"
        else -> null
    }

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cardSurface),
                    title = {
                        Column {
                            Text("Trabajo ${job.id}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(statusLabel, style = MaterialTheme.typography.labelSmall, color = scheme.primary, fontWeight = FontWeight.Bold)
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                        }
                    },
                    actions = {
                        FilterChip(
                            selected = isProviderMode,
                            onClick = { WorknowMarketplaceStore.isProviderMode = !isProviderMode },
                            label = { Text(if (isProviderMode) "Pro" else "Cliente", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) },
                            leadingIcon = {
                                Icon(if (isProviderMode) Icons.Default.Engineering else Icons.Default.Person, null, modifier = Modifier.size(16.dp))
                            }
                        )
                        IconButton(onClick = { showReceipt = true }) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = "Comprobante", tint = scheme.primary)
                        }
                    }
                )
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .4f))
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Summary Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = scheme.primary)
            ) {
                Column(
                    Modifier.fillMaxWidth().background(
                        Brush.linearGradient(listOf(scheme.primaryContainer, scheme.primary))
                    ).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = scheme.onPrimary.copy(alpha = .18f), shape = RoundedCornerShape(50)) {
                            Text(
                                "${job.category.uppercase()} · $statusLabel",
                                Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                color = scheme.onPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Text(
                            "S/ ${"%.2f".format(job.price)}",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Black,
                            color = scheme.onPrimary
                        )
                    }
                    Text(
                        job.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = scheme.onPrimary
                    )
                    if (job.description.isNotBlank()) {
                        Text(
                            job.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onPrimary.copy(alpha = .9f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.LocationOn, null, tint = scheme.onPrimary, modifier = Modifier.size(16.dp))
                        Text(
                            "${job.addressLine.ifBlank { job.district }}, ${job.city}",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onPrimary.copy(alpha = .92f)
                        )
                    }
                    job.activeProvider?.let { pro ->
                        Surface(color = scheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(12.dp)) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Verified, null, tint = scheme.onPrimary, modifier = Modifier.size(18.dp))
                                Text(
                                    "${pro.name} · ${pro.trade} (★ ${pro.rating})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Quick status advancement button
            nextAction?.let { (nextStatus, btnLabel) ->
                Button(
                    onClick = { WorknowMarketplaceStore.advanceJobStatus(job.id, nextStatus) },
                    modifier = Modifier.fillMaxWidth().height(WorknowTokens.ControlHeight),
                    shape = RoundedCornerShape(WorknowTokens.RadiusControl)
                ) {
                    Icon(Icons.Default.ArrowForward, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(btnLabel, fontWeight = FontWeight.Bold)
                }
            }

            // (6) 4-digit Arrival Safety PIN + Live Route MapLibre tracking
            SafetyPinAndTrackingCard(
                job = job,
                isProviderMode = isProviderMode,
                onVerifyPin = { pin -> WorknowMarketplaceStore.verifyPin(job.id, pin) }
            )

            // (3) Multi-quote Bidding Card
            JobQuotesCard(
                job = job,
                isProviderMode = isProviderMode,
                onRequestSampleQuotes = { WorknowMarketplaceStore.requestSampleQuotes(job.id) },
                onAcceptQuote = { quote -> WorknowMarketplaceStore.acceptQuote(job.id, quote.id) },
                onSubmitProviderQuote = { p, eta, note -> WorknowMarketplaceStore.submitProviderQuote(job.id, p, eta, note) }
            )

            // (4a) Mid-Job Extra Items Approval
            ExtraItemsCard(
                job = job,
                isProviderMode = isProviderMode,
                onAddExtra = { label, qty, unitPrice -> WorknowMarketplaceStore.addExtraItem(job.id, label, qty, unitPrice) },
                onRespondExtra = { itemId, approved -> WorknowMarketplaceStore.respondExtraItem(job.id, itemId, approved) }
            )

            // (4b) Checklist & Completion Photos
            JobChecklistCard(
                job = job,
                isProviderMode = isProviderMode,
                onToggleItem = { itemId -> WorknowMarketplaceStore.toggleChecklistItem(job.id, itemId) },
                onAddItem = { label -> WorknowMarketplaceStore.addChecklistItem(job.id, label) },
                onAddPhotoUri = { uri -> WorknowMarketplaceStore.addCompletionPhoto(job.id, uri) },
                onRemovePhotoUri = { uri -> WorknowMarketplaceStore.removeCompletionPhoto(job.id, uri) }
            )

            // (5a) Digital Signature Pad
            SignaturePadCard(
                defaultSignerName = customerName,
                signature = job.customerSignature,
                readOnly = isProviderMode && job.customerSignature == null,
                onSaveSignature = { name, strokes -> WorknowMarketplaceStore.saveSignature(job.id, name, strokes) }
            )

            // (5b) Payment Confirmation & Printable Receipt
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = cardSurface),
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f))
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Payments, null, tint = scheme.primary, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Pago y comprobante", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        if (job.paymentRecorded) {
                            Surface(color = WorknowTokens.SuccessContainer, shape = RoundedCornerShape(50)) {
                                Text("Pagado", Modifier.padding(horizontal = 9.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = WorknowTokens.OnSuccessContainer)
                            }
                        }
                    }

                    if (!job.paymentRecorded) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("yape" to "Yape", "plin" to "Plin", "cash" to "Efectivo").forEach { (id, label) ->
                                FilterChip(
                                    selected = selectedPayMethod == id,
                                    onClick = { selectedPayMethod = id },
                                    label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        OutlinedTextField(
                            value = payRef,
                            onValueChange = { payRef = it },
                            label = { Text("Código de operación (opcional)") },
                            placeholder = { Text("Ej. YP-948210") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { WorknowMarketplaceStore.recordPayment(job.id, selectedPayMethod, payRef) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Registrar pago · S/ ${"%.2f".format(job.price)}", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            "Pagado con ${job.paymentMethod.uppercase()} · Ref: ${job.paymentRef}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WorknowTokens.Success,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { showReceipt = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Print, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Ver comprobante / Imprimir", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // (7) Chronological Activity Timeline
            JobTimelineCard(job = job)

            Spacer(Modifier.height(12.dp))
        }
    }
}
