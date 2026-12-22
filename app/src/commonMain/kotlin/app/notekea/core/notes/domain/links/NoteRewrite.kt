package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

/** [linkCount] is zero for a write that changes no link, such as a ticked task. */
data class NoteRewrite(
    val path: RelativePath,
    val original: String,
    val updated: String,
    val linkCount: Int = 0
) {
    /** The same change the other way, which takes it back. */
    fun reversed(): NoteRewrite = copy(original = updated, updated = original)
}
