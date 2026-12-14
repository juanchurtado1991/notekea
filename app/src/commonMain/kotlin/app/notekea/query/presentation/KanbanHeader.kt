package app.notekea.query.presentation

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
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressBar
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolButton
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolMenu
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.query.domain.QueryValueKind
import app.notekea.resources.Res
import app.notekea.resources.kanban_board
import app.notekea.resources.kanban_columns
import app.notekea.resources.kanban_filters
import app.notekea.resources.kanban_table
import app.notekea.resources.properties_known_status
import app.notekea.resources.query_count_of
import app.notekea.resources.query_describe_wait
import org.jetbrains.compose.resources.stringResource

/**
 * The top of the Kanban tab (design C, 2026-12-14), one quiet line: Filters, the query's description in plain words and
 * how many notes it found, then what the board's columns are and Board or Table; a moving bar while it is read. Filters unfolds the query's rules,
 * sort, columns and saving below, as the Query tab had them: the query stays at hand without leading.
 */
@Composable
internal fun KanbanHeader(
    state: QueryState,
    saveTarget: RelativePath?,
    onIntent: (QueryIntent) -> Unit
) {
    var areFiltersOpen by rememberSaveable { mutableStateOf(value = state.query.filters.isNotEmpty()) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(all = NotekeaDimensions.SpacingS),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingS),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FiltersButton(
            count = state.query.filters.size,
            isOpen = areFiltersOpen,
            onClick = { areFiltersOpen = !areFiltersOpen }
        )

        QueryDescribeField(
            isDescribing = state.isDescribing,
            onDescribe = { onIntent(QueryIntent.OnDescribe(request = it)) },
            onStop = { onIntent(QueryIntent.OnDescribeStop) },
            modifier = Modifier.weight(weight = 1f)
        )

        if (!state.isLoading) {
            Text(
                text = stringResource(resource = Res.string.query_count_of, state.result.rows.size, state.result.total),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (state.view == QueryView.BOARD) GroupMenu(state = state, onIntent = onIntent)

        ViewToggle(view = state.view, onIntent = onIntent)
    }

    // While the description becomes rules, a moving bar under the line says it is working.
    if (state.isDescribing) {
        NotekeaProgressBar(
            label = stringResource(resource = Res.string.query_describe_wait),
            fraction = null,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (areFiltersOpen) QueryBar(state = state, saveTarget = saveTarget, onIntent = onIntent)
}

/** Filters, with how many there are, in the accent while they are open or there are any. */
@Composable
private fun FiltersButton(count: Int, isOpen: Boolean, onClick: () -> Unit) {
    val filters = stringResource(resource = Res.string.kanban_filters)

    NotekeaToolButton(
        icon = NotekeaIcons.QueryFilters,
        text = if (count == 0) filters else "$filters · $count",
        onClick = onClick,
        tint = if (isOpen || count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    )
}

/** "Columns: Status", choosing the property the columns are the values of: the status, or a text property. */
@Composable
private fun GroupMenu(state: QueryState, onIntent: (QueryIntent) -> Unit) {
    val status = KnownProperty.STATUS.key
    val statusLabel = stringResource(resource = Res.string.properties_known_status)

    val texts = state.catalog.keys
        .filter { it.kind == QueryValueKind.TEXT && !KnownProperty.isStatus(key = it.name) }
        .map { it.name }

    val labelOf = { key: String -> if (KnownProperty.isStatus(key = key)) statusLabel else key }

    NotekeaToolMenu(
        icon = NotekeaIcons.Kanban,
        text = stringResource(resource = Res.string.kanban_columns, labelOf(state.groupBy)),
        sections = listOf(
            (listOf(status) + texts).map { key ->
                NotekeaMenuItem(
                    label = labelOf(key),
                    onClick = { onIntent(QueryIntent.OnGroupChange(property = key)) },
                    isChecked = key.equals(other = state.groupBy, ignoreCase = true)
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
                icon = icon,
                label = stringResource(resource = label),
                onClick = { onIntent(QueryIntent.OnViewChange(view = each)) },
                tint = if (each == view) MaterialTheme.colorScheme.primary else null
            )
        }
    }
}

@Preview
@Composable
private fun KanbanHeaderPreview() {
    NotekeaPreviewThemes {
        KanbanHeader(state = QueryPreviewData.state, saveTarget = null, onIntent = {})
    }
}
