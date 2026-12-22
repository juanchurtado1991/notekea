package app.notekea.templates.presentation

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
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.notes.presentation.notesErrorMessage
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPalette
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPaletteItem
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.template_example_name
import app.notekea.resources.template_example_text
import app.notekea.resources.template_picker_create
import app.notekea.resources.template_picker_empty_message
import app.notekea.resources.template_picker_empty_title
import app.notekea.resources.template_picker_new_note_placeholder
import app.notekea.resources.template_picker_no_folder_message
import app.notekea.resources.template_picker_no_folder_title
import app.notekea.resources.template_picker_no_match_message
import app.notekea.resources.template_picker_no_match_title
import app.notekea.resources.template_picker_placeholder
import org.jetbrains.compose.resources.stringResource

private const val PREVIEW_HEIGHT_DP = 420
private const val PREVIEW_WIDTH_DP = 760
private const val ROWS_MAX_HEIGHT_DP = 320

/**
 * The template picker palette over the workspace, while [TemplatePickerState.isOpen]: the matching templates by name.
 * Without a templates folder it explains what one is for and offers Create, which makes it with an example; an empty
 * folder and a search that matches nothing say what to do.
 */
@Composable
fun TemplatePickerContent(
    state: TemplatePickerState,
    platformConventions: PlatformConventions,
    onIntent: (TemplatePickerIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.isOpen) return

    val placeholder = if (state.target is TemplateTarget.NewNote) {
        Res.string.template_picker_new_note_placeholder
    } else {
        Res.string.template_picker_placeholder
    }

    NotekeaPalette(
        state.query,
        { onIntent(TemplatePickerIntent.OnQueryChange(it)) },
        stringResource(placeholder),
        { step ->
            onIntent(
                if (step > 0) {
                    TemplatePickerIntent.OnSelectNext
                } else {
                    TemplatePickerIntent.OnSelectPrevious
                }
            )
        },
        { onIntent(TemplatePickerIntent.OnConfirm) },
        { onIntent(TemplatePickerIntent.OnClose) },
        modifier
    ) {
        when {
            !state.hasFolder -> {
                NoFolder(
                    state,
                    platformConventions,
                    onIntent
                )
            }

            state.rows.isEmpty() -> {
                NoTemplates(state)
            }

            else -> {
                Rows(state.rows, state.selectedIndex, onIntent)
            }
        }
    }
}

/** The rows, scrolling in a short window and keeping the selected one in view as the arrows move it. */
@Composable
private fun Rows(
    rows: List<TemplatePickerRow>,
    selectedIndex: Int,
    onIntent: (TemplatePickerIntent) -> Unit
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
        itemsIndexed(
            rows,
            { _, row -> row.path.value }
        ) { index, row ->
            NotekeaPaletteItem(
                row.name,
                { onIntent(TemplatePickerIntent.OnRowClick(index)) },
                selected = index == selectedIndex
            )
        }
    }
}

/** No templates folder: what it is for, and Create, which makes it with an example (or why that failed). */
@Composable
private fun NoFolder(
    state: TemplatePickerState,
    platformConventions: PlatformConventions,
    onIntent: (TemplatePickerIntent) -> Unit
) {
    val exampleName = stringResource(Res.string.template_example_name)
    val exampleText = stringResource(Res.string.template_example_text)

    EmptyState(
        stringResource(Res.string.template_picker_no_folder_title),
        state.error?.let {
            notesErrorMessage(it, platformConventions)
        }
            ?: stringResource(Res.string.template_picker_no_folder_message, state.folder),
        Modifier.fillMaxWidth(),
        {
            NotekeaButton(
                stringResource(Res.string.template_picker_create),
                {
                    onIntent(
                        TemplatePickerIntent.OnCreateFolderClick(
                            exampleName,
                            exampleText
                        )
                    )
                },
                enabled = !state.isCreating
            )
        }
    )
}

/** An empty templates folder, or a search that matches none of its templates. */
@Composable
private fun NoTemplates(state: TemplatePickerState) {
    val message = if (state.hasTemplates) {
        stringResource(Res.string.template_picker_no_match_message, state.folder)
    } else {
        stringResource(Res.string.template_picker_empty_message, state.folder)
    }

    val titleResource = if (state.hasTemplates) {
        Res.string.template_picker_no_match_title
    } else {
        Res.string.template_picker_empty_title
    }

    EmptyState(
        stringResource(titleResource),
        message,
        Modifier.fillMaxWidth()
    )
}

@Composable
private fun TemplatePickerPreviewFrame(state: TemplatePickerState) {
    NotekeaPreviewThemes {
        Box(
            Modifier.size(PREVIEW_WIDTH_DP.dp, PREVIEW_HEIGHT_DP.dp)
        ) {
            TemplatePickerContent(
                state,
                PreviewPlatformConventions.linux,
                {}
            )
        }
    }
}

@Preview
@Composable
private fun TemplatePickerContentPreview() {
    TemplatePickerPreviewFrame(
        TemplatePickerState(
            true,
            rows = listOf("Meeting notes", "Weekly review", "Work/Project kickoff").map {
                TemplatePickerRow(RelativePath("Templates/$it.md"), it)
            },
            hasTemplates = true
        )
    )
}

@Preview
@Composable
private fun TemplatePickerNoFolderPreview() {
    TemplatePickerPreviewFrame(
        TemplatePickerState(true, hasFolder = false)
    )
}

@Preview
@Composable
private fun TemplatePickerEmptyPreview() {
    TemplatePickerPreviewFrame(TemplatePickerState(true))
}
