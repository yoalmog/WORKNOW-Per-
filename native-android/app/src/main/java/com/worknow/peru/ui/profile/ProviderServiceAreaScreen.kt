package com.worknow.peru.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
                title = { Text("Área pública de servicio", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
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
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(50)) {
                            Text("WORKNOW  /  UBICACIÓN", Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(10.dp).size(22.dp))
                        }
                    }
                    Text("Comparte tu zona,\nno tu dirección", style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Black, lineHeight = 29.sp)
                    Text(
                        "Si eres profesional verificado, puedes mostrar un punto aproximado en el mapa. WORKNOW redondea las coordenadas en el servidor; nunca se consulta tu ubicación privada exacta.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .85f)
                    )
                }
            }
            OutlinedTextField(
                value = latitude, onValueChange = { latitude = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Latitud aproximada") },
                supportingText = { Text("Entre -90 y 90. Usa un punto aproximado, no tu dirección exacta.") },
                singleLine = true,
                shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
            )
            OutlinedTextField(
                value = longitude, onValueChange = { longitude = it }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Longitud aproximada") },
                supportingText = { Text("Entre -180 y 180. Usa un punto aproximado, no tu dirección exacta.") },
                singleLine = true,
                shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal)
            )
            Card(
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Mostrar mi zona en el mapa", fontWeight = FontWeight.Bold)
                        Text("Solo visible para usuarios autenticados cuando tu perfil está verificado y acepta trabajos.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = visible, onCheckedChange = { visible = it })
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            message?.let { Text(it, color = WorknowTokens.Success, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold) }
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
                modifier = Modifier.fillMaxWidth().height(WorknowTokens.ControlHeight),
                shape = RoundedCornerShape(WorknowTokens.RadiusControl)
            ) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                else Text("GUARDAR PREFERENCIA", fontWeight = FontWeight.Bold)
            }
        }
    }
}
