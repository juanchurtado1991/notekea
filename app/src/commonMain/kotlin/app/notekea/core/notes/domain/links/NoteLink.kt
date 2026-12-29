package app.notekea.core.notes.domain.links

/**
 * [targetStart] and [targetEnd] (exclusive) cover only the target, so a rewrite keeps alias, heading, block and link
 * text untouched. An embed ([isEmbed], `![](pic.png)`) shows its file, which among several of a name is not always the
 * one a link leads to.
 */
data class NoteLink(
    val targetStart: Int,
    val targetEnd: Int,
    val target: String,
    val kind: LinkKind,
    val isEmbed: Boolean = false
)
