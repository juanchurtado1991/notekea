package app.notekea.feature.chat.domain.tools.change

internal object ShownText {
    fun of(text: String, max: Int): String {
        if (text.length <= max) return text

        val cut = text
            .take(n = max)
            .substringBeforeLast(delimiter = ' ')
            .trimEnd()
            .ifBlank { text.take(max) }

        return "$cut… (${text.length} characters in all, kept whole)"
    }
}
