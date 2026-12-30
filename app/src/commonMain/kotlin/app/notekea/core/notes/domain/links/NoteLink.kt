package app.notekea.core.notes.domain.links

data class NoteLink(
    val targetStart: Int,
    val targetEnd: Int,
    val target: String,
    val kind: LinkKind,
    val isEmbed: Boolean = false
)
