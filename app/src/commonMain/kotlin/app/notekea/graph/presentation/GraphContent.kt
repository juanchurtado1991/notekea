package app.notekea.graph.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaFindBar
import app.notekea.core.presentation.designsystem.components.feedback.EmptyState
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.WindowShortcut
import app.notekea.graph.presentation.model.GraphDirection
import app.notekea.graph.presentation.model.GraphIntent
import app.notekea.graph.presentation.model.GraphPreviewData
import app.notekea.graph.presentation.model.GraphState
import app.notekea.graph.presentation.view.GraphCanvas
import app.notekea.graph.presentation.view.GraphInspector
import app.notekea.graph.presentation.view.GraphToolbar
import app.notekea.graph.presentation.view.folderColor
import app.notekea.resources.Res
import app.notekea.resources.editor_find_count
import app.notekea.resources.editor_find_none
import app.notekea.resources.graph_empty_message
import app.notekea.resources.graph_empty_title
import app.notekea.resources.graph_find
import app.notekea.resources.graph_index_not_ready
import app.notekea.resources.graph_no_note_message
import app.notekea.resources.graph_no_note_title
import app.notekea.resources.graph_too_large
import org.jetbrains.compose.resources.stringResource

private const val INSPECTOR_MAX_HEIGHT_DP = 460
private const val INSPECTOR_WIDTH_DP = 280
private const val LEGEND_DOT_DP = 8
private const val EXCLUDED_ALPHA = 0.45f

/**
 * The graph tab: a compact toolbar, the map and the legend of folders, which also leaves a folder out when clicked. The
 * keyboard walks the map in the pane it is in ([isActive]): arrows move between connected notes, `Enter` opens one,
 * `Space` shows or hides the selected note's card, `Esc` goes back to the note and `Mod+F` finds a note.
 */
@Composable
fun GraphContent(
    state: GraphState,
    platformConventions: PlatformConventions,
    onIntent: (GraphIntent) -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true
) {
    val focus = remember { FocusRequester() }

    LaunchedEffect(focus, state.isSearching, state.selected) {
        if (!state.isSearching) focus.requestFocus()
    }

    if (isActive) {
        WindowShortcut(shortcut = platformConventions.findShortcut) {
            onIntent(GraphIntent.OnSearchOpen)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.surface)
            .focusRequester(focusRequester = focus)
            .onKeyEvent { event ->
                event.type == KeyEventType.KeyDown && onKey(event.key, state.isSearching, onIntent)
            }
            .focusable()
    ) {
        GraphToolbar(state = state, platformConventions = platformConventions, onIntent = onIntent)

        MapArea(
            state = state,
            onIntent = onIntent,
            modifier = Modifier.weight(weight = 1f).fillMaxWidth()
        )

        Footer(state = state, onIntent = onIntent)
    }
}

/** The map, with what the tab has to say over it, and the search. */
@Composable
private fun MapArea(state: GraphState, onIntent: (GraphIntent) -> Unit, modifier: Modifier) {
    Box(modifier = modifier) {
        GraphCanvas(
            state = state,
            onIntent = onIntent,
            modifier = Modifier.fillMaxSize()
        )

        if (state.needsNote) {
            NoNote(
                onIntent = onIntent,
                modifier = Modifier.align(alignment = Alignment.Center)
            )
        }

        // The note's own dot and name sit in the middle; what the tab says goes below them, never over them (the
        // developer's smoke of 2026-12-14).
        if (state.isEmpty) {
            EmptyState(
                title = stringResource(resource = Res.string.graph_empty_title),
                message = stringResource(resource = Res.string.graph_empty_message),
                modifier = Modifier
                    .align(alignment = Alignment.Center)
                    .offset(y = NotekeaDimensions.SpacingXxl * 3)
            )
        }

        val showsInspector =
            state.isInspectorOpen &&
                !state.isEmpty &&
                !state.needsNote

        if (showsInspector) {
            InspectorCard(
                state = state,
                onIntent = onIntent,
                modifier = Modifier
                    .align(alignment = Alignment.TopStart)
                    .padding(all = NotekeaDimensions.SpacingS)
            )
        }

        if (state.isSearching) {
            SearchBar(
                state = state,
                onIntent = onIntent,
                modifier = Modifier.align(
                    alignment = Alignment.TopEnd
                ).padding(all = NotekeaDimensions.SpacingS)
            )
        }
    }
}

/** The selected note's card over the map, its inspector (Finder's, for a file): it stays until hidden. */
@Composable
private fun InspectorCard(state: GraphState, onIntent: (GraphIntent) -> Unit, modifier: Modifier) {
    Surface(
        modifier = modifier
            .width(width = INSPECTOR_WIDTH_DP.dp)
            .heightIn(max = INSPECTOR_MAX_HEIGHT_DP.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = NotekeaDimensions.BorderWidth,
            color = MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = NotekeaDimensions.SpacingS
    ) {
        GraphInspector(
            state = state,
            onIntent = onIntent,
            modifier = Modifier.padding(vertical = NotekeaDimensions.SpacingS)
        )
    }
}

@Composable
private fun NoNote(onIntent: (GraphIntent) -> Unit, modifier: Modifier) {
    EmptyState(
        title = stringResource(resource = Res.string.graph_no_note_title),
        message = stringResource(resource = Res.string.graph_no_note_message),
        modifier = modifier,
        action = {
            NotekeaButton(
                text = stringResource(resource = Res.string.graph_find),
                onClick = { onIntent(GraphIntent.OnSearchOpen) }
            )
        }
    )
}

private fun onKey(key: Key, isSearching: Boolean, onIntent: (GraphIntent) -> Unit): Boolean {
    if (isSearching) {
        if (key == Key.Escape) onIntent(GraphIntent.OnSearchClose)
        return key == Key.Escape
    }

    val intent = when (key) {
        Key.DirectionLeft -> GraphIntent.OnMove(direction = GraphDirection.LEFT)
        Key.DirectionRight -> GraphIntent.OnMove(direction = GraphDirection.RIGHT)
        Key.DirectionUp -> GraphIntent.OnMove(direction = GraphDirection.UP)
        Key.DirectionDown -> GraphIntent.OnMove(direction = GraphDirection.DOWN)
        Key.Enter -> GraphIntent.OnOpenSelected
        Key.Spacebar -> GraphIntent.OnInspectorToggle
        Key.Escape -> GraphIntent.OnBack
        else -> return false
    }

    onIntent(intent)

    return true
}

/** Finds notes by name on the map: Enter goes through them, Esc closes. */
@Composable
private fun SearchBar(state: GraphState, onIntent: (GraphIntent) -> Unit, modifier: Modifier) {
    val label = when {
        state.query.isBlank() -> {
            ""
        }

        state.matches.isEmpty() -> {
            stringResource(resource = Res.string.editor_find_none)
        }

        else -> {
            matchCount(
                index = maxOf(state.matchIndex, 0),
                count = state.matches.size
            )
        }
    }

    NotekeaFindBar(
        query = state.query,
        onQueryChange = { onIntent(GraphIntent.OnQueryChange(query = it)) },
        matchLabel = label,
        onNext = { onIntent(GraphIntent.OnMatchStep(isForward = true)) },
        onPrevious = { onIntent(GraphIntent.OnMatchStep(isForward = false)) },
        onClose = { onIntent(GraphIntent.OnSearchClose) },
        modifier = modifier,
        placeholder = stringResource(resource = Res.string.graph_find)
    )
}

@Composable
private fun matchCount(
    index: Int,
    count: Int
): String = stringResource(Res.string.editor_find_count, index + 1, count)

/** The legend, and what the graph has to say: the index is not ready, or the vault is too large. */
@Composable
private fun Footer(state: GraphState, onIntent: (GraphIntent) -> Unit) {
    val message = when {
        state.isTooLarge -> Res.string.graph_too_large
        state.isWaitingForIndex -> Res.string.graph_index_not_ready
        else -> null
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(all = NotekeaDimensions.SpacingS),
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingM),
        verticalAlignment = Alignment.CenterVertically
    ) {
        state.folders.forEach { folder ->
            LegendItem(
                folder = folder,
                folders = state.folders,
                isExcluded = folder in state.excludedFolders,
                onClick = { onIntent(GraphIntent.OnFolderToggle(folder = folder)) }
            )
        }

        message?.let {
            Text(
                text = stringResource(resource = it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendItem(
    folder: String,
    folders: List<String>,
    isExcluded: Boolean,
    onClick: () -> Unit
) {
    val color = folderColor(folder, folders, MaterialTheme.colorScheme.onSurfaceVariant)

    Row(
        modifier = Modifier.clickable(onClick = onClick).pointerHoverIcon(icon = PointerIcon.Hand),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space = NotekeaDimensions.SpacingXs)
    ) {
        Box(
            modifier = Modifier
                .size(size = LEGEND_DOT_DP.dp)
                .background(
                    color = color.copy(alpha = if (isExcluded) EXCLUDED_ALPHA else 1f),
                    shape = CircleShape
                )
        )

        Text(
            text = folder,
            style = MaterialTheme.typography.bodySmall,
            textDecoration = if (isExcluded) TextDecoration.LineThrough else null,
            maxLines = 1
        )
    }
}

@Preview
@Composable
private fun GraphContentPreview() {
    NotekeaPreviewThemes {
        GraphContent(
            state = GraphPreviewData.state.copy(isSearching = true, query = "are"),
            platformConventions = PreviewPlatformConventions.linux,
            onIntent = {}
        )
    }
}
