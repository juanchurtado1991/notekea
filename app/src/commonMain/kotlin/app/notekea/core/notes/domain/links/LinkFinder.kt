package app.notekea.core.notes.domain.links

interface LinkFinder {
    fun find(markdown: String): List<NoteLink>

    fun findWithAttachments(markdown: String): List<NoteLink>
}
