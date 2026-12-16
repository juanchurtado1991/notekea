package app.notekea.chat.domain.prompt

/**
 * The not found reply of an answer from the notes: [NOT_FOUND], the word the answer's instructions ask for when the
 * notes do not hold it, or a short reply that says so in words of its own ([isNotFound]).
 */
object AnswerPrompt {
    const val NOT_FOUND = "NOT_FOUND"

    // A short reply that only says the excerpts do not tell, in words of its own: "No se menciona en los extractos…".
    private val SAYS_NOT_FOUND = Regex(
        pattern = "^\\W*(no se (menciona|encuentra|encontr\\w*|dice|indica|especifica)|" +
            "(the )?(excerpts?|passages?|notes?) (do|does) not|i (could not|couldn't|cannot|can't) " +
            "find|(it is )?not (mentioned|found|stated)|no se puede (determinar|saber|decir)|" +
            "i cannot (tell|determine|say))\\b[^.]*\\b(extractos?|fragmentos?|excerpts?|passages?|notas|notes?|" +
            "textos?|texts?|mention\\w*|menciona\\w*|lista|list|informaci[oó]n|information)",
        option = RegexOption.IGNORE_CASE
    )

    // "No hay…", "There is no…" also begin real answers ("No hay azúcar en la lista de ingredientes [1]."): they
    // say not found only of the notes themselves, and never with a citation (the code review of 2026-11-13).
    private val SAYS_NONE = Regex(
        pattern = "^\\W*(no (hay|(he )?(podido |pude |se pudo )?encontr\\w*|aparece)|there is no|no \\w+( \\w+){0,3} (was|were|is|are) " +
            "(found|mentioned|listed))\\b[^.]*\\b(extractos?|fragmentos?|excerpts?|passages?|notas|notes?)",
        option = RegexOption.IGNORE_CASE
    )

    // "The notes do not contain the cost of a single ride…": the notes are its subject, saying what they lack, with
    // none of the words above after it (the web's evaluation, 2026-11-16, where the web was then never offered).
    // Whatever the verb: "do not specify how much water" offered no web either (practice, 2026-12-16); never one whose
    // sentence goes on to say what they hold: "The notes do not agree: Budget says 300, Trip 450."
    private val NOTES_LACK = Regex(
        pattern = "^\\W*((the |your )?(excerpts?|passages?|notes?)( (and|or) pages)? (do|does)(n't| not) \\p{L}+|" +
            "(las |tus )?(notas|extractos?)( [yo] páginas)? no (lo )?\\p{L}+n\\b|" +
            "en (las|tus) notas no se \\p{L}+\\b)(?![^.\\n]*:\\s)",
        option = RegexOption.IGNORE_CASE
    )

    // One note as the subject: called a note, whatever the verb, or named in bold, with a verb of saying. "**Garden
    // plan** does not specify when to plant" offered no web (the second batch's web, 2026-12-16). Never a thing: "it
    // has no sugar".
    private val NOTE_LACKS = Regex(
        pattern = "^\\W*((the|your|la|el|en|en la|en tu|tu) )?" +
            "((note|[^.\\n]{1,50} note) (does not|doesn't) \\p{L}+|(nota|nota [^.\\n]{1,50}) no (lo |se )?\\p{L}+|" +
            "\\*{0,2}[^*.\\n]{1,50}\\*\\* ((does not|doesn't) " +
            "(specify|mention|indicate|state|say|give|list|provide|include|contain)|" +
            "no (se )?(especifica|menciona|indica|dice|da|incluye|contiene)))\\b(?![^.\\n]*:\\s)",
        option = RegexOption.IGNORE_CASE
    )

    private val CITED = Regex(pattern = "\\[\\d+]")

    private const val SHORT_REPLY = 320

    /** Whether [text], an answer written from excerpts, says they do not answer the question. */
    fun isNotFound(text: String): Boolean {
        val trimmed = text.trim()
        val isShortAndSaysSo = trimmed.length <= SHORT_REPLY && saysSo(text = trimmed)
        return isNotFoundReply(text = trimmed) || isShortAndSaysSo
    }

    /** Whether [text] says the notes do not answer, or in one of its clauses what they lack beside what they hold. */
    fun saysLack(text: String): Boolean = isNotFound(text = text) ||
        text
            .split(CLAUSE_END)
            .filter { it.isNotBlank() }
            .any { saysSo(text = it.trim()) }

    /** Whether [text] says in one of its clauses that the one note it names lacks what was asked. */
    fun saysNoteLacks(text: String): Boolean = text
        .split(CLAUSE_END)
        .any { NOTE_LACKS.containsMatchIn(input = it.trim()) }

    /** Whether [text] says nothing but what the notes lack: the not found reply, or only sentences saying so. */
    fun saysOnlyLack(text: String): Boolean = isNotFound(text = text) ||
        text
            .split(SENTENCE_END)
            .filter { it.isNotBlank() }
            .all { saysSo(text = it.trim()) }

    // Where a sentence ends: after its stop, or at a line's end.
    private val SENTENCE_END = Regex(pattern = "(?<=[.!?])\\s+|\\n+")

    // Where a clause ends as well: "James Clear wrote the book, but the notes do not contain its release date" offered
    // no web (practice web 13, 2026-12-15).
    private val CLAUSE_END = Regex(
        pattern = "${SENTENCE_END.pattern}|[,;]\\s+(but|although|though|however|pero|aunque)[,\\s]+",
        option = RegexOption.IGNORE_CASE
    )

    /** Whether [text] is no answer at all, or the [NOT_FOUND] reply, never read from how an answer is worded. */
    fun isNotFoundReply(text: String): Boolean = text.isBlank() || NOT_FOUND in text

    private fun saysSo(text: String): Boolean {
        val isUncited = !CITED.containsMatchIn(input = text)

        return SAYS_NOT_FOUND.containsMatchIn(input = text) ||
            (isUncited && SAYS_NONE.containsMatchIn(input = text)) ||
            (isUncited && NOTES_LACK.containsMatchIn(input = text))
    }
}
