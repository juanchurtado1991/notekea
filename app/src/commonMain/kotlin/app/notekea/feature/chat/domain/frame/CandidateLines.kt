package app.notekea.feature.chat.domain.frame

/** The "thing" is what the request is about; "alike" words ("Luisa"/"Luis") may offer a line, never settle it. */
class CandidateLines internal constructor(
    val entries: List<FrameEntry>,
    val everyLine: List<FrameEntry> = entries,
    private val words: RequestWords = RequestWords(),
    internal val chosen: Set<FrameEntry> = emptySet(),
    internal val wording: Wording? = null
) {
    fun fitting(): List<FrameEntry> {
        val mentioned = entries.associateWith { wordsIn(it).mentioned }.filterValues { it.isNotEmpty() }
        val sets = mentioned.values.distinct()
        val widest = sets.filterNot { one -> sets.any { it.size > one.size && it.containsAll(one) } }

        val fits = entries.filter { mentioned[it] in widest }
        return fits.filterNot(::mayBeOfAnother).ifEmpty { fits }.ifEmpty { entries }
    }

    fun isWhole(line: FrameEntry): Boolean = words.isWholeThingIn(wordsIn(line))

    fun rivalsOf(line: FrameEntry, beside: List<FrameEntry> = emptyList()): List<FrameEntry> {
        if (line in chosen) return emptyList()
        val others = entries.filter { it != line }
        if (mayBeOfAnother(line)) return others

        val own = wordsIn(line)
        val changed = (beside + line).flatMap { wordsIn(it).ofThing }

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

    fun mayBeOfAnother(line: FrameEntry): Boolean = wordsIn(line).alike.isNotEmpty()

    private fun writesAllOfRequestIn(line: LineWords, other: LineWords): Boolean = other.all.containsAll(line.all)

    private fun writesOfThingBeyond(changed: List<String>, other: LineWords): Boolean =
        !changed.containsAll(other.ofThing)

    private val writtenByAll: Set<String> by lazy {
        val ofEach = entries.map { wordsIn(it).all }
        if (ofEach.size > 1) ofEach.reduce { one, other -> one intersect other } else emptySet()
    }

    private fun writesNoneTelling(line: LineWords): Boolean = writtenByAll.containsAll(line.all)

    fun isUnsaid(line: FrameEntry): Boolean = writesNoneTelling(wordsIn(line)) && words.wholeOf(line).isEmpty()

    fun hasWordOfThing(): Boolean = entries.any { wordsIn(it).mentioned.isNotEmpty() }

    fun named(): FrameEntry? = entries.singleOrNull(words::isNamedIn)?.takeIf { rivalsOf(it).isEmpty() }

    internal fun alikeWords(): Set<Pair<String, String>> = entries.flatMap { wordsIn(it).alike }.toSet()

    internal fun wordsIn(line: FrameEntry): LineWords = words.writtenBy(line)

    internal fun isOfThing(word: String): Boolean = words.isOfThing(word)

    fun among(others: List<FrameEntry>): CandidateLines = CandidateLines(others, everyLine, words, chosen, wording)

    fun only(kept: (FrameEntry) -> Boolean): CandidateLines =
        CandidateLines(entries.filter(kept), everyLine.filter(kept), words, chosen, wording)

    internal companion object {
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
