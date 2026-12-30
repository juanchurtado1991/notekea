package app.notekea.core.preferences.domain

enum class AppLanguage(val id: String) {
    SYSTEM("system"),
    ENGLISH("en"),
    SPANISH("es");

    companion object {
        /** The languages Notekea is translated to. */
        val TRANSLATED: List<AppLanguage> = entries - SYSTEM

        fun fromId(id: String?): AppLanguage = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}
