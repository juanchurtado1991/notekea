package app.notekea.charts.presentation.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
import app.notekea.core.presentation.platform.KeepBeforeWindowClose
import kotlin.math.roundToInt

/**
 * The words being written, centred in their box as they are drawn, or on a label at their arrow's middle: Enter or
 * leaving the field says them, also when its chart stops showing or the window closes; Shift+Enter starts a line,
 * Escape keeps the words they had.
 */
@Composable
internal fun ChartWords(chart: Chart, editing: ChartEditing, onEdit: (ChartEdit) -> Unit) {
    val id = editing.writing ?: return
    val view = editing.view ?: return
    val target = WordsTarget.of(chart, id, view) ?: return
    val density = LocalDensity.current
    val paint = ChartPaint.current()
    val focus = remember(id) { FocusRequester() }
    var text by remember(id) { mutableStateOf(target.text) }

    // The field says it has no focus when it first shows, before it takes it: only a focus lost ends the writing.
    var hasHadFocus by remember(id) { mutableStateOf(false) }

    val said = {
        if (editing.writing == id) {
            editing.writing = null
            if (text != target.text) onEdit(target.edit(text))
        }
    }

    val currentSaid by rememberUpdatedState(said)

    // A field in a window closing loses no focus.
    KeepBeforeWindowClose {
        currentSaid()
        true
    }

    val width = with(density) { target.frame.width.toDp() }
    val height = with(density) { target.frame.height.toDp() }

    val padding = with(density) { (WORDS_PADDING * view.scale).toDp() }

    // A box keeps showing behind its words; an arrow's label covers the line, as it does drawn.
    val behind = if (target.isBox) Color.Transparent else MaterialTheme.colorScheme.surface

    val corner = IntOffset(
        target.frame.left.roundToInt(),
        target.frame.top.roundToInt()
    )

    BasicTextField(
        text,
        { text = it },
        Modifier
            .offset { corner }
            .size(width = width, height = height)
            .background(color = behind)
            .focusRequester(focusRequester = focus)
            .onFocusChanged {
                if (it.isFocused) {
                    hasHadFocus = true
                } else if (hasHadFocus) {
                    said()
                }
            }.onPreviewKeyEvent { event ->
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
        textStyle = paint.textStyle.copy(
            paint.text,
            textAlign = TextAlign.Center,
            fontSize = paint.textStyle.fontSize * (view.scale / density.density)
        ),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { field ->
            Box(
                Modifier.fillMaxSize().padding(horizontal = padding),
                Alignment.Center
            ) { field() }
        }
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
                Size(600f, 400f),
                1f
            )

            click(0L, 1L, false, id)
            click(1L, 1L, false, id)
        }
    }

    NotekeaPreviewThemes {
        Box(Modifier.size(600.dp, 400.dp)) {
            ChartWords(chart, editing, {})
        }
    }
}
