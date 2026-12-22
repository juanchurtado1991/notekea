package app.notekea.chat.domain.answer

/**
 * An answer from the notes: its [text], which cites its [sources] as `[1]`, `[2]`… in the order they first appear.
 */
data class Answer(
    val text: String,
    val sources: List<AnswerSource>
)
