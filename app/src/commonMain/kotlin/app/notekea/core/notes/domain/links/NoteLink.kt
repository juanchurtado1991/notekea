package app.notekea.core.notes.domain.links

/**
 * [targetStart] and [targetEnd] (exclusive) cover only the target, so a rewrite keeps alias, heading, block and link
 * text untouched.
 */
data class NoteLink(
    val targetStart: Int,
    val targetEnd: Int,
    val target: String,
    val kind: LinkKind
)
