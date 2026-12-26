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
        val written = note.entries.associateWith { entry ->
            FrameWords.everyOf("${entry.line}\n${entry.section}\n${note.path.bare()}\n${note.title}")
        }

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

        return Fit(
            if (isOne && !isTold) emptyList() else fits.keys.toList(),
            isOne && words.all { word -> FrameWords.holds(fits.values.single(), word) },
            listOf(byAll, byLong).firstOrNull { it.size > 1 }?.keys?.toList() ?: note.entries
        )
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
