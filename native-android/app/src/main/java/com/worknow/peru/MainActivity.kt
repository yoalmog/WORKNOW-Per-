package com.worknow.peru

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTheme
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    var oauthCallbackUri by mutableStateOf<Uri?>(null)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        oauthCallbackUri = intent?.data
        setContent { WorknowTheme { WorknowApp() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        oauthCallbackUri = intent.data
    }

    fun consumeOAuthCallback() {
        oauthCallbackUri = null
    }
}

private object Routes {
    const val Welcome = "welcome"
    const val SignIn = "sign-in"
    const val Home = "home"
    const val CreateJob = "create-job"
    const val JobCreated = "job-created"
    const val ProviderApplication = "provider-application"
    const val ProviderSearch = "provider-search"
}

@Composable
private fun WorknowApp() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val auth = remember(context) { SupabaseAuth(context.applicationContext) }
    val activity = context as? MainActivity
    var oauthError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activity?.oauthCallbackUri) {
        val callback = activity?.oauthCallbackUri ?: return@LaunchedEffect
        activity.consumeOAuthCallback()
        val code = callback.getQueryParameter("code")
        val providerError = callback.getQueryParameter("error_description")
            ?: callback.getQueryParameter("error")
        try {
            if (!providerError.isNullOrBlank()) throw IllegalStateException(providerError)
            if (code.isNullOrBlank()) throw IllegalStateException("Google sign-in was cancelled or did not return an authorization code.")
            auth.exchangeGoogleCode(code)
            oauthError = null
            nav.navigate(Routes.Home) {
                popUpTo(Routes.Welcome) { inclusive = true }
                launchSingleTop = true
            }
        } catch (e: Exception) {
            oauthError = e.message ?: "No se pudo iniciar sesión con Google."
            nav.navigate(Routes.SignIn) { launchSingleTop = true }
        }
    }

    LaunchedEffect(auth, nav) {
        // Session restoration must never prevent the public welcome screen from rendering.
        // Android Keystore / encrypted preferences can fail on some devices after restore,
        // app-data migration, or OS updates; treat that as a signed-out startup.
        val restored = try {
            auth.restoreSession()
        } catch (error: Exception) {
            android.util.Log.e("WORKNOW", "Could not restore the saved session; opening Welcome screen.", error)
            null
        }
        if (restored != null) {
            nav.navigate(Routes.Home) {
                popUpTo(Routes.Welcome) { inclusive = true }
                launchSingleTop = true
            }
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
            SignInScreen(auth = auth, onBack = { nav.popBackStack() }, onAuthenticated = { nav.navigate(Routes.Home) { popUpTo(Routes.Welcome) { inclusive = true } } }, onGoogleSignIn = { oauthError = null; context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(auth.googleOAuthUrl()))) }, oauthError = oauthError)
        }
        composable(Routes.Home) {
            HomeScreen(
                auth = auth,
                onCreateJob = { nav.navigate(Routes.CreateJob) },
                onProviderApply = { nav.navigate(Routes.ProviderApplication) },
                onExplore = { nav.navigate(Routes.ProviderSearch) },
                onSignOut = { nav.navigate(Routes.Welcome) { popUpTo(Routes.Home) { inclusive = true } } }
            )
        }
        composable(Routes.CreateJob) {
            CreateJobScreen(
                auth = auth,
                onBack = { nav.popBackStack() },
                onCreated = { nav.navigate(Routes.JobCreated) { popUpTo(Routes.CreateJob) { inclusive = true } } }
            )
        }
        composable(Routes.ProviderApplication) { ProviderApplicationScreen(auth = auth, onBack = { nav.popBackStack() }) }
        composable(Routes.ProviderSearch) { ProviderSearchScreen(auth = auth, onBack = { nav.popBackStack() }) }
        composable(Routes.JobCreated) {
            JobCreatedScreen(onDone = {
                nav.navigate(Routes.Home) { popUpTo(Routes.JobCreated) { inclusive = true } }
            })
        }
    }
}

@Composable
private fun WelcomeScreen(onCustomer: () -> Unit, onProvider: () -> Unit) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.primary) {
                    Icon(Icons.Default.HomeRepairService, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.padding(13.dp).size(30.dp))
                }
                Column {
                    Text("WORKNOW", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.onBackground, letterSpacing = 1.2.sp)
                    Text("PERÚ  ·  SERVICIOS LOCALES", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.sp)
                }
                Spacer(Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.extraLarge) {
                    Text("PERÚ", modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold)
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primary
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f), shape = MaterialTheme.shapes.extraLarge) {
                        Text("TU HOGAR. TUS REGLAS.", Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                    Text("Lo que necesitas,\ncon quien sabe hacerlo.",
                        style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimary, lineHeight = 40.sp)
                    Text("Encuentra profesionales de confianza para resolver los trabajos de tu día a día.",
                        style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .86f))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                        Text("Servicios cerca de ti · En todo Perú", color = MaterialTheme.colorScheme.onPrimary,
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("Una forma más fácil de avanzar", style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                NativeFeature(Icons.Default.Build, "Profesionales locales", "Conecta con especialistas de tu zona.")
                NativeFeature(Icons.Default.LocationOn, "A tu manera", "Describe el trabajo y define tu oferta.")
                NativeFeature(Icons.Default.Person, "Tú eliges", "Revisa opciones y decide con quién trabajar.")
            }
            Spacer(Modifier.height(2.dp))
            Button(onClick = onCustomer, modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = MaterialTheme.shapes.large) {
                Text("BUSCO UN SERVICIO", fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Default.ArrowForward, contentDescription = null)
            }
            OutlinedButton(onClick = onProvider, modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.large) {
                Text("SOY PROFESIONAL", fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
            }
            Text("WORKNOW · PLATAFORMA NATIVA ANDROID", modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NativeFeature(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
            Icon(icon, contentDescription = null, modifier = Modifier.padding(14.dp).size(22.dp),
                tint = MaterialTheme.colorScheme.primary)
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SignInScreen(auth: SupabaseAuth, onBack: () -> Unit, onAuthenticated: () -> Unit, onGoogleSignIn: () -> Unit, oauthError: String?) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraLarge) {
                Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(18.dp).size(34.dp))
            }
            TextButton(onClick = onBack, enabled = !busy) { Text("← Volver") }
            Text(if (isSignUp) "Crea tu cuenta" else "Bienvenido de nuevo", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
            Text(if (isSignUp) "Regístrate para empezar en WORKNOW Perú." else "Accede a tu cuenta y continúa con tus servicios.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
            if (isSignUp) OutlinedTextField(value = fullName, onValueChange = { fullName = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Nombre completo") }, singleLine = true, enabled = !busy, shape = MaterialTheme.shapes.large)
            OutlinedTextField(value = email, onValueChange = { email = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Correo electrónico") }, singleLine = true, enabled = !busy, shape = MaterialTheme.shapes.large)
            OutlinedTextField(value = password, onValueChange = { password = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Contraseña (mínimo 8 caracteres)") }, singleLine = true, enabled = !busy, visualTransformation = PasswordVisualTransformation(), shape = MaterialTheme.shapes.large)
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
            oauthError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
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
            OutlinedButton(
                onClick = { error = null; message = null; onGoogleSignIn() },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Text("G", fontWeight = FontWeight.Black, fontSize = 20.sp)
                Spacer(Modifier.width(10.dp))
                Text("CONTINUAR CON GOOGLE", fontWeight = FontWeight.Bold)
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
private fun HomeScreen(auth: SupabaseAuth, onCreateJob: () -> Unit, onProviderApply: () -> Unit, onExplore: () -> Unit, onSignOut: () -> Unit) {
    val scope = rememberCoroutineScope()
    var signingOut by remember { mutableStateOf(false) }
    var loadingJobs by remember { mutableStateOf(true) }
    var jobs by remember { mutableStateOf<List<com.worknow.peru.auth.NativeJob>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    fun refreshJobs() {
        loadingJobs = true
        error = null
        scope.launch {
            try { jobs = auth.myJobs() }
            catch (e: Exception) { error = e.message ?: "No se pudieron cargar tus solicitudes." }
            finally { loadingJobs = false }
        }
    }
    LaunchedEffect(Unit) { refreshJobs() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("WORKNOW", fontWeight = FontWeight.Black, letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.primary)
                        Text("Tu espacio de servicios", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    IconButton(onClick = { refreshJobs() }, enabled = !loadingJobs) {
                        Icon(Icons.Default.Refresh, contentDescription = "Actualizar solicitudes")
                    }
                    TextButton(enabled = !signingOut, onClick = {
                        signingOut = true
                        scope.launch {
                            try { auth.signOut(); onSignOut() }
                            catch (e: Exception) { error = e.message ?: "No se pudo cerrar sesión." }
                            finally { signingOut = false }
                        }
                    }) { Text(if (signingOut) "..." else "SALIR", fontWeight = FontWeight.Bold) }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("¡Hola! 👋", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
                Text("¿Qué necesitas resolver hoy?", style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(color = MaterialTheme.colorScheme.primary, shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .14f),
                        shape = MaterialTheme.shapes.medium) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(9.dp).size(22.dp))
                    }
                    Text("¿Tienes algo por hacer?", style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                    Text("Publica tu trabajo, cuéntanos qué necesitas y recibe propuestas de profesionales.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .86f))
                    Button(onClick = onCreateJob, modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary)) {
                        Text("CREAR SOLICITUD", fontWeight = FontWeight.ExtraBold, letterSpacing = .5.sp)
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.Default.ArrowForward, contentDescription = null)
                    }
                }
            }
            Button(onClick = onExplore, modifier = Modifier.fillMaxWidth().height(54.dp)) {
                Icon(Icons.Default.Search, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("BUSCAR PROFESIONALES", fontWeight = FontWeight.Bold)
            }
            Text("Explora tu zona", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            NativeProviderMap(Modifier.fillMaxWidth().height(190.dp))
            OutlinedCard(onClick = onProviderApply, modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
                        Icon(Icons.Default.Work, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(12.dp).size(24.dp))
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("¿Eres profesional?", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Únete a WORKNOW y ofrece tus servicios.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Tus solicitudes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("El seguimiento de tus trabajos", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
                    Text(jobs.size.toString(), modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer, fontWeight = FontWeight.Bold)
                }
            }
            error?.let {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    shape = MaterialTheme.shapes.large) {
                    Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
            if (loadingJobs) {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (jobs.isEmpty() && error == null) {
                Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.extraLarge) {
                            Icon(Icons.Default.Assignment, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(17.dp).size(30.dp))
                        }
                        Text("Aún no tienes solicitudes", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Cuando publiques tu primer trabajo, aparecerá aquí.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            } else {
                jobs.forEach { job ->
                    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text(job.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(job.description, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(job.city, style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.weight(1f))
                                Text("S/ ${job.offeredPrice}", fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary)
                            }
                            AssistChip(onClick = {}, label = { Text(job.status.replace('_', ' ').uppercase()) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JobCreatedScreen(onDone: () -> Unit) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraLarge) {
                Icon(
                    imageVector = Icons.Default.HomeRepairService,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(24.dp).size(48.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            Text("¡Solicitud publicada!", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onBackground)
            Text(
                "Tu solicitud se guardó correctamente. Los profesionales elegibles podrán verla según las reglas de WORKNOW.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("VOLVER AL INICIO")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateJobScreen(
    auth: SupabaseAuth,
    onBack: () -> Unit,
    onCreated: () -> Unit
) {
    var categories by remember { mutableStateOf<List<com.worknow.peru.auth.WorkCategory>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf<com.worknow.peru.auth.WorkCategory?>(null) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("cash") }
    var loadingCategories by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            categories = auth.activeCategories()
            selectedCategory = categories.firstOrNull()
            if (categories.isEmpty()) error = "No hay categorías disponibles en este momento."
        } catch (e: Exception) {
            error = e.message ?: "No se pudieron cargar las categorías."
        } finally {
            loadingCategories = false
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text("Crear solicitud", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = { TextButton(onClick = onBack, enabled = !submitting) { Text("← Volver") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Cuéntanos qué necesitas", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text("Completa los detalles para que los profesionales puedan enviarte propuestas.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Surface(color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Tu dirección exacta se guarda de forma privada y solo se comparte según las reglas del servicio.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

            ExposedDropdownMenuBox(
                expanded = categoryMenuExpanded,
                onExpandedChange = { if (!loadingCategories && !submitting) categoryMenuExpanded = !categoryMenuExpanded }
            ) {
                OutlinedTextField(
                    value = selectedCategory?.nameEs.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Categoría") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                    enabled = !loadingCategories && categories.isNotEmpty() && !submitting,
                    shape = MaterialTheme.shapes.large
                )
                ExposedDropdownMenu(
                    expanded = categoryMenuExpanded,
                    onDismissRequest = { categoryMenuExpanded = false }
                ) {
                    categories.forEach { category ->
                        DropdownMenuItem(
                            text = { Text(category.nameEs) },
                            onClick = { selectedCategory = category; categoryMenuExpanded = false }
                        )
                    }
                }
            }
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Título (4–120 caracteres)") }, singleLine = true, enabled = !submitting)
            OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Descripción (mínimo 10 caracteres)") }, minLines = 3, enabled = !submitting)
            OutlinedTextField(city, { city = it }, Modifier.fillMaxWidth(), label = { Text("Ciudad") }, singleLine = true, enabled = !submitting)
            OutlinedTextField(district, { district = it }, Modifier.fillMaxWidth(), label = { Text("Distrito (opcional)") }, singleLine = true, enabled = !submitting)
            OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("Dirección exacta") }, singleLine = true, enabled = !submitting)
            OutlinedTextField(reference, { reference = it }, Modifier.fillMaxWidth(), label = { Text("Referencia (opcional)") }, singleLine = true, enabled = !submitting)
            OutlinedTextField(price, { value -> price = value.filter { it.isDigit() || it == '.' } }, Modifier.fillMaxWidth(), label = { Text("Tu oferta (S/ PEN)") }, singleLine = true, enabled = !submitting)
            Text("Forma de pago", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = paymentMethod == "cash", onClick = { paymentMethod = "cash" }, enabled = !submitting)
                Text("Efectivo")
                Spacer(Modifier.width(20.dp))
                RadioButton(selected = paymentMethod == "digital", onClick = { paymentMethod = "digital" }, enabled = !submitting)
                Text("Digital")
            }
            if (paymentMethod == "digital") {
                Text("El método digital quedará registrado, pero los pagos en línea aún no están habilitados.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            }
            Button(
                onClick = {
                    val amount = price.toDoubleOrNull()
                    if (selectedCategory == null) error = "Selecciona una categoría."
                    else if (title.trim().length !in 4..120) error = "El título debe tener entre 4 y 120 caracteres."
                    else if (description.trim().length !in 10..5000) error = "La descripción debe tener entre 10 y 5000 caracteres."
                    else if (city.trim().length !in 2..100) error = "Ingresa una ciudad válida."
                    else if (address.trim().length !in 4..300) error = "Ingresa una dirección válida."
                    else if (amount == null || amount <= 0.0 || amount > 100000.0) error = "Ingresa una oferta válida en soles."
                    else {
                        error = null
                        submitting = true
                        scope.launch {
                            try {
                                auth.createJob(
                                    categoryId = selectedCategory!!.id,
                                    title = title,
                                    description = description,
                                    offeredPrice = amount,
                                    paymentMethod = paymentMethod,
                                    city = city,
                                    district = district,
                                    addressLine = address,
                                    referenceNote = reference
                                )
                                onCreated()
                            } catch (e: Exception) {
                                error = e.message ?: "No se pudo publicar la solicitud."
                            } finally {
                                submitting = false
                            }
                        }
                    }
                },
                enabled = !submitting && !loadingCategories && categories.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                if (submitting) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else Text("PUBLICAR SOLICITUD")
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderApplicationScreen(auth: SupabaseAuth, onBack: () -> Unit) {
    var categories by remember { mutableStateOf<List<com.worknow.peru.auth.WorkCategory>>(emptyList()) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var headline by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var existingStatus by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var loading by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            categories = auth.activeCategories()
            existingStatus = auth.providerApplicationStatus()
        } catch (e: Exception) {
            error = e.message ?: "No se pudo cargar el formulario."
        } finally { loading = false }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = {
        TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            title = { Text("Registro profesional", fontWeight = FontWeight.ExtraBold) },
            navigationIcon = { TextButton(onClick = onBack, enabled = !submitting) { Text("← Volver") } })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.extraLarge) {
                Icon(Icons.Default.Work, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(18.dp).size(34.dp))
            }
            Text("Trabaja con WORKNOW", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
            Text("Completa tu perfil. El equipo revisará la solicitud y asignará el rol profesional desde el servidor.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (existingStatus != null) {
                Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tu solicitud ya existe", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Estado: ${existingStatus!!.first.replace('_', ' ').uppercase()}",
                            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        existingStatus!!.second?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Text("No necesitas enviar otra solicitud. Puedes volver a consultar más adelante.")
                    }
                }
            } else {
                OutlinedTextField(headline, { headline = it }, Modifier.fillMaxWidth(),
                    label = { Text("Especialidad / título profesional") }, singleLine = true, enabled = !submitting)
                OutlinedTextField(bio, { bio = it }, Modifier.fillMaxWidth(),
                    label = { Text("Describe tus servicios y experiencia") }, minLines = 4, enabled = !submitting)
                OutlinedTextField(experience, { experience = it }, Modifier.fillMaxWidth(),
                    label = { Text("Años de experiencia y referencias (opcional)") }, minLines = 2, enabled = !submitting)
                Text("Categorías de servicio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                categories.forEach { category ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = selectedIds.contains(category.id), onCheckedChange = { checked ->
                            selectedIds = if (checked) selectedIds + category.id else selectedIds - category.id
                        }, enabled = !submitting)
                        Text(category.nameEs)
                    }
                }
                Text("La aprobación y los permisos de proveedor no se pueden activar desde el teléfono. Solo un administrador puede verificarlos.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(onClick = {
                    submitting = true
                    error = null
                    scope.launch {
                        try {
                            auth.submitProviderApplication(headline, bio, experience, selectedIds.toList())
                            submitted = true
                            existingStatus = "submitted" to null
                        } catch (e: Exception) {
                            error = e.message ?: "No se pudo enviar la solicitud."
                        } finally { submitting = false }
                    }
                }, enabled = !submitting && !loading && categories.isNotEmpty() &&
                    headline.trim().length in 4..100 && bio.trim().length >= 20 && selectedIds.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    if (submitting) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    else Text("ENVIAR PARA REVISIÓN")
                }
            }
            if (submitted) Text("¡Solicitud enviada! Recibirás el acceso profesional después de la aprobación administrativa.",
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorknowTopBar() { }
