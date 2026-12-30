package app.notekea.search.domain

import app.notekea.core.notes.domain.NoteFile
import app.notekea.core.notes.domain.RelativePath

data class IndexPlan(
    val read: List<NoteFile>,
    val remove: List<RelativePath>,
    val unchanged: Int,
    val skipped: List<SkippedNote> = emptyList()
) {
    val isEmpty: Boolean get() = read.isEmpty() && remove.isEmpty()
}
