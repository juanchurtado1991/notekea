package app.notekea.editor.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.platform.label
import app.notekea.editor.presentation.model.EditorHeaderData
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.outline.MarginOutline
import app.notekea.editor.presentation.outline.OutlineButton
import app.notekea.editor.presentation.outline.OutlineContent
import app.notekea.editor.presentation.outline.OutlineFocus
import app.notekea.editor.presentation.outline.OutlinePlace
import app.notekea.editor.presentation.outline.OutlineTracker

private const val PREVIEW_HEIGHT_DP = 520
private const val PREVIEW_WIDTH_DP = 1000

/**
 * The note's page and its outline: in the right margin, the page centred in the room left beside it, or as a button
 * on the toolbar when the pane is narrow ([OutlinePlace]). [outlineFocus] is the active pane's, which `Mod+Shift+O`
 * reaches.
 */
@Composable
internal fun EditorPageArea(
    state: EditorState,
    page: EditorPageState,
    header: EditorHeaderData,
    platformConventions: PlatformConventions,
    onIntent: (EditorIntent) -> Unit,
    tracker: OutlineTracker,
    outlineFocus: OutlineFocus?,
    modifier: Modifier = Modifier
) {
    val currentOnIntent = rememberUpdatedState(newValue = onIntent)
    val ownFocus = remember { FocusRequester() }

    val outline = remember(state.outline, tracker) {
        OutlineContent(
            headings = state.outline,
            current = { tracker.current },
            onHeadingClick = { currentOnIntent.value(EditorIntent.OnHeadingClick(index = it)) },
            onLeave = { currentOnIntent.value(EditorIntent.OnFocusRequest()) }
        )
    }

    BoxWithConstraints(modifier = modifier) {
        val place = OutlinePlace.of(
            paneWidth = maxWidth,
            hasHeadings = outline.headings.isNotEmpty()
        )

        val endRoom = if (place == OutlinePlace.MARGIN) OutlinePlace.MARGIN_WIDTH else 0.dp

        val hint = platformConventions.outlineShortcut.label(
            operatingSystem = platformConventions.operatingSystem
        )

        val button: (@Composable () -> Unit)? = if (place == OutlinePlace.BUTTON) {
            { OutlineButton(content = outline, shortcutHint = hint, focus = outlineFocus) }
        } else {
            null
        }

        CompositionLocalProvider(LocalPageEndRoom provides endRoom) {
            NoteTextSize {
                EditorList(
                    state = state,
                    page = page,
                    header = header,
                    platformConventions = platformConventions,
                    onIntent = onIntent,
                    outlineButton = button
                )
            }
        }

        if (place == OutlinePlace.MARGIN) {
            MarginOutline(
                content = outline,
                focusRequester = outlineFocus?.requester ?: ownFocus,
                modifier = Modifier.align(alignment = Alignment.TopEnd)
            )
        }
    }
}

@Preview
@Composable
private fun EditorPageAreaPreview() {
    val state = EditorPreviewData.state()
    val buffer = remember { EditorPreviewData.buffer() }
    val listState = rememberLazyListState()

    val page = remember {
        EditorPageState(
            buffer = buffer,
            listState = listState,
            focusRequester = FocusRequester(),
            isSource = { false },
            shownPassage = { null },
            isDeck = { false }
        )
    }

    NotekeaPreviewThemes {
        Box(modifier = Modifier.size(width = PREVIEW_WIDTH_DP.dp, height = PREVIEW_HEIGHT_DP.dp)) {
            EditorPageArea(
                state = state,
                page = page,
                header = EditorHeaderData(dayNeighbors = null),
                platformConventions = EditorPreviewData.platformConventions,
                onIntent = {},
                tracker = remember { OutlineTracker() },
                outlineFocus = null
            )
        }
    }
}
