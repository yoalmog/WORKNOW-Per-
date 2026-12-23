package com.worknow.peru.ui.settings

import android.content.Context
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
    val prefs = remember(context) { context.getSharedPreferences("worknow_preferences", Context.MODE_PRIVATE) }
    var languageMenuExpanded by remember { mutableStateOf(false) }
    var notificationsEnabled by remember { mutableStateOf(prefs.getBoolean("notifications_enabled", true)) }

    LaunchedEffect(Unit) {
        val savedCode = prefs.getString("app_language", "es")
        WorknowI18n.language.value = WorknowLanguage.fromCode(savedCode)
    }
    val selectedLanguage = WorknowI18n.language.value
    val scheme = MaterialTheme.colorScheme

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                title = { Text(WorknowI18n.text("settings_title"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = WorknowI18n.text("back"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background)
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = WorknowTokens.ScreenHorizontalPadding, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Compact Peruvian Teal header card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusHero),
                color = WorknowTokens.Primary
            ) {
                Row(
                    Modifier.fillMaxWidth().background(
                        Brush.horizontalGradient(listOf(WorknowTokens.Primary, WorknowTokens.PrimaryBright))
                    ).padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(color = Color.White.copy(alpha = .16f), shape = CircleShape, modifier = Modifier.size(48.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            WorknowI18n.text("settings_intro_title"),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            WorknowI18n.text("settings_intro_body"),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = .85f)
                        )
                    }
                }
            }

            // Grouped settings list matching the PNG dark-mode settings layout
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                color = scheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = .35f))
            ) {
                Column {
                    SettingsListRow(
                        icon = Icons.Default.Person,
                        iconTint = Color(0xFF0D7C7B),
                        title = WorknowI18n.text("professional_profile"),
                        subtitle = WorknowI18n.text("profile_subtitle"),
                        onClick = onProfile
                    )
                    HorizontalDivider(Modifier.padding(start = 66.dp), color = scheme.outlineVariant.copy(alpha = .3f))

                    // Notifications toggle row
                    Row(
                        Modifier.fillMaxWidth().clickable { onNotifications() }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsIconBadge(Icons.Default.Notifications, Color(0xFF38BDF8))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(WorknowI18n.text("notifications"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(WorknowI18n.text("notifications_subtitle"), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = notificationsEnabled,
                            onCheckedChange = {
                                notificationsEnabled = it
                                prefs.edit().putBoolean("notifications_enabled", it).apply()
                            },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = WorknowTokens.PrimaryBright,
                                checkedThumbColor = Color.White
                            )
                        )
                    }
                    HorizontalDivider(Modifier.padding(start = 66.dp), color = scheme.outlineVariant.copy(alpha = .3f))

                    // Dark mode toggle row
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SettingsIconBadge(
                            if (isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                            WorknowTokens.RatingGold
                        )
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(WorknowI18n.text("dark_theme"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(WorknowI18n.text(if (isDarkTheme) "dark_on" else "dark_off"), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = isDarkTheme,
                            onCheckedChange = onThemeChange,
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = WorknowTokens.PrimaryBright,
                                checkedThumbColor = Color.White
                            )
                        )
                    }
                    HorizontalDivider(Modifier.padding(start = 66.dp), color = scheme.outlineVariant.copy(alpha = .3f))

                    // Language selector row
                    Box {
                        Row(
                            Modifier.fillMaxWidth().clickable { languageMenuExpanded = true }.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SettingsIconBadge(Icons.Default.Language, Color(0xFF818CF8))
                            Text(
                                WorknowI18n.text("language"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(selectedLanguage.nativeName, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = scheme.onSurfaceVariant)
                        }
                        DropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                            WorknowLanguage.entries.forEach { language ->
                                DropdownMenuItem(
                                    text = { Text(language.nativeName) },
                                    leadingIcon = { if (language == selectedLanguage) Icon(Icons.Default.Check, null, tint = scheme.primary) },
                                    onClick = {
                                        WorknowI18n.language.value = language
                                        prefs.edit().putString("app_language", language.code).apply()
                                        languageMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(start = 66.dp), color = scheme.outlineVariant.copy(alpha = .3f))

                    SettingsListRow(
                        icon = Icons.Default.ReceiptLong,
                        iconTint = WorknowTokens.Success,
                        title = WorknowI18n.text("payments"),
                        subtitle = WorknowI18n.text("payments_subtitle"),
                        onClick = onPayments
                    )
                    HorizontalDivider(Modifier.padding(start = 66.dp), color = scheme.outlineVariant.copy(alpha = .3f))

                    SettingsListRow(
                        icon = Icons.Default.LocationOn,
                        iconTint = WorknowTokens.PrimaryBright,
                        title = WorknowI18n.text("service_area"),
                        subtitle = WorknowI18n.text("service_area_subtitle"),
                        onClick = onServiceArea
                    )
                }
            }

            if (showAdmin) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(WorknowTokens.RadiusCard),
                    color = scheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, scheme.primary.copy(alpha = .35f))
                ) {
                    SettingsListRow(
                        icon = Icons.Default.AdminPanelSettings,
                        iconTint = scheme.primary,
                        title = WorknowI18n.text("admin_panel"),
                        subtitle = WorknowI18n.text("admin_panel_subtitle"),
                        onClick = onAdmin
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(WorknowTokens.RadiusControl),
                color = scheme.surfaceContainerLow
            ) {
                Row(
                    Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                    Text(WorknowI18n.text("preference_saved"), style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }

            // Bold red pill sign-out button matching the PNG mockup
            Button(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorknowTokens.Error,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cerrar Sesión", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            }

            Text(
                "WORKNOW Perú · v1.0",
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, tint: Color) {
    Surface(color = tint.copy(alpha = .15f), shape = CircleShape, modifier = Modifier.size(38.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SettingsListRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SettingsIconBadge(icon, iconTint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
