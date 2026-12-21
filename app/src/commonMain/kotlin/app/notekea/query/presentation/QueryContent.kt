package app.notekea.query.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaLoadingLine
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaNotice
import app.notekea.core.presentation.designsystem.components.layout.NotekeaLazyScrollArea
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.query.domain.QueryResult
import app.notekea.query.presentation.kanban.KanbanBoard
import app.notekea.query.presentation.kanban.KanbanHeader
import app.notekea.query.presentation.model.QueryIntent
import app.notekea.query.presentation.model.QueryNotice
import app.notekea.query.presentation.model.QueryPreviewData
import app.notekea.query.presentation.model.QueryState
import app.notekea.query.presentation.model.QueryView
import app.notekea.query.presentation.view.QueryHeader
import app.notekea.query.presentation.view.QueryTableRow
import app.notekea.resources.Res
import app.notekea.resources.query_already_saved
import app.notekea.resources.query_describe_failed
import app.notekea.resources.query_describe_no_model
import app.notekea.resources.query_describe_unknown
import app.notekea.resources.query_describe_unknown_alone
import app.notekea.resources.query_describe_unknown_folder
import app.notekea.resources.query_describe_unknown_folder_alone
import app.notekea.resources.query_describe_wait
import app.notekea.resources.query_no_matches
import app.notekea.resources.query_no_matches_message
import app.notekea.resources.query_notice_dismiss
import app.notekea.resources.query_saved
import app.notekea.resources.query_unknown_property
import app.notekea.resources.query_write_failed
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The Kanban tab: the board of what the query finds, or its table, computed exactly from the
 * notes' properties. A property no note has says so, and no match says what to do. [saveTarget] is the note a query
 * can be saved in.
 */
@Composable
fun QueryContent(
    state: QueryState,
    onIntent: (QueryIntent) -> Unit,
    saveTarget: RelativePath?,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        KanbanHeader(state = state, saveTarget = saveTarget, onIntent = onIntent)

        // While a description becomes rules, the line under the query moves.
        if (state.isDescribing) {
            NotekeaLoadingLine(label = stringResource(resource = Res.string.query_describe_wait))
        } else {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        QueryNoticeLine(notice = state.notice, onIntent = onIntent)

        UnknownProperties(unknown = state.result.unknown)

        when {
            state.isLoading -> {}

            state.view == QueryView.BOARD -> {
                KanbanBoard(
                    columns = state.board,
                    statuses = state.statuses,
                    isStatus = KnownProperty.isStatus(key = state.groupBy),
                    onIntent = onIntent,
                    modifier = Modifier.weight(weight = 1f).fillMaxWidth()
                )
            }

            state.result.rows.isEmpty() -> {
                Box(
                    modifier = Modifier.weight(weight = 1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        title = stringResource(resource = Res.string.query_no_matches),
                        message = stringResource(resource = Res.string.query_no_matches_message)
                    )
                }
            }

            else -> {
                ResultTable(
                    state = state,
                    onIntent = onIntent,
                    modifier = Modifier.weight(weight = 1f)
                )
            }
        }
    }
}

@Composable
private fun ResultTable(state: QueryState, onIntent: (QueryIntent) -> Unit, modifier: Modifier) {
    val result: QueryResult = state.result
    val list = rememberLazyListState()

    Column(modifier = modifier) {
        QueryHeader(
            columns = result.columns,
            sort = state.query.sort,
            onSortChange = { onIntent(QueryIntent.OnSortChange(sort = it)) }
        )

        NotekeaLazyScrollArea(
            state = list,
            modifier = Modifier.weight(weight = 1f)
        ) {
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = result.rows,
                    key = { _, row -> row.path.value }
                ) { index, row ->
                    QueryTableRow(
                        row = row,
                        index = index,
                        columns = result.columns,
                        onIntent = onIntent
                    )
                }
            }
        }
    }
}

/** What the last write told the person, until it is dismissed. */
@Composable
internal fun QueryNoticeLine(notice: QueryNotice?, onIntent: (QueryIntent) -> Unit) {
    val message = when (notice) {
        is QueryNotice.Saved -> {
            stringResource(
                resource = Res.string.query_saved,
                notice.path.nameWithoutExtension
            )
        }

        is QueryNotice.AlreadySaved -> {
            stringResource(
                resource = Res.string.query_already_saved,
                notice.path.nameWithoutExtension
            )
        }

        QueryNotice.WriteFailed -> {
            stringResource(resource = Res.string.query_write_failed)
        }

        is QueryNotice.UnknownProperty -> {
            unknownText(
                withSuggestions = Res.string.query_describe_unknown,
                alone = Res.string.query_describe_unknown_alone,
                name = notice.property,
                suggestions = notice.suggestions
            )
        }

        is QueryNotice.UnknownFolder -> {
            unknownText(
                withSuggestions = Res.string.query_describe_unknown_folder,
                alone = Res.string.query_describe_unknown_folder_alone,
                name = notice.folder,
                suggestions = notice.suggestions
            )
        }

        QueryNotice.NoModel -> {
            stringResource(resource = Res.string.query_describe_no_model)
        }

        QueryNotice.NotUnderstood -> {
            stringResource(resource = Res.string.query_describe_failed)
        }

        null -> {
            return
        }
    }

    val hasFailed = notice !is QueryNotice.Saved && notice !is QueryNotice.AlreadySaved

    NotekeaNotice(
        message = message,
        icon = if (hasFailed) NotekeaIcons.CalloutWarning else NotekeaIcons.Checked,
        dismissLabel = stringResource(resource = Res.string.query_notice_dismiss),
        onDismiss = { onIntent(QueryIntent.OnNoticeDismiss) },
        modifier = Modifier.fillMaxWidth().padding(all = NotekeaDimensions.SpacingS)
    )
}

// "No note has … Did you mean …?", or only the first part when the vault has nothing close: "Did you mean ?" said
// nothing.
@Composable
private fun unknownText(
    withSuggestions: StringResource,
    alone: StringResource,
    name: String,
    suggestions: List<String>
): String = if (suggestions.isEmpty()) {
    stringResource(alone, name)
} else {
    stringResource(withSuggestions, name, suggestions.joinToString())
}

@Composable
internal fun UnknownProperties(unknown: List<String>) {
    unknown.forEach { property ->
        Text(
            text = stringResource(resource = Res.string.query_unknown_property, property),
            modifier = Modifier.padding(
                horizontal = NotekeaDimensions.SpacingM,
                vertical = NotekeaDimensions.SpacingXs
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview
@Composable
private fun QueryNoticeLinePreview() {
    NotekeaPreviewThemes { QueryNoticeLine(notice = QueryNotice.WriteFailed, onIntent = {}) }
}

@Preview
@Composable
private fun UnknownPropertiesPreview() {
    NotekeaPreviewThemes { UnknownProperties(unknown = QueryPreviewData.state.result.columns) }
}

@Preview
@Composable
private fun QueryContentPreview() {
    NotekeaPreviewThemes {
        QueryContent(state = QueryPreviewData.state, onIntent = {}, saveTarget = null)
    }
}
