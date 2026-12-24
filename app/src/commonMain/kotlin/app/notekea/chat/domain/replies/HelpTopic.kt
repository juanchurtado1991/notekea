package app.notekea.chat.domain.replies

/**
 * One guide topic: its [title], which a question finds it by, a request to try ([tryRequest], "…" for the person to
 * finish) and its [text], with `{name}` for a shortcut.
 */
data class HelpTopic(
    val title: String,
    val text: String,
    val tryRequest: String?
)
