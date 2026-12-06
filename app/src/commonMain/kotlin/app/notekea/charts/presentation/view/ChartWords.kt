package app.notekea.charts.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.notekea.charts.domain.Chart
import app.notekea.charts.domain.ChartEdit
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import kotlin.math.roundToInt

/**
 * The words being written, over their box or at their arrow's middle: Enter or leaving the field says them,
 * Shift+Enter starts a line, Escape keeps the words they had.
 */
@Composable
internal fun ChartWords(chart: Chart, editing: ChartEditing, onEdit: (ChartEdit) -> Unit) {
    val id = editing.writing ?: return
    val view = editing.view ?: return
    val target = WordsTarget.of(chart = chart, id = id, view = view) ?: return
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

@Preview
@Composable
private fun ChartWordsPreview() {
    val chart = ChartSamples.ORDERS
    val id = chart.nodes.first().id

    val editing = remember {
        ChartEditing(chart = { chart }).apply {
            fit(
                size = Size(width = 600f, height = 400f),
                density = 1f
            )

            click(at = 0L, doubleTap = 1L, isAdding = false, id = id)
            click(at = 1L, doubleTap = 1L, isAdding = false, id = id)
        }
    }

    NotekeaPreviewThemes {
        Box(modifier = Modifier.size(width = 600.dp, height = 400.dp)) {
            ChartWords(chart = chart, editing = editing, onEdit = {})
        }
    }
}
