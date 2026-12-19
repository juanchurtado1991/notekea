package app.notekea.chat.domain.tools.change

/** The person's words for the [template] a new note is made from and for what it [holds]; "" when they say none. */
data class NewNoteWords(
    val template: String = "",
    val holds: String = ""
)
