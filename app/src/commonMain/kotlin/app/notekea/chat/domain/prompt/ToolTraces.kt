package app.notekea.chat.domain.prompt

import app.notekea.chat.domain.actions.ActionKind

/**
 * The tools' own words out of an answer, where a source is named by the result it was read in: "according to the note
 * `read "Atomic Habits" (13 words)`" is that note, and "(show_tasks)" says nothing (practice web 13, 2026-12-15).
 */
internal object ToolTraces {
    /** [answer] with each result it cites named by its note, or left out when it names none. */
    fun without(answer: String): String = answer
        .replace(regex = READ, replacement = "$1")
        .replace(regex = LISTED, replacement = "")
        .replace(regex = FROM, replacement = "")

    /** [summary] of a proposal, or none when it is a change's call written out: the card shows the change. */
    fun ofChange(summary: String): String =
        if (CALL.containsMatchIn(input = summary)) "" else summary

    // "create_note(title=…)" and "set_property: Books/Dune, year, 2021" (the suite's web 3, 2026-12-16).
    private val CALLS = ActionKind
        .entries
        .map { it.written }
        .filter {
            '_' in it
        }
        .joinToString(separator = "|")

    private val CALL = Regex(pattern = "^\\s*`?(?:$CALLS)`?\\s*[(:]")

    private val READ = Regex(pattern = "`?\\bread \"([^\"\\n]+)\" \\(\\d+ words\\)`?")

    private val LISTED =
        Regex(pattern = "[ \\t]*\\((?:(?:note|nota): ?)?`?(?:find_notes|show_tasks)\\b[^)`\\n]*`?\\)")

    // "… (no date) from `show_tasks`" (suite 28, 2026-12-15).
    private val FROM =
        Regex(pattern = "[ \\t]*\\b(?:from|in|de|en) `(?:find_notes|show_tasks)\\b[^`\\n]*`")
}
