package com.worknow.peru

import android.os.Bundle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.ViewList
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.annotations.MarkerOptions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProviderSearchScreen(auth: SupabaseAuth, onBack: () -> Unit, onProviderClick: (SupabaseAuth.ProviderResult) -> Unit, initialQuery: String = "") {
    var query by remember { mutableStateOf(initialQuery) }
    var providers by remember { mutableStateOf<List<SupabaseAuth.ProviderResult>>(emptyList()) }
    var serviceAreas by remember { mutableStateOf<List<SupabaseAuth.PublicServiceArea>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showMap by remember { mutableStateOf(true) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var sortOption by remember { mutableStateOf("rating") }
    val sortedProviders = remember(providers, sortOption) {
        when (sortOption) {
            "jobs" -> providers.sortedByDescending { it.completedJobs }
            "reviews" -> providers.sortedByDescending { it.reviewCount }
            else -> providers.sortedByDescending { it.rating.toDoubleOrNull() ?: 0.0 }
        }
    }
    val sortLabel = when (sortOption) {
        "jobs" -> "Más trabajos"
        "reviews" -> "Más reseñas"
        else -> "Mejor valorados"
    }
    val scope = rememberCoroutineScope()

    fun runSearch() {
        if (query.trim().length < 2 || loading) return
        loading = true
        error = null
        searched = true
        scope.launch {
            try {
                providers = auth.searchProviders(query.trim())
                serviceAreas = runCatching { auth.publicProviderServiceAreas() }.getOrDefault(emptyList())
            }
            catch (e: Exception) {
                providers = emptyList()
                error = e.message ?: "No se pudo completar la búsqueda."
            }
            finally { loading = false }
        }
    }

    // Category selection arrives as initialQuery; execute it automatically so
    // choosing a category opens useful results instead of an idle search form.
    LaunchedEffect(initialQuery) {
        if (initialQuery.trim().length >= 2) {
            query = initialQuery
            runSearch()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("Encuentra expertos", fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
                        Text("PROFESIONALES VERIFICADOS", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = .7.sp)
                    }
                },
                navigationIcon = { TextButton(onClick = onBack) { Text("←") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(color = MaterialTheme.colorScheme.secondary, shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(WorknowTokens.CardPadding), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("El profesional correcto,\na un paso de distancia.",
                        style = MaterialTheme.typography.headlineSmall, fontWeight = androidx.compose.ui.text.font.FontWeight.Black,
                        color = androidx.compose.ui.graphics.Color.White)
                    Text("Busca por oficio, especialidad o nombre.",
                        color = androidx.compose.ui.graphics.Color(0xFFD4E1E5), style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("¿Qué servicio necesitas?") },
                        placeholder = { Text("Electricista, plomero, limpieza…") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            imeAction = androidx.compose.ui.text.input.ImeAction.Search
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { runSearch() }),
                        shape = MaterialTheme.shapes.large,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        )
                    )
                    Button(onClick = { runSearch() }, enabled = !loading && query.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth().height(52.dp), shape = MaterialTheme.shapes.large) {
                        if (loading) CircularProgressIndicator(Modifier.size(19.dp), strokeWidth = 2.dp)
                        else {
                            Icon(Icons.Default.Search, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("BUSCAR PROFESIONALES", fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
                        }
                    }
                }
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Zona de búsqueda", style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
                    Text("Vista general de Cusco · ubicación exacta de profesionales no disponible todavía",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
            }
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(selected = showMap, onClick = { showMap = true },
                    shape = SegmentedButtonDefaults.itemShape(0, 2), icon = { Icon(Icons.Default.Map, null) }) { Text("Mapa") }
                SegmentedButton(selected = !showMap, onClick = { showMap = false },
                    shape = SegmentedButtonDefaults.itemShape(1, 2), icon = { Icon(Icons.Default.ViewList, null) }) { Text("Lista") }
            }
            if (showMap) {
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()) {
                    NativeProviderMap(Modifier.fillMaxWidth().height(235.dp), serviceAreas.filter { area -> providers.any { it.userId == area.providerId } }, providers, onProviderClick)
                }
            }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Resultados", style = MaterialTheme.typography.titleLarge,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
                    if (searched && !loading) Text("${providers.size} profesionales encontrados",
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                Box {
                    OutlinedButton(onClick = { sortMenuExpanded = true }, shape = MaterialTheme.shapes.large) {
                        Text(sortLabel, style = MaterialTheme.typography.labelMedium)
                        Icon(Icons.Default.ViewList, contentDescription = "Ordenar resultados",
                            modifier = Modifier.padding(start = 5.dp).size(16.dp))
                    }
                    DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text("Mejor valorados") }, onClick = {
                            sortOption = "rating"; sortMenuExpanded = false
                        })
                        DropdownMenuItem(text = { Text("Más trabajos") }, onClick = {
                            sortOption = "jobs"; sortMenuExpanded = false
                        })
                        DropdownMenuItem(text = { Text("Más reseñas") }, onClick = {
                            sortOption = "reviews"; sortMenuExpanded = false
                        })
                    }
                }
            }
            error?.let {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = MaterialTheme.shapes.large) {
                    Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (searched && providers.isEmpty() && error == null) {
                Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp))
                        Text("Aún no hay resultados", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        Text("No encontramos profesionales verificados disponibles para esa búsqueda. Prueba con otro término.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            } else if (!searched) {
                Text("Empieza escribiendo el servicio que necesitas para ver profesionales disponibles.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            sortedProviders.forEach { provider ->
                ElevatedCard(onClick = { onProviderClick(provider) }, modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(WorknowTokens.CardPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(62.dp)) {
                                if (provider.avatarUrl != null) {
                                    AsyncImage(model = provider.avatarUrl, contentDescription = "Foto de ${provider.displayName}",
                                        modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                } else {
                                    Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(15.dp).size(32.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(provider.displayName, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
                                Text(provider.headline, color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodyMedium)
                            }
                            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
                                Text("✓", Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.primary, fontWeight = androidx.compose.ui.text.font.FontWeight.Black)
                            }
                        }
                        if (provider.bio.isNotBlank()) Text(provider.bio, maxLines = 3,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("★ ${provider.rating} · ${provider.reviewCount} reseñas · ${provider.completedJobs} trabajos",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text("Mapa y datos de OpenStreetMap / OpenFreeMap.",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun NativeProviderMap(modifier: Modifier = Modifier, serviceAreas: List<SupabaseAuth.PublicServiceArea> = emptyList(), providers: List<SupabaseAuth.ProviderResult> = emptyList(), onProviderClick: (SupabaseAuth.ProviderResult) -> Unit = {}) {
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
                        .target(LatLng(-13.53195, -71.96746))
                        .zoom(11.5)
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
    LaunchedEffect(mapInstance, serviceAreas) {
        val map = mapInstance ?: return@LaunchedEffect
        map.clear()
        serviceAreas.forEach { area ->
            val provider = providers.firstOrNull { it.userId == area.providerId }
            map.addMarker(
                MarkerOptions()
                    .position(LatLng(area.latitude, area.longitude))
                    .title(provider?.displayName ?: "Área aproximada de servicio")
                    .snippet(area.providerId)
            )
        }
        map.setOnMarkerClickListener { marker ->
            providers.firstOrNull { it.userId == marker.snippet }?.let(onProviderClick)
            true
        }
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}
