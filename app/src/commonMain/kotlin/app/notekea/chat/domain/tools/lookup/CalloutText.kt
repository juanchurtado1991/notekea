package app.notekea.chat.domain.tools.lookup

import app.notekea.core.domain.markdown.CalloutParser
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * A note's callouts as the model reads them: "> [!warning] Waiting" over "> Nothing starts…" becomes "Waiting: Nothing
 * starts…", a line of prose, since a model reads past the marks and says only the status a callout waits on.
 */
internal object CalloutText {
    private val parser = CalloutParser()

    /** [text] with each callout written as its title, a colon and its lines; other lines as they are. */
    fun plain(text: String): String {
        val lines = text.lines()
        val written = mutableListOf<String>()
        var index = 0

        while (index < lines.size) {
            val head = headOf(line = lines[index])

            if (head == null) {
                written += lines[index]
                index++
                continue
            }

            val body = mutableListOf<String>()
            index++

            while (isQuoted(lines = lines, index = index)) {
                val marks = LineMarks.of(line = lines[index])
                body += lines[index].substring(startIndex = marks.blockStart).trim()
                index++
            }

            written += lineOf(title = head, body = body)
        }

        return written.joinToString(separator = "\n")
    }

    // The title a callout's first line shows ([CalloutParser]: its kind, capitalized, when it has none); null when
    // the line opens no callout.
    private fun headOf(line: String): String? {
        if (!LineMarks.of(line = line).isCallout) return null
        val quote = MarkdownSyntax.QUOTE_PREFIX.find(input = line)?.value.orEmpty()
        return parser.header(line = line.substring(startIndex = quote.length))?.title
    }

    private fun isQuoted(lines: List<String>, index: Int): Boolean =
        index < lines.size && LineMarks.of(line = lines[index]).quoteDepth > 0

    // Its title, a colon and its lines.
    private fun lineOf(title: String, body: List<String>): String {
        val text = body
            .filter { it.isNotEmpty() }
            .joinToString(separator = " ")

        return "$title: $text".trimEnd()
    }
}
