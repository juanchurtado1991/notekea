package app.notekea.feature.chat.domain.actions

import app.notekea.core.common.markdown.MarkdownSyntax
import app.notekea.core.common.markdown.TableRow
import app.notekea.feature.chat.domain.writing.LineEdit

/**
 * Lines alike that differ are Several, never the first; identical ones are One, not changed unless their place is said.
 */
sealed interface LineMatch {
    data class One(
        val at: Int,
        val line: String,
        val copies: Int = 1
    ) : LineMatch

    data class Several(val lines: List<String>) : LineMatch

    data object None : LineMatch

    companion object {
        private fun isFrame(line: String): Boolean =
            MarkdownSyntax.FENCE_LINE.containsMatchIn(line) ||
                TableRow.isDelimiterRow(line, false) ||
                MarkdownSyntax.RULE_LINE.matches(line)

        fun of(lines: List<String>, wanted: String): LineMatch {
            val changeable = lines.withIndex().filter { (_, line) ->
                line.isNotBlank() && !isFrame(line)
            }

            val written = changeable.filter { (_, line) -> line.trim() == wanted.trim() }
            if (written.isNotEmpty()) return One(written.first().index, written.first().value, written.size)

            val tier = TaskMatch.closest(changeable, LineEdit.textOf(wanted)) { LineEdit.textOf(it.value) }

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
