package app.notekea.chat.domain.tools.lookup

import app.notekea.core.domain.markdown.CalloutParser
import app.notekea.core.domain.markdown.FenceTracker
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * A note's callouts written as prose ("Waiting: Nothing starts…"), since a model reads past the marks and gives only
 * the callout's title.
 */
internal object CalloutText {
    private val parser = CalloutParser()

    /** [text] with each callout written as its title, a colon and its lines; code and other lines as they are. */
    fun plain(text: String): String {
        val lines = text.lines()
        val fences = FenceTracker()
        val isCode = lines.map { fences.read(it) }
        val written = mutableListOf<String>()
        var index = 0

        while (index < lines.size) {
            val head = if (isCode[index]) null else headOf(lines[index])

            if (head == null) {
                written += lines[index]
                index++
                continue
            }

            val body = mutableListOf<String>()
            index++

            while (isQuoted(lines, index)) {
                val marks = LineMarks.of(lines[index])
                body += lines[index].substring(marks.blockStart).trim()
                index++
            }

            written += lineOf(head, body)
        }

        return written.joinToString("\n")
    }

    // The title a callout's first line shows ([CalloutParser]: its kind, capitalized, when it has none); null when
    // the line opens no callout.
    private fun headOf(line: String): String? {
        if (!LineMarks.of(line).isCallout) return null
        val quote = MarkdownSyntax.QUOTE_PREFIX
            .find(line)
            ?.value
            .orEmpty()
        return parser.header(line.substring(quote.length))?.title
    }

    private fun isQuoted(lines: List<String>, index: Int): Boolean =
        index < lines.size && LineMarks.of(line = lines[index]).quoteDepth > 0

    // Its title, a colon and its lines.
    private fun lineOf(title: String, body: List<String>): String {
        val text = body
            .filter { it.isNotEmpty() }
            .joinToString(" ")

        return "$title: $text".trimEnd()
    }
}
