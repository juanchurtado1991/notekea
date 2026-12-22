package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.actions.ActionKind
import app.notekea.core.domain.markdown.MarkdownPatterns

/**
 * The tools' own words out of an answer, where a source is named by the result it was read in: "according to the note
 * `read "Atomic Habits" (13 words)`" is that note, and "(show_tasks)" says nothing.
 */
internal object ToolTraces {
    /** [answer] with each result it cites named by its note, or left out when it names none. */
    fun without(answer: String): String = answer
        .replace(regex = READ, replacement = "$1")
        .replace(regex = LISTED, replacement = "")
        .replace(FROM, "")

    /** [summary] of a proposal, or none when it is a change's call written out: the card shows the change. */
    fun ofChange(summary: String): String = if (CALL.containsMatchIn(summary)) "" else summary

    // A change's call written out: "create_note(title=…)" and "set_property: Books/Dune, year, 2021".
    private val CALLS = ActionKind
        .entries
        .map { it.written }
        .filter {
            '_' in it
        }.joinToString("|")

    private val CALL = Regex("^\\s*${MarkdownPatterns.plainOrCode(CALLS)}\\s*[(:]")

    private val READ = Regex(
        MarkdownPatterns.plainOrCode("\\bread \"([^\"\\n]+)\" \\(\\d+ words\\)")
    )

    private val LISTED = Regex(
        "[ \\t]*\\((?:(?:note|nota): ?)?" +
            MarkdownPatterns.plainOrCode("(?:find_notes|show_tasks)\\b[^)`\\n]*") +
            "\\)"
    )

    // A source named by the tool it came from: "… (no date) from `show_tasks`".
    private val FROM = Regex(
        "[ \\t]*\\b(?:from|in|de|en) " +
            MarkdownPatterns.codeOpeningWith("(?:find_notes|show_tasks)\\b")
    )
}
