package app.notekea.chat.domain.frame

/**
 * The words of a request that may tell one line of a note from another. One of three letters or fewer never does,
 * unless it is a name or a code: "gym" is as rare in a short note as "the".
 *
 * - [long]: its words of four letters or more, a name too, in any case.
 * - [names]: its names of three letters or more, initials, numbers and codes, which a line has to write as such.
 * - [days]: the day or the month its thing is told by, known by the date of the line.
 *
 * [thing] holds those of the first two that are of the thing, whose day is always its own.
 */
internal class RequestWords(
    private val long: Set<String> = emptySet(),
    private val names: Set<String> = emptySet(),
    private val thing: Set<String> = emptySet(),
    private val days: AskedDays? = null
) {
    /** Those [line] writes, itself or by its headings. */
    fun writtenBy(line: FrameEntry): LineWords {
        val every = FrameWords.everyOf(line.label)
        val named = FrameWords.namesOf(line.label)

        val said = long.filter { FrameWords.holds(every, it) } + names.filter { FrameWords.holds(named, it) }
        val all = if (days?.isWrittenIn(line.label) == true) said + DAY else said
        val ofThing = all.filter { it == DAY || it in thing }
        return LineWords(all.toSet(), ofThing.toSet(), ofThing.filter { it == DAY || it in names }.toSet())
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

    /** Whether [word] is one of the thing's. */
    fun isOfThing(word: String): Boolean = FrameWords.holds(thing, word)

    internal companion object {
        // Stands among the words for the day they tell; no word is written so.
        private const val DAY = "📅"

        /**
         * The words of a request for its [thing], which alone tell a day on [today], and of the [rest] of it, for the
         * lines of [note].
         *
         * The first word of a sentence tells nothing, "Mark" in "Mark the invoice as paid", unless it is of the thing.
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
            val every = shown.flatMap { it.body + it.path.bare() }.map { FrameWords.everyOf(it) }
            val timesOf = { word: String -> every.count { FrameWords.holds(it, word) } }

            val title = FrameWords.of("${note.path.bare()}\n${note.title}")
            val own = longOf(thing)
            val names = FrameWords.namesSaidIn("$thing\n$rest")
            val named = FrameWords.everyOf(thing).let { said -> names.filter { FrameWords.holds(said, it) } }
            val most = (own + title).maxOfOrNull(timesOf) ?: 0

            return RequestWords(
                own + longOf(rest).filter { timesOf(it) <= most },
                names,
                (own + named + FrameWords.tellingOf(thing)).filterNot { FrameWords.holds(title, it) }.toSet(),
                AskedDays(thing, today)
            )
        }

        /** The words of [text] that tell without their capitals: "The" is no name of three letters. */
        fun longOf(text: String): Set<String> = FrameWords.tellingOf(text.lowercase())
    }
}
