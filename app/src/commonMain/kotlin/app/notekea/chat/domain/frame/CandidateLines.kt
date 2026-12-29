package app.notekea.chat.domain.frame

/**
 * The [entries] of a note a request could be about, and which of them its words mean. Before the turn, the one that
 * fits alone ([fitting]) and writes every word of the thing ([isWhole]) is settled. One the turn changes is asked about
 * with its rivals ([rivalsOf]): when, and when not, is listed in `UnsettledEnd`.
 *
 * The words used here and there: the **thing** is what the request is about, "the dentist" in "move the dentist to
 * 11:00". The note it is about is **meant**. A line is **told** from another when the request's words show it is not
 * that one. The lines left **open** are those the person must choose between.
 *
 * A line writes a word as it is, or does not write it. One **alike**, beginning the same ([FrameWords.isAlike]) as
 * "tomato" for "tomatoes" but "Luisa" for "Luis" too, is not written until both have one basic form, as the model
 * writes it (`LineDoubts`). Until then it is enough to offer the line, and never to settle it.
 *
 * The words come from the [wording] of the request. The lines the person has [chosen] are kept, and [everyLine] of the
 * note, a paragraph as much as an entry.
 */
class CandidateLines internal constructor(
    val entries: List<FrameEntry>,
    val everyLine: List<FrameEntry> = entries,
    private val words: RequestWords = RequestWords(),
    internal val chosen: Set<FrameEntry> = emptySet(),
    internal val wording: Wording? = null
) {
    /**
     * The lines that write words of the thing, or some alike, unless another has the same ones and more; of those, the
     * ones that write each as it is, when any does. All when none has one.
     */
    fun fitting(): List<FrameEntry> {
        val mentioned = entries.associateWith { wordsIn(it).mentioned }.filterValues { it.isNotEmpty() }
        val sets = mentioned.values.distinct()
        val widest = sets.filterNot { one -> sets.any { it.size > one.size && it.containsAll(one) } }

        val fits = entries.filter { mentioned[it] in widest }
        return fits.filterNot(::mayBeOfAnother).ifEmpty { fits }.ifEmpty { entries }
    }

    /** Whether [line] writes every word of the thing. */
    fun isWhole(line: FrameEntry): Boolean = words.isWholeThingIn(wordsIn(line))

    /**
     * The lines [line] is not told from, when it is changed and those [beside] it too. A word of the thing it lacks is
     * no sign of another when the thing is the line [chosen], or [line] points to it past the other: of "my visit of
     * the 28th about the lease", the visit of the 28th is it, whatever writes the lease.
     */
    fun rivalsOf(line: FrameEntry, beside: List<FrameEntry> = emptyList()): List<FrameEntry> {
        if (line in chosen) return emptyList()
        val others = entries.filter { it != line }
        if (mayBeOfAnother(line)) return others

        val own = wordsIn(line)
        val changed = (beside + line).flatMap { wordsIn(it).ofThing }

        // Told by no word that tells a line, it is still when the request says the whole of it: not from another said
        // whole, nor from one that writes all it does.
        val whole = if (writesNoneTelling(own)) words.wholeOf(line) else emptySet()

        return others.filter { other ->
            val its = wordsIn(other)
            val isThingKnown = chosen.isNotEmpty() || own.pointsPast(its)

            val isAsSaid = when {
                whole.isEmpty() -> writesAllOfRequestIn(own, its)
                else -> words.wholeOf(other).isNotEmpty() || words.writesEach(other, whole)
            }

            isAsSaid || (!isThingKnown && writesOfThingBeyond(changed, its))
        }
    }

    /** Whether [line] has a word only alike one of the thing: "Luis's visit" may not be Luisa's. */
    fun mayBeOfAnother(line: FrameEntry): Boolean = wordsIn(line).alike.isNotEmpty()

    // Judged by every word of the request. "Lena's payment is done", hers of May changed: her payment of June writes
    // "Lena" too, and Marta's does not.
    private fun writesAllOfRequestIn(line: LineWords, other: LineWords): Boolean = other.all.containsAll(line.all)

    // Judged by the words of the thing alone. "The garage invoice", the plumber's changed: the garage door writes
    // "garage", and that no [changed] line does.
    private fun writesOfThingBeyond(changed: List<String>, other: LineWords): Boolean =
        !changed.containsAll(other.ofThing)

    // The words of the request that every line writes, of two or more, which tell none, as a heading over them all.
    private val writtenByAll: Set<String> by lazy {
        val ofEach = entries.map { wordsIn(it).all }
        if (ofEach.size > 1) ofEach.reduce { one, other -> one intersect other } else emptySet()
    }

    private fun writesNoneTelling(line: LineWords): Boolean = writtenByAll.containsAll(line.all)

    /** Whether [line] writes no word of the request, but for those that every line does, nor is said whole by it. */
    fun isUnsaid(line: FrameEntry): Boolean = writesNoneTelling(wordsIn(line)) && words.wholeOf(line).isEmpty()

    /** Whether a line may write a word of the thing: with none, nothing shows that the thing is one of them. */
    fun hasWordOfThing(): Boolean = entries.any { wordsIn(it).mentioned.isNotEmpty() }

    /** The one line that writes a name the request does, when it is told from the others; null when none is. */
    fun named(): FrameEntry? = entries.singleOrNull(words::isNamedIn)?.takeIf { rivalsOf(it).isEmpty() }

    /** The words of the thing with those of the lines alike them ([LineWords.alike]). */
    internal fun alikeWords(): Set<Pair<String, String>> = entries.flatMap { wordsIn(it).alike }.toSet()

    /** What [line] writes of the request. */
    internal fun wordsIn(line: FrameEntry): LineWords = words.writtenBy(line)

    /** Whether [word] is one of the thing's, or alike. */
    internal fun isOfThing(word: String): Boolean = words.isOfThing(word)

    /** The same request, of the lines [others]. */
    fun among(others: List<FrameEntry>): CandidateLines = CandidateLines(others, everyLine, words, chosen, wording)

    /** The same request, of those lines alone that are [kept]. */
    fun only(kept: (FrameEntry) -> Boolean): CandidateLines =
        CandidateLines(entries.filter(kept), everyLine.filter(kept), words, chosen, wording)

    internal companion object {
        /** The lines of [note] by the words of a request: see [RequestWords.of]. */
        fun of(
            wording: Wording,
            note: FrameCandidates.Candidate,
            shown: List<FrameCandidates.Candidate>,
            today: String?,
            chosen: Set<FrameEntry> = emptySet(),
            sameWords: SameWords = SameWords.UNKNOWN
        ): CandidateLines = CandidateLines(
            note.entries,
            NoteEntries.placedIn(note.body),
            RequestWords.of(wording, note, shown, today, sameWords),
            chosen,
            wording
        )
    }
}
