package app.notekea.core.common.markdown

import app.notekea.core.common.StringPatterns
import app.notekea.core.common.StringPatterns.NEW_LINE
import app.notekea.core.common.StringPatterns.NEW_LINE_CHAR

class ReadingMarkdown {
    fun prepare(markdown: String): String {
        val fences = FenceTracker()

        return markdown
            .split(NEW_LINE_CHAR)
            .joinToString(NEW_LINE) { line ->
                val calloutHeader = QUOTED_CALLOUT_HEADER.matchEntire(line)

                when {
                    fences.read(line) -> {
                        line
                    }

                    calloutHeader != null -> {
                        line + NEW_LINE +
                            calloutHeader.groupValues[1].trimEnd()
                    }

                    else -> {
                        withSmallX(line)
                    }
                }
            }
    }

    private fun withSmallX(line: String): String {
        val state = MarkdownSyntax.TASK_LINE
            .find(line)
            ?.groups
            ?.get(index = 1)

        if (state?.value != UPPERCASE_DONE) return line

        return line.replaceRange(state.range, MarkdownSyntax.TASK_DONE_STATE.toString())
    }

    fun unquoted(code: String, depth: Int): String {
        if (depth == 0) return code
        val marks = Regex(QUOTE_MARKS_UP_TO + depth + QUOTE_MARKS_END)

        return code
            .split(NEW_LINE_CHAR)
            .joinToString(NEW_LINE) {
                marks.replace(it, StringPatterns.EMPTY)
            }
    }

    companion object {
        private const val UPPERCASE_DONE = "X"

        private const val QUOTE_MARKS_UP_TO = "^(?:[ \\t]*>[ ]?){1,"
        private const val QUOTE_MARKS_END = "}+"
        private val QUOTED_CALLOUT_HEADER = Regex("(\\s*(?:>\\s?)++)${MarkdownSyntax.CALLOUT_HEADER_PATTERN}.*")
    }
}
