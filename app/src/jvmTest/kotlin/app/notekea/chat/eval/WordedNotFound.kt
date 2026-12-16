package app.notekea.chat.eval

import app.notekea.chat.domain.prompt.AnswerPrompt

/** How the exams grade a reply as not found, by its words, as they always have: the app itself reads none. */
internal object WordedNotFound {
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

    private val CITED = Regex(pattern = "\\[\\d+]")

    private const val SHORT_REPLY = 320

    /** Whether [text], an answer written from excerpts, says they do not answer the question. */
    fun isNotFound(text: String): Boolean {
        val trimmed = text.trim()
        val isShortAndSaysSo = trimmed.length <= SHORT_REPLY && saysSo(text = trimmed)
        return AnswerPrompt.isNotFoundReply(text = trimmed) || isShortAndSaysSo
    }

    private fun saysSo(text: String): Boolean {
        val isUncited = !CITED.containsMatchIn(input = text)

        return SAYS_NOT_FOUND.containsMatchIn(input = text) ||
            (isUncited && SAYS_NONE.containsMatchIn(input = text)) ||
            (isUncited && NOTES_LACK.containsMatchIn(input = text))
    }
}
