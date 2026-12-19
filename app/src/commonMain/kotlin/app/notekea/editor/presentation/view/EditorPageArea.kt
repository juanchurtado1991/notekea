package app.notekea.editor.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.editor.presentation.model.EditorHeaderData
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.outline.OutlineContent
import app.notekea.editor.presentation.outline.OutlineFocus
import app.notekea.editor.presentation.outline.OutlineRail
import app.notekea.editor.presentation.outline.OutlineTracker

private const val PREVIEW_HEIGHT_DP = 520
private const val PREVIEW_WIDTH_DP = 1000

/**
 * The note's page with its outline at the right edge ([OutlineRail]), over the page rather than beside it; a note
 * without headings has none. [outlineFocus] is the active pane's, which `Mod+Shift+O` reaches, as
 * are its [footer] and the requests to show it ([foot]).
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
    modifier: Modifier = Modifier,
    footer: NoteFooter? = null,
    foot: FootReveal? = null
) {
    val currentOnIntent = rememberUpdatedState(newValue = onIntent)

    val outline = remember(state.outline, tracker) {
        OutlineContent(
            headings = state.outline,
            current = { tracker.current },
            onHeadingClick = { currentOnIntent.value(EditorIntent.OnHeadingClick(index = it)) },
            onLeave = { currentOnIntent.value(EditorIntent.OnFocusRequest()) }
        )
    }

    Box(modifier = modifier) {
        NoteTextSize {
            EditorList(
                state = state,
                page = page,
                header = header,
                platformConventions = platformConventions,
                onIntent = onIntent,
                footer = footer,
                foot = foot
            )
        }

        if (outline.headings.isNotEmpty()) {
            OutlineRail(
                content = outline,
                focus = outlineFocus,
                modifier = Modifier.align(alignment = Alignment.CenterEnd)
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
