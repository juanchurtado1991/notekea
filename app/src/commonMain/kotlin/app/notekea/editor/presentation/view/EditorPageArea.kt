package app.notekea.editor.presentation.view

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.editor.presentation.model.EditorHeaderData
import app.notekea.editor.presentation.model.EditorIntent
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.outline.OutlineContent
import app.notekea.editor.presentation.outline.OutlineFocus
import app.notekea.editor.presentation.outline.OutlineRail
import app.notekea.editor.presentation.outline.OutlineTracker

/**
 * The note's page with its outline over its right edge, none without headings. [outlineFocus], [footer] and [foot] are
 * the active pane's.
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
    val currentOnIntent = rememberUpdatedState(onIntent)

    val outline = remember(state.outline, tracker) {
        OutlineContent(
            state.outline,
            { tracker.current },
            { currentOnIntent.value(EditorIntent.OnHeadingClick(it)) },
            { currentOnIntent.value(EditorIntent.OnFocusRequest()) }
        )
    }

    Box(modifier) {
        NoteTextSize {
            EditorList(
                state,
                page,
                header,
                platformConventions,
                onIntent,
                footer = footer,
                foot = foot
            )
        }

        if (outline.headings.isNotEmpty()) {
            OutlineRail(
                outline,
                outlineFocus,
                Modifier.align(Alignment.CenterEnd)
            )
        }
    }
}
