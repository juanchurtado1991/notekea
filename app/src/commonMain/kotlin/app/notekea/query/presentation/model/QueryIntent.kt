package app.notekea.query.presentation.model

import app.notekea.core.notes.domain.NoteEntry
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.NoteProperty
import app.notekea.query.domain.QueryFilter
import app.notekea.query.domain.QuerySort
import kotlinx.coroutines.CompletableDeferred

sealed interface QueryIntent {
    data class OnNotesChange(val notes: Collection<NoteEntry>) : QueryIntent

    data class OnShownChange(val isShown: Boolean) : QueryIntent

    data class OnFilterAdd(val filter: QueryFilter) : QueryIntent

    data class OnFilterChange(
        val index: Int,
        val filter: QueryFilter
    ) : QueryIntent

    data class OnFilterRemove(val index: Int) : QueryIntent

    data class OnSortChange(val sort: QuerySort?) : QueryIntent

    data class OnColumnToggle(val column: String) : QueryIntent

    data class OnNoteOpen(val path: RelativePath) : QueryIntent

    data class OnCellChange(
        val path: RelativePath,
        val property: NoteProperty
    ) : QueryIntent

    data class OnSave(val path: RelativePath) : QueryIntent

    data object OnNoticeDismiss : QueryIntent

    /** "Describe what you want": the request in plain words becomes the query's controls, to check. */
    data class OnDescribe(val request: String) : QueryIntent

    /** Stops turning a description into rules; nothing changes. */
    data object OnDescribeStop : QueryIntent

    data object OnModelSettingsOpen : QueryIntent

    data class OnViewChange(val view: QueryView) : QueryIntent

    data class OnGroupChange(val property: String) : QueryIntent

    /** A card dropped on the column of [value] (null for notes without it): its note gets that value. */
    data class OnCardMove(
        val path: RelativePath,
        val value: String
    ) : QueryIntent

    /** "New note" under the column of [value]: a note named after [name], with that value, opened. */
    data class OnCardAdd(
        val value: String,
        val name: String
    ) : QueryIntent

    /** The window is about to close: [done] completes once the notes and the query changed are written. */
    class OnFlushRequest(val done: CompletableDeferred<Unit>) : QueryIntent
}
