package app.notekea.cards.domain

import app.notekea.core.notes.domain.tasks.TaskFinder

/**
 * A note's text as its cards are made from it: without the lines nobody studies, told by their form alone. A task is
 * a thing to do or done, and a line that starts with a date is a row of a log or of a calendar, which one looks up.
 */
internal object StudiedText {
    fun of(text: String): String = text
        .lineSequence()
        .filterNot(::isLeftOut)
        .joinToString(separator = "\n")

    private fun isLeftOut(line: String): Boolean {
        val isTask = TASKS.markerIn(line = line, lineStart = 0) != null
        return isTask || DATED.containsMatchIn(input = line)
    }

    private val TASKS = TaskFinder()

    // A date where a line's text starts, after its quote, list or table mark and what emphasises or links it:
    // "- 2026-11-02 — ice: $370", "| 02/11/2026 | water | $57 |", "- **2026-11-02**: …", "- [[2026-11-02]] …".
    private val DATED = Regex(
        pattern = "^\\s*(?:>\\s*)*(?:(?:[-*+]|\\d+[.)]|\\|)\\s+)?[*_\\[]*" +
            "(?:\\d{4}-\\d{2}-\\d{2}|\\d{1,2}/\\d{1,2}/\\d{2,4})(?!\\d)"
    )
}
