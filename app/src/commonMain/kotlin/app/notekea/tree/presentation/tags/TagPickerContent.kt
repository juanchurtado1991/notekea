package app.notekea.tree.presentation.tags

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPalette
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPaletteItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.tag_picker_empty_message
import app.notekea.resources.tag_picker_empty_title
import app.notekea.resources.tag_picker_new
import app.notekea.resources.tag_picker_no_match_message
import app.notekea.resources.tag_picker_no_match_title
import app.notekea.resources.tag_picker_placeholder
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_HEIGHT_DP = 420
private const val PREVIEW_WIDTH_DP = 760
private const val ROWS_MAX_HEIGHT_DP = 320
private const val TAG_MARK = "#"

/**
 * The tag picker palette over the workspace, while [TagPickerState.isOpen]: "Find or create a
 * tag", the matching tags as `#tag`, and "New tag: #name" for a name the vault lacks. An empty vault explains that
 * typing a name creates one; text that matches nothing and is not a valid tag says so.
 */
@Composable
fun TagPickerContent(
    state: TagPickerState,
    onIntent: (TagPickerIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isOpen) return

    NotekeaPalette(
        state.query,
        { onIntent(TagPickerIntent.OnQueryChange(it)) },
        stringResource(Res.string.tag_picker_placeholder),
        { step ->
            onIntent(
                if (step > 0) {
                    TagPickerIntent.OnSelectNext
                } else {
                    TagPickerIntent.OnSelectPrevious
                }
            )
        },
        { onIntent(TagPickerIntent.OnConfirm) },
        { onIntent(TagPickerIntent.OnClose) },
        modifier
    ) {
        if (state.rows.isEmpty()) {
            NoTags(state.query)
        } else {
            Rows(state.rows, state.selectedIndex, onIntent)
        }
    }
}

/** The rows, scrolling in a short window and keeping the selected one in view as the arrows move it. */
@Composable
private fun Rows(
    rows: List<TagPickerRow>,
    selectedIndex: Int,
    onIntent: (TagPickerIntent) -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(selectedIndex, rows) {
        val isVisible = listState.layoutInfo.visibleItemsInfo.any { item ->
            item.index == selectedIndex &&
                item.offset >= 0 &&
                item.offset + item.size <= listState.layoutInfo.viewportEndOffset
        }

        if (!isVisible) listState.scrollToItem(selectedIndex)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxWidth().heightIn(max = ROWS_MAX_HEIGHT_DP.dp),
        verticalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
    ) {
        // A new tag's name is never one of the found tags', so the name alone tells the rows apart.
        itemsIndexed(
            rows,
            { _, row -> row.name }
        ) { index, row ->
            val title = if (row.isNew) {
                stringResource(Res.string.tag_picker_new, row.name)
            } else {
                TAG_MARK +
                    row.name
            }

            NotekeaPaletteItem(
                title,
                { onIntent(TagPickerIntent.OnRowClick(index)) },
                selected = index == selectedIndex
            )
        }
    }
}

@Composable
private fun NoTags(query: String) {
    val strings = Res.string

    val (title, message) = if (query.isNotBlank()) {
        strings.tag_picker_no_match_title to strings.tag_picker_no_match_message
    } else {
        strings.tag_picker_empty_title to strings.tag_picker_empty_message
    }

    EmptyState(
        stringResource(title),
        stringResource(message),
        Modifier.fillMaxWidth()
    )
}

@Composable
private fun TagPickerPreviewFrame(state: TagPickerState) {
    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) { TagPickerContent(state, {}) }
    }
}

@Preview
@Composable
private fun TagPickerContentPreview() {
    TagPickerPreviewFrame(
        TagPickerState(
            true,
            "rec",
            listOf(
                TagPickerRow("recipe"),
                TagPickerRow("recipe/drinks"),
                TagPickerRow("rec", true)
            )
        )
    )
}

@Preview
@Composable
private fun TagPickerContentEmptyPreview() {
    TagPickerPreviewFrame(TagPickerState(true))
}
