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
        entries: List<String>,
        headings: Map<String, String> = emptyMap()
    ): List<String> {
        val words = wordsOf(
            task = task,
            note = note
        )

        val own = writtenOf(
            words = words,
            entry = marked
        )

        // With no word of its own, records of one kind, each dated, are as meant as it: "pasa la cita al miércoles"
        // of three citas, "cancel the study day" of two (the 12B's blind pool, seed 10, 2026-11-29). Lines of
        // another kind, a contract's, stay settled on the one marked, unless its heading tells them apart.
        if (own.isEmpty()) {
            val dated = datedOf(
                marked = marked,
                entries = entries
            )

            return listOf(marked) + dated.ifEmpty { headedOf(words, marked, entries, headings) }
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
    fun unmarkedOf(
        task: String,
        note: String,
        entries: List<String>,
        headings: Map<String, String> = emptyMap()
    ): List<String> {
        val dated = entries.filter { DATE.containsMatchIn(input = it) }
        if (dated.size < 2) return sectionOf(task, note, entries, headings)

        // Those that write the most of the task's own words ("my call with Tom Okafor"), then of its dates ("the
        // invoice from 2026-10-20"): a date only breaks a tie, as it may be the new value (2026-11-29).
        val words = wordsOf(
            task = task,
            note = note
        )

        val dates = DATE
            .findAll(input = task)
            .map { it.value }
            .toSet()

        val named = mostOf(dated) { writtenOf(words, it).size }

        return mostOf(named) { entry ->
            dates.count {
                it in entry
            }
        }
    }

    // The entries of the one section whose heading writes a word of [task], when two or more: "marca la observación
    // de la DOM" of the three under "## Observaciones del acta", none of which the model marked (the 12B's blind
    // pool, seeds 10 to 14, 2026-11-30). None otherwise.
    private fun sectionOf(
        task: String,
        note: String,
        entries: List<String>,
        headings: Map<String, String>
    ): List<String> {
        val words = wordsOf(
            task = task,
            note = note
        )

        val sections = entries
            .groupBy { headings[it].orEmpty() }
            .filterKeys { heading ->
                writtenOf(
                    words = words,
                    entry = "",
                    heading = heading
                ).isNotEmpty()
            }

        return sections
            .values
            .singleOrNull()
            ?.takeIf {
                it.size > 1
            }
            .orEmpty()
    }

    // Those of [entries] that score the most, when that is more than none; else [entries].
    private fun mostOf(
        entries: List<String>,
        score: (String) -> Int
    ): List<String> {
        val best = entries.maxOfOrNull(score) ?: 0

        return if (best > 0) {
            entries.filter {
                score(it) == best
            }
        } else {
            entries
        }
    }

    // The records of [marked]'s kind, led by its word, the heading of whose section writes every task word that of
    // [marked] writes: "marca el pedido pendiente" marked one of four orders under "## Pendientes de envío" (the
    // 12B's blind pool, seed 14, 2026-11-30); under "## Speedlight #2 (flash)", "Problem: …" is a field of the repair.
    private fun headedOf(
        words: Set<String>,
        marked: String,
        entries: List<String>,
        headings: Map<String, String>
    ): List<String> {
        val own = writtenOf(
            words = words,
            entry = "",
            heading = headings[marked].orEmpty()
        )

        if (own.isEmpty()) return emptyList()

        return entries.filter { entry ->
            val written = writtenOf(
                words = words,
                entry = entry,
                heading = headings[entry].orEmpty()
            )

            entry != marked &&
                leadOf(line = entry) == leadOf(line = marked) &&
                written.containsAll(elements = own)
        }
    }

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

    // The first word of [line], past its list mark and task box, folded.
    private fun leadOf(line: String): String? = LEAD
        .find(
            input = line.replaceFirst(
                regex = MARK,
                replacement = ""
            )
        )
        ?.value
        ?.lowercase()

    private val MARK = Regex(pattern = "^\\s*([-*+]\\s(\\[.]\\s)?|\\d+[.)]\\s|\\|\\s*)")
    private val LEAD = Regex(pattern = "\\p{L}+")

    // The task's words, initials too ("the GP appointment"), less those of the note's own name, which every entry is
    // about: "el contrato de maíz" tells none of its entries apart (the blind pool, 2026-11-28 and 29).
    private fun wordsOf(
        task: String,
        note: String
    ): Set<String> {
        val named = FrameWords.of(text = note)

        return allWordsOf(text = task)
            .filterNot { word ->
                named.any {
                    FrameWords.isSame(
                        one = it,
                        other = word
                    )
                }
            }
            .toSet()
    }

    // The words of [text], its initials and its words joined by hyphens too.
    private fun allWordsOf(text: String): Set<String> = FrameWords.of(text = text) +
        FrameWords.initialsOf(text = text) +
        FrameWords.compoundsOf(text = text)

    // The task words [entry] writes, with those of its [heading].
    private fun writtenOf(
        words: Set<String>,
        entry: String,
        heading: String = ""
    ): Set<String> {
        val written = allWordsOf(text = entry) + FrameWords.of(text = heading)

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
