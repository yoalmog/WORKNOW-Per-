package com.worknow.peru.ui.payments

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.worknow.peru.auth.NativePayment
import com.worknow.peru.auth.SupabaseAuth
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
                }
            )
        }
    ) { padding ->
        when {
            loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            error != null -> Column(
                Modifier.fillMaxSize().padding(padding).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                Text("No pudimos cargar tus pagos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                Button(onClick = { refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Text("Reintentar")
                }
            }
            payments.isEmpty() -> Column(
                Modifier.fillMaxSize().padding(padding).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
            ) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(42.dp),
                    tint = MaterialTheme.colorScheme.primary)
                Text("Aún no tienes pagos registrados", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Aquí aparecerán los pagos asociados a tus trabajos.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { refresh() }) { Text("Actualizar") }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Tus movimientos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("Información de solo lectura sincronizada con tu cuenta.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                items(payments, key = { it.id }) { payment -> PaymentCard(payment) }
            }
        }
    }
}

@Composable
private fun PaymentCard(payment: NativePayment) {
    val status = when (payment.status.lowercase()) {
        "approved" -> "Aprobado"
        "pending", "created" -> "Pendiente"
        "rejected" -> "Rechazado"
        "refunded" -> "Reembolsado"
        "cash_reported" -> "Efectivo reportado"
        "cash_confirmed" -> "Efectivo confirmado"
        "charged_back" -> "Contracargo"
        else -> payment.status.replace('_', ' ')
    }
    val method = if (payment.method == "cash") "Efectivo" else "Digital"
    val date = payment.paidAt ?: payment.createdAt
    Card(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(status, style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(if (payment.isPayer) "Cliente" else "Profesional",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(payment.currency + " " + payment.grossAmount,
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
            Text("Método: " + method, style = MaterialTheme.typography.bodyMedium)
            Text("Trabajo: " + payment.bookingId.take(8),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (date.isNotBlank()) Text("Fecha: " + date.replace('T', ' ').take(16),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
