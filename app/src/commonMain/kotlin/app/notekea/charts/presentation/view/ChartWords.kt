package app.notekea.charts.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.charts.domain.ChartGeometry
import kotlin.math.roundToInt

private const val LABEL_WIDTH = 160f
private const val LABEL_HEIGHT = 34f

/**
 * The words being written, over their box or at their arrow's middle: Enter or leaving the field says them,
 * Shift+Enter starts a line, Escape keeps the words they had.
 */
@Composable
internal fun ChartWords(chart: Chart, editing: ChartEditing, onEdit: (ChartEdit) -> Unit) {
    val id = editing.writing ?: return
    val view = editing.view ?: return
    val target = targetOf(chart = chart, id = id, view = view) ?: return
    val density = LocalDensity.current
    val focus = remember(id) { FocusRequester() }
    var text by remember(id) { mutableStateOf(value = target.text) }

    val said = {
        if (editing.writing == id) {
            editing.writing = null
            if (text != target.text) onEdit(target.edit(text))
        }
    }

    val width = with(density) { target.frame.width.toDp() }
    val height = with(density) { target.frame.height.toDp() }

    val corner = IntOffset(
        x = target.frame.left.roundToInt(),
        y = target.frame.top.roundToInt()
    )

    BasicTextField(
        value = text,
        onValueChange = { text = it },
        modifier = Modifier
            .offset { corner }
            .size(width = width, height = height)
            .background(color = MaterialTheme.colorScheme.surface)
            .focusRequester(focusRequester = focus)
            .onFocusChanged {
                if (!it.isFocused) said()
            }
            .onPreviewKeyEvent { event ->
                val isDown = event.type == KeyEventType.KeyDown

                when {
                    isDown &&
                        event.key == Key.Enter &&
                        !event.isShiftPressed -> {
                        said()
                        true
                    }

                    isDown && event.key == Key.Escape -> {
                        editing.writing = null
                        true
                    }

                    else -> {
                        false
                    }
                }
            },
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        ),
        cursorBrush = SolidColor(value = MaterialTheme.colorScheme.primary)
    )

    LaunchedEffect(id) { focus.requestFocus() }
}

// What is written in: a box over its frame, or an arrow's label at its middle.
private class WordsTarget(
    val text: String,
    val frame: Rect,
    val edit: (String) -> ChartEdit
)

private fun targetOf(chart: Chart, id: String, view: ChartView): WordsTarget? {
    val node = chart.nodeOf(id = id)

    if (node != null) {
        val topLeft = view.screenOf(
            x = node.x.toFloat(),
            y = node.y.toFloat()
        )

        val frame = Rect(
            offset = topLeft,
            size = androidx
                .compose
                .ui
                .geometry
                .Size(node.width * view.scale, node.height * view.scale)
        )

        return WordsTarget(text = node.text, frame = frame) { ChartEdit.Write(id = id, text = it) }
    }

    val edge = chart.edges.firstOrNull { it.id == id } ?: return null
    val ends = ChartGeometry.endsOf(chart = chart, edge = edge) ?: return null

    val middle = view.screenOf(
        x = (ends.start.x + ends.end.x) / 2,
        y = (ends.start.y + ends.end.y) / 2
    )

    val frame = Rect(
        left = middle.x - LABEL_WIDTH / 2,
        top = middle.y - LABEL_HEIGHT / 2,
        right = middle.x + LABEL_WIDTH / 2,
        bottom = middle.y + LABEL_HEIGHT / 2
    )

    return WordsTarget(text = edge.label, frame = frame) { ChartEdit.Label(id = id, text = it) }
}
