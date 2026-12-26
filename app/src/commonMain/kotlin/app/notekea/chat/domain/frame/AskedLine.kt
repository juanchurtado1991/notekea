package app.notekea.chat.domain.frame

import app.notekea.chat.domain.writing.LinePlace

/**
 * Which of [lines], the entries of a note whose every line is [written], a request may be about, told by its own
 * [words], [names] and [days] alone, the words [needed] being of its thing. A line is told from the others when none of
 * them writes every word of the request it writes, nor a word of the thing it does not: "Lena's" is one payment, and
 * "the payment" is any. The day, the names and the codes of the thing say which one, and its other words only what
 * kind: a line that writes more of the first is told from one that writes the others alone. One of those [chosen] by
 * the person is in no doubt, nor is any other for the thing they are. It is all told by what the request [said].
 * A line writes a word alike ("Bertas" for "Berta") when none writes the word itself: that tells a line the model
 * takes, and settles none by the code alone, as "Luisa" is alike "Luis" too.
 */
class AskedLine internal constructor(
    val lines: List<FrameEntry>,
    val written: List<FrameEntry> = lines,
    private val words: Set<String> = emptySet(),
    private val names: Set<String> = emptySet(),
    private val needed: Set<String> = emptySet(),
    private val days: AskedDays? = null,
    internal val chosen: Set<FrameEntry> = emptySet(),
    internal val said: SaidWords? = null
) {
    // The words and names of the request a line writes as they are.
    private val exact: Set<String> by lazy {
        val every = lines.flatMapTo(mutableSetOf()) { FrameWords.everyOf(it.label) }
        val named = lines.flatMapTo(mutableSetOf()) { FrameWords.namesOf(it.label) }
        words.filterTo(mutableSetOf()) { it in every } + names.filter { it in named }
    }

    /** The other lines [line] is not told from, when those [beside] it, one of which may be the thing, change too. */
    fun rivalsOf(line: FrameEntry, beside: List<FrameEntry> = emptyList()): List<FrameEntry> {
        if (line in chosen) return emptyList()
        val own = toldOf(line)
        val others = if (chosen.isEmpty()) sayingMore(beside + line) else emptyList()
        return lines.filter {
            it != line && (toldOf(it).containsAll(own) || (it in others && !isPointedAt(line, it)))
        }
    }

    // Whether the request says [line] is the one, and not [other], by the day, a name or a code of the thing.
    private fun isPointedAt(line: FrameEntry, other: FrameEntry): Boolean {
        val own = pointersOf(line)
        val others = pointersOf(other)
        return own.containsAll(others) && own.size > others.size
    }

    private fun pointersOf(line: FrameEntry): Set<String> =
        ofThing(line).filterTo(mutableSetOf()) { it == DAY || it in names }

    /** The lines that write words of the thing, but for those another writes more of; all when none does. */
    fun fitting(): List<FrameEntry> {
        val told = lines.associateWith(::ofThing).filterValues { it.isNotEmpty() }
        val sets = told.values.distinct()
        val most = sets.filterNot { one -> sets.any { it.size > one.size && it.containsAll(one) } }
        return lines.filter { told[it] in most }.ifEmpty { lines }
    }

    /** Those that write a word of the thing, or its day, that none of [these] does. */
    fun sayingMore(these: List<FrameEntry>): List<FrameEntry> {
        val own = these.flatMap(::toldOf)
        return lines.filterNot { own.containsAll(ofThing(it)) }
    }

    /** The one line that writes a name the request does, when it is told from the others; null when none is. */
    fun named(): FrameEntry? {
        val called = names.filterTo(mutableSetOf()) { name -> name.any { it.isLetter() } }
        val one = lines.singleOrNull { line -> writtenOf(called, FrameWords.namesOf(line.label)).isNotEmpty() }
        return one?.takeIf { rivalsOf(it).isEmpty() }
    }

    /**
     * The line that a change of [old], which is none of them, to [new] writes there again: of those that write a word
     * of the thing it adds, the one that writes most of what it adds, or the one chosen; null when none does.
     */
    fun copiedIn(old: String, new: String): FrameEntry? {
        if (LinePlace.copied(lines, old) { it }.isNotEmpty()) return null
        val had = FrameWords.everyOf(old)
        val added = (longOf(new) + FrameWords.namesSaidIn(new)).filterNot { FrameWords.holds(had, it) }

        val copied = lines.associateWith { line ->
            val written = FrameWords.everyOf(line.line)
            added.filter { FrameWords.holds(written, it) }
        }

        return copied
            .filterValues { words -> words.any { FrameWords.holds(needed, it) } }
            .maxWithOrNull(compareBy({ it.value.size }, { it.key in chosen }))
            ?.key
    }

    /** Whether the request writes a word of [line]. */
    fun isTold(line: FrameEntry): Boolean = toldOf(line).isNotEmpty()

    /**
     * Whether [line] writes every word that names the thing, those of its day by the date, and one as it is that no
     * other does.
     */
    fun isWhole(line: FrameEntry): Boolean {
        val told = ofThing(line)
        val byDate = if (DAY in told) FrameWords.everyOf(days?.words.orEmpty()) else emptySet()
        val sure = told.filter { it == DAY || it in exact }
        val isAlone = lines.none { it != line && ofThing(it).containsAll(sure) }
        return told.isNotEmpty() && isAlone && told.containsAll(needed - byDate)
    }

    /** The same request, of those lines alone that are [kept]. */
    fun only(kept: (FrameEntry) -> Boolean): AskedLine =
        AskedLine(lines.filter(kept), written.filter(kept), words, names, needed, days, chosen, said)

    private fun ofThing(line: FrameEntry): Set<String> =
        toldOf(line).filterTo(mutableSetOf()) { it == DAY || it in needed }

    private fun toldOf(line: FrameEntry): Set<String> {
        val told = writtenOf(words, FrameWords.everyOf(line.label)) + writtenOf(names, FrameWords.namesOf(line.label))
        return if (days?.isWrittenIn(line.label) == true) told + DAY else told
    }

    private fun writtenOf(asked: Set<String>, own: Set<String>): Set<String> =
        asked.filterTo(mutableSetOf()) { it in own || (it !in exact && FrameWords.holds(own, it)) }

    internal companion object {
        // Stands among the words for the day they tell; no word is written so.
        private const val DAY = "📅"

        /**
         * What a request says of a line of [note]: the words for its [thing], which alone tell a day on [today], and
         * the [rest] of it; the lines [chosen] when asked are the person's word.
         *
         * A name or a code tells a line that writes it as one, and a long word for the thing any that writes it. Any
         * other long one does when no more lines of the notes [shown] write it than the commonest of the words that
         * name the thing and its [note]: "labour" does beside "budget", and "with" is in many more. A short one never.
         */
        fun of(
            thing: String,
            rest: String,
            note: FrameCandidates.Candidate,
            shown: List<FrameCandidates.Candidate>,
            today: String?,
            chosen: Set<FrameEntry> = emptySet()
        ): AskedLine {
            val every = shown.flatMap { it.body + it.path.bare() }.map { FrameWords.everyOf(it) }
            val timesOf = { word: String -> every.count { FrameWords.holds(it, word) } }

            val named = FrameWords.of("${note.path.bare()}\n${note.title}")
            val own = longOf(thing)
            val most = (own + named).maxOfOrNull(timesOf) ?: 0

            return AskedLine(
                note.entries,
                NoteEntries.placedIn(note.body),
                own + longOf(rest).filter { timesOf(it) <= most },
                FrameWords.namesSaidIn("$thing\n$rest"),
                FrameWords.tellingOf(thing).filterNot { FrameWords.holds(named, it) }.toSet(),
                AskedDays(thing, today),
                chosen,
                SaidWords(thing, rest)
            )
        }

        // The words of [text] that tell without their capitals: no name of three letters, which "The" is written as.
        private fun longOf(text: String): Set<String> = FrameWords.tellingOf(text.lowercase())
    }
}
