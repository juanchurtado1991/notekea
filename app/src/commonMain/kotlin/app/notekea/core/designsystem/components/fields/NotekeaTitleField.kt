package app.notekea.core.designsystem.components.fields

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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import app.notekea.core.designsystem.platform.KeepBeforeWindowClose
import app.notekea.core.designsystem.theme.NotekeaDimensions
import kotlinx.coroutines.flow.drop

@Composable
fun NotekeaTitleField(
    value: String,
    onCommit: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    onEdit: () -> Unit = {}
) {
    val state = remember { TextFieldState(value) }

    var known by remember { mutableStateOf(value) }

    val focusManager = LocalFocusManager.current

    var isFocused by remember { mutableStateOf(false) }

    val currentOnEdit by rememberUpdatedState(onEdit)

    // A change from outside does not take what is being typed.
    LaunchedEffect(value) {
        val text = state.text.toString()
        val isTyped = isFocused && text != known
        known = value
        if (!isTyped && text != value) state.setTextAndPlaceCursorAtEnd(value)
    }

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.drop(count = 1).collect { currentOnEdit() }
    }

    // The new value is here before the field shows it: a text nobody typed is then the old one.
    val commit = {
        val text = state.text.toString()
        if (text != known && text != value) onCommit(text)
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
            ).titleUnderline(underlineColor(isFocused, isError)),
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
