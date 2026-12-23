package com.worknow.peru

import android.os.Bundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProviderSearchScreen(
    auth: SupabaseAuth,
    onBack: () -> Unit,
    onProviderClick: (SupabaseAuth.ProviderResult) -> Unit,
    initialQuery: String = ""
) {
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
    val visibleAreas = remember(serviceAreas, providers) {
        serviceAreas.filter { area -> providers.any { it.userId == area.providerId } }
    }
    val sortLabel = when (sortOption) {
        "jobs" -> "Más trabajos"
        "reviews" -> "Más reseñas"
        else -> "Mejor valorados"
    }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    fun loadInitialProviders() {
        if (loading) return
        loading = true
        error = null
        scope.launch {
            try {
                providers = auth.featuredProviders()
                serviceAreas = runCatching { auth.publicProviderServiceAreas() }
                    .onFailure { android.util.Log.w("WORKNOW", "Could not load public service areas.", it) }
                    .getOrDefault(emptyList())
                searched = true
            } catch (e: Exception) {
                providers = emptyList()
                error = e.message ?: "No se pudieron cargar los profesionales."
            } finally {
                loading = false
            }
        }
    }

    fun runSearch() {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            loadInitialProviders()
            return
        }
        if (trimmed.length < 2 || loading) return
        loading = true
        error = null
        searched = true
        scope.launch {
            try {
                providers = auth.searchProviders(trimmed)
                serviceAreas = runCatching { auth.publicProviderServiceAreas() }
                    .onFailure { android.util.Log.w("WORKNOW", "Could not load public service areas.", it) }
                    .getOrDefault(emptyList())
            } catch (e: Exception) {
                providers = emptyList()
                error = e.message ?: "No se pudo completar la búsqueda."
            } finally {
                loading = false
            }
        }
    }

    // Load matching category results if arriving from Categories, otherwise preload available
    // verified professionals so both the map and results list are immediately useful.
    LaunchedEffect(initialQuery) {
        if (initialQuery.trim().length >= 2) {
            query = initialQuery
            runSearch()
        } else {
            loadInitialProviders()
        }
    }

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background),
                title = {
                    Text(
                        "Buscar Profesionales",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { sortMenuExpanded = true }) {
                        Icon(Icons.Default.Tune, contentDescription = "Ordenar", tint = scheme.primary)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Buscar por categoría o nombre...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = scheme.primary) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = ""; loadInitialProviders() }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar")
                            }
                        }
                        IconButton(
                            onClick = { runSearch() },
                            enabled = (query.trim().isEmpty() || query.trim().length >= 2) && !loading
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Buscar", tint = scheme.primary)
                        }
                    }
                },
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { runSearch() }),
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceContainerLowest,
                    unfocusedContainerColor = scheme.surfaceContainerLowest,
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = scheme.outlineVariant.copy(alpha = .5f)
                )
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = scheme.surfaceContainerLow,
                shape = RoundedCornerShape(50)
            ) {
                Row(Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Mapa", "Lista").forEachIndexed { index, label ->
                        val selected = if (index == 0) showMap else !showMap
                        Surface(
                            modifier = Modifier.weight(1f).clickable { showMap = index == 0 },
                            color = if (selected) scheme.primary else scheme.surfaceContainerLow,
                            shape = RoundedCornerShape(50),
                            shadowElevation = if (selected) 2.dp else 0.dp
                        ) {
                            Text(
                                label,
                                Modifier.padding(vertical = 11.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (showMap) {
                Surface(
                    shape = RoundedCornerShape(WorknowTokens.RadiusHero),
                    color = scheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 2.dp
                ) {
                    NativeProviderMap(
                        modifier = Modifier.fillMaxWidth().height(340.dp),
                        serviceAreas = visibleAreas,
                        providers = providers,
                        onProviderClick = onProviderClick
                    )
                }
                if (!loading && searched && providers.isNotEmpty() && visibleAreas.isEmpty()) {
                    Surface(
                        color = scheme.surfaceContainerLow,
                        shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.LocationOn, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                "Estos profesionales aún no publicaron un área en el mapa, pero puedes verlos abajo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Profesionales disponibles",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (searched && !loading) {
                        Text(
                            "${providers.size} encontrados · ${visibleAreas.size} en el mapa",
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Box {
                    OutlinedButton(onClick = { sortMenuExpanded = true }, shape = RoundedCornerShape(50)) {
                        Text(sortLabel, style = MaterialTheme.typography.labelMedium)
                        Icon(
                            Icons.Default.Tune,
                            contentDescription = "Ordenar resultados",
                            modifier = Modifier.padding(start = 5.dp).size(16.dp)
                        )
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
                Card(
                    colors = CardDefaults.cardColors(containerColor = scheme.errorContainer),
                    shape = MaterialTheme.shapes.large
                ) {
                    Text(it, Modifier.padding(16.dp), color = scheme.onErrorContainer)
                }
            }
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = scheme.primary)
                }
            } else if (searched && providers.isEmpty() && error == null) {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerLowest)
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Search, null, tint = scheme.primary, modifier = Modifier.size(30.dp))
                        Text("Aún no hay resultados", fontWeight = FontWeight.Bold)
                        Text(
                            "No encontramos profesionales verificados disponibles para esa búsqueda. Prueba con otro término o revisa que el profesional acepte trabajos.",
                            color = scheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Always render matching provider cards below the map so providers without an
            // opt-in map pin remain discoverable and tappable in both Mapa and Lista views.
            sortedProviders.forEach { provider ->
                val hasPin = visibleAreas.any { it.providerId == provider.userId }
                Surface(
                    onClick = { onProviderClick(provider) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                    color = scheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f)),
                    shadowElevation = 2.dp
                ) {
                    Column(Modifier.padding(WorknowTokens.CardPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = scheme.primaryContainer.copy(alpha = .2f),
                                modifier = Modifier.size(58.dp)
                            ) {
                                if (provider.avatarUrl != null) {
                                    AsyncImage(
                                        model = provider.avatarUrl,
                                        contentDescription = "Foto de ${provider.displayName}",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.Person,
                                        null,
                                        tint = scheme.primary,
                                        modifier = Modifier.padding(14.dp).size(28.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(provider.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(provider.headline, color = scheme.primary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            }
                            Surface(color = WorknowTokens.SuccessContainer, shape = RoundedCornerShape(50)) {
                                Row(
                                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Default.Verified, null, tint = WorknowTokens.OnSuccessContainer, modifier = Modifier.size(13.dp))
                                    Text("Verificado", style = MaterialTheme.typography.labelSmall, color = WorknowTokens.OnSuccessContainer, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        if (provider.bio.isNotBlank()) {
                            Text(provider.bio, maxLines = 2, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Star, null, tint = WorknowTokens.RatingGold, modifier = Modifier.size(15.dp))
                            Text(provider.rating, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            Text("(${provider.reviewCount} reseñas) · ${provider.completedJobs} trabajos", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
                            if (hasPin) {
                                Spacer(Modifier.weight(1f))
                                Icon(Icons.Default.LocationOn, null, tint = scheme.primary, modifier = Modifier.size(14.dp))
                                Text("En mapa", style = MaterialTheme.typography.labelSmall, color = scheme.primary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Text(
                "Mapa y datos de OpenStreetMap / OpenFreeMap.",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun NativeProviderMap(
    modifier: Modifier = Modifier,
    serviceAreas: List<SupabaseAuth.PublicServiceArea> = emptyList(),
    providers: List<SupabaseAuth.ProviderResult> = emptyList(),
    onProviderClick: (SupabaseAuth.ProviderResult) -> Unit = {}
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
    LaunchedEffect(mapInstance, serviceAreas, providers) {
        val map = mapInstance ?: return@LaunchedEffect
        map.clear()
        val points = mutableListOf<LatLng>()
        serviceAreas.forEach { area ->
            val point = LatLng(area.latitude, area.longitude)
            points += point
            val provider = providers.firstOrNull { it.userId == area.providerId }
            map.addMarker(
                MarkerOptions()
                    .position(point)
                    .title(provider?.displayName ?: "Área aproximada de servicio")
                    .snippet(area.providerId)
            )
        }
        map.setOnMarkerClickListener { marker ->
            providers.firstOrNull { it.userId == marker.snippet }?.let(onProviderClick)
            true
        }
        // Auto-center the camera on the matching pins so providers outside Cusco are visible.
        when (points.size) {
            0 -> Unit
            1 -> map.animateCamera(CameraUpdateFactory.newLatLngZoom(points.first(), 12.5))
            else -> {
                val boundsBuilder = LatLngBounds.Builder()
                points.forEach { boundsBuilder.include(it) }
                runCatching {
                    map.animateCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 80))
                }.onFailure {
                    map.animateCamera(CameraUpdateFactory.newLatLngZoom(points.first(), 11.5))
                }
            }
        }
    }
    AndroidView(factory = { mapView }, modifier = modifier)
}
