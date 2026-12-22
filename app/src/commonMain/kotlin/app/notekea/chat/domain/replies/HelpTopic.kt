package app.notekea.chat.domain.replies

/**
 * One guide topic: the [words] people say for it (English and Spanish), a request to try ([tryRequest], "…" for the
 * person to finish) and its [text], with `{name}` for a shortcut.
 */
data class HelpTopic(
    val title: String,
    val words: List<String>,
    val text: String,
    val tryRequest: String?
)
