package app.notekea.core.appearance.domain

internal object AppearanceWords {
    private val SEPARATORS = charArrayOf(' ', '_', '-')

    fun of(text: String): List<String> = text.lowercase().split(*SEPARATORS)
}
