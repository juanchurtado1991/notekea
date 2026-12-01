package app.notekea.chat.domain.loop.frame

import app.notekea.chat.domain.tool.app.DatePhrases
import app.notekea.core.domain.time.CalendarDate

/**
 * The entries left open that a month the task names ("the december session") or a code of letters and digits it writes
 * ("the leak in 1A") tells apart; a time or a date is no such code, as it is often the new value (2026-11-28). Then
 * the one still to come: the one task box not ticked, or, for a new day or time, the one entry not dated in the past.
 */
internal object ToldEntries {
    /**
     * [entries] narrowed by the months, then the codes, [task] writes, then to the one still to come on [today],
     * unless those the model [marked] are done; [entries] when none tells them apart.
     */
    fun of(
        task: String,
        entries: List<String>,
        today: String? = null,
        marked: List<String> = emptyList()
    ): List<String> {
        if (entries.size < 2) return entries

        // In order, each keeps the entries it tells apart, or all of them: the month, then the code, the task writes.
        val told = listOf(monthOf(task = task), codeOf(task = task))
            .fold(initial = entries) { left, keeps -> narrowed(entries = left, keeps = keeps) }

        return comingOf(task = task, entries = told, marked = marked, today = today)
    }

    // Whether an entry is dated in a month the task names. The month of a day the task writes by its word is the new
    // value's: "push the training back to Dec 3" (the code review of 2026-11-30). Not of one written in digits:
    // "december session to 2026-12-12".
    private fun monthOf(task: String): (String) -> Boolean {
        val new = DatePhrases
            .of(phrase = task, today = null)
            ?.takeUnless { ISO.containsMatchIn(input = task) }
            ?.month

        val months = DatePhrases.monthsOf(text = task) - setOfNotNull(new)

        return { entry ->
            ISO.findAll(input = entry).any {
                it.groupValues[1].toInt() in months
            }
        }
    }

    // Whether an entry writes a code of letters and digits the task writes: "the leak in 1A"; "5pm" is a time.
    private fun codeOf(task: String): (String) -> Boolean {
        val untimed = task.replace(regex = TIME, replacement = " ")

        val codes = FrameWords.codesOf(text = untimed).filter { code ->
            code.any { it.isLetter() }
        }

        return { entry ->
            val written = FrameWords.codesOf(text = entry)

            codes.any {
                it in written
            }
        }
    }

    // The one of [entries] still to come, when only one is: a task box not ticked ("mark the translation done" of
    // one done and one not), or, when [task] gives a new day or time, an entry not dated before [today] ("change
    // Priya's pickup to 12:00" of her pickup and her deposit of August: the 12B's blind pool, seed 13, 2026-11-29).
    // A change with no new day or time may be to a past record ("the Quincy shift got paid"): it stays open, as does
    // one whose entries the model marked are all ticked ("untick the sworn translation").
    private fun comingOf(
        task: String,
        entries: List<String>,
        marked: List<String>,
        today: String?
    ): List<String> {
        if (entries.size < 2) return entries

        val isDoneMarked = marked.isNotEmpty() && marked.all { TICKED.containsMatchIn(input = it) }

        val open = entries.filterNot { TICKED.containsMatchIn(input = it) }
        if (open.size == 1 && !isDoneMarked) return open

        val day = today?.let { DAY.find(input = it) } ?: return entries
        val (year, month, date) = day.destructured

        val isNew = TIME.containsMatchIn(input = task) ||
            DatePhrases.of(
                phrase = task,
                today = CalendarDate(year.toInt(), month.toInt(), date.toInt())
            ) != null

        val coming = entries.filter { entry ->
            val dates = ISO
                .findAll(input = entry)
                .map { it.value }
                .toList()

            dates.isEmpty() || dates.any { it >= day.value }
        }

        return if (isNew && coming.size == 1) coming else entries
    }

    // Those of [entries] that [keeps], when some are and some are not; else [entries].
    private fun narrowed(entries: List<String>, keeps: (String) -> Boolean): List<String> {
        val kept = entries.filter(predicate = keeps)
        val isTold = kept.isNotEmpty() && kept.size < entries.size
        return if (isTold) kept else entries
    }

    private val ISO = Regex(pattern = "\\b\\d{4}-(\\d{2})-\\d{2}\\b")
    private val DAY = Regex(pattern = "(\\d{4})-(\\d{2})-(\\d{2})")

    // A time of day, on a 24-hour or a 12-hour clock: "17:00", "5pm", "10 a.m.".
    private val TIME = Regex(
        pattern = "(?<![\\p{L}\\p{N}])\\d{1,2}(?::\\d{2})?\\s?[ap]\\.?m\\.?(?!\\p{L})|\\b\\d{1,2}:\\d{2}\\b",
        option = RegexOption.IGNORE_CASE
    )

    private val TICKED = Regex(pattern = "^\\s*[-*+] \\[[xX]]")
}
