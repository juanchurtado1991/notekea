package app.notekea.chat.domain.understand

/** A long text by its start and its end, where words that ask something of it may stand. */
internal object TextEnds {
    private const val MOST = 300

    fun of(text: String): String {
        if (text.length <= MOST * 2) return text
        return "${text.take(MOST)}\n…\n${text.takeLast(MOST)}"
    }
}
