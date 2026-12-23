package app.notekea.chat.domain.frame

import app.notekea.chat.domain.tools.app.DayCode
import app.notekea.chat.domain.turn.TaskPart

/**
 * The entries of a note a change to one of them could be about, all by the code: those that write every word the task
 * says its thing by, themselves, by the heading they are under or by their note's name. One is it; several are for
 * the person to choose. With none, a note of dated records leaves them open, as the change is to one of them; else
 * the note is meant whole. A word no entry writes tells none apart.
 */
internal object FrameEntries {
    /** Those of [note] the words [said] for the thing fit, [days] the codes of those the task names. */
    fun meantOf(said: String, note: FrameCandidates.Candidate, days: List<String>): List<String> {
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

        if (fits.isEmpty()) return recordsOf(note.entries).take(MOST)

        // "The december session": a word of the thing no entry writes, and a month the task names by itself.
        val months = if (told.size < words.size) days.mapNotNull { DayCode.monthIn(it) } else emptyList()
        val dated = fits.filter { isIn(months, it) }

        return dated.ifEmpty { fits }.take(MOST)
    }

    /** The entry of [note] the person chose when asked which, by the option they clicked. */
    fun chosenOf(task: String, note: FrameCandidates.Candidate): String? {
        val answers = TaskPart.answersIn(task)
        return note.entries.firstOrNull { it in answers }
    }

    // The dated ones of [entries], when they are several: "move the pickup to Friday" in a log of visits.
    private fun recordsOf(entries: List<String>): List<String> = entries
        .filter { ISO_DAY.containsMatchIn(it) }
        .takeIf { it.size > 1 }
        .orEmpty()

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
