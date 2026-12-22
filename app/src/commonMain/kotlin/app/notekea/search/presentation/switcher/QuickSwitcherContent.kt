package app.notekea.search.presentation.switcher

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.components.feedback.NotekeaProgressIndicator
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPalette
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPaletteItem
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTab
import app.notekea.core.presentation.designsystem.components.tabs.NotekeaTabRow
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.switcher_content_hint_message
import app.notekea.resources.switcher_content_hint_title
import app.notekea.resources.switcher_empty_vault_message
import app.notekea.resources.switcher_empty_vault_title
import app.notekea.resources.switcher_error
import app.notekea.resources.switcher_exact_words
import app.notekea.resources.switcher_mode_content
import app.notekea.resources.switcher_mode_notes
import app.notekea.resources.switcher_no_match_content
import app.notekea.resources.switcher_no_match_notes
import app.notekea.resources.switcher_no_match_title
import app.notekea.resources.switcher_placeholder_content
import app.notekea.resources.switcher_placeholder_link
import app.notekea.resources.switcher_placeholder_notes
import app.notekea.resources.switcher_searching
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_HEIGHT_DP = 520
private const val PREVIEW_WIDTH_DP = 760
private const val RESULTS_MAX_HEIGHT_DP = 440
private const val ROW_CONTENT_TYPE = "result"

/**
 * The quick switcher palette over the vault workspace, while [QuickSwitcherState.isOpen]: tabs for names and content
 * (Tab switches), the search field, and the results, the selected one kept in view. While a content search runs the
 * previous results stay, with a small indicator by the tabs. Each empty case says what to do.
 */
@Composable
fun QuickSwitcherContent(
    state: QuickSwitcherState,
    onIntent: (QuickSwitcherIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isOpen) return
    val isLinking = state.purpose == QuickSwitcherPurpose.LINK

    val header: (@Composable () -> Unit)? = if (isLinking) {
        null
    } else {
        { ModeTabs(state.mode, state.isSearching, onIntent) }
    }

    val onTab = if (isLinking) {
        null
    } else {
        (
            { onIntent(QuickSwitcherIntent.OnModeSwitch) }
        )
    }

    NotekeaPalette(
        state.query,
        { onIntent(QuickSwitcherIntent.OnQueryChange(it)) },
        stringResource(placeholderOf(state)),
        { step ->
            onIntent(
                if (step > 0) {
                    QuickSwitcherIntent.OnSelectNext
                } else {
                    QuickSwitcherIntent.OnSelectPrevious
                }
            )
        },
        { onIntent(QuickSwitcherIntent.OnConfirm) },
        { onIntent(QuickSwitcherIntent.OnClose) },
        modifier,
        onTab,
        header
    ) { SwitcherBody(state, onIntent) }
}

/** What the search field invites to type: a note to link, a note name, or text inside notes. */
private fun placeholderOf(state: QuickSwitcherState): StringResource = when {
    state.purpose == QuickSwitcherPurpose.LINK -> Res.string.switcher_placeholder_link
    state.mode == QuickSwitcherMode.NOTES -> Res.string.switcher_placeholder_notes
    else -> Res.string.switcher_placeholder_content
}

@Composable
private fun SwitcherBody(state: QuickSwitcherState, onIntent: (QuickSwitcherIntent) -> Unit) {
    when {
        state.hasUnexpectedError -> {
            Text(
                stringResource(Res.string.switcher_error),
                Modifier.padding(NotekeaDimensions.SpacingM),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        state.rows.isNotEmpty() -> {
            Column {
                Results(state.rows, state.selectedIndex, onIntent)
                if (state.showsExactWords) ExactWordsNote()
            }
        }

        state.isSearching -> {}

        else -> {
            NoResults(state)
        }
    }
}

@Composable
private fun ExactWordsNote() {
    Text(
        stringResource(Res.string.switcher_exact_words),
        Modifier.padding(NotekeaDimensions.SpacingS),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ModeTabs(
    mode: QuickSwitcherMode,
    isSearching: Boolean,
    onIntent: (QuickSwitcherIntent) -> Unit
) {
    val switchTo = { target: QuickSwitcherMode ->
        if (target != mode) onIntent(QuickSwitcherIntent.OnModeSwitch)
    }

    Box {
        NotekeaTabRow(
            mode.ordinal,
            Modifier.fillMaxWidth()
        ) {
            NotekeaTab(
                stringResource(Res.string.switcher_mode_notes),
                mode == QuickSwitcherMode.NOTES,
                { switchTo(QuickSwitcherMode.NOTES) }
            )

            NotekeaTab(
                stringResource(Res.string.switcher_mode_content),
                mode == QuickSwitcherMode.CONTENT,
                { switchTo(QuickSwitcherMode.CONTENT) }
            )
        }

        if (isSearching) {
            NotekeaProgressIndicator(
                stringResource(Res.string.switcher_searching),
                Modifier
                    .align(
                        alignment = Alignment.CenterEnd
                    ).padding(end = NotekeaDimensions.SpacingM)
            )
        }
    }
}

@Composable
private fun Results(
    rows: List<QuickSwitcherRow>,
    selectedIndex: Int,
    onIntent: (QuickSwitcherIntent) -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedIndex, rows) {
        val visible = listState.layoutInfo.visibleItemsInfo

        val isFullyVisible = visible.any { item ->
            item.index == selectedIndex &&
                item.offset >= 0 &&
                item.offset + item.size <= listState.layoutInfo.viewportEndOffset
        }

        if (!isFullyVisible) listState.scrollToItem(selectedIndex)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth().heightIn(max = RESULTS_MAX_HEIGHT_DP.dp),
        verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
    ) {
        itemsIndexed(
            rows,
            { _, row -> row.path.value },
            { _, _ -> ROW_CONTENT_TYPE }
        ) { index, row ->
            NotekeaPaletteItem(
                row.name,
                { onIntent(QuickSwitcherIntent.OnRowClick(row.path)) },
                titleHighlights = row.nameRanges,
                detailHighlights = row.detailRanges,
                selected = index == selectedIndex,
                supportingText = row.folder,
                detail = row.detail
            )
        }
    }
}

@Composable
private fun NoResults(state: QuickSwitcherState) {
    val isNotes = state.mode == QuickSwitcherMode.NOTES
    val strings = Res.string

    val noMatch = if (isNotes) strings.switcher_no_match_notes else strings.switcher_no_match_content

    val (title, message) = when {
        state.query.isNotBlank() -> Res.string.switcher_no_match_title to noMatch
        isNotes -> Res.string.switcher_empty_vault_title to Res.string.switcher_empty_vault_message
        else -> Res.string.switcher_content_hint_title to Res.string.switcher_content_hint_message
    }

    EmptyState(
        stringResource(title),
        stringResource(message),
        Modifier.fillMaxWidth()
    )
}

@Composable
private fun QuickSwitcherPreviewFrame(state: QuickSwitcherState) {
    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) { QuickSwitcherContent(state, {}) }
    }
}

@Preview
@Composable
private fun QuickSwitcherNotesPreview() {
    QuickSwitcherPreviewFrame(QuickSwitcherPreviewData.notes())
}

@Preview
@Composable
private fun QuickSwitcherContentPreview() {
    QuickSwitcherPreviewFrame(QuickSwitcherPreviewData.content())
}

@Preview
@Composable
private fun QuickSwitcherSearchingPreview() {
    QuickSwitcherPreviewFrame(QuickSwitcherPreviewData.content().copy(isSearching = true))
}

@Preview
@Composable
private fun QuickSwitcherNoMatchPreview() {
    QuickSwitcherPreviewFrame(
        QuickSwitcherState(true, query = "zzz")
    )
}

@Preview
@Composable
private fun QuickSwitcherContentHintPreview() {
    QuickSwitcherPreviewFrame(
        QuickSwitcherState(true, QuickSwitcherMode.CONTENT)
    )
}

@Preview
@Composable
private fun QuickSwitcherEmptyVaultPreview() {
    QuickSwitcherPreviewFrame(QuickSwitcherState(true))
}

@Preview
@Composable
private fun QuickSwitcherErrorPreview() {
    QuickSwitcherPreviewFrame(
        QuickSwitcherState(true, query = "corn", hasUnexpectedError = true)
    )
}
