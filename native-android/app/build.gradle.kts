import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.worknow.peru"
    compileSdk = 35

    val localConfig = Properties().apply {
        val configFile = rootProject.file("local.properties")
        if (configFile.exists()) configFile.inputStream().use { input -> load(input) }
    }
    // Reuse the existing public Supabase client settings from the repository's
    // root .env / .env.example so native builds work without manual duplication.
    val dotenvConfig = Properties().apply {
        listOf(rootProject.file("../.env"), rootProject.file("../.env.example")).forEach { file ->
            if (file.exists()) file.forEachLine { line ->
                val trimmed = line.trim()
                if (trimmed.isNotEmpty() && !trimmed.startsWith("#") && trimmed.contains("=")) {
                    val key = trimmed.substringBefore("=").trim()
                    val value = trimmed.substringAfter("=").trim().removeSurrounding("\"")
                    if (!containsKey(key)) setProperty(key, value)
                }
            }
        }
    }
    fun configValue(property: String, env: String, expoEnv: String): String =
        (System.getenv(env)
            ?: localConfig.getProperty(property)
            ?: dotenvConfig.getProperty(expoEnv)
            ?: "")
            .replace("\\", "\\\\").replace("\"", "\\\"")

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        applicationId = "com.worknow.peru"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0-native"
        buildConfigField("String", "SUPABASE_URL", "\"${configValue("SUPABASE_URL", "SUPABASE_URL", "EXPO_PUBLIC_SUPABASE_URL")}\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"${configValue("SUPABASE_PUBLISHABLE_KEY", "SUPABASE_PUBLISHABLE_KEY", "EXPO_PUBLIC_SUPABASE_PUBLISHABLE_KEY")}\"")
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".native"
            versionNameSuffix = "-native"
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("org.maplibre.gl:android-sdk:11.8.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}