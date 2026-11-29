package app.notekea.chat.domain.loop

import app.notekea.chat.domain.tool.app.DatePhrases

/**
 * The entries left open that a month the task names tells apart: "push jonas becker's december session" is the one
 * session dated in December, of two (the 12B's blind pool, seed 10, 2026-11-28). The months are the calendar's.
 */
internal object DatedEntries {
    /** Those of [entries] dated in a month [task] names, when some are and some are not; else [entries]. */
    fun of(
        task: String,
        entries: List<String>
    ): List<String> {
        val months = DatePhrases.monthsOf(text = task)
        if (months.isEmpty() || entries.size < 2) return entries

        val dated = entries.filter { entry ->
            ISO
                .findAll(input = entry)
                .any {
                    it.groupValues[1].toInt() in months
                }
        }

        val isTold = dated.isNotEmpty() && dated.size < entries.size

        return if (isTold) dated else entries
    }

    private val ISO = Regex(pattern = "\\b\\d{4}-(\\d{2})-\\d{2}\\b")
}
