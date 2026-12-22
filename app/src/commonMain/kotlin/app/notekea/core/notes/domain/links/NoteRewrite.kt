package app.notekea.core.notes.domain.links

import app.notekea.core.notes.domain.RelativePath

data class NoteRewrite(
    val path: RelativePath,
    val original: String,
    val updated: String
) {
    /** The same change the other way, which takes it back. */
    fun reversed(): NoteRewrite = copy(original = updated, updated = original)
}
