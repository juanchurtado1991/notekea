package app.notekea.chat.domain.frame

/**
 * The words of a request that may tell one line of a note from another. One of three letters or fewer never does,
 * unless it is a name or a code: "gym" is as rare in a short note as "the".
 *
 * - [long]: its words of four letters or more, which a line may write with a capital or without, a name's too.
 * - [names]: its names, initials, numbers and codes. A line has to write them as such, which matters for the short
 *   ones: a name of four letters or more is among the [long] too.
 * - [days]: the day or the month its thing is told by, known by the date of the line.
 *
 * [capitals] are those that may be a name when a line writes them only alike: the [names], and the first word of the
 * thing, "Luis" in "Luis's visit is cancelled".
 *
 * [thing] holds those of the first two that are of the thing, but for the words of the note's title, which are over
 * every line; the day is always the thing's.
 */
internal class RequestWords(
    private val long: Set<String> = emptySet(),
    private val names: Set<String> = emptySet(),
    private val capitals: Set<String> = emptySet(),
    private val thing: Set<String> = emptySet(),
    private val days: AskedDays? = null
) {
    /**
     * Those [line] writes, itself or by its headings, as they are or alike. A word that the request says is never
     * another in another form: in "Luisa's visit, after Luis's", a line of Luisa is not of Luis.
     */
    fun writtenBy(line: FrameEntry): LineWords {
        val every = FrameWords.everyOf(line.label)
        val named = FrameWords.namesOf(line.label)

        val asSaid = (long intersect every) + (names intersect named)
        val near = long.filter { FrameWords.holds(every - long - names, it) } +
            names.filter { FrameWords.holds(named - long - names, it) }

        val alike = near.toSet() - asSaid
        val all = asSaid + alike + setOfNotNull(DAY.takeIf { days?.isWrittenIn(line.label) == true })
        val ofThing = all.filter { it == DAY || it in thing }.toSet()
        return LineWords(all, alike, ofThing, ofThing.filter { it == DAY || it in names }.toSet())
    }

    /** Whether [line] writes every word of the thing; those of its day, by the date. */
    fun isWholeThingIn(line: LineWords): Boolean {
        val byDate = if (DAY in line.ofThing) FrameWords.everyOf(days?.words.orEmpty()) else emptySet()
        return line.ofThing.isNotEmpty() && line.ofThing.containsAll(thing - byDate)
    }

    /** Whether [line] writes a name of the request; a figure is no name. */
    fun isNamedIn(line: FrameEntry): Boolean {
        val called = names.filter { name -> name.any { it.isLetter() } }
        return FrameWords.namesOf(line.label).any { FrameWords.holds(called, it) }
    }

    /** Whether [word] may be a name. */
    fun isCapital(word: String): Boolean = word in capitals

    /** Whether [word] is one of the thing's. */
    fun isOfThing(word: String): Boolean = FrameWords.holds(thing, word)

    internal companion object {
        // Stands among the words for the day they tell; no word is written so.
        private const val DAY = "📅"

        /**
         * The words of a request for its [thing], which alone tell a day on [today], and of the [rest] of it, for the
         * lines of [note].
         *
         * The first word of a sentence has a capital whatever it is. Outside the thing it tells nothing, "Mark" in
         * "Mark the invoice as paid", unless it is a code. In the thing a long one counts as any other, and a short one
         * when a line of the note shows it is a name.
         *
         * A long word of the rest counts when no more lines of the notes [shown] write it than the commonest of the
         * words that name the thing and its [note]: "labour" does beside "budget", and "with" is in many more.
         */
        fun of(
            thing: String,
            rest: String,
            note: FrameCandidates.Candidate,
            shown: List<FrameCandidates.Candidate>,
            today: String?
        ): RequestWords {
            val texts = shown.flatMap { it.body + it.path.bare() }
            val every = texts.map { FrameWords.everyOf(it) }
            val timesOf = { word: String -> every.count { FrameWords.holds(it, word) } }

            val title = FrameWords.of("${note.path.bare()}\n${note.title}")
            val own = longOf(thing)
            val inThing = FrameWords.everyOf(thing)
            val said = "$thing\n$rest"

            val opening = (FrameWords.namesOf(said) - own)
                .filter { FrameWords.holds(inThing, it) && isNameIn(it, note, texts + rest) }

            val names = FrameWords.namesSaidIn(said) + opening
            val named = names.filter { FrameWords.holds(inThing, it) }
            val most = (own + title).maxOfOrNull(timesOf) ?: 0

            return RequestWords(
                own + longOf(FrameWords.withoutOpeners(rest)).filter { timesOf(it) <= most },
                names,
                names + FrameWords.namesOf(thing),
                (own + named).filterNot { FrameWords.holds(title, it) }.toSet(),
                AskedDays(thing, today)
            )
        }

        // Whether a line of [note] writes [word] with a capital, and none of the [texts], the notes and the request,
        // without: so "Ana" is a name, and "The" is not, though a line opens with it.
        private fun isNameIn(word: String, note: FrameCandidates.Candidate, texts: List<String>): Boolean =
            note.entries.any { word in FrameWords.namesOf(it.label) } && texts.none { word in FrameWords.smallOf(it) }

        /** The words of [text] that tell without their capitals: "The" is no name of three letters. */
        fun longOf(text: String): Set<String> = FrameWords.tellingOf(text.lowercase())
    }
}
