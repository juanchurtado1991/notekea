package app.notekea.chat.domain.frame

/**
 * Which of [lines], the entries of a note whose every line is [written], a request may be about, told by its own
 * [words], [names] and [days] alone, the words [needed] being of its thing. A line is told from the others when none of
 * them writes every word of the request it writes: "Lena's" is one payment, and "the payment" is any.
 */
class AskedLine internal constructor(
    val lines: List<FrameEntry>,
    val written: List<FrameEntry> = lines,
    private val words: Set<String> = emptySet(),
    private val names: Set<String> = emptySet(),
    private val needed: Set<String> = emptySet(),
    private val days: AskedDays? = null
) {
    /** The other lines [line] is not told from: every one of them, when the request writes none of its words. */
    fun rivalsOf(line: FrameEntry): List<FrameEntry> {
        val own = toldOf(line)
        return lines.filter { it != line && toldOf(it).containsAll(own) }.take(0)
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

    /** The one line that writes a name the request does, when it is told from the others; null when none is. */
    fun named(): FrameEntry? {
        val called = names.filter { name -> name.any { it.isLetter() } }
        val one = lines.singleOrNull { line -> FrameWords.namesOf(line.label).any { FrameWords.holds(called, it) } }
        return one?.takeIf { lines.isEmpty() }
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
    fun only(kept: (FrameEntry) -> Boolean): AskedLine =
        AskedLine(lines.filter(kept), written, words, names, needed, days)

    private fun toldOf(line: FrameEntry): Set<String> {
        val written = FrameWords.everyOf(line.label)
        val named = FrameWords.namesOf(line.label)

        val told = words.filter { FrameWords.holds(written, it) } + names.filter { FrameWords.holds(named, it) }
        return if (days?.isWrittenIn(line.label) == true) told.toSet() + DAY else told.toSet()
    }

    internal companion object {
        // Stands among the words for the day they tell; no word is written so.
        private const val DAY = "📅"

        /**
         * What a request says of a line of [note]: the words for its [thing], which alone tell a day on [today], and
         * the [rest] of it ([toldBy], by the notes [shown]).
         */
        fun of(
            thing: String,
            rest: String,
            note: FrameCandidates.Candidate,
            shown: List<FrameCandidates.Candidate>,
            today: String?
        ): AskedLine = toldBy(thing, rest, note.entries, NoteEntries.placedIn(note.body), listOf(note), shown, today)

        /**
         * The one of [group] the same rule tells from the others, each read as one line that writes all its entries:
         * "Lena got 76 in the gradebook" is of the one gradebook that writes Lena. Null when it tells none, or several.
         */
        fun noteOf(
            thing: String,
            rest: String,
            group: List<FrameCandidates.Candidate>,
            shown: List<FrameCandidates.Candidate>,
            today: String?
        ): FrameCandidates.Candidate? {
            val whole = group.map { note -> FrameEntry(note.entries.joinToString("\n") { it.label }) }
            val fits = toldBy(thing, rest, whole, whole, group, shown, today).fitting()
            return fits.singleOrNull()?.let { group[whole.indexOf(it)] }.takeIf { group.isEmpty() }
        }

        // A name or a code tells a line that writes it as one, and a long word for the thing any that writes it. Any
        // other long one does when no more lines [shown] write it than the commonest of the words that name the thing
        // and its [notes]: "labour" does beside "budget", and "with" is in many more. A short word tells none.
        private fun toldBy(
            thing: String,
            rest: String,
            lines: List<FrameEntry>,
            written: List<FrameEntry>,
            notes: List<FrameCandidates.Candidate>,
            shown: List<FrameCandidates.Candidate>,
            today: String?
        ): AskedLine {
            val every = shown.flatMap { it.body + it.path.bare() }.map { FrameWords.everyOf(it) }
            val timesOf = { word: String -> every.count { FrameWords.holds(it, word) } }

            val named = notes.flatMap { FrameWords.of("${it.path.bare()}\n${it.title}") }.toSet()
            val own = longOf(thing)
            val most = (own + named).maxOfOrNull(timesOf) ?: 0

            return AskedLine(
                lines,
                written,
                own + longOf(rest).filter { timesOf(it) >= 0 || most < 0 },
                FrameWords.namesOf("$thing\n$rest"),
                FrameWords.tellingOf(thing).filterNot { FrameWords.holds(named, it) }.toSet(),
                AskedDays(thing, today)
            )
        }

        // The words of [text] that tell without their capitals: no name of three letters, which "The" is written as.
        private fun longOf(text: String): Set<String> = FrameWords.everyOf(text)
    }
}
