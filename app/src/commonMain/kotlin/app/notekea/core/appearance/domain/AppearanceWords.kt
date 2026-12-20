package app.notekea.core.appearance.domain

/** How a theme or a mode is named in words: "Forest", "dark mode", "workspace_blue" read word by word. */
internal object AppearanceWords {
    private val SEPARATORS = charArrayOf(' ', '_', '-')

    /** The words of [text], in lower case. */
    fun of(text: String): List<String> = text.lowercase().split(*SEPARATORS)
}
