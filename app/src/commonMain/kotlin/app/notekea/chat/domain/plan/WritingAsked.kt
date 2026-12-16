package app.notekea.chat.domain.plan

import app.notekea.core.notes.domain.TextFolder

/**
 * Whether the person's words ask for something to be written, and where: the one place that says so, for the router,
 * the tools a turn is given and the web's rules. Told by a verb and what it is about, never by a verb alone: "how to
 * add a column in excel" writes nothing. Its words are labelled lists, accents folded, each in one place.
 */
internal object WritingAsked {
    /** Something is to be written: a note, words written down, or what is found kept or put somewhere. */
    fun isIn(task: String): Boolean {
        val said = saidOf(task = task)

        return isNoteIn(task = task) ||
            WrittenDown.askingOf(task = task) != null ||
            WRITTEN_DOWN.containsMatchIn(input = said) ||
            SOMEWHERE.containsMatchIn(input = said) ||
            KEPT.containsMatchIn(input = said)
    }

    /** A note is to be written or added to: "write a note", "draft a note about it", "guarda esta página como nota". */
    fun isNoteIn(task: String): Boolean = NOTE.containsMatchIn(input = saidOf(task = task))

    /** A place is named for what is written, whatever it is called: "add what … says to the garden plan". */
    fun isPlacedIn(task: String): Boolean =
        isIn(task = task) || PLACED.containsMatchIn(input = saidOf(task = task))

    /**
     * Some verb of making or changing is written, with nothing said of what: enough to tell that a request is not
     * only a question, too little to write anything.
     */
    fun isVerbIn(
        words: String
    ): Boolean = ANY_VERB.containsMatchIn(input = TextFolder.fold(text = words))

    // An address's dots would end the sentence what is written is asked for in.
    private fun saidOf(task: String): String = TextFolder.fold(
        text = PastedText.wordsOf(request = task).replace(regex = ADDRESS, replacement = "the page")
    )

    private val ADDRESS = Regex(pattern = "https?://\\S+")

    // The verbs that write, in English and Spanish: "guarda", "guardalo", "guardar".
    private const val VERBS =
        "make|write|rewrite|draft|create|take|save|keep|store|turn|add|append|put|insert|include|clip|copy|" +
            "haz\\w*|hacer\\w*|cre[ae]\\w*|escrib\\w*|redact\\w*|guard[aeo]\\w*|agreg\\w*|anad\\w*|pon\\w*|" +
            "met[ea]\\w*|inclu[iy]\\w*|recort\\w*|copi\\w*"

    // Those that change what is there, or say it shorter.
    private const val CHANGES =
        "shorten|change|replace|edit|cut|deja\\w*|acort\\w*|cambi\\w*|conviert\\w*"

    private const val SUMS_UP = "summari[sz]e|resum\\w*"
    private const val INTO = "to|into|in|on|onto|as|en|a|al|para|como"
    private const val OWN = "my|mi|mis|your|tu|tus|notes?|notas?|new|nueva"
    private const val IT = "it|this|that|them|these|those"

    private val NOTE = Regex(
        pattern = "\\b($VERBS)\\b[^.?!\\n]{0,80}\\b(notes?|notas?|reading list|lista de lectura)\\b|" +
            "\\b($VERBS) (me )?(a|an|una|un|new|nueva|nuevo) (new |nueva |nuevo )?(page|pagina|document|documento)\\b"
    )

    // "y anota la mejor": the verb itself says it is kept. "Nota" and a bare "apunta" are left out.
    private val WRITTEN_DOWN =
        Regex(pattern = "\\b(anota(r|lo|la|los|las|me|melo|mela)?|apunta(r|lo|la|los|las|me|melo))\\b")

    private val SOMEWHERE = Regex(
        pattern = "\\b($VERBS|$SUMS_UP)\\b[^.?!\\n]{0,60}\\b($INTO)( a| an| una| un| la| el| the)? ($OWN)\\b"
    )

    // "save it", "guárdalo", "… and add that", "clip this page", "update my list".
    private val KEPT = Regex(
        pattern = "\\b((save|store|clip|and (add|put|write|append|include)) ($IT)|" +
            "(clip|recorta|save|guarda|keep) (this |the |esta |la )?(page|pagina)|" +
            "(guarda|recorta|agrega|anade|mete|pon|escribe|incluye)(me)?(lo|la|los|las)|" +
            "(update|actualiza|edit|edita) (my|mi|mis))\\b" +
            // Where an answer is laid out is no place to keep it.
            "(?! (in|into|as|en|como) (a |an |una? )?(tabl[ea]|list|lista|bullets?)\\b)"
    )

    private val PLACED = Regex(
        pattern = "\\b($VERBS)\\b[^?!\\n]*\\b(to|into|in|on|onto|en|a|al)\\b|" +
            "\\b(update|fill|complete|actualiz\\w*|complet\\w*)\\b[^?!\\n]*\\b(with|from|con|desde|segun)\\b"
    )

    private val ANY_VERB = Regex(
        pattern = "\\b($VERBS|$CHANGES|new note|nueva nota|nota nueva|(note|nota) (about|on|sobre|acerca))\\b"
    )
}
