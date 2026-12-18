package app.notekea.editor.presentation.outline

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.notes.domain.OutlineHeading
import app.notekea.core.presentation.designsystem.components.menus.NotekeaPopover
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.editor.presentation.model.EditorPreviewData
import app.notekea.editor.presentation.toolbar.ToolbarButton
import app.notekea.resources.Res
import app.notekea.resources.outline_title
import org.jetbrains.compose.resources.stringResource

private const val POPOVER_MAX_HEIGHT_DP = 420
private const val PREVIEW_SHORTCUT = "Ctrl+Shift+O"

/**
 * The outline as a toolbar button, for a pane too narrow for the margin: a click, or a request from [focus], opens the
 * headings in a popover with the keyboard; going to one or Esc closes it.
 */
@Composable
internal fun OutlineButton(content: OutlineContent, shortcutHint: String, focus: OutlineFocus?) {
    var isOpen by remember { mutableStateOf(value = false) }
    val opens = focus?.opens ?: 0
    var seen by remember(focus) { mutableIntStateOf(value = opens) }

    LaunchedEffect(opens) {
        if (opens != seen) {
            seen = opens
            isOpen = true
        }
    }

    Box {
        ToolbarButton(
            icon = NotekeaIcons.Outline,
            label = Res.string.outline_title,
            onClick = { isOpen = !isOpen },
            shortcutHint = shortcutHint,
            isMarked = isOpen
        )

        if (isOpen) {
            OutlinePopover(
                content = content,
                focusRequester = focus?.requester ?: remember { FocusRequester() },
                onClose = { isOpen = false }
            )
        }
    }
}

@Composable
private fun OutlinePopover(
    content: OutlineContent,
    focusRequester: FocusRequester,
    onClose: () -> Unit
) {
    fun go(index: Int) {
        onClose()
        content.onHeadingClick(index)
    }

    fun leave() {
        onClose()
        content.onLeave()
    }

    NotekeaPopover(onDismiss = onClose) {
        OutlineList(
            outline = content.headings,
            current = content.current,
            focusRequester = focusRequester,
            onHeadingClick = { go(index = it) },
            onLeave = { leave() },
            modifier = Modifier.heightIn(max = POPOVER_MAX_HEIGHT_DP.dp)
        )
    }

    LaunchedEffect(focusRequester) {
        withFrameNanos { }
        runCatching { focusRequester.requestFocus() }
    }
}

@Preview
@Composable
private fun OutlineButtonPreview() {
    NotekeaPreviewThemes {
        OutlineButton(
            content = OutlineContent(
                headings = EditorPreviewData.outline,
                current = { 1 },
                onHeadingClick = {},
                onLeave = {}
            ),
            shortcutHint = PREVIEW_SHORTCUT,
            focus = null
        )
    }
}
