package app.notekea.chat.domain.actions

import app.notekea.chat.domain.writing.LineEdit
import app.notekea.core.domain.markdown.MarkdownSyntax
import app.notekea.core.domain.markdown.TableRow

/**
 * The line of a note a change's words mean: the one written so, else found as [TaskMatch] finds a task, each line
 * without its marks ([LineEdit]) and Markdown; a task box written says which of lines told apart by theirs. Lines alike
 * that differ, in their marks too, are [Several], never the first of them; identical lines are [One] with its copies,
 * which are other places of the note: no change is made to one of them unless its place is said.
 */
sealed interface LineMatch {
    /** The line at index [at] of the lines looked in, as the note writes it, the first of its [copies]. */
    data class One(
        val at: Int,
        val line: String,
        val copies: Int = 1
    ) : LineMatch

    data class Several(val lines: List<String>) : LineMatch

    data object None : LineMatch

    companion object {
        // A code fence, a table's separator row or a thematic break: no line a change means.
        private fun isFrame(line: String): Boolean =
            MarkdownSyntax.FENCE_LINE.containsMatchIn(line) ||
                TableRow.isDelimiterRow(line, false) ||
                MarkdownSyntax.RULE_LINE.matches(line)

        /** The line of [lines] [wanted] means; words a card [isShown] are the note's own line ([TaskMatch]). */
        fun of(lines: List<String>, wanted: String, isShown: Boolean = false): LineMatch {
            val changeable = lines.withIndex().filter { (_, line) ->
                line.isNotBlank() && !isFrame(line)
            }

            val written = changeable.filter { (_, line) -> line.trim() == wanted.trim() }
            if (written.isNotEmpty()) return One(written.first().index, written.first().value, written.size)

            val tier = TaskMatch.closest(
                changeable,
                LineEdit.textOf(wanted),
                isShown
            ) { LineEdit.textOf(it.value) }

            val box = LineEdit.boxOf(wanted)

            val boxed = tier
                .filter {
                    box.isNotEmpty() && LineEdit.boxOf(line = it.value) == box
                }.ifEmpty { tier }

            val texts = boxed
                .map { it.value.trim() }
                .distinctBy {
                    LineEdit.marksOf(line = it).lowercase() to TaskMatch.plain(LineEdit.textOf(it))
                }

            val first = boxed.firstOrNull()

            return when {
                first == null -> None
                texts.size > 1 -> Several(texts)
                else -> One(first.index, first.value, boxed.size)
            }
        }
    }
}
