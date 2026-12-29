package app.notekea.chat.domain.prompt

/** Whether an answer may cite pages: only when what it is written from writes a web address. */
internal object AnswerLinks {
    /** A web address, as a task, a search or a page read writes it. */
    val ADDRESS = Regex("https?://[^\\s)\\]>\"']+")
}
