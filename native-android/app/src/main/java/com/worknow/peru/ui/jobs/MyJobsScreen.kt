package com.worknow.peru.ui.jobs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.worknow.peru.auth.NativeJob
import com.worknow.peru.auth.SupabaseAuth
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyJobsScreen(auth: SupabaseAuth, onBack: () -> Unit) {
    var jobs by remember { mutableStateOf<List<NativeJob>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun refresh() {
        loading = true
        error = null
        scope.launch {
            try { jobs = auth.myJobs() }
            catch (e: Exception) { error = e.message ?: "No se pudieron cargar tus trabajos." }
            finally { loading = false }
        }
    }
    LaunchedEffect(Unit) { refresh() }
    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = {
        TopAppBar(title = { Text("Mis trabajos", fontWeight = FontWeight.ExtraBold) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Volver") } },
            actions = { IconButton(onClick = { refresh() }, enabled = !loading) { Icon(Icons.Default.Refresh, "Actualizar") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
    }) { padding ->
        when {
            loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            error != null -> Text(error!!, Modifier.padding(padding).padding(20.dp), color = MaterialTheme.colorScheme.error)
            jobs.isEmpty() -> Column(Modifier.fillMaxSize().padding(padding).padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraLarge) {
                    Icon(Icons.Default.Work, null, tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(22.dp).size(38.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text("Aún no tienes trabajos", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Cuando publiques una solicitud, aparecerá aquí.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp),
                contentPadding = PaddingValues(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(jobs, key = { it.id }) { job ->
                    ElevatedCard(shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(job.title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                AssistChip(onClick = {}, label = { Text(job.status.replace('_', ' ')) })
                            }
                            Text(job.description, maxLines = 3, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(job.city, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.weight(1f))
                                Text("S/ ${job.offeredPrice}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
