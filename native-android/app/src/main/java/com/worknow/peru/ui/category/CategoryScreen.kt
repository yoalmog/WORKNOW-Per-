package com.worknow.peru.ui.category

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.auth.WorkCategory
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.launch

private data class CategoryVisual(val icon: ImageVector, val tint: Color, val bg: Color)

private fun categoryVisualFor(nameEs: String): CategoryVisual {
    val n = nameEs.lowercase()
    return when {
        n.contains("electr") -> CategoryVisual(Icons.Default.Bolt, Color(0xFFD97706), Color(0xFFFEF3C7))
        n.contains("plom") || n.contains("gasf") || n.contains("agua") -> CategoryVisual(Icons.Default.Plumbing, Color(0xFF0284C7), Color(0xFFE0F2FE))
        n.contains("carpint") || n.contains("madera") -> CategoryVisual(Icons.Default.Carpenter, Color(0xFF92400E), Color(0xFFFEF3C7))
        n.contains("pint") -> CategoryVisual(Icons.Default.FormatPaint, Color(0xFF0D7C7B), Color(0xFFCCFBF1))
        n.contains("construc") || n.contains("alba") || n.contains("obra") -> CategoryVisual(Icons.Default.Construction, Color(0xFFC2410C), Color(0xFFFFEDD5))
        n.contains("jardin") || n.contains("verde") -> CategoryVisual(Icons.Default.Grass, Color(0xFF15803D), Color(0xFFDCFCE7))
        n.contains("limp") -> CategoryVisual(Icons.Default.CleaningServices, Color(0xFF0F766E), Color(0xFFCCFBF1))
        n.contains("cerraj") -> CategoryVisual(Icons.Default.Key, Color(0xFF4338CA), Color(0xFFE0E7FF))
        n.contains("mudan") || n.contains("transp") -> CategoryVisual(Icons.Default.LocalShipping, Color(0xFF0369A1), Color(0xFFE0F2FE))
        n.contains("mec") || n.contains("auto") -> CategoryVisual(Icons.Default.Build, Color(0xFF334155), Color(0xFFE2E8F0))
        else -> CategoryVisual(Icons.Default.HomeRepairService, WorknowTokens.Primary, Color(0xFFC4E6E5))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(auth: SupabaseAuth, onBack: () -> Unit, onSelect: (String) -> Unit) {
    var categories by remember { mutableStateOf<List<WorkCategory>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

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
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Categorías", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = WorknowTokens.ScreenHorizontalPadding)
        ) {
            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
                singleLine = true,
                placeholder = { Text("Buscar categoría...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = scheme.primary) },
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = scheme.surfaceContainerLowest,
                    unfocusedContainerColor = scheme.surfaceContainerLowest,
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = scheme.outlineVariant.copy(alpha = .5f)
                )
            )
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = scheme.primary)
                }
                error != null -> Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error!!, color = scheme.error)
                    TextButton(onClick = { loadCategories() }) { Text("Reintentar") }
                }
                filtered.isEmpty() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        if (categories.isEmpty()) "No hay categorías disponibles." else "No encontramos esa categoría.",
                        color = scheme.onSurfaceVariant
                    )
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { category ->
                        val visual = categoryVisualFor(category.nameEs)
                        Surface(
                            onClick = { onSelect(category.nameEs) },
                            shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                            color = scheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f)),
                            shadowElevation = 1.dp
                        ) {
                            Column(
                                Modifier.fillMaxWidth().height(136.dp).padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Surface(
                                    color = visual.bg,
                                    shape = CircleShape,
                                    modifier = Modifier.size(56.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(visual.icon, contentDescription = null, tint = visual.tint, modifier = Modifier.size(28.dp))
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    category.nameEs,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
