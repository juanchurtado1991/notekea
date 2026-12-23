package app.notekea.core.presentation.designsystem.components.fields

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.KeepBeforeWindowClose
import kotlinx.coroutines.flow.drop

private const val PREVIEW_TITLE = "Tomato plan"
private const val PREVIEW_WIDTH_DP = 420

/**
 * A title edited in place: Enter or leaving commits a change, Esc restores [value]; [onEdit] runs on typing after a
 * commit, to clear a refusal.
 */
@Composable
fun NotekeaTitleField(
    value: String,
    onCommit: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    onEdit: () -> Unit = {}
) {
    val state = remember(value) { TextFieldState(value) }

    val focusManager = LocalFocusManager.current

    var isFocused by remember { mutableStateOf(false) }

    val currentOnEdit by rememberUpdatedState(onEdit)

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.drop(count = 1).collect { currentOnEdit() }
    }

    val commit = {
        val text = state.text.toString()
        if (text != value) onCommit(text)
    }

    // Closing the window does not take the focus from the field.
    KeepBeforeWindowClose {
        commit()
        true
    }

    BasicTextField(
        state,
        modifier
            .fillMaxWidth()
            .semantics { contentDescription = label }
            .onFocusChanged {
                if (isFocused && !it.isFocused) commit()
                isFocused = it.isFocused
            }.submitOrCancelOnKeys(
                onSubmit = { focusManager.clearFocus() },
                onCancel = {
                    state.setTextAndPlaceCursorAtEnd(text = value).also {
                        focusManager.clearFocus()
                    }
                }
            ).titleUnderline(
                underlineColor(isFocused, isError)
            ),
        // The note's H1, on the note's own scale (NotekeaTypography), not the interface's.
        textStyle = MaterialTheme
            .typography
            .displayMedium
            .copy(MaterialTheme.colorScheme.onSurface),
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary)
    )
}

@Composable
private fun underlineColor(isFocused: Boolean, isError: Boolean): Color = when {
    isError -> MaterialTheme.colorScheme.error
    isFocused -> MaterialTheme.colorScheme.primary
    else -> Color.Transparent
}

private fun Modifier.titleUnderline(color: Color): Modifier = drawBehind {
    val width = NotekeaDimensions.BorderWidth.toPx()
    val y = size.height - width / 2

    drawLine(
        color,
        Offset(0f, y),
        Offset(size.width, y),
        width
    )
}

@Preview
@Composable
private fun NotekeaTitleFieldPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            NotekeaTitleField(PREVIEW_TITLE, {}, PREVIEW_TITLE)

            Box(Modifier.height(NotekeaDimensions.SpacingM))

            NotekeaTitleField(
                PREVIEW_TITLE,
                {},
                PREVIEW_TITLE,
                isError = true
            )
        }
    }
}
