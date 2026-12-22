package app.notekea.query.presentation.kanban

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.presentation.designsystem.components.NotekeaIconButton
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolButton
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolMenu
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.query.domain.QueryValueKind
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.model.QueryPreviewData
import app.notekea.query.presentation.model.QueryState
import app.notekea.query.presentation.model.QueryView
import app.notekea.query.presentation.view.QueryBar
import app.notekea.query.presentation.view.QueryDescribeField
import app.notekea.query.presentation.view.QueryModelLine
import app.notekea.resources.Res
import app.notekea.resources.kanban_board
import app.notekea.resources.kanban_columns
import app.notekea.resources.kanban_filters
import app.notekea.resources.kanban_table
import app.notekea.resources.properties_known_status
import app.notekea.resources.query_count_of
import org.jetbrains.compose.resources.stringResource

/**
 * The top of the Kanban tab, one quiet line: Filters, the query in plain words (why not, while
 * the model cannot answer), how many notes it found, the board's columns and Board or Table. Filters unfolds the
 * rules, sort, columns and saving below: the query stays at hand without leading.
 */
@Composable
internal fun KanbanHeader(
    state: QueryState,
    saveTarget: RelativePath?,
    onIntent: (QueryIntent) -> Unit
) {
    var areFiltersOpen by rememberSaveable {
        mutableStateOf(
            state.query.filters.isNotEmpty()
        )
    }

    Row(
        Modifier.fillMaxWidth().padding(NotekeaDimensions.SpacingS),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        FiltersButton(
            state.query.filters.size,
            areFiltersOpen,
            { areFiltersOpen = !areFiltersOpen }
        )

        if (state.model.canAsk) {
            QueryDescribeField(
                state.isDescribing,
                { onIntent(QueryIntent.OnDescribe(it)) },
                { onIntent(QueryIntent.OnDescribeStop) },
                Modifier.weight(1f)
            )
        } else {
            QueryModelLine(
                state.model,
                { onIntent(QueryIntent.OnModelSettingsOpen) },
                Modifier.weight(1f)
            )
        }

        if (!state.isLoading) {
            val result = state.result

            val count = stringResource(resource = Res.string.query_count_of, result.rows.size, result.total)

            Text(
                count,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.view == QueryView.BOARD) GroupMenu(state, onIntent)

        ViewToggle(state.view, onIntent)
    }

    if (areFiltersOpen) QueryBar(state, saveTarget, onIntent)
}

/** Filters, with how many there are, in the accent while they are open or there are any. */
@Composable
private fun FiltersButton(count: Int, isOpen: Boolean, onClick: () -> Unit) {
    val filters = stringResource(Res.string.kanban_filters)
    val colors = MaterialTheme.colorScheme
    val isAccented = isOpen || count > 0

    NotekeaToolButton(
        NotekeaIcons.QueryFilters,
        if (count == 0) filters else "$filters · $count",
        onClick,
        if (isAccented) colors.primary else colors.onSurface
    )
}

/** "Columns: Status", choosing the property the columns are the values of: the status, or a text property. */
@Composable
private fun GroupMenu(state: QueryState, onIntent: (QueryIntent) -> Unit) {
    val status = KnownProperty.STATUS.key
    val statusLabel = stringResource(Res.string.properties_known_status)

    val texts = state
        .catalog
        .keys
        .filter {
            it.kind == QueryValueKind.TEXT && !KnownProperty.isStatus(it.name)
        }.map { it.name }

    val labelOf = { key: String ->
        if (KnownProperty.isStatus(key)) statusLabel else key
    }

    NotekeaToolMenu(
        NotekeaIcons.Kanban,
        stringResource(resource = Res.string.kanban_columns, labelOf(state.groupBy)),
        listOf(
            (listOf(status) + texts).map { key ->
                NotekeaMenuItem(
                    labelOf(key),
                    { onIntent(QueryIntent.OnGroupChange(key)) },
                    isChecked = key.equals(state.groupBy, true)
                )
            }
        )
    )
}

/** Board and Table as two icons, the one shown in the accent. */
@Composable
private fun ViewToggle(view: QueryView, onIntent: (QueryIntent) -> Unit) {
    Row {
        listOf(
            Triple(QueryView.BOARD, NotekeaIcons.Kanban, Res.string.kanban_board),
            Triple(QueryView.TABLE, NotekeaIcons.Query, Res.string.kanban_table)
        ).forEach { (each, icon, label) ->
            NotekeaIconButton(
                icon,
                stringResource(label),
                { onIntent(QueryIntent.OnViewChange(each)) },
                tint = if (each == view) MaterialTheme.colorScheme.primary else null
            )
        }
    }
}

@Preview
@Composable
private fun KanbanHeaderPreview() {
    NotekeaPreviewThemes {
        KanbanHeader(QueryPreviewData.state, null, {})
    }
}
