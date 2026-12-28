package app.notekea.chat.domain.prompt

/** The not found reply of an answer from the notes: the word its instructions ask for when they do not hold it. */
object AnswerPrompt {
    const val NOT_FOUND = "NOT_FOUND"
    private const val WORD_MARK = '_'

    /** Whether [text] is no answer at all, or the [NOT_FOUND] reply, never read from how an answer is worded. */
    fun isNotFoundReply(text: String): Boolean = text.isBlank() || opensNotFound(text)

    /**
     * Whether the first line of [text] is [NOT_FOUND] and nothing else. Anywhere further on it is the notes' own word,
     * an HTTP status in a code vault.
     */
    fun opensNotFound(text: String): Boolean = text
        .lineSequence()
        .firstOrNull { it.isNotBlank() }
        .orEmpty()
        .trim { !it.isLetterOrDigit() && it != WORD_MARK } == NOT_FOUND
}
