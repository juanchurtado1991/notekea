package app.notekea.feature.graph.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.components.NotekeaButton
import app.notekea.core.designsystem.components.NotekeaFindBar
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.components.feedback.EmptyState
import app.notekea.core.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.ui.shortcuts.WindowShortcut
import app.notekea.feature.graph.presentation.model.GraphDirection
import app.notekea.feature.graph.presentation.model.GraphIntent
import app.notekea.feature.graph.presentation.model.GraphPreviewData
import app.notekea.feature.graph.presentation.model.GraphState
import app.notekea.feature.graph.presentation.view.GraphCanvas
import app.notekea.feature.graph.presentation.view.GraphInspector
import app.notekea.feature.graph.presentation.view.GraphToolbar
import app.notekea.feature.graph.presentation.view.folderColor
import app.notekea.resources.Res
import app.notekea.resources.editor_find_count
import app.notekea.resources.editor_find_none
import app.notekea.resources.graph_empty_message
import app.notekea.resources.graph_empty_title
import app.notekea.resources.graph_find
import app.notekea.resources.graph_hidden_message
import app.notekea.resources.graph_index_not_ready
import app.notekea.resources.graph_no_note_message
import app.notekea.resources.graph_no_note_title
import app.notekea.resources.graph_too_large
import org.jetbrains.compose.resources.stringResource

private const val INSPECTOR_MAX_HEIGHT_DP = 460
private const val INSPECTOR_WIDTH_DP = 280
private const val LEGEND_DOT_DP = 8
private const val EXCLUDED_ALPHA = 0.45f

@Composable
fun GraphContent(
    state: GraphState,
    platformConventions: PlatformConventions,
    onIntent: (GraphIntent) -> Unit,
    modifier: Modifier = Modifier,
    isActive: Boolean = true
) {
    val focus = remember { FocusRequester() }

    LaunchedEffect(focus, state.isSearching) {
        if (!state.isSearching) focus.requestFocus()
    }

    if (isActive) {
        WindowShortcut(platformConventions.findShortcut) {
            onIntent(GraphIntent.OnSearchOpen)
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.surface)
            .focusRequester(focusRequester = focus)
            .onKeyEvent { event ->
                event.type == KeyEventType.KeyDown && onKey(event.key, state.isSearching, onIntent)
            }.focusable()
    ) {
        GraphToolbar(state, platformConventions, onIntent)

        MapArea(
            state,
            { intent ->
                if (intent is GraphIntent.OnNoteSelect) focus.requestFocus()
                onIntent(intent)
            },
            Modifier.weight(1f).fillMaxWidth()
        )

        Footer(state, onIntent)
    }
}

@Composable
private fun MapArea(state: GraphState, onIntent: (GraphIntent) -> Unit, modifier: Modifier) {
    Box(modifier) {
        GraphCanvas(
            state,
            onIntent,
            Modifier.fillMaxSize()
        )

        if (state.needsNote) {
            NoNote(onIntent, Modifier.align(Alignment.Center))
        }

        if (state.isEmpty) {
            val message = if (state.hidesFolders) Res.string.graph_hidden_message else Res.string.graph_empty_message

            EmptyState(
                stringResource(Res.string.graph_empty_title),
                stringResource(message),
                Modifier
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
                state,
                onIntent,
                Modifier
                    .align(alignment = Alignment.TopStart)
                    .padding(NotekeaDimensions.SpacingS)
            )
        }

        if (state.isSearching) {
            SearchBar(
                state,
                onIntent,
                Modifier
                    .align(alignment = Alignment.TopEnd)
                    .padding(NotekeaDimensions.SpacingS)
            )
        }
    }
}

@Composable
private fun InspectorCard(state: GraphState, onIntent: (GraphIntent) -> Unit, modifier: Modifier) {
    Surface(
        modifier
            .width(width = INSPECTOR_WIDTH_DP.dp)
            .heightIn(max = INSPECTOR_MAX_HEIGHT_DP.dp),
        MaterialTheme.shapes.medium,
        MaterialTheme.colorScheme.surface,
        border = BorderStroke(NotekeaDimensions.BorderWidth, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = NotekeaDimensions.SpacingS
    ) {
        GraphInspector(
            state,
            onIntent,
            Modifier.padding(vertical = NotekeaDimensions.SpacingS)
        )
    }
}

@Composable
private fun NoNote(onIntent: (GraphIntent) -> Unit, modifier: Modifier) {
    EmptyState(
        stringResource(Res.string.graph_no_note_title),
        stringResource(Res.string.graph_no_note_message),
        modifier,
        {
            NotekeaButton(stringResource(Res.string.graph_find), { onIntent(GraphIntent.OnSearchOpen) })
        }
    )
}

private fun onKey(key: Key, isSearching: Boolean, onIntent: (GraphIntent) -> Unit): Boolean {
    if (isSearching) {
        if (key == Key.Escape) onIntent(GraphIntent.OnSearchClose)
        return key == Key.Escape
    }

    val intent = when (key) {
        Key.DirectionLeft -> GraphIntent.OnMove(GraphDirection.LEFT)
        Key.DirectionRight -> GraphIntent.OnMove(GraphDirection.RIGHT)
        Key.DirectionUp -> GraphIntent.OnMove(GraphDirection.UP)
        Key.DirectionDown -> GraphIntent.OnMove(GraphDirection.DOWN)
        Key.Enter -> GraphIntent.OnOpenSelected
        Key.Spacebar -> GraphIntent.OnInspectorToggle
        Key.Escape -> GraphIntent.OnBack
        else -> return false
    }

    onIntent(intent)

    return true
}

@Composable
private fun SearchBar(state: GraphState, onIntent: (GraphIntent) -> Unit, modifier: Modifier) {
    val label = when {
        state.query.isBlank() -> {
            ""
        }

        state.matches.isEmpty() -> {
            stringResource(Res.string.editor_find_none)
        }

        else -> {
            matchCount(maxOf(state.matchIndex, 0), state.matches.size)
        }
    }

    NotekeaFindBar(
        state.query,
        { onIntent(GraphIntent.OnQueryChange(it)) },
        label,
        { onIntent(GraphIntent.OnMatchStep(true)) },
        { onIntent(GraphIntent.OnMatchStep(false)) },
        { onIntent(GraphIntent.OnSearchClose) },
        modifier,
        stringResource(Res.string.graph_find)
    )
}

@Composable
private fun matchCount(index: Int, count: Int): String = stringResource(Res.string.editor_find_count, index + 1, count)

@Composable
private fun Footer(state: GraphState, onIntent: (GraphIntent) -> Unit) {
    val message = when {
        state.isTooLarge -> Res.string.graph_too_large
        state.isWaitingForIndex -> Res.string.graph_index_not_ready
        else -> null
    }

    Row(
        Modifier.fillMaxWidth().padding(NotekeaDimensions.SpacingS),
        Arrangement.spacedBy(NotekeaDimensions.SpacingM),
        Alignment.CenterVertically
    ) {
        state.folders.forEach { folder ->
            LegendItem(
                folder,
                state.folders,
                folder in state.excludedFolders,
                { onIntent(GraphIntent.OnFolderToggle(folder)) }
            )
        }

        message?.let {
            NotekeaMutedText(stringResource(it))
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
        Modifier
            .toggleable(!isExcluded, role = Role.Checkbox, onValueChange = { onClick() })
            .pointerHoverIcon(PointerIcon.Hand),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
    ) {
        Box(
            Modifier
                .size(size = LEGEND_DOT_DP.dp)
                .background(color.copy(if (isExcluded) EXCLUDED_ALPHA else 1f), CircleShape)
        )

        Text(
            folder,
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
            GraphPreviewData.state.copy(isSearching = true, query = "are"),
            PreviewPlatformConventions.linux,
            {}
        )
    }
}
