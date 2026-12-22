package app.notekea.core.appearance.domain

enum class ThemeMode(val id: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        /** The mode a person names ("dark", "light mode"); null for none. */
        fun named(words: String): ThemeMode? {
            val named = AppearanceWords.of(words)

            return entries.firstOrNull {
                it.id in named
            }
        }

        /** The mode kept as [id], or [SYSTEM] when there is none or it is unknown. */
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}
