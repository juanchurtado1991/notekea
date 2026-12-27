package app.notekea.chat.domain.frame

import app.notekea.chat.domain.writing.LinePlace

/**
 * Which of [lines], the entries of a note whose every line is [written], a request means, by its [words] alone.
 *
 * 1. The lines that fit are those that write most of the words of its thing ([fitting]).
 * 2. A line is not told from another that writes every word of the request it writes: "Lena's payment" is told from
 *    Marta's, and "the payment" from none. Nor from one that writes a word of the thing it does not ([rivalsOf]).
 * 3. With such a rival, the person is asked. One they have [chosen] has none.
 *
 * The words are read from what the request [said].
 */
class AskedLine internal constructor(
    val lines: List<FrameEntry>,
    val written: List<FrameEntry> = lines,
    private val words: RequestWords = RequestWords(),
    internal val chosen: Set<FrameEntry> = emptySet(),
    internal val said: SaidWords? = null
) {
    /** The lines that write words of the thing, but for those another writes more of; all when none does. */
    fun fitting(): List<FrameEntry> {
        val ofThing = lines.associateWith { words.writtenBy(it).ofThing }.filterValues { it.isNotEmpty() }
        val sets = ofThing.values.distinct()
        val most = sets.filterNot { one -> sets.any { it.size > one.size && it.containsAll(one) } }
        return lines.filter { ofThing[it] in most }.ifEmpty { lines }
    }

    /** Whether [line] writes every word of the thing. */
    fun isWhole(line: FrameEntry): Boolean = words.isWholeThingIn(words.writtenBy(line))

    /** The lines [line] is not told from, when those [beside] it, one of which may be the thing, change too. */
    fun rivalsOf(line: FrameEntry, beside: List<FrameEntry> = emptyList()): List<FrameEntry> {
        if (line in chosen) return emptyList()

        val own = words.writtenBy(line)
        val missed = if (chosen.isEmpty()) missedBy(beside + line) else emptyList()

        return lines.filter { other ->
            val its = words.writtenBy(other)
            other != line && (its.all.containsAll(own.all) || (other in missed && !own.pointsPast(its)))
        }
    }

    /** The lines that write a word of the thing none of [these] does. */
    fun missedBy(these: List<FrameEntry>): List<FrameEntry> {
        val had = these.flatMap { words.writtenBy(it).all }
        return lines.filterNot { had.containsAll(words.writtenBy(it).ofThing) }
    }

    /** Whether the request writes a word of [line] that some other does not: a title is in the label of each. */
    fun isMentioned(line: FrameEntry): Boolean =
        words.writtenBy(line).all.any { word -> lines.size < 2 || lines.any { word !in words.writtenBy(it).all } }

    /** Whether a line writes a word of the thing: with none, nothing says that it is one of them. */
    fun isOfThese(): Boolean = lines.any { words.writtenBy(it).ofThing.isNotEmpty() }

    /** The one line that writes a name the request does, when it is told from the others; null when none is. */
    fun named(): FrameEntry? = lines.singleOrNull(words::isNamedIn)?.takeIf { rivalsOf(it).isEmpty() }

    /**
     * The line that a change of [old], which is none of them, to [new] writes there again: of those that write a word
     * of the thing it adds, the one that writes most of what it adds, or the one chosen; null when none does.
     */
    fun copiedIn(old: String, new: String): FrameEntry? {
        if (LinePlace.copied(lines, old) { it }.isNotEmpty()) return null
        val had = FrameWords.everyOf(old)
        val added = (RequestWords.longOf(new) + FrameWords.namesSaidIn(new)).filterNot { FrameWords.holds(had, it) }

        val copied = lines.associateWith { line ->
            val own = FrameWords.everyOf(line.line)
            added.filter { FrameWords.holds(own, it) }
        }

        return copied
            .filterValues { it.any(words::isOfThing) }
            .maxWithOrNull(compareBy({ it.value.size }, { it.key in chosen }))
            ?.key
    }

    /** The same request, of those lines alone that are [kept]. */
    fun only(kept: (FrameEntry) -> Boolean): AskedLine =
        AskedLine(lines.filter(kept), written.filter(kept), words, chosen, said)

    internal companion object {
        /** What a request says of the lines of [note]: see [RequestWords.of]. */
        fun of(
            thing: String,
            rest: String,
            note: FrameCandidates.Candidate,
            shown: List<FrameCandidates.Candidate>,
            today: String?,
            chosen: Set<FrameEntry> = emptySet()
        ): AskedLine = AskedLine(
            note.entries,
            NoteEntries.placedIn(note.body),
            RequestWords.of(thing, rest, note, shown, today),
            chosen,
            SaidWords(thing, rest)
        )
    }
}
