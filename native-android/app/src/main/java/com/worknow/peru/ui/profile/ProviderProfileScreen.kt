package com.worknow.peru.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderProfileScreen(
    provider: SupabaseAuth.ProviderResult,
    auth: SupabaseAuth,
    onBack: () -> Unit,
    onReviewClick: () -> Unit = {}
) {
    var portfolio by remember(provider.userId) { mutableStateOf<List<SupabaseAuth.PortfolioItem>>(emptyList()) }
    var reviews by remember(provider.userId) { mutableStateOf<List<SupabaseAuth.ProviderReview>>(emptyList()) }

    LaunchedEffect(provider.userId) {
        portfolio = runCatching { auth.providerPortfolio(provider.userId) }.getOrDefault(emptyList())
        reviews = runCatching { auth.providerReviews(provider.userId) }.getOrDefault(emptyList())
    }

    val scheme = MaterialTheme.colorScheme
    val reviewCount = maxOf(provider.reviewCount, reviews.size)
    val rating = if (reviews.isNotEmpty()) {
        String.format(java.util.Locale.US, "%.1f", reviews.map { it.rating }.average())
    } else provider.rating
    val coverImage = portfolio.firstOrNull { !it.imageUrl.isNullOrBlank() }?.imageUrl

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Perfil profesional", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background)
            )
        },
        bottomBar = {
            Surface(color = scheme.surface, tonalElevation = 3.dp) {
                Button(
                    onClick = onReviewClick,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp).height(54.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Default.Star, contentDescription = null)
                    Spacer(Modifier.width(9.dp))
                    Text("Calificar servicio", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Full-width visual identity header: portfolio image, verified status and profile portrait.
            Box(Modifier.fillMaxWidth().height(290.dp)) {
                if (coverImage != null) {
                    AsyncImage(
                        model = coverImage,
                        contentDescription = "Trabajo realizado por ${provider.displayName}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(
                        Brush.linearGradient(listOf(scheme.primary, scheme.secondary, scheme.primaryContainer))
                    ))
                }
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = .06f),
                            .48f to Color.Black.copy(alpha = .30f),
                            1f to Color.Black.copy(alpha = .78f)
                        )
                    )
                )
                Column(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Surface(
                        color = Color.White.copy(alpha = .18f),
                        shape = RoundedCornerShape(50),
                        contentColor = Color.White
                    ) {
                        Row(
                            Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Verified, null, modifier = Modifier.size(15.dp))
                            Text("PROFESIONAL VERIFICADO", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        provider.displayName,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black
                    )
                    Text(provider.headline, color = Color.White.copy(alpha = .92f), style = MaterialTheme.typography.titleMedium)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Star, null, tint = Color(0xFFFFC247), modifier = Modifier.size(18.dp))
                        Text(rating, color = Color.White, fontWeight = FontWeight.Bold)
                        Text("·", color = Color.White.copy(alpha = .75f))
                        Text("$reviewCount reseñas", color = Color.White.copy(alpha = .9f), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(18.dp).size(82.dp),
                    shape = CircleShape,
                    color = scheme.surface,
                    border = androidx.compose.foundation.BorderStroke(3.dp, Color.White)
                ) {
                    if (!provider.avatarUrl.isNullOrBlank()) {
                        AsyncImage(provider.avatarUrl, "Foto de ${provider.displayName}", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    } else {
                        Icon(Icons.Default.Verified, null, tint = scheme.primary, modifier = Modifier.padding(22.dp))
                    }
                }
            }

            Column(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    ProfileStat("TRABAJOS", provider.completedJobs.toString(), Modifier.weight(1f))
                    ProfileStat("RESEÑAS", reviewCount.toString(), Modifier.weight(1f))
                    ProfileStat("PUNTUACIÓN", rating, Modifier.weight(1f))
                }

                ProfileSection(title = "Sobre el profesional", subtitle = "EXPERIENCIA Y ESPECIALIDAD") {
                    Text(
                        provider.bio.ifBlank { "Este profesional todavía no ha agregado una descripción." },
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }

                if (portfolio.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Proyectos realizados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("Una muestra de su trabajo", color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(portfolio.size.toString(), color = scheme.primary, fontWeight = FontWeight.Bold)
                        }
                        portfolio.forEach { item ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = scheme.surface)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    item.imageUrl?.let { url ->
                                        AsyncImage(
                                            model = url,
                                            contentDescription = item.title,
                                            modifier = Modifier.fillMaxWidth().height(190.dp),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        if (item.description.isNotBlank()) {
                                            Text(item.description, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                }
                            }
                        }
                    }
                }

                ProfileSection(title = "Reseñas de clientes", subtitle = "OPINIONES VERIFICADAS") {
                    if (reviews.isEmpty()) {
                        Text("Todavía no hay reseñas publicadas para este profesional.", color = scheme.onSurfaceVariant)
                    } else {
                        reviews.forEachIndexed { index, review ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        repeat(5) { star ->
                                            Icon(
                                                Icons.Default.Star,
                                                null,
                                                tint = if (star < review.rating) WorknowTokens.RatingGold else scheme.outlineVariant,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(review.createdAt.take(10), color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                                }
                                if (review.comment.isNotBlank()) {
                                    Text(review.comment, color = scheme.onSurface, style = MaterialTheme.typography.bodyMedium)
                                }
                                review.photoUrl?.let { url ->
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "Foto adjunta a la reseña",
                                        modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(14.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                            if (index != reviews.lastIndex) HorizontalDivider(color = scheme.outlineVariant)
                        }
                    }
                }

                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(scheme.primaryContainer.copy(alpha = .35f)).padding(15.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, null, tint = scheme.primary, modifier = Modifier.size(22.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Confianza WORKNOW", fontWeight = FontWeight.Bold, color = scheme.onSurface)
                        Text("Las reseñas se vinculan a servicios completados.", style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ProfileSection(
    title: String,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = scheme.primary, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = scheme.surface)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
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
            Modifier.fillMaxWidth().padding(vertical = 15.dp, horizontal = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(value, color = scheme.primary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black)
            Text(label, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
    }
}
