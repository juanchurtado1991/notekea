package app.notekea.chat.domain.frame

/**
 * Which of [lines], the entries of a note whose every line is [written], a request may be about, told by its own
 * [words] and [days] alone, those [needed] being of its thing. A line is told from the others when none of them writes
 * every word of the request it writes: "Lena's" is one payment, and "the payment" is any.
 */
class AskedLine internal constructor(
    val lines: List<FrameEntry>,
    val written: List<FrameEntry> = lines,
    private val words: Set<String> = emptySet(),
    private val needed: Set<String> = emptySet(),
    private val days: AskedDays? = null
) {
    /** The other lines [line] is not told from: every one of them, when the request writes none of its words. */
    fun rivalsOf(line: FrameEntry): List<FrameEntry> {
        val own = toldOf(line)
        return lines.filter { it != line && toldOf(it).containsAll(own) }
    }

    /** The lines the request writes words of, but for those another writes more of; all when it writes none. */
    fun fitting(): List<FrameEntry> {
        val told = lines.associateWith(::toldOf).filterValues { it.isNotEmpty() }
        val sets = told.values.distinct()
        val most = sets.filterNot { one -> sets.any { it.size > one.size && it.containsAll(one) } }
        return lines.filter { told[it] in most }.ifEmpty { lines }
    }

    /** Those told by something that [line] does not write. */
    fun beyond(line: FrameEntry): List<FrameEntry> {
        val own = toldOf(line)
        return lines.filterNot { own.containsAll(toldOf(it)) }
    }

    /** Whether the request writes a word of [line]. */
    fun isTold(line: FrameEntry): Boolean = toldOf(line).isNotEmpty()

    /** Whether [line] writes every word that names the thing, those of its day by the date. */
    fun isWhole(line: FrameEntry): Boolean {
        val told = toldOf(line)
        val byDate = if (DAY in told) FrameWords.everyOf(days?.words.orEmpty()) else emptySet()
        return told.isNotEmpty() && told.containsAll(needed - byDate)
    }

    /** The same request, of those lines alone that are [kept]. */
    fun only(kept: (FrameEntry) -> Boolean): AskedLine = AskedLine(lines.filter(kept), written, words, needed, days)

    private fun toldOf(line: FrameEntry): Set<String> {
        val written = FrameWords.everyOf(line.label)
        val told = words.filterTo(mutableSetOf()) { FrameWords.holds(written, it) }
        return if (days?.isWrittenIn(line.line) == true) told + DAY else told
    }

    internal companion object {
        // Stands among the words for the day they tell; no word is written so.
        private const val DAY = "📅"

        /**
         * What a request says of a line of [note]: the words for its [thing], which alone tell a day on [today], and
         * the [rest] of it; none that the note's name writes is needed. A short word tells one only when it is the
         * rarest of the thing's in the notes [shown]: "gym" is and "the" is not, nor "la" where no visit is written.
         * One of the rest that is no name, only when no other note writes it: "with" is in many.
         */
        fun of(
            thing: String,
            rest: String,
            note: FrameCandidates.Candidate,
            shown: List<FrameCandidates.Candidate>,
            today: String?
        ): AskedLine {
            val named = FrameWords.everyOf("${note.path.bare()}\n${note.title}")
            val needed = FrameWords.tellingOf(thing).filterNot { FrameWords.holds(named, it) }.toSet()
            val names = FrameWords.namesOf(rest)
            val others = shown.filter { it.path != note.path }.flatMap(::wordsOf).flatten().toSet()
            val told = FrameWords.tellingOf(rest).filter { it in names || !FrameWords.holds(others, it) }
            val words = FrameWords.tellingOf(thing) + told + setOfNotNull(rarestOf(thing, shown))
            return AskedLine(note.entries, NoteEntries.placedIn(note.body), words, needed, AskedDays(thing, today))
        }

        private fun rarestOf(thing: String, shown: List<FrameCandidates.Candidate>): String? {
            val written = shown.flatMap(::wordsOf)
            val times = FrameWords.everyOf(thing).groupBy { word -> written.count { FrameWords.holds(it, word) } }
            return times.minByOrNull { it.key }?.value?.singleOrNull()
        }

        // The words of each line of [note], and of its path.
        private fun wordsOf(note: FrameCandidates.Candidate): List<Set<String>> =
            (note.body + note.path.bare()).map { FrameWords.everyOf(it) }
    }
}
