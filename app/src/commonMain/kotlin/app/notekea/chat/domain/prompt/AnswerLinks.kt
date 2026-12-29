package app.notekea.chat.domain.prompt

/** How a page is cited in what the chat writes. */
internal object AnswerLinks {
    /** The words of a page's link as the prompts show it; the model at times writes them as they are. */
    const val LABEL = "site"

    /** A web address, as a task, a search or a page read writes it. */
    val ADDRESS = Regex("https?://[^\\s)\\]>\"']+")
}
