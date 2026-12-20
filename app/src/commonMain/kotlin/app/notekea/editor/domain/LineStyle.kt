package app.notekea.editor.domain

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.markdown.ListLine
import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * A way to start a line in Markdown, which a toolbar button adds or removes: a heading of a level, a bulleted or
 * numbered list item, a checklist item or a quote. A list item style replaces another list marker on the line.
 */
sealed interface LineStyle {
    /** Whether [line] already starts this way. */
    fun matches(line: String): Boolean

    /** [line] starting this way, as item [number] of the lines changed together. */
    fun add(line: String, number: Int): String

    /** [line] without this start. */
    fun remove(line: String): String

    data class Heading(val level: Int) : LineStyle {
        override fun matches(line: String): Boolean = MarkdownSyntax.HEADING
            .find(input = line)
            ?.groupValues
            ?.get(index = 1)
            ?.length == level

        override fun add(
            line: String,
            number: Int
        ): String = MarkdownSyntax.HEADING_MARK.repeat(n = level) + StringPatterns.SPACE +
            remove(line = line)

        override fun remove(line: String): String = MarkdownSyntax.HEADING
            .find(input = line)
            ?.groups
            ?.get(index = 2)
            ?.let { line.substring(startIndex = it.range.first) }
            ?: line
    }

    data object Bullet : LineStyle {
        override fun matches(line: String): Boolean = ListLine.of(line = line).let {
            it.isItem &&
                it.number == null &&
                !it.isTask
        }

        override fun add(
            line: String,
            number: Int
        ): String = listItem(line = line, marker = MarkdownSyntax.BULLET)

        override fun remove(line: String): String = withoutListMarker(line = line)
    }

    data object Numbered : LineStyle {
        override fun matches(line: String): Boolean = ListLine.of(line = line).number != null

        override fun add(line: String, number: Int): String = listItem(
            line = line,
            marker =
            number.toString() + MarkdownSyntax.NUMBER_DELIMITER + StringPatterns.SPACE
        )

        override fun remove(line: String): String = withoutListMarker(line = line)
    }

    data object Checklist : LineStyle {
        override fun matches(line: String): Boolean = ListLine.of(line = line).isTask

        override fun add(line: String, number: Int): String = listItem(
            line = line,
            marker = MarkdownSyntax.BULLET + MarkdownSyntax.TASK_BOX
        )

        override fun remove(line: String): String = withoutListMarker(line = line)
    }

    data object Quote : LineStyle {
        override fun matches(line: String): Boolean = LineMarks.of(line = line).run {
            quoteDepth > 0 && indent.isEmpty()
        }

        override fun add(line: String, number: Int): String = MarkdownSyntax.QUOTE + line

        override fun remove(line: String): String = if (matches(line = line)) {
            line.drop(n = 1).removePrefix(prefix = StringPatterns.SPACE)
        } else {
            line
        }
    }

    companion object {
        private fun listItem(line: String, marker: String): String {
            val item = ListLine.of(line = line)
            return item.prefix + marker + item.content.trimStart()
        }

        private fun withoutListMarker(line: String): String = ListLine.of(line = line).let {
            it.prefix + it.content
        }
    }
}
