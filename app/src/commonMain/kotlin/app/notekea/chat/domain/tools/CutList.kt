package app.notekea.chat.domain.tools

/** A list a tool gives the model cut at its first items, how many it leaves out said, so they are not taken for all. */
internal object CutList {
    fun inLine(items: List<String>, most: Int): String = of(items, most, ", ", ", and ", " more")

    fun inLines(items: List<String>, most: Int): String = of(items, most, "\n", "\n(and ", " more)")

    private fun of(
        items: List<String>,
        most: Int,
        separator: String,
        before: String,
        after: String
    ): String {
        val left = items.size - most
        val more = if (left > 0) before + left + after else ""
        return items.take(most).joinToString(separator) + more
    }
}
