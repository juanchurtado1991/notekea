package app.notekea.chat.domain.frame

/**
 * The words of a request that may tell one line of a note from another: the [plain] long ones, its [names] and codes,
 * and the [days] its thing is told by. Those of its thing are [ofThing] too.
 */
internal class RequestWords(
    private val plain: Set<String> = emptySet(),
    private val names: Set<String> = emptySet(),
    private val ofThing: Set<String> = emptySet(),
    private val days: AskedDays? = null
) {
    /** Those [line] writes, itself or by its headings: a name only as one, and the day by its date. */
    fun writtenBy(line: FrameEntry): LineWords {
        val written = FrameWords.everyOf(line.label)
        val named = FrameWords.namesOf(line.label)

        val said = plain.filter { FrameWords.holds(written, it) } + names.filter { FrameWords.holds(named, it) }
        val all = if (days?.isWrittenIn(line.label) == true) said + DAY else said
        val thing = all.filter { it == DAY || it in ofThing }
        return LineWords(all.toSet(), thing.toSet(), thing.filter { it == DAY || it in names }.toSet())
    }

    /** Whether [line] writes every word of the thing; those of its day, by the date. */
    fun isWholeThingIn(line: LineWords): Boolean {
        val byDate = if (DAY in line.ofThing) FrameWords.everyOf(days?.words.orEmpty()) else emptySet()
        return line.ofThing.isNotEmpty() && line.ofThing.containsAll(ofThing - byDate)
    }

    /** Whether [line] writes a name of the request; a figure is no name. */
    fun isNamedIn(line: FrameEntry): Boolean {
        val called = names.filter { name -> name.any { it.isLetter() } }
        return FrameWords.namesOf(line.label).any { FrameWords.holds(called, it) }
    }

    /** Whether [word] is one of the thing's. */
    fun isOfThing(word: String): Boolean = FrameWords.holds(ofThing, word)

    internal companion object {
        // Stands among the words for the day they tell; no word is written so.
        private const val DAY = "📅"

        /**
         * The words of a request for its [thing], which alone tell a day on [today], and of the [rest] of it, for the
         * lines of [note].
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
            val every = shown.flatMap { it.body + it.path.bare() }.map { FrameWords.everyOf(it) }
            val timesOf = { word: String -> every.count { FrameWords.holds(it, word) } }

            val title = FrameWords.of("${note.path.bare()}\n${note.title}")
            val own = longOf(thing)
            val names = FrameWords.namesSaidIn("$thing\n$rest")
            val named = FrameWords.everyOf(thing).let { said -> names.filter { FrameWords.holds(said, it) } }
            val most = (own + title).maxOfOrNull(timesOf) ?: 0

            return RequestWords(
                own + longOf(FrameWords.withoutOpeners(rest)).filter { timesOf(it) <= most },
                names,
                (own + named).filterNot { FrameWords.holds(title, it) }.toSet(),
                AskedDays(thing, today)
            )
        }

        /** The words of [text] that tell without their capitals: "The" is no name of three letters. */
        fun longOf(text: String): Set<String> = FrameWords.tellingOf(text.lowercase())
    }
}
