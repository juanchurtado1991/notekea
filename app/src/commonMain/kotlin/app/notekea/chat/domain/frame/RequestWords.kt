package app.notekea.chat.domain.frame

/**
 * The words of a request that may tell one line of a note from another. A plain one of three letters or fewer never
 * does, unless it is a name or a code: "gym" is as rare in a short note as "the".
 *
 * - [long]: its words of four letters or more, a name's too, which a line may write with a capital or without; with
 *   them those it joins by hyphens and, of the thing alone, numbers and codes, any part of which a line may write: "the
 *   one at 10" is at 10:00.
 * - [names]: its names, initials, numbers and codes. A line has to write them as such, and a code whole, which matters
 *   for the short ones: a name of four letters or more is among the [long] too.
 * - [days]: the day or the month its thing is told by, known by the date of the line.
 *
 * [thing] holds those of the first two that are of the thing, but for the words of the note's title, which are over
 * every line; the day is always the thing's. [sameWords] are those of [SaidWords].
 */
internal class RequestWords(
    private val long: Set<String> = emptySet(),
    private val names: Set<String> = emptySet(),
    private val thing: Set<String> = emptySet(),
    private val sameWords: Set<Pair<String, String>> = emptySet(),
    private val days: AskedDays? = null
) {
    /** Those [line] writes, itself or by its headings, and those it has a word alike of. */
    fun writtenBy(line: FrameEntry): LineWords {
        val every = FrameWords.everyOf(line.label)
        val same = sameWords.filter { (_, its) -> its in every }.map { (said, _) -> said }.toSet()

        val all = (long intersect (every + same)) +
            (names intersect FrameWords.namesOf(line.label)) +
            setOfNotNull(DAY.takeIf { days?.isWrittenIn(line.label) == true })

        val ofThing = all.filter { it == DAY || it in thing }.toSet()
        val pointing = ofThing.filter { it == DAY || it in names }.toSet()

        // A word the request says is no other in another form: in "Luisa's visit, after Luis's", Luisa is not Luis.
        val others = every - long - names
        val alike = (thing - all).flatMap { word -> others.filter { FrameWords.isAlike(it, word) }.map { word to it } }
        return LineWords(all, ofThing, pointing, alike.toSet())
    }

    /** Whether [line] writes every word of the thing; those of its day, by the date. */
    fun isWholeThingIn(line: LineWords): Boolean {
        val byDate = if (DAY in line.ofThing) FrameWords.everyOf(days?.words.orEmpty()) else emptySet()
        return line.ofThing.isNotEmpty() && line.ofThing.containsAll(thing - byDate)
    }

    /** Whether [line] writes a name of the request; a figure is no name. */
    fun isNamedIn(line: FrameEntry): Boolean =
        (names intersect FrameWords.namesOf(line.label)).any { name -> name.any { it.isLetter() } }

    /** Whether [word] is one of the thing's, or alike. */
    fun isOfThing(word: String): Boolean = FrameWords.holds(thing, word)

    internal companion object {
        // Stands among the words for the day they tell; no word is written so.
        private const val DAY = "📅"

        /**
         * The words of a request, as it [said] them, for the lines of [note]; those for its thing alone tell a day, on
         * [today].
         *
         * The first word of a sentence has a capital whatever it is. Outside the thing it tells nothing, "Mark" in
         * "Mark the invoice as paid", unless it is a code. In the thing a long one counts as any other, and a short one
         * when a line of the note shows it is a name.
         *
         * A long word outside the thing counts when no more lines of the notes [shown] write it than the commonest of
         * the words that name the thing and its [note]: "labour" does beside "budget", and "with" is in many more. One
         * with a figure is not looked for in parts, as it may be the new value: "to 3" is no line at 3:30.
         */
        fun of(
            said: SaidWords,
            note: FrameCandidates.Candidate,
            shown: List<FrameCandidates.Candidate>,
            today: String?
        ): RequestWords {
            val texts = shown.flatMap { it.body + it.path.bare() }
            val every = texts.map { FrameWords.everyOf(it) }
            val timesOf = { word: String -> every.count { FrameWords.holds(it, word) } }

            val title = FrameWords.of("${note.path.bare()}\n${note.title}")
            val inThing = FrameWords.everyOf(said.thing)
            val longInThing = longOf(said.thing)
            val both = "${said.thing}\n${said.request}"

            // The short names a sentence of the thing opens with, which no capital tells from "The".
            val opening = (FrameWords.namesOf(both) - longInThing)
                .filter { it in inThing && isNameIn(it, note, texts + said.request) }

            val names = FrameWords.namesSaidIn(both) + opening
            val namesInThing = names intersect inThing

            val mostTimes = (longInThing + title).maxOfOrNull(timesOf) ?: 0
            val longOutside = longOf(FrameWords.withoutOpeners(said.request))
                .filter { word -> word.none { it.isDigit() } && timesOf(word) <= mostTimes }

            return RequestWords(
                longInThing + longOutside,
                names,
                (longInThing + namesInThing).filterNot { FrameWords.holds(title, it) }.toSet(),
                said.sameWords,
                AskedDays(said.thing, today)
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
