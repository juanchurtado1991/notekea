package app.notekea.core.appearance.domain

/** [id] is what is persisted, so renaming a theme never loses the choice. */
enum class ColorTheme(val id: String) {
    SKY("sky"),
    HARBOR("workspace_blue"),
    PAPER("paper"),
    GRAPHITE("graphite"),
    CANVAS("canvas"),
    SEPIA("sepia"),
    FOREST("forest");

    companion object {
        val DEFAULT = SKY

        fun named(words: String): ColorTheme? {
            val named = AppearanceWords.of(words)

            return entries.firstOrNull {
                it.name.lowercase() in named
            }
        }

        fun fromId(id: String?): ColorTheme = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
