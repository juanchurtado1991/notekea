package app.notekea.chat.eval.web

/**
 * A web exam (`docs/eval.md`, "Web exams"): a person's [vault] in `smoke-data/vaults`, its memory written in it, and
 * the [cases] written blind for it. A [isSealed] exam is never read nor measured until the end of a round of work.
 */
internal class WebExam(
    val id: String,
    val vault: String,
    val cases: List<WebExamCase>,
    val isSealed: Boolean = false
)
