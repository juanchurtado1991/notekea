package app.notekea.chat.domain.prompt

import app.notekea.core.domain.markdown.MarkdownCode

/** The not found reply of an answer from the notes: the word its instructions ask for when they do not hold it. */
object AnswerPrompt {
    const val NOT_FOUND = "NOT_FOUND"

    // [NOT_FOUND] as a word of its own outside code: "HttpStatusCode.NOT_FOUND", or `NOT_FOUND` quoted, is what a
    // code vault's notes say (review 2026-12-11: such an answer was thrown away as not found).
    private val NOT_FOUND_WORD = Regex(pattern = "(?<![\\w.])$NOT_FOUND(?![\\w(])")

    private const val WORD_MARK = '_'

    /** Whether [text] is no answer at all, or the [NOT_FOUND] reply, never read from how an answer is worded. */
    fun isNotFoundReply(text: String): Boolean {
        if (text.isBlank()) return true

        val bare = text.trim {
            !it.isLetterOrDigit() && it != WORD_MARK
        }

        if (bare == NOT_FOUND) return true
        return NOT_FOUND_WORD.containsMatchIn(input = MarkdownCode.withoutCode(text = text))
    }
}
