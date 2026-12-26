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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.auth.WorkCategory
import com.worknow.peru.ui.theme.WorknowTokens
import com.worknow.peru.ui.theme.worknowCardSurface
import kotlinx.coroutines.launch

private val fallbackCategories = listOf(
    WorkCategory("cat-elec", "Electricidad", "Electrical", "חשמל", "⚡"),
    WorkCategory("cat-plom", "Plomería", "Plumbing", "אינסטלציה", "🚰"),
    WorkCategory("cat-carp", "Carpintería", "Carpentry", "נגרות", "🔨"),
    WorkCategory("cat-pint", "Pintura", "Painting", "צביעה", "🎨"),
    WorkCategory("cat-cons", "Construcción", "Construction", "בנייה", "🧱"),
    WorkCategory("cat-jard", "Jardinería", "Gardening", "גינון", "🌿"),
    WorkCategory("cat-rep", "Reparaciones", "Repairs", "תיקונים", "🛠️")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(auth: SupabaseAuth, onBack: () -> Unit, onSelect: (String) -> Unit) {
    var categories by remember { mutableStateOf(fallbackCategories) }
    var loading by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val cardSurface = worknowCardSurface()

    fun loadCategories() {
        loading = true
        scope.launch {
            val fetched = runCatching { auth.activeCategories() }.getOrDefault(emptyList())
            if (fetched.isNotEmpty()) {
                categories = fetched
            }
            loading = false
        }
    }
    LaunchedEffect(auth) { loadCategories() }
    val filtered = categories.filter { it.nameEs.contains(filter, ignoreCase = true) }

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Categorías", fontWeight = FontWeight.Bold) },
                    navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, contentDescription = "Volver") } },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cardSurface)
                )
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .4f))
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding)
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = filter, onValueChange = { filter = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text("Buscar categoría...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = scheme.primary) },
                shape = RoundedCornerShape(50),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cardSurface,
                    unfocusedContainerColor = cardSurface,
                    focusedBorderColor = scheme.primary,
                    unfocusedBorderColor = scheme.outlineVariant.copy(alpha = .5f)
                )
            )
            when {
                loading && categories.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                filtered.isEmpty() -> Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        "No encontramos esa categoría.",
                        color = scheme.onSurfaceVariant
                    )
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(2), modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered, key = { it.id }) { category ->
                        Surface(
                            onClick = { onSelect(category.nameEs) },
                            shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                            color = cardSurface,
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f))
                        ) {
                            Column(
                                Modifier.fillMaxWidth().height(132.dp).padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(scheme.surfaceContainerLow),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(category.icon, fontSize = 30.sp)
                                }
                                Spacer(Modifier.height(10.dp))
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
