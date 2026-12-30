package app.notekea.core.designsystem.components.fields

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import app.notekea.core.designsystem.components.StateAlphas
import app.notekea.core.designsystem.components.feedback.NotekeaTooltip
import app.notekea.core.designsystem.theme.NotekeaDimensions
import app.notekea.core.designsystem.theme.NotekeaIcons
import app.notekea.core.designsystem.theme.motionTween

private const val MAX_LINES = 6
private const val BUTTON_DP = 26

@Composable
fun NotekeaPromptField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    sendLabel: String,
    stopLabel: String,
    isRunning: Boolean,
    canSend: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
    onPaste: (String) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val isFocused by interaction.collectIsFocusedAsState()

    val spec = motionTween<Color>(NotekeaDimensions.MOTION_SHORT_MILLIS)

    val border by animateColorAsState(if (isFocused) colors.primary else colors.outlineVariant, spec)

    val frame = modifier
        .fillMaxWidth()
        .background(color = colors.surface, shape = MaterialTheme.shapes.medium)
        .border(
            width = NotekeaDimensions.BorderWidth,
            color = border,
            shape = MaterialTheme.shapes.medium
        ).padding(NotekeaDimensions.SpacingS)

    val text: @Composable (Modifier) -> Unit = {
        PromptText(
            value,
            onValueChange,
            placeholder,
            interaction,
            { event ->
                isPromptKey(
                    event,
                    canSend,
                    isRunning,
                    onSend,
                    onStop
                )
            },
            onPaste,
            it
        )
    }

    val button: @Composable () -> Unit = {
        PromptButton(
            isRunning,
            canSend,
            if (isRunning) stopLabel else sendLabel,
            if (isRunning) onStop else onSend
        )
    }

    if (isCompact) {
        Row(frame, verticalAlignment = Alignment.CenterVertically) {
            text(Modifier.weight(1f))
            Box(Modifier.width(NotekeaDimensions.SpacingS))
            button()
        }
    } else {
        Column(frame) {
            text(Modifier.fillMaxWidth())

            Row(Modifier.fillMaxWidth().padding(top = NotekeaDimensions.SpacingS), Arrangement.End) { button() }
        }
    }
}

@Composable
private fun PromptText(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    interaction: MutableInteractionSource,
    onKey: (KeyEvent) -> Boolean,
    onPaste: (String) -> Unit,
    modifier: Modifier
) {
    val colors = MaterialTheme.colorScheme
    val system = LocalClipboard.current
    val clipboard = remember(system) { ReadClipboard(system) }

    Box(modifier) {
        if (value.isEmpty()) {
            Text(
                placeholder,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        }

        CompositionLocalProvider(LocalClipboard provides clipboard) {
            BasicTextField(
                value,
                { changed ->
                    if (clipboard.takeRead()) onPaste(insertedIn(value, changed))
                    onValueChange(changed)
                },
                Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = placeholder }
                    .onPreviewKeyEvent(onKey),
                textStyle = MaterialTheme.typography.bodyMedium.copy(colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                maxLines = MAX_LINES,
                interactionSource = interaction
            )
        }
    }
}

private fun insertedIn(before: String, after: String): String {
    val start = before.commonPrefixWith(after).length
    val end = before.drop(start).commonSuffixWith(after.drop(start)).length
    return after.substring(start, after.length - end)
}

private fun isPromptKey(
    event: KeyEvent,
    canSend: Boolean,
    isRunning: Boolean,
    onSend: () -> Unit,
    onStop: () -> Unit
): Boolean {
    val isEnter = event.key == Key.Enter || event.key == Key.NumPadEnter
    val isDown = event.type == KeyEventType.KeyDown

    val isSend =
        isDown &&
            isEnter &&
            !event.isShiftPressed

    val isStop =
        isDown &&
            event.key == Key.Escape &&
            isRunning

    if (isSend && canSend) onSend()
    if (isStop) onStop()

    return isSend || isStop
}

@Composable
private fun PromptButton(isRunning: Boolean, canSend: Boolean, label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isEnabled = isRunning || canSend
    val background = if (isEnabled) colors.primary else colors.primary.copy(StateAlphas.DISABLED)
    val hoverIcon = if (isEnabled) PointerIcon.Hand else PointerIcon.Default
    val fade = motionTween<Float>(NotekeaDimensions.MOTION_SHORT_MILLIS)

    NotekeaTooltip(label) {
        Box(
            Modifier
                .size(size = BUTTON_DP.dp)
                .background(color = background, shape = CircleShape)
                .focusProperties { canFocus = false }
                .pointerHoverIcon(icon = hoverIcon)
                .clickable(
                    isEnabled,
                    label,
                    Role.Button,
                    onClick = onClick
                ),
            Alignment.Center
        ) {
            AnimatedContent(
                isRunning,
                transitionSpec = {
                    val enter = fadeIn(animationSpec = fade) + scaleIn(fade)
                    val exit = fadeOut(animationSpec = fade) + scaleOut(fade)
                    enter.togetherWith(exit)
                }
            ) { running ->
                Icon(
                    if (running) NotekeaIcons.Stop else NotekeaIcons.Send,
                    label,
                    Modifier.size(NotekeaDimensions.IconSize),
                    colors.onPrimary
                )
            }
        }
    }
}
