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
private fun SignInScreen(auth: SupabaseAuth, onBack: () -> Unit, onAuthenticated: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TextButton(onClick = onBack, enabled = !busy) { Text("← Volver") }
            Text(if (isSignUp) "Crea tu cuenta" else "Bienvenido de nuevo", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(if (isSignUp) "Regístrate para empezar en WORKNOW Perú." else "Inicia sesión en WORKNOW Perú.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (isSignUp) OutlinedTextField(value = fullName, onValueChange = { fullName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Nombre completo") }, singleLine = true, enabled = !busy)
            OutlinedTextField(value = email, onValueChange = { email = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Correo electrónico") }, singleLine = true, enabled = !busy)
            OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Contraseña (mínimo 8 caracteres)") }, singleLine = true, enabled = !busy, visualTransformation = PasswordVisualTransformation())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
            Button(onClick = {
                error = null; message = null; busy = true
                scope.launch {
                    try {
                        if (isSignUp) {
                            val result = auth.signUp(email, password, fullName)
                            if (result.session != null) onAuthenticated() else { message = "Cuenta creada. Revisa tu correo para confirmar y luego inicia sesión."; isSignUp = false }
                        } else { auth.signIn(email, password); onAuthenticated() }
                    } catch (e: Exception) { error = e.message ?: "No se pudo completar la autenticación." }
                    finally { busy = false }
                }
            }, enabled = !busy && email.isNotBlank() && password.length >= 8 && (!isSignUp || fullName.trim().length >= 2), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else Text(if (isSignUp) "CREAR CUENTA" else "INICIAR SESIÓN")
            }
            TextButton(onClick = { isSignUp = !isSignUp; error = null; message = null }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(if (isSignUp) "¿Ya tienes cuenta? Inicia sesión" else "¿Nuevo en WORKNOW? Crear cuenta")
            }
            Text("Tu cuenta se autentica directamente con Supabase. Los permisos profesionales se asignan únicamente desde el servidor.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(auth: SupabaseAuth, onSignOut: () -> Unit) {
    val scope = rememberCoroutineScope()
    var signingOut by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    Scaffold(topBar = {
        TopAppBar(title = { Text("WORKNOW", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary) }, actions = {
            TextButton(enabled = !signingOut, onClick = {
                signingOut = true
                scope.launch {
                    try { auth.signOut(); onSignOut() }
                    catch (e: Exception) { error = e.message ?: "No se pudo cerrar sesión." }
                    finally { signingOut = false }
                }
            }) { Text(if (signingOut) "..." else "SALIR") }
        })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Hola", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("¿Qué necesitas resolver hoy?", style = MaterialTheme.typography.titleLarge)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Card { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Publica un trabajo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Describe el servicio, indica tu zona y define tu oferta.")
                Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("CREAR SOLICITUD") }
            } }
            Card { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tus solicitudes", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Aquí aparecerán tus trabajos y el estado de cada solicitud.")
            } }
            Text("La autenticación está conectada. Las funciones de publicación y gestión de trabajos aún están en migración.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorknowTopBar() { }
