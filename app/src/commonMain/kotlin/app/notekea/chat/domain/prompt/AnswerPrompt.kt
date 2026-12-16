package app.notekea.chat.domain.prompt

/** The not found reply of an answer from the notes: the word its instructions ask for when they do not hold it. */
object AnswerPrompt {
    const val NOT_FOUND = "NOT_FOUND"

    /** Whether [text] is no answer at all, or the [NOT_FOUND] reply, never read from how an answer is worded. */
    fun isNotFoundReply(text: String): Boolean = text.isBlank() || NOT_FOUND in text
}
