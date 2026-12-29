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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.domain.frontmatter.KnownProperty
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaLoadingLine
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaNotice
import app.notekea.core.presentation.designsystem.components.layout.NotekeaLazyScrollArea
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.query.domain.QueryResult
import app.notekea.query.domain.QueryTranslation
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
import app.notekea.resources.query_describe_unknown_tag
import app.notekea.resources.query_describe_unknown_tag_alone
import app.notekea.resources.query_describe_wait
import app.notekea.resources.query_no_matches
import app.notekea.resources.query_no_matches_message
import app.notekea.resources.query_notice_dismiss
import app.notekea.resources.query_saved
import app.notekea.resources.query_unknown_property
import app.notekea.resources.query_write_failed
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The Kanban tab: the board or table of what the query finds. [saveTarget] is the note a query can be saved in. */
@Composable
fun QueryContent(
    state: QueryState,
    onIntent: (QueryIntent) -> Unit,
    saveTarget: RelativePath?,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize()) {
        KanbanHeader(state, saveTarget, onIntent)

        // While a description becomes rules, the line under the query moves.
        if (state.isDescribing) {
            NotekeaLoadingLine(stringResource(Res.string.query_describe_wait))
        } else {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }

        QueryNoticeLine(state.notice, onIntent)

        UnknownProperties(state.result.unknown)

        when {
            state.isLoading -> {}

            state.view == QueryView.BOARD -> {
                KanbanBoard(
                    state.board,
                    state.statuses,
                    KnownProperty.isStatus(state.groupBy),
                    onIntent,
                    Modifier.weight(1f).fillMaxWidth()
                )
            }

            state.result.rows.isEmpty() -> {
                Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    Alignment.Center
                ) {
                    EmptyState(
                        stringResource(Res.string.query_no_matches),
                        stringResource(Res.string.query_no_matches_message)
                    )
                }
            }

            else -> {
                ResultTable(
                    state,
                    onIntent,
                    Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ResultTable(state: QueryState, onIntent: (QueryIntent) -> Unit, modifier: Modifier) {
    val result: QueryResult = state.result
    val list = rememberLazyListState()

    Column(modifier) {
        QueryHeader(
            result.columns,
            state.query.sort,
            { onIntent(QueryIntent.OnSortChange(it)) }
        )

        NotekeaLazyScrollArea(
            list,
            Modifier.weight(1f)
        ) {
            LazyColumn(
                state = list,
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    result.rows,
                    { _, row -> row.path.value }
                ) { index, row ->
                    QueryTableRow(
                        row,
                        index,
                        result.columns,
                        onIntent
                    )
                }
            }
        }
    }
}

/** What the last write told the person, until dismissed. */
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
            stringResource(Res.string.query_write_failed)
        }

        is QueryNotice.NotTranslated -> {
            failureText(notice.failure)
        }

        null -> {
            return
        }
    }

    val hasFailed = notice !is QueryNotice.Saved && notice !is QueryNotice.AlreadySaved

    NotekeaNotice(
        message,
        if (hasFailed) NotekeaIcons.CalloutWarning else NotekeaIcons.Checked,
        stringResource(Res.string.query_notice_dismiss),
        { onIntent(QueryIntent.OnNoticeDismiss) },
        Modifier.fillMaxWidth().padding(NotekeaDimensions.SpacingS)
    )
}

@Composable
private fun failureText(failure: QueryTranslation.Failure): String = when (failure) {
    is QueryTranslation.UnknownProperty -> {
        unknownText(
            Res.string.query_describe_unknown,
            Res.string.query_describe_unknown_alone,
            failure.property,
            failure.suggestions
        )
    }

    is QueryTranslation.UnknownFolder -> {
        unknownText(
            Res.string.query_describe_unknown_folder,
            Res.string.query_describe_unknown_folder_alone,
            failure.folder,
            failure.suggestions
        )
    }

    is QueryTranslation.UnknownTag -> {
        unknownText(
            Res.string.query_describe_unknown_tag,
            Res.string.query_describe_unknown_tag_alone,
            failure.tag,
            failure.suggestions
        )
    }

    QueryTranslation.NoModel -> {
        stringResource(Res.string.query_describe_no_model)
    }

    QueryTranslation.Failed -> {
        stringResource(Res.string.query_describe_failed)
    }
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
        NotekeaMutedText(
            stringResource(resource = Res.string.query_unknown_property, property),
            Modifier.padding(
                NotekeaDimensions.SpacingM,
                NotekeaDimensions.SpacingXs
            )
        )
    }
}

@Preview
@Composable
private fun QueryNoticeLinePreview() {
    NotekeaPreviewThemes { QueryNoticeLine(QueryNotice.WriteFailed, {}) }
}

@Preview
@Composable
private fun UnknownPropertiesPreview() {
    NotekeaPreviewThemes { UnknownProperties(QueryPreviewData.state.result.columns) }
}

@Preview
@Composable
private fun QueryContentPreview() {
    NotekeaPreviewThemes {
        QueryContent(QueryPreviewData.state, {}, null)
    }
}
