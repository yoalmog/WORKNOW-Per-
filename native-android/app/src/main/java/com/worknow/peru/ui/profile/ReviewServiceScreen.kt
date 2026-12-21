package com.worknow.peru.ui.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewServiceScreen(
    provider: SupabaseAuth.ProviderResult,
    auth: SupabaseAuth,
    onBack: () -> Unit
) {
    var bookings by remember(provider.userId) { mutableStateOf<List<SupabaseAuth.ReviewableBooking>>(emptyList()) }
    var selectedBooking by remember(provider.userId) { mutableStateOf<String?>(null) }
    var rating by remember(provider.userId) { mutableIntStateOf(5) }
    var comment by remember(provider.userId) { mutableStateOf("") }
    var photo by remember(provider.userId) { mutableStateOf<Uri?>(null) }
    var loading by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var success by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { photo = it }

    LaunchedEffect(provider.userId) {
        try {
            bookings = auth.reviewableBookings(provider.userId)
            selectedBooking = bookings.firstOrNull()?.bookingId
        } catch (e: Exception) {
            error = e.message ?: "No se pudieron cargar los trabajos completados."
        } finally { loading = false }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Calificar servicio", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(shape = RoundedCornerShape(WorknowTokens.RadiusCard), colors = CardDefaults.cardColors(containerColor = scheme.primary)) {
                Column(
                    Modifier.fillMaxWidth().background(
                        androidx.compose.ui.graphics.Brush.linearGradient(listOf(scheme.primary, scheme.primary.copy(alpha = .88f)))
                    ).padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("TU OPINIÓN CUENTA", color = scheme.onPrimary.copy(alpha = .78f), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text("¿Cómo fue tu experiencia?", color = scheme.onPrimary, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
                    Text("Ayuda a otros clientes a elegir profesionales de confianza.", color = scheme.onPrimary.copy(alpha = .9f), style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(shape = CircleShape, color = scheme.primaryContainer, modifier = Modifier.size(48.dp)) {
                            if (provider.avatarUrl != null) AsyncImage(provider.avatarUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            else Box(contentAlignment = Alignment.Center) { Text(provider.displayName.take(1).uppercase(), color = scheme.onPrimaryContainer, fontWeight = FontWeight.Bold) }
                        }
                        Column {
                            Text(provider.displayName, color = scheme.onPrimary, fontWeight = FontWeight.Bold)
                            Text(provider.headline, color = scheme.onPrimary.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Trabajo completado", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("Solo puedes calificar reservas que hayan sido completadas.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (loading) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = scheme.primary) }
                    else if (bookings.isEmpty()) {
                        Text("No tienes trabajos pendientes de calificación con este profesional.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        ExposedDropdownMenuBox(expanded = menuExpanded, onExpandedChange = { menuExpanded = !menuExpanded }) {
                            OutlinedTextField(
                                value = bookings.firstOrNull { it.bookingId == selectedBooking }?.completedAt?.take(10)?.let { "Trabajo completado · $it" } ?: "Selecciona un trabajo",
                                onValueChange = {}, readOnly = true, modifier = Modifier.fillMaxWidth().menuAnchor(),
                                label = { Text("Reserva") }, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(menuExpanded) },
                                shape = RoundedCornerShape(14.dp)
                            )
                            ExposedDropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                bookings.forEach { booking ->
                                    DropdownMenuItem(
                                        text = { Text("Trabajo completado · ${booking.completedAt?.take(10) ?: booking.bookingId.take(8)}") },
                                        onClick = { selectedBooking = booking.bookingId; menuExpanded = false }
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Tu calificación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        (1..5).forEach { value ->
                            IconButton(onClick = { rating = value }, modifier = Modifier.size(52.dp)) {
                                Icon(Icons.Default.Star, contentDescription = "$value estrellas",
                                    tint = if (value <= rating) WorknowTokens.RatingGold else scheme.outlineVariant,
                                    modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                    Text(
                        when(rating) { 1 -> "Mala experiencia"; 2 -> "Podría mejorar"; 3 -> "Experiencia correcta"; 4 -> "Muy buen servicio"; else -> "¡Excelente servicio!" },
                        Modifier.fillMaxWidth(), color = scheme.primary, fontWeight = FontWeight.Bold,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    OutlinedTextField(
                        value = comment, onValueChange = { if(it.length <= 1500) comment = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Cuéntanos más (opcional)") },
                        placeholder = { Text("¿Qué te gustó del servicio?") }, minLines = 4, maxLines = 6,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.CameraAlt, null); Spacer(Modifier.width(8.dp)); Text(if(photo == null) "Adjuntar una foto (opcional)" else "Cambiar foto")
                    }
                    photo?.let {
                        AsyncImage(it, "Vista previa de la foto", Modifier.fillMaxWidth().height(180.dp), contentScale = ContentScale.Crop)
                        TextButton(onClick = { photo = null }) { Text("Quitar foto") }
                    }
                    Text("JPG, PNG o WEBP · Máximo 5 MB", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    if(success) Text("¡Gracias! Tu reseña verificada fue publicada.", color = scheme.primary, fontWeight = FontWeight.Bold)
                    Button(
                        onClick = {
                            val bookingId = selectedBooking ?: return@Button
                            submitting = true; error = null; success = false
                            scope.launch {
                                try {
                                    val photoPath = photo?.let { auth.uploadReviewPhoto(bookingId, it) }
                                    auth.submitProviderReview(provider.userId, bookingId, rating, comment, photoPath)
                                    success = true; comment = ""; photo = null; rating = 5
                                    bookings = auth.reviewableBookings(provider.userId)
                                    selectedBooking = bookings.firstOrNull()?.bookingId
                                } catch(e: Exception) { error = e.message ?: "No se pudo publicar la reseña." }
                                finally { submitting = false }
                            }
                        },
                        enabled = !loading && bookings.isNotEmpty() && selectedBooking != null && !submitting,
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = scheme.primary)
                    ) {
                        if(submitting) CircularProgressIndicator(Modifier.size(19.dp), color=scheme.onPrimary, strokeWidth=2.dp)
                        else Text("PUBLICAR RESEÑA", fontWeight = FontWeight.Bold)
                    }
                }
            }
            Text("Las reseñas se publican únicamente después de una reserva completada.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
    }
}
