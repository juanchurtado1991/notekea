package app.notekea.feature.query.presentation.model

import app.notekea.core.common.files.RelativePath
import app.notekea.core.notes.domain.files.NoteEntry
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.feature.query.domain.QueryFilter
import app.notekea.feature.query.domain.QuerySort
import kotlinx.coroutines.CompletableDeferred

sealed interface QueryIntent {
    data class OnNotesChange(val notes: Collection<NoteEntry>) : QueryIntent

    data class OnShownChange(val isShown: Boolean) : QueryIntent

    data class OnFilterAdd(val filter: QueryFilter) : QueryIntent

    data class OnFilterChange(val index: Int, val filter: QueryFilter) : QueryIntent

    data class OnFilterRemove(val index: Int) : QueryIntent

    data class OnSortChange(val sort: QuerySort?) : QueryIntent

    data class OnColumnToggle(val column: String) : QueryIntent

    data class OnNoteOpen(val path: RelativePath) : QueryIntent

    data class OnCellChange(val path: RelativePath, val property: NoteProperty) : QueryIntent

    data class OnSave(val path: RelativePath) : QueryIntent

    data object OnNoticeDismiss : QueryIntent

    data class OnDescribe(val request: String) : QueryIntent

    data object OnDescribeStop : QueryIntent

    data object OnModelSettingsOpen : QueryIntent

    data class OnViewChange(val view: QueryView) : QueryIntent

    data class OnGroupChange(val property: String) : QueryIntent

    data class OnCardMove(val path: RelativePath, val value: String) : QueryIntent

    data class OnCardAdd(val value: String, val name: String) : QueryIntent

    class OnFlushRequest(val done: CompletableDeferred<Unit>) : QueryIntent
}
