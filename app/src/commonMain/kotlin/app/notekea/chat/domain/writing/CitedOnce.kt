package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.FenceTracker

/**
 * A note written from one other note cites it once, under its text: `[[Arepas]]` after every line of a recipe written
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

        val trailing = trailingOf(name = name)
        val fences = FenceTracker()

        val lines = text.lines().map { line ->
            val isCode = fences.read(text = line)
            val cut = trailing.replace(input = line, replacement = "")

            // What is left must still say something: "- [[Arepas]]" and "Source: [[Arepas]]" keep their link.
            val said = cut.replace(regex = MARK, replacement = "")
            val isSaid = said.any { it.isLetterOrDigit() } && !said.trimEnd().endsWith(suffix = ":")
            if (isCode || !isSaid) line else cut
        }

        val isCut = lines != text.lines()
        if (!isCut) return text

        return lines.joinToString(separator = "\n").trimEnd() + "\n\n[[$name]]"
    }

    // A list's or a quote's mark at a line's start.
    private val MARK = Regex(pattern = "^\\s*(?:[-*+>]|\\d+[.)])\\s*")

    // A link to [name] at the end of a line, or before its last mark, in any case, with or without its folder (an
    // embed, ![[…]], has no space before its brackets).
    private fun trailingOf(name: String): Regex = Regex(
        pattern = "[ \\t]+\\[\\[(?:[^\\]|]*/)?${Regex.escape(literal = name)}(?:\\|[^\\]]*)?]]" +
            "(?=[.;,]?[ \\t]*$)",
        option = RegexOption.IGNORE_CASE
    )
}
