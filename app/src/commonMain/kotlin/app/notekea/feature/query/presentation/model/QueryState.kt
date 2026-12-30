package app.notekea.feature.query.presentation.model

import app.notekea.core.llm.domain.ModelReadiness
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.notes.domain.properties.PropertyPreferences
import app.notekea.feature.query.domain.QueryCatalog
import app.notekea.feature.query.domain.QueryResult
import app.notekea.feature.query.domain.VaultQuery
import app.notekea.feature.query.domain.board.BoardColumn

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
