package com.worknow.peru.ui.category

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.auth.WorkCategory
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(auth: SupabaseAuth, onBack: () -> Unit, onSelect: (String) -> Unit) {
    var categories by remember { mutableStateOf<List<WorkCategory>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    fun loadCategories() {
        loading = true
        error = null
        scope.launch {
            try { categories = auth.activeCategories() }
            catch (e: Exception) { error = e.message ?: "No se pudieron cargar las categorías." }
            finally { loading = false }
        }
    }
    LaunchedEffect(auth) { loadCategories() }
    val filtered = categories.filter { it.nameEs.contains(filter, ignoreCase = true) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Categorías", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = WorknowTokens.ScreenHorizontalPadding),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    Modifier.fillMaxWidth().background(
                        Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = .88f))
                        )
                    ).padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(50)) {
                            Text("WORKNOW  /  CATEGORÍAS", Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Default.Category, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(10.dp).size(22.dp))
                        }
                    }
                    Text("¿Qué necesitas resolver?", style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Black)
                    Text("Elige una categoría y conecta con profesionales de tu zona.",
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .85f),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            OutlinedTextField(
                value = filter, onValueChange = { filter = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true, placeholder = { Text("Buscar categoría...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                shape = RoundedCornerShape(WorknowTokens.RadiusControl)
            )
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                error != null -> Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { loadCategories() }) { Text("Reintentar") }
                }
                filtered.isEmpty() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(if (categories.isEmpty()) "No hay categorías disponibles." else "No encontramos esa categoría.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2), modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { category ->
                        Card(
                            onClick = { onSelect(category.nameEs) },
                            shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
                        ) {
                            Column(
                                Modifier.fillMaxWidth().height(142.dp).padding(15.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = .12f), shape = RoundedCornerShape(14.dp)) {
                                    Text(category.icon, Modifier.padding(11.dp), style = MaterialTheme.typography.headlineSmall)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(category.nameEs, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Ver profesionales", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
