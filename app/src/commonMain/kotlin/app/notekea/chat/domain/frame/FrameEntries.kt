package app.notekea.chat.domain.frame

import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.core.domain.time.CalendarDate
import kotlin.math.abs

/**
 * The entries of a note a change to one of them could be about, all by the code: those that write every word the task
 * says its thing by, themselves, by the heading they are under or by their note's name. One is it; several are for
 * the person to choose. With none, the change is still to one of them, and which is not for the code nor the model to
 * assume: those that write some of the words are open, else every one. A word no entry writes tells none apart.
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

        if (fits.isEmpty()) {
            val near = written.filterValues { own -> told.any { FrameWords.holds(own, it) } }.keys.toList()
            return offered(choiceOf(near).ifEmpty { choiceOf(note.entries) }, days)
        }

        // "The december session": a word of the thing no entry writes, and a month the task names by itself.
        val months = if (told.size < words.size) days.named.mapNotNull { DayCode.monthIn(it) } else emptyList()
        val dated = fits.filter { isIn(months, it) }

        return offered(dated.ifEmpty { fits }, days)
    }

    // At most [MOST] of [entries], in the note's order: of dated ones the nearest to the day it is asked on, as a log
    // of a year opens with those no one moves any more.
    private fun offered(entries: List<String>, days: AskedDays): List<String> {
        val today = days.today?.let { CalendarDate.ofIso(it) }
        if (entries.size <= MOST || today == null) return entries.take(MOST)

        val kept = entries
            .sortedBy { entry -> dayIn(entry)?.let { abs(it.epochDay - today.epochDay) } ?: Long.MAX_VALUE }
            .take(MOST)
            .toSet()

        return entries.filter { it in kept }
    }

    private fun dayIn(entry: String): CalendarDate? =
        CalendarDate.ISO_DAY_ALONE.find(entry)?.let { CalendarDate.ofIso(it.value) }

    // [entries] when they are several: one that does not fit the words is no choice, and is never settled on.
    private fun choiceOf(entries: List<String>): List<String> = entries.takeIf { it.size > 1 }.orEmpty()

    private fun isIn(months: List<Int>, entry: String): Boolean = ISO_DAY
        .findAll(input = entry)
        .any { it.groupValues[1].toInt() in months }

    // The words of [text], its initials, its words joined by hyphens and its numbers and codes.
    private fun wordsOf(text: String): Set<String> = FrameWords.of(text = text) +
        FrameWords.initialsOf(text) +
        FrameWords.compoundsOf(text) +
        FrameWords.codesOf(text)

    // More are no choice to click.
    private const val MOST = 12
    private val ISO_DAY = Regex("\\b\\d{4}-(\\d{2})-\\d{2}\\b")
}
