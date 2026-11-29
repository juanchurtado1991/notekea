package app.notekea.chat.domain.loop

import app.notekea.chat.domain.tool.app.DatePhrases

/**
 * The entries left open that a month the task names ("the december session") or a code of letters and digits it writes
 * ("the leak in 1A") tells apart; a time or a date is no such code, as it is often the new value (2026-11-28).
 */
internal object ToldEntries {
    /** [entries] narrowed by the months, then the codes, [task] writes; [entries] when neither tells them apart. */
    fun of(
        task: String,
        entries: List<String>
    ): List<String> {
        if (entries.size < 2) return entries

        val months = DatePhrases.monthsOf(text = task)

        val dated = narrowed(entries) { entry ->
            ISO
                .findAll(input = entry)
                .any {
                    it.groupValues[1].toInt() in months
                }
        }

        val codes = FrameWords
            .codesOf(text = task)
            .filter { code ->
                code.any { it.isLetter() }
            }

        return narrowed(dated) { entry ->
            val written = FrameWords.codesOf(text = entry)

            codes.any {
                it in written
            }
        }
    }

    // Those of [entries] that [keeps], when some are and some are not; else [entries].
    private fun narrowed(
        entries: List<String>,
        keeps: (String) -> Boolean
    ): List<String> {
        val kept = entries.filter(predicate = keeps)
        val isTold = kept.isNotEmpty() && kept.size < entries.size

        return if (isTold) kept else entries
    }

    private val ISO = Regex(pattern = "\\b\\d{4}-(\\d{2})-\\d{2}\\b")
}
