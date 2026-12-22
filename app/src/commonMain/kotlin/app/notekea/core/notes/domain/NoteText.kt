package app.notekea.core.notes.domain

/** [body] is the text after the frontmatter, with `\n` breaks; [folded] is it folded for searching. */
data class NoteText(
    val body: String,
    val folded: String
)
