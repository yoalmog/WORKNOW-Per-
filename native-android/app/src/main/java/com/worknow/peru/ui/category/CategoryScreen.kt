package com.worknow.peru.ui.category

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = WorknowTokens.ScreenHorizontalPadding)) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                color = MaterialTheme.colorScheme.secondary
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text("ENCUENTRA TU ESPECIALISTA", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primaryContainer, fontWeight = FontWeight.Bold)
                    Text("¿Qué necesitas resolver?", style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSecondary, fontWeight = FontWeight.Black)
                    Text("Elige una categoría y conecta con profesionales de tu zona.",
                        color = MaterialTheme.colorScheme.onSecondary.copy(alpha = .82f),
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            OutlinedTextField(
                value = filter, onValueChange = { filter = it },
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                singleLine = true, placeholder = { Text("Buscar categoría...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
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
                        ElevatedCard(
                            onClick = { onSelect(category.nameEs) },
                            shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(
                                Modifier.fillMaxWidth().height(142.dp).padding(15.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(16.dp)) {
                                    Text(category.icon, Modifier.padding(12.dp), style = MaterialTheme.typography.headlineSmall)
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(category.nameEs, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Ver profesionales", style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
