package app.notekea.feature.connections.presentation.related

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.index.IndexRunError
import app.notekea.core.notes.domain.index.RelatedNote

data class RelatedNotesState(
    val note: RelativePath? = null,
    val related: List<RelatedNote> = emptyList(),
    val linked: List<RelativePath> = emptyList(),
    val isIndexReady: Boolean = false,
    val error: IndexRunError? = null,
    val isLinkedOpen: Boolean = false
) {
    val isShown: Boolean
        get() = related.isNotEmpty() || error != null
}
