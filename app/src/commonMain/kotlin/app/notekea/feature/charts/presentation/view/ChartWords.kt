package app.notekea.feature.charts.presentation.view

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
import androidx.compose.ui.unit.IntOffset
import app.notekea.core.designsystem.platform.KeepBeforeWindowClose
import app.notekea.feature.charts.domain.Chart
import app.notekea.feature.charts.domain.ChartEdit
import kotlin.math.roundToInt

@Composable
internal fun ChartWords(chart: Chart, editing: ChartEditing, onEdit: (ChartEdit) -> Unit) {
    val id = editing.writing ?: return
    val view = editing.view ?: return
    val target = WordsTarget.of(chart, id, view) ?: return
    val density = LocalDensity.current
    val paint = ChartPaint.current()
    val focus = remember(id) { FocusRequester() }
    var text by remember(id) { mutableStateOf(target.text) }

    // The field reports no focus before first taking it; only a focus lost afterwards ends writing.
    var hasHadFocus by remember(id) { mutableStateOf(false) }

    val said = {
        if (editing.writing == id) {
            editing.writing = null
            if (text != target.text) onEdit(target.edit(text))
        }
    }

    val currentSaid by rememberUpdatedState(said)

    // A field in a closing window loses no focus.
    KeepBeforeWindowClose {
        currentSaid()
        true
    }

    val width = with(density) { target.frame.width.toDp() }
    val height = with(density) { target.frame.height.toDp() }

    val padding = with(density) { (WORDS_PADDING * view.scale).toDp() }

    val behind = if (target.isBox) Color.Transparent else MaterialTheme.colorScheme.surface

    val corner = IntOffset(target.frame.left.roundToInt(), target.frame.top.roundToInt())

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
            Box(Modifier.fillMaxSize().padding(horizontal = padding), Alignment.Center) { field() }
        }
    )

    LaunchedEffect(id) { focus.requestFocus() }
}
