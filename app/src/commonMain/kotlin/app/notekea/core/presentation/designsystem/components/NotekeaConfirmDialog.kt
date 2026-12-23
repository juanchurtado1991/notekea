package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import app.notekea.core.platform.domain.DialogButtonOrder
import app.notekea.core.platform.domain.OperatingSystem
import app.notekea.core.platform.domain.PlatformConventions
import app.notekea.core.platform.domain.stacksAlertButtons
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.preview.PreviewPlatformConventions
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.platform.LocalPlatformConventions
import kotlinx.coroutines.delay

private const val ALERT_ICON_DP = 48
private const val ALERT_WIDTH_DP = 232

// The longest double click the systems take by default.
private const val DOUBLE_CLICK_MILLIS = 500L
private const val PREVIEW_CANCEL = "Cancel"
private const val PREVIEW_DELETE = "Delete note"
private const val PREVIEW_MESSAGE = "“Tomato plan” will be moved to the trash. You can restore it from there."
private const val PREVIEW_TITLE = "Delete this note?"

/**
 * Buttons follow the platform's order, stacked on macOS. A destructive confirm uses the error color; it and one with
 * [isCancelDefault] focus Cancel, so a quick Enter never says yes. Esc and clicking outside cancel,
 * but not the second click of a double click on what opened it.
 */
@Composable
fun NotekeaConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
    isCancelDefault: Boolean = isDestructive
) {
    val colors = MaterialTheme.colorScheme
    val isStacked = LocalPlatformConventions.current.stacksAlertButtons
    val align = if (isStacked) TextAlign.Center else TextAlign.Start

    // macOS's alert (8A): the app's icon over a centered title, the buttons stacked across its width.
    val alertIcon: (@Composable () -> Unit)? = if (isStacked) {
        { NotekeaLogo(size = ALERT_ICON_DP.dp) }
    } else {
        null
    }

    var hasSettled by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(DOUBLE_CLICK_MILLIS)
        hasSettled = true
    }

    AlertDialog(
        onDismiss,
        {
            DialogButtons(
                confirmLabel,
                cancelLabel,
                onConfirm,
                onDismiss,
                isDestructive,
                isCancelDefault,
                isStacked
            )
        },
        icon = alertIcon,
        modifier = modifier.border(
            BorderStroke(NotekeaDimensions.BorderWidth, colors.outline),
            MaterialTheme.shapes.medium
        ),
        title = {
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = align)
        },
        text = {
            Text(
                message,
                Modifier.verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = align
            )
        },
        shape = MaterialTheme.shapes.medium,
        containerColor = colors.surface,
        titleContentColor = colors.onSurface,
        textContentColor = colors.onSurfaceVariant,
        properties = DialogProperties(dismissOnClickOutside = hasSettled)
    )
}

@Composable
private fun DialogButtons(
    confirmLabel: String,
    cancelLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean,
    isCancelDefault: Boolean,
    isStacked: Boolean
) {
    val initialFocus = remember { FocusRequester() }
    val width = if (isStacked) Modifier.fillMaxWidth() else Modifier

    LaunchedEffect(initialFocus) { initialFocus.requestFocus() }

    val confirm: @Composable () -> Unit = {
        val confirmModifier = if (isCancelDefault) {
            Modifier
        } else {
            Modifier.focusRequester(
                initialFocus
            )
        }

        val style = if (isDestructive) NotekeaButtonStyle.DESTRUCTIVE else NotekeaButtonStyle.PRIMARY

        NotekeaButton(
            confirmLabel,
            onConfirm,
            confirmModifier.then(width),
            style
        )
    }

    val cancel: @Composable () -> Unit = {
        val cancelModifier = if (isCancelDefault) {
            Modifier.focusRequester(
                initialFocus
            )
        } else {
            Modifier
        }

        NotekeaButton(
            cancelLabel,
            onDismiss,
            cancelModifier.then(width),
            NotekeaButtonStyle.SECONDARY
        )
    }

    if (isStacked) {
        Column(
            Modifier.width(ALERT_WIDTH_DP.dp),
            Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            confirm()
            cancel()
        }

        return
    }

    NotekeaDialogButtons(listOf(cancel, confirm))
}

@Preview
@Composable
private fun NotekeaConfirmDialogPreview() {
    ConfirmDialogPreviewFrame(PreviewPlatformConventions.linux)
}

@Preview
@Composable
private fun NotekeaConfirmDialogMacPreview() {
    ConfirmDialogPreviewFrame(PreviewPlatformConventions.linux.copy(OperatingSystem.MACOS))
}

@Preview
@Composable
private fun NotekeaConfirmDialogWindowsOrderPreview() {
    ConfirmDialogPreviewFrame(
        PreviewPlatformConventions.linux.copy(dialogButtonOrder = DialogButtonOrder.PRIMARY_THEN_CANCEL)
    )
}

@Composable
private fun ConfirmDialogPreviewFrame(conventions: PlatformConventions) {
    CompositionLocalProvider(LocalPlatformConventions provides conventions) {
        NotekeaPreviewThemes {
            NotekeaConfirmDialog(
                PREVIEW_TITLE,
                PREVIEW_MESSAGE,
                PREVIEW_DELETE,
                PREVIEW_CANCEL,
                {},
                {},
                isDestructive = true
            )
        }
    }
}
