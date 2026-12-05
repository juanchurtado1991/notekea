package app.notekea.chat.domain.plan

/**
 * The text a request gives a new note, written as the person wrote it by the code, never by the model: the lines under
 * the request's first one ("crea una nota con:\nTríptico\nMembrete…"). A colon on one line names no text.
 */
object PastedText {
    /** Where an answer to a question back is written after the request it answers (`ChatEntry.taskAnswered`). */
    const val ASKED_BACK = "\n\nAsked back: "

    /** The text [request] gives its note, or null when it gives none. */
    fun of(request: String): String? = request
        .substringBefore(delimiter = ASKED_BACK)
        .trim()
        .substringAfter(delimiter = '\n', missingDelimiterValue = "")
        .trim()
        .takeIf { it.isNotEmpty() }
}
