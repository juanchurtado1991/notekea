package app.notekea.feature.chat.domain.prompt

object AnswerPrompt {
    const val NOT_FOUND = "NOT_FOUND"
    private const val WORD_MARK = '_'
    private const val EDGE = "[^\\p{L}\\p{N}\\s_`.]*"

    // Closes the mark: punctuation followed by space or nothing, or wide punctuation; Markdown, quotes and code signs
    // close nothing.
    private const val WIDE_CLOSE = "[。；：，、！？]"
    private const val CLOSE = "(?![*\"'#&@%/\\\\])[\\p{Po}\\p{Pd}][^\\p{L}\\p{N}\\s_`]*(?:\\s|$)"
    private val CLOSED = Regex("^\\s*$EDGE$NOT_FOUND$EDGE\\s*(?:$WIDE_CLOSE|$CLOSE)")

    fun isNotFoundReply(text: String): Boolean = text.isBlank() || opensNotFound(text)

    /** NOT_FOUND counts only at the start, alone or before punctuation: elsewhere it is the notes' own word. */
    fun opensNotFound(text: String): Boolean {
        val first = text
            .lineSequence()
            .firstOrNull { it.isNotBlank() }
            .orEmpty()

        val isAlone = first.trim { !it.isLetterOrDigit() && it != WORD_MARK } == NOT_FOUND
        return isAlone || CLOSED.containsMatchIn(first)
    }
}
