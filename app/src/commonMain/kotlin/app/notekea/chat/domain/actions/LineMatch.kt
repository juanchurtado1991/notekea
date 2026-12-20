package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.TableRow

/**
 * The line of a note a change's words mean (4.2), found as [TaskMatch] finds a task, each line without its marks
 * ([LineEdit]) and Markdown; a task box written says which of lines told apart by theirs. Lines alike that differ are
 * [Several], never the first of them; identical lines are the first, as changing either reads the same.
 */
sealed interface LineMatch {
    /** The line at index [at] of the lines looked in, as the note writes it. */
    data class One(
        val at: Int,
        val line: String
    ) : LineMatch

    data class Several(val lines: List<String>) : LineMatch

    data object None : LineMatch

    companion object {
        // A code fence, a table's separator row or a thematic break: no line a change means.
        private fun isFrame(line: String): Boolean =
            MarkdownSyntax.FENCE_LINE.containsMatchIn(input = line) ||
                TableRow.isDelimiterRow(line = line, isClosingPipeNeeded = false) ||
                MarkdownSyntax.RULE_LINE.matches(input = line)

        /** The line of [lines] [wanted] means; words a card [isShown] are the note's own line ([TaskMatch]). */
        fun of(lines: List<String>, wanted: String, isShown: Boolean = false): LineMatch {
            val changeable = lines.withIndex().filter { (_, line) ->
                line.isNotBlank() && !isFrame(line = line)
            }

            val tier = TaskMatch.closest(
                items = changeable,
                wanted = LineEdit.textOf(line = wanted),
                isShown = isShown
            ) { LineEdit.textOf(line = it.value) }

            val box = LineEdit.boxOf(line = wanted)

            val boxed = tier
                .filter {
                    box.isNotEmpty() && LineEdit.boxOf(line = it.value) == box
                }
                .ifEmpty { tier }

            val texts = boxed
                .map { it.value.trim() }
                .distinctBy {
                    LineEdit.boxOf(line = it) to TaskMatch.plain(text = LineEdit.textOf(line = it))
                }

            val first = boxed.firstOrNull()

            return when {
                first == null -> None
                texts.size > 1 -> Several(lines = texts)
                else -> One(at = first.index, line = first.value)
            }
        }
    }
}
