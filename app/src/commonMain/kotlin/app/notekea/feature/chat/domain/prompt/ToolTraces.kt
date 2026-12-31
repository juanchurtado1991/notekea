package app.notekea.feature.chat.domain.prompt

import app.notekea.core.common.WholeWord
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.feature.chat.domain.actions.ActionKind
import app.notekea.feature.chat.domain.tools.reading.DigestTool
import app.notekea.feature.chat.domain.tools.reading.OutlineTool

internal object ToolTraces {
    fun without(answer: String): String = digestsNamed(answer)
        .replace(regex = READ, replacement = "$1")
        .replace(regex = LISTED, replacement = "")
        .replace(FROM, "")

    fun ofChange(summary: String): String = if (CALL.containsMatchIn(summary)) "" else summary

    // Where every mark is of one note, its name once is enough.
    private fun digestsNamed(answer: String): String {
        val marks = DIGESTED.findAll(answer).toList()
        val isOfOne = marks.distinctBy { it.groupValues[1] }.size == 1

        return DIGESTED.replace(answer) { mark ->
            if (isOfOne && mark.range != marks.first().range) "" else " (${mark.groupValues[1]})"
        }
    }

    private val CALL = ActionKind
        .entries
        .map { it.written }
        .partition { '_' in it }
        .let { (names, words) ->
            val called = MarkdownPatterns.plainOrCode(names.joinToString("|")) + "\\s*[(:]"
            val filled = MarkdownPatterns.plainOrCode(words.joinToString("|")) + "\\(\\w+\\s*="
            Regex("^\\s*(?:$called|$filled)")
        }

    private val READ = Regex(MarkdownPatterns.plainOrCode("\\bread \"([^\"\\n]+)\" \\(\\d+ words\\)"))

    private val DIGESTED = listOf(DigestTool.NAME, OutlineTool.NAME)
        .joinToString("|", "(?i:", ")")
        .let { MarkdownPatterns.plainOrCode("$it \"([^\"\\n]+)\"(?: \\(\\d+ [\\p{L} ]+\\))?") }
        .let { Regex("[ \\t]*\\((?:\\p{L}+: ?)?$it\\)") }

    private val FOUND = listOf(ActionKind.FIND_NOTES, ActionKind.SHOW_TASKS)
        .joinToString(separator = "|", prefix = "(?:", postfix = ") \"[^\"\\n]*\"") { it.written }

    private val LISTED = Regex("[ \\t]*\\((?:\\p{L}+: ?)?${MarkdownPatterns.plainOrCode(FOUND)}\\)")

    private val FROM = Regex("[ \\t]*${WholeWord.START}\\p{L}{2,4} ${MarkdownPatterns.codeOpeningWith(FOUND)}")
}
