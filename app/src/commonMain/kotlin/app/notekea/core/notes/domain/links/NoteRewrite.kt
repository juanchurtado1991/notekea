package app.notekea.core.notes.domain.links

import app.notekea.core.common.files.RelativePath

data class NoteRewrite(
    val path: RelativePath,
    val original: String,
    val updated: String
) {
    fun reversed(): NoteRewrite = copy(original = updated, updated = original)
}
