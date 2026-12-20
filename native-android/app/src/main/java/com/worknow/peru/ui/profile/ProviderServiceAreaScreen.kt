package com.worknow.peru.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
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
fun ProviderServiceAreaScreen(auth: SupabaseAuth, onBack: () -> Unit) {
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(auth) {
        try {
            val saved = auth.myPublicServiceArea()
            if (saved != null) {
                latitude = saved.latitude.toString()
                longitude = saved.longitude.toString()
                visible = saved.visible
            }
        } catch (e: Exception) {
            error = e.message ?: "No se pudo cargar tu preferencia de zona pública."
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Área pública de servicio", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Volver") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(WorknowTokens.ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(shape = RoundedCornerShape(WorknowTokens.RadiusCard), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Comparte tu zona, no tu dirección", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(
                        "Si eres profesional verificado, puedes mostrar un punto aproximado en el mapa. WORKNOW redondea las coordenadas en el servidor; nunca se consulta tu ubicación privada exacta.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            OutlinedTextField(
                value = latitude, onValueChange = { latitude = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Latitud aproximada") },
                supportingText = { Text("Entre -90 y 90. Usa un punto aproximado, no tu dirección exacta.") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
            )
            OutlinedTextField(
                value = longitude, onValueChange = { longitude = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Longitud aproximada") },
                supportingText = { Text("Entre -180 y 180. Usa un punto aproximado, no tu dirección exacta.") },
                singleLine = true,
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
            )
            Card(shape = RoundedCornerShape(WorknowTokens.RadiusControl), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Mostrar mi zona en el mapa", fontWeight = FontWeight.Bold)
                        Text("Solo visible para usuarios autenticados cuando tu perfil está verificado y acepta trabajos.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = visible, onCheckedChange = { visible = it })
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            Button(
                onClick = {
                    val lat = latitude.toDoubleOrNull()
                    val lon = longitude.toDoubleOrNull()
                    if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                        error = "Ingresa una latitud entre -90 y 90 y una longitud entre -180 y 180."
                    } else {
                        busy = true; error = null; message = null
                        scope.launch {
                            try {
                                auth.saveMyPublicServiceArea(lat, lon, visible)
                                message = if (visible) "Tu zona aproximada se guardó." else "La zona dejó de mostrarse en el mapa."
                            } catch (e: Exception) {
                                error = e.message ?: "No se pudo guardar la zona. Verifica que tu perfil esté aprobado."
                            } finally { busy = false }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                else Text("GUARDAR PREFERENCIA", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}
