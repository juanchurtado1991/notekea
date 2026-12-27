package app.notekea.chat.domain.frame

import app.notekea.chat.domain.writing.LinePlace

/**
 * Which of [lines], the entries of a note whose every line is [written], a request may be about, told by its own
 * [words], [names] and [days] alone, the words [needed] being of its thing. A line is told from the others when none of
 * them writes every word of the request it writes, nor a word of the thing it does not: "Lena's" is one payment, and
 * "the payment" is any. The day, the names and the codes of the thing say which one, and its other words only what
 * kind: a line that writes more of the first is told from one that writes the others alone. One of those [chosen] by
 * the person is in no doubt, nor is any other for the thing they are. It is all told by what the request [said].
 * A line is told by the words it writes as they are, and is a rival by those it writes alike too: "Orders" is one for
 * "the order". A name it writes only alike leaves it in doubt whatever else it writes: "Luisa" for "Luis", "Berta" for
 * "Bertas".
 */
class AskedLine internal constructor(
    val lines: List<FrameEntry>,
    val written: List<FrameEntry> = lines,
    private val words: Set<String> = emptySet(),
    private val names: Set<String> = emptySet(),
    // Every word with a capital, the first of a sentence too: it may be a name.
    private val capitals: Set<String> = emptySet(),
    private val needed: Set<String> = emptySet(),
    private val days: AskedDays? = null,
    internal val chosen: Set<FrameEntry> = emptySet(),
    internal val said: SaidWords? = null
) {
    /** The other lines [line] is not told from, when those [beside] it, one of which may be the thing, change too. */
    fun rivalsOf(line: FrameEntry, beside: List<FrameEntry> = emptyList()): List<FrameEntry> {
        if (line in chosen) return emptyList()
        val own = ownOf(line)
        val isDoubted = isDoubted(line)
        val others = if (chosen.isEmpty()) sayingMore(beside + line) else emptyList()
        return lines.filter {
            val isMore = it in others && !isPointedAt(line, it)
            it != line && (isDoubted || isMore || toldOf(it).containsAll(own))
        }
    }

    // Whether the request says [line] is the one, and not [other], by the day, a name or a code of the thing. As the
    // line writes it, and the other alike too.
    private fun isPointedAt(line: FrameEntry, other: FrameEntry): Boolean {
        val own = pointersOf(ownOf(line))
        val others = pointersOf(toldOf(other))
        return own.containsAll(others) && own.size > others.size
    }

    private fun pointersOf(told: Set<String>): Set<String> =
        ofThing(told).filterTo(mutableSetOf()) { it == DAY || it in names }

    /** The lines that write words of the thing, but for those another writes more of; all when none does. */
    fun fitting(): List<FrameEntry> {
        val told = lines.associateWith { ofThing(toldOf(it)) }.filterValues { it.isNotEmpty() }
        val sets = told.values.distinct()
        val most = sets.filterNot { one -> sets.any { it.size > one.size && it.containsAll(one) } }
        return lines.filter { told[it] in most }.ifEmpty { lines }
    }

    /**
     * The others that write a word of the thing, or its day, that none of [these] does, or as it is where they write it
     * only alike; one chosen writes it either way.
     */
    fun sayingMore(these: List<FrameEntry>): List<FrameEntry> {
        val told = these.flatMap(::toldOf)
        val own = these.flatMap { if (it in chosen) toldOf(it) else ownOf(it) }

        return lines.filterNot {
            it in these || (told.containsAll(ofThing(toldOf(it))) && own.containsAll(ofThing(ownOf(it))))
        }
    }

    /** The one line that writes a name the request does, when it is told from the others; null when none is. */
    fun named(): FrameEntry? {
        val called = names.filter { name -> name.any { it.isLetter() } }
        val one = lines.singleOrNull { line -> FrameWords.namesOf(line.label).any { it in called } }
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

    /** Whether [line] writes a word of the request as it is, and no name only alike. */
    fun isTold(line: FrameEntry): Boolean = ownOf(line).isNotEmpty() && !isDoubted(line)

    /** Whether [line] writes no word of the request as it is, nor a name alike: another language may tell it. */
    fun isUnsaid(line: FrameEntry): Boolean = ownOf(line).isEmpty() && !isDoubted(line)

    /** Whether [line] writes every word that names the thing, those of its day by the date, and is told from all. */
    fun isWhole(line: FrameEntry): Boolean {
        val told = ofThing(toldOf(line))
        val byDate = if (DAY in told) FrameWords.everyOf(days?.words.orEmpty()) else emptySet()
        val own = ownOf(line).filter { it in told }
        val isAlone = lines.none { it != line && toldOf(it).containsAll(own) }
        return own.isNotEmpty() && isAlone && !isDoubted(line) && told.containsAll(needed - byDate)
    }

    /** The same request, of those lines alone that are [kept]. */
    fun only(kept: (FrameEntry) -> Boolean): AskedLine =
        AskedLine(lines.filter(kept), written.filter(kept), words, names, capitals, needed, days, chosen, said)

    // Of the words [said] by a line, those of the thing, and its day.
    private fun ofThing(said: Set<String>): Set<String> = said.filterTo(mutableSetOf()) { it == DAY || it in needed }

    // The words of the request [line] writes, as they are or alike.
    private fun toldOf(line: FrameEntry): Set<String> = saidOf(line, FrameWords::holds)

    // Those it writes as they are.
    private fun ownOf(line: FrameEntry): Set<String> = saidOf(line, Collection<String>::contains)

    private fun saidOf(line: FrameEntry, isIn: (Collection<String>, String) -> Boolean): Set<String> {
        val written = FrameWords.everyOf(line.label)
        val named = FrameWords.namesOf(line.label)
        val said = words.filter { isIn(written, it) } + names.filter { isIn(named, it) }
        return if (days?.isWrittenIn(line.label) == true) said.toSet() + DAY else said.toSet()
    }

    private fun isDoubted(line: FrameEntry): Boolean {
        val written = FrameWords.everyOf(line.label)
        return capitals.any { it !in written && FrameWords.holds(written, it) }
    }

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
                FrameWords.namesOf("$thing\n$rest"),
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
