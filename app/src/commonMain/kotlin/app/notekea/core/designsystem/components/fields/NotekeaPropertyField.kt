package app.notekea.core.designsystem.components.fields

import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.components.NotekeaMutedText
import app.notekea.core.designsystem.platform.KeepBeforeWindowClose
import app.notekea.core.designsystem.theme.NotekeaDimensions

private const val FIELD_VERTICAL_PADDING_DP = 2

@Composable
fun NotekeaPropertyField(
    value: String,
    onCommit: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    displayValue: String? = null,
    textColor: Color = Color.Unspecified,
    isValid: (String) -> Boolean = { true }
) {
    var typed by remember { mutableStateOf<String?>(null) }
    var isFocused by remember { mutableStateOf(false) }
    val currentValue by rememberUpdatedState(value)
    val text by remember { derivedStateOf { typed ?: currentValue } }

    var known by remember { mutableStateOf(value) }

    // A change from outside does not take what is being typed.
    LaunchedEffect(value) {
        val isTyped = isFocused && typed != known
        known = value
        if (!isTyped) typed = null
    }

    val interactions = remember { MutableInteractionSource() }

    val focusManager = LocalFocusManager.current
    val isError = !isValid(text)

    // The new value is here before the field follows it: a text equal to the last one known is then the old value.
    val commit = {
        if (text != known && text != value && isValid(text)) onCommit(text)
    }

    // Closing the window does not take the focus from the field.
    KeepBeforeWindowClose {
        commit()
        true
    }

    val cancel = {
        typed = null
        focusManager.clearFocus()
    }

    val isShowingDisplay =
        !isFocused &&
            displayValue != null &&
            text == value

    BasicTextField(
        if (isShowingDisplay) displayValue else text,
        {
            if (!isShowingDisplay) typed = it
        },
        modifier
            .fillMaxWidth()
            .onFocusChanged {
                isFocused = it.isFocused
                if (!it.isFocused) commit()
            }.submitOrCancelOnKeys({ focusManager.clearFocus() }, cancel),
        textStyle = MaterialTheme
            .typography
            .bodyMedium
            .copy(textColor.takeOrElse { MaterialTheme.colorScheme.onSurface }),
        singleLine = true,
        interactionSource = interactions,
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { field ->
            FieldFrame(isFocused, isError, interactions) {
                if (text.isEmpty() && placeholder != null) {
                    NotekeaMutedText(placeholder, style = MaterialTheme.typography.bodyMedium)
                }

                field()
            }
        }
    )
}

@Composable
private fun FieldFrame(
    isFocused: Boolean,
    isError: Boolean,
    interactions: MutableInteractionSource,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val isHovered by interactions.collectIsHoveredAsState()

    val border = when {
        isError -> colors.error
        isFocused -> colors.primary
        isHovered -> colors.outline
        else -> Color.Transparent
    }

    Box(
        Modifier
            .border(
                width = NotekeaDimensions.BorderWidth,
                color = border,
                shape = MaterialTheme.shapes.extraSmall
            ).padding(NotekeaDimensions.SpacingXs, FIELD_VERTICAL_PADDING_DP.dp)
    ) { content() }
}
