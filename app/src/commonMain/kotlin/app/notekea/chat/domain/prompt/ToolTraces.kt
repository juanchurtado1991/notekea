package app.notekea.chat.domain.prompt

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

    private val READ = Regex(pattern = "`?\\bread \"([^\"\\n]+)\" \\(\\d+ words\\)`?")

    private val LISTED =
        Regex(pattern = "[ \\t]*\\((?:(?:note|nota): ?)?`?(?:find_notes|show_tasks)\\b[^)`\\n]*`?\\)")

    // "… (no date) from `show_tasks`" (suite 28, 2026-12-15).
    private val FROM =
        Regex(pattern = "[ \\t]*\\b(?:from|in|de|en) `(?:find_notes|show_tasks)\\b[^`\\n]*`")
}
