package app.notekea.core.preferences.domain

/** The language of Notekea's own words; [SYSTEM] follows the computer. */
enum class AppLanguage(val id: String) {
    SYSTEM("system"),
    ENGLISH("en"),
    SPANISH("es");

    companion object {
        fun fromId(id: String?): AppLanguage = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}
