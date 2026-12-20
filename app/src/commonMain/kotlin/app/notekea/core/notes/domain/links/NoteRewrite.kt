package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

/**
 * A note rewritten: its text as it was read, and the text to write, with [linkCount] links rewritten (none for a
 * write that changes no link, such as a task ticked).
 */
data class NoteRewrite(
    val path: RelativePath,
    val original: String,
    val updated: String,
    val linkCount: Int = 0
) {
    /** The same change the other way, which takes it back. */
    fun reversed(): NoteRewrite = copy(original = updated, updated = original)
}
