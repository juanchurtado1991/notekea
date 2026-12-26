package app.notekea.chat.domain.frame

/**
 * The entries of a note a change to one of them could be about, all by the code: those that write every word the task
 * says its thing by that any entry writes, themselves, by the headings they are under or by their note's name.
 */
internal object FrameEntries {
    /**
     * The [entries] that fit, several for the person to choose; one is it when it [isWhole], writing all that was said.
     * Else nothing says it is that one and no other, and it is for the model to pick, or none, [among] those it is of.
     */
    data class Fit(
        val entries: List<FrameEntry>,
        val isWhole: Boolean,
        val among: List<FrameEntry>
    )

    /** Those of [note] the words [said] for the thing fit, asked on [today]; none when they say nothing of its one. */
    fun fitOf(said: String, note: FrameCandidates.Candidate, today: String?): Fit {
        val written = writtenIn(note)

        // A short word says which only among those the longer ones leave: "gym" does, and "the" may seem to.
        val words = FrameWords.everyOf(said)
        val byLong = narrowed(written, wordsOf(said))
        val byAll = narrowed(byLong, words)

        // "The december session", "yesterday's visit": told by a day, which the entries write as a date.
        val days = AskedDays(said, today)
        val dated = byAll.filterKeys { days.isWrittenIn(it.line) }
        val fits = dated.ifEmpty { byAll }

        val isTold = dated.isNotEmpty() || words.any { word -> written.values.any { FrameWords.holds(it, word) } }
        val isOne = fits.size == 1

        // The day's own words are answered by the date the entry writes.
        val toWrite = if (dated.isEmpty()) words else words - FrameWords.everyOf(days.words)

        return Fit(
            if (isOne && !isTold) emptyList() else fits.keys.toList(),
            isOne && toWrite.all { word -> FrameWords.holds(fits.values.single(), word) },
            listOf(byAll, byLong).firstOrNull { it.size > 1 }?.keys?.toList() ?: note.entries
        )
    }

    /**
     * Those of [all] that [said], asked on [today], names and not [one]: they write a word of it, or the day it tells,
     * that [one] does not. What is said may be of one of them, by the [wordsOf] what each [textOf] writes.
     */
    fun <T> othersOf(
        said: String,
        one: T,
        all: List<T>,
        wordsOf: (String) -> Set<String>,
        today: String?,
        textOf: (T) -> String
    ): List<T> {
        val own = textOf(one)
        val words = wordsOf(said).filterNot { FrameWords.holds(wordsOf(own), it) }
        val days = AskedDays(said, today)

        return all.filter { it != one }.filter { other ->
            val text = textOf(other)
            val isOfDay = days.isWrittenIn(text) && !days.isWrittenIn(own)
            isOfDay || wordsOf(text).let { its -> words.any { FrameWords.holds(its, it) } }
        }
    }

    // Each entry of [note] with the words it, the headings it is under and its note are named by.
    private fun writtenIn(note: FrameCandidates.Candidate): Map<FrameEntry, Set<String>> =
        note.entries.associateWith { entry ->
            FrameWords.everyOf("${entry.line}\n${entry.section}\n${note.path.bare()}\n${note.title}")
        }

    // Those of [written], entries with their words, that hold every one of [words] any of them holds, else some.
    private fun narrowed(written: Map<FrameEntry, Set<String>>, words: Set<String>): Map<FrameEntry, Set<String>> {
        val told = words.filter { word -> written.values.any { FrameWords.holds(it, word) } }

        return written
            .filterValues { own -> told.all { FrameWords.holds(own, it) } }
            .ifEmpty { written.filterValues { own -> told.any { FrameWords.holds(own, it) } } }
    }

    // The words of [text], its initials, its words joined by hyphens and its numbers and codes.
    private fun wordsOf(text: String): Set<String> = FrameWords.of(text = text) +
        FrameWords.initialsOf(text) +
        FrameWords.compoundsOf(text) +
        FrameWords.codesOf(text)
}
