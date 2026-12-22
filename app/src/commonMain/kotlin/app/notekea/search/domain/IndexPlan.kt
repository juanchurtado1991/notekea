package app.notekea.search.domain

import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath

/**
 * What an indexing run does: the notes to [read] (new, changed, or indexed with another version), the indexed notes to
 * [remove], how many are [unchanged], and which of those stay [skipped].
 */
data class IndexPlan(
    val read: List<NoteFile>,
    val remove: List<RelativePath>,
    val unchanged: Int,
    val skipped: List<SkippedNote> = emptyList()
) {
    val isEmpty: Boolean get() = read.isEmpty() && remove.isEmpty()
}
