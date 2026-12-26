package com.worknow.peru.ui.notifications

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worknow.peru.data.ActivityKind
import com.worknow.peru.data.WorknowMarketplaceStore
import com.worknow.peru.ui.theme.WorknowTokens
import com.worknow.peru.ui.theme.worknowCardSurface

private data class NotificationFeedItem(
    val id: String,
    val jobId: String,
    val jobTitle: String,
    val message: String,
    val timestamp: String,
    val kind: ActivityKind
)

private fun iconForKind(kind: ActivityKind): ImageVector = when (kind) {
    ActivityKind.CREATED -> Icons.Default.AddCircleOutline
    ActivityKind.QUOTE -> Icons.Default.Gavel
    ActivityKind.STATUS -> Icons.Default.LocalShipping
    ActivityKind.PIN -> Icons.Default.VerifiedUser
    ActivityKind.EXTRA -> Icons.Default.AddShoppingCart
    ActivityKind.SIGNATURE -> Icons.Default.Draw
    ActivityKind.PAYMENT -> Icons.Default.Payments
    ActivityKind.RATING -> Icons.Default.Star
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onViewJobs: () -> Unit = {},
    onOpenJob: (String) -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val cardSurface = worknowCardSurface()
    val feedItems = remember(WorknowMarketplaceStore.jobs) {
        WorknowMarketplaceStore.jobs.flatMap { job ->
            job.activityLog.asReversed().map { ev ->
                NotificationFeedItem(
                    id = "${job.id}-${ev.id}",
                    jobId = job.id,
                    jobTitle = job.title,
                    message = ev.label,
                    timestamp = ev.timestamp,
                    kind = ev.kind
                )
            }
        }
    }

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Notificaciones", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = WorknowTokens.ScreenHorizontalPadding,
                end = WorknowTokens.ScreenHorizontalPadding,
                top = 14.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                    colors = CardDefaults.cardColors(containerColor = scheme.primary)
                ) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(scheme.primaryContainer, scheme.primary)
                                )
                            )
                            .padding(horizontal = 22.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = scheme.onPrimary.copy(alpha = .16f), shape = RoundedCornerShape(50)) {
                                Text(
                                    "WORKNOW  /  ACTIVIDAD",
                                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = scheme.onPrimary,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Surface(color = scheme.onPrimary.copy(alpha = .16f), shape = RoundedCornerShape(14.dp)) {
                                Icon(
                                    Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = scheme.onPrimary,
                                    modifier = Modifier.padding(10.dp).size(22.dp)
                                )
                            }
                        }
                        Text(
                            "Siempre al día.\nSin perder ningún detalle.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = scheme.onPrimary,
                            fontWeight = FontWeight.Black,
                            lineHeight = 31.sp
                        )
                        Text(
                            "${feedItems.size} actualizaciones recientes en tus solicitudes y pagos.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onPrimary.copy(alpha = .88f)
                        )
                    }
                }
            }

            if (feedItems.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                        colors = CardDefaults.cardColors(containerColor = cardSurface),
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f))
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                color = scheme.primary.copy(alpha = .12f),
                                shape = RoundedCornerShape(22.dp)
                            ) {
                                Icon(
                                    Icons.Default.NotificationsNone,
                                    contentDescription = null,
                                    tint = scheme.primary,
                                    modifier = Modifier.padding(22.dp).size(42.dp)
                                )
                            }
                            Text(
                                "Todavía no hay novedades",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                "Cuando recibas cotizaciones, avances de ruta o pagos, aparecerán aquí.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onViewJobs,
                                modifier = Modifier.fillMaxWidth().height(WorknowTokens.ControlHeight),
                                shape = RoundedCornerShape(WorknowTokens.RadiusControl)
                            ) {
                                Icon(Icons.Default.WorkOutline, contentDescription = null)
                                Spacer(Modifier.width(9.dp))
                                Text("VER MIS TRABAJOS", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(feedItems, key = { it.id }) { item ->
                    Card(
                        onClick = { onOpenJob(item.jobId) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                        colors = CardDefaults.cardColors(containerColor = cardSurface),
                        border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .45f))
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = scheme.secondaryContainer,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        iconForKind(item.kind),
                                        contentDescription = null,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    item.message,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${item.jobId} · ${item.jobTitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (item.timestamp.isNotBlank()) {
                                    Text(
                                        item.timestamp,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onViewJobs,
                        modifier = Modifier.fillMaxWidth().height(WorknowTokens.ControlHeight),
                        shape = RoundedCornerShape(WorknowTokens.RadiusControl)
                    ) {
                        Icon(Icons.Default.WorkOutline, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("IR A MIS TRABAJOS", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
