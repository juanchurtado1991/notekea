package app.notekea.chat.domain.plan

/**
 * The text a request gives a new note, written as the person wrote it by the code, never by the model: the lines under
 * the request's first one ("crea una nota con:\nTríptico\nMembrete…"), else what it dictates ([WrittenDown]). A
 * colon on one line names no text otherwise ("Reunión: martes").
 */
object PastedText {
    /** Where an answer to a question back is written after the request it answers (`ChatEntry.taskAnswered`). */
    const val ASKED_BACK = "\n\nAsked back: "

    /** Where a message that only goes on with the request before it is written after that request. */
    const val GOES_ON = "\n\nGoing on with it: "

    /** Where an answer of the chat the person asks to keep is written after their request, to be kept as written. */
    const val KEPT = "\n\nThe answer to keep:\n"

    /** The text [request] gives its note, or null when it gives none. */
    fun of(request: String): String? = request
        .replace(oldValue = KEPT, newValue = "\n")
        .substringBefore(delimiter = ASKED_BACK)
        .substringBefore(delimiter = GOES_ON)
        .trim()
        .substringAfter(delimiter = '\n', missingDelimiterValue = "")
        .trim()
        .takeIf { it.isNotEmpty() }
        ?: WrittenDown.textOf(task = request)

    /** What the person answered a question back, after the question in [ASKED_BACK]. */
    const val ANSWERS = "\nThe person answers: "

    /**
     * The person's own words in [request]: its first paragraph, the messages going on with it, and their answers to
     * questions back. A file attached or a text pasted comes after a blank line, and a name only it holds (the file's
     * title) is not one the person gave; nor one only the question back holds, which the model wrote.
     */
    fun wordsOf(request: String): String {
        val parts = request.split(ASKED_BACK)
        val said = parts.first().trim().split(GOES_ON)
        val first = said.first().substringBefore(delimiter = "\n\n")

        val answers = parts.drop(n = 1).map {
            it.substringAfter(delimiter = ANSWERS, missingDelimiterValue = "")
        }

        return (listOf(first) + said.drop(n = 1) + answers).joinToString(separator = "\n")
    }
}
