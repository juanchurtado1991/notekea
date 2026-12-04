package app.notekea.core.appearance.domain

/**
 * The app's color themes: [WORKSPACE_BLUE], the one the app starts with, and six picked by the developer on 2026-12-04
 * (`docs/premium-themes.md`). [id] is how the choice is kept between runs, so renaming a theme never loses it.
 */
enum class ColorTheme(val id: String) {
    WORKSPACE_BLUE(id = "workspace_blue"),
    PAPER(id = "paper"),
    GRAPHITE(id = "graphite"),
    SKY(id = "sky"),
    CANVAS(id = "canvas"),
    SEPIA(id = "sepia"),
    FOREST(id = "forest");

    companion object {
        /** The theme of those who have not chosen one. */
        val DEFAULT = WORKSPACE_BLUE

        /** The theme kept as [id], or [DEFAULT] when there is none or it is gone. */
        fun fromId(id: String?): ColorTheme = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}
