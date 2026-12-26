package com.worknow.peru.ui.components

import android.content.Context
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.worknow.peru.data.*
import com.worknow.peru.ui.theme.WorknowTokens
import com.worknow.peru.ui.theme.worknowCardSurface
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.annotations.PolylineOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import kotlin.math.roundToInt

/* --------------------------------------------------------------------------
 * Multi-Quote Bidding Card
 * -------------------------------------------------------------------------- */
@Composable
fun JobQuotesCard(
    job: MarketplaceJob,
    isProviderMode: Boolean,
    onRequestQuotes: () -> Unit,
    onAcceptQuote: (JobQuote) -> Unit,
    onSubmitProviderQuote: (Double, String, String) -> Unit
) {
    val quotes = job.quotes
    val isOpen = job.status == "searching" || job.status == "published"
    if (!isOpen && quotes.isEmpty()) return

    var priceInput by remember(job.id) { mutableStateOf(job.price.toInt().toString()) }
    var etaInput by remember(job.id) { mutableStateOf("20 min") }
    var noteInput by remember(job.id) { mutableStateOf("") }
    val bestPrice = if (quotes.size > 1) quotes.minOf { it.price } else -1.0
    val topRating = if (quotes.size > 1) quotes.maxOf { it.rating } else -1.0
    val scheme = MaterialTheme.colorScheme

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = worknowCardSurface()),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Gavel, null, tint = scheme.primary, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Cotizaciones (${quotes.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Compara ofertas en soles y elige al profesional",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                if (!isProviderMode && isOpen && quotes.isEmpty()) {
                    FilledTonalButton(onClick = onRequestQuotes, shape = RoundedCornerShape(50)) {
                        Text("Solicitar ofertas")
                    }
                }
            }

            if (quotes.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Aún no hay cotizaciones. Solicita ofertas de profesionales cercanos o cambia a modo Profesional para ofertar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                quotes.forEach { q ->
                    val accepted = q.status == QuoteStatus.ACCEPTED
                    val declined = q.status == QuoteStatus.DECLINED
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            accepted -> WorknowTokens.SuccessContainer.copy(alpha = .45f)
                            declined -> scheme.surfaceContainerLow.copy(alpha = .5f)
                            else -> scheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            1.dp,
                            if (accepted) WorknowTokens.Success.copy(alpha = .5f) else scheme.outlineVariant.copy(alpha = .4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(q.providerName, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Text(
                                    "S/ ${"%.0f".format(q.price)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = scheme.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (q.price == bestPrice && !declined) {
                                    Surface(color = scheme.secondaryContainer, shape = RoundedCornerShape(50)) {
                                        Text("Mejor precio", Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = scheme.onSecondaryContainer)
                                    }
                                }
                                if (q.rating == topRating && !declined) {
                                    Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(50)) {
                                        Text("Top ★ ${q.rating}", Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color(0xFF92400E))
                                    }
                                }
                                Text("${q.trade} · ${q.eta}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (q.note.isNotBlank()) {
                                Text(q.note, style = MaterialTheme.typography.bodySmall, color = scheme.onSurface)
                            }
                            if (accepted) {
                                Text("✓ Cotización aceptada", color = WorknowTokens.Success, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            } else if (!isProviderMode && isOpen && !declined) {
                                Button(
                                    onClick = { onAcceptQuote(q) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Aceptar cotización · S/ ${"%.0f".format(q.price)}", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (isProviderMode && isOpen) {
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .4f))
                Text("Enviar nueva propuesta", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Oferta (S/)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = etaInput,
                        onValueChange = { etaInput = it },
                        label = { Text("Llegada") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = noteInput,
                    onValueChange = { noteInput = it },
                    label = { Text("Nota para el cliente") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val p = priceInput.toDoubleOrNull() ?: job.price
                        onSubmitProviderQuote(p, etaInput, noteInput)
                        noteInput = ""
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Enviar cotización", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/* --------------------------------------------------------------------------
 * 4-Digit Arrival Safety PIN + Live Route Tracking
 * -------------------------------------------------------------------------- */
@Composable
fun SafetyPinAndTrackingCard(
    job: MarketplaceJob,
    isProviderMode: Boolean,
    onVerifyPin: (String) -> Boolean
) {
    val active = job.status in setOf("confirmed", "en_route", "arrived", "in_progress", "awaiting_customer_approval")
    if (!active) return

    val scheme = MaterialTheme.colorScheme
    val clipboard = LocalClipboardManager.current
    var pinInput by remember(job.id) { mutableStateOf("") }
    var pinError by remember(job.id) { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }

    val initialProgress = when (job.status) {
        "arrived", "in_progress", "awaiting_customer_approval", "completed" -> 1f
        "en_route" -> 0.42f
        else -> 0.14f
    }
    var progress by remember(job.id, job.status) { mutableFloatStateOf(initialProgress) }
    var playing by remember(job.id, job.status) { mutableStateOf(job.status == "en_route") }

    LaunchedEffect(playing, progress) {
        if (playing && progress < 1f) {
            delay(850)
            progress = (progress + 0.06f).coerceAtMost(1f)
            if (progress >= 1f) playing = false
        }
    }

    val currentPos = remember(job.providerStart, job.destination, progress) {
        GeoPoint(
            job.providerStart.latitude + (job.destination.latitude - job.providerStart.latitude) * progress,
            job.providerStart.longitude + (job.destination.longitude - job.providerStart.longitude) * progress
        )
    }
    val kmLeft = remember(currentPos, job.destination) {
        WorknowMarketplaceStore.haversineKm(currentPos, job.destination)
    }
    val minsLeft = (kmLeft * 5.2).roundToInt().coerceAtLeast(0)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = worknowCardSurface()),
        border = BorderStroke(1.dp, scheme.primary.copy(alpha = .35f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(color = scheme.secondaryContainer, shape = CircleShape, modifier = Modifier.size(36.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Navigation, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Ruta en vivo y PIN de seguridad", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        if (progress >= 1f) "Profesional en el domicilio"
                        else "${"%.1f".format(kmLeft)} km · ETA $minsLeft min",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (progress >= 1f) WorknowTokens.Success else scheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (job.status in setOf("confirmed", "en_route")) {
                    IconButton(onClick = {
                        if (progress >= 1f) progress = 0.05f
                        playing = !playing
                    }) {
                        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (playing) "Pausar seguimiento" else "Actualizar seguimiento", tint = scheme.primary)
                    }
                    IconButton(onClick = { playing = false; progress = 0.05f }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reiniciar ruta")
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                color = if (progress >= 1f) WorknowTokens.Success else scheme.primary,
                trackColor = scheme.surfaceContainerHigh
            )

            LiveRouteMapLibreView(
                start = job.providerStart,
                current = currentPos,
                destination = job.destination,
                providerName = job.activeProvider?.name ?: "Profesional",
                modifier = Modifier.fillMaxWidth().height(175.dp).clip(RoundedCornerShape(14.dp))
            )

            // 4-Digit Arrival PIN block
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = scheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.VerifiedUser, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                        Text("PIN DE LLEGADA (4 DÍGITOS)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, color = scheme.primary)
                        Spacer(Modifier.weight(1f))
                        if (job.pinVerified) {
                            Surface(color = WorknowTokens.SuccessContainer, shape = RoundedCornerShape(50)) {
                                Text("✓ Verificado", Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = WorknowTokens.OnSuccessContainer)
                            }
                        }
                    }

                    if (!isProviderMode) {
                        Text("Comparte este PIN solo cuando el profesional llegue a tu puerta.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = scheme.surface,
                                border = BorderStroke(1.dp, scheme.primary.copy(alpha = .4f))
                            ) {
                                Text(
                                    job.safetyPin,
                                    Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 4.sp,
                                    color = scheme.primary
                                )
                            }
                            OutlinedButton(onClick = {
                                clipboard.setText(AnnotatedString(job.safetyPin))
                                copied = true
                            }) {
                                Icon(if (copied) Icons.Default.Check else Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (copied) "Copiado" else "Copiar PIN")
                            }
                        }
                    } else if (job.pinVerified) {
                        Text("PIN ${job.safetyPin} verificado correctamente.", color = WorknowTokens.Success, fontWeight = FontWeight.Bold)
                    } else {
                        Text("Ingresa el PIN de 4 dígitos del cliente para iniciar el trabajo.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = pinInput,
                                onValueChange = {
                                    pinInput = it.filter(Char::isDigit).take(4)
                                    pinError = false
                                },
                                placeholder = { Text("0000") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val ok = onVerifyPin(pinInput)
                                    pinError = !ok
                                    if (ok) pinInput = ""
                                },
                                enabled = pinInput.length == 4,
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Verificar PIN", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (pinError) {
                            Text("PIN incorrecto. Verifica con el cliente.", color = scheme.error, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveRouteMapLibreView(
    start: GeoPoint,
    current: GeoPoint,
    destination: GeoPoint,
    providerName: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var mapInstance by remember { mutableStateOf<MapLibreMap?>(null) }

    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply {
            onCreate(Bundle())
            getMapAsync { map ->
                map.setStyle("https://tiles.openfreemap.org/styles/liberty") {
                    mapInstance = map
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(destination.latitude, destination.longitude))
                        .zoom(13.5)
                        .build()
                }
            }
        }
    }

    DisposableEffect(mapView, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        mapView.onStart()
        mapView.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    LaunchedEffect(mapInstance, current, destination) {
        val map = mapInstance ?: return@LaunchedEffect
        map.clear()
        map.addPolyline(
            PolylineOptions()
                .add(LatLng(start.latitude, start.longitude), LatLng(destination.latitude, destination.longitude))
                .color(android.graphics.Color.parseColor("#94A3B8"))
                .width(4f)
        )
        map.addPolyline(
            PolylineOptions()
                .add(LatLng(current.latitude, current.longitude), LatLng(destination.latitude, destination.longitude))
                .color(android.graphics.Color.parseColor("#C2410C"))
                .width(5f)
        )
        map.addMarker(MarkerOptions().position(LatLng(destination.latitude, destination.longitude)).title("Destino del trabajo"))
        map.addMarker(MarkerOptions().position(LatLng(current.latitude, current.longitude)).title(providerName))
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}

/* --------------------------------------------------------------------------
 * Mid-Job Extra Items Approval Card
 * -------------------------------------------------------------------------- */
@Composable
fun ExtraItemsCard(
    job: MarketplaceJob,
    isProviderMode: Boolean,
    onAddExtra: (String, Int, Double) -> Unit,
    onRespondExtra: (String, Boolean) -> Unit
) {
    val items = job.extraItems
    val canAdd = isProviderMode && job.status != "completed"
    if (items.isEmpty() && !canAdd) return

    var label by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("1") }
    var unitPrice by remember { mutableStateOf("") }
    val approvedTotal = items.filter { it.status == ExtraItemStatus.APPROVED }.sumOf { it.qty * it.unitPrice }
    val scheme = MaterialTheme.colorScheme

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = worknowCardSurface()),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AddShoppingCart, null, tint = scheme.primary, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Materiales y extras en obra", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Solo se suman al total si el cliente aprueba", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
                if (approvedTotal > 0) {
                    Surface(color = WorknowTokens.SuccessContainer, shape = RoundedCornerShape(50)) {
                        Text("+S/ ${"%.0f".format(approvedTotal)}", Modifier.padding(horizontal = 9.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = WorknowTokens.OnSuccessContainer)
                    }
                }
            }

            items.forEach { item ->
                val lineTotal = item.qty * item.unitPrice
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = when (item.status) {
                        ExtraItemStatus.APPROVED -> WorknowTokens.SuccessContainer.copy(alpha = .4f)
                        ExtraItemStatus.REJECTED -> scheme.surfaceContainerLow.copy(alpha = .5f)
                        ExtraItemStatus.PENDING -> scheme.secondaryContainer.copy(alpha = .5f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(item.label, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text("${item.qty} × S/ ${"%.0f".format(item.unitPrice)} = S/ ${"%.0f".format(lineTotal)}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            val badgeText = when (item.status) {
                                ExtraItemStatus.APPROVED -> "Aprobado"
                                ExtraItemStatus.REJECTED -> "Rechazado"
                                ExtraItemStatus.PENDING -> "Pendiente de aprobación"
                            }
                            Text(
                                badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = when (item.status) {
                                    ExtraItemStatus.APPROVED -> WorknowTokens.Success
                                    ExtraItemStatus.REJECTED -> scheme.error
                                    ExtraItemStatus.PENDING -> scheme.primary
                                }
                            )
                            if (!isProviderMode && item.status == ExtraItemStatus.PENDING) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(onClick = { onRespondExtra(item.id, false) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                                        Text("Rechazar")
                                    }
                                    Button(onClick = { onRespondExtra(item.id, true) }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                                        Text("Aprobar")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (canAdd) {
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .4f))
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Repuesto o cargo adicional") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = qty,
                        onValueChange = { qty = it.filter(Char::isDigit) },
                        label = { Text("Cant.") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unitPrice,
                        onValueChange = { unitPrice = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Precio S/") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    Button(
                        onClick = {
                            val q = qty.toIntOrNull() ?: 1
                            val p = unitPrice.toDoubleOrNull() ?: 0.0
                            if (label.isNotBlank() && p > 0) {
                                onAddExtra(label, q, p)
                                label = ""; qty = "1"; unitPrice = ""
                            }
                        },
                        enabled = label.isNotBlank() && (unitPrice.toDoubleOrNull() ?: 0.0) > 0.0,
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Default.Add, null)
                    }
                }
            }
        }
    }
}

/* --------------------------------------------------------------------------
 * Checklist & Completion Photos Card
 * -------------------------------------------------------------------------- */
@Composable
fun JobChecklistCard(
    job: MarketplaceJob,
    isProviderMode: Boolean,
    onToggleItem: (String) -> Unit,
    onAddItem: (String) -> Unit,
    onAddPhotoUri: (String) -> Unit,
    onRemovePhotoUri: (String) -> Unit
) {
    val items = job.checklist
    val doneCount = items.count { it.done }
    val pct = if (items.isEmpty()) 0f else doneCount.toFloat() / items.size.toFloat()
    val canEdit = isProviderMode || job.status != "completed"
    var newTask by remember { mutableStateOf("") }
    val scheme = MaterialTheme.colorScheme
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onAddPhotoUri(uri.toString())
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = worknowCardSurface()),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Checklist, null, tint = scheme.primary, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("Checklist y fotos de entrega", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Surface(
                    color = if (doneCount == items.size && items.isNotEmpty()) WorknowTokens.SuccessContainer else scheme.secondaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        "$doneCount/${items.size}",
                        Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (doneCount == items.size && items.isNotEmpty()) WorknowTokens.OnSuccessContainer else scheme.primary
                    )
                }
            }

            if (items.isNotEmpty()) {
                LinearProgressIndicator(
                    progress = { pct },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                    color = if (pct >= 1f) WorknowTokens.Success else scheme.primary,
                    trackColor = scheme.surfaceContainerHigh
                )
            }

            items.forEach { item ->
                Surface(
                    onClick = { if (canEdit) onToggleItem(item.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (item.done) WorknowTokens.SuccessContainer.copy(alpha = .38f) else scheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (item.done) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            null,
                            tint = if (item.done) WorknowTokens.Success else scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            item.label,
                            style = MaterialTheme.typography.bodyMedium,
                            textDecoration = if (item.done) TextDecoration.LineThrough else null,
                            color = if (item.done) scheme.onSurfaceVariant else scheme.onSurface
                        )
                    }
                }
            }

            if (canEdit) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newTask,
                        onValueChange = { newTask = it },
                        placeholder = { Text("Agregar punto de verificación...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            if (newTask.isNotBlank()) {
                                onAddItem(newTask)
                                newTask = ""
                            }
                        },
                        enabled = newTask.isNotBlank()
                    ) {
                        Icon(Icons.Default.AddCircle, "Agregar", tint = scheme.primary)
                    }
                }
            }

            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .4f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Fotos del trabajo terminado (${job.completionPhotos.size}/4)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                if (canEdit && job.completionPhotos.size < 4) {
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(50)
                    ) {
                        Icon(Icons.Default.AddAPhoto, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Adjuntar foto")
                    }
                }
            }

            if (job.completionPhotos.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    job.completionPhotos.forEach { uri ->
                        Box(Modifier.size(86.dp).clip(RoundedCornerShape(12.dp))) {
                            AsyncImage(model = uri, contentDescription = "Foto de finalización", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            if (canEdit) {
                                IconButton(
                                    onClick = { onRemovePhotoUri(uri) },
                                    modifier = Modifier.align(Alignment.TopEnd).size(24.dp).background(Color.Black.copy(alpha = .55f), CircleShape)
                                ) {
                                    Icon(Icons.Default.Close, "Quitar", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* --------------------------------------------------------------------------
 * Canvas Digital Signature Card
 * -------------------------------------------------------------------------- */
@Composable
fun SignaturePadCard(
    defaultSignerName: String,
    signature: JobSignature?,
    readOnly: Boolean,
    onSaveSignature: (String, List<List<SignaturePoint>>) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    if (signature != null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(WorknowTokens.RadiusCard),
            colors = CardDefaults.cardColors(containerColor = worknowCardSurface()),
            border = BorderStroke(1.dp, WorknowTokens.Success.copy(alpha = .45f))
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Draw, null, tint = WorknowTokens.Success, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Firma digital de conformidad", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Surface(color = WorknowTokens.SuccessContainer, shape = RoundedCornerShape(50)) {
                        Text("✓ Firmado", Modifier.padding(horizontal = 9.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = WorknowTokens.OnSuccessContainer)
                    }
                }
                SignaturePreviewCanvas(
                    strokes = signature.strokes,
                    modifier = Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, scheme.outlineVariant, RoundedCornerShape(12.dp))
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(signature.signerName, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(signature.signedAt, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }
            }
        }
        return
    }

    if (readOnly) return

    var signerName by remember(defaultSignerName) { mutableStateOf(defaultSignerName) }
    val strokes = remember { mutableStateListOf<List<SignaturePoint>>() }
    var activeStroke by remember { mutableStateOf<List<SignaturePoint>>(emptyList()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = worknowCardSurface()),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Draw, null, tint = scheme.primary, modifier = Modifier.size(19.dp))
                Text("Firma digital de entrega", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Text("Dibuja tu firma para certificar que el servicio fue completado.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            OutlinedTextField(
                value = signerName,
                onValueChange = { signerName = it },
                label = { Text("Nombre del firmante") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .border(1.5.dp, scheme.outlineVariant, RoundedCornerShape(14.dp))
            ) {
                if (strokes.isEmpty() && activeStroke.isEmpty()) {
                    Text(
                        "Firma aquí con tu dedo",
                        modifier = Modifier.align(Alignment.Center),
                        color = Color(0xFF78716C),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    activeStroke = listOf(SignaturePoint(offset.x, offset.y))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activeStroke = activeStroke + SignaturePoint(change.position.x, change.position.y)
                                },
                                onDragEnd = {
                                    if (activeStroke.isNotEmpty()) {
                                        strokes.add(activeStroke)
                                        activeStroke = emptyList()
                                    }
                                },
                                onDragCancel = { activeStroke = emptyList() }
                            )
                        }
                ) {
                    val all = strokes + if (activeStroke.isNotEmpty()) listOf(activeStroke) else emptyList()
                    all.forEach { pts ->
                        if (pts.size == 1) {
                            drawCircle(Color(0xFF1C1917), radius = 3.5f, center = Offset(pts[0].x, pts[0].y))
                        } else if (pts.size > 1) {
                            val path = Path().apply {
                                moveTo(pts[0].x, pts[0].y)
                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(path, Color(0xFF1C1917), style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { strokes.clear(); activeStroke = emptyList() },
                    enabled = strokes.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Limpiar")
                }
                Button(
                    onClick = { onSaveSignature(signerName, strokes.toList()) },
                    enabled = strokes.isNotEmpty(),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Text("Guardar firma", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun SignaturePreviewCanvas(strokes: List<List<SignaturePoint>>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        if (strokes.isEmpty()) return@Canvas
        val maxX = strokes.flatten().maxOfOrNull { it.x }?.coerceAtLeast(1f) ?: 1f
        val maxY = strokes.flatten().maxOfOrNull { it.y }?.coerceAtLeast(1f) ?: 1f
        val scale = minOf((size.width * 0.9f) / maxX, (size.height * 0.85f) / maxY).coerceAtMost(1f)
        strokes.forEach { pts ->
            if (pts.size > 1) {
                val path = Path().apply {
                    moveTo(pts[0].x * scale + 12f, pts[0].y * scale + 8f)
                    pts.drop(1).forEach { lineTo(it.x * scale + 12f, it.y * scale + 8f) }
                }
                drawPath(path, Color(0xFF1C1917), style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/* --------------------------------------------------------------------------
 * Printable Receipt Dialog (Android PrintManager + Copy Summary)
 * -------------------------------------------------------------------------- */
@Composable
fun JobReceiptDialog(
    job: MarketplaceJob,
    customerName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val cardSurface = worknowCardSurface()
    val fee = kotlin.math.round(job.price * 10.0) / 100.0
    val net = job.price - fee
    val receiptId = "REC-${job.id}"

    val summaryText = buildString {
        appendLine("WORKNOW Perú — Comprobante de Servicio")
        appendLine("$receiptId · ${job.createdAt}")
        appendLine(job.title)
        appendLine("Cliente: $customerName")
        appendLine("Profesional: ${job.activeProvider?.name ?: "Por asignar"}")
        appendLine("Zona: ${job.district}, ${job.city}")
        appendLine("Método: ${job.paymentMethod.uppercase()} ${if (job.paymentRef.isNotBlank()) "(${job.paymentRef})" else ""}")
        appendLine("Total: S/ ${"%.2f".format(job.price)}")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = cardSurface
        ) {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("WORKNOW PERÚ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = scheme.primary, modifier = Modifier.weight(1f))
                    Surface(color = WorknowTokens.SuccessContainer, shape = RoundedCornerShape(50)) {
                        Text(if (job.paymentRecorded) "Pagado" else "Completado", Modifier.padding(horizontal = 10.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = WorknowTokens.OnSuccessContainer)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Cerrar") }
                }

                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("COMPROBANTE DE SERVICIO", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                    Text("S/ ${"%.2f".format(job.price)}", style = MaterialTheme.typography.displayLarge, fontWeight = FontWeight.Black, color = scheme.primary)
                    Text("$receiptId · ${job.createdAt}", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }

                Surface(shape = RoundedCornerShape(16.dp), color = scheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReceiptRow("Servicio", job.title)
                        ReceiptRow("Cliente", customerName)
                        ReceiptRow("Profesional", job.activeProvider?.name ?: "—")
                        ReceiptRow("Zona", "${job.district}, ${job.city.substringBefore(',')}")
                        ReceiptRow("Pago", "${job.paymentMethod.uppercase()} ${if (job.paymentRef.isNotBlank()) "• ${job.paymentRef}" else ""}")
                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .5f))
                        ReceiptRow("Subtotal profesional (90%)", "S/ ${"%.2f".format(net)}")
                        ReceiptRow("Tarifa plataforma (10%)", "S/ ${"%.2f".format(fee)}")
                        ReceiptRow("Total", "S/ ${"%.2f".format(job.price)}", bold = true)
                    }
                }

                job.customerSignature?.let { sig ->
                    SignaturePreviewCanvas(
                        strokes = sig.strokes,
                        modifier = Modifier.fillMaxWidth().height(76.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).border(1.dp, scheme.outlineVariant, RoundedCornerShape(12.dp))
                    )
                    Text("Firmado por ${sig.signerName} (${sig.signedAt})", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { clipboard.setText(AnnotatedString(summaryText)); copied = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(if (copied) Icons.Default.Check else Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (copied) "Copiado" else "Copiar")
                    }
                    Button(
                        onClick = { printReceiptHtml(context, job, customerName, receiptId, net, fee) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Print, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Imprimir / PDF", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun printReceiptHtml(
    context: Context,
    job: MarketplaceJob,
    customerName: String,
    receiptId: String,
    net: Double,
    fee: Double
) {
    val webView = WebView(context)
    val safeTitle = android.text.TextUtils.htmlEncode(job.title)
    val safeCustomer = android.text.TextUtils.htmlEncode(customerName)
    val safeProvider = android.text.TextUtils.htmlEncode(job.activeProvider?.name ?: "—")
    val safeZone = android.text.TextUtils.htmlEncode("${job.district}, ${job.city}")
    val safeMethod = android.text.TextUtils.htmlEncode("${job.paymentMethod.uppercase()} ${job.paymentRef}")
    val html = """
        <html><body style="font-family:sans-serif;padding:24px;color:#1C1917;">
          <h2 style="color:#C2410C;margin-bottom:4px;">WORKNOW Perú — Comprobante</h2>
          <p style="color:#78716C;margin-top:0;">$receiptId · ${job.createdAt}</p>
          <hr style="border:none;border-top:1px dashed #D6CFC7;"/>
          <p><strong>Servicio:</strong> $safeTitle</p>
          <p><strong>Cliente:</strong> $safeCustomer</p>
          <p><strong>Profesional:</strong> $safeProvider</p>
          <p><strong>Zona:</strong> $safeZone</p>
          <p><strong>Método de pago:</strong> $safeMethod</p>
          <hr style="border:none;border-top:1px dashed #D6CFC7;"/>
          <p>Subtotal profesional: S/ ${"%.2f".format(net)}</p>
          <p>Tarifa plataforma (10%): S/ ${"%.2f".format(fee)}</p>
          <h3 style="color:#C2410C;">Total: S/ ${"%.2f".format(job.price)}</h3>
          ${job.customerSignature?.let { "<p><em>Conformidad firmada por ${android.text.TextUtils.htmlEncode(it.signerName)} (${it.signedAt})</em></p>" } ?: ""}
        </body></html>
    """.trimIndent()
    webView.webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView?, url: String?) {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
            val adapter = view?.createPrintDocumentAdapter("WORKNOW_$receiptId") ?: return
            printManager.print("Comprobante $receiptId", adapter, PrintAttributes.Builder().build())
        }
    }
    webView.loadDataWithBaseURL(null, html, "text/HTML", "UTF-8", null)
}

/* --------------------------------------------------------------------------
 * Chronological Job Activity Timeline Card
 * -------------------------------------------------------------------------- */
@Composable
fun JobTimelineCard(job: MarketplaceJob) {
    if (job.activityLog.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = worknowCardSurface()),
        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f))
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.History, null, tint = scheme.primary, modifier = Modifier.size(19.dp))
                Text("Línea de tiempo del trabajo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            job.activityLog.forEachIndexed { idx, ev ->
                val icon = when (ev.kind) {
                    ActivityKind.PIN -> Icons.Default.VerifiedUser
                    ActivityKind.PAYMENT -> Icons.Default.Payments
                    ActivityKind.EXTRA -> Icons.Default.AddShoppingCart
                    ActivityKind.QUOTE -> Icons.Default.Gavel
                    ActivityKind.SIGNATURE -> Icons.Default.Draw
                    ActivityKind.RATING -> Icons.Default.Star
                    ActivityKind.STATUS -> Icons.Default.CheckCircle
                    ActivityKind.CREATED -> Icons.Default.Schedule
                }
                val tint = when (ev.kind) {
                    ActivityKind.PIN, ActivityKind.SIGNATURE -> WorknowTokens.Success
                    ActivityKind.RATING -> WorknowTokens.RatingGold
                    else -> scheme.primary
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(shape = CircleShape, color = tint.copy(alpha = .14f), modifier = Modifier.size(28.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, null, tint = tint, modifier = Modifier.size(15.dp))
                            }
                        }
                        if (idx != job.activityLog.lastIndex) {
                            Box(Modifier.width(2.dp).height(18.dp).background(scheme.outlineVariant.copy(alpha = .6f)))
                        }
                    }
                    Row(Modifier.weight(1f).padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(ev.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text(ev.timestamp, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
