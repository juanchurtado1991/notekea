package app.notekea.chat.domain.prompt

/** The not found reply of an answer from the notes: the word its instructions ask for when they do not hold it. */
object AnswerPrompt {
    const val NOT_FOUND = "NOT_FOUND"
    private const val WORD_MARK = '_'
    private const val EDGE = "[^\\p{L}\\p{N}\\s_`.]*"
    private val SENTENCE = Regex("^\\s*$EDGE$NOT_FOUND$EDGE(?:[.!]$EDGE\\s|。)")

    /** Whether [text] is no answer at all, or the [NOT_FOUND] reply, never read from how an answer is worded. */
    fun isNotFoundReply(text: String): Boolean = text.isBlank() || opensNotFound(text)

    /**
     * Whether [text] opens with [NOT_FOUND], alone on its line or as a sentence of its own. Anywhere further on, or
     * going on with a sentence, it is the notes' own word, an HTTP status in a code vault.
     */
    fun opensNotFound(text: String): Boolean {
        val first = text
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            .orEmpty()

        val isAlone = first.trim { !it.isLetterOrDigit() && it != WORD_MARK } == NOT_FOUND
        return isAlone || SENTENCE.containsMatchIn(first)
    }
}
