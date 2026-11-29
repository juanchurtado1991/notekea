package app.notekea.chat.domain.loop

/**
 * The entries of a note the task's own words cannot tell from the one marked: each writes every task word that
 * entry writes. The 12B's blind pool, seed 10, 2026-11-28: "move my meeting with Ms. Lee" was settled on the one
 * meeting marked, of several, on 12 of its 23 changes proposed where a question was due.
 */
internal object EntryRivals {
    /** [marked] with the rivals [entries] hold; [marked] alone when it writes a task word none of them does. */
    fun of(
        task: String,
        note: String,
        marked: String,
        entries: List<String>
    ): List<String> {
        // The note's own name is what every entry is about: "el contrato de maíz" tells none of its entries apart
        // (the E4B's blind pool, seed 10, 2026-11-28).
        val named = FrameWords.of(text = note)

        // Initials are words too: "the GP appointment" (the 12B's blind pool, seed 10, 2026-11-29).
        val words = (FrameWords.of(text = task) + FrameWords.initialsOf(text = task))
            .filterNot { word ->
                named.any {
                    FrameWords.isSame(
                        one = it,
                        other = word
                    )
                }
            }
            .toSet()

        val own = writtenOf(
            words = words,
            entry = marked
        )

        // With no word of its own, records of one kind, each dated, are as meant as it: "pasa la cita al miércoles"
        // of three citas, "cancel the study day" of two (the 12B's blind pool, seed 10, 2026-11-29). Lines of
        // another kind, a contract's, stay settled on the one marked.
        if (own.isEmpty()) {
            return listOf(marked) + datedOf(
                marked = marked,
                entries = entries
            )
        }

        val rivals = entries.filter { entry ->
            entry != marked && writtenOf(words = words, entry = entry).containsAll(elements = own)
        }

        return listOf(marked) + rivals
    }

    /**
     * The dated records of [entries] when none was marked and two or more are: a change to one of them names none
     * ("move the pickup to Friday" in a note of pickups); none otherwise, and the note is meant whole.
     */
    fun unmarkedOf(entries: List<String>): List<String> = entries
        .filter { DATE.containsMatchIn(input = it) }
        .takeIf {
            it.size >= 2
        }
        .orEmpty()

    // The other dated [entries] when [marked] is dated and so is another; none otherwise.
    private fun datedOf(
        marked: String,
        entries: List<String>
    ): List<String> {
        val isDated = DATE.containsMatchIn(input = marked)

        val others = entries.filter {
            it != marked && DATE.containsMatchIn(input = it)
        }

        return if (isDated) others else emptyList()
    }

    private val DATE = Regex(pattern = "\\b\\d{4}-\\d{2}-\\d{2}\\b")

    // The task words [entry] writes.
    private fun writtenOf(
        words: Set<String>,
        entry: String
    ): Set<String> {
        val written = FrameWords.of(text = entry) + FrameWords.initialsOf(text = entry)

        return words
            .filterTo(destination = mutableSetOf()) { word ->
                written.any {
                    FrameWords.isSame(
                        one = it,
                        other = word
                    )
                }
            }
    }
}
