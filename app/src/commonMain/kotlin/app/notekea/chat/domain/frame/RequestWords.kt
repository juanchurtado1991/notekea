package app.notekea.chat.domain.frame

import app.notekea.core.domain.markdown.LineMarks

/**
 * The words of a request that may tell one line of a note from another, by how a line has to write them. A plain one of
 * three letters or fewer never does, unless it is a name or a code: "gym" is as rare in a short note as "the".
 *
 * - [inAnyCase]: words of four letters or more and those joined by hyphens, which a line may write with a capital or
 *   without. Of the thing alone, its numbers and codes too, any part of which a line may write: "the one at 10" is
 *   at 10:00.
 * - [asWritten]: names, initials, numbers and codes, which a line has to write as such, and a code whole. A name of
 *   four letters or more is in both; this one matters for "Ana", and to know which words point to one line.
 * - [days]: the day or the month its thing is told by, known by the date of the line.
 *
 * None of them is a word of the note's title, nor one alike: it is over every line, so a line that writes it too is not
 * told by it. [thing] holds those of the first two that are of the thing; the day is always the thing's. [sameWords]
 * are those of [WordsTold], and [request] is each word there is, however short.
 */
internal class RequestWords(
    private val inAnyCase: Set<String> = emptySet(),
    private val asWritten: Set<String> = emptySet(),
    private val thing: Set<String> = emptySet(),
    private val sameWords: SameWords = SameWords.UNKNOWN,
    private val days: AskedDays? = null,
    private val request: Set<String> = emptySet()
) {
    /** Those [line] writes, itself or by its headings, and those it has a word alike of. */
    fun writtenBy(line: FrameEntry): LineWords {
        val every = FrameWords.everyOf(line.label)

        val all = inAnyCase.filter { said -> every.any { sameWords.isSame(said, it) } }.toSet() +
            (asWritten intersect FrameWords.namesOf(line.label)) +
            setOfNotNull(DAY.takeIf { days?.isWrittenIn(line.label) == true })

        val ofThing = all.filter { it == DAY || it in thing }.toSet()
        val pointing = ofThing.filter { it == DAY || it in asWritten }.toSet()

        // A word the request says is no other in another form: in "Luisa's visit, after Luis's", Luisa is not Luis.
        val notInRequest = every - inAnyCase - asWritten

        return LineWords(all, ofThing, pointing, SameWords.alikeIn(thing - all, notInRequest))
    }

    /**
     * The words of [line], figures aside, when the request says every one, however common: "garden spend is now 180"
     * says "Garden | 300", and one with "with" in it does not say "Oven with hood". None when it leaves one out, nor
     * when all are short, as "gym" tells no more than "the".
     */
    fun wholeOf(line: FrameEntry): Set<String> {
        val written = writtenIn(line).filterNot { word -> word.any { it.isDigit() } }.toSet()
        val isLong = FrameWords.of(written.joinToString(" ")).isNotEmpty()
        val isSaid = written.all { its -> request.any { sameWords.isSame(it, its) } }
        return if (isLong && isSaid) written else emptySet()
    }

    /** Whether [line] writes each of [words], or one alike that may be the same. */
    fun writesEach(line: FrameEntry, words: Set<String>): Boolean {
        val its = writtenIn(line)
        return words.all { word -> its.any { sameWords.mayBeSame(word, it) } }
    }

    private fun writtenIn(line: FrameEntry): Set<String> = FrameWords.everyOf(LineMarks.of(line.line).text)

    /**
     * Whether [line] writes every word of the thing. Those of its day are written by the date: "- 2026-12-04
     * session" is the whole of "december session".
     */
    fun isWholeThingIn(line: LineWords): Boolean {
        val byDate = if (DAY in line.ofThing) FrameWords.everyOf(days?.words.orEmpty()) else emptySet()
        return line.ofThing.isNotEmpty() && line.ofThing.containsAll(thing - byDate)
    }

    /** Whether [line] writes a name of the request; a figure is no name. */
    fun isNamedIn(line: FrameEntry): Boolean =
        (asWritten intersect FrameWords.namesOf(line.label)).any { name -> name.any { it.isLetter() } }

    /** Whether [word] is one of the thing's, or alike. */
    fun isOfThing(word: String): Boolean = FrameWords.holds(thing, word)

    internal companion object {
        // Stands among the words for the day they tell; no word is written so.
        private const val DAY = "📅"

        /**
         * The words of a request for the lines of [note], as its [wording] says them; those for its thing alone tell a
         * day, on [today].
         *
         * For "Move Ana's dentist visit to 11:00 with Luis", its thing "Ana's dentist visit", in the note Dentist: in
         * any case, visit and luis; as written, ana, luis and 11:00; of the thing, ana and visit. The title writes
         * dentist. "Move" opens the sentence, and "with" is in more lines than any word that names the thing.
         */
        fun of(
            wording: Wording,
            note: FrameCandidates.Candidate,
            shown: List<FrameCandidates.Candidate>,
            today: String?,
            sameWords: SameWords = SameWords.UNKNOWN
        ): RequestWords {
            val texts = shown.flatMap { it.body + it.path.bare() }
            val title = FrameWords.of("${note.path.bare()}\n${note.title}")
            val longInThing = longOf(wording.thing)

            val both = "${wording.thing}\n${wording.request}"
            val inThing = FrameWords.everyOf(wording.thing)
            val openers = (FrameWords.namesOf(both) intersect inThing) - longInThing

            val names = FrameWords.namesSaidIn(both) + openers.filter { isNameIn(it, note, texts + wording.request) }
            val telling = { words: Set<String> -> words.filterNot { FrameWords.holds(title, it) }.toSet() }

            // A word with a figure may be the new value, and is not looked for in parts: "to 3" is no line at 3:30.
            val rare = rareIn(wording.request, longInThing + title, texts)
            val outside = rare.filterNot { word -> word.any { it.isDigit() } }

            return RequestWords(
                telling(longInThing + outside),
                telling(names),
                telling(longInThing + (names intersect inThing)),
                sameWords,
                AskedDays(wording.thing, today),
                FrameWords.everyOf(both)
            )
        }

        // The first word of a sentence has a capital whatever it is, so it is no name: "Mark the invoice as paid". A
        // short one of the thing is when a line of [note] writes [word] with a capital, and none of the [texts], the
        // notes and the request, without: so "Ana" is a name, and "The" is not, though a line opens with it.
        private fun isNameIn(word: String, note: FrameCandidates.Candidate, texts: List<String>): Boolean =
            note.entries.any { word in FrameWords.namesOf(it.label) } && texts.none { word in FrameWords.smallOf(it) }

        // The long words of [request], but the first of a sentence, that no more of the [texts] write than the
        // commonest of those [naming] the thing and its note: "labour" beside "budget", and not "with", in many more.
        private fun rareIn(request: String, naming: Set<String>, texts: List<String>): List<String> {
            val every = texts.map { FrameWords.everyOf(it) }
            val timesOf = { word: String -> every.count { FrameWords.holds(it, word) } }
            val most = naming.maxOfOrNull(timesOf) ?: 0

            return longOf(FrameWords.withoutOpeners(request)).filter { timesOf(it) <= most }
        }

        /** The words of [text] that tell without their capitals: "The" is no name of three letters. */
        fun longOf(text: String): Set<String> = FrameWords.tellingOf(text.lowercase())
    }
}
