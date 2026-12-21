package com.worknow.peru.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderProfileScreen(provider: SupabaseAuth.ProviderResult, auth: SupabaseAuth, onBack: () -> Unit, onReviewClick: () -> Unit = {}) {
    var portfolio by remember(provider.userId) { mutableStateOf<List<SupabaseAuth.PortfolioItem>>(emptyList()) }
    var reviews by remember(provider.userId) { mutableStateOf<List<SupabaseAuth.ProviderReview>>(emptyList()) }
    suspend fun refreshReviews() {
        reviews = runCatching { auth.providerReviews(provider.userId) }.getOrDefault(emptyList())
    }
    LaunchedEffect(provider.userId) {
        portfolio = runCatching { auth.providerPortfolio(provider.userId) }.getOrDefault(emptyList())
        refreshReviews()
    }
    val scheme = MaterialTheme.colorScheme
    val displayedReviewCount = maxOf(provider.reviewCount, reviews.size)
    val displayedRating = if (reviews.isNotEmpty()) String.format(java.util.Locale.US, "%.2f", reviews.map { it.rating }.average()) else provider.rating
    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Perfil profesional", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Volver") } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(15.dp)
        ) {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = scheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(shape = CircleShape, color = scheme.surfaceContainerLowest, modifier = Modifier.size(116.dp)) {
                        if (provider.avatarUrl != null) {
                            AsyncImage(
                                model = provider.avatarUrl,
                                contentDescription = "Foto de ${provider.displayName}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(Icons.Default.Verified, null, tint = scheme.primary, modifier = Modifier.padding(30.dp))
                        }
                    }
                    Text(provider.displayName, color = scheme.onPrimaryContainer,
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Black)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Default.Verified, null, tint = scheme.primary, modifier = Modifier.size(17.dp))
                        Text("Profesional verificado", color = scheme.onPrimaryContainer, fontWeight = FontWeight.Bold)
                    }
                    Text(provider.headline, color = scheme.onPrimaryContainer.copy(alpha = .88f), style = MaterialTheme.typography.titleMedium)
                    Text("★ $displayedRating  ·  $displayedReviewCount reseñas",
                        color = WorknowTokens.RatingGold, fontWeight = FontWeight.Bold)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ProfileStat("TRABAJOS", provider.completedJobs.toString(), Modifier.weight(1f))
                ProfileStat("RESEÑAS", displayedReviewCount.toString(), Modifier.weight(1f))
                ProfileStat("CALIFICACIÓN", displayedRating, Modifier.weight(1f))
            }
            Card(
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = scheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("Sobre el profesional", color = scheme.onSurface,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text(
                        provider.bio.ifBlank { "Este profesional todavía no ha agregado una descripción." },
                        color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            if (portfolio.isNotEmpty()) {
                Text("Trabajos realizados", color = scheme.onSurface,
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                portfolio.forEach { item ->
                    Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = scheme.surface),
                        modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            item.imageUrl?.let { url ->
                                AsyncImage(model = url, contentDescription = item.title,
                                    modifier = Modifier.fillMaxWidth().height(190.dp), contentScale = ContentScale.Crop)
                            }
                            Text(item.title, color = scheme.onSurface,
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (item.description.isNotBlank()) Text(item.description, color = scheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = scheme.surfaceVariant.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(shape = CircleShape, color = scheme.primaryContainer, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.Default.Verified, null, tint = scheme.primary, modifier = Modifier.padding(11.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                        Text("Reputación en WORKNOW", color = scheme.onSurface,
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (displayedReviewCount > 0)
                                "Calificación $displayedRating basada en $displayedReviewCount reseñas de clientes."
                            else "Todavía no hay reseñas de clientes para este profesional.",
                            color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = scheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Reseñas verificadas", color = scheme.onSurface,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("Solo se pueden publicar reseñas desde una reserva completada. Cada reserva admite una reseña por cliente.",
                        color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = onReviewClick, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Star, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("CALIFICAR ESTE SERVICIO")
                    }
                    if (reviews.isEmpty()) {
                        Text("Todavía no hay reseñas publicadas.", color = scheme.onSurfaceVariant)
                    } else {
                        reviews.forEach { review ->
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    repeat(review.rating) { Icon(Icons.Default.Star, null, tint = WorknowTokens.RatingGold, modifier = Modifier.size(16.dp)) }
                                    Text(review.createdAt.take(10), color = scheme.onSurfaceVariant,
                                        style = MaterialTheme.typography.labelSmall)
                                }
                                if (review.comment.isNotBlank()) Text(review.comment, color = scheme.onSurface)
                                review.photoUrl?.let { url ->
                                    AsyncImage(model = url, contentDescription = "Foto adjunta a la reseña",
                                        modifier = Modifier.fillMaxWidth().height(180.dp), contentScale = ContentScale.Crop)
                                }
                            }
                            HorizontalDivider(color = scheme.outlineVariant)
                        }
                    }

                }
            }
            Text("WORKNOW · PERÚ", color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ProfileStat(label: String, value: String, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = scheme.surface)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(value, color = scheme.primary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Text(label, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
    }
}
