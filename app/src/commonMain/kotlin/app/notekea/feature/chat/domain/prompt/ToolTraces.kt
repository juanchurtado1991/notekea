package app.notekea.feature.chat.domain.prompt

import app.notekea.core.common.WholeWord
import app.notekea.core.common.markdown.MarkdownPatterns
import app.notekea.feature.chat.domain.actions.ActionKind

internal object ToolTraces {
    fun without(answer: String): String = answer
        .replace(regex = READ, replacement = "$1")
        .replace(regex = LISTED, replacement = "")
        .replace(FROM, "")

    fun ofChange(summary: String): String = if (CALL.containsMatchIn(summary)) "" else summary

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

    private val FOUND = listOf(ActionKind.FIND_NOTES, ActionKind.SHOW_TASKS)
        .joinToString(separator = "|", prefix = "(?:", postfix = ") \"[^\"\\n]*\"") { it.written }

    private val LISTED = Regex("[ \\t]*\\((?:\\p{L}+: ?)?${MarkdownPatterns.plainOrCode(FOUND)}\\)")

    private val FROM = Regex("[ \\t]*${WholeWord.START}\\p{L}{2,4} ${MarkdownPatterns.codeOpeningWith(FOUND)}")
}
