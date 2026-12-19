package app.notekea.chat.domain.tools.change

/**
 * A change's text as the proposal lists it to the model, cut at a word and said to be cut: cut mid-word ("trim ba"),
 * the 12B at 4 bits took it for its own text cut off and appended the rest, fragment by fragment (suite3 web 5, batch
 * 17t, 2026-12-13).
 */
internal object ShownText {
    /** [text] whole when it fits [max], else its words that fit and how long it is in all. */
    fun of(text: String, max: Int): String {
        if (text.length <= max) return text

        val cut = text
            .take(n = max)
            .substringBeforeLast(delimiter = ' ')
            .trimEnd()
            .ifBlank { text.take(n = max) }

        return "$cut… (${text.length} characters in all, kept whole)"
    }
}
