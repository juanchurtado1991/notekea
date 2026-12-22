package app.notekea.chat.domain.writing

/**
 * The text a request gives a new note, written by code as the person wrote it, never by the model: the lines under the
 * request's first one. Text dictated on that line is moved under it first (`DictatedText`); a colon names no text
 * otherwise ("Reunión: martes").
 */
object PastedText {
    /** Separates a request from the answer to its question back. */
    const val ASKED_BACK = "\n\nAsked back: "

    /** Where a message that only goes on with the request before it is written after that request. */
    const val GOES_ON = "\n\nGoing on with it: "

    /** Where an answer of the chat the person asks to keep is written after their request, to be kept as written. */
    const val KEPT = "\n\nThe answer to keep:\n"

    /** The last message of [task], without the requests it goes on with. */
    fun newestOf(task: String): String = task.substringAfterLast(GOES_ON)

    /** The text [request] gives its note, or null when it gives none. */
    fun of(request: String): String? = request
        .replace(oldValue = KEPT, newValue = "\n")
        .substringBefore(delimiter = ASKED_BACK)
        .substringBefore(delimiter = GOES_ON)
        .trim()
        .substringAfter(delimiter = '\n', missingDelimiterValue = "")
        .trim()
        .takeIf { it.isNotEmpty() }

    /** What the person answered a question back, after the question in [ASKED_BACK]. */
    const val ANSWERS = "\nThe person answers: "

    /**
     * The person's own words in [request]: its first paragraph, the messages continuing it and their answers to
     * questions back; not an attached file or pasted text, nor a question back's wording.
     */
    fun wordsOf(request: String): String {
        val parts = request.split(ASKED_BACK)
        val said = parts.first().trim().split(GOES_ON)
        val first = said.first().substringBefore("\n\n")

        val answers = parts.drop(n = 1).map {
            it.substringAfter(ANSWERS, "")
        }

        return (listOf(first) + said.drop(1) + answers).joinToString("\n")
    }
}
