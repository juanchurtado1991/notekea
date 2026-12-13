package app.notekea.chat.domain.plan

/**
 * A request that asks its words written down in a note ("anota esto: el dentista me dijo q vuelva en marzo"): the
 * asking words, and the text after them, the note's own, written as the person said it by the code.
 */
object WrittenDown {
    /** [task]'s words up to the asking phrase, or null when it does not ask its words written down. */
    fun askingOf(task: String): String? {
        val words = PastedText.wordsOf(request = task)
        val head = words.substringBefore(delimiter = ':') + ":"
        val asked = WRITTEN_DOWN.find(input = head) ?: return null
        return words.take(n = asked.range.last + 1)
    }

    /**
     * The text [task] dictates after its asking words and a colon ("anota esto: …"), or null: "make a note of
     * Monday's decisions" and "anota que … en el diario" name what to write from or where, not the text.
     */
    fun textOf(task: String): String? {
        val asking = askingOf(task = task) ?: return null
        val rest = PastedText.wordsOf(request = task).drop(n = asking.length)
        val isDictated = asking.endsWith(suffix = ":") || rest.trimStart().startsWith(prefix = ":")
        if (!isDictated) return null

        return rest
            .trimStart(':', ' ')
            .trim()
            .takeIf { it.isNotEmpty() }
    }

    // Labelled word lists (an exception to the no-word-list rule: the person's own verb is the only sign). Asked
    // written down: "note this:", "write it down", "jot down", "take a note", "anota esto:", "apúntalo", "toma
    // nota". "Note that", "note:" and a bare "apunta" are left out: "note that he moved", "Note: I'm vegetarian",
    // "el proyecto apunta a marzo".
    private val WRITTEN_DOWN = Regex(
        pattern = "\\b(note (this|it|down)|jot (this |that |it )?down|write (this |that |it )?down|" +
            "(take|make) (a )?note|anota esto|anota:|anota que|apunta esto|anótalo|apúntalo|anótame|apúntame|toma nota|" +
            "anotar|apuntar)(?![\\p{L}\\p{N}])",
        option = RegexOption.IGNORE_CASE
    )
}
