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
import kotlin.math.roundToInt

/**
 * The words of the box being written in, over it: Enter or leaving the field says them, Shift+Enter starts a line,
 * Escape keeps the words it had.
 */
@Composable
internal fun ChartWords(chart: Chart, editing: ChartEditing, onEdit: (ChartEdit) -> Unit) {
    val id = editing.writing ?: return
    val node = chart.nodeOf(id = id) ?: return
    val view = editing.view ?: return
    val density = LocalDensity.current
    val focus = remember(id) { FocusRequester() }
    var text by remember(id) { mutableStateOf(value = node.text) }

    val said = {
        if (editing.writing == id) {
            editing.writing = null
            if (text != node.text) onEdit(ChartEdit.Write(id = id, text = text))
        }
    }

    val topLeft = view.screenOf(
        x = node.x.toFloat(),
        y = node.y.toFloat()
    )

    val width = with(density) { (node.width * view.scale).toDp() }
    val height = with(density) { (node.height * view.scale).toDp() }

    BasicTextField(
        value = text,
        onValueChange = { text = it },
        modifier = Modifier
            .offset {
                IntOffset(
                    x = topLeft.x.roundToInt(),
                    y = topLeft.y.roundToInt()
                )
            }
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
