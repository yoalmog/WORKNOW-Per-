package com.worknow.peru.auth

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.worknow.peru.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class WorknowSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String?,
    val expiresAt: Long
)

data class SignUpResult(
    val session: WorknowSession?,
    val requiresEmailConfirmation: Boolean
)

/**
 * Minimal native Supabase Auth client. It uses only the project's public
 * publishable key and stores refresh credentials with Android Keystore-backed
 * encrypted preferences. It never writes user_roles or grants permissions.
 */
class SupabaseAuth(context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        "worknow_native_auth",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val apiKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY

    private fun ensureConfigured() {
        check(baseUrl.startsWith("https://") && apiKey.isNotBlank()) {
            "Supabase is not configured. Set SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY in native-android/local.properties or the build environment."
        }
    }

    private suspend fun request(path: String, body: JSONObject, bearer: String? = null): JSONObject =
        withContext(Dispatchers.IO) {
            ensureConfigured()
            val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15000
                readTimeout = 20000
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", apiKey)
                if (bearer != null) setRequestProperty("Authorization", "Bearer $bearer")
            }
            try {
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = if (response.isBlank()) JSONObject() else JSONObject(response)
                if (status !in 200..299) {
                    val message = json.optString("msg")
                        .ifBlank { json.optString("message") }
                        .ifBlank { json.optString("error_description") }
                        .ifBlank { json.optString("error") }
                        .ifBlank { "Authentication failed (HTTP $status)." }
                    throw IllegalStateException(message)
                }
                json
            } finally {
                connection.disconnect()
            }
        }

    private fun sessionFrom(json: JSONObject): WorknowSession {
        val user = json.optJSONObject("user") ?: JSONObject()
        val expiresIn = json.optLong("expires_in", 3600L)
        return WorknowSession(
            accessToken = json.getString("access_token"),
            refreshToken = json.getString("refresh_token"),
            userId = user.getString("id"),
            email = user.optString("email").takeIf { it.isNotBlank() },
            expiresAt = System.currentTimeMillis() / 1000L + expiresIn
        ).also(::save)
    }

    private fun save(session: WorknowSession) {
        preferences.edit()
            .putString("access_token", session.accessToken)
            .putString("refresh_token", session.refreshToken)
            .putString("user_id", session.userId)
            .putString("email", session.email)
            .putLong("expires_at", session.expiresAt)
            .apply()
    }

    private fun storedSession(): WorknowSession? {
        val access = preferences.getString("access_token", null) ?: return null
        val refresh = preferences.getString("refresh_token", null) ?: return null
        val userId = preferences.getString("user_id", null) ?: return null
        return WorknowSession(
            accessToken = access,
            refreshToken = refresh,
            userId = userId,
            email = preferences.getString("email", null),
            expiresAt = preferences.getLong("expires_at", 0L)
        )
    }

    fun clearSession() {
        preferences.edit().clear().apply()
    }

    suspend fun signIn(email: String, password: String): WorknowSession {
        val normalized = email.trim().lowercase()
        require(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(normalized)) {
            "Enter a valid email address."
        }
        require(password.length >= 8) { "Password must contain at least 8 characters." }
        val json = request(
            "/auth/v1/token?grant_type=password",
            JSONObject().put("email", normalized).put("password", password)
        )
        return sessionFrom(json)
    }

    suspend fun signUp(email: String, password: String, fullName: String): SignUpResult {
        val normalized = email.trim().lowercase()
        require(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(normalized)) {
            "Enter a valid email address."
        }
        require(password.length >= 8) { "Password must contain at least 8 characters." }
        require(fullName.trim().length >= 2) { "Enter your full name." }
        val metadata = JSONObject()
            .put("full_name", fullName.trim())
            .put("preferred_language", "es")
        val json = request(
            "/auth/v1/signup",
            JSONObject().put("email", normalized).put("password", password).put("data", metadata)
        )
        val session = if (json.has("access_token") && json.has("refresh_token")) {
            sessionFrom(json)
        } else null
        return SignUpResult(session, session == null)
    }

    suspend fun restoreSession(): WorknowSession? {
        val current = storedSession() ?: return null
        if (current.expiresAt > System.currentTimeMillis() / 1000L + 60L) return current
        return try {
            val json = request(
                "/auth/v1/token?grant_type=refresh_token",
                JSONObject().put("refresh_token", current.refreshToken)
            )
            sessionFrom(json)
        } catch (_: Exception) {
            clearSession()
            null
        }
    }

    suspend fun signOut() {
        val current = storedSession()
        try {
            if (current != null) {
                request("/auth/v1/logout", JSONObject(), current.accessToken)
            }
        } finally {
            clearSession()
        }
    }
}
