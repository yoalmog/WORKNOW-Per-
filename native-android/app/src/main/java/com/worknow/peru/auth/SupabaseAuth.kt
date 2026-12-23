package com.worknow.peru.auth

import android.content.Context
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

data class WorkCategory(
    val id: String,
    val nameEs: String,
    val nameEn: String,
    val nameHe: String,
    val icon: String = "🛠️"
)

data class NativeJob(
    val id: String,
    val title: String,
    val description: String,
    val offeredPrice: String,
    val currency: String,
    val city: String,
    val status: String,
    val paymentMethod: String,
    val createdAt: String,
    val activeCandidateId: String? = null,
    val approvalDeadline: String? = null
)

data class NativeBooking(
    val id: String,
    val jobId: String,
    val title: String,
    val description: String,
    val city: String,
    val agreedPrice: String,
    val bookingStatus: String,
    val jobStatus: String,
    val createdAt: String
)

data class NativeConversation(
    val bookingId: String,
    val status: String,
    val customerId: String,
    val providerId: String,
    val createdAt: String,
    val lastMessage: String = ""
)

data class NativeChatMessage(
    val id: String,
    val bookingId: String,
    val senderId: String,
    val body: String,
    val createdAt: String
)

data class NativePayment(
    val id: String, val bookingId: String, val method: String, val status: String,
    val currency: String, val grossAmount: String, val createdAt: String,
    val paidAt: String?, val isPayer: Boolean
)

/**
 * Minimal native Supabase Auth client. It uses only the project's public
 * publishable key and stores refresh credentials with Android Keystore-backed
 * encrypted preferences. It never writes user_roles or grants permissions.
 */
class SupabaseAuth(context: Context) {
    private val appContext = context.applicationContext
    // Initialize Android Keystore-backed storage only when authentication is used.
    // A storage initialization problem must not crash the app before Welcome is displayed.
    private val preferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        EncryptedSharedPreferences.create(
            context.applicationContext,
            "worknow_native_auth",
            MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build(),
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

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
                val json = if (response.isBlank()) JSONObject() else runCatching { JSONObject(response) }.getOrElse { JSONObject().put("response", response) }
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

    private suspend fun get(path: String, bearer: String): String = withContext(Dispatchers.IO) {
        ensureConfigured()
        val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 20000
            setRequestProperty("apikey", apiKey)
            setRequestProperty("Authorization", "Bearer $bearer")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) {
                val json = runCatching { JSONObject(response) }.getOrNull()
                val message = json?.optString("message").orEmpty()
                    .ifBlank { json?.optString("details").orEmpty() }
                    .ifBlank { "Request failed (HTTP $status)." }
                throw IllegalStateException(message)
            }
            response
        } finally {
            connection.disconnect()
        }
    }


    private suspend fun insert(path: String, body: JSONObject, bearer: String, prefer: String = "return=minimal") = withContext(Dispatchers.IO) {
        ensureConfigured()
        val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Prefer", prefer)
            setRequestProperty("apikey", apiKey)
            setRequestProperty("Authorization", "Bearer $bearer")
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            if (status !in 200..299) {
                val response = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = runCatching { JSONObject(response) }.getOrNull()
                val message = json?.optString("message").orEmpty()
                    .ifBlank { json?.optString("details").orEmpty() }
                    .ifBlank { "Request failed (HTTP $status)." }
                throw IllegalStateException(message)
            }
        } finally {
            connection.disconnect()
        }
    }

    suspend fun providerApplicationStatus(): Pair<String, String?>? {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val encodedId = java.net.URLEncoder.encode(session.userId, "UTF-8")
        val json = get("/rest/v1/provider_applications?select=status,reviewer_note&provider_id=eq.$encodedId&limit=1", session.accessToken)
        val rows = org.json.JSONArray(json)
        if (rows.length() == 0) return null
        val row = rows.getJSONObject(0)
        return row.optString("status") to row.optString("reviewer_note").takeIf { it.isNotBlank() }
    }

    suspend fun submitProviderApplication(headline: String, bio: String, experience: String, categoryIds: List<String>) {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        require(headline.trim().length in 4..100) { "Enter a professional title (4–100 characters)." }
        require(bio.trim().length >= 20) { "Describe your services in at least 20 characters." }
        require(categoryIds.isNotEmpty()) { "Select at least one service category." }
        val ids = org.json.JSONArray().apply { categoryIds.distinct().forEach { put(it) } }
        insert(
            "/rest/v1/provider_applications",
            JSONObject()
                .put("provider_id", session.userId)
                .put("headline", headline.trim())
                .put("bio", buildString {
                    append(bio.trim())
                    if (experience.isNotBlank()) append("\n\nExperiencia: ").append(experience.trim())
                })
                .put("requested_categories", ids)
                .put("status", "pending"),
            session.accessToken
        )
    }


    data class PublicServiceArea(
        val providerId: String,
        val latitude: Double,
        val longitude: Double,
        val visible: Boolean = true
    )

    data class ProviderResult(
        val userId: String,
        val displayName: String,
        val headline: String,
        val bio: String,
        val rating: String,
        val reviewCount: Int,
        val avatarUrl: String? = null,
        val completedJobs: Int = 0
    )

    data class ProviderReview(
        val id: String,
        val rating: Int,
        val comment: String,
        val createdAt: String,
        val photoUrl: String? = null
    )

    data class ReviewableBooking(
        val bookingId: String,
        val completedAt: String?
    )

    suspend fun providerReviews(providerId: String): List<ProviderReview> {
        require(providerId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid provider reference." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val encodedId = java.net.URLEncoder.encode(providerId, "UTF-8")
        val photoRows = runCatching {
            get(
                "/rest/v1/reviews?select=id,rating,comment,created_at,photo_path&reviewed_user_id=eq.$encodedId&order=created_at.desc&limit=100",
                session.accessToken
            )
        }
        val supportsPhotos = photoRows.isSuccess
        val rows = org.json.JSONArray(photoRows.getOrElse {
            get(
                "/rest/v1/reviews?select=id,rating,comment,created_at&reviewed_user_id=eq.$encodedId&order=created_at.desc&limit=100",
                session.accessToken
            )
        })
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            val photoPath = if (supportsPhotos) row.optString("photo_path").takeIf { it.isNotBlank() && it != "null" } else null
            val photoUrl = photoPath?.let { "$baseUrl/storage/v1/object/public/review-photos/$it" }
            ProviderReview(row.getString("id"), row.getInt("rating"), row.optString("comment"), row.optString("created_at"), photoUrl)
        }
    }

    suspend fun reviewableBookings(providerId: String): List<ReviewableBooking> {
        require(providerId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid provider reference." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val rows = org.json.JSONArray(get(
            "/rest/v1/bookings?select=id,completed_at&status=eq.completed&customer_id=eq.${session.userId}&provider_id=eq.$providerId&order=completed_at.desc&limit=50",
            session.accessToken
        ))
        if (rows.length() == 0) return emptyList()
        val ids = (0 until rows.length()).map { rows.getJSONObject(it).getString("id") }
        val idFilter = ids.joinToString(",")
        val existing = org.json.JSONArray(get(
            "/rest/v1/reviews?select=booking_id&reviewer_id=eq.${session.userId}&booking_id=in.($idFilter)",
            session.accessToken
        ))
        val reviewed = (0 until existing.length()).map { existing.getJSONObject(it).getString("booking_id") }.toSet()
        return (0 until rows.length()).map { rows.getJSONObject(it) }
            .filterNot { it.getString("id") in reviewed }
            .map { ReviewableBooking(it.getString("id"), it.optString("completed_at").takeIf(String::isNotBlank)) }
    }

    suspend fun uploadReviewPhoto(bookingId: String, uri: android.net.Uri): String = withContext(Dispatchers.IO) {
        require(bookingId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid booking reference." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val resolver = appContext.contentResolver
        val mime = resolver.getType(uri)?.lowercase()
        require(mime in setOf("image/jpeg", "image/png", "image/webp")) { "Choose a JPG, PNG or WEBP image." }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read the selected image.")
        require(bytes.isNotEmpty() && bytes.size <= 5 * 1024 * 1024) { "The review photo must be 5 MB or smaller." }
        val extension = when (mime) { "image/png" -> "png"; "image/webp" -> "webp"; else -> "jpg" }
        val path = "${session.userId}/$bookingId/${java.util.UUID.randomUUID()}.$extension"
        val connection = (URL("$baseUrl/storage/v1/object/review-photos/$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 30000
            doOutput = true
            setRequestProperty("Content-Type", mime!!)
            setRequestProperty("x-upsert", "false")
            setRequestProperty("apikey", apiKey)
            setRequestProperty("Authorization", "Bearer ${session.accessToken}")
        }
        try {
            connection.outputStream.use { it.write(bytes) }
            val status = connection.responseCode
            if (status !in 200..299) {
                val response = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = runCatching { JSONObject(response) }.getOrNull()
                val message = json?.optString("message").orEmpty().ifBlank { "Photo upload failed (HTTP $status)." }
                throw IllegalStateException(message)
            }
            path
        } finally {
            connection.disconnect()
        }
    }

    suspend fun submitProviderReview(providerId: String, bookingId: String, rating: Int, comment: String, photoPath: String? = null) {
        require(providerId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid provider reference." }
        require(bookingId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid booking reference." }
        require(rating in 1..5) { "Choose a rating from 1 to 5." }
        require(comment.length <= 1500) { "The review must be 1,500 characters or fewer." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        if (photoPath != null) {
            require(photoPath.startsWith("${session.userId}/$bookingId/") && !photoPath.contains("..")) {
                "Invalid review photo reference."
            }
        }
        val payload = JSONObject()
            .put("booking_id", bookingId)
            .put("reviewer_id", session.userId)
            .put("reviewed_user_id", providerId)
            .put("rating", rating)
            .put("comment", comment.trim().ifBlank { JSONObject.NULL })
        if (photoPath != null) payload.put("photo_path", photoPath)
        insert("/rest/v1/reviews", payload, session.accessToken)
    }

    suspend fun publicProviderServiceAreas(): List<PublicServiceArea> {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val json = get(
            "/rest/v1/provider_public_service_areas?select=provider_id,approximate_latitude,approximate_longitude&is_visible=eq.true&limit=500",
            session.accessToken
        )
        val rows = org.json.JSONArray(json)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            PublicServiceArea(
                providerId = row.getString("provider_id"),
                latitude = row.getDouble("approximate_latitude"),
                longitude = row.getDouble("approximate_longitude"),
                visible = row.optBoolean("is_visible", true)
            )
        }
    }

    suspend fun myPublicServiceArea(): PublicServiceArea? {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val json = get(
            "/rest/v1/provider_public_service_areas?select=provider_id,approximate_latitude,approximate_longitude,is_visible&provider_id=eq.${session.userId}&limit=1",
            session.accessToken
        )
        val rows = org.json.JSONArray(json)
        if (rows.length() == 0) return null
        val row = rows.getJSONObject(0)
        return PublicServiceArea(
            providerId = row.getString("provider_id"),
            latitude = row.getDouble("approximate_latitude"),
            longitude = row.getDouble("approximate_longitude"),
            visible = row.optBoolean("is_visible", true)
        )
    }

    suspend fun saveMyPublicServiceArea(latitude: Double, longitude: Double, visible: Boolean) {
        require(latitude.isFinite() && latitude in -90.0..90.0) { "Ingresa una latitud válida." }
        require(longitude.isFinite() && longitude in -180.0..180.0) { "Ingresa una longitud válida." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val roundedLat = kotlin.math.round(latitude * 100.0) / 100.0
        val roundedLon = kotlin.math.round(longitude * 100.0) / 100.0
        insert(
            "/rest/v1/provider_public_service_areas?on_conflict=provider_id",
            JSONObject()
                .put("provider_id", session.userId)
                .put("approximate_latitude", roundedLat)
                .put("approximate_longitude", roundedLon)
                .put("is_visible", visible),
            session.accessToken,
            "resolution=merge-duplicates,return=minimal"
        )
    }

    suspend fun featuredProviders(): List<ProviderResult> {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val json = get(
            "/rest/v1/provider_profiles?select=user_id,display_name,avatar_url,headline,bio,rating,review_count,completed_jobs&approval_state=eq.verified&accepting_jobs=eq.true&order=rating.desc&limit=8",
            session.accessToken
        )
        val rows = org.json.JSONArray(json)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            ProviderResult(
                userId = row.getString("user_id"),
                displayName = row.optString("display_name", "Profesional"),
                headline = row.optString("headline"),
                bio = row.optString("bio"),
                rating = row.optString("rating", "0"),
                reviewCount = row.optInt("review_count", 0),
                avatarUrl = row.optString("avatar_url").takeIf { it.startsWith("https://") },
                completedJobs = row.optInt("completed_jobs", 0)
            )
        }
    }

    suspend fun searchProviders(query: String): List<ProviderResult> {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val term = query.trim()
        require(term.length >= 2) { "Escribe al menos 2 caracteres para buscar." }
        val encoded = java.net.URLEncoder.encode("%$term%", "UTF-8").replace("+", "%20")

        fun normalizeSearchText(value: String): String =
            java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
                .replace("\\p{Mn}+".toRegex(), "")
                .lowercase(java.util.Locale.ROOT)

        fun parseProviders(json: String): List<ProviderResult> {
            val rows = org.json.JSONArray(json)
            return (0 until rows.length()).map { index ->
                val row = rows.getJSONObject(index)
                ProviderResult(
                    userId = row.getString("user_id"),
                    displayName = row.optString("display_name", "Profesional"),
                    headline = row.optString("headline"),
                    bio = row.optString("bio"),
                    rating = row.optString("rating", "0"),
                    reviewCount = row.optInt("review_count", 0),
                    avatarUrl = row.optString("avatar_url").takeIf { it.startsWith("https://") },
                    completedJobs = row.optInt("completed_jobs", 0)
                )
            }
        }

        val normalizedTerm = normalizeSearchText(term)
        val results = LinkedHashMap<String, ProviderResult>()

        // 1. Direct text search across display_name, headline, and bio (never ANDed with category IDs).
        val textJson = get(
            "/rest/v1/provider_profiles?select=user_id,display_name,avatar_url,headline,bio,rating,review_count,completed_jobs&approval_state=eq.verified&accepting_jobs=eq.true&or=(display_name.ilike.$encoded,headline.ilike.$encoded,bio.ilike.$encoded)&order=rating.desc&limit=50",
            session.accessToken
        )
        parseProviders(textJson).forEach { results[it.userId] = it }

        // 2. Match professional categories (ES/EN/HE, accent-insensitive) via provider_skills.
        val categoryProviderIds = runCatching {
            val matchingCategoryIds = activeCategories()
                .filter { category ->
                    listOf(category.nameEs, category.nameEn, category.nameHe)
                        .any { catName ->
                            val normCat = normalizeSearchText(catName)
                            normCat.isNotBlank() && (normCat.contains(normalizedTerm) || normalizedTerm.contains(normCat))
                        }
                }
                .map { it.id }
                .distinct()

            if (matchingCategoryIds.isEmpty()) {
                emptyList()
            } else {
                val categoryFilter = matchingCategoryIds.joinToString(",")
                val skillsJson = get(
                    "/rest/v1/provider_skills?select=provider_id&category_id=in.(" + categoryFilter + ")",
                    session.accessToken
                )
                val skillRows = org.json.JSONArray(skillsJson)
                (0 until skillRows.length()).map { index ->
                    skillRows.getJSONObject(index).getString("provider_id")
                }.distinct()
            }
        }.onFailure { error ->
            android.util.Log.w("WORKNOW", "Category skill lookup failed during provider search.", error)
        }.getOrDefault(emptyList())

        val missingIds = categoryProviderIds.filterNot { it in results.keys }
        if (missingIds.isNotEmpty()) {
            val categoryJson = get(
                "/rest/v1/provider_profiles?select=user_id,display_name,avatar_url,headline,bio,rating,review_count,completed_jobs&approval_state=eq.verified&accepting_jobs=eq.true&user_id=in.(" + missingIds.joinToString(",") + ")&order=rating.desc&limit=50",
                session.accessToken
            )
            parseProviders(categoryJson).forEach { results[it.userId] = it }
        }

        // 3. Accent-insensitive fallback if server ilike returned nothing (e.g. "Plomeria" vs "Plomería").
        if (results.isEmpty()) {
            val allJson = get(
                "/rest/v1/provider_profiles?select=user_id,display_name,avatar_url,headline,bio,rating,review_count,completed_jobs&approval_state=eq.verified&accepting_jobs=eq.true&order=rating.desc&limit=100",
                session.accessToken
            )
            parseProviders(allJson).filter { provider ->
                normalizeSearchText("${provider.displayName} ${provider.headline} ${provider.bio}")
                    .contains(normalizedTerm)
            }.forEach { results[it.userId] = it }
        }

        return results.values.sortedByDescending { it.rating.toDoubleOrNull() ?: 0.0 }.take(50)
    }

    suspend fun activeCategories(): List<WorkCategory> {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val json = get(
            "/rest/v1/categories?select=id,name_es,name_en,name_he,icon&is_active=eq.true&order=sort_order.asc",
            session.accessToken
        )
        val rows = org.json.JSONArray(json)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            WorkCategory(
                id = row.getString("id"),
                nameEs = row.optString("name_es"),
                nameEn = row.optString("name_en"),
                nameHe = row.optString("name_he"),
                icon = row.optString("icon", "🛠️")
            )
        }
    }

    private suspend fun patch(path: String, body: JSONObject, bearer: String) = withContext(Dispatchers.IO) {
        ensureConfigured()
        val connection = (URL("$baseUrl$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "PATCH"
            connectTimeout = 15000
            readTimeout = 20000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Prefer", "return=minimal")
            setRequestProperty("apikey", apiKey)
            setRequestProperty("Authorization", "Bearer $bearer")
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            if (status !in 200..299) {
                val response = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val json = runCatching { JSONObject(response) }.getOrNull()
                val message = json?.optString("message").orEmpty()
                    .ifBlank { json?.optString("details").orEmpty() }
                    .ifBlank { "Update failed (HTTP $status)." }
                throw IllegalStateException(message)
            }
        } finally { connection.disconnect() }
    }

    data class PortfolioItem(
        val id: String,
        val title: String,
        val description: String,
        val imageUrl: String?,
        val sortOrder: Int
    )

    suspend fun providerPortfolio(providerId: String): List<PortfolioItem> {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val encodedId = java.net.URLEncoder.encode(providerId, "UTF-8")
        val rows = org.json.JSONArray(get(
            "/rest/v1/provider_portfolio_items?select=id,title,description,image_url,sort_order&provider_id=eq.$encodedId&order=sort_order.asc,created_at.desc",
            session.accessToken
        ))
        return (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            PortfolioItem(row.getString("id"), row.optString("title"), row.optString("description"),
                row.optString("image_url").takeIf { it.startsWith("https://") }, row.optInt("sort_order"))
        }
    }

    suspend fun myPortfolio(): List<PortfolioItem> {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val encodedId = java.net.URLEncoder.encode(session.userId, "UTF-8")
        val rows = org.json.JSONArray(get(
            "/rest/v1/provider_portfolio_items?select=id,title,description,image_url,sort_order&provider_id=eq.$encodedId&order=sort_order.asc,created_at.desc",
            session.accessToken
        ))
        return (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            PortfolioItem(row.getString("id"), row.optString("title"), row.optString("description"),
                row.optString("image_url").takeIf { it.startsWith("https://") }, row.optInt("sort_order"))
        }
    }

    suspend fun savePortfolioItem(id: String?, title: String, description: String, imageUrl: String?) {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        require(title.trim().length in 2..120) { "The project title must contain 2–120 characters." }
        require(description.length <= 2000) { "The description is too long." }
        val image = imageUrl?.trim()?.takeIf { it.isNotBlank() }
        require(image == null || (image.startsWith("https://") && image.length <= 2048)) {
            "Image address must be a valid HTTPS URL."
        }
        val body = JSONObject().put("title", title.trim()).put("description", description.trim())
            .put("image_url", image ?: JSONObject.NULL)
        if (id.isNullOrBlank()) {
            val count = myPortfolio().size
            insert("/rest/v1/provider_portfolio_items", body.put("provider_id", session.userId).put("sort_order", count), session.accessToken)
        } else {
            val encoded = java.net.URLEncoder.encode(id, "UTF-8")
            patch("/rest/v1/provider_portfolio_items?id=eq.$encoded&provider_id=eq.${session.userId}", body, session.accessToken)
        }
    }

    suspend fun deletePortfolioItem(id: String) {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val encoded = java.net.URLEncoder.encode(id, "UTF-8")
        withContext(Dispatchers.IO) {
            val connection = (URL("$baseUrl/rest/v1/provider_portfolio_items?id=eq.$encoded&provider_id=eq.${session.userId}").openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"
                connectTimeout = 15000
                readTimeout = 20000
                setRequestProperty("apikey", apiKey)
                setRequestProperty("Authorization", "Bearer ${session.accessToken}")
            }
            try {
                val status = connection.responseCode
                if (status !in 200..299) {
                    val response = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    throw IllegalStateException(runCatching { JSONObject(response).optString("message") }.getOrNull()
                        ?.takeIf { it.isNotBlank() } ?: "Could not delete portfolio item (HTTP $status).")
                }
            } finally { connection.disconnect() }
        }
    }

    data class EditableProviderProfile(
        val headline: String,
        val bio: String,
        val experienceYears: Int,
        val categoryIds: Set<String>
    )

    suspend fun myProviderProfile(): EditableProviderProfile? {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val profileJson = get("/rest/v1/provider_profiles?select=headline,bio&user_id=eq.${session.userId}&limit=1", session.accessToken)
        val profiles = org.json.JSONArray(profileJson)
        if (profiles.length() == 0) return null
        val profile = profiles.getJSONObject(0)
        val skillsJson = get("/rest/v1/provider_skills?select=category_id,experience_years&provider_id=eq.${session.userId}", session.accessToken)
        val skills = org.json.JSONArray(skillsJson)
        val ids = (0 until skills.length()).map { skills.getJSONObject(it).getString("category_id") }.toSet()
        val years = (0 until skills.length()).maxOfOrNull { skills.getJSONObject(it).optInt("experience_years", 0) } ?: 0
        return EditableProviderProfile(profile.optString("headline"), profile.optString("bio"), years, ids)
    }

    suspend fun updateMyProviderProfile(headline: String, bio: String, experienceYears: Int, categoryIds: List<String>) {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        require(headline.trim().length in 4..100) { "Enter a professional title (4–100 characters)." }
        require(bio.trim().length >= 20) { "Describe your services in at least 20 characters." }
        require(experienceYears in 0..80) { "Experience must be between 0 and 80 years." }
        require(categoryIds.isNotEmpty()) { "Select at least one service category." }
        val encodedId = java.net.URLEncoder.encode(session.userId, "UTF-8")
        patch("/rest/v1/provider_profiles?user_id=eq.$encodedId",
            JSONObject().put("headline", headline.trim()).put("bio", bio.trim()), session.accessToken)
        val deleteUrl = URL("$baseUrl/rest/v1/provider_skills?provider_id=eq.$encodedId")
        withContext(Dispatchers.IO) {
            val connection = (deleteUrl.openConnection() as HttpURLConnection).apply {
                requestMethod = "DELETE"; connectTimeout = 15000; readTimeout = 20000
                setRequestProperty("apikey", apiKey); setRequestProperty("Authorization", "Bearer ${session.accessToken}")
            }
            try {
                val status = connection.responseCode
                if (status !in 200..299) throw IllegalStateException("Could not update professional categories (HTTP $status).")
            } finally { connection.disconnect() }
        }
        categoryIds.distinct().forEach { categoryId ->
            insert("/rest/v1/provider_skills", JSONObject()
                .put("provider_id", session.userId).put("category_id", categoryId)
                .put("experience_years", experienceYears), session.accessToken)
        }
    }

    suspend fun updateJob(job: NativeJob, title: String, description: String, offeredPrice: Double, city: String) {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        require(job.status.lowercase() in setOf("published", "searching")) {
            "This request can no longer be edited because it has entered the assignment process."
        }
        require(title.trim().length in 4..120) { "The title must contain 4–120 characters." }
        require(description.trim().length in 10..5000) { "The description must contain 10–5000 characters." }
        require(offeredPrice > 0) { "Enter a valid price." }
        require(city.trim().isNotBlank()) { "Enter a city." }
        val id = java.net.URLEncoder.encode(job.id, "UTF-8")
        patch("/rest/v1/jobs?id=eq.$id&customer_id=eq.${session.userId}",
            JSONObject().put("title", title.trim()).put("description", description.trim())
                .put("offered_price", offeredPrice).put("city", city.trim()).put("region", city.trim()),
            session.accessToken)
    }

    suspend fun myJobs(): List<NativeJob> {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val json = get(
            "/rest/v1/jobs?select=id,title,description,offered_price,currency,city,status,payment_method,created_at,active_candidate_id,approval_deadline&customer_id=eq.${session.userId}&order=created_at.desc&limit=25",
            session.accessToken
        )
        val rows = org.json.JSONArray(json)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            NativeJob(
                id = row.getString("id"),
                title = row.optString("title"),
                description = row.optString("description"),
                offeredPrice = row.optString("offered_price"),
                currency = row.optString("currency", "PEN"),
                city = row.optString("city"),
                status = row.optString("status"),
                paymentMethod = row.optString("payment_method"),
                createdAt = row.optString("created_at"),
                activeCandidateId = row.optString("active_candidate_id").takeIf { it.isNotBlank() && it != "null" },
                approvalDeadline = row.optString("approval_deadline").takeIf { it.isNotBlank() && it != "null" }
            )
        }
    }

    /**
     * Provider-side confirmed bookings. The booking row is the authority for assignment;
     * job progress is changed only through the existing server RPCs.
     */
    suspend fun availableJobs(): List<NativeJob> {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val json = get(
            "/rest/v1/jobs?select=id,title,description,offered_price,currency,city,status,payment_method,created_at&status=in.(published,searching,candidate_pending)&order=created_at.desc&limit=50",
            session.accessToken
        )
        val rows = org.json.JSONArray(json)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            NativeJob(
                id = row.getString("id"),
                title = row.optString("title"),
                description = row.optString("description"),
                offeredPrice = row.optString("offered_price"),
                currency = row.optString("currency", "PEN"),
                city = row.optString("city"),
                status = row.optString("status"),
                paymentMethod = row.optString("payment_method"),
                createdAt = row.optString("created_at")
            )
        }
    }

    suspend fun claimJobPriority(jobId: String): JSONObject {
        require(jobId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid job reference." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        return request("/rest/v1/rpc/claim_job_priority", JSONObject().put("p_job_id", jobId), session.accessToken)
    }

    suspend fun approveJobCandidate(jobId: String): JSONObject {
        require(jobId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid job reference." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        return request("/rest/v1/rpc/approve_job_candidate", JSONObject().put("p_job_id", jobId), session.accessToken)
    }

    suspend fun rejectJobCandidate(jobId: String): JSONObject {
        require(jobId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid job reference." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        return request("/rest/v1/rpc/reject_job_candidate", JSONObject().put("p_job_id", jobId), session.accessToken)
    }

    suspend fun activeCandidate(job: NativeJob): JSONObject? {
        val candidateId = job.activeCandidateId ?: return null
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val encoded = java.net.URLEncoder.encode(candidateId, "UTF-8")
        val result = get("/rest/v1/job_candidates?select=id,provider_id,status,queue_position,accepted_at,expires_at&id=eq.$encoded&limit=1", session.accessToken)
        val rows = org.json.JSONArray(result)
        return if (rows.length() == 0) null else rows.getJSONObject(0)
    }

    suspend fun myProviderBookings(): List<NativeBooking> {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val bookingsJson = get(
            "/rest/v1/bookings?select=id,job_id,agreed_price,status,created_at&provider_id=eq.${session.userId}&order=created_at.desc&limit=50",
            session.accessToken
        )
        val bookings = org.json.JSONArray(bookingsJson)
        if (bookings.length() == 0) return emptyList()
        val rows = (0 until bookings.length()).map { bookings.getJSONObject(it) }
        val jobIds = rows.map { it.getString("job_id") }.distinct()
        val encodedIds = jobIds.joinToString(",")
        val jobsJson = get(
            "/rest/v1/jobs?select=id,title,description,city,status&id=in.($encodedIds)&limit=50",
            session.accessToken
        )
        val jobs = org.json.JSONArray(jobsJson)
        val jobsById = (0 until jobs.length()).associate { index ->
            val job = jobs.getJSONObject(index)
            job.getString("id") to job
        }
        return rows.mapNotNull { booking ->
            val jobId = booking.getString("job_id")
            val job = jobsById[jobId] ?: return@mapNotNull null
            NativeBooking(
                id = booking.getString("id"),
                jobId = jobId,
                title = job.optString("title"),
                description = job.optString("description"),
                city = job.optString("city"),
                agreedPrice = booking.optString("agreed_price"),
                bookingStatus = booking.optString("status"),
                jobStatus = job.optString("status"),
                createdAt = booking.optString("created_at")
            )
        }
    }

    suspend fun advanceProviderJob(jobId: String, nextStatus: String) {
        require(jobId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid job reference." }
        require(nextStatus in setOf("en_route", "arrived", "in_progress", "awaiting_customer_approval")) {
            "Invalid job status."
        }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        request(
            "/rest/v1/rpc/advance_job_status",
            JSONObject().put("p_job_id", jobId).put("p_next_status", nextStatus),
            session.accessToken
        )
    }

    suspend fun confirmJobCompletion(jobId: String) {
        require(jobId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid job reference." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        request("/rest/v1/rpc/confirm_job_completion", JSONObject().put("p_job_id", jobId), session.accessToken)
    }

    suspend fun cancelJob(jobId: String, reason: String) {
        require(jobId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid job reference." }
        require(reason.trim().length in 3..1000) { "Enter a cancellation reason (3–1,000 characters)." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        request(
            "/rest/v1/rpc/cancel_job",
            JSONObject().put("p_job_id", jobId).put("p_reason", reason.trim()),
            session.accessToken
        )
    }

    suspend fun createJob(
        categoryId: String,
        title: String,
        description: String,
        offeredPrice: Double,
        paymentMethod: String,
        city: String,
        district: String,
        addressLine: String,
        referenceNote: String
    ): JSONObject {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        return request(
            "/rest/v1/rpc/create_job",
            JSONObject()
                .put("p_category_id", categoryId)
                .put("p_title", title.trim())
                .put("p_description", description.trim())
                .put("p_offered_price", offeredPrice)
                .put("p_payment_method", paymentMethod)
                .put("p_city", city.trim())
                .put("p_region", city.trim())
                .put("p_address_line", addressLine.trim())
                .put("p_district", district.trim().ifBlank { JSONObject.NULL })
                .put("p_reference_note", referenceNote.trim().ifBlank { JSONObject.NULL })
                .put("p_exact_latitude", JSONObject.NULL)
                .put("p_exact_longitude", JSONObject.NULL)
                .put("p_scheduled_for", JSONObject.NULL)
                .put("p_is_urgent", false),
            session.accessToken
        )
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

    fun currentUserIdOrNull(): String? = runCatching { storedSession()?.userId }.getOrNull()

    private val googleRedirectUri = "com.worknow.peru://login-callback"

    /** Starts Supabase's native PKCE OAuth flow; Google credentials stay in the browser. */
    fun googleOAuthUrl(): String {
        ensureConfigured()
        val verifierBytes = ByteArray(48).also { java.security.SecureRandom().nextBytes(it) }
        val verifier = android.util.Base64.encodeToString(
            verifierBytes,
            android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
        )
        val challenge = android.util.Base64.encodeToString(
            java.security.MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII)),
            android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
        )
        preferences.edit().putString("google_pkce_verifier", verifier).apply()
        fun enc(value: String) = java.net.URLEncoder.encode(value, "UTF-8")
        return "$baseUrl/auth/v1/authorize?provider=google&redirect_to=${enc(googleRedirectUri)}&code_challenge=${enc(challenge)}&code_challenge_method=s256"
    }

    suspend fun exchangeGoogleCode(code: String): WorknowSession {
        require(code.isNotBlank()) { "Google did not return an authorization code." }
        val verifier = preferences.getString("google_pkce_verifier", null)
            ?: throw IllegalStateException("The Google sign-in session expired. Please try again.")
        val json = request(
            "/auth/v1/token?grant_type=pkce",
            JSONObject().put("auth_code", code).put("code_verifier", verifier)
        )
        preferences.edit().remove("google_pkce_verifier").apply()
        return sessionFrom(json)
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
        // A broken or unavailable Keystore entry is treated as a signed-out state.
        // The UI remains usable and the user can sign in again.
        val current = try {
            storedSession()
        } catch (error: Exception) {
            android.util.Log.e("WORKNOW", "Saved session could not be read; continuing signed out.", error)
            return null
        } ?: return null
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

    suspend fun myConversations(): List<NativeConversation> {
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val json = get(
            "/rest/v1/bookings?select=id,status,customer_id,provider_id,created_at&or=(customer_id.eq.${session.userId},provider_id.eq.${session.userId})&order=created_at.desc&limit=50",
            session.accessToken
        )
        val rows = org.json.JSONArray(json)
        val conversations = (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            NativeConversation(
                bookingId = row.getString("id"),
                status = row.optString("status"),
                customerId = row.getString("customer_id"),
                providerId = row.getString("provider_id"),
                createdAt = row.optString("created_at")
            )
        }
        if (conversations.isEmpty()) return emptyList()

        val ids = conversations.joinToString(",") { it.bookingId }
        val messagesJson = get(
            "/rest/v1/messages?select=id,booking_id,sender_id,body,created_at&booking_id=in.($ids)&order=created_at.desc&limit=200",
            session.accessToken
        )
        val messages = org.json.JSONArray(messagesJson)
        val latestByBooking = LinkedHashMap<String, String>()
        for (index in 0 until messages.length()) {
            val row = messages.getJSONObject(index)
            val bookingId = row.getString("booking_id")
            if (bookingId !in latestByBooking) latestByBooking[bookingId] = row.optString("body")
        }
        return conversations.map { it.copy(lastMessage = latestByBooking[it.bookingId].orEmpty()) }
    }

    suspend fun bookingMessages(bookingId: String): List<NativeChatMessage> {
        require(bookingId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid booking reference." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val json = get(
            "/rest/v1/messages?select=id,booking_id,sender_id,body,created_at&booking_id=eq.$bookingId&order=created_at.asc&limit=200",
            session.accessToken
        )
        val rows = org.json.JSONArray(json)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            NativeChatMessage(
                id = row.getString("id"),
                bookingId = row.getString("booking_id"),
                senderId = row.getString("sender_id"),
                body = row.optString("body"),
                createdAt = row.optString("created_at")
            )
        }
    }

    suspend fun sendBookingMessage(bookingId: String, body: String) {
        val text = body.trim()
        require(text.isNotEmpty() && text.length <= 4000) { "Message must contain 1–4000 characters." }
        require(bookingId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid booking reference." }
        val session = restoreSession() ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        insert(
            "/rest/v1/messages",
            JSONObject()
                .put("booking_id", bookingId)
                .put("sender_id", session.userId)
                .put("body", text),
            session.accessToken
        )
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

    data class AdminApplication(
        val id: String,
        val providerId: String,
        val headline: String,
        val bio: String,
        val status: String,
        val createdAt: String
    )

    data class AdminProvider(
        val userId: String,
        val displayName: String,
        val headline: String,
        val approvalState: String,
        val rating: Double,
        val completedJobs: Int
    )

    data class AdminDispute(
        val id: String,
        val bookingId: String,
        val reason: String,
        val description: String,
        val status: String,
        val createdAt: String
    )

    data class AdminProviderDocument(
        val id: String,
        val providerId: String,
        val documentType: String,
        val verificationState: String,
        val createdAt: String
    )

    suspend fun isCurrentUserAdmin(): Boolean = try {
        requireAdminSession()
        true
    } catch (_: Exception) {
        false
    }

    private suspend fun requireAdminSession(): WorknowSession {
        val session = restoreSession()
            ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val encodedUser = java.net.URLEncoder.encode(session.userId, "UTF-8")
        val roles = org.json.JSONArray(get(
            "/rest/v1/user_roles?select=role&user_id=eq.$encodedUser&role=eq.admin&limit=1",
            session.accessToken
        ))
        check(roles.length() > 0) { "Admin access is required for this area." }
        return session
    }

    suspend fun adminApplications(): List<AdminApplication> {
        val session = requireAdminSession()
        val rows = org.json.JSONArray(get(
            "/rest/v1/provider_applications?select=id,provider_id,headline,bio,status,created_at&status=eq.pending&order=created_at.asc&limit=100",
            session.accessToken
        ))
        return (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            AdminApplication(
                row.getString("id"), row.getString("provider_id"),
                row.optString("headline"), row.optString("bio"),
                row.optString("status"), row.optString("created_at")
            )
        }
    }

    suspend fun adminProviders(): List<AdminProvider> {
        val session = requireAdminSession()
        val rows = org.json.JSONArray(get(
            "/rest/v1/provider_profiles?select=user_id,display_name,headline,approval_state,rating,completed_jobs&order=created_at.desc&limit=100",
            session.accessToken
        ))
        return (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            AdminProvider(
                row.getString("user_id"), row.optString("display_name"),
                row.optString("headline"), row.optString("approval_state"),
                row.optDouble("rating", 0.0), row.optInt("completed_jobs", 0)
            )
        }
    }

    suspend fun adminProviderDocuments(): List<AdminProviderDocument> {
        val session = requireAdminSession()
        val rows = org.json.JSONArray(get(
            "/rest/v1/provider_documents?select=id,provider_id,document_type,verification_state,created_at&order=created_at.desc&limit=100",
            session.accessToken
        ))
        return (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            AdminProviderDocument(
                row.getString("id"), row.getString("provider_id"),
                row.optString("document_type"), row.optString("verification_state"),
                row.optString("created_at")
            )
        }
    }

    suspend fun reviewProviderDocument(documentId: String, state: String) {
        require(documentId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid document reference." }
        require(state in setOf("approved", "rejected")) { "Invalid document state." }
        val session = requireAdminSession()
        request(
            "/rest/v1/rpc/admin_review_provider_document",
            JSONObject().put("p_document_id", documentId).put("p_state", state),
            session.accessToken
        )
    }

    suspend fun adminDisputes(): List<AdminDispute> {
        val session = requireAdminSession()
        val rows = org.json.JSONArray(get(
            "/rest/v1/disputes?select=id,booking_id,reason,description,status,created_at&order=created_at.desc&limit=100",
            session.accessToken
        ))
        return (0 until rows.length()).map { i ->
            val row = rows.getJSONObject(i)
            AdminDispute(
                row.getString("id"), row.getString("booking_id"),
                row.optString("reason"), row.optString("description"),
                row.optString("status"), row.optString("created_at")
            )
        }
    }

    suspend fun reviewProviderApplication(applicationId: String, approve: Boolean) {
        require(applicationId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid application reference." }
        val session = requireAdminSession()
        request(
            "/rest/v1/rpc/review_provider_application",
            JSONObject().put("p_application_id", applicationId).put("p_approve", approve),
            session.accessToken
        )
    }

    suspend fun setProviderApprovalState(providerId: String, state: String) {
        require(providerId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid provider reference." }
        require(state in setOf("verified", "suspended", "rejected", "pending")) { "Invalid provider state." }
        val session = requireAdminSession()
        request(
            "/rest/v1/rpc/set_provider_approval_state",
            JSONObject().put("p_provider_id", providerId).put("p_state", state),
            session.accessToken
        )
    }

    suspend fun updateAdminDispute(disputeId: String, status: String) {
        require(disputeId.matches(Regex("^[0-9a-fA-F-]{36}$"))) { "Invalid dispute reference." }
        require(status in setOf("investigating", "resolved", "rejected")) { "Invalid dispute status." }
        val session = requireAdminSession()
        request(
            "/rest/v1/rpc/admin_update_dispute",
            JSONObject().put("p_dispute_id", disputeId).put("p_status", status),
            session.accessToken
        )
    }


    /** Read-only payment history; RLS restricts results to the authenticated participant. */
    suspend fun myPayments(): List<NativePayment> {
        val session = restoreSession()
            ?: throw IllegalStateException("Your session has expired. Please sign in again.")
        val userId = java.net.URLEncoder.encode(session.userId, "UTF-8")
        val json = get(
            "/rest/v1/payments?select=id,booking_id,payer_id,method,status,currency,gross_amount,created_at,paid_at" +
                "&or=(payer_id.eq.$userId,provider_id.eq.$userId)&order=created_at.desc&limit=100",
            session.accessToken
        )
        val rows = org.json.JSONArray(json)
        return (0 until rows.length()).map { index ->
            val row = rows.getJSONObject(index)
            NativePayment(
                id = row.getString("id"),
                bookingId = row.getString("booking_id"),
                method = row.getString("method"),
                status = row.getString("status"),
                currency = row.optString("currency", "PEN").trim(),
                grossAmount = row.getString("gross_amount"),
                createdAt = row.optString("created_at"),
                paidAt = row.optString("paid_at").takeIf { it.isNotBlank() && it != "null" },
                isPayer = row.getString("payer_id") == session.userId
            )
        }
    }

}
