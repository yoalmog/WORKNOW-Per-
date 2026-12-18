package com.worknow.peru

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTheme
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WorknowTheme { WorknowApp() } }
    }
}

private object Routes {
    const val Welcome = "welcome"
    const val SignIn = "sign-in"
    const val Home = "home"
}

@Composable
private fun WorknowApp() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val auth = remember(context) { SupabaseAuth(context.applicationContext) }
    LaunchedEffect(Unit) {
        if (auth.restoreSession() != null) nav.navigate(Routes.Home) {
            popUpTo(Routes.Welcome) { inclusive = true }
        }
    }
    NavHost(navController = nav, startDestination = Routes.Welcome) {
        composable(Routes.Welcome) {
            WelcomeScreen(
                onCustomer = { nav.navigate(Routes.SignIn) },
                onProvider = { nav.navigate(Routes.SignIn) }
            )
        }
        composable(Routes.SignIn) {
            SignInScreen(auth = auth, onBack = { nav.popBackStack() }, onAuthenticated = { nav.navigate(Routes.Home) { popUpTo(Routes.Welcome) { inclusive = true } } })
        }
        composable(Routes.Home) {
            HomeScreen(auth = auth, onSignOut = { nav.navigate(Routes.Welcome) { popUpTo(Routes.Home) { inclusive = true } } })
        }
    }
}

@Composable
private fun WelcomeScreen(onCustomer: () -> Unit, onProvider: () -> Unit) {
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Surface(color = MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.large) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.HomeRepairService, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("WORKNOW", style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Black)
                        Text("SERVICIOS LOCALES · PERÚ",
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .85f),
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text("Resuelve lo de casa. A tu precio.",
                style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Text("Publica lo que necesitas y conecta con profesionales de tu zona.",
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            NativeFeature(Icons.Default.Build, "Profesionales locales verificados")
            NativeFeature(Icons.Default.LocationOn, "Servicios cerca de ti")
            NativeFeature(Icons.Default.Person, "Tú decides a quién contratar")
            Spacer(Modifier.height(12.dp))
            Button(onClick = onCustomer, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text("BUSCO UN SERVICIO")
                Spacer(Modifier.width(8.dp))
                Icon(Icons.Default.ArrowForward, contentDescription = null)
            }
            OutlinedButton(onClick = onProvider, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Text("SOY PROFESIONAL")
            }
            Text("Versión nativa Android · Kotlin + Jetpack Compose",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NativeFeature(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.medium) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(12.dp),
                tint = MaterialTheme.colorScheme.primary)
        }
        Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SignInScreen(onBack: () -> Unit, onContinue: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TextButton(onClick = onBack) { Text("← Volver") }
            Text("Bienvenido de nuevo", style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold)
            Text("Inicia sesión en WORKNOW Perú.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(value = email, onValueChange = { email = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Correo electrónico") },
                singleLine = true)
            OutlinedTextField(value = password, onValueChange = { password = it },
                modifier = Modifier.fillMaxWidth(), label = { Text("Contraseña") },
                singleLine = true, visualTransformation = PasswordVisualTransformation())
            Button(onClick = onContinue, enabled = email.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("CONTINUAR")
            }
            Text("Pantalla de estructura inicial. La autenticación real de Supabase se conectará en la siguiente etapa.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(onProfile: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(title = {
                Text("WORKNOW", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
            }, actions = { IconButton(onClick = onProfile) { Icon(Icons.Default.Person, contentDescription = "Perfil") } })
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Hola 👋", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("¿Qué necesitas resolver hoy?", style = MaterialTheme.typography.titleLarge)
            Card {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Publica un trabajo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Describe el servicio, indica tu zona y define tu oferta.")
                    Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("CREAR SOLICITUD") }
                }
            }
            Card {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tus solicitudes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Aquí aparecerán tus trabajos y el estado de cada solicitud.")
                }
            }
            Text("Prototipo nativo: los botones todavía no ejecutan operaciones reales.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorknowTopBar() { }
