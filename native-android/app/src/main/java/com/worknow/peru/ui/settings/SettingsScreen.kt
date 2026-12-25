package com.worknow.peru.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.worknow.peru.i18n.WorknowI18n
import com.worknow.peru.i18n.WorknowLanguage
import com.worknow.peru.ui.theme.WorknowTokens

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
    var languageMenuExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        val savedCode = context.getSharedPreferences("worknow_preferences", android.content.Context.MODE_PRIVATE)
            .getString("app_language", "es")
        WorknowI18n.language.value = WorknowLanguage.fromCode(savedCode)
    }
    val selectedLanguage = WorknowI18n.language.value

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(WorknowI18n.text("settings_title"), fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = WorknowI18n.text("back"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Column(
                    Modifier.fillMaxWidth().background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = .88f))
                        )
                    ).padding(horizontal = 22.dp, vertical = 25.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(50)) {
                            Text("WORKNOW  /  PERÚ", Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(16.dp)) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(11.dp).size(23.dp))
                        }
                    }
                    Text(WorknowI18n.text("settings_intro_title"), style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Black, lineHeight = 31.sp)
                    Text(WorknowI18n.text("settings_intro_body"), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .84f))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        listOf("Privacidad", "Idioma", "Apariencia").forEach { item ->
                            Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .12f), shape = RoundedCornerShape(50)) {
                                Text(item, Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            SettingsSectionTitle(WorknowI18n.text("language"), WorknowI18n.text("language_subtitle"))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PreferenceIcon(Icons.Default.Language)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(WorknowI18n.text("language"), fontWeight = FontWeight.Bold)
                            Text(selectedLanguage.nativeName, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Box {
                            OutlinedButton(onClick = { languageMenuExpanded = true }) {
                                Text(selectedLanguage.nativeName)
                                Icon(Icons.Default.ArrowDropDown, null)
                            }
                            DropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                                WorknowLanguage.entries.forEach { language ->
                                    DropdownMenuItem(
                                        text = { Text(language.nativeName) },
                                        leadingIcon = { if (language == selectedLanguage) Icon(Icons.Default.Check, null) },
                                        onClick = {
                                            WorknowI18n.language.value = language
                                            context.getSharedPreferences("worknow_preferences", android.content.Context.MODE_PRIVATE)
                                                .edit().putString("app_language", language.code).apply()
                                            languageMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                    Text("Español · English · עברית", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SettingsSectionTitle(WorknowI18n.text("appearance"), WorknowI18n.text("appearance_subtitle"))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PreferenceIcon(if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(WorknowI18n.text("dark_theme"), fontWeight = FontWeight.Bold)
                        Text(WorknowI18n.text(if (isDarkTheme) "dark_on" else "dark_off"),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = isDarkTheme, onCheckedChange = onThemeChange)
                }
            }

            SettingsSectionTitle(WorknowI18n.text("account"), WorknowI18n.text("account_subtitle"))
            PreferenceRow(Icons.Default.Person, WorknowI18n.text("professional_profile"), WorknowI18n.text("profile_subtitle"), onProfile)
            PreferenceRow(Icons.Default.Notifications, WorknowI18n.text("notifications"), WorknowI18n.text("notifications_subtitle"), onNotifications)
            PreferenceRow(Icons.Default.ReceiptLong, WorknowI18n.text("payments"), WorknowI18n.text("payments_subtitle"), onPayments)
            PreferenceRow(Icons.Default.LocationOn, WorknowI18n.text("service_area"), WorknowI18n.text("service_area_subtitle"), onServiceArea)

            if (showAdmin) {
                SettingsSectionTitle(WorknowI18n.text("administration"), WorknowI18n.text("admin_subtitle"))
                PreferenceRow(Icons.Default.AdminPanelSettings, WorknowI18n.text("admin_panel"),
                    WorknowI18n.text("admin_panel_subtitle"), onAdmin)
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .65f)
            ) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp))
                    Text(WorknowI18n.text("preference_saved"), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Default.Logout, contentDescription = null)
                Spacer(Modifier.width(9.dp))
                Text("Cerrar sesión", fontWeight = FontWeight.Bold)
            }

            Text("WORKNOW Perú", modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PreferenceIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = .12f), shape = RoundedCornerShape(14.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(11.dp).size(22.dp))
    }
}

@Composable
private fun PreferenceRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(WorknowTokens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(17.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            PreferenceIcon(icon)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
