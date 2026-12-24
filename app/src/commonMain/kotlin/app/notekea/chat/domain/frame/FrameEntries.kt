package app.notekea.chat.domain.frame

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

        val near = written.filterValues { own -> told.any { FrameWords.holds(own, it) } }.keys.toList()
        val open = fits.ifEmpty { choiceOf(near) }.ifEmpty { choiceOf(note.entries) }

        // "The december session", "yesterday's visit": told by a day, which the entries write as a date.
        val dated = if (days.isIn(said)) open.filter { days.isWrittenIn(it) } else emptyList()

        return dated.ifEmpty { open }.take(MOST)
    }

    // [entries] when they are several: one that does not fit the words is no choice, and is never settled on.
    private fun choiceOf(entries: List<String>): List<String> = entries.takeIf { it.size > 1 }.orEmpty()

    // The words of [text], its initials, its words joined by hyphens and its numbers and codes.
    private fun wordsOf(text: String): Set<String> = FrameWords.of(text = text)

    // More are no choice to click.
    private const val MOST = 12
}
