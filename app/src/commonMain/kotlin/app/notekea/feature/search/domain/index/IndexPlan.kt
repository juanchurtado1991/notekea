package app.notekea.feature.search.domain.index

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteFile

data class IndexPlan(
    val read: List<NoteFile>,
    val remove: List<RelativePath>,
    val unchanged: Int,
    val skipped: List<SkippedNote> = emptyList()
) {
    val isEmpty: Boolean get() = read.isEmpty() && remove.isEmpty()
}
