package com.worknow.peru.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.worknow.peru.data.FaqItem
import com.worknow.peru.data.MarketplaceJob
import com.worknow.peru.data.MarketplaceProvider
import com.worknow.peru.data.ServiceBundle
import com.worknow.peru.data.WorknowMarketplaceStore
import com.worknow.peru.i18n.WorknowI18n
import com.worknow.peru.ui.theme.worknowCardSurface

@Composable
fun GlobalSearchDialog(
    onDismiss: () -> Unit,
    onSelectProvider: (MarketplaceProvider) -> Unit,
    onSelectJob: (MarketplaceJob) -> Unit,
    onSelectBundle: (ServiceBundle) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var expandedFaqId by remember { mutableStateOf<String?>(null) }
    val lang = WorknowI18n.language.value.code
    val city = WorknowMarketplaceStore.selectedCity
    val results = remember(query, lang, WorknowMarketplaceStore.providers, WorknowMarketplaceStore.jobs) {
        WorknowMarketplaceStore.searchAll(query, lang)
    }
    val scheme = MaterialTheme.colorScheme
    val cardSurface = worknowCardSurface()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 28.dp),
            shape = RoundedCornerShape(24.dp),
            color = cardSurface,
            tonalElevation = 8.dp
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        placeholder = { Text("Buscar pros, trabajos, paquetes o FAQ...") },
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = scheme.primary) },
                        shape = RoundedCornerShape(50)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }

                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val empty = results.providers.isEmpty() && results.jobs.isEmpty() &&
                        results.bundles.isEmpty() && results.faqs.isEmpty()

                    if (empty) {
                        Text(
                            "Sin resultados para \"$query\". Prueba con otro término.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }

                    if (results.providers.isNotEmpty()) {
                        SearchSectionHeader("PROFESIONALES")
                        results.providers.forEach { pro ->
                            SearchResultRow(
                                icon = Icons.Default.Person,
                                title = pro.name,
                                subtitle = "${pro.trade} · ${pro.district}",
                                trailing = "★ ${pro.rating}",
                                onClick = {
                                    onDismiss()
                                    onSelectProvider(pro)
                                }
                            )
                        }
                    }

                    if (results.bundles.isNotEmpty()) {
                        SearchSectionHeader("PAQUETES DE SERVICIO")
                        results.bundles.forEach { bundle ->
                            SearchResultRow(
                                icon = Icons.Default.Inventory2,
                                title = bundle.title(lang),
                                subtitle = "${bundle.categoryName} · ${bundle.durationLabel}",
                                trailing = "S/ ${"%.0f".format(bundle.priceForCity(city))}",
                                onClick = {
                                    onDismiss()
                                    onSelectBundle(bundle)
                                }
                            )
                        }
                    }

                    if (results.jobs.isNotEmpty()) {
                        SearchSectionHeader("TRABAJOS")
                        results.jobs.forEach { job ->
                            SearchResultRow(
                                icon = Icons.Default.Work,
                                title = job.title,
                                subtitle = "${job.district}, ${job.city.substringBefore(',')}",
                                trailing = job.id,
                                onClick = {
                                    onDismiss()
                                    onSelectJob(job)
                                }
                            )
                        }
                    }

                    if (results.faqs.isNotEmpty()) {
                        SearchSectionHeader("PREGUNTAS FRECUENTES (FAQ)")
                        results.faqs.forEach { faq: FaqItem ->
                            val isExpanded = expandedFaqId == faq.id
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = scheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .35f)),
                                modifier = Modifier.fillMaxWidth().clickable {
                                    expandedFaqId = if (isExpanded) null else faq.id
                                }
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.HelpOutline, null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                                        Text(faq.question(lang), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                        Icon(if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = scheme.onSurfaceVariant)
                                    }
                                    if (isExpanded) {
                                        Text(faq.answer(lang), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionHeader(label: String) {
    Text(
        label,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.ExtraBold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SearchResultRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    trailing: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = scheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, null, tint = scheme.primary, modifier = Modifier.size(19.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(trailing, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = scheme.primary)
        }
    }
}
