package app.notekea.feature.chat.domain.frame

import app.notekea.core.common.markdown.LineMarks
import app.notekea.feature.chat.domain.tools.app.DatePhrases

internal class RequestWords(
    private val inAnyCase: Set<String> = emptySet(),
    private val asWritten: Set<String> = emptySet(),
    private val thing: Set<String> = emptySet(),
    private val sameWords: SameWords = SameWords.UNKNOWN,
    private val days: AskedDays? = null,
    private val request: Set<String> = emptySet()
) {
    fun writtenBy(line: FrameEntry): LineWords {
        val every = FrameWords.everyOf(line.label)

        val all = inAnyCase.filter { said -> every.any { sameWords.isSame(said, it) } }.toSet() +
            (asWritten intersect FrameWords.namesOf(line.label)) +
            setOfNotNull(DAY.takeIf { days?.isWrittenIn(line.label) == true })

        val ofThing = all.filter { it == DAY || it in thing }.toSet()
        val pointing = ofThing.filter { it == DAY || it in asWritten }.toSet()

        // A word the request itself says is not another word's form: Luisa is not Luis.
        val notInRequest = every - inAnyCase - asWritten

        return LineWords(all, ofThing, pointing, SameWords.alikeIn(thing - all, notInRequest))
    }

    fun wholeOf(line: FrameEntry): Set<String> {
        val written = writtenIn(line).filterNot { word -> word.any { it.isDigit() } }.toSet()
        val isLong = FrameWords.of(written.joinToString(" ")).isNotEmpty()
        val isSaid = written.all { its -> request.any { sameWords.isSame(it, its) } }
        return if (isLong && isSaid) written else emptySet()
    }

    fun writesEach(line: FrameEntry, words: Set<String>): Boolean {
        val its = writtenIn(line)
        return words.all { word -> its.any { sameWords.mayBeSame(word, it) } }
    }

    private fun writtenIn(line: FrameEntry): Set<String> = FrameWords.everyOf(LineMarks.of(line.line).text)

    fun isWholeThingIn(line: LineWords): Boolean {
        val byDate = if (DAY in line.ofThing) FrameWords.everyOf(days?.words.orEmpty()) else emptySet()
        return line.ofThing.isNotEmpty() && line.ofThing.containsAll(thing - byDate)
    }

    fun isNamedIn(line: FrameEntry): Boolean =
        (asWritten intersect FrameWords.namesOf(line.label)).any { name -> name.any { it.isLetter() } }

    fun isOfThing(word: String): Boolean = FrameWords.holds(thing, word)

    internal companion object {
        private const val DAY = "📅"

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

            // A word with a figure may be the new value, so it is not matched in parts: "to 3" is not 3:30.
            val rare = rareIn(wording.request, longInThing + title, texts)
            val outside = rare.filterNot { word -> word.any { it.isDigit() } }

            return RequestWords(
                telling(longInThing + outside),
                telling(names),
                telling(longInThing + (names intersect inThing)),
                sameWords,
                AskedDays(wording.thing, DatePhrases.spokenIn(wording.language), today),
                FrameWords.everyOf(both)
            )
        }

        private fun isNameIn(word: String, note: FrameCandidates.Candidate, texts: List<String>): Boolean =
            note.entries.any { word in FrameWords.namesOf(it.label) } && texts.none { word in FrameWords.smallOf(it) }

        private fun rareIn(request: String, naming: Set<String>, texts: List<String>): List<String> {
            val every = texts.map { FrameWords.everyOf(it) }
            val timesOf = { word: String -> every.count { FrameWords.holds(it, word) } }
            val most = naming.maxOfOrNull(timesOf) ?: 0

            return longOf(FrameWords.withoutOpeners(request)).filter { timesOf(it) <= most }
        }

        fun longOf(text: String): Set<String> = FrameWords.tellingOf(text.lowercase())
    }
}
