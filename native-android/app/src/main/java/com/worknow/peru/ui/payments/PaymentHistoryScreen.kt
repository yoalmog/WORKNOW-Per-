package com.worknow.peru.ui.payments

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
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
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
import com.worknow.peru.auth.NativePayment
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentHistoryScreen(auth: SupabaseAuth, onBack: () -> Unit) {
    var payments by remember { mutableStateOf<List<NativePayment>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun refresh() {
        loading = true
        error = null
        scope.launch {
            try { payments = auth.myPayments() }
            catch (e: Exception) { error = e.message ?: "No se pudo cargar el historial." }
            finally { loading = false }
        }
    }
    LaunchedEffect(auth) { refresh() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Pagos e historial", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") }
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
            Modifier.fillMaxSize().padding(padding)
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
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
                            Text("WORKNOW  /  PAGOS", Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(10.dp).size(22.dp))
                        }
                    }
                    Text("Tus movimientos,\nclaros y verificados.", style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Black, lineHeight = 29.sp)
                    Text("Información de solo lectura sincronizada con tu cuenta.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .85f))
                }
            }

            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                error != null -> Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("No pudimos cargar tus pagos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                        Button(onClick = { refresh() }, shape = RoundedCornerShape(WorknowTokens.RadiusControl)) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Reintentar", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                payments.isEmpty() -> Card(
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
                            Icon(Icons.Default.ReceiptLong, contentDescription = null,
                                modifier = Modifier.padding(18.dp).size(34.dp),
                                tint = MaterialTheme.colorScheme.primary)
                        }
                        Text("Aún no tienes pagos registrados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Aquí aparecerán los pagos asociados a tus trabajos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                        Button(
                            onClick = { refresh() },
                            shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                            modifier = Modifier.padding(top = 6.dp).height(WorknowTokens.ControlHeight)
                        ) { Text("Actualizar", fontWeight = FontWeight.Bold) }
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(payments, key = { it.id }) { payment -> PaymentCard(payment) }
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
    val method = if (payment.method == "cash") "Efectivo" else "Digital"
    val date = payment.paidAt ?: payment.createdAt
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(color = statusColor.copy(alpha = .12f), shape = RoundedCornerShape(50)) {
                    Text(status, Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .7f), shape = RoundedCornerShape(50)) {
                    Text(if (payment.isPayer) "Cliente" else "Profesional",
                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold)
                }
            }
            Text("${payment.currency} ${payment.grossAmount}",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .5f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Método: $method", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.WorkOutline, contentDescription = null, modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Trabajo: ${payment.bookingId.take(8).uppercase()}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (date.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(date.replace('T', ' ').take(16),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
