package com.worknow.peru.ui.payments

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WorkOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worknow.peru.auth.NativePayment
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.data.WorknowMarketplaceStore
import com.worknow.peru.ui.theme.WorknowTokens
import com.worknow.peru.ui.theme.worknowCardSurface
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentHistoryScreen(auth: SupabaseAuth, onBack: () -> Unit) {
    val context = LocalContext.current
    var remotePayments by remember { mutableStateOf<List<NativePayment>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val cardSurface = worknowCardSurface()

    val csvExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(WorknowMarketplaceStore.buildPaymentsCsv().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                exportStatus = "CSV de pagos exportado correctamente."
            }.onFailure {
                exportStatus = "No se pudo guardar el archivo CSV."
            }
        }
    }

    fun refresh() {
        loading = true
        scope.launch {
            runCatching { auth.myPayments() }.onSuccess { remotePayments = it }
            loading = false
        }
    }

    LaunchedEffect(auth) { refresh() }

    val mergedPayments = remember(WorknowMarketplaceStore.payments, remotePayments) {
        val localAsNative = WorknowMarketplaceStore.payments.map { p ->
            NativePayment(
                id = p.id,
                bookingId = p.jobId,
                method = p.method,
                status = p.status,
                grossAmount = "%.2f".format(p.grossAmount),
                currency = "S/",
                isPayer = true,
                paidAt = p.createdAt,
                createdAt = p.createdAt
            )
        }
        val localIds = localAsNative.map { it.id }.toSet()
        localAsNative + remotePayments.filterNot { it.id in localIds }
    }

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Pagos e historial", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
                },
                actions = {
                    IconButton(
                        onClick = { csvExporter.launch("worknow_pagos_peru.csv") },
                        enabled = mergedPayments.isNotEmpty()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Exportar CSV", tint = scheme.primary)
                    }
                    IconButton(onClick = { refresh() }, enabled = !loading) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = scheme.primary)
            ) {
                Column(
                    Modifier.fillMaxWidth().background(
                        Brush.linearGradient(listOf(scheme.primaryContainer, scheme.primary))
                    ).padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = scheme.onPrimary.copy(alpha = .16f), shape = RoundedCornerShape(50)) {
                            Text(
                                "WORKNOW  /  PAGOS",
                                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = scheme.onPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        FilledTonalButton(
                            onClick = { csvExporter.launch("worknow_pagos_peru.csv") },
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Exportar CSV", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        "Tus movimientos,\nclaros y verificados.",
                        style = MaterialTheme.typography.headlineSmall,
                        color = scheme.onPrimary,
                        fontWeight = FontWeight.Black,
                        lineHeight = 29.sp
                    )
                    Text(
                        "${mergedPayments.size} movimientos listos para exportar en CSV.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onPrimary.copy(alpha = .88f)
                    )
                }
            }

            exportStatus?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WorknowTokens.SuccessContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        msg,
                        Modifier.padding(12.dp),
                        color = WorknowTokens.OnSuccessContainer,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (loading && mergedPayments.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (mergedPayments.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                    colors = CardDefaults.cardColors(containerColor = cardSurface),
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f))
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(shape = CircleShape, color = scheme.primary.copy(alpha = .12f)) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.padding(18.dp).size(34.dp), tint = scheme.primary)
                        }
                        Text("Aún no tienes pagos registrados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Aquí aparecerán los pagos asociados a tus trabajos.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(mergedPayments, key = { it.id }) { payment -> PaymentCard(payment) }
                }
            }
        }
    }
}

@Composable
private fun PaymentCard(payment: NativePayment) {
    val rawStatus = payment.status.lowercase()
    val status = when (rawStatus) {
        "approved" -> "Aprobado"
        "pending", "created" -> "Pendiente"
        "rejected" -> "Rechazado"
        "refunded" -> "Reembolsado"
        "cash_reported" -> "Efectivo reportado"
        "cash_confirmed" -> "Efectivo confirmado"
        "charged_back" -> "Contracargo"
        else -> payment.status.replace('_', ' ')
    }
    val statusColor = when (rawStatus) {
        "approved", "cash_confirmed" -> WorknowTokens.Success
        "rejected", "charged_back" -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    val method = when (payment.method.lowercase()) {
        "cash" -> "Efectivo"
        "yape" -> "Yape"
        "plin" -> "Plin"
        else -> "Digital"
    }
    val date = payment.paidAt ?: payment.createdAt
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = worknowCardSurface()),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = statusColor.copy(alpha = .12f), shape = RoundedCornerShape(50)) {
                    Text(
                        status,
                        Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .7f), shape = RoundedCornerShape(50)) {
                    Text(
                        if (payment.isPayer) "Cliente" else "Profesional",
                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Text(
                "${payment.currency} ${payment.grossAmount}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Método: $method", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.WorkOutline, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Trabajo: ${payment.bookingId.take(10).uppercase()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (date.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(date.replace('T', ' ').take(16), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
