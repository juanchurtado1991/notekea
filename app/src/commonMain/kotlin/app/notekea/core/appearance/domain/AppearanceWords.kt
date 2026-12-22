package app.notekea.core.appearance.domain

/** How a theme or a mode is named in words: "Forest", "dark mode", "workspace_blue" read word by word. */
internal object AppearanceWords {
    private val SEPARATORS = charArrayOf(' ', '_', '-')

    fun of(text: String): List<String> = text.lowercase().split(*SEPARATORS)
}
