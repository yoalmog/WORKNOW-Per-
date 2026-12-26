package com.worknow.peru.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.worknow.peru.auth.NativeJob
import com.worknow.peru.auth.SupabaseAuth
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(val latitude: Double, val longitude: Double)

data class MarketplaceProvider(
    val id: String,
    val name: String,
    val trade: String,
    val rating: Double,
    val reviewCount: Int,
    val completedJobs: Int,
    val satisfactionPct: Int,
    val experienceYears: Int,
    val distanceKm: Double,
    val etaMinutes: Int,
    val verified: Boolean,
    val city: String,
    val district: String,
    val bio: String,
    val coordinates: GeoPoint,
    val avatarUrl: String? = null
)

data class ServiceBundle(
    val id: String,
    val categoryName: String,
    val iconEmoji: String,
    val titleEs: String,
    val titleEn: String,
    val titleHe: String,
    val descriptionEs: String,
    val descriptionEn: String,
    val descriptionHe: String,
    val cuscoPrice: Double,
    val limaPrice: Double,
    val durationLabel: String,
    val checklistEs: List<String>,
    val checklistEn: List<String>,
    val checklistHe: List<String>
) {
    fun title(lang: String) = when (lang) {
        "en" -> titleEn; "he" -> titleHe; else -> titleEs
    }
    fun description(lang: String) = when (lang) {
        "en" -> descriptionEn; "he" -> descriptionHe; else -> descriptionEs
    }
    fun checklist(lang: String) = when (lang) {
        "en" -> checklistEn; "he" -> checklistHe; else -> checklistEs
    }
    fun priceForCity(city: String): Double =
        if (city.contains("Lima", ignoreCase = true)) limaPrice else cuscoPrice
}

enum class QuoteStatus { PENDING, ACCEPTED, DECLINED }

data class JobQuote(
    val id: String,
    val providerId: String,
    val providerName: String,
    val trade: String,
    val rating: Double,
    val reviewCount: Int,
    val verified: Boolean,
    val price: Double,
    val eta: String,
    val note: String,
    val status: QuoteStatus = QuoteStatus.PENDING
)

enum class ExtraItemStatus { PENDING, APPROVED, REJECTED }

data class ExtraCostItem(
    val id: String,
    val label: String,
    val qty: Int,
    val unitPrice: Double,
    val status: ExtraItemStatus = ExtraItemStatus.PENDING
)

data class JobChecklistItem(
    val id: String,
    val label: String,
    val done: Boolean = false
)

data class SignaturePoint(val x: Float, val y: Float)

data class JobSignature(
    val signerName: String,
    val strokes: List<List<SignaturePoint>>,
    val signedAt: String
)

enum class ActivityKind { CREATED, QUOTE, STATUS, PIN, EXTRA, SIGNATURE, PAYMENT, RATING }

data class JobActivityEvent(
    val id: String,
    val label: String,
    val timestamp: String,
    val kind: ActivityKind
)

data class MarketplaceJob(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val price: Double,
    val city: String,
    val district: String,
    val addressLine: String,
    val status: String,
    val paymentMethod: String,
    val paymentRef: String = "",
    val paymentRecorded: Boolean = false,
    val safetyPin: String,
    val pinVerified: Boolean = false,
    val createdAt: String,
    val destination: GeoPoint,
    val providerStart: GeoPoint,
    val activeProvider: MarketplaceProvider? = null,
    val quotes: List<JobQuote> = emptyList(),
    val extraItems: List<ExtraCostItem> = emptyList(),
    val checklist: List<JobChecklistItem> = emptyList(),
    val completionPhotos: List<String> = emptyList(),
    val customerSignature: JobSignature? = null,
    val activityLog: List<JobActivityEvent> = emptyList(),
    val ratingScore: Int? = null
)

data class MarketplacePayment(
    val id: String,
    val jobId: String,
    val jobTitle: String,
    val method: String,
    val status: String,
    val grossAmount: Double,
    val platformFee: Double,
    val netPayout: Double,
    val referenceCode: String,
    val createdAt: String
)

data class FaqItem(
    val id: String,
    val qEs: String,
    val qEn: String,
    val qHe: String,
    val aEs: String,
    val aEn: String,
    val aHe: String
) {
    fun question(lang: String) = when (lang) { "en" -> qEn; "he" -> qHe; else -> qEs }
    fun answer(lang: String) = when (lang) { "en" -> aEn; "he" -> aHe; else -> aEs }
}

data class GlobalSearchResults(
    val providers: List<MarketplaceProvider>,
    val jobs: List<MarketplaceJob>,
    val bundles: List<ServiceBundle>,
    val faqs: List<FaqItem>
)

object WorknowMarketplaceStore {
    private const val PREFS_NAME = "worknow_marketplace_store_v1"
    private const val KEY_STATE_JSON = "state_json"

    val CUSCO_CENTER = GeoPoint(-13.53195, -71.96746)
    val LIMA_CENTER = GeoPoint(-12.1041, -77.0294)

    var selectedCity by mutableStateOf("Cusco, Perú")
        private set
    var providers by mutableStateOf<List<MarketplaceProvider>>(emptyList())
        private set
    var jobs by mutableStateOf<List<MarketplaceJob>>(emptyList())
        private set
    var payments by mutableStateOf<List<MarketplacePayment>>(emptyList())
        private set
    var compareIds by mutableStateOf<List<String>>(emptyList())
        private set
    var activeJobId by mutableStateOf<String?>(null)
        private set
    var isProviderMode by mutableStateOf(false)

    private var appContext: Context? = null
    private var initialized = false

    val bundles: List<ServiceBundle> = listOf(
        ServiceBundle(
            id = "bnd-elec-audit",
            categoryName = "Electricidad",
            iconEmoji = "⚡",
            titleEs = "Auditoría eléctrica segura",
            titleEn = "Electrical safety audit",
            titleHe = "בדיקת בטיחות חשמל",
            descriptionEs = "Revisión completa de tablero, llaves térmicas, puesta a tierra y 4 tomacorrientes.",
            descriptionEn = "Full inspection of breaker panel, grounding, and up to 4 wall outlets.",
            descriptionHe = "בדיקה מלאה של לוח החשמל, הארקה ועד 4 שקעים בבית.",
            cuscoPrice = 120.0,
            limaPrice = 155.0,
            durationLabel = "90 min",
            checklistEs = listOf("Medición de carga en tablero", "Revisión de llave térmica y fuga", "Prueba de 4 tomacorrientes"),
            checklistEn = listOf("Breaker load measurement", "Leakage & switch inspection", "4 outlet grounding tests"),
            checklistHe = listOf("מדידת עומס בלוח", "בדיקת פחת ומפסקים", "בדיקת הארקה ב-4 שקעים")
        ),
        ServiceBundle(
            id = "bnd-leak-rescue",
            categoryName = "Plomería",
            iconEmoji = "🚰",
            titleEs = "Rescate de fugas en cocina/baño",
            titleEn = "Kitchen & bath leak rescue",
            titleHe = "תיקון נזילות מטבח ואמבטיה",
            descriptionEs = "Diagnóstico rápido, sellado de grifería o sifón y prueba de presión sin goteos.",
            descriptionEn = "Fast leak detection, faucet or trap sealing, and dry pressure check.",
            descriptionHe = "איתור נזילה מהיר, איטום ברז או סיפון ובדיקת לחץ מלאה.",
            cuscoPrice = 95.0,
            limaPrice = 130.0,
            durationLabel = "60 min",
            checklistEs = listOf("Detección de fuga activa", "Sellado / cambio de empaquetaduras", "Prueba de presión 10 min"),
            checklistEn = listOf("Active leak detection", "Reseal / gasket replacement", "10-min pressure test"),
            checklistHe = listOf("איתור הנזילה הפעילה", "איטום והחלפת אטמים", "בדיקת לחץ 10 דקות")
        ),
        ServiceBundle(
            id = "bnd-airbnb-check",
            categoryName = "Reparaciones",
            iconEmoji = "🛠️",
            titleEs = "Puesta a punto Airbnb / Dpto",
            titleEn = "Airbnb turnover tune-up",
            titleHe = "תחזוקה והכנה ל-Airbnb",
            descriptionEs = "Ajuste de cerraduras, bisagras, soportes de TV, cortinas y revisión básica del hogar.",
            descriptionEn = "Fix doors, hinges, curtain rods, mounts, and minor home hardware before guests arrive.",
            descriptionHe = "כיוון דלתות, צירים, וילונות ותיקונים קלים לפני הגעת אורחים.",
            cuscoPrice = 135.0,
            limaPrice = 170.0,
            durationLabel = "2 hrs",
            checklistEs = listOf("Ajuste de puertas y cerraduras", "Fijación de repisas o cortinas", "Chequeo visual final"),
            checklistEn = listOf("Door & lock alignment", "Fasten shelves or curtains", "Final walkthrough check"),
            checklistHe = listOf("כיוון דלתות ומנעולים", "קיבוע מדפים ווילונות", "בדיקה סופית של הדירה")
        ),
        ServiceBundle(
            id = "bnd-garden-trim",
            categoryName = "Jardinería",
            iconEmoji = "🌿",
            titleEs = "Mantenimiento de jardín y patio",
            titleEn = "Garden cleanup & trim",
            titleHe = "טיפוח וגיזום גינה",
            descriptionEs = "Poda, retiro de maleza, limpieza de hojas y revisión del riego en áreas verdes.",
            descriptionEn = "Trimming, weeding, leaf bagging, and watering check for patios and yards.",
            descriptionHe = "גיזום, ניקוש עשבים, איסוף עלים ובדיקת השקיה בחצר.",
            cuscoPrice = 90.0,
            limaPrice = 120.0,
            durationLabel = "90 min",
            checklistEs = listOf("Poda de plantas y bordeo", "Retiro de maleza y hojas secas", "Limpieza y orden del área"),
            checklistEn = listOf("Plant trimming & edging", "Weeding & leaf removal", "Patio sweep & cleanup"),
            checklistHe = listOf("גיזום וסידור קצוות", "ניקוש עשבים ופינוי עלים", "שטיפה וניקיון האזור")
        )
    )

    val faqs: List<FaqItem> = listOf(
        FaqItem(
            id = "faq-pay",
            qEs = "¿Cómo pago con Yape o Plin después del servicio?",
            qEn = "How do I pay with Yape or Plin after the job?",
            qHe = "איך משלמים עם Yape או Plin אחרי השירות?",
            aEs = "Al confirmar que el trabajo terminó, elige Yape, Plin o Efectivo e ingresa tu código de operación para emitir el comprobante.",
            aEn = "Once you confirm completion, choose Yape, Plin or Cash and enter your transfer code to generate your receipt.",
            aHe = "לאחר אישור סיום העבודה, בחר Yape, Plin או מזומן והזן אסמכתא לקבלת קבלה."
        ),
        FaqItem(
            id = "faq-pin",
            qEs = "¿Para qué sirve el PIN de 4 dígitos?",
            qEn = "What is the 4-digit arrival PIN for?",
            qHe = "למה משמש קוד ה-PIN בן 4 הספרות?",
            aEs = "El profesional debe verificar tu PIN de 4 dígitos al llegar antes de iniciar el trabajo, asegurando que la persona correcta ingresó a tu domicilio.",
            aEn = "The professional verifies your 4-digit PIN upon arrival before starting work so you know the right specialist is at your door.",
            aHe = "בעל המקצוע מאמת את הקוד בן 4 הספרות שלך בהגעה לפני תחילת העבודה."
        ),
        FaqItem(
            id = "faq-extras",
            qEs = "¿Pueden cobrarme materiales adicionales sin mi permiso?",
            qEn = "Can extra materials be charged without my approval?",
            qHe = "האם ניתן לחייב חומרים נוספים ללא אישור?",
            aEs = "No. Cada repuesto o cargo adicional aparece como pendiente y solo se suma al total cuando tú lo apruebas explícitamente.",
            aEn = "No. Every added part or extra cost stays pending and is only added to the job total after you approve it.",
            aHe = "לא. כל תוספת ממתינה לאישור שלך ומתווספת לסכום רק לאחר אישור."
        ),
        FaqItem(
            id = "faq-warranty",
            qEs = "¿Qué cubre la garantía de 14 días?",
            qEn = "What does the 14-day warranty cover?",
            qHe = "מה מכסה האחריות של 14 ימים?",
            aEs = "Cubre ajustes o fallas vinculadas al servicio realizado. Incluye firma digital y comprobante imprimible.",
            aEn = "Covers touch-ups or issues tied directly to the completed work, backed by digital signature and printable receipt.",
            aHe = "האחריות מכסה תיקונים הקשורים לעבודה שבוצעה עם חתימה דיגיטלית וקבלה."
        )
    )

    fun init(context: Context) {
        if (initialized) return
        appContext = context.applicationContext
        initialized = true
        val raw = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)?.getString(KEY_STATE_JSON, null)
        if (raw.isNullOrBlank() || restoreBackupJson(raw).isFailure) {
            seedInitialState()
        }
    }

    private fun seedInitialState() {
        selectedCity = "Cusco, Perú"
        providers = defaultProviders()
        jobs = defaultJobs(providers)
        payments = defaultPayments()
        compareIds = emptyList()
        activeJobId = jobs.firstOrNull()?.id
        persist()
    }

    fun resetLocalState() {
        seedInitialState()
    }

    fun switchCity(city: String) {
        selectedCity = city
        persist()
    }

    fun toggleCompare(providerId: String): Boolean {
        return if (providerId in compareIds) {
            compareIds = compareIds - providerId
            persist()
            true
        } else if (compareIds.size < 3) {
            compareIds = compareIds + providerId
            persist()
            true
        } else {
            false
        }
    }

    fun removeFromCompare(providerId: String) {
        compareIds = compareIds - providerId
        persist()
    }

    fun clearCompare() {
        compareIds = emptyList()
        persist()
    }

    fun ensureProviderRegistered(result: SupabaseAuth.ProviderResult): MarketplaceProvider {
        val existing = providers.firstOrNull { it.id == result.userId }
        if (existing != null) return existing
        val mapped = MarketplaceProvider(
            id = result.userId,
            name = result.displayName,
            trade = result.headline.ifBlank { "Especialista WORKNOW" },
            rating = result.rating.toDoubleOrNull() ?: 4.9,
            reviewCount = result.reviewCount.coerceAtLeast(1),
            completedJobs = result.completedJobs,
            satisfactionPct = 97,
            experienceYears = 5,
            distanceKm = 2.1,
            etaMinutes = 15,
            verified = true,
            city = selectedCity,
            district = if (selectedCity.contains("Lima")) "Miraflores" else "Wanchaq",
            bio = result.bio.ifBlank { "Profesional verificado en WORKNOW Perú." },
            coordinates = if (selectedCity.contains("Lima")) GeoPoint(-12.1191, -77.0282) else GeoPoint(-13.5278, -71.9585),
            avatarUrl = result.avatarUrl
        )
        providers = providers + mapped
        persist()
        return mapped
    }

    fun syncSupabaseJobs(nativeJobs: List<NativeJob>) {
        if (nativeJobs.isEmpty()) return
        val existingIds = jobs.map { it.id }.toSet()
        val additions = nativeJobs.filterNot { it.id in existingIds }.map { nj ->
            val isLima = nj.city.contains("Lima", ignoreCase = true)
            val dest = if (isLima) LIMA_CENTER else CUSCO_CENTER
            MarketplaceJob(
                id = nj.id,
                title = nj.title,
                description = nj.description,
                category = "Servicios",
                price = nj.offeredPrice.toDoubleOrNull() ?: 120.0,
                city = nj.city.ifBlank { selectedCity },
                district = if (isLima) "Miraflores" else "Cusco Centro",
                addressLine = nj.city,
                status = nj.status.ifBlank { "searching" },
                paymentMethod = nj.paymentMethod.ifBlank { "cash" },
                safetyPin = generatePin(),
                createdAt = nj.createdAt.take(10).ifBlank { nowDate() },
                destination = dest,
                providerStart = GeoPoint(dest.latitude - 0.011, dest.longitude - 0.013),
                checklist = defaultChecklistForCategory("Servicios"),
                activityLog = listOf(
                    JobActivityEvent("ev-${nj.id}-1", "Solicitud sincronizada", nowTime(), ActivityKind.CREATED)
                )
            )
        }
        if (additions.isNotEmpty()) {
            jobs = additions + jobs
            persist()
        }
    }

    fun bookBundle(bundle: ServiceBundle, lang: String): MarketplaceJob {
        val isLima = selectedCity.contains("Lima", ignoreCase = true)
        val dest = if (isLima) GeoPoint(-12.1191, -77.0282) else GeoPoint(-13.5278, -71.9585)
        val id = "WN-${(10000..99999).random()}"
        val price = bundle.priceForCity(selectedCity)
        val job = MarketplaceJob(
            id = id,
            title = bundle.title(lang),
            description = bundle.description(lang),
            category = bundle.categoryName,
            price = price,
            city = selectedCity,
            district = if (isLima) "Miraflores" else "Wanchaq",
            addressLine = if (isLima) "Av. Larco 450, Miraflores" else "Av. de la Cultura 742, Wanchaq",
            status = "searching",
            paymentMethod = "cash",
            safetyPin = generatePin(),
            createdAt = nowTime(),
            destination = dest,
            providerStart = GeoPoint(dest.latitude - 0.012, dest.longitude - 0.014),
            checklist = bundle.checklist(lang).mapIndexed { idx, label ->
                JobChecklistItem("ck-$id-$idx", label, false)
            },
            activityLog = listOf(
                JobActivityEvent("ev-$id-1", "Paquete reservado (${bundle.durationLabel})", nowTime(), ActivityKind.CREATED)
            )
        )
        jobs = listOf(job) + jobs
        activeJobId = job.id
        persist()
        return job
    }

    fun createLocalJob(
        title: String,
        description: String,
        category: String,
        price: Double,
        city: String,
        district: String,
        addressLine: String,
        paymentMethod: String
    ): MarketplaceJob {
        val isLima = city.contains("Lima", ignoreCase = true)
        val dest = if (isLima) LIMA_CENTER else CUSCO_CENTER
        val id = "WN-${(10000..99999).random()}"
        val job = MarketplaceJob(
            id = id,
            title = title.trim(),
            description = description.trim(),
            category = category,
            price = price,
            city = city.ifBlank { selectedCity },
            district = district.ifBlank { if (isLima) "Miraflores" else "Wanchaq" },
            addressLine = addressLine.trim(),
            status = "searching",
            paymentMethod = paymentMethod,
            safetyPin = generatePin(),
            createdAt = nowTime(),
            destination = dest,
            providerStart = GeoPoint(dest.latitude - 0.010, dest.longitude - 0.012),
            checklist = defaultChecklistForCategory(category),
            activityLog = listOf(
                JobActivityEvent("ev-$id-1", "Solicitud publicada", nowTime(), ActivityKind.CREATED)
            )
        )
        jobs = listOf(job) + jobs
        activeJobId = job.id
        persist()
        return job
    }

    fun requestNearbyQuotes(jobId: String) {
        updateJob(jobId) { job ->
            if (job.quotes.isNotEmpty()) return@updateJob job
            val cityPros = providers.filter { it.city.equals(job.city, ignoreCase = true) }.ifEmpty { providers }
            val candidates = cityPros.take(3)
            val generated = candidates.mapIndexed { idx, pro ->
                val factor = when (idx) { 0 -> 0.92; 1 -> 1.0; else -> 1.08 }
                val bid = kotlin.math.round((job.price * factor) / 5.0) * 5.0
                JobQuote(
                    id = "qt-${job.id}-${idx + 1}",
                    providerId = pro.id,
                    providerName = pro.name,
                    trade = pro.trade,
                    rating = pro.rating,
                    reviewCount = pro.reviewCount,
                    verified = pro.verified,
                    price = bid.coerceAtLeast(45.0),
                    eta = "${pro.etaMinutes} min",
                    note = when (idx) {
                        0 -> "Disponible ahora en ${pro.district}. Incluye diagnóstico completo."
                        1 -> "Incluye materiales menores y garantía de 14 días."
                        else -> "Atención inmediata con certificación técnica."
                    }
                )
            }
            job.copy(
                quotes = generated,
                activityLog = job.activityLog + JobActivityEvent(
                    "ev-qt-${System.currentTimeMillis()}",
                    "Se recibieron ${generated.size} cotizaciones",
                    nowTime(),
                    ActivityKind.QUOTE
                )
            )
        }
    }

    fun submitProviderQuote(jobId: String, price: Double, eta: String, note: String) {
        val pro = providers.firstOrNull() ?: return
        updateJob(jobId) { job ->
            val newQuote = JobQuote(
                id = "qt-${System.currentTimeMillis()}",
                providerId = pro.id,
                providerName = pro.name,
                trade = pro.trade,
                rating = pro.rating,
                reviewCount = pro.reviewCount,
                verified = pro.verified,
                price = price.coerceAtLeast(20.0),
                eta = eta.ifBlank { "20 min" },
                note = note.ifBlank { "Listo para atender en ${job.district}." }
            )
            job.copy(
                quotes = listOf(newQuote) + job.quotes,
                activityLog = job.activityLog + JobActivityEvent(
                    "ev-bid-${System.currentTimeMillis()}",
                    "Nueva propuesta de ${pro.name} (S/ ${"%.0f".format(newQuote.price)})",
                    nowTime(),
                    ActivityKind.QUOTE
                )
            )
        }
    }

    fun acceptQuote(jobId: String, quoteId: String) {
        updateJob(jobId) { job ->
            val chosen = job.quotes.firstOrNull { it.id == quoteId } ?: return@updateJob job
            val pro = providers.firstOrNull { it.id == chosen.providerId } ?: MarketplaceProvider(
                id = chosen.providerId,
                name = chosen.providerName,
                trade = chosen.trade,
                rating = chosen.rating,
                reviewCount = chosen.reviewCount,
                completedJobs = 95,
                satisfactionPct = 98,
                experienceYears = 5,
                distanceKm = 1.6,
                etaMinutes = 14,
                verified = chosen.verified,
                city = job.city,
                district = job.district,
                bio = chosen.note,
                coordinates = job.providerStart
            )
            val updatedQuotes = job.quotes.map {
                if (it.id == quoteId) it.copy(status = QuoteStatus.ACCEPTED)
                else it.copy(status = QuoteStatus.DECLINED)
            }
            job.copy(
                price = chosen.price,
                status = "confirmed",
                activeProvider = pro,
                quotes = updatedQuotes,
                providerStart = pro.coordinates,
                activityLog = job.activityLog + JobActivityEvent(
                    "ev-acc-${System.currentTimeMillis()}",
                    "Cotización aceptada: ${pro.name} (S/ ${"%.0f".format(chosen.price)})",
                    nowTime(),
                    ActivityKind.STATUS
                )
            )
        }
    }

    fun verifyPin(jobId: String, enteredPin: String): Boolean {
        val job = jobs.firstOrNull { it.id == jobId } ?: return false
        if (enteredPin.trim() != job.safetyPin) return false
        updateJob(jobId) { current ->
            val nextStatus = if (current.status == "confirmed" || current.status == "en_route" || current.status == "arrived") {
                "in_progress"
            } else current.status
            current.copy(
                pinVerified = true,
                status = nextStatus,
                activityLog = current.activityLog + JobActivityEvent(
                    "ev-pin-${System.currentTimeMillis()}",
                    "PIN de llegada (${current.safetyPin}) verificado",
                    nowTime(),
                    ActivityKind.PIN
                )
            )
        }
        return true
    }

    fun advanceJobStatus(jobId: String, nextStatus: String) {
        updateJob(jobId) { job ->
            val label = when (nextStatus) {
                "en_route" -> "Profesional en camino"
                "arrived" -> "Profesional llegó al domicilio"
                "in_progress" -> "Trabajo iniciado"
                "awaiting_customer_approval" -> "Trabajo marcado para aprobación"
                "completed" -> "Trabajo confirmado como completado"
                else -> "Estado actualizado: $nextStatus"
            }
            job.copy(
                status = nextStatus,
                activityLog = job.activityLog + JobActivityEvent(
                    "ev-st-${System.currentTimeMillis()}",
                    label,
                    nowTime(),
                    ActivityKind.STATUS
                )
            )
        }
    }

    fun addExtraItem(jobId: String, label: String, qty: Int, unitPrice: Double) {
        val clean = label.trim()
        if (clean.isEmpty() || qty <= 0 || unitPrice <= 0.0) return
        updateJob(jobId) { job ->
            val item = ExtraCostItem(
                id = "ex-${System.currentTimeMillis()}",
                label = clean,
                qty = qty,
                unitPrice = unitPrice,
                status = ExtraItemStatus.PENDING
            )
            job.copy(
                extraItems = job.extraItems + item,
                activityLog = job.activityLog + JobActivityEvent(
                    "ev-ex-add-${System.currentTimeMillis()}",
                    "Extra propuesto: $clean ($qty × S/ ${"%.0f".format(unitPrice)})",
                    nowTime(),
                    ActivityKind.EXTRA
                )
            )
        }
    }

    fun respondExtraItem(jobId: String, itemId: String, approved: Boolean) {
        updateJob(jobId) { job ->
            val target = job.extraItems.firstOrNull { it.id == itemId } ?: return@updateJob job
            if (target.status != ExtraItemStatus.PENDING) return@updateJob job
            val updated = job.extraItems.map {
                if (it.id == itemId) it.copy(status = if (approved) ExtraItemStatus.APPROVED else ExtraItemStatus.REJECTED)
                else it
            }
            val addedPrice = if (approved) target.qty * target.unitPrice else 0.0
            job.copy(
                price = job.price + addedPrice,
                extraItems = updated,
                activityLog = job.activityLog + JobActivityEvent(
                    "ev-ex-res-${System.currentTimeMillis()}",
                    if (approved) "Extra aprobado: ${target.label} (+S/ ${"%.0f".format(addedPrice)})"
                    else "Extra rechazado: ${target.label}",
                    nowTime(),
                    ActivityKind.EXTRA
                )
            )
        }
    }

    fun toggleChecklistItem(jobId: String, itemId: String) {
        updateJob(jobId) { job ->
            job.copy(
                checklist = job.checklist.map {
                    if (it.id == itemId) it.copy(done = !it.done) else it
                }
            )
        }
    }

    fun addChecklistItem(jobId: String, label: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        updateJob(jobId) { job ->
            job.copy(
                checklist = job.checklist + JobChecklistItem("ck-${System.currentTimeMillis()}", clean, false)
            )
        }
    }

    fun addCompletionPhoto(jobId: String, photoUri: String) {
        updateJob(jobId) { job ->
            if (job.completionPhotos.size >= 4 || photoUri in job.completionPhotos) return@updateJob job
            job.copy(
                completionPhotos = job.completionPhotos + photoUri,
                activityLog = job.activityLog + JobActivityEvent(
                    "ev-ph-${System.currentTimeMillis()}",
                    "Foto de finalización adjuntada",
                    nowTime(),
                    ActivityKind.STATUS
                )
            )
        }
    }

    fun removeCompletionPhoto(jobId: String, photoUri: String) {
        updateJob(jobId) { job ->
            job.copy(completionPhotos = job.completionPhotos - photoUri)
        }
    }

    fun saveSignature(jobId: String, signerName: String, strokes: List<List<SignaturePoint>>) {
        if (strokes.isEmpty()) return
        updateJob(jobId) { job ->
            val sig = JobSignature(
                signerName = signerName.trim().ifBlank { "Cliente WORKNOW" },
                strokes = strokes,
                signedAt = nowTime()
            )
            job.copy(
                customerSignature = sig,
                activityLog = job.activityLog + JobActivityEvent(
                    "ev-sig-${System.currentTimeMillis()}",
                    "Conformidad firmada por ${sig.signerName}",
                    nowTime(),
                    ActivityKind.SIGNATURE
                )
            )
        }
    }

    fun recordPayment(jobId: String, method: String, referenceCode: String) {
        val targetJob = jobs.firstOrNull { it.id == jobId } ?: return
        val fee = kotlin.math.round(targetJob.price * 10.0) / 100.0
        val net = targetJob.price - fee
        val ref = referenceCode.trim().ifBlank {
            when (method.lowercase()) {
                "yape" -> "YP-${(100000..999999).random()}"
                "plin" -> "PL-${(100000..999999).random()}"
                else -> "EF-${(100000..999999).random()}"
            }
        }
        updateJob(jobId) { job ->
            job.copy(
                paymentMethod = method,
                paymentRef = ref,
                paymentRecorded = true,
                status = "completed",
                activityLog = job.activityLog + JobActivityEvent(
                    "ev-pay-${System.currentTimeMillis()}",
                    "Pago registrado (${method.uppercase()} · $ref)",
                    nowTime(),
                    ActivityKind.PAYMENT
                )
            )
        }
        val payment = MarketplacePayment(
            id = "pay-${System.currentTimeMillis()}",
            jobId = targetJob.id,
            jobTitle = targetJob.title,
            method = method,
            status = "approved",
            grossAmount = targetJob.price,
            platformFee = fee,
            netPayout = net,
            referenceCode = ref,
            createdAt = nowDate()
        )
        payments = listOf(payment) + payments
        persist()
    }

    fun searchAll(query: String, lang: String): GlobalSearchResults {
        val q = query.trim().lowercase()
        val matchedPros = providers.filter {
            q.isBlank() || "${it.name} ${it.trade} ${it.district} ${it.city}".lowercase().contains(q)
        }.take(5)
        val matchedJobs = jobs.filter {
            q.isBlank() || "${it.id} ${it.title} ${it.district} ${it.category} ${it.city}".lowercase().contains(q)
        }.take(5)
        val matchedBundles = bundles.filter {
            q.isBlank() || "${it.title(lang)} ${it.description(lang)} ${it.categoryName}".lowercase().contains(q)
        }.take(4)
        val matchedFaqs = faqs.filter {
            q.isBlank() || "${it.question(lang)} ${it.answer(lang)}".lowercase().contains(q)
        }.take(4)
        return GlobalSearchResults(matchedPros, matchedJobs, matchedBundles, matchedFaqs)
    }

    fun haversineKm(a: GeoPoint, b: GeoPoint): Double {
        val r = 6371.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val h = sin(dLat / 2) * sin(dLat / 2) +
            cos(lat1) * cos(lat2) * sin(dLon / 2) * sin(dLon / 2)
        return r * 2 * atan2(sqrt(h), sqrt(1 - h))
    }

    fun buildPaymentsCsv(): String {
        fun sanitize(value: String): String {
            val trimmed = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
                "'$value"
            } else value
            return "\"${trimmed.replace("\"", "\"\"")}\""
        }
        val headers = listOf("ID", "Trabajo ID", "Servicio", "Método", "Estado", "Bruto (PEN)", "Comisión (PEN)", "Neto Profesional (PEN)", "Referencia", "Fecha")
        val sb = StringBuilder("\uFEFF")
        sb.append(headers.joinToString(",") { sanitize(it) }).append("\r\n")
        payments.forEach { p ->
            val row = listOf(
                p.id,
                p.jobId,
                p.jobTitle,
                p.method.uppercase(),
                p.status,
                "%.2f".format(Locale.US, p.grossAmount),
                "%.2f".format(Locale.US, p.platformFee),
                "%.2f".format(Locale.US, p.netPayout),
                p.referenceCode,
                p.createdAt
            )
            sb.append(row.joinToString(",") { sanitize(it) }).append("\r\n")
        }
        return sb.toString()
    }

    fun exportBackupJson(): String {
        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", nowDate())
        root.put("selectedCity", selectedCity)
        root.put("compareIds", JSONArray(compareIds))
        root.put("jobs", JSONArray().apply { jobs.forEach { put(jobToJson(it)) } })
        root.put("payments", JSONArray().apply { payments.forEach { put(paymentToJson(it)) } })
        return root.toString(2)
    }

    fun restoreBackupJson(rawJson: String): Result<String> {
        return runCatching {
            val root = JSONObject(rawJson)
            val city = root.optString("selectedCity", "Cusco, Perú").ifBlank { "Cusco, Perú" }
            val loadedProviders = defaultProviders()
            val jobsArr = root.optJSONArray("jobs") ?: throw IllegalArgumentException("JSON inválido: falta lista de trabajos.")
            val loadedJobs = (0 until jobsArr.length()).map { i ->
                jsonToJob(jobsArr.getJSONObject(i), loadedProviders)
            }
            val payArr = root.optJSONArray("payments") ?: JSONArray()
            val loadedPayments = (0 until payArr.length()).map { i ->
                jsonToPayment(payArr.getJSONObject(i))
            }
            val cmpArr = root.optJSONArray("compareIds") ?: JSONArray()
            val loadedCompare = (0 until cmpArr.length()).map { cmpArr.getString(it) }.take(3)

            selectedCity = city
            providers = loadedProviders
            jobs = loadedJobs
            payments = loadedPayments
            compareIds = loadedCompare
            activeJobId = loadedJobs.firstOrNull()?.id
            persist()
            "Respaldo restaurado: ${loadedJobs.size} trabajos y ${loadedPayments.size} pagos."
        }
    }

    private fun updateJob(jobId: String, transform: (MarketplaceJob) -> MarketplaceJob) {
        jobs = jobs.map { if (it.id == jobId) transform(it) else it }
        persist()
    }

    private fun persist() {
        val ctx = appContext ?: return
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STATE_JSON, exportBackupJson())
            .apply()
    }

    private fun generatePin(): String = (1000..9999).random().toString()
    private fun nowTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    private fun nowDate(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun defaultChecklistForCategory(category: String): List<JobChecklistItem> {
        val labels = when {
            category.contains("Electr", ignoreCase = true) ->
                listOf("Inspección de tablero y voltaje", "Ejecución de instalación / cambio", "Prueba de seguridad y limpieza")
            category.contains("Plom", ignoreCase = true) ->
                listOf("Cierre y diagnóstico de fuga", "Reparación / sellado de tubería", "Prueba de presión sin goteos")
            category.contains("Jard", ignoreCase = true) ->
                listOf("Poda y retiro de maleza", "Cuidado de áreas verdes y riego", "Limpieza de hojas y residuos")
            else ->
                listOf("Medición y revisión inicial", "Ajuste, fijación o montaje", "Revisión de acabado final")
        }
        return labels.mapIndexed { idx, l -> JobChecklistItem("ck-${System.currentTimeMillis()}-$idx", l, false) }
    }

    private fun defaultProviders(): List<MarketplaceProvider> = listOf(
        MarketplaceProvider(
            id = "pro-1",
            name = "Carlos Mendoza",
            trade = "Electricista Certificado",
            rating = 4.9,
            reviewCount = 124,
            completedJobs = 248,
            satisfactionPct = 98,
            experienceYears = 6,
            distanceKm = 1.2,
            etaMinutes = 12,
            verified = true,
            city = "Cusco, Perú",
            district = "Wanchaq",
            bio = "Especialista en tableros eléctricos, llaves térmicas, puesta a tierra e iluminación LED residencial.",
            coordinates = GeoPoint(-13.5278, -71.9585)
        ),
        MarketplaceProvider(
            id = "pro-2",
            name = "Luis Quispe",
            trade = "Plomero & Gasfitero",
            rating = 4.8,
            reviewCount = 96,
            completedJobs = 186,
            satisfactionPct = 97,
            experienceYears = 5,
            distanceKm = 2.1,
            etaMinutes = 16,
            verified = true,
            city = "Cusco, Perú",
            district = "San Blas",
            bio = "Detección de fugas, cambio de grifería, termas solares y mantenimiento de tuberías en Cusco.",
            coordinates = GeoPoint(-13.5152, -71.9742)
        ),
        MarketplaceProvider(
            id = "pro-3",
            name = "María Flores",
            trade = "Técnica Multiusos & Acabados",
            rating = 5.0,
            reviewCount = 78,
            completedJobs = 142,
            satisfactionPct = 99,
            experienceYears = 7,
            distanceKm = 2.8,
            etaMinutes = 19,
            verified = true,
            city = "Cusco, Perú",
            district = "Cusco Centro",
            bio = "Puesta a punto de departamentos Airbnb, carpintería fina, cerraduras, cortinas y pintura.",
            coordinates = GeoPoint(-13.5167, -71.9788)
        ),
        MarketplaceProvider(
            id = "pro-4",
            name = "Jorge Paredes",
            trade = "Especialista Eléctrico Lima",
            rating = 4.9,
            reviewCount = 112,
            completedJobs = 215,
            satisfactionPct = 98,
            experienceYears = 8,
            distanceKm = 1.8,
            etaMinutes = 15,
            verified = true,
            city = "Lima, Perú",
            district = "Miraflores",
            bio = "Atención rápida en Miraflores, San Isidro y Barranco para tableros, luminarias y aire acondicionado.",
            coordinates = GeoPoint(-12.1191, -77.0282)
        )
    )

    private fun defaultJobs(pros: List<MarketplaceProvider>): List<MarketplaceJob> = listOf(
        MarketplaceJob(
            id = "WN-48215",
            title = "Revisión de tablero eléctrico — Wanchaq",
            description = "Revisar dos tomacorrientes en la cocina e instalar luminaria LED en el comedor.",
            category = "Electricidad",
            price = 120.0,
            city = "Cusco, Perú",
            district = "Wanchaq",
            addressLine = "Av. de la Cultura 742, Wanchaq",
            status = "searching",
            paymentMethod = "yape",
            safetyPin = "4821",
            createdAt = "09:40",
            destination = GeoPoint(-13.5278, -71.9585),
            providerStart = GeoPoint(-13.5390, -71.9702),
            quotes = listOf(
                JobQuote("qt-init-1", "pro-1", "Carlos Mendoza", "Electricista Certificado", 4.9, 124, true, 115.0, "12 min", "Disponible ahora en Wanchaq. Incluye prueba de carga."),
                JobQuote("qt-init-2", "pro-3", "María Flores", "Técnica Multiusos & Acabados", 5.0, 78, true, 125.0, "18 min", "Incluye revisión de llaves térmicas y acabado limpio.")
            ),
            checklist = listOf(
                JobChecklistItem("ck-48215-1", "Medición de carga en tablero", false),
                JobChecklistItem("ck-48215-2", "Cambio de tomacorrientes en cocina", false),
                JobChecklistItem("ck-48215-3", "Prueba de seguridad y limpieza", false)
            ),
            activityLog = listOf(
                JobActivityEvent("ev-init-1", "Solicitud publicada en Wanchaq", "09:40", ActivityKind.CREATED),
                JobActivityEvent("ev-init-2", "2 profesionales enviaron cotización", "09:43", ActivityKind.QUOTE)
            )
        ),
        MarketplaceJob(
            id = "WN-48190",
            title = "Reparación de fuga en baño — San Blas",
            description = "Goteo constante debajo del lavadero y ajuste de llave de paso principal.",
            category = "Plomería",
            price = 110.0,
            city = "Cusco, Perú",
            district = "San Blas",
            addressLine = "Cuesta San Blas 118, Cusco",
            status = "en_route",
            paymentMethod = "plin",
            safetyPin = "7394",
            createdAt = "10:15",
            destination = GeoPoint(-13.5152, -71.9742),
            providerStart = GeoPoint(-13.5265, -71.9840),
            activeProvider = pros[1],
            extraItems = listOf(
                ExtraCostItem("ex-init-1", "Sifón cromado 1¼\"", 1, 28.0, ExtraItemStatus.PENDING)
            ),
            checklist = listOf(
                JobChecklistItem("ck-48190-1", "Cierre y diagnóstico de fuga", true),
                JobChecklistItem("ck-48190-2", "Sellado e instalación de empaquetaduras", false),
                JobChecklistItem("ck-48190-3", "Prueba de presión sin goteos", false)
            ),
            activityLog = listOf(
                JobActivityEvent("ev-190-1", "Solicitud publicada en San Blas", "10:15", ActivityKind.CREATED),
                JobActivityEvent("ev-190-2", "Luis Quispe confirmado (S/ 110)", "10:19", ActivityKind.STATUS),
                JobActivityEvent("ev-190-3", "Profesional en camino al domicilio", "10:25", ActivityKind.STATUS),
                JobActivityEvent("ev-190-4", "Extra pendiente: Sifón cromado 1¼\"", "10:28", ActivityKind.EXTRA)
            )
        ),
        MarketplaceJob(
            id = "WN-48102",
            title = "Instalación de llave térmica y LED",
            description = "Cambio de llave térmica y revisión de puesta a tierra en departamento de 3 ambientes.",
            category = "Electricidad",
            price = 180.0,
            city = "Cusco, Perú",
            district = "Wanchaq",
            addressLine = "Av. Pardo 520, Cusco",
            status = "completed",
            paymentMethod = "yape",
            paymentRef = "YP-948210",
            paymentRecorded = true,
            safetyPin = "6150",
            pinVerified = true,
            createdAt = "Ayer",
            destination = GeoPoint(-13.5240, -71.9640),
            providerStart = GeoPoint(-13.5290, -71.9585),
            activeProvider = pros[0],
            checklist = listOf(
                JobChecklistItem("ck-102-1", "Diagnóstico de tablero eléctrico", true),
                JobChecklistItem("ck-102-2", "Instalación de llave térmica nueva", true),
                JobChecklistItem("ck-102-3", "Prueba de carga y puesta a tierra", true)
            ),
            customerSignature = JobSignature(
                signerName = "Lucía Paredes",
                strokes = listOf(
                    listOf(
                        SignaturePoint(36f, 92f), SignaturePoint(82f, 54f),
                        SignaturePoint(130f, 88f), SignaturePoint(188f, 44f),
                        SignaturePoint(242f, 78f), SignaturePoint(310f, 60f)
                    )
                ),
                signedAt = "16:28"
            ),
            activityLog = listOf(
                JobActivityEvent("ev-102-1", "Solicitud publicada", "14:05", ActivityKind.CREATED),
                JobActivityEvent("ev-102-2", "PIN 6150 verificado al llegar", "14:32", ActivityKind.PIN),
                JobActivityEvent("ev-102-3", "Conformidad firmada por Lucía Paredes", "16:28", ActivityKind.SIGNATURE),
                JobActivityEvent("ev-102-4", "Pago registrado (YAPE · YP-948210)", "16:30", ActivityKind.PAYMENT)
            )
        )
    )

    private fun defaultPayments(): List<MarketplacePayment> = listOf(
        MarketplacePayment("pay-301", "WN-48102", "Instalación de llave térmica y LED", "yape", "approved", 180.0, 18.0, 162.0, "YP-948210", "2026-12-24"),
        MarketplacePayment("pay-302", "WN-48044", "Reparación de fuga en baño principal", "plin", "approved", 120.0, 12.0, 108.0, "PL-302941", "2026-12-23"),
        MarketplacePayment("pay-303", "WN-47991", "Puesta a punto Airbnb San Blas", "cash", "cash_confirmed", 135.0, 13.5, 121.5, "EF-784120", "2026-12-21")
    )

    private fun jobToJson(j: MarketplaceJob): JSONObject = JSONObject().apply {
        put("id", j.id)
        put("title", j.title)
        put("description", j.description)
        put("category", j.category)
        put("price", j.price)
        put("city", j.city)
        put("district", j.district)
        put("addressLine", j.addressLine)
        put("status", j.status)
        put("paymentMethod", j.paymentMethod)
        put("paymentRef", j.paymentRef)
        put("paymentRecorded", j.paymentRecorded)
        put("safetyPin", j.safetyPin)
        put("pinVerified", j.pinVerified)
        put("createdAt", j.createdAt)
        put("destLat", j.destination.latitude)
        put("destLon", j.destination.longitude)
        put("startLat", j.providerStart.latitude)
        put("startLon", j.providerStart.longitude)
        put("activeProviderId", j.activeProvider?.id ?: JSONObject.NULL)
        put("quotes", JSONArray().apply {
            j.quotes.forEach { q ->
                put(JSONObject().apply {
                    put("id", q.id); put("providerId", q.providerId); put("providerName", q.providerName)
                    put("trade", q.trade); put("rating", q.rating); put("reviewCount", q.reviewCount)
                    put("verified", q.verified); put("price", q.price); put("eta", q.eta)
                    put("note", q.note); put("status", q.status.name)
                })
            }
        })
        put("extraItems", JSONArray().apply {
            j.extraItems.forEach { ex ->
                put(JSONObject().apply {
                    put("id", ex.id); put("label", ex.label); put("qty", ex.qty)
                    put("unitPrice", ex.unitPrice); put("status", ex.status.name)
                })
            }
        })
        put("checklist", JSONArray().apply {
            j.checklist.forEach { c ->
                put(JSONObject().apply { put("id", c.id); put("label", c.label); put("done", c.done) })
            }
        })
        put("completionPhotos", JSONArray(j.completionPhotos))
        j.customerSignature?.let { sig ->
            put("signature", JSONObject().apply {
                put("signerName", sig.signerName)
                put("signedAt", sig.signedAt)
                put("strokes", JSONArray().apply {
                    sig.strokes.forEach { stroke ->
                        put(JSONArray().apply {
                            stroke.forEach { pt -> put(JSONObject().put("x", pt.x.toDouble()).put("y", pt.y.toDouble())) }
                        })
                    }
                })
            })
        }
        put("activityLog", JSONArray().apply {
            j.activityLog.forEach { ev ->
                put(JSONObject().apply {
                    put("id", ev.id); put("label", ev.label); put("timestamp", ev.timestamp); put("kind", ev.kind.name)
                })
            }
        })
    }

    private fun jsonToJob(o: JSONObject, pros: List<MarketplaceProvider>): MarketplaceJob {
        val activeId = o.optString("activeProviderId").takeIf { it.isNotBlank() && it != "null" }
        val activePro = activeId?.let { id -> pros.firstOrNull { it.id == id } }
        val quotesArr = o.optJSONArray("quotes") ?: JSONArray()
        val quotes = (0 until quotesArr.length()).map { i ->
            val q = quotesArr.getJSONObject(i)
            JobQuote(
                q.getString("id"), q.getString("providerId"), q.getString("providerName"),
                q.optString("trade"), q.optDouble("rating", 4.8), q.optInt("reviewCount", 50),
                q.optBoolean("verified", true), q.getDouble("price"), q.optString("eta", "15 min"),
                q.optString("note"), runCatching { QuoteStatus.valueOf(q.optString("status", "PENDING")) }.getOrDefault(QuoteStatus.PENDING)
            )
        }
        val exArr = o.optJSONArray("extraItems") ?: JSONArray()
        val extras = (0 until exArr.length()).map { i ->
            val ex = exArr.getJSONObject(i)
            ExtraCostItem(
                ex.getString("id"), ex.getString("label"), ex.optInt("qty", 1),
                ex.optDouble("unitPrice", 0.0),
                runCatching { ExtraItemStatus.valueOf(ex.optString("status", "PENDING")) }.getOrDefault(ExtraItemStatus.PENDING)
            )
        }
        val ckArr = o.optJSONArray("checklist") ?: JSONArray()
        val checklist = (0 until ckArr.length()).map { i ->
            val c = ckArr.getJSONObject(i)
            JobChecklistItem(c.getString("id"), c.getString("label"), c.optBoolean("done", false))
        }
        val phArr = o.optJSONArray("completionPhotos") ?: JSONArray()
        val photos = (0 until phArr.length()).map { phArr.getString(it) }
        val sigObj = o.optJSONObject("signature")
        val signature = sigObj?.let { s ->
            val strokesArr = s.optJSONArray("strokes") ?: JSONArray()
            val strokes = (0 until strokesArr.length()).map { si ->
                val pts = strokesArr.getJSONArray(si)
                (0 until pts.length()).map { pi ->
                    val pt = pts.getJSONObject(pi)
                    SignaturePoint(pt.getDouble("x").toFloat(), pt.getDouble("y").toFloat())
                }
            }
            JobSignature(s.optString("signerName", "Cliente"), strokes, s.optString("signedAt", ""))
        }
        val evArr = o.optJSONArray("activityLog") ?: JSONArray()
        val events = (0 until evArr.length()).map { i ->
            val ev = evArr.getJSONObject(i)
            JobActivityEvent(
                ev.getString("id"), ev.getString("label"), ev.optString("timestamp", ""),
                runCatching { ActivityKind.valueOf(ev.optString("kind", "CREATED")) }.getOrDefault(ActivityKind.CREATED)
            )
        }
        return MarketplaceJob(
            id = o.getString("id"),
            title = o.getString("title"),
            description = o.optString("description"),
            category = o.optString("category", "Servicios"),
            price = o.optDouble("price", 100.0),
            city = o.optString("city", "Cusco, Perú"),
            district = o.optString("district", "Cusco Centro"),
            addressLine = o.optString("addressLine", ""),
            status = o.optString("status", "searching"),
            paymentMethod = o.optString("paymentMethod", "cash"),
            paymentRef = o.optString("paymentRef", ""),
            paymentRecorded = o.optBoolean("paymentRecorded", false),
            safetyPin = o.optString("safetyPin", "4821"),
            pinVerified = o.optBoolean("pinVerified", false),
            createdAt = o.optString("createdAt", ""),
            destination = GeoPoint(o.optDouble("destLat", CUSCO_CENTER.latitude), o.optDouble("destLon", CUSCO_CENTER.longitude)),
            providerStart = GeoPoint(o.optDouble("startLat", CUSCO_CENTER.latitude - 0.01), o.optDouble("startLon", CUSCO_CENTER.longitude - 0.01)),
            activeProvider = activePro,
            quotes = quotes,
            extraItems = extras,
            checklist = checklist,
            completionPhotos = photos,
            customerSignature = signature,
            activityLog = events
        )
    }

    private fun paymentToJson(p: MarketplacePayment): JSONObject = JSONObject().apply {
        put("id", p.id); put("jobId", p.jobId); put("jobTitle", p.jobTitle)
        put("method", p.method); put("status", p.status); put("grossAmount", p.grossAmount)
        put("platformFee", p.platformFee); put("netPayout", p.netPayout)
        put("referenceCode", p.referenceCode); put("createdAt", p.createdAt)
    }

    private fun jsonToPayment(o: JSONObject): MarketplacePayment = MarketplacePayment(
        id = o.getString("id"),
        jobId = o.getString("jobId"),
        jobTitle = o.optString("jobTitle"),
        method = o.optString("method", "cash"),
        status = o.optString("status", "approved"),
        grossAmount = o.optDouble("grossAmount", 0.0),
        platformFee = o.optDouble("platformFee", 0.0),
        netPayout = o.optDouble("netPayout", 0.0),
        referenceCode = o.optString("referenceCode"),
        createdAt = o.optString("createdAt")
    )
}
