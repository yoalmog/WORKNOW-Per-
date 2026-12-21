package com.worknow.peru

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTheme
import com.worknow.peru.i18n.WorknowI18n
import com.worknow.peru.i18n.WorknowLanguage
import com.worknow.peru.ui.home.HomeScreen
import com.worknow.peru.ui.settings.SettingsScreen
import com.worknow.peru.ui.category.CategoryScreen
import com.worknow.peru.ui.jobs.MyJobsScreen
import com.worknow.peru.ui.profile.ProviderProfileScreen
import com.worknow.peru.ui.profile.ReviewServiceScreen
import com.worknow.peru.ui.profile.ProviderServiceAreaScreen
import com.worknow.peru.ui.notifications.NotificationsScreen
import com.worknow.peru.ui.chat.ChatScreen
import com.worknow.peru.ui.admin.AdminScreen
import com.worknow.peru.ui.payments.PaymentHistoryScreen
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private var darkThemeEnabled by mutableStateOf(false)
    var oauthCallbackUri by mutableStateOf<Uri?>(null)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        oauthCallbackUri = intent?.data
        val preferences = getSharedPreferences("worknow_preferences", MODE_PRIVATE)
        darkThemeEnabled = preferences.getBoolean("dark_theme", false)
        WorknowI18n.language.value = WorknowLanguage.fromCode(preferences.getString("app_language", "es"))
        setContent {
            val direction = if (WorknowI18n.language.value == WorknowLanguage.HEBREW) LayoutDirection.Rtl else LayoutDirection.Ltr
            WorknowTheme(darkTheme = darkThemeEnabled) {
                CompositionLocalProvider(LocalLayoutDirection provides direction) {
                    WorknowApp(
                        isDarkTheme = darkThemeEnabled,
                        onThemeChange = { enabled ->
                            darkThemeEnabled = enabled
                            preferences.edit().putBoolean("dark_theme", enabled).apply()
                        }
                    )
                }
            }
        }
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
    const val Splash = "splash"
    const val Welcome = "welcome"
    const val SignIn = "sign-in"
    const val Home = "home"
    const val CreateJob = "create-job"
    const val JobCreated = "job-created"
    const val ProviderApplication = "provider-application"
    const val ProviderSearch = "provider-search"
    const val Settings = "settings"
    const val Categories = "categories"
    const val MyJobs = "my-jobs"
    const val ProviderProfile = "provider-profile"
    const val ReviewService = "review-service"
    const val ProviderServiceArea = "provider-service-area"
    const val Notifications = "notifications"
    const val Chat = "chat"
    const val Admin = "admin"
    const val Payments = "payments"
}

@Composable
private fun WorknowApp(isDarkTheme: Boolean, onThemeChange: (Boolean) -> Unit) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val auth = remember(context) { SupabaseAuth(context.applicationContext) }
    val appScope = rememberCoroutineScope()
    val activity = context as? MainActivity
    var oauthError by remember { mutableStateOf<String?>(null) }
    var selectedProvider by remember { mutableStateOf<SupabaseAuth.ProviderResult?>(null) }
    var selectedCategoryQuery by remember { mutableStateOf("") }

    LaunchedEffect(activity?.oauthCallbackUri) {
        val callback = activity?.oauthCallbackUri ?: return@LaunchedEffect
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
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            oauthError = e.message ?: "No se pudo iniciar sesión con Google."
            nav.navigate(Routes.SignIn) { launchSingleTop = true }
        } finally {
            // Do not change the LaunchedEffect key before the PKCE exchange finishes.
            activity?.consumeOAuthCallback()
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
    NavHost(navController = nav, startDestination = Routes.Splash) {
        composable(Routes.Splash) {
            SplashScreen(onFinished = {
                if (nav.currentDestination?.route == Routes.Splash) {
                    nav.navigate(Routes.Welcome) { popUpTo(Routes.Splash) { inclusive = true } }
                }
            })
        }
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
                onSignOut = { nav.navigate(Routes.Welcome) { popUpTo(Routes.Home) { inclusive = true } } },
                onSettings = { nav.navigate(Routes.Settings) },
                onCategories = { nav.navigate(Routes.Categories) },
                onMyJobs = { nav.navigate(Routes.MyJobs) },
                onNotifications = { nav.navigate(Routes.Notifications) },
                onMessages = { nav.navigate(Routes.Chat) },
                onProviderClick = { provider -> selectedProvider = provider; nav.navigate(Routes.ProviderProfile) }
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
        composable(Routes.ProviderSearch) { ProviderSearchScreen(auth = auth, onBack = { nav.popBackStack() }, onProviderClick = { provider -> selectedProvider = provider; nav.navigate(Routes.ProviderProfile) }, initialQuery = selectedCategoryQuery) }
        composable(Routes.ProviderProfile) {
            selectedProvider?.let { provider ->
                ProviderProfileScreen(
                    provider = provider, auth = auth,
                    onBack = { nav.popBackStack() },
                    onReviewClick = { nav.navigate(Routes.ReviewService) }
                )
            }
        }
        composable(Routes.ReviewService) {
            selectedProvider?.let { provider ->
                ReviewServiceScreen(provider = provider, auth = auth, onBack = { nav.popBackStack() })
            }
        }
        composable(Routes.ProviderServiceArea) { ProviderServiceAreaScreen(auth = auth, onBack = { nav.popBackStack() }) }
        composable(Routes.Settings) {
            var showAdmin by remember { mutableStateOf(false) }
            LaunchedEffect(auth) { showAdmin = auth.isCurrentUserAdmin() }
            SettingsScreen(
                isDarkTheme = isDarkTheme,
                onThemeChange = onThemeChange,
                onBack = { nav.popBackStack() },
                onNotifications = { nav.navigate(Routes.Notifications) },
                onProfile = { nav.navigate(Routes.ProviderApplication) },
                onServiceArea = { nav.navigate(Routes.ProviderServiceArea) },
                onPayments = { nav.navigate(Routes.Payments) },
                onAdmin = { nav.navigate(Routes.Admin) },
                showAdmin = showAdmin,
                onSignOut = {
                    appScope.launch {
                        try {
                            auth.signOut()
                            nav.navigate(Routes.Welcome) {
                                popUpTo(Routes.Home) { inclusive = true }
                                launchSingleTop = true
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("WORKNOW", "Sign out failed from Settings.", e)
                        }
                    }
                }
            )
        }
        composable(Routes.Categories) { CategoryScreen(auth = auth, onBack = { nav.popBackStack() }, onSelect = { category -> selectedCategoryQuery = category; nav.navigate(Routes.ProviderSearch) }) }
        composable(Routes.MyJobs) { MyJobsScreen(auth = auth, onBack = { nav.popBackStack() }) }
        composable(Routes.Payments) { PaymentHistoryScreen(auth = auth, onBack = { nav.popBackStack() }) }
        composable(Routes.Notifications) { NotificationsScreen(onBack = { nav.popBackStack() }, onViewJobs = { nav.navigate(Routes.MyJobs) }) }
        composable(Routes.Chat) { ChatScreen(auth = auth, onBack = { nav.popBackStack() }) }
        composable(Routes.Admin) { AdminScreen(auth = auth, onBack = { nav.popBackStack() }) }
        composable(Routes.JobCreated) {
            JobCreatedScreen(onDone = {
                nav.navigate(Routes.Home) { popUpTo(Routes.JobCreated) { inclusive = true } }
            })
        }
    }
}


@Composable
private fun SplashScreen(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(950)
        onFinished()
    }
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = MaterialTheme.shapes.extraLarge
            ) {
                Icon(
                    Icons.Default.HomeRepairService,
                    contentDescription = "WORKNOW Perú",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(22.dp).size(54.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("WORK", fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text("NOW", fontSize = 30.sp, fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp, color = MaterialTheme.colorScheme.primary)
            }
            Text("PERÚ  ·  CONECTA  ·  ENCUENTRA  ·  TRABAJA",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = .8.sp)
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 2.dp
            )
        }
    }
}

@Composable
private fun WelcomeScreen(onCustomer: () -> Unit, onProvider: () -> Unit) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primary) {
                    Icon(Icons.Default.HomeRepairService, null, tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(12.dp).size(26.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("WORKNOW", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp)
                    Text("PERÚ  /  SERVICIOS DE CONFIANZA", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = .8.sp)
                }
                Spacer(Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.tertiary.copy(alpha = .18f), shape = MaterialTheme.shapes.large) {
                    Text("PERÚ", Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall)
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = Color(0xFF073F49)
            ) {
                Column(Modifier.padding(25.dp), verticalArrangement = Arrangement.spacedBy(17.dp)) {
                    Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = .22f), shape = MaterialTheme.shapes.large) {
                        Text("SERVICIOS LOCALES. CONFIANZA REAL.",
                            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold, letterSpacing = .7.sp)
                    }
                    Text("Tu próximo\ntrabajo empieza aquí.",
                        style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black,
                        color = Color.White, lineHeight = 43.sp)
                    AsyncImage(
                        model = "https://images.unsplash.com/photo-1526392060635-9d6019884377?w=1200&h=560&fit=crop",
                        contentDescription = "Paisaje de Machu Picchu, Perú",
                        modifier = Modifier.fillMaxWidth().height(158.dp),
                        contentScale = ContentScale.Crop
                    )
                    Text("Conecta con profesionales de tu ciudad y resuelve lo que necesitas, sin complicaciones.",
                        style = MaterialTheme.typography.bodyLarge, color = Color(0xFFD4E1E5))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                        Text("Cusco y todo el Perú", color = Color.White, style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Text("Una mejor forma de encontrar ayuda", style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NativeFeature(Icons.Default.Build, "Expertos cerca de ti", "Encuentra especialistas para cada necesidad.")
                NativeFeature(Icons.Default.LocationOn, "Todo claro desde el inicio", "Describe tu trabajo y define tu presupuesto.")
                NativeFeature(Icons.Default.Person, "Tú tienes el control", "Compara perfiles y elige con confianza.")
            }
            Button(onClick = onCustomer, modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = MaterialTheme.shapes.large) {
                Text("BUSCAR UN PROFESIONAL", fontWeight = FontWeight.ExtraBold, letterSpacing = .4.sp)
                Spacer(Modifier.width(10.dp)); Icon(Icons.Default.ArrowForward, null)
            }
            OutlinedButton(onClick = onProvider, modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.large) {
                Icon(Icons.Default.Work, null); Spacer(Modifier.width(9.dp))
                Text("OFRECER MIS SERVICIOS", fontWeight = FontWeight.Bold)
            }
            Text("WORKNOW PERÚ  ·  EXPERIENCIA NATIVA ANDROID", Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun NativeFeature(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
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
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            TextButton(onClick = onBack, enabled = !busy) { Text("← Volver") }
            Surface(color = Color(0xFF073F49), shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Default.HomeRepairService, null, tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(10.dp).size(25.dp))
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("WORK", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                                Text("NOW", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black, fontSize = 20.sp)
                            }
                            Text("PERÚ · CONECTA · ENCUENTRA · TRABAJA", color = Color(0xFFD4E1E5),
                                style = MaterialTheme.typography.labelSmall, letterSpacing = .4.sp)
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(if (isSignUp) "Crea tu cuenta" else "Bienvenido",
                        style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Black,
                        color = Color.White)
                    Text(if (isSignUp) "Únete a WORKNOW Perú y empieza a conectar." else "Inicia sesión para continuar.",
                        style = MaterialTheme.typography.bodyLarge, color = Color(0xFFD4E1E5))
                }
            }
            Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest, shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Text(if (isSignUp) "Crear cuenta" else "Iniciar sesión",
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    OutlinedButton(onClick = { error = null; message = null; onGoogleSignIn() },
                        enabled = !busy, modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = RoundedCornerShape(18.dp)) {
                        Text("G", fontWeight = FontWeight.Black, fontSize = 20.sp)
                        Spacer(Modifier.width(10.dp))
                        Text("CONTINUAR CON GOOGLE", fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                        Text("  o con correo  ", color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall)
                        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (isSignUp) OutlinedTextField(value = fullName, onValueChange = { fullName = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Nombre completo") },
                        singleLine = true, enabled = !busy, shape = MaterialTheme.shapes.large)
                    OutlinedTextField(value = email, onValueChange = { email = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Correo electrónico") },
                        singleLine = true, enabled = !busy, shape = MaterialTheme.shapes.large)
                    OutlinedTextField(value = password, onValueChange = { password = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Contraseña (mínimo 8 caracteres)") },
                        singleLine = true, enabled = !busy, visualTransformation = PasswordVisualTransformation(),
                        shape = MaterialTheme.shapes.large)
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
                    oauthError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    Button(onClick = {
                        error = null; message = null; busy = true
                        scope.launch {
                            try {
                                if (isSignUp) {
                                    val result = auth.signUp(email, password, fullName)
                                    if (result.session != null) onAuthenticated()
                                    else { message = "Cuenta creada. Revisa tu correo para confirmar y luego inicia sesión."; isSignUp = false }
                                } else { auth.signIn(email, password); onAuthenticated() }
                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                // Navigation disposes this screen after successful authentication.
                                // Never render coroutine cancellation as a sign-in failure.
                                throw cancelled
                            } catch (e: Exception) {
                                error = e.message ?: "No se pudo completar la autenticación."
                            } finally {
                                if (kotlinx.coroutines.currentCoroutineContext().isActive) busy = false
                            }
                        }
                    }, enabled = !busy && email.isNotBlank() && password.length >= 8 &&
                        (!isSignUp || fullName.trim().length >= 2),
                        modifier = Modifier.fillMaxWidth().height(54.dp), shape = MaterialTheme.shapes.large) {
                        if (busy) CircularProgressIndicator(Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        else Text(if (isSignUp) "CREAR CUENTA" else "INICIAR SESIÓN", fontWeight = FontWeight.ExtraBold)
                    }

                    TextButton(onClick = { isSignUp = !isSignUp; error = null; message = null },
                        enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text(if (isSignUp) "¿Ya tienes cuenta? Inicia sesión" else "¿Nuevo en WORKNOW? Crear cuenta")
                    }
                }
            }
            Text("Tu cuenta se autentica de forma segura. Los permisos profesionales se asignan únicamente desde el servidor.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(auth: SupabaseAuth, onCreateJob: () -> Unit, onProviderApply: () -> Unit, onExplore: () -> Unit, onSignOut: () -> Unit, onSettings: () -> Unit, onCategories: () -> Unit, onMyJobs: () -> Unit, onNotifications: () -> Unit, onMessages: () -> Unit, onProviderClick: (SupabaseAuth.ProviderResult) -> Unit) {
    val scope = rememberCoroutineScope()
    var signingOut by remember { mutableStateOf(false) }
    var loadingJobs by remember { mutableStateOf(true) }
    var jobs by remember { mutableStateOf<List<com.worknow.peru.auth.NativeJob>>(emptyList()) }
    var featuredProviders by remember { mutableStateOf<List<SupabaseAuth.ProviderResult>>(emptyList()) }
    var loadingProviders by remember { mutableStateOf(true) }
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
    LaunchedEffect(Unit) {
        refreshJobs()
        scope.launch {
            try { featuredProviders = auth.featuredProviders() }
            catch (e: Exception) { android.util.Log.w("WORKNOW", "Featured professionals are unavailable.", e) }
            finally { loadingProviders = false }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = true,
                    onClick = { refreshJobs() },
                    icon = { Icon(Icons.Default.HomeRepairService, contentDescription = null) },
                    label = { Text("Inicio") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onExplore,
                    icon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Buscar") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onCreateJob,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    label = { Text("Publicar") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onCategories,
                    icon = { Icon(Icons.Default.Category, contentDescription = null) },
                    label = { Text("Categorías") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onProviderApply,
                    icon = { Icon(Icons.Default.Person, contentDescription = null) },
                    label = { Text("Perfil") }
                )
                NavigationBarItem(
                    selected = false,
                    onClick = onMessages,
                    icon = { Icon(Icons.Default.Chat, contentDescription = null) },
                    label = { Text("Chat") }
                )
            }
        },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text("WORKNOW", fontWeight = FontWeight.Black, letterSpacing = 1.4.sp,
                            color = MaterialTheme.colorScheme.primary)
                        Text("TU ESPACIO DE SERVICIOS", style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = .7.sp)
                    }
                },
                actions = {
                    IconButton(onClick = onNotifications) { Icon(Icons.Default.Notifications, contentDescription = "Notificaciones") }
                    IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "Configuración") }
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(19.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("Cusco, Perú", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text("Encuentra servicios cerca de ti", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "Configuración", tint = MaterialTheme.colorScheme.onSurface)
                }
            }
            Surface(color = Color(0xFF073F49), shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("WORKNOW  ·  PERÚ", color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                            Text("Encuentra el\nprofesional ideal", style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Black, color = Color.White, lineHeight = 32.sp)
                            Text("O publica tu trabajo y recibe propuestas.",
                                style = MaterialTheme.typography.bodySmall, color = Color(0xFFD4E1E5))
                        }
                        AsyncImage(
                            model = "https://images.unsplash.com/photo-1504307651254-35680f356dfd?w=480&h=640&fit=crop",
                            contentDescription = "Profesional de construcción trabajando",
                            modifier = Modifier.width(112.dp).height(148.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Surface(
                        onClick = onExplore,
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Buscar profesionales...", modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium)
                            Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                ElevatedCard(onClick = onCreateJob, modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 15.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
                            Icon(Icons.Default.Assignment, null, tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp).size(22.dp))
                        }
                        Text("Publicar\ntrabajo", style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold, lineHeight = 17.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
                ElevatedCard(onClick = onExplore, modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 15.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
                            Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp).size(22.dp))
                        }
                        Text("Buscar\nprofesionales", style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold, lineHeight = 17.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
                ElevatedCard(onClick = onMyJobs, modifier = Modifier.weight(1f),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(vertical = 15.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.medium) {
                            Icon(Icons.Default.Work, null, tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(10.dp).size(22.dp))
                        }
                        Text("Mis\ntrabajos", style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold, lineHeight = 17.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Profesionales destacados", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onExplore) { Text("VER TODOS") }
                }
                if (loadingProviders) {
                    Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else if (featuredProviders.isEmpty()) {
                    Text("Todavía no hay profesionales verificados disponibles. Vuelve a consultar pronto.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                } else {
                    featuredProviders.forEach { provider ->
                        ElevatedCard(onClick = { onProviderClick(provider) }, modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(68.dp)) {
                                    if (provider.avatarUrl != null) AsyncImage(model = provider.avatarUrl,
                                        contentDescription = "Foto de ${provider.displayName}", modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop)
                                    else Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(18.dp))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(provider.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    Text(provider.headline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("★ ${provider.rating}  ·  ${provider.reviewCount} reseñas",
                                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary,
                                        fontWeight = FontWeight.Bold)
                                    Text("${provider.completedJobs} trabajos completados · Verificado",
                                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Profesionales cerca de ti", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onExplore) { Text("VER MÁS") }
                }
                Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()) {
                    NativeProviderMap(Modifier.fillMaxWidth().height(190.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Tus solicitudes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("El seguimiento de tus trabajos", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
                    Text(jobs.size.toString(), modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.ExtraBold)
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
                    Column(Modifier.fillMaxWidth().padding(25.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.large) {
                            Icon(Icons.Default.Assignment, null, tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(16.dp).size(29.dp))
                        }
                        Text("Aún no tienes solicitudes", fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleMedium)
                        Text("Publica tu primer trabajo y podrás seguir aquí cada avance.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        TextButton(onClick = onCreateJob) { Text("CREAR MI PRIMER TRABAJO") }
                    }
                }
            } else {
                jobs.forEach { job ->
                    ElevatedCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Text(job.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                            Text(job.description, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, null, tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PremiumScreenHero(eyebrow: String, title: String, subtitle: String) {
    Surface(
        color = Color(0xFF073F49),
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = .18f), shape = MaterialTheme.shapes.large) {
                Text(eyebrow, Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = .8.sp)
            }
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black,
                color = Color.White, lineHeight = 35.sp)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD4E1E5))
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
                Icon(Icons.Default.HomeRepairService, contentDescription = null, tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(26.dp).size(54.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text("¡Todo listo!", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)
            Text("Tu solicitud\nfue publicada.", style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onBackground,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Text("Guardamos los detalles correctamente. Los profesionales elegibles podrán verla según las reglas de WORKNOW.",
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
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
    val paymentMethod = "cash"
    var loadingCategories by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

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
                title = { Text("Publicar trabajo", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = { TextButton(onClick = onBack, enabled = !submitting) { Text("← Volver") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = scheme.primary
            ) {
                Column(
                    Modifier.fillMaxWidth().background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(scheme.primary, scheme.primary.copy(alpha = .88f))
                        )
                    ).padding(horizontal = 22.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Surface(color = scheme.onPrimary.copy(alpha = .14f), shape = RoundedCornerShape(30.dp)) {
                        Text("WORKNOW  /  NUEVO TRABAJO", Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            color = scheme.onPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                    Text("Publica tu trabajo", style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Black, color = scheme.onPrimary)
                    Text("Cuéntanos qué necesitas y conecta con profesionales verificados cerca de ti.",
                        style = MaterialTheme.typography.bodyMedium, color = scheme.onPrimary.copy(alpha = .86f))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(3) { index ->
                            Surface(Modifier.weight(1f).height(4.dp), color = if(index==0) scheme.onPrimary else scheme.onPrimary.copy(alpha=.28f), shape=RoundedCornerShape(10.dp)) {}
                        }
                    }
                    Text("PASO 1 DE 3 · DETALLES DEL SERVICIO", style = MaterialTheme.typography.labelSmall,
                        color = scheme.onPrimary.copy(alpha = .78f), fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                    Icon(Icons.Default.Assignment, null, tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(10.dp).size(21.dp))
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Describe el trabajo", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Text("INFORMACIÓN DEL PROYECTO", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = .5.sp)
                }
            }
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
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Título del trabajo") }, placeholder = { Text("Ej. Reparación de instalación eléctrica") }, singleLine = true, enabled = !submitting, shape = RoundedCornerShape(14.dp))
            OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Describe lo que necesitas") }, placeholder = { Text("Agrega detalles, medidas y materiales...") }, minLines = 4, enabled = !submitting, shape = RoundedCornerShape(14.dp))
            OutlinedTextField(city, { city = it }, Modifier.fillMaxWidth(), label = { Text("Ciudad") }, singleLine = true, enabled = !submitting)
            OutlinedTextField(district, { district = it }, Modifier.fillMaxWidth(), label = { Text("Distrito (opcional)") }, singleLine = true, enabled = !submitting)
            OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("Dirección exacta") }, singleLine = true, enabled = !submitting)
            OutlinedTextField(reference, { reference = it }, Modifier.fillMaxWidth(), label = { Text("Referencia (opcional)") }, singleLine = true, enabled = !submitting)
            OutlinedTextField(price, { value -> price = value.filter { it.isDigit() || it == '.' } }, Modifier.fillMaxWidth(), label = { Text("Presupuesto estimado (S/ PEN)") }, placeholder = { Text("0.00") }, singleLine = true, enabled = !submitting, shape = RoundedCornerShape(14.dp))
            Text("Forma de pago", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RadioButton(selected = true, onClick = null, enabled = false)
                    Column {
                        Text("Efectivo", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Por ahora, todos los trabajos se pagan en efectivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
            }
            if (price.isNotBlank()) {
                val previewAmount = price.toDoubleOrNull()
                if (previewAmount != null && previewAmount > 0) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Tu presupuesto", style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Oferta estimada", style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold)
                            }
                            Text("S/ %.2f".format(previewAmount), style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                        }
                    }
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
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                if (submitting) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                else Text("PUBLICAR TRABAJO")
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
    var providerProfile by remember { mutableStateOf<com.worknow.peru.auth.SupabaseAuth.EditableProviderProfile?>(null) }
    var loading by remember { mutableStateOf(true) }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var submitted by remember { mutableStateOf(false) }
    var portfolio by remember { mutableStateOf<List<SupabaseAuth.PortfolioItem>>(emptyList()) }
    var portfolioDialog by remember { mutableStateOf(false) }
    var portfolioEditingId by remember { mutableStateOf<String?>(null) }
    var portfolioTitle by remember { mutableStateOf("") }
    var portfolioDescription by remember { mutableStateOf("") }
    var portfolioImageUrl by remember { mutableStateOf("") }
    var portfolioBusy by remember { mutableStateOf(false) }
    var portfolioError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            categories = auth.activeCategories()
            existingStatus = auth.providerApplicationStatus()
            providerProfile = auth.myProviderProfile()
            providerProfile?.let { profile ->
                headline = profile.headline
                bio = profile.bio
                experience = profile.experienceYears.toString()
                selectedIds = profile.categoryIds
                portfolio = auth.myPortfolio()
            }
        } catch (e: Exception) {
            error = e.message ?: "No se pudo cargar el formulario."
        } finally { loading = false }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background, topBar = {
        TopAppBar(colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            title = { Text(if (providerProfile != null) "Editar perfil profesional" else "Registro profesional", fontWeight = FontWeight.ExtraBold) },
            navigationIcon = { TextButton(onClick = onBack, enabled = !submitting) { Text("← Volver") } })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            PremiumScreenHero(
                eyebrow = if (providerProfile != null) "TU PERFIL PROFESIONAL" else "ÚNETE A LA RED",
                title = if (providerProfile != null) "Tu experiencia,\ntu mejor carta." else "Haz crecer tu\ntrabajo con nosotros.",
                subtitle = if (providerProfile != null) "Actualiza tu presentación y muestra tus mejores proyectos a nuevos clientes."
                    else "Presenta tu experiencia y conecta con clientes que necesitan tus servicios."
            )
            Text("Tu perfil profesional", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(
                if (providerProfile != null) "Mantén actualizados tus servicios y proyectos para que los clientes conozcan tu trabajo."
                else "El equipo revisará tu solicitud. La aprobación y los permisos se asignan desde el servidor.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (existingStatus != null && providerProfile == null) {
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
                            if (providerProfile != null) auth.updateMyProviderProfile(headline, bio, experience.toIntOrNull() ?: 0, selectedIds.toList()) else auth.submitProviderApplication(headline, bio, experience, selectedIds.toList())
                            submitted = true
                            if (providerProfile == null) existingStatus = "submitted" to null else providerProfile = auth.myProviderProfile()
                        } catch (e: Exception) {
                            error = e.message ?: "No se pudo enviar la solicitud."
                        } finally { submitting = false }
                    }
                }, enabled = !submitting && !loading && categories.isNotEmpty() &&
                    headline.trim().length in 4..100 && bio.trim().length >= 20 && selectedIds.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(54.dp)) {
                    if (submitting) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    else Text(if (providerProfile != null) "GUARDAR CAMBIOS" else "ENVIAR PARA REVISIÓN")
                }
            }
            if (providerProfile != null && !loading) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Mi portafolio", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                        Text("Muestra proyectos y trabajos realizados.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = {
                        portfolioEditingId = null
                        portfolioTitle = ""
                        portfolioDescription = ""
                        portfolioImageUrl = ""
                        portfolioError = null
                        portfolioDialog = true
                    }) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(5.dp)); Text("Añadir") }
                }
                if (portfolio.isEmpty()) {
                    Text("Todavía no has añadido trabajos a tu portafolio.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else portfolio.forEach { item ->
                    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!item.imageUrl.isNullOrBlank()) {
                                AsyncImage(model = item.imageUrl, contentDescription = item.title,
                                    modifier = Modifier.fillMaxWidth().height(170.dp),
                                    contentScale = ContentScale.Crop)
                            }
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (item.description.isNotBlank()) Text(item.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!item.imageUrl.isNullOrBlank()) Text(item.imageUrl, style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    portfolioEditingId = item.id
                                    portfolioTitle = item.title
                                    portfolioDescription = item.description
                                    portfolioImageUrl = item.imageUrl.orEmpty()
                                    portfolioError = null
                                    portfolioDialog = true
                                }) { Text("Editar") }
                                TextButton(enabled = !portfolioBusy, onClick = {
                                    portfolioBusy = true
                                    scope.launch {
                                        try { auth.deletePortfolioItem(item.id); portfolio = auth.myPortfolio() }
                                        catch (e: Exception) { portfolioError = e.message ?: "No se pudo eliminar el trabajo." }
                                        finally { portfolioBusy = false }
                                    }
                                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
                portfolioError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
            if (portfolioDialog) {
                AlertDialog(
                    onDismissRequest = { if (!portfolioBusy) portfolioDialog = false },
                    title = { Text(if (portfolioEditingId == null) "Añadir trabajo" else "Editar trabajo") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(portfolioTitle, { portfolioTitle = it }, label = { Text("Título del proyecto") }, singleLine = true)
                            OutlinedTextField(portfolioDescription, { portfolioDescription = it }, label = { Text("Descripción") }, minLines = 3)
                            OutlinedTextField(portfolioImageUrl, { portfolioImageUrl = it }, label = { Text("URL de imagen (HTTPS)") }, singleLine = true)
                            Text("Pega un enlace HTTPS público a la imagen del trabajo.", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            portfolioError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    },
                    confirmButton = {
                        TextButton(enabled = !portfolioBusy, onClick = {
                            portfolioBusy = true
                            scope.launch {
                                try {
                                    auth.savePortfolioItem(portfolioEditingId, portfolioTitle, portfolioDescription, portfolioImageUrl)
                                    portfolio = auth.myPortfolio()
                                    portfolioDialog = false
                                    portfolioError = null
                                } catch (e: Exception) { portfolioError = e.message ?: "No se pudo guardar el trabajo." }
                                finally { portfolioBusy = false }
                            }
                        }) { Text(if (portfolioBusy) "Guardando…" else "Guardar") }
                    },
                    dismissButton = { TextButton(enabled = !portfolioBusy, onClick = { portfolioDialog = false }) { Text("Cancelar") } }
                )
            }
            if (submitted) Text(if (providerProfile != null) "¡Perfil actualizado correctamente!" else "¡Solicitud enviada! Recibirás el acceso profesional después de la aprobación administrativa.",
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorknowTopBar() { }
