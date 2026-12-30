package app.notekea.feature.chat.domain.understand

internal object TextEnds {
    private const val MOST = 300

    fun of(text: String): String {
        if (text.length <= MOST * 2) return text
        return "${text.take(MOST)}\n…\n${text.takeLast(MOST)}"
    }
}
