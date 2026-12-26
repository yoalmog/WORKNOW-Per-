package com.worknow.peru.i18n

import androidx.compose.runtime.mutableStateOf

/**
 * App language state. Spanish (Peru) is the product default.
 * Screens should resolve visible copy through text(key) rather than hard-coded labels.
 */
enum class WorknowLanguage(val code: String, val displayName: String, val nativeName: String) {
    SPANISH("es", "Español", "Español"),
    ENGLISH("en", "English", "English"),
    HEBREW("he", "Hebrew", "עברית");

    companion object {
        fun fromCode(code: String?): WorknowLanguage =
            entries.firstOrNull { it.code == code } ?: SPANISH
    }
}

object WorknowI18n {
    val language = mutableStateOf(WorknowLanguage.SPANISH)

    private val copy = mapOf(
        "language" to mapOf("es" to "Idioma", "en" to "Language", "he" to "שפה"),
        "language_subtitle" to mapOf("es" to "Elige el idioma de la aplicación.", "en" to "Choose the app language.", "he" to "בחרו את שפת האפליקציה."),
        "appearance" to mapOf("es" to "APARIENCIA", "en" to "APPEARANCE", "he" to "מראה"),
        "appearance_subtitle" to mapOf("es" to "Adapta la aplicación a tu entorno.", "en" to "Make the app comfortable for you.", "he" to "התאם את האפליקציה להעדפותיך."),
        "account" to mapOf("es" to "TU CUENTA", "en" to "YOUR ACCOUNT", "he" to "החשבון שלך"),
        "account_subtitle" to mapOf("es" to "Accesos a las herramientas de tu cuenta.", "en" to "Shortcuts to your account tools.", "he" to "גישה לכלי החשבון שלך."),
        "dark_theme" to mapOf("es" to "Tema oscuro", "en" to "Dark theme", "he" to "ערכת נושא כהה"),
        "dark_on" to mapOf("es" to "La interfaz utiliza tonos oscuros", "en" to "The interface uses dark colors", "he" to "הממשק משתמש בצבעים כהים"),
        "dark_off" to mapOf("es" to "La interfaz utiliza tonos claros", "en" to "The interface uses light colors", "he" to "הממשק משתמש בצבעים בהירים"),
        "professional_profile" to mapOf("es" to "Perfil profesional", "en" to "Professional profile", "he" to "פרופיל מקצועי"),
        "profile_subtitle" to mapOf("es" to "Tu presentación y solicitud de proveedor", "en" to "Your profile and provider application", "he" to "הפרופיל ובקשת ההצטרפות שלך"),
        "notifications" to mapOf("es" to "Notificaciones", "en" to "Notifications", "he" to "התראות"),
        "notifications_subtitle" to mapOf("es" to "Consulta avisos y actividad reciente", "en" to "View alerts and recent activity", "he" to "צפה בהתראות ובפעילות האחרונה"),
        "payments" to mapOf("es" to "Pagos e historial", "en" to "Payments and history", "he" to "תשלומים והיסטוריה"),
        "payments_subtitle" to mapOf("es" to "Consulta el estado y los importes de tus pagos", "en" to "Review payment status and amounts", "he" to "בדוק את מצב התשלומים והסכומים"),
        "service_area" to mapOf("es" to "Área pública de servicio", "en" to "Public service area", "he" to "אזור שירות ציבורי"),
        "service_area_subtitle" to mapOf("es" to "Controla si tu zona aproximada aparece en el mapa", "en" to "Control whether your approximate area appears on the map", "he" to "שלוט בהצגת האזור המשוער שלך במפה"),
        "administration" to mapOf("es" to "ADMINISTRACIÓN", "en" to "ADMINISTRATION", "he" to "ניהול"),
        "admin_subtitle" to mapOf("es" to "Herramientas privadas para gestionar WORKNOW Perú.", "en" to "Private tools to manage WORKNOW Peru.", "he" to "כלים פרטיים לניהול WORKNOW פרו."),
        "admin_panel" to mapOf("es" to "Panel de administración", "en" to "Admin panel", "he" to "לוח ניהול"),
        "admin_panel_subtitle" to mapOf("es" to "Profesionales, solicitudes, verificaciones y disputas", "en" to "Providers, applications, verification and disputes", "he" to "בעלי מקצוע, בקשות, אימותים ומחלוקות"),
        "settings_title" to mapOf("es" to "Configuración", "en" to "Settings", "he" to "הגדרות"),
        "back" to mapOf("es" to "Volver", "en" to "Back", "he" to "חזרה"),
        "settings_intro_title" to mapOf("es" to "Todo a tu manera.", "en" to "Make it yours.", "he" to "הכול בדרך שלך."),
        "settings_intro_body" to mapOf("es" to "Personaliza cómo utilizas WORKNOW y administra tu espacio.", "en" to "Personalize your WORKNOW experience and account.", "he" to "התאם אישית את חוויית WORKNOW וניהול החשבון."),
        "preference_saved" to mapOf("es" to "Tu preferencia de tema e idioma se guarda en este dispositivo y se aplica al volver a abrir la aplicación.", "en" to "Your theme and language preferences are saved on this device and restored next time you open the app.", "he" to "העדפות השפה והמראה נשמרות במכשיר ונטענות בפתיחה הבאה."),
        "data_backup_section" to mapOf("es" to "DATOS Y RESPALDO", "en" to "DATA & BACKUP", "he" to "נתונים וגיבוי"),
        "export_csv" to mapOf("es" to "Exportar pagos (CSV)", "en" to "Export payments (CSV)", "he" to "ייצוא תשלומים (CSV)"),
        "export_json" to mapOf("es" to "Exportar respaldo (JSON)", "en" to "Export backup (JSON)", "he" to "ייצוא גיבוי (JSON)"),
        "restore_json" to mapOf("es" to "Restaurar desde JSON", "en" to "Restore from JSON", "he" to "שחזור מקובץ JSON"),
        "reset_local_data" to mapOf("es" to "Restablecer datos locales", "en" to "Reset local data", "he" to "איפוס נתונים מקומיים")
    )

    fun text(key: String): String =
        copy[key]?.get(language.value.code) ?: copy[key]?.get("es") ?: key
}
