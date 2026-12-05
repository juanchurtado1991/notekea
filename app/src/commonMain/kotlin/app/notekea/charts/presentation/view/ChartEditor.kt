package app.notekea.charts.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.toSize
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartShape
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.resources.Res
import app.notekea.resources.chart_hint
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

/**
 * A chart's editor, Lucidchart-like: the shapes on the left, added at the middle of the view with a click, and the
 * canvas ([ChartCanvas]); Delete takes out what is chosen, Escape lets it go, and a box written in says it at once.
 */
@Composable
fun ChartEditor(chart: Chart, onEdit: (ChartEdit) -> Unit, modifier: Modifier = Modifier) {
    val current by rememberUpdatedState(newValue = chart)

    val editing = remember {
        ChartEditing(chart = { current })
    }

    var size by remember { mutableStateOf(value = Size.Zero) }
    val focus = remember { FocusRequester() }

    Row(modifier = modifier.fillMaxSize()) {
        ChartPalette(
            onShape = { shape ->
                editing.middleOf(size = size)?.let { add(shape = shape, at = it, onEdit = onEdit) }
            },
            modifier = Modifier.fillMaxHeight()
        )

        Box(
            modifier = Modifier
                .weight(weight = 1f)
                .fillMaxHeight()
                .background(color = MaterialTheme.colorScheme.surface)
                .onSizeChanged { size = it.toSize() }
                .focusRequester(focusRequester = focus)
                .focusable()
                .onKeyEvent { event ->
                    keyed(
                        key = event.key,
                        isDown = event.type == KeyEventType.KeyDown,
                        editing = editing,
                        onEdit = onEdit
                    )
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(pass = PointerEventPass.Initial)
                        focus.requestFocus()
                    }
                }
        ) {
            ChartCanvas(
                chart = chart,
                editing = editing,
                onEdit = onEdit,
                modifier = Modifier.fillMaxSize()
            )

            ChartWords(chart = chart, editing = editing, onEdit = onEdit)

            Text(
                text = stringResource(resource = Res.string.chart_hint),
                modifier = Modifier
                    .align(alignment = Alignment.BottomCenter)
                    .padding(all = NotekeaDimensions.SpacingS),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun add(
    shape: ChartShape,
    at: app.notekea.charts.domain.ChartGeometry.Point,
    onEdit: (ChartEdit) -> Unit
) = onEdit(
    ChartEdit.Add(
        shape = shape,
        x = at.x.roundToInt(),
        y = at.y.roundToInt()
    )
)

// Delete or Backspace take out what is chosen, unless a box is being written in; Escape lets it go.
private fun keyed(
    key: Key,
    isDown: Boolean,
    editing: ChartEditing,
    onEdit: (ChartEdit) -> Unit
): Boolean {
    val chosen = editing.chosen

    if (!isDown ||
        chosen == null ||
        editing.writing != null
    ) {
        return false
    }

    return when (key) {
        Key.Delete, Key.Backspace -> {
            onEdit(ChartEdit.Remove(ids = setOf(chosen)))
            editing.release()
            true
        }

        Key.Escape -> {
            editing.release()
            true
        }

        else -> {
            false
        }
    }
}
