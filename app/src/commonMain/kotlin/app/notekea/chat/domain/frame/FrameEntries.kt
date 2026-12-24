package app.notekea.chat.domain.frame

import app.notekea.core.domain.time.CalendarDate
import kotlin.math.abs

/**
 * The entries of a note a change to one of them could be about, all by the code: those that write every word the task
 * says its thing by, themselves, by the heading they are under or by their note's name. One is it; several are for
 * the person to choose. With none, the change is still to one of them, and which is not for the code nor the model to
 * assume: those that write some of the words are open, else every one. A word no entry writes tells none apart, and
 * one written only alike ("Luisa" for "Luis") settles none.
 */
internal object FrameEntries {
    /** Those of [note] the words [said] for the thing fit, [days] the one it is asked on and those it names. */
    fun meantOf(said: String, note: FrameCandidates.Candidate, days: AskedDays): List<String> {
        val words = wordsOf(said)

        val written = note.entries.associateWith { entry ->
            wordsOf("$entry\n${note.headings[entry].orEmpty()}\n${note.path.nameWithoutExtension}")
        }

        val told = words.filter { word ->
            written.values.any {
                FrameWords.holds(it, word)
            }
        }

        val fits = written
            .filterValues { own ->
                told.isNotEmpty() && told.all { FrameWords.holds(own, it) }
            }.keys
            .toList()

        // The one that fits, by a word not every entry writes and it writes only alike.
        val isDoubted = fits.size == 1 && told.any { word ->
            word !in written.getValue(fits.single()) && written.values.any { !FrameWords.holds(it, word) }
        }

        val sure = if (isDoubted) emptyList() else fits
        val near = written.filterValues { own -> told.any { FrameWords.holds(own, it) } }.keys.toList()
        val open = sure.ifEmpty { choiceOf(near) }.ifEmpty { choiceOf(note.entries) }

        // "The december session", "yesterday's visit": told by a day, which the entries write as a date.
        val dated = if (days.isIn(said)) open.filter { days.isWrittenIn(it) } else emptyList()

        val offered = dated
            .ifEmpty { open }
            .sortedWith(
                compareByDescending<String> { entry -> told.count { FrameWords.holds(written.getValue(entry), it) } }
                    .thenBy { daysFrom(it, days.today) }
            ).take(MOST)
            .toSet()

        return note.entries.filter { it in offered }
    }

    // How far the date [entry] writes is from [today]: a log of a year opens with those no one moves any more.
    private fun daysFrom(entry: String, today: String?): Long {
        val day = CalendarDate.ISO_DAY_ALONE.find(entry)?.let { CalendarDate.ofIso(it.value) }
        val from = today?.let { CalendarDate.ofIso(it) }

        return if (day == null || from == null) Long.MAX_VALUE else abs(day.epochDay - from.epochDay)
    }

    // [entries] when they are several: one that does not fit the words is no choice, and is never settled on.
    private fun choiceOf(entries: List<String>): List<String> = entries.takeIf { it.size > 1 }.orEmpty()

    // The words of [text], its initials, its words joined by hyphens and its numbers and codes.
    private fun wordsOf(text: String): Set<String> = FrameWords.of(text = text) +
        FrameWords.initialsOf(text) +
        FrameWords.compoundsOf(text) +
        FrameWords.codesOf(text)

    // More are no choice to click: those that write the most of the thing's words are offered, in the note's order.
    private const val MOST = 12
}
