package app.notekea.feature.chat.domain.writing

import app.notekea.core.common.markdown.TableRow

/** What is whole of a text cut anywhere: up to the end of its last sentence, line or row of a table. */
internal object WholeText {
    fun of(cut: String): String {
        val text = cut.trim()
        val lines = text.substringBeforeLast('\n', "")
        val last = text.substringAfterLast('\n')

        // The number of an item ends as a sentence does.
        val whole = GoneLines.SENTENCE_END
            .findAll(last)
            .lastOrNull()
            ?.let { last.take(it.range.first) }
            ?.takeIf { said -> !TableRow.isCut(last) && said.any { it.isLetter() } }

        return listOfNotNull(lines.ifEmpty { null }, whole).joinToString("\n").trimEnd().ifEmpty { text }
    }
}
