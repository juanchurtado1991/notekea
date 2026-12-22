package app.notekea.chat.eval.web

/**
 * A person's [vault], its memory written in it, and the [cases] written blind for it. An [isSealed] exam is never read
 * nor measured until the end of a round.
 */
internal class WebExam(
    val id: String,
    val vault: String,
    val cases: List<WebExamCase>,
    val isSealed: Boolean = false
)
