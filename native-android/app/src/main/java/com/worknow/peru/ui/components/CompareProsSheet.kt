package com.worknow.peru.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.worknow.peru.data.MarketplaceProvider
import com.worknow.peru.ui.theme.WorknowTokens
import com.worknow.peru.ui.theme.worknowCardSurface

@Composable
fun CompareFloatingBar(
    selectedPros: List<MarketplaceProvider>,
    onOpenCompare: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (selectedPros.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(18.dp),
        color = WorknowTokens.DeepEmber,
        shadowElevation = 8.dp
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.CompareArrows, null, tint = WorknowTokens.DarkPrimary, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Comparando ${selectedPros.size}/3 profesionales",
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    selectedPros.joinToString(", ") { it.name.substringBefore(" ") },
                    color = WorknowTokens.EmberMutedText,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TextButton(onClick = onClear) {
                Text("Limpiar", color = WorknowTokens.EmberMutedText)
            }
            Button(
                onClick = onOpenCompare,
                enabled = selectedPros.size >= 2,
                colors = ButtonDefaults.buttonColors(
                    containerColor = scheme.primaryContainer,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(50),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("Comparar", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CompareProsDialog(
    providers: List<MarketplaceProvider>,
    onDismiss: () -> Unit,
    onRemove: (String) -> Unit,
    onRequestService: (MarketplaceProvider) -> Unit
) {
    if (providers.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val cardSurface = worknowCardSurface()
    val bestRating = providers.maxOf { it.rating }
    val bestJobs = providers.maxOf { it.completedJobs }
    val bestExp = providers.maxOf { it.experienceYears }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = cardSurface,
            tonalElevation = 6.dp
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CompareArrows, null, tint = scheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Comparar profesionales (${providers.size}/3)",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Cerrar")
                    }
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    providers.forEach { pro ->
                        Surface(
                            modifier = Modifier.width(178.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = scheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .5f))
                        ) {
                            Column(
                                Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(Modifier.fillMaxWidth()) {
                                    Box(
                                        Modifier
                                            .size(54.dp)
                                            .align(Alignment.Center)
                                            .clip(CircleShape)
                                            .background(scheme.secondaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!pro.avatarUrl.isNullOrBlank()) {
                                            AsyncImage(pro.avatarUrl, pro.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                        } else {
                                            Icon(Icons.Default.Person, null, tint = scheme.primary, modifier = Modifier.size(28.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = { onRemove(pro.id) },
                                        modifier = Modifier.align(Alignment.TopEnd).size(26.dp)
                                    ) {
                                        Icon(Icons.Default.Close, "Quitar", modifier = Modifier.size(16.dp))
                                    }
                                }
                                Text(pro.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(pro.trade, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .4f))

                                CompareRow(
                                    label = "Calificación",
                                    value = "★ ${pro.rating} (${pro.reviewCount})",
                                    highlight = pro.rating == bestRating
                                )
                                CompareRow(
                                    label = "Trabajos",
                                    value = "${pro.completedJobs}",
                                    highlight = pro.completedJobs == bestJobs
                                )
                                CompareRow(
                                    label = "Satisfacción",
                                    value = "${pro.satisfactionPct}%",
                                    highlight = false
                                )
                                CompareRow(
                                    label = "Experiencia",
                                    value = "${pro.experienceYears} años",
                                    highlight = pro.experienceYears == bestExp
                                )
                                CompareRow(
                                    label = "Llegada",
                                    value = "${pro.etaMinutes} min · ${pro.distanceKm} km",
                                    highlight = false
                                )
                                Surface(
                                    color = WorknowTokens.SuccessContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.VerifiedUser, null, tint = WorknowTokens.Success, modifier = Modifier.size(13.dp))
                                        Text(
                                            if (pro.verified) "DNI verificado" else "Pendiente",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WorknowTokens.OnSuccessContainer,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onRequestService(pro)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(vertical = 8.dp)
                                ) {
                                    Text("Solicitar", fontWeight = FontWeight.Bold)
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
private fun CompareRow(label: String, value: String, highlight: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) WorknowTokens.Success else MaterialTheme.colorScheme.onSurface
        )
    }
}
