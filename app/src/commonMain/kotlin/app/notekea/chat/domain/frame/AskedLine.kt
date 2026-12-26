package app.notekea.chat.domain.frame

import app.notekea.chat.domain.writing.LinePlace

/**
 * Which of [lines], the entries of a note whose every line is [written], a request may be about, told by its own
 * [words], [names] and [days] alone, the words [needed] being of its thing. A line is told from the others when none of
 * them writes every word of the request it writes, nor a word of the thing it does not: "Lena's" is one payment, and
 * "the payment" is any. One of those [chosen] by the person is in no doubt, nor is any other for the thing they are.
 */
class AskedLine internal constructor(
    val lines: List<FrameEntry>,
    val written: List<FrameEntry> = lines,
    private val words: Set<String> = emptySet(),
    private val names: Set<String> = emptySet(),
    private val needed: Set<String> = emptySet(),
    private val days: AskedDays? = null,
    private val chosen: Set<FrameEntry> = emptySet()
) {
    /** The other lines [line] is not told from, when those [beside] it, one of which may be the thing, change too. */
    fun rivalsOf(line: FrameEntry, beside: List<FrameEntry> = emptyList()): List<FrameEntry> {
        if (line in chosen) return emptyList()
        val own = toldOf(line)
        val others = if (chosen.isEmpty()) sayingMore(beside + line) else emptyList()
        return lines.filter { it != line && (it in others || toldOf(it).containsAll(own)) }
    }

    /** The lines that write words of the thing, but for those another writes more of; all when none does. */
    fun fitting(): List<FrameEntry> = mostOf(::ofThing)

    /** Those that write a word of the thing, or its day, that none of [these] does. */
    fun sayingMore(these: List<FrameEntry>): List<FrameEntry> {
        val own = these.flatMap(::toldOf)
        return lines.filterNot { own.containsAll(ofThing(it)) }
    }

    private fun mostOf(wordsOf: (FrameEntry) -> Set<String>): List<FrameEntry> {
        val told = lines.associateWith(wordsOf).filterValues { it.isNotEmpty() }
        val sets = told.values.distinct()
        val most = sets.filterNot { one -> sets.any { it.size > one.size && it.containsAll(one) } }
        return lines.filter { told[it] in most }.ifEmpty { lines }
    }

    /** The one line that writes a name the request does, when it is told from the others; null when none is. */
    fun named(): FrameEntry? {
        val called = names.filter { name -> name.any { it.isLetter() } }
        val one = lines.singleOrNull { line -> FrameWords.namesOf(line.label).any { FrameWords.holds(called, it) } }
        return one?.takeIf { rivalsOf(it).isEmpty() }
    }

    /**
     * The line that a change of [old], which is none of them, to [new] writes there again, the one that writes most of
     * what it adds; null when it writes none. A word the [request] says beside its thing may be a new value: it alone
     * copies no line.
     */
    fun copiedIn(old: String, new: String, request: String): FrameEntry? {
        if (LinePlace.copied(lines, old) { it }.isNotEmpty()) return null
        val had = FrameWords.everyOf(old)
        val values = FrameWords.everyOf(request).filterNot { FrameWords.holds(needed, it) }
        val added = (longOf(new) + FrameWords.namesSaidIn(new)).filterNot { FrameWords.holds(had, it) }

        val copied = lines.associateWith { line ->
            val written = FrameWords.everyOf(line.line)
            added.filter { FrameWords.holds(written, it) }
        }

        return copied
            .filterValues { words -> words.any { !FrameWords.holds(values, it) } }
            .maxByOrNull { it.value.size }
            ?.key
    }

    /** Whether the request writes a word of [line]. */
    fun isTold(line: FrameEntry): Boolean = toldOf(line).isNotEmpty()

    /** Whether [line] writes every word that names the thing, those of its day by the date. */
    fun isWhole(line: FrameEntry): Boolean {
        val told = ofThing(line)
        val byDate = if (DAY in told) FrameWords.everyOf(days?.words.orEmpty()) else emptySet()
        return told.isNotEmpty() && told.containsAll(needed - byDate)
    }

    /** The same request, of those lines alone that are [kept]. */
    fun only(kept: (FrameEntry) -> Boolean): AskedLine =
        AskedLine(lines.filter(kept), written, words, names, needed, days, chosen)

    private fun ofThing(line: FrameEntry): Set<String> =
        toldOf(line).filterTo(mutableSetOf()) { it == DAY || it in needed }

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
         * the [rest] of it ([toldBy], by the notes [shown]); the lines [chosen] when asked are the person's word.
         */
        fun of(
            thing: String,
            rest: String,
            note: FrameCandidates.Candidate,
            shown: List<FrameCandidates.Candidate>,
            today: String?,
            chosen: Set<FrameEntry> = emptySet()
        ): AskedLine {
            val written = NoteEntries.placedIn(note.body)
            return toldBy(thing, rest, note.entries, written, listOf(note), shown, chosen, today)
        }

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
            val asked = toldBy(thing, rest, whole, whole, group, shown, emptySet(), today)
            val fits = asked.mostOf(asked::toldOf)
            return fits.singleOrNull()?.let { group[whole.indexOf(it)] }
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
            chosen: Set<FrameEntry>,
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
                own + longOf(rest).filter { timesOf(it) <= most },
                FrameWords.namesSaidIn("$thing\n$rest"),
                FrameWords.tellingOf(thing).filterNot { FrameWords.holds(named, it) }.toSet(),
                AskedDays(thing, today),
                chosen
            )
        }

        // The words of [text] that tell without their capitals: no name of three letters, which "The" is written as.
        private fun longOf(text: String): Set<String> = FrameWords.tellingOf(text.lowercase())
    }
}
