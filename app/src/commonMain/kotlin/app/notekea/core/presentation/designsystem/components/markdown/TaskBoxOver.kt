package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import app.notekea.core.presentation.designsystem.components.fields.NotekeaCheckbox
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.resources.Res
import app.notekea.resources.editor_task
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private const val BOX_DP = 16
private const val BOX_RATIO = 0.8f
private const val PREVIEW_TASK = "[x] Buy flour"

/**
 * A task's checkbox over its brackets, the first of them at [boxStart] in the text laid out as [layout]: in the
 * editor's text field and in a drawn list alike, so it stays in its place. [background] hides what is under it.
 */
@Composable
internal fun TaskBoxOver(
    layout: TextLayoutResult,
    boxStart: Int,
    isDone: Boolean,
    onClick: () -> Unit,
    background: Color = Color.Transparent
) {
    val open = layout.getBoundingBox(offset = boxStart)
    val close = layout.getBoundingBox(offset = boxStart + 2)
    val density = LocalDensity.current
    val width = with(density) { (close.right - open.left).toDp() }
    val height = with(density) { (open.bottom - open.top).toDp() }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = open.left.roundToInt(),
                    y = open.top.roundToInt()
                )
            }
            .size(width = width, height = height)
            .background(color = background)
            // The focus stays in the text, where the person was writing.
            .focusProperties { canFocus = false },
        contentAlignment = Alignment.Center
    ) {
        NotekeaCheckbox(
            checked = isDone,
            onClick = onClick,
            label = stringResource(resource = Res.string.editor_task),
            modifier = Modifier.pointerHoverIcon(icon = PointerIcon.Hand),
            size = minOf(BOX_DP, (height.value * BOX_RATIO).roundToInt())
        )
    }
}

@Preview
@Composable
private fun TaskBoxOverPreview() {
    var layout by remember { mutableStateOf<TextLayoutResult?>(value = null) }

    NotekeaPreviewThemes {
        Box {
            Text(
                text = PREVIEW_TASK,
                onTextLayout = { layout = it }
            )

            layout?.let { TaskBoxOver(layout = it, boxStart = 0, isDone = true, onClick = {}) }
        }
    }
}
