package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * A note written from one other note cites it once, under its text: `[[Arepas]]` after every line of a recipe written
 * from it is noise. Written from several, each point keeps its own.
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

        val fences = FenceTracker()

        val lines = text.lines().map { line ->
            val isCode = fences.read(text = line)
            val cut = withoutTrailing(line = line, name = name)

            // What is left must still say something: "- [[Arepas]]" and "Source: [[Arepas]]" keep their link.
            val said = LineMarks.of(line = cut).text
            val isSaid = said.any { it.isLetterOrDigit() } && !said.trimEnd().endsWith(suffix = ":")
            if (isCode || !isSaid) line else cut
        }

        val isCut = lines != text.lines()
        if (!isCut) return text

        return lines.joinToString(separator = "\n").trimEnd() + "\n\n[[$name]]"
    }

    // [line] without a link to [name] at its end, or before its last mark, in any case, with or without its folder;
    // an embed (![[…]]) stays.
    private fun withoutTrailing(line: String, name: String): String {
        val link = MarkdownPatterns.WIKI_LINK.findAll(input = line).lastOrNull() ?: return line
        val target = link.groupValues[MarkdownPatterns.TARGET_GROUP]
        val before = line.substring(startIndex = 0, endIndex = link.range.first)
        val after = line.substring(startIndex = link.range.last + 1)

        val isName = target.equals(other = name, ignoreCase = true) ||
            target.endsWith(suffix = "/$name", ignoreCase = true)

        val isTrailing =
            link.groupValues[MarkdownPatterns.EMBED_GROUP].isEmpty() &&
                isName &&
                before.lastOrNull()?.let { it == ' ' || it == '\t' } == true &&
                ENDING.matches(input = after)

        return if (isTrailing) before.trimEnd(' ', '\t') + after else line
    }

    // What may follow a trailing link: a stop and spaces.
    private val ENDING = Regex(pattern = "[.;,]?[ \\t]*")
}
