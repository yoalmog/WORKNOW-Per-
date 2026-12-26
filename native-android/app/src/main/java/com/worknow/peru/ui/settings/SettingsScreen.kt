package com.worknow.peru.ui.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.worknow.peru.data.WorknowMarketplaceStore
import com.worknow.peru.i18n.WorknowI18n
import com.worknow.peru.i18n.WorknowLanguage
import com.worknow.peru.ui.theme.WorknowTokens
import com.worknow.peru.ui.theme.worknowCardSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    isDarkTheme: Boolean,
    onThemeChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onNotifications: () -> Unit = {},
    onProfile: () -> Unit = {},
    onServiceArea: () -> Unit = {},
    onPayments: () -> Unit = {},
    onAdmin: () -> Unit = {},
    showAdmin: Boolean = false,
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme
    val cardSurface = worknowCardSurface()
    var notice by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val savedCode = context.getSharedPreferences("worknow_preferences", android.content.Context.MODE_PRIVATE)
            .getString("app_language", "es")
        WorknowI18n.language.value = WorknowLanguage.fromCode(savedCode)
    }
    val selectedLanguage = WorknowI18n.language.value

    val csvExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(WorknowMarketplaceStore.buildPaymentsCsv().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                isError = false
                notice = "CSV de pagos exportado (${WorknowMarketplaceStore.payments.size} filas)."
            }.onFailure {
                isError = true
                notice = "No se pudo guardar el archivo CSV."
            }
        }
    }

    val jsonExporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(WorknowMarketplaceStore.exportBackupJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                isError = false
                notice = "Respaldo JSON exportado correctamente."
            }.onFailure {
                isError = true
                notice = "No se pudo exportar el respaldo JSON."
            }
        }
    }

    val jsonImporter = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: throw IllegalStateException("Archivo vacío")
            }.fold(
                onSuccess = { raw ->
                    WorknowMarketplaceStore.restoreBackupJson(raw).fold(
                        onSuccess = { summary -> isError = false; notice = summary },
                        onFailure = { err -> isError = true; notice = err.message ?: "Archivo JSON inválido." }
                    )
                },
                onFailure = { err ->
                    isError = true
                    notice = err.message ?: "No se pudo leer el archivo."
                }
            )
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Restablecer datos locales") },
            text = { Text("Esto restaurará los trabajos, cotizaciones, pagos y firma iniciales de Cusco y Lima. ¿Deseas continuar?") },
            confirmButton = {
                Button(
                    onClick = {
                        WorknowMarketplaceStore.resetLocalState()
                        confirmReset = false
                        isError = false
                        notice = "Datos locales restablecidos."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = scheme.error)
                ) {
                    Text("Restablecer")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) { Text("Cancelar") }
            }
        )
    }

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(WorknowI18n.text("settings_title"), fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = WorknowI18n.text("back"))
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = cardSurface)
                )
                HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .4f))
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            notice?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isError) scheme.errorContainer else WorknowTokens.SuccessContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        msg,
                        Modifier.padding(14.dp),
                        color = if (isError) scheme.onErrorContainer else WorknowTokens.OnSuccessContainer,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Primary grouped card: Profile, Notifications, Dark Mode
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                color = cardSurface,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f))
            ) {
                Column {
                    GroupedSettingsRow(
                        icon = Icons.Default.Person,
                        iconTint = scheme.primary,
                        iconBg = scheme.secondaryContainer.copy(alpha = .6f),
                        title = WorknowI18n.text("professional_profile"),
                        onClick = onProfile
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .3f))
                    GroupedSettingsRow(
                        icon = Icons.Default.Notifications,
                        iconTint = scheme.primary,
                        iconBg = scheme.secondaryContainer.copy(alpha = .6f),
                        title = WorknowI18n.text("notifications"),
                        onClick = onNotifications
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .3f))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(scheme.secondaryContainer.copy(alpha = .6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                                contentDescription = null,
                                tint = WorknowTokens.RatingGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(WorknowI18n.text("dark_theme"), Modifier.weight(1f), fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
                        Switch(checked = isDarkTheme, onCheckedChange = onThemeChange)
                    }
                }
            }

            // Inline 3-way language selector card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                color = cardSurface,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f))
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(scheme.secondaryContainer.copy(alpha = .6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(WorknowI18n.text("language"), fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
                            Text(selectedLanguage.nativeName, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorknowLanguage.entries.forEach { language ->
                            val selected = language == selectedLanguage
                            Surface(
                                onClick = {
                                    WorknowI18n.language.value = language
                                    context.getSharedPreferences("worknow_preferences", android.content.Context.MODE_PRIVATE)
                                        .edit().putString("app_language", language.code).apply()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                                color = if (selected) scheme.primary else scheme.surfaceContainerLow
                            ) {
                                Text(
                                    language.nativeName,
                                    Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                    color = if (selected) scheme.onPrimary else scheme.onSurface,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Secondary grouped card: Payments, Service Area, Admin
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                color = cardSurface,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f))
            ) {
                Column {
                    GroupedSettingsRow(
                        icon = Icons.Default.ReceiptLong,
                        iconTint = scheme.primary,
                        iconBg = scheme.surfaceContainerLow,
                        title = WorknowI18n.text("payments"),
                        onClick = onPayments
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .3f))
                    GroupedSettingsRow(
                        icon = Icons.Default.LocationOn,
                        iconTint = scheme.primary,
                        iconBg = scheme.surfaceContainerLow,
                        title = WorknowI18n.text("service_area"),
                        onClick = onServiceArea
                    )
                    if (showAdmin) {
                        HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .3f))
                        GroupedSettingsRow(
                            icon = Icons.Default.AdminPanelSettings,
                            iconTint = scheme.primary,
                            iconBg = scheme.surfaceContainerLow,
                            title = WorknowI18n.text("admin_panel"),
                            onClick = onAdmin
                        )
                    }
                }
            }

            // CSV Payout Export & JSON Backup / Restore / Local Reset
            Text(
                WorknowI18n.text("data_backup_section"),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = scheme.primary
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                color = cardSurface,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .4f))
            ) {
                Column {
                    GroupedSettingsRow(
                        icon = Icons.Default.TableChart,
                        iconTint = scheme.primary,
                        iconBg = scheme.secondaryContainer.copy(alpha = .6f),
                        title = WorknowI18n.text("export_csv"),
                        onClick = { csvExporter.launch("worknow_pagos_peru.csv") }
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .3f))
                    GroupedSettingsRow(
                        icon = Icons.Default.SaveAlt,
                        iconTint = scheme.primary,
                        iconBg = scheme.secondaryContainer.copy(alpha = .6f),
                        title = WorknowI18n.text("export_json"),
                        onClick = { jsonExporter.launch("worknow_respaldo.json") }
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .3f))
                    GroupedSettingsRow(
                        icon = Icons.Default.UploadFile,
                        iconTint = scheme.primary,
                        iconBg = scheme.surfaceContainerLow,
                        title = WorknowI18n.text("restore_json"),
                        onClick = { jsonImporter.launch(arrayOf("application/json", "*/*")) }
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .3f))
                    GroupedSettingsRow(
                        icon = Icons.Default.Share,
                        iconTint = scheme.primary,
                        iconBg = scheme.surfaceContainerLow,
                        title = "Compartir resumen CSV",
                        onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "WORKNOW Perú — Pagos CSV")
                                putExtra(Intent.EXTRA_TEXT, WorknowMarketplaceStore.buildPaymentsCsv())
                            }
                            context.startActivity(Intent.createChooser(share, "Compartir CSV de pagos"))
                        }
                    )
                    HorizontalDivider(color = scheme.outlineVariant.copy(alpha = .3f))
                    GroupedSettingsRow(
                        icon = Icons.Default.RestartAlt,
                        iconTint = scheme.error,
                        iconBg = scheme.errorContainer.copy(alpha = .6f),
                        title = WorknowI18n.text("reset_local_data"),
                        onClick = { confirmReset = true }
                    )
                }
            }

            // Solid red pill logout button
            Button(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(WorknowTokens.ControlHeight),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.onError)
            ) {
                Text("Cerrar Sesión", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }

            Text(
                "WORKNOW Perú",
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun GroupedSettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    iconBg: Color,
    title: String,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Text(title, Modifier.weight(1f), fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyLarge)
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
