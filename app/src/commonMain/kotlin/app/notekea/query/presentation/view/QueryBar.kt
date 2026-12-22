package app.notekea.query.presentation.view

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolButton
import app.notekea.core.presentation.designsystem.components.layout.NotekeaToolMenu
import app.notekea.core.presentation.designsystem.components.menus.NotekeaMenuItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.query.domain.QueryCatalog
import app.notekea.query.domain.QuerySort
import app.notekea.query.domain.VaultQuery
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.model.QueryPreviewData
import app.notekea.query.presentation.model.QueryState
import app.notekea.resources.Res
import app.notekea.resources.query_add_filter
import app.notekea.resources.query_columns
import app.notekea.resources.query_matching
import app.notekea.resources.query_save_in
import app.notekea.resources.query_sort
import app.notekea.resources.query_sort_ascending
import app.notekea.resources.query_sort_descending
import app.notekea.resources.query_sort_name
import org.jetbrains.compose.resources.stringResource

/**
 * The query above its table: a toolbar with Sort, Columns and, with a note at hand,
 * saving it in [saveTarget], over its filters as [QueryRules]. With no filter, Add filter starts the first.
 */
@Composable
internal fun QueryBar(
    state: QueryState,
    saveTarget: RelativePath?,
    onIntent: (QueryIntent) -> Unit
) {
    var isAdding by remember { mutableStateOf(false) }

    val hasRules = state.query.filters.isNotEmpty() || isAdding

    Column(Modifier.fillMaxWidth().padding(bottom = NotekeaDimensions.SpacingXs)) {
        Row(
            Modifier.fillMaxWidth().padding(
                NotekeaDimensions.SpacingM,
                NotekeaDimensions.SpacingXs
            ),
            Arrangement.spacedBy(NotekeaDimensions.SpacingS),
            Alignment.CenterVertically
        ) {
            RulesTitle(
                hasRules,
                { isAdding = true }
            )

            Spacer(Modifier.weight(1f))

            SortMenu(state.query, state.catalog, onIntent)

            ColumnsMenu(state, onIntent)

            saveTarget?.let { SaveButton(it, onIntent) }
        }

        QueryRules(
            state.query.filters,
            state.catalog,
            isAdding,
            { isAdding = it },
            onIntent
        )
    }
}

/** What the rules below do or, with none, Add filter. */
@Composable
private fun RulesTitle(hasRules: Boolean, onAdd: () -> Unit) {
    if (hasRules) {
        Text(
            stringResource(Res.string.query_matching),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    } else {
        NotekeaToolButton(
            NotekeaIcons.AddRow,
            stringResource(Res.string.query_add_filter),
            onAdd,
            MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SaveButton(note: RelativePath, onIntent: (QueryIntent) -> Unit) {
    NotekeaToolButton(
        NotekeaIcons.QuerySave,
        stringResource(resource = Res.string.query_save_in, note.nameWithoutExtension),
        { onIntent(QueryIntent.OnSave(note)) },
        MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun SortMenu(query: VaultQuery, catalog: QueryCatalog, onIntent: (QueryIntent) -> Unit) {
    val sort = query.sort

    val choose = { chosen: QuerySort? -> onIntent(QueryIntent.OnSortChange(chosen)) }

    val byName = NotekeaMenuItem(
        stringResource(Res.string.query_sort_name),
        { choose(null) },
        isChecked = sort == null
    )

    val keys = catalog.keys.map { key ->
        NotekeaMenuItem(
            key.name,
            {
                choose(
                    QuerySort(
                        key.name,
                        sort?.isDescending == true
                    )
                )
            },
            isChecked = sort?.property == key.name
        )
    }

    val order = sort?.let { current ->
        listOf(
            NotekeaMenuItem(
                stringResource(Res.string.query_sort_ascending),
                { choose(current.copy(isDescending = false)) },
                isChecked = !current.isDescending
            ),
            NotekeaMenuItem(
                stringResource(Res.string.query_sort_descending),
                { choose(current.copy(isDescending = true)) },
                isChecked = current.isDescending
            )
        )
    }

    NotekeaToolMenu(
        NotekeaIcons.QuerySort,
        stringResource(Res.string.query_sort),
        listOfNotNull(listOf(byName) + keys, order)
    )
}

@Composable
private fun ColumnsMenu(state: QueryState, onIntent: (QueryIntent) -> Unit) {
    val shown = state.query.columns ?: state.result.columns
    val catalog = state.catalog

    NotekeaToolMenu(
        NotekeaIcons.QueryColumns,
        stringResource(Res.string.query_columns),
        listOf(
            catalog.keys.map { key ->
                NotekeaMenuItem(
                    key.name,
                    { onIntent(QueryIntent.OnColumnToggle(key.name)) },
                    isChecked = key.name in shown,
                    keepsMenuOpen = true
                )
            }
        )
    )
}

@Preview
@Composable
private fun QueryBarPreview() {
    NotekeaPreviewThemes {
        QueryBar(
            QueryPreviewData.state,
            RelativePath("Books/Reading list.md"),
            {}
        )
    }
}
