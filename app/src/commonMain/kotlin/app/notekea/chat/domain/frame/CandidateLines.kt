package app.notekea.chat.domain.frame

/**
 * The [entries] of a note a request could be about, and which of them its words mean.
 *
 * The words used here and around: the **thing** is what the request is about, "the dentist" in "move the dentist to
 * 11:00". The note it is about is **meant**. A line is **told** from another when the request's words show it is not
 * that one. The lines left **open** are those the person must choose between.
 *
 * A line writes a word as it is, or does not write it. One **alike**, "tomato" for "tomatoes" but "Luisa" for "Luis"
 * too, is not written until the model says both are one word (`LineDoubts`).
 *
 * 1. Before the turn, the line that fits alone ([fitting]) and writes every word of the thing ([isWhole]) is settled.
 * 2. Any other line the turn changes is asked about (`TaskFrame.doubting`) when it has rivals, the lines it is not told
 *    from ([rivalsOf]). For one of three reasons:
 *    - it has a word only alike one of the thing, so it may be of another ([mayBeOfAnother]): every line is its rival;
 *    - the other writes all the words of the request it writes ([saysAsMuch]): every line, when it writes none;
 *    - the other writes a word of the thing no changed line does ([saysWhatIsMissing]).
 * 3. A line the person has [chosen] has no rival. While one is chosen the last reason holds for no line: the thing is
 *    the chosen one, so a word missing is no sign of another. This is for a line chosen for an earlier message or in an
 *    answer: after a click on one for the newest, nothing is asked.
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

    /** The lines [line] is not told from, when it is changed and those [beside] it too. */
    fun rivalsOf(line: FrameEntry, beside: List<FrameEntry> = emptyList()): List<FrameEntry> {
        if (line in chosen) return emptyList()
        val others = entries.filter { it != line }
        if (mayBeOfAnother(line)) return others

        val own = wordsIn(line)
        val changed = (beside + line).flatMap { wordsIn(it).ofThing }

        return others.filter { other ->
            val its = wordsIn(other)
            saysAsMuch(its, own) || (chosen.isEmpty() && saysWhatIsMissing(its, own, changed))
        }
    }

    /** Whether [line] has a word only alike one of the thing: "Luis's visit" may not be Luisa's. */
    fun mayBeOfAnother(line: FrameEntry): Boolean = wordsIn(line).alike.isNotEmpty()

    // "Lena's payment is done", Lena's of May changed: her payment of June writes "Lena" too, and Marta's does not.
    private fun saysAsMuch(other: LineWords, line: LineWords): Boolean = other.all.containsAll(line.all)

    // "The garage invoice", the plumber's changed: the garage door writes "garage", and that no changed line does.
    private fun saysWhatIsMissing(other: LineWords, line: LineWords, changed: List<String>): Boolean {
        // Of "my visit of the 28th about the lease", the visit of the 28th is it, whatever writes the lease.
        if (line.pointsPast(other)) return false
        return !changed.containsAll(other.ofThing)
    }

    // The words of the request that every line writes, of two or more, which tell none: a title is over them all.
    private val writtenByAll: Set<String> by lazy {
        val ofEach = entries.map { wordsIn(it).all }
        if (ofEach.size > 1) ofEach.reduce { one, other -> one intersect other } else emptySet()
    }

    /** Whether [line] writes no word of the request, but for those that every line does. */
    fun isUnsaid(line: FrameEntry): Boolean = writtenByAll.containsAll(wordsIn(line).all)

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

    /** The same request, of those lines alone that are [kept]. */
    fun only(kept: (FrameEntry) -> Boolean): CandidateLines =
        CandidateLines(entries.filter(kept), everyLine.filter(kept), words, chosen, said)

    internal companion object {
        /** The lines of [note] by the words of a request: see [RequestWords.of]. */
        fun of(
            said: SaidWords,
            note: FrameCandidates.Candidate,
            shown: List<FrameCandidates.Candidate>,
            today: String?,
            chosen: Set<FrameEntry> = emptySet()
        ): CandidateLines = CandidateLines(
            note.entries,
            NoteEntries.placedIn(note.body),
            RequestWords.of(said, note, shown, today),
            chosen,
            said
        )
    }
}
