package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.core.domain.WholeWord
import app.notekea.core.domain.markdown.MarkdownPatterns

/** Removes the tools' own words from an answer; a source is named by the result it was read in. */
internal object ToolTraces {
    /** [answer] with each result it cites named by its note, or left out when it names none. */
    fun without(answer: String): String = answer
        .replace(regex = READ, replacement = "$1")
        .replace(regex = LISTED, replacement = "")
        .replace(FROM, "")

    /** [summary] of a proposal, or none when it is a change's call written out: the card shows the change. */
    fun ofChange(summary: String): String = if (CALL.containsMatchIn(summary)) "" else summary

    // A change's call written out: "create_note(title=…)" and "set_property: Books/Dune, year, 2021"; of a name that
    // is a word of its own only with its arguments, "append(note=…)": "link: Dune and Arrakis" is a summary.
    private val CALL = ActionKind
        .entries
        .map { it.written }
        .partition { '_' in it }
        .let { (names, words) ->
            val called = MarkdownPatterns.plainOrCode(names.joinToString("|")) + "\\s*[(:]"
            val filled = MarkdownPatterns.plainOrCode(words.joinToString("|")) + "\\(\\w+\\s*="
            Regex("^\\s*(?:$called|$filled)")
        }

    private val READ = Regex(
        MarkdownPatterns.plainOrCode("\\bread \"([^\"\\n]+)\" \\(\\d+ words\\)")
    )

    // A listing's heading: "tasks" is a word of the person's too, so it is one only at the end of a line.
    private const val FOUND = "find \"[^\"\\n]*\""
    private const val TASKS = "tasks"

    private val LISTED = Regex(
        "[ \\t]*\\((?:\\p{L}+: ?)?" +
            "(?:${MarkdownPatterns.plainOrCode(FOUND)}\\)|${MarkdownPatterns.plainOrCode(TASKS)}\\)[ \\t]*$)",
        RegexOption.MULTILINE
    )

    // A source named by the tool it came from, after a short word of any language: "… (no date) from `tasks`".
    private val FROM = Regex(
        "[ \\t]*${WholeWord.START}\\p{L}{2,4} " +
            "(?:${MarkdownPatterns.codeOpeningWith(FOUND)}|${MarkdownPatterns.codeOpeningWith(TASKS)}[ \\t]*$)",
        RegexOption.MULTILINE
    )
}
