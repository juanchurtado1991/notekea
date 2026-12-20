package app.notekea.core.appearance.domain

/** Whether the app is light or dark: as the operating system is ([SYSTEM]), or always one of them. */
enum class ThemeMode(val id: String) {
    SYSTEM(id = "system"),
    LIGHT(id = "light"),
    DARK(id = "dark");

    companion object {
        /** The mode a person names by its own word ("dark", "light mode"), as the chat passes it; null for none. */
        fun named(words: String): ThemeMode? {
            val named = AppearanceWords.of(text = words)

            return entries.firstOrNull {
                it.id in named
            }
        }

        /** The mode kept as [id], or [SYSTEM] when there is none or it is unknown. */
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}
