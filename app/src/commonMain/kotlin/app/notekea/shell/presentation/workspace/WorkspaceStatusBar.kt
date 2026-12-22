package app.notekea.shell.presentation.workspace

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import app.notekea.core.domain.StringPatterns
import app.notekea.core.notes.domain.RelativePath
import app.notekea.core.presentation.designsystem.components.layout.NotekeaStatusBar
import app.notekea.core.presentation.designsystem.components.layout.NotekeaStatusLabel
import app.notekea.core.presentation.designsystem.components.layout.NotekeaStatusProgress
import app.notekea.core.presentation.designsystem.components.layout.NotekeaStatusSeparator
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaColors
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.core.presentation.platform.LocalUiZoom
import app.notekea.editor.presentation.model.EditorState
import app.notekea.editor.presentation.model.SaveStatus
import app.notekea.resources.Res
import app.notekea.resources.editor_saved
import app.notekea.resources.editor_unsaved
import app.notekea.resources.status_cursor
import app.notekea.resources.status_cursor_tooltip
import app.notekea.resources.status_loading
import app.notekea.resources.status_reveal
import app.notekea.resources.status_words
import app.notekea.resources.status_zoom
import app.notekea.resources.status_zoom_tooltip
import app.notekea.shell.presentation.tabs.TabKind
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val PERCENT = 100
private const val PREVIEW_PATH = "Editor/Tasks and callouts.md"
private const val PREVIEW_VAULT = "Playground Vault"

/**
 * Left: where the user is ([path]), a click shows it in Files; right: the first scan, the search index and, for a note,
 * the cursor, words and save state.
 */
@Composable
internal fun WorkspaceStatusBar(
    vaultName: String,
    isLoading: Boolean,
    onReveal: (RelativePath) -> Unit,
    modifier: Modifier = Modifier,
    path: RelativePath? = null,
    kind: TabKind? = null,
    editor: EditorState? = null,
    buffer: TextFieldState? = null,
    searchIndex: @Composable () -> Unit = {}
) {
    NotekeaStatusBar(
        {
            NotekeaStatusLabel(vaultName, icon = NotekeaIcons.SwitchVault)
            path?.let { Breadcrumbs(it, kind, onReveal) }
        },
        {
            if (isLoading) {
                NotekeaStatusProgress(
                    stringResource(Res.string.status_loading)
                )
            }

            searchIndex()

            editor?.let { NoteFacts(it, buffer) }

            ZoomFact()
        },
        modifier
    )
}

/** Each folder of [path], then its file; a click on one shows it in Files. */
@Composable
private fun Breadcrumbs(path: RelativePath, kind: TabKind?, onReveal: (RelativePath) -> Unit) {
    val reveal = stringResource(Res.string.status_reveal)

    path.ancestors
        .toList()
        .asReversed()
        .forEach {
            Chevron()

            NotekeaStatusLabel(
                it.name,
                tooltip = reveal,
                onClick = { onReveal(it) }
            )
        }

    Chevron()

    NotekeaStatusLabel(
        tooltip = reveal,
        onClick = { onReveal(path) },
        text = tabLabelOf(path, kind),
        icon = tabIconOf(path, kind)
    )
}

@Composable
private fun Chevron() {
    Icon(
        NotekeaIcons.Expand,
        null,
        Modifier.size(NotekeaDimensions.BadgeIconSize),
        MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Line and column (the chat cites notes by line), words and save state; not line endings or encoding. */
@Composable
private fun NoteFacts(editor: EditorState, buffer: TextFieldState?) {
    if (buffer != null) {
        val (line, column) = cursorOf(buffer.text, buffer.selection.start)

        val fileLine = line + editor.bodyStartLine

        NotekeaStatusLabel(
            stringResource(Res.string.status_cursor, fileLine, column),
            tooltip = stringResource(Res.string.status_cursor_tooltip, fileLine, column)
        )

        NotekeaStatusSeparator()
    }

    editor.info.stats?.let { stats ->
        NotekeaStatusLabel(
            pluralStringResource(Res.plurals.status_words, stats.words, stats.words)
        )

        NotekeaStatusSeparator()
    }

    val isUnsaved = editor.saveStatus == SaveStatus.UNSAVED

    NotekeaStatusLabel(
        stringResource(
            if (isUnsaved) Res.string.editor_unsaved else Res.string.editor_saved
        ),
        icon = if (isUnsaved) NotekeaIcons.InfoModified else NotekeaIcons.Checked,
        iconTint = if (isUnsaved) NotekeaColors.warning else NotekeaColors.success
    )
}

/** The window's zoom while it is not 100 %; a click resets it. */
@Composable
private fun ZoomFact() {
    val zoom = LocalUiZoom.current
    if (!zoom.isZoomed) return
    NotekeaStatusSeparator()

    NotekeaStatusLabel(
        stringResource(Res.string.status_zoom, (zoom.scale * PERCENT).roundToInt()),
        icon = NotekeaIcons.Zoom,
        tooltip = stringResource(Res.string.status_zoom_tooltip, zoom.resetHint),
        onClick = zoom.onReset
    )
}

/** The 1-based line and column of [offset] in [text]. */
internal fun cursorOf(text: CharSequence, offset: Int): Pair<Int, Int> {
    // Counted in place: it runs on every keystroke and caret move, so the text before the cursor is never copied.
    val end = offset.coerceIn(0, text.length)

    var lines = 1
    var lineStart = 0

    for (index in 0 until end) {
        if (text[index] == StringPatterns.NEW_LINE_CHAR) {
            lines++
            lineStart = index + 1
        }
    }

    return lines to end - lineStart + 1
}

@Preview
@Composable
private fun WorkspaceStatusBarPreview() {
    NotekeaPreviewThemes {
        WorkspaceStatusBar(
            PREVIEW_VAULT,
            true,
            {},
            path = RelativePath(PREVIEW_PATH),
            kind = TabKind.NOTE,
            editor = EditorState(),
            buffer = TextFieldState()
        )
    }
}
