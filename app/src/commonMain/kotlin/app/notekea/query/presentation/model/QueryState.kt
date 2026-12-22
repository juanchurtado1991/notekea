package app.notekea.query.presentation.model

import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.preferences.domain.PropertyPreferences
import app.notekea.query.domain.BoardColumn
import app.notekea.query.domain.QueryCatalog
import app.notekea.query.domain.QueryResult
import app.notekea.query.domain.VaultQuery

/**
 * The Kanban tab: [result] as a table and as a [board] grouped by [groupBy] (by default the status, whose columns are
 * [statuses]). [notesVersion] grows with every change to the notes. Describing needs a [model] that can answer.
 */
data class QueryState(
    val query: VaultQuery = VaultQuery(),
    val result: QueryResult = QueryResult(),
    val catalog: QueryCatalog = QueryCatalog(),
    val isLoading: Boolean = true,
    val notesVersion: Int = 0,
    val notice: QueryNotice? = null,
    val isDescribing: Boolean = false,
    val view: QueryView = QueryView.BOARD,
    val groupBy: String = KnownProperty.STATUS.key,
    val statuses: List<String> = PropertyPreferences.DEFAULT_STATUSES,
    val board: List<BoardColumn> = emptyList(),
    val model: ModelReadiness = ModelReadiness.CHECKING
)
