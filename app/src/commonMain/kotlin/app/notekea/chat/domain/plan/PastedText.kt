package app.notekea.chat.domain.plan

/**
 * The text a request gives a new note, written as the person wrote it by the code, never by the model: the lines under
 * the request's first one ("crea una nota con:\nTríptico\nMembrete…"), or what follows a colon on a line of its own.
 */
object PastedText {
    /** Where an answer to a question back is written after the request it answers (`ChatEntry.taskAnswered`). */
    const val ASKED_BACK = "\n\nAsked back: "

    private val AFTER_COLON = Regex(pattern = ":\\s+(\\S.*)$")

    /** The text [request] gives its note, or null when it gives none. */
    fun of(request: String): String? {
        val asked = request.substringBefore(delimiter = ASKED_BACK).trim()
        val first = asked.substringBefore(delimiter = '\n')
        val under = asked.substringAfter(delimiter = '\n', missingDelimiterValue = "").trim()
        if (under.isNotEmpty()) return under

        return AFTER_COLON
            .find(input = first)
            ?.groupValues
            ?.get(index = 1)
            ?.trim()
    }
}
