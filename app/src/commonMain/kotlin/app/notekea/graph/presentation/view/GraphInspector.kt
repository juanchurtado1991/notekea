package app.notekea.graph.presentation.view

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.NotekeaButton
import app.notekea.core.presentation.designsystem.components.NotekeaButtonStyle
import app.notekea.core.presentation.designsystem.components.NotekeaMutedText
import app.notekea.core.presentation.designsystem.components.NotekeaSectionHeader
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.graph.presentation.model.GraphIntent
import app.notekea.graph.presentation.model.GraphPreview
import app.notekea.graph.presentation.model.GraphPreviewData
import app.notekea.graph.presentation.model.GraphState
import app.notekea.resources.Res
import app.notekea.resources.graph_connected_to
import app.notekea.resources.graph_inspector_empty
import app.notekea.resources.graph_link
import app.notekea.resources.graph_link_failed
import app.notekea.resources.graph_link_undo
import app.notekea.resources.graph_linked
import app.notekea.resources.graph_open
import app.notekea.resources.graph_suggested
import org.jetbrains.compose.resources.stringResource

private const val SNIPPET_LINES = 8
private const val MAX_CONNECTED = 6
private const val MAX_SUGGESTED = 5

/**
 * The graph's card of the selected note, as Finder's inspector shows a file: its name and a few lines, then what it
 * connects to and what it could link to, under section headers, with Open always in reach at its foot. A link just
 * made can be undone here.
 */
@Composable
fun GraphInspector(
    state: GraphState,
    onIntent: (GraphIntent) -> Unit,
    modifier: Modifier = Modifier
) {
    val preview = state.preview

    Column(modifier.fillMaxWidth()) {
        Column(
            Modifier
                .weight(weight = 1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            if (preview == null) {
                NotekeaMutedText(
                    stringResource(Res.string.graph_inspector_empty),
                    InsetModifier
                )
            } else {
                Summary(preview)
                Connected(preview, onIntent)
                Suggested(preview, onIntent)
                LinkResult(state, onIntent)
            }
        }

        if (preview != null) {
            NotekeaButton(
                stringResource(Res.string.graph_open),
                { onIntent(GraphIntent.OnOpenSelected) },
                Modifier.fillMaxWidth().padding(NotekeaDimensions.SpacingS),
                NotekeaButtonStyle.SECONDARY
            )
        }
    }
}

/** Where a section header's title starts and its count ends, so the text lines up under them. */
private val InsetModifier = Modifier.padding(
    NotekeaDimensions.SpacingM * 2,
    end = NotekeaDimensions.SpacingS
)

@Composable
private fun Summary(preview: GraphPreview) {
    Column(
        InsetModifier.fillMaxWidth(),
        Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
    ) {
        Text(preview.name, style = MaterialTheme.typography.titleMedium, maxLines = 2)

        if (preview.folder.isNotEmpty()) NotekeaMutedText(preview.folder)

        Text(
            preview.snippet,
            style = MaterialTheme.typography.bodySmall,
            maxLines = SNIPPET_LINES,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun Connected(preview: GraphPreview, onIntent: (GraphIntent) -> Unit) {
    if (preview.connected.isEmpty()) return

    NotekeaSectionHeader(
        stringResource(Res.string.graph_connected_to),
        count = preview.connected.size
    )

    preview
        .connected
        .take(n = MAX_CONNECTED)
        .forEach { path ->
            NoteRow(path, MaterialTheme.colorScheme.primary, onIntent)
        }
}

@Composable
private fun Suggested(preview: GraphPreview, onIntent: (GraphIntent) -> Unit) {
    if (preview.suggested.isEmpty()) return

    NotekeaSectionHeader(
        stringResource(Res.string.graph_suggested),
        count = preview.suggested.size
    )

    preview
        .suggested
        .take(n = MAX_SUGGESTED)
        .forEach { path ->
            NoteRow(path, MaterialTheme.colorScheme.onSurface, onIntent) {
                TextAction(
                    stringResource(Res.string.graph_link),
                    { onIntent(GraphIntent.OnLink(path)) }
                )
            }
        }
}

/** A note's name, which selects it, and what can be done with it at the end. */
@Composable
private fun NoteRow(
    path: RelativePath,
    color: Color,
    onIntent: (GraphIntent) -> Unit,
    action: @Composable () -> Unit = {}
) {
    Row(
        InsetModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            path.nameWithoutExtension,
            Modifier
                .weight(weight = 1f)
                .pointerHoverIcon(icon = PointerIcon.Hand)
                .clickable(role = Role.Button) { onIntent(GraphIntent.OnNoteSelect(path)) },
            style = MaterialTheme.typography.bodySmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        action()
    }
}

/** A small action at a row's end, the size of the row's own text. */
@Composable
private fun TextAction(text: String, onClick: () -> Unit) {
    Text(
        text,
        Modifier
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = NotekeaDimensions.SpacingS),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary
    )
}

/** The link just made, with Undo, or why the note could not be changed. */
@Composable
private fun LinkResult(state: GraphState, onIntent: (GraphIntent) -> Unit) {
    val linked = state.linked

    if (state.linkFailed) {
        Text(
            stringResource(Res.string.graph_link_failed),
            InsetModifier,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error
        )
    } else if (linked != null) {
        Row(
            InsetModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NotekeaMutedText(
                stringResource(Res.string.graph_linked, linked.nameWithoutExtension),
                Modifier.weight(1f)
            )

            TextAction(
                stringResource(Res.string.graph_link_undo),
                { onIntent(GraphIntent.OnLinkUndo) }
            )
        }
    }
}

@Preview
@Composable
private fun GraphInspectorPreview() {
    NotekeaPreviewThemes { GraphInspector(GraphPreviewData.state, {}) }
}

@Preview
@Composable
private fun GraphInspectorEmptyPreview() {
    NotekeaPreviewThemes {
        GraphInspector(
            GraphPreviewData.state.copy(preview = null),
            {}
        )
    }
}
