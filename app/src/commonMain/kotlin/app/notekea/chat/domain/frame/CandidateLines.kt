package app.notekea.chat.domain.frame

import app.notekea.chat.domain.writing.LinePlace

/**
 * The [entries] of a note a request could be about, and which of them its [words] mean.
 *
 * The words used here and around: the **thing** is what the request is about, "the dentist" in "move the dentist to
 * 11:00", and the **rest** is its other words. The note it is about is **meant**. A line is **told** from another when
 * the request's words show it is not that one. The lines left **open** are those the person must choose between.
 *
 * 1. A line fits when it writes words of the thing, and no other writes the same ones and more ([fitting]). One that
 *    fits alone and writes every word of the thing ([isWhole]) is settled before the turn ([MeantEntries]): changed, it
 *    is not compared with the others, and the next steps are for any other line (`UnsettledEnd`).
 * 2. A changed line is not told from another, its rival ([rivalsOf]), for one of two reasons: the other writes all the
 *    request words it writes ([saysAsMuch]), or one of the thing that no changed line writes ([saysWhatIsMissing]).
 *    The second does not hold when the changed line points further: it writes every day, name and code of the thing the
 *    other does, and one more.
 * 3. With a rival, the person is asked. A line they have [chosen] has none. While one is chosen, the second reason
 *    holds for no line: the thing is the chosen one, so what is missing is no sign of another. This is for a line
 *    chosen for an earlier message or in an answer: after a click on one for the newest, nothing is asked.
 *
 * The words come from what the request [said]. [everyLine] of the note is kept too, a paragraph as much as an entry.
 */
class CandidateLines internal constructor(
    val entries: List<FrameEntry>,
    val everyLine: List<FrameEntry> = entries,
    private val words: RequestWords = RequestWords(),
    internal val chosen: Set<FrameEntry> = emptySet(),
    internal val said: SaidWords? = null
) {
    /** The lines that write words of the thing, unless another writes the same ones and more; all when none does. */
    fun fitting(): List<FrameEntry> {
        val ofThing = entries.associateWith { words.writtenBy(it).ofThing }.filterValues { it.isNotEmpty() }
        val sets = ofThing.values.distinct()
        val widest = sets.filterNot { one -> sets.any { it.size > one.size && it.containsAll(one) } }
        return entries.filter { ofThing[it] in widest }.ifEmpty { entries }
    }

    /** Whether [line] writes every word of the thing. */
    fun isWhole(line: FrameEntry): Boolean = words.isWholeThingIn(words.writtenBy(line))

    /** The lines [line] is not told from, when it is changed and those [beside] it too. */
    fun rivalsOf(line: FrameEntry, beside: List<FrameEntry> = emptyList()): List<FrameEntry> {
        if (line in chosen) return emptyList()

        val own = words.writtenBy(line)
        val changed = (beside + line).map(words::writtenBy)

        return entries.filter { it != line }.filter { other ->
            val its = words.writtenBy(other)
            saysAsMuch(its, own) || (chosen.isEmpty() && saysWhatIsMissing(its, own, changed))
        }
    }

    // "Lena's payment is done", Lena's of May changed: her payment of June writes "Lena" too, and Marta's does not.
    private fun saysAsMuch(other: LineWords, line: LineWords): Boolean = other.all.containsAll(line.all)

    // "The garage invoice", the plumber's invoice changed: the garage door writes "garage", and that no changed line
    // does. But of "my visit of the 28th about the lease", the visit of the 28th is it, whatever writes the lease.
    private fun saysWhatIsMissing(other: LineWords, line: LineWords, changed: List<LineWords>): Boolean =
        isMissing(other, changed) && !line.pointsPast(other)

    private fun isMissing(other: LineWords, lines: List<LineWords>): Boolean =
        !lines.flatMap { it.ofThing }.containsAll(other.ofThing)

    /** The lines that write a word of the thing that [line] does not. */
    fun sayingMoreThan(line: FrameEntry): List<FrameEntry> =
        entries.filter { isMissing(words.writtenBy(it), listOf(words.writtenBy(line))) }

    /** Whether the request writes no word of [line], or only words that every line has: a title is over them all. */
    fun isUnsaid(line: FrameEntry): Boolean {
        val ofEach = entries.map { words.writtenBy(it).all }
        return words.writtenBy(line).all.all { word -> ofEach.size > 1 && ofEach.all { word in it } }
    }

    /** Whether a line writes a word of the thing: with none, nothing shows that the thing is one of them. */
    fun hasWordOfThing(): Boolean = entries.any { words.writtenBy(it).ofThing.isNotEmpty() }

    /** The one line that writes a name the request does, when it is told from the others; null when none is. */
    fun named(): FrameEntry? = entries.singleOrNull(words::isNamedIn)?.takeIf { rivalsOf(it).isEmpty() }

    /**
     * The line that a change of [old], which is none of them, to [new] writes there again: of those that write a word
     * of the thing it adds, the one that writes most of what it adds, or the one chosen; null when none does.
     */
    fun copiedIn(old: String, new: String): FrameEntry? {
        if (LinePlace.copied(entries, old) { it }.isNotEmpty()) return null
        val had = FrameWords.everyOf(old)
        val added = (RequestWords.longOf(new) + FrameWords.namesSaidIn(new)).filterNot { FrameWords.holds(had, it) }

        val copied = entries.associateWith { line ->
            val own = FrameWords.everyOf(line.line)
            added.filter { FrameWords.holds(own, it) }
        }

        return copied
            .filterValues { it.any(words::isOfThing) }
            .maxWithOrNull(compareBy({ it.value.size }, { it.key in chosen }))
            ?.key
    }

    /** The same request, of those lines alone that are [kept]. */
    fun only(kept: (FrameEntry) -> Boolean): CandidateLines =
        CandidateLines(entries.filter(kept), everyLine.filter(kept), words, chosen, said)

    internal companion object {
        /** The lines of [note] by the words of a request: see [RequestWords.of]. */
        fun of(
            thing: String,
            rest: String,
            note: FrameCandidates.Candidate,
            shown: List<FrameCandidates.Candidate>,
            today: String?,
            chosen: Set<FrameEntry> = emptySet()
        ): CandidateLines = CandidateLines(
            note.entries,
            NoteEntries.placedIn(note.body),
            RequestWords.of(thing, rest, note, shown, today),
            chosen,
            SaidWords(thing, rest)
        )
    }
}
