package app.notekea.chat.domain.frame

import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.core.domain.WholeWord
import app.notekea.core.domain.markdown.LineMarks
import app.notekea.core.domain.time.CalendarDate

/**
 * The entries left open that a month the task names ("the december session") or a code of letters and digits it writes
 * ("the leak in 1A") tells apart; a time or a date is no such code, as it is often the new value. Then
 * the one still to come: the one task box not ticked, or, for a new day or time, the one entry not dated in the past.
 */
internal object ToldEntries {
    /**
     * [entries] narrowed by the months [task] names, among its [days], then the codes it writes, then to the one
     * still to come, unless those the model [marked] are done; [entries] when none tells them apart.
     */
    fun of(
        task: String,
        entries: List<String>,
        days: AskedDays = AskedDays(null),
        marked: List<String> = emptyList()
    ): List<String> {
        if (entries.size < 2) return entries

        // In order, each keeps the entries it tells apart, or all of them: the month, then the code, the task writes.
        val told = listOf(monthOf(days.named), codeOf(task))
            .fold(entries) { left, keeps -> narrowed(left, keeps) }

        return comingOf(task, told, marked, days)
    }

    // Whether an entry is dated in a month the task names by itself ("december session to 2026-12-12"). The month of
    // a day is the new value's: "push the training back to Dec 3".
    private fun monthOf(named: List<String>): (String) -> Boolean {
        val months = named.mapNotNull { DayCode.monthIn(it) }

        return { entry ->
            ISO.findAll(input = entry).any {
                it.groupValues[1].toInt() in months
            }
        }
    }

    // Whether an entry writes a code of letters and digits the task writes: "the leak in 1A"; "5pm" is a time.
    private fun codeOf(task: String): (String) -> Boolean {
        val untimed = task.replace(TIME, " ")

        val codes = FrameWords.codesOf(text = untimed).filter { code ->
            code.any { it.isLetter() }
        }

        return { entry ->
            val written = FrameWords.codesOf(entry)

            codes.any {
                it in written
            }
        }
    }

    // The one of [entries] still to come, when only one is: a task box not ticked ("mark the translation done" of
    // one done and one not), or, when [task] gives a new day or time, an entry not dated before [today] ("change
    // Priya's pickup to 12:00" of her pickup and her deposit of August).
    // A change with no new day or time may be to a past record ("the Quincy shift got paid"): it stays open, as does
    // one whose entries the model marked are all ticked ("untick the sworn translation").
    private fun comingOf(
        task: String,
        entries: List<String>,
        marked: List<String>,
        days: AskedDays
    ): List<String> {
        if (entries.size < 2) return entries

        val isDoneMarked = marked.isNotEmpty() && marked.all(::isTicked)

        val open = entries.filterNot(::isTicked)
        if (open.size == 1 && !isDoneMarked) return open

        val day = days.today?.let { CalendarDate.ISO_DAY.find(it) }?.value ?: return entries

        val isNew = TIME.containsMatchIn(task) || days.named.any { DayCode.monthIn(it) == null }

        val coming = entries.filter { entry ->
            val dates = ISO
                .findAll(input = entry)
                .map { it.value }
                .toList()

            dates.isEmpty() || dates.any { it >= day }
        }

        return if (isNew && coming.size == 1) coming else entries
    }

    // Those of [entries] that [keeps], when some are and some are not; else [entries].
    private fun narrowed(entries: List<String>, keeps: (String) -> Boolean): List<String> {
        val kept = entries.filter(keeps)
        val isTold = kept.isNotEmpty() && kept.size < entries.size
        return if (isTold) kept else entries
    }

    private val ISO = Regex("\\b\\d{4}-(\\d{2})-\\d{2}\\b")

    // A time of day, on a 24-hour or a 12-hour clock: "17:00", "5pm", "10 a.m.".
    private val TIME = Regex(
        "${WholeWord.START}\\d{1,2}(?::\\d{2})?\\s?[ap]\\.?m\\.?(?!\\p{L})|\\b\\d{1,2}:\\d{2}\\b",
        RegexOption.IGNORE_CASE
    )

    private fun isTicked(entry: String): Boolean = LineMarks.of(entry).isDone
}
