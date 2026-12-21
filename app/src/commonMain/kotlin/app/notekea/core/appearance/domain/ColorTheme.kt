package app.notekea.core.appearance.domain

/**
 * The app's color themes: [SKY], the one the app starts with, and six more (`docs/history.md`, "Premium themes"). [id]
 * is how the choice is kept between runs, so renaming a theme never loses it (Harbor was Workspace Blue).
 */
enum class ColorTheme(val id: String) {
    SKY(id = "sky"),
    HARBOR(id = "workspace_blue"),
    PAPER(id = "paper"),
    GRAPHITE(id = "graphite"),
    CANVAS(id = "canvas"),
    SEPIA(id = "sepia"),
    FOREST(id = "forest");

    companion object {
        /** The theme of those who have not chosen one. */
        val DEFAULT = SKY

        /** The theme a person names ("harbor", "the sky theme"), as the chat passes it; null for none. */
        fun named(words: String): ColorTheme? {
            val named = AppearanceWords.of(text = words)

            return entries.firstOrNull {
                it.name.lowercase() in named
            }
        }

        /** The theme kept as [id], or [DEFAULT] when there is none or it is gone. */
        fun fromId(id: String?): ColorTheme = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
