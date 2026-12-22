package com.worknow.peru

import android.os.Bundle
import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.worknow.peru.auth.SupabaseAuth
import com.worknow.peru.ui.theme.WorknowTheme
import com.worknow.peru.ui.theme.WorknowTokens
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
            JobCreatedScreen(
                onViewJobs = {
                    nav.navigate(Routes.MyJobs) { popUpTo(Routes.JobCreated) { inclusive = true } }
                },
                onDone = {
                    nav.navigate(Routes.Home) { popUpTo(Routes.JobCreated) { inclusive = true } }
                }
            )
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
    // Full-bleed Machu Picchu onboarding screen matching the WORKNOW Perú mockup
    Box(Modifier.fillMaxSize()) {
        AsyncImage(
            model = "https://images.unsplash.com/photo-1526392060635-9d6019884377?w=1080&h=1920&fit=crop",
            contentDescription = "Paisaje de Machu Picchu, Perú",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = .95f),
                    0.38f to Color.White.copy(alpha = .78f),
                    0.62f to Color(0xFF003736).copy(alpha = .35f),
                    1f to Color(0xFF0B1F1F).copy(alpha = .88f)
                )
            )
        )
        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Centered Brand Mark
            Column(
                modifier = Modifier.padding(top = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = WorknowTokens.Primary,
                    shape = RoundedCornerShape(24.dp),
                    shadowElevation = 6.dp
                ) {
                    Icon(
                        Icons.Default.HomeRepairService,
                        contentDescription = "WORKNOW Perú",
                        tint = Color.White,
                        modifier = Modifier.padding(18.dp).size(48.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "WORK",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Black,
                        color = WorknowTokens.TextPrimary,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        "NOW",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Black,
                        color = WorknowTokens.PrimaryBright,
                        letterSpacing = 0.5.sp
                    )
                }
                Text(
                    "Perú",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = WorknowTokens.TextPrimary
                )
                Text(
                    "Conecta · Encuentra · Trabaja",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = WorknowTokens.TextSecondary
                )
            }

            // Bottom Actions & Page Indicator Dots
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = onCustomer,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WorknowTokens.PrimaryBright,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White.copy(alpha = .7f))
                    Spacer(Modifier.weight(1f))
                    Text("Comenzar", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White.copy(alpha = .7f))
                }
                TextButton(onClick = onProvider) {
                    Text(
                        "Iniciar sesión",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color.White))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White.copy(alpha = .45f)))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White.copy(alpha = .45f)))
                }
            }
        }
    }
}

@Composable
private fun SignInScreen(auth: SupabaseAuth, onBack: () -> Unit, onAuthenticated: () -> Unit, onGoogleSignIn: () -> Unit, oauthError: String?) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme

    Scaffold(containerColor = scheme.background) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Curved Peruvian Teal Wave Header matching the PNG mockup
            Box(Modifier.fillMaxWidth().height(112.dp)) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val waveBack = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h * 0.72f)
                        cubicTo(w * 0.72f, h * 0.12f, w * 0.36f, h * 1.15f, 0f, h * 0.45f)
                        close()
                    }
                    drawPath(waveBack, color = WorknowTokens.Primary.copy(alpha = 0.25f))
                    val waveFront = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h * 0.92f)
                        cubicTo(w * 0.68f, h * 0.15f, w * 0.28f, h * 0.95f, 0f, h * 0.22f)
                        close()
                    }
                    drawPath(waveFront, color = WorknowTokens.PrimaryBright)
                }
                IconButton(
                    onClick = onBack,
                    enabled = !busy,
                    modifier = Modifier.padding(top = 8.dp, start = 8.dp).align(Alignment.TopStart)
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = WorknowTokens.TextPrimary)
                }
            }

            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (isSignUp) "Crear cuenta" else "Bienvenido",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onBackground
                    )
                    Text(
                        if (isSignUp) "Regístrate para conectar con profesionales." else "Inicia sesión para continuar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(4.dp))

                // Google Sign-in Pill Button
                OutlinedButton(
                    onClick = { error = null; message = null; onGoogleSignIn() },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, scheme.outlineVariant),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = scheme.surfaceContainerLowest)
                ) {
                    Text("G", fontWeight = FontWeight.Black, fontSize = 18.sp, color = WorknowTokens.Primary)
                    Spacer(Modifier.width(10.dp))
                    Text("Continuar con Google", fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
                }

                // Divider "o"
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(Modifier.weight(1f), color = scheme.outlineVariant.copy(alpha = .7f))
                    Text(
                        "  o  ",
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                    HorizontalDivider(Modifier.weight(1f), color = scheme.outlineVariant.copy(alpha = .7f))
                }

                if (isSignUp) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Nombre completo") },
                        leadingIcon = { Icon(Icons.Default.Person, null, tint = scheme.onSurfaceVariant) },
                        singleLine = true,
                        enabled = !busy,
                        shape = RoundedCornerShape(50),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = scheme.surfaceContainerLowest,
                            unfocusedContainerColor = scheme.surfaceContainerLowest,
                            focusedBorderColor = scheme.primary,
                            unfocusedBorderColor = scheme.outlineVariant.copy(alpha = .7f)
                        )
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Correo electrónico") },
                    leadingIcon = { Icon(Icons.Default.Email, null, tint = scheme.onSurfaceVariant) },
                    singleLine = true,
                    enabled = !busy,
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surfaceContainerLowest,
                        unfocusedContainerColor = scheme.surfaceContainerLowest,
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outlineVariant.copy(alpha = .7f)
                    )
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Contraseña") },
                    leadingIcon = { Icon(Icons.Default.Lock, null, tint = scheme.onSurfaceVariant) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña",
                                tint = scheme.onSurfaceVariant
                            )
                        }
                    },
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    shape = RoundedCornerShape(50),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = scheme.surfaceContainerLowest,
                        unfocusedContainerColor = scheme.surfaceContainerLowest,
                        focusedBorderColor = scheme.primary,
                        unfocusedBorderColor = scheme.outlineVariant.copy(alpha = .7f)
                    )
                )

                error?.let { Text(it, color = scheme.error, style = MaterialTheme.typography.bodySmall) }
                message?.let { Text(it, color = scheme.primary, style = MaterialTheme.typography.bodySmall) }
                oauthError?.let { Text(it, color = scheme.error, style = MaterialTheme.typography.bodySmall) }

                Spacer(Modifier.height(4.dp))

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
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WorknowTokens.PrimaryBright,
                        contentColor = Color.White
                    )
                ) {
                    if (busy) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text(
                            if (isSignUp) "Crear cuenta" else "Iniciar sesión",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                TextButton(
                    onClick = { isSignUp = !isSignUp; error = null; message = null },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isSignUp) "¿Ya tienes cuenta? Inicia sesión" else "¿No tienes cuenta? Regístrate",
                        color = scheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    "Tu cuenta se autentica de forma segura. Los permisos profesionales se asignan únicamente desde el servidor.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
                )
            }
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
private fun JobCreatedScreen(onViewJobs: () -> Unit, onDone: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Scaffold(containerColor = scheme.background) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 28.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Celebratory emerald checkmark circle with confetti accent dots
            Box(Modifier.size(156.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawCircle(color = Color(0xFF0D7C7B), radius = 6.dp.toPx(), center = Offset(w * 0.14f, h * 0.24f))
                    drawCircle(color = Color(0xFFF59E0B), radius = 5.dp.toPx(), center = Offset(w * 0.86f, h * 0.20f))
                    drawCircle(color = Color(0xFF15803D).copy(alpha = .7f), radius = 4.dp.toPx(), center = Offset(w * 0.88f, h * 0.70f))
                    drawCircle(color = Color(0xFF38BDF8), radius = 5.dp.toPx(), center = Offset(w * 0.16f, h * 0.72f))
                    drawCircle(color = Color(0xFFFB7185), radius = 4.dp.toPx(), center = Offset(w * 0.30f, h * 0.12f))
                    drawCircle(color = Color(0xFF818CF8), radius = 4.dp.toPx(), center = Offset(w * 0.72f, h * 0.88f))
                }
                Surface(
                    color = WorknowTokens.SuccessContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(96.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            color = WorknowTokens.Success,
                            shape = CircleShape,
                            modifier = Modifier.size(72.dp),
                            shadowElevation = 4.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Publicado",
                                    tint = Color.White,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "¡Trabajo publicado!",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Tu solicitud ha sido publicada correctamente.\nLos profesionales verificados podrán verla en tu ciudad.",
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onViewJobs,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorknowTokens.PrimaryBright,
                    contentColor = Color.White
                )
            ) {
                Text("Ver mis trabajos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onDone,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, scheme.outlineVariant)
            ) {
                Text("Volver al inicio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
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
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WorknowTokens.PrimaryBright,
                    contentColor = Color.White
                )
            ) {
                if (submitting) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                else Text("Publicar Trabajo", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
            // 3-step progress stepper matching the PNG onboarding mockup
            val datosDone = headline.trim().length >= 4
            val categoriasDone = selectedIds.isNotEmpty()
            val perfilDone = bio.trim().length >= 20
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val steps = listOf("Datos" to datosDone, "Categorías" to categoriasDone, "Perfil" to perfilDone)
                steps.forEachIndexed { index, (label, done) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = if (done) WorknowTokens.PrimaryBright else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = CircleShape,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (done) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                else Text("${index + 1}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(label, style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (done) FontWeight.Bold else FontWeight.Medium,
                            color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (index < steps.lastIndex) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp).padding(bottom = 18.dp),
                            thickness = 2.dp,
                            color = if (done) WorknowTokens.PrimaryBright else MaterialTheme.colorScheme.outlineVariant
                        )
                    }
                }
            }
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
