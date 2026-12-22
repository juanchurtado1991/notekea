package app.notekea.core.notes.domain.links

/** Finds links to notes in Markdown, in order, ignoring code. */
interface LinkFinder {
    fun find(markdown: String): List<NoteLink>

    /** Plus Markdown links and embeds to attachments: `![](assets/pic.png)`. */
    fun findWithAttachments(markdown: String): List<NoteLink>
}
