package app.notekea.core.preferences.domain

enum class AppLanguage(val id: String) {
    SYSTEM("system"),
    ENGLISH("en"),
    SPANISH("es");

    companion object {
        fun fromId(id: String?): AppLanguage = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}
