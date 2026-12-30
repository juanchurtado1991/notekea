package app.notekea.core.appearance.domain

enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun named(words: String): ThemeMode? {
            val named = AppearanceWords.of(words)

            return entries.firstOrNull {
                it.id in named
            }
        }

        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}
