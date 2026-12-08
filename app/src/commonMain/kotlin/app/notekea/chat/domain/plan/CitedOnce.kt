package app.notekea.chat.domain.plan

/**
 * A note written from one other note cites it once, under its text: "[[Arepas]]" after every line of a recipe written
 * from it was noise (dogfood 2026-12-07, the user suite of 2026-12-08). Written from several, each point keeps its own.
 */
internal object CitedOnce {
    /** [text] with the one note of [cited] linked once at its end; as it is when it cites several or a page. */
    fun of(text: String, cited: List<String>): String {
        val name = cited
            .singleOrNull()
            ?.removeSurrounding(prefix = "[[", suffix = "]]")
            ?.takeIf {
                it != cited.single()
            }
            ?: return text

        // A link to it that ends a point: at a line's end or before its last mark, with or without its folder.
        val trailing = Regex(
            pattern = " ?\\[\\[(?:[^\\]|]*/)?${Regex.escape(literal = name)}(?:\\|[^\\]]*)?]](?=[.;,]?[ \\t]*$)",
            option = RegexOption.MULTILINE
        )

        if (!trailing.containsMatchIn(input = text)) return text

        val bare = trailing.replace(input = text, replacement = "").trimEnd()
        return "$bare\n\n[[$name]]"
    }
}
