package app.notekea.core.domain.markdown

import app.notekea.core.domain.StringPatterns
import app.notekea.core.domain.StringPatterns.NEW_LINE
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR

/**
 * A note's Markdown prepared for the renderer: every callout's first line gets an empty quoted line after it,
 * so the header is a paragraph of its own ([CalloutParser]), and a task checked with a capital X gets a small one, the
 * only form the renderer checks. Fenced code is left as it is; [unquoted] cleans a block inside quotes.
 */
class ReadingMarkdown {
    fun prepare(markdown: String): String {
        val fences = FenceTracker()

        return markdown
            .split(NEW_LINE_CHAR)
            .joinToString(separator = NEW_LINE) { line ->
                val calloutHeader = QUOTED_CALLOUT_HEADER.matchEntire(input = line)

                when {
                    fences.read(text = line) -> {
                        line
                    }

                    calloutHeader != null -> {
                        line + NEW_LINE +
                            calloutHeader.groupValues[1].trimEnd()
                    }

                    else -> {
                        withSmallX(line = line)
                    }
                }
            }
    }

    // A task checked with a capital X, with a small one: the only form the renderer checks.
    private fun withSmallX(line: String): String {
        val state = MarkdownSyntax.TASK_LINE
            .find(input = line)
            ?.groups
            ?.get(index = 1)

        if (state?.value != UPPERCASE_DONE) return line

        return line.replaceRange(
            range = state.range,
            replacement = MarkdownSyntax.TASK_DONE_STATE.toString()
        )
    }

    /**
     * The code of a code block that sits [depth] quotes or callouts deep, without the `>` marks the renderer leaves at
     * the start of its lines.
     */
    fun unquoted(code: String, depth: Int): String {
        if (depth == 0) return code
        val marks = Regex(pattern = QUOTE_MARKS_UP_TO + depth + QUOTE_MARKS_END)

        return code
            .split(NEW_LINE_CHAR)
            .joinToString(separator = NEW_LINE) {
                marks.replace(input = it, replacement = StringPatterns.EMPTY)
            }
    }

    companion object {
        private const val UPPERCASE_DONE = "X"

        /** Up to a number of quote marks at the start of a line: `^(?:[ \t]*>[ ]?){1,` + depth + `}`. */
        private const val QUOTE_MARKS_UP_TO = "^(?:[ \\t]*>[ ]?){1,"
        private const val QUOTE_MARKS_END = "}"
        private val QUOTED_CALLOUT_HEADER =
            Regex(pattern = "(\\s*(?:>\\s?)+)${MarkdownSyntax.CALLOUT_HEADER_PATTERN}.*")
    }
}
