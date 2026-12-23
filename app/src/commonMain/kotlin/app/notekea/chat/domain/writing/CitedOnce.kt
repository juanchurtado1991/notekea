package app.notekea.chat.domain.writing

import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownPatterns
import app.notekea.core.notes.domain.nameKeyOf

/**
 * A note written from one other note cites it once, under its text; written from several, each point keeps its own
 * citation.
 */
internal object CitedOnce {
    /** [text] with the one note of [cited] linked once at its end; as it is when it cites several or a page. */
    fun of(text: String, cited: List<String>): String {
        val name = cited
            .singleOrNull()
            ?.let { MarkdownPatterns.targetOf(it) }
            ?.takeIf {
                it != cited.single()
            }
            ?: return text

        val fences = FenceTracker()

        val lines = text.lines().map { line ->
            val isCode = fences.read(line)
            val cut = withoutTrailing(line, name)

            // What is left must still say something: "- [[Arepas]]" and "Source: [[Arepas]]" keep their link.
            val said = LineMarks.of(cut).text
            val isSaid = said.any { it.isLetterOrDigit() } && !said.trimEnd().endsWith(":")
            if (isCode || !isSaid) line else cut
        }

        val isCut = lines != text.lines()
        if (!isCut) return text

        return lines.joinToString(separator = "\n").trimEnd() + "\n\n[[$name]]"
    }

    // [line] without a link to [name] at its end, or before its last mark, by [nameKeyOf], either with or without its
    // folder; an embed (![[…]]) stays.
    private fun withoutTrailing(line: String, name: String): String {
        val link = MarkdownPatterns.WIKI_LINK.findAll(line).lastOrNull() ?: return line
        val target = link.groupValues[MarkdownPatterns.TARGET_GROUP]
        val before = line.substring(0, link.range.first)
        val after = line.substring(link.range.last + 1)

        val written = nameKeyOf("/$target")
        val cited = nameKeyOf("/$name")
        val isName = written.endsWith(cited) || cited.endsWith(written)

        val isTrailing =
            link.groupValues[MarkdownPatterns.EMBED_GROUP].isEmpty() &&
                isName &&
                before.lastOrNull()?.let { it == ' ' || it == '\t' } == true &&
                ENDING.matches(after)

        return if (isTrailing) before.trimEnd(' ', '\t') + after else line
    }

    // What may follow a trailing link: a stop and spaces.
    private val ENDING = Regex("[.;,]?[ \\t]*")
}
