package com.worknow.peru

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.auth.WorkCategory
import com.worknow.peru.data.WorknowMarketplaceStore
import com.worknow.peru.i18n.WorknowI18n
import com.worknow.peru.i18n.WorknowLanguage
import com.worknow.peru.ui.admin.AdminScreen
import com.worknow.peru.ui.category.CategoryScreen
import com.worknow.peru.ui.chat.ChatScreen
import com.worknow.peru.ui.home.HomeScreen
import com.worknow.peru.ui.job.JobDetailScreen
import com.worknow.peru.ui.jobs.MyJobsScreen
import com.worknow.peru.ui.notifications.NotificationsScreen
import com.worknow.peru.ui.payments.PaymentHistoryScreen
import com.worknow.peru.ui.profile.ProviderProfileScreen
import com.worknow.peru.ui.profile.ProviderServiceAreaScreen
import com.worknow.peru.ui.profile.ReviewServiceScreen
import com.worknow.peru.ui.settings.SettingsScreen
import com.worknow.peru.ui.theme.WorknowTheme
import com.worknow.peru.ui.theme.WorknowTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var darkThemeEnabled by mutableStateOf(false)
    var oauthCallbackUri by mutableStateOf<Uri?>(null)
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WorknowMarketplaceStore.init(applicationContext)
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
    const val JobDetail = "job-detail/{jobId}"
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

    fun jobDetail(jobId: String): String = "job-detail/${Uri.encode(jobId)}"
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

    fun enterHome() {
        nav.navigate(Routes.Home) {
            popUpTo(Routes.Welcome) { inclusive = true }
            launchSingleTop = true
        }
    }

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
            enterHome()
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            oauthError = e.message ?: "No se pudo iniciar sesión con Google."
            nav.navigate(Routes.SignIn) { launchSingleTop = true }
        } finally {
            activity?.consumeOAuthCallback()
        }
    }

    LaunchedEffect(auth, nav) {
        val restored = try {
            auth.restoreSession()
        } catch (error: Exception) {
            android.util.Log.e("WORKNOW", "Could not restore the saved session; opening Welcome screen.", error)
            null
        }
        if (restored != null) {
            enterHome()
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
                onProvider = { nav.navigate(Routes.SignIn) },
                onContinueAsGuest = { enterHome() }
            )
        }
        composable(Routes.SignIn) {
            SignInScreen(
                auth = auth,
                onBack = { nav.popBackStack() },
                onAuthenticated = { enterHome() },
                onContinueAsGuest = { enterHome() },
                onGoogleSignIn = {
                    runCatching {
                        oauthError = null
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(auth.googleOAuthUrl())))
                    }.onFailure { err ->
                        oauthError = err.message ?: "Google OAuth no está disponible aquí. Continúa como invitado o inicia sesión con tu correo."
                    }
                },
                oauthError = oauthError
            )
        }
        composable(Routes.Home) {
            HomeScreen(
                auth = auth,
                onCreateJob = { nav.navigate(Routes.CreateJob) },
                onProviderApply = { nav.navigate(Routes.ProviderApplication) },
                onExplore = { nav.navigate(Routes.ProviderSearch) },
                onSignOut = {
                    nav.navigate(Routes.Welcome) {
                        popUpTo(Routes.Home) { inclusive = true }
                    }
                },
                onSettings = { nav.navigate(Routes.Settings) },
                onCategories = { nav.navigate(Routes.Categories) },
                onMyJobs = { nav.navigate(Routes.MyJobs) },
                onNotifications = { nav.navigate(Routes.Notifications) },
                onMessages = { nav.navigate(Routes.Chat) },
                onOpenJob = { jobId -> nav.navigate(Routes.jobDetail(jobId)) },
                onProviderClick = { provider ->
                    selectedProvider = provider
                    nav.navigate(Routes.ProviderProfile)
                }
            )
        }
        composable(Routes.CreateJob) {
            CreateJobScreen(
                auth = auth,
                onBack = { nav.popBackStack() },
                onCreated = { createdId ->
                    nav.navigate(Routes.jobDetail(createdId)) {
                        popUpTo(Routes.CreateJob) { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = Routes.JobDetail,
            arguments = listOf(navArgument("jobId") { type = NavType.StringType })
        ) { backStackEntry ->
            val jobId = Uri.decode(backStackEntry.arguments?.getString("jobId").orEmpty())
            JobDetailScreen(
                jobId = jobId,
                onBack = { nav.popBackStack() }
            )
        }
        composable(Routes.ProviderApplication) {
            ProviderApplicationScreen(auth = auth, onBack = { nav.popBackStack() })
        }
        composable(Routes.ProviderSearch) {
            ProviderSearchScreen(
                auth = auth,
                onBack = { nav.popBackStack() },
                onProviderClick = { provider ->
                    selectedProvider = provider
                    nav.navigate(Routes.ProviderProfile)
                },
                initialQuery = selectedCategoryQuery
            )
        }
        composable(Routes.ProviderProfile) {
            selectedProvider?.let { provider ->
                ProviderProfileScreen(
                    provider = provider,
                    auth = auth,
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
        composable(Routes.ProviderServiceArea) {
            ProviderServiceAreaScreen(auth = auth, onBack = { nav.popBackStack() })
        }
        composable(Routes.Settings) {
            var showAdmin by remember { mutableStateOf(false) }
            LaunchedEffect(auth) {
                showAdmin = runCatching { auth.isCurrentUserAdmin() }.getOrDefault(false)
            }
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
                        runCatching { auth.signOut() }
                        nav.navigate(Routes.Welcome) {
                            popUpTo(Routes.Home) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }
        composable(Routes.Categories) {
            CategoryScreen(
                auth = auth,
                onBack = { nav.popBackStack() },
                onSelect = { category ->
                    selectedCategoryQuery = category
                    nav.navigate(Routes.ProviderSearch)
                }
            )
        }
        composable(Routes.MyJobs) {
            MyJobsScreen(
                auth = auth,
                onBack = { nav.popBackStack() },
                onOpenJob = { jobId -> nav.navigate(Routes.jobDetail(jobId)) }
            )
        }
        composable(Routes.Payments) {
            PaymentHistoryScreen(auth = auth, onBack = { nav.popBackStack() })
        }
        composable(Routes.Notifications) {
            NotificationsScreen(
                onBack = { nav.popBackStack() },
                onViewJobs = { nav.navigate(Routes.MyJobs) },
                onOpenJob = { jobId -> nav.navigate(Routes.jobDetail(jobId)) }
            )
        }
        composable(Routes.Chat) {
            ChatScreen(auth = auth, onBack = { nav.popBackStack() })
        }
        composable(Routes.Admin) {
            AdminScreen(auth = auth, onBack = { nav.popBackStack() })
        }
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
        delay(800)
        onFinished()
    }
    Box(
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
                Text(
                    "NOW",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                "PERÚ  ·  CONECTA  ·  ENCUENTRA  ·  TRABAJA",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = .8.sp
            )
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
private fun WelcomeScreen(
    onCustomer: () -> Unit,
    onProvider: () -> Unit,
    onContinueAsGuest: () -> Unit
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primary) {
                    Icon(
                        Icons.Default.HomeRepairService,
                        null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(12.dp).size(26.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        "WORKNOW",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.5.sp
                    )
                    Text(
                        "PERÚ  /  SERVICIOS DE CONFIANZA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        letterSpacing = .8.sp
                    )
                }
                Spacer(Modifier.weight(1f))
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
                    Text(
                        "PERÚ",
                        Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = WorknowTokens.DeepEmber
            ) {
                Column(Modifier.padding(25.dp), verticalArrangement = Arrangement.spacedBy(17.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = .24f),
                        shape = MaterialTheme.shapes.large
                    ) {
                        Text(
                            "SERVICIOS LOCALES. CONFIANZA REAL.",
                            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            color = WorknowTokens.EmberMutedText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = .7.sp
                        )
                    }
                    Text(
                        "Tu próximo\ntrabajo empieza aquí.",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        lineHeight = 40.sp
                    )
                    AsyncImage(
                        model = "https://images.unsplash.com/photo-1526392060635-9d6019884377?w=1200&h=560&fit=crop",
                        contentDescription = "Paisaje de Machu Picchu, Perú",
                        modifier = Modifier.fillMaxWidth().height(158.dp),
                        contentScale = ContentScale.Crop
                    )
                    Text(
                        "Conecta con profesionales de Cusco y Lima, compara ofertas y sigue tu servicio en vivo.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = WorknowTokens.EmberMutedText
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.LocationOn, null, tint = WorknowTokens.DarkPrimary, modifier = Modifier.size(18.dp))
                        Text(
                            "Cusco, Lima y todo el Perú",
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Text("Una mejor forma de encontrar ayuda", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NativeFeature(Icons.Default.Build, "Paquetes y cotizaciones en soles", "Reserva en 1 toque o compara ofertas lado a lado.")
                NativeFeature(Icons.Default.LocationOn, "PIN de llegada y ruta en vivo", "Verifica al especialista y sigue el trayecto en mapa.")
                NativeFeature(Icons.Default.Person, "Firma digital y comprobante", "Aprueba extras en obra y descarga tu recibo.")
            }
            Button(
                onClick = onContinueAsGuest,
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Text("CONTINUAR COMO INVITADO", fontWeight = FontWeight.ExtraBold, letterSpacing = .4.sp)
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Default.ArrowForward, null)
            }
            OutlinedButton(
                onClick = onCustomer,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = MaterialTheme.shapes.large
            ) {
                Text("INICIAR SESIÓN / REGISTRARME", fontWeight = FontWeight.Bold)
            }
            TextButton(onClick = onProvider, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.Work, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Soy profesional · Acceder a mi cuenta", fontWeight = FontWeight.Bold)
            }
            Text(
                "WORKNOW PERÚ  ·  EXPERIENCIA NATIVA ANDROID",
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NativeFeature(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, description: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.large) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.padding(14.dp).size(22.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SignInScreen(
    auth: SupabaseAuth,
    onBack: () -> Unit,
    onAuthenticated: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onGoogleSignIn: () -> Unit,
    oauthError: String?
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            TextButton(onClick = onBack, enabled = !busy) { Text("← Volver") }
            Surface(
                color = WorknowTokens.DeepEmber,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(12.dp)) {
                            Icon(
                                Icons.Default.HomeRepairService,
                                null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(10.dp).size(25.dp)
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("WORK", color = Color.White, fontWeight = FontWeight.Black, fontSize = 20.sp)
                                Text("NOW", color = WorknowTokens.DarkPrimary, fontWeight = FontWeight.Black, fontSize = 20.sp)
                            }
                            Text(
                                "PERÚ · CONECTA · ENCUENTRA · TRABAJA",
                                color = WorknowTokens.EmberMutedText,
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = .4.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        if (isSignUp) "Crea tu cuenta" else "Bienvenido",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Black,
                        color = Color.White
                    )
                    Text(
                        if (isSignUp) "Únete a WORKNOW Perú y empieza a conectar." else "Inicia sesión o continúa como invitado.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = WorknowTokens.EmberMutedText
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    Text(
                        if (isSignUp) "Crear cuenta" else "Iniciar sesión",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    FilledTonalButton(
                        onClick = onContinueAsGuest,
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.Bolt, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("CONTINUAR COMO INVITADO", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { error = null; message = null; onGoogleSignIn() },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("G", fontWeight = FontWeight.Black, fontSize = 20.sp)
                        Spacer(Modifier.width(10.dp))
                        Text("CONTINUAR CON GOOGLE", fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                        Text("  o con correo  ", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    if (isSignUp) OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Nombre completo") },
                        singleLine = true,
                        enabled = !busy,
                        shape = MaterialTheme.shapes.large
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Correo electrónico") },
                        singleLine = true,
                        enabled = !busy,
                        shape = MaterialTheme.shapes.large
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Contraseña (mínimo 8 caracteres)") },
                        singleLine = true,
                        enabled = !busy,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = MaterialTheme.shapes.large
                    )
                    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall) }
                    oauthError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                    Button(
                        onClick = {
                            error = null; message = null; busy = true
                            scope.launch {
                                try {
                                    if (isSignUp) {
                                        val result = auth.signUp(email, password, fullName)
                                        if (result.session != null) onAuthenticated()
                                        else {
                                            message = "Cuenta creada. Revisa tu correo para confirmar y luego inicia sesión."
                                            isSignUp = false
                                        }
                                    } else {
                                        auth.signIn(email, password)
                                        onAuthenticated()
                                    }
                                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                    throw cancelled
                                } catch (e: Exception) {
                                    error = e.message ?: "No se pudo completar la autenticación."
                                } finally {
                                    if (kotlinx.coroutines.currentCoroutineContext().isActive) busy = false
                                }
                            }
                        },
                        enabled = !busy && email.isNotBlank() && password.length >= 8 && (!isSignUp || fullName.trim().length >= 2),
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        shape = MaterialTheme.shapes.large
                    ) {
                        if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        else Text(if (isSignUp) "CREAR CUENTA" else "INICIAR SESIÓN", fontWeight = FontWeight.ExtraBold)
                    }

                    TextButton(
                        onClick = { isSignUp = !isSignUp; error = null; message = null },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isSignUp) "¿Ya tienes cuenta? Inicia sesión" else "¿Nuevo en WORKNOW? Crear cuenta")
                    }
                }
            }
            Text(
                "Tu cuenta se autentica de forma segura. Los permisos profesionales se asignan únicamente desde el servidor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PremiumScreenHero(eyebrow: String, title: String, subtitle: String) {
    Surface(
        color = WorknowTokens.DeepEmber,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = .24f), shape = MaterialTheme.shapes.large) {
                Text(
                    eyebrow,
                    Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    color = WorknowTokens.EmberMutedText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = .8.sp
                )
            }
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = Color.White,
                lineHeight = 35.sp
            )
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = WorknowTokens.EmberMutedText)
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
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.extraLarge) {
                Icon(
                    Icons.Default.HomeRepairService,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(26.dp).size(54.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "¡Todo listo!",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp
            )
            Text(
                "Tu solicitud\nfue publicada.",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                "Guardamos los detalles correctamente. Ya puedes comparar cotizaciones y seguir tu trabajo.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(onClick = onDone, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("VOLVER AL INICIO")
            }
        }
    }
}

private val defaultLocalCategories = listOf(
    WorkCategory("cat-elec", "Electricidad", "Electrical", "חשמל", "⚡"),
    WorkCategory("cat-plom", "Plomería", "Plumbing", "אינסטלציה", "🚰"),
    WorkCategory("cat-carp", "Carpintería", "Carpentry", "נגרות", "🔨"),
    WorkCategory("cat-pint", "Pintura", "Painting", "צביעה", "🎨"),
    WorkCategory("cat-cons", "Construcción", "Construction", "בנייה", "🧱"),
    WorkCategory("cat-jard", "Jardinería", "Gardening", "גינון", "🌿"),
    WorkCategory("cat-rep", "Reparaciones", "Repairs", "תיקונים", "🛠️")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateJobScreen(
    auth: SupabaseAuth,
    onBack: () -> Unit,
    onCreated: (String) -> Unit
) {
    var categories by remember { mutableStateOf(defaultLocalCategories) }
    var selectedCategory by remember { mutableStateOf<WorkCategory?>(defaultLocalCategories.first()) }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var city by remember { mutableStateOf(WorknowMarketplaceStore.selectedCity) }
    var district by remember { mutableStateOf(if (WorknowMarketplaceStore.selectedCity.contains("Lima")) "Miraflores" else "Wanchaq") }
    var address by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("120") }
    var paymentMethod by remember { mutableStateOf("yape") }
    var submitting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        val fetched = runCatching { auth.activeCategories() }.getOrDefault(emptyList())
        if (fetched.isNotEmpty()) {
            categories = fetched
            selectedCategory = fetched.firstOrNull()
        }
    }

    Scaffold(
        containerColor = scheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = scheme.background),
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
                        Brush.linearGradient(listOf(scheme.primaryContainer, scheme.primary))
                    ).padding(horizontal = 22.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Surface(color = scheme.onPrimary.copy(alpha = .16f), shape = RoundedCornerShape(30.dp)) {
                        Text(
                            "WORKNOW  /  NUEVO TRABAJO",
                            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = scheme.onPrimary,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                    Text("Publica tu trabajo", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black, color = scheme.onPrimary)
                    Text(
                        "Recibe múltiples cotizaciones en soles y asigna al especialista ideal.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimary.copy(alpha = .9f)
                    )
                }
            }

            Surface(
                color = scheme.surface,
                shape = MaterialTheme.shapes.extraLarge,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExposedDropdownMenuBox(
                        expanded = categoryMenuExpanded,
                        onExpandedChange = { if (!submitting) categoryMenuExpanded = !categoryMenuExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedCategory?.nameEs.orEmpty(),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Categoría") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryMenuExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            enabled = !submitting,
                            shape = MaterialTheme.shapes.large
                        )
                        ExposedDropdownMenu(
                            expanded = categoryMenuExpanded,
                            onDismissRequest = { categoryMenuExpanded = false }
                        ) {
                            categories.forEach { category ->
                                DropdownMenuItem(
                                    text = { Text("${category.icon} ${category.nameEs}") },
                                    onClick = { selectedCategory = category; categoryMenuExpanded = false }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        title,
                        { title = it },
                        Modifier.fillMaxWidth(),
                        label = { Text("Título del trabajo") },
                        placeholder = { Text("Ej. Revisión de tablero eléctrico") },
                        singleLine = true,
                        enabled = !submitting,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        description,
                        { description = it },
                        Modifier.fillMaxWidth(),
                        label = { Text("Describe lo que necesitas") },
                        placeholder = { Text("Agrega detalles, medidas y materiales...") },
                        minLines = 3,
                        enabled = !submitting,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(city, { city = it }, Modifier.fillMaxWidth(), label = { Text("Ciudad") }, singleLine = true, enabled = !submitting)
                    OutlinedTextField(district, { district = it }, Modifier.fillMaxWidth(), label = { Text("Distrito") }, singleLine = true, enabled = !submitting)
                    OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("Dirección exacta") }, singleLine = true, enabled = !submitting)
                    OutlinedTextField(reference, { reference = it }, Modifier.fillMaxWidth(), label = { Text("Referencia (opcional)") }, singleLine = true, enabled = !submitting)
                    OutlinedTextField(
                        price,
                        { value -> price = value.filter { it.isDigit() || it == '.' } },
                        Modifier.fillMaxWidth(),
                        label = { Text("Presupuesto estimado (S/ PEN)") },
                        singleLine = true,
                        enabled = !submitting,
                        shape = RoundedCornerShape(14.dp)
                    )

                    Text("Forma de pago preferida", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("yape" to "Yape", "plin" to "Plin", "cash" to "Efectivo").forEach { (id, label) ->
                            FilterChip(
                                selected = paymentMethod == id,
                                onClick = { paymentMethod = id },
                                label = { Text(label, fontWeight = FontWeight.SemiBold) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    error?.let { Text(it, color = scheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            }

            Button(
                onClick = {
                    val amount = price.toDoubleOrNull()
                    if (selectedCategory == null) error = "Selecciona una categoría."
                    else if (title.trim().length !in 4..120) error = "El título debe tener entre 4 y 120 caracteres."
                    else if (description.trim().length !in 6..5000) error = "La descripción debe tener al menos 6 caracteres."
                    else if (city.trim().length !in 2..100) error = "Ingresa una ciudad válida."
                    else if (address.trim().length !in 4..300) error = "Ingresa una dirección válida."
                    else if (amount == null || amount <= 0.0 || amount > 100000.0) error = "Ingresa una oferta válida en soles."
                    else {
                        error = null
                        submitting = true
                        scope.launch {
                            val localJob = WorknowMarketplaceStore.createLocalJob(
                                title = title,
                                description = description,
                                category = selectedCategory!!.nameEs,
                                price = amount,
                                city = city,
                                district = district,
                                addressLine = address,
                                paymentMethod = paymentMethod
                            )
                            runCatching {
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
                            }
                            submitting = false
                            onCreated(localJob.id)
                        }
                    }
                },
                enabled = !submitting,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                if (submitting) CircularProgressIndicator(Modifier.size(20.dp), color = scheme.onPrimary, strokeWidth = 2.dp)
                else Text("PUBLICAR Y VER COTIZACIONES", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderApplicationScreen(auth: SupabaseAuth, onBack: () -> Unit) {
    var categories by remember { mutableStateOf(defaultLocalCategories) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }
    var headline by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var existingStatus by remember { mutableStateOf<Pair<String, String?>?>(null) }
    var providerProfile by remember { mutableStateOf<SupabaseAuth.EditableProviderProfile?>(null) }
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
        runCatching { auth.activeCategories() }.getOrNull()?.takeIf { it.isNotEmpty() }?.let { categories = it }
        existingStatus = runCatching { auth.providerApplicationStatus() }.getOrNull()
        providerProfile = runCatching { auth.myProviderProfile() }.getOrNull()
        providerProfile?.let { profile ->
            headline = profile.headline
            bio = profile.bio
            experience = profile.experienceYears.toString()
            selectedIds = profile.categoryIds
            portfolio = runCatching { auth.myPortfolio() }.getOrDefault(emptyList())
        }
        loading = false
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                title = { Text(if (providerProfile != null) "Editar perfil profesional" else "Registro profesional", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = { TextButton(onClick = onBack, enabled = !submitting) { Text("← Volver") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            PremiumScreenHero(
                eyebrow = if (providerProfile != null) "TU PERFIL PROFESIONAL" else "ÚNETE A LA RED",
                title = if (providerProfile != null) "Tu experiencia,\ntu mejor carta." else "Haz crecer tu\ntrabajo con nosotros.",
                subtitle = if (providerProfile != null) "Actualiza tu presentación y muestra tus mejores proyectos a nuevos clientes."
                else "Presenta tu experiencia y conecta con clientes que necesitan tus servicios."
            )
            Text("Tu perfil profesional", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (existingStatus != null && providerProfile == null) {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Tu solicitud ya existe", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Estado: ${existingStatus!!.first.replace('_', ' ').uppercase()}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        existingStatus!!.second?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                }
            } else {
                OutlinedTextField(headline, { headline = it }, Modifier.fillMaxWidth(), label = { Text("Especialidad / título profesional") }, singleLine = true, enabled = !submitting)
                OutlinedTextField(bio, { bio = it }, Modifier.fillMaxWidth(), label = { Text("Describe tus servicios y experiencia") }, minLines = 4, enabled = !submitting)
                OutlinedTextField(experience, { experience = it }, Modifier.fillMaxWidth(), label = { Text("Años de experiencia y referencias (opcional)") }, minLines = 2, enabled = !submitting)
                Text("Categorías de servicio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                categories.forEach { category ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = selectedIds.contains(category.id), onCheckedChange = { checked ->
                            selectedIds = if (checked) selectedIds + category.id else selectedIds - category.id
                        }, enabled = !submitting)
                        Text("${category.icon} ${category.nameEs}")
                    }
                }
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                Button(
                    onClick = {
                        submitting = true
                        error = null
                        scope.launch {
                            try {
                                if (providerProfile != null) auth.updateMyProviderProfile(headline, bio, experience.toIntOrNull() ?: 0, selectedIds.toList())
                                else auth.submitProviderApplication(headline, bio, experience, selectedIds.toList())
                                submitted = true
                                if (providerProfile == null) existingStatus = "submitted" to null else providerProfile = auth.myProviderProfile()
                            } catch (e: Exception) {
                                error = e.message ?: "No se pudo enviar la solicitud en modo local."
                            } finally { submitting = false }
                        }
                    },
                    enabled = !submitting && categories.isNotEmpty() && headline.trim().length in 4..100 && bio.trim().length >= 20 && selectedIds.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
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
                portfolio.forEach { item ->
                    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!item.imageUrl.isNullOrBlank()) {
                                AsyncImage(model = item.imageUrl, contentDescription = item.title, modifier = Modifier.fillMaxWidth().height(170.dp), contentScale = ContentScale.Crop)
                            }
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (item.description.isNotBlank()) Text(item.description, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                        runCatching { auth.deletePortfolioItem(item.id); portfolio = auth.myPortfolio() }
                                        portfolioBusy = false
                                    }
                                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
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
            if (submitted) {
                Text(
                    if (providerProfile != null) "¡Perfil actualizado correctamente!" else "¡Solicitud enviada!",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
