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
    const val CreateJob = "create-job"
    const val JobCreated = "job-created"
    const val ProviderApplication = "provider-application"
}

@Composable
private fun WorknowApp() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val auth = remember(context) { SupabaseAuth(context.applicationContext) }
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
            SignInScreen(auth = auth, onBack = { nav.popBackStack() }, onAuthenticated = { nav.navigate(Routes.Home) { popUpTo(Routes.Welcome) { inclusive = true } } })
        }
        composable(Routes.Home) {
            HomeScreen(
                auth = auth,
                onCreateJob = { nav.navigate(Routes.CreateJob) },
                onProviderApply = { nav.navigate(Routes.ProviderApplication) },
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
        composable(Routes.JobCreated) {
            JobCreatedScreen(onDone = {
                nav.navigate(Routes.Home) { popUpTo(Routes.JobCreated) { inclusive = true } }
            })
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
private fun HomeScreen(auth: SupabaseAuth, onCreateJob: () -> Unit, onProviderApply: () -> Unit, onSignOut: () -> Unit) {
    val scope = rememberCoroutineScope()
    var signingOut by remember { mutableStateOf(false) }
    var loadingJobs by remember { mutableStateOf(true) }
    var jobs by remember { mutableStateOf<List<com.worknow.peru.auth.NativeJob>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }

    fun refreshJobs() {
        loadingJobs = true
        error = null
        scope.launch {
            try {
                jobs = auth.myJobs()
            } catch (e: Exception) {
                error = e.message ?: "No se pudieron cargar tus solicitudes."
            } finally {
                loadingJobs = false
            }
        }
    }

    LaunchedEffect(Unit) { refreshJobs() }

    Scaffold(topBar = {
        TopAppBar(
            title = {
                Column {
                    Text("WORKNOW", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                    Text("Tu marketplace de servicios", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            actions = {
                TextButton(onClick = { refreshJobs() }, enabled = !loadingJobs) { Text("ACTUALIZAR") }
                TextButton(enabled = !signingOut, onClick = {
                    signingOut = true
                    scope.launch {
                        try { auth.signOut(); onSignOut() }
                        catch (e: Exception) { error = e.message ?: "No se pudo cerrar sesión." }
                        finally { signingOut = false }
                    }
                }) { Text(if (signingOut) "..." else "SALIR") }
            }
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Hola 👋", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("¿Qué necesitas resolver hoy?", style = MaterialTheme.typography.titleLarge)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Publica un trabajo", style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text("Describe el servicio, indica tu zona y define tu oferta.",
                        color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Button(onClick = onCreateJob, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("CREAR SOLICITUD")
                    }
                }
            }
            OutlinedCard(onClick = onProviderApply, modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("¿Quieres trabajar con WORKNOW?", fontWeight = FontWeight.Bold)
                        Text("Solicita la revisión de tu perfil profesional.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("SOLICITAR →", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Tus solicitudes", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Text(jobs.size.toString(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            error?.let {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(it, Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
            if (loadingJobs) {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (jobs.isEmpty() && error == null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Todavía no tienes solicitudes", fontWeight = FontWeight.SemiBold)
                        Text("Cuando publiques tu primer trabajo, aquí podrás seguir su estado.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                jobs.forEach { job ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            Text(job.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(job.description, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(job.city, style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.weight(1f))
                                Text("S/ ${job.offeredPrice}", fontWeight = FontWeight.Bold,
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
    Scaffold { padding ->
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
            Text("¡Solicitud publicada!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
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
        topBar = {
            TopAppBar(
                title = { Text("Crear solicitud", fontWeight = FontWeight.Bold) },
                navigationIcon = { TextButton(onClick = onBack, enabled = !submitting) { Text("← Volver") } }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Cuéntanos qué necesitas", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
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
                    enabled = !loadingCategories && categories.isNotEmpty() && !submitting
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

    Scaffold(topBar = {
        TopAppBar(title = { Text("Registro profesional", fontWeight = FontWeight.Bold) },
            navigationIcon = { TextButton(onClick = onBack, enabled = !submitting) { Text("← Volver") } })
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Trabaja con WORKNOW", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Completa tu perfil. El equipo revisará la solicitud y asignará el rol profesional desde el servidor.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (loading) {
                Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (existingStatus != null) {
                Card(Modifier.fillMaxWidth()) {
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
