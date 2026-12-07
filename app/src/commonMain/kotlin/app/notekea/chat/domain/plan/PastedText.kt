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

    /** What the person answered a question back, after the question in [ASKED_BACK]. */
    const val ANSWERS = "\nThe person answers: "

    /**
     * The person's own words in [request]: its first paragraph, and their answers to questions back. A file attached
     * or a text pasted comes after a blank line, and a name only it holds (the file's title) is not one the person
     * gave; nor one only the question back holds, which the model wrote.
     */
    fun wordsOf(request: String): String {
        val parts = request.split(ASKED_BACK)

        val first = parts.first().trim().substringBefore(delimiter = "\n\n")

        val answers = parts.drop(n = 1).map {
            it.substringAfter(delimiter = ANSWERS, missingDelimiterValue = "")
        }

        return (listOf(first) + answers).joinToString(separator = "\n")
    }
}
