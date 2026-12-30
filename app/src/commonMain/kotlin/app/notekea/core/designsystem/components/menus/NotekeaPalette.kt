package app.notekea.core.designsystem.components.menus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.TestTags
import app.notekea.core.designsystem.theme.NotekeaDimensions

private val TAB_DIRECTIONS = setOf(FocusDirection.Next, FocusDirection.Previous)
private const val PALETTE_WIDTH_DP = 560
private const val PALETTE_TOP_DP = 72
private const val SCRIM_ALPHA = 0.32f
private const val SHADOW_DP = 8

@Composable
fun NotekeaPalette(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    onMove: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onTab: (() -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val field = remember { FocusRequester() }
    var isTyping by remember { mutableStateOf(false) }

    Box(
        modifier
            .fillMaxSize()
            .onPreviewKeyEvent { handlePaletteKey(it, isTyping, onMove, onConfirm, onDismiss, onTab) }
            .holdKeyboard(field)
    ) {
        Scrim(onDismiss)

        PaletteCard(Modifier.align(Alignment.TopCenter)) {
            header?.invoke()

            PaletteField(
                query,
                onQueryChange,
                placeholder,
                Modifier.focusRequester(field).onFocusChanged { isTyping = it.isFocused }
            )

            LaunchedEffect(field) { field.requestFocus() }

            HorizontalDivider(
                Modifier.padding(vertical = NotekeaDimensions.SpacingS),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            content()
        }
    }
}

/** What is under an open palette may ask for the keyboard late, as the editor of a note just opened does. */
private fun Modifier.holdKeyboard(field: FocusRequester): Modifier = focusProperties {
    onExit = {
        if (requestedFocusDirection in TAB_DIRECTIONS) field.requestFocus()
        cancelFocusChange()
    }
}.focusGroup()

@Composable
private fun Scrim(onDismiss: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        Modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.scrim.copy(SCRIM_ALPHA))
            .focusProperties { canFocus = false }
            .clickable(
                interactionSource,
                null,
                onClick = onDismiss
            )
    )
}

@Composable
private fun PaletteCard(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier
            .padding(
                top = PALETTE_TOP_DP.dp,
                start = NotekeaDimensions.SpacingL,
                end = NotekeaDimensions.SpacingL
            ).width(PALETTE_WIDTH_DP.dp),
        MaterialTheme.shapes.medium,
        colors.surface,
        border = BorderStroke(NotekeaDimensions.BorderWidth, colors.outline),
        shadowElevation = SHADOW_DP.dp
    ) {
        Column(
            Modifier
                .padding(all = NotekeaDimensions.SpacingS)
                .testTag(TestTags.PALETTE_RESULTS),
            content = content
        )
    }
}

@Composable
private fun PaletteField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme

    var field by remember {
        mutableStateOf(TextFieldValue(query, TextRange(query.length)))
    }

    if (field.text != query) {
        field = TextFieldValue(query, TextRange(query.length))
    }

    fun changeField(changed: TextFieldValue) {
        field = changed
        if (changed.text != query) onQueryChange(changed.text)
    }

    BasicTextField(
        field,
        { changeField(it) },
        modifier
            .fillMaxWidth()
            .semantics { contentDescription = placeholder },
        textStyle = paletteTextStyle().copy(colors.onSurface),
        singleLine = true,
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { field ->
            Box(
                Modifier
                    .height(
                        height =
                            NotekeaDimensions.CompactControlSize + NotekeaDimensions.SpacingS
                    ).padding(horizontal = NotekeaDimensions.SpacingS),
                Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        placeholder,
                        style = paletteTextStyle(),
                        color = colors.onSurfaceVariant
                    )
                }

                field()
            }
        }
    )
}

private fun handlePaletteKey(
    event: KeyEvent,
    isTyping: Boolean,
    onMove: (Int) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onTab: (() -> Unit)?
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false

    val action = PaletteKeyAction.of(
        event.key,
        event.isShiftPressed,
        onTab != null
    )

    // On a row, the row answers its own keys.
    if (!isTyping && action != PaletteKeyAction.DISMISS) return false

    when (action) {
        PaletteKeyAction.MOVE_DOWN -> onMove(1)
        PaletteKeyAction.MOVE_UP -> onMove(-1)
        PaletteKeyAction.CONFIRM -> onConfirm()
        PaletteKeyAction.DISMISS -> onDismiss()
        PaletteKeyAction.SWITCH -> onTab?.invoke()
        null -> return false
    }

    return true
}

@Composable
private fun paletteTextStyle(): TextStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Normal)
