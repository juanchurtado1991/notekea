package app.notekea.core.presentation.designsystem.components.fields

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.focusBorder
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons
import app.notekea.resources.Res
import app.notekea.resources.checkbox_checked
import app.notekea.resources.checkbox_unchecked
import org.jetbrains.compose.resources.stringResource

internal const val CHECKBOX_SIZE_DP = 16
private const val CHECK_SIZE_RATIO = 0.75f
private const val CORNER_DP = 3
private val CHECKBOX_SHAPE = RoundedCornerShape(CORNER_DP.dp)

/** The square of a checkbox as it is drawn, with no click of its own: that is [checkable]'s. */
@Composable
internal fun CheckboxMark(checked: Boolean, modifier: Modifier = Modifier, size: Int = CHECKBOX_SIZE_DP) {
    val colors = MaterialTheme.colorScheme

    Box(
        modifier
            .size(size = size.dp)
            .background(color = if (checked) colors.primary else colors.surface, shape = CHECKBOX_SHAPE)
            .border(
                width = NotekeaDimensions.BorderWidth,
                color = if (checked) colors.primary else colors.outline,
                shape = CHECKBOX_SHAPE
            ),
        Alignment.Center
    ) {
        if (checked) {
            Icon(
                NotekeaIcons.Checked,
                null,
                Modifier.size((size * CHECK_SIZE_RATIO).dp),
                colors.onPrimary
            )
        }
    }
}

/** Ticks and unticks by click or key, with the focus ring, read by screen readers as a checkbox with its state. */
@Composable
internal fun Modifier.checkable(checked: Boolean, onClick: () -> Unit): Modifier {
    val state = stringResource(
        if (checked) Res.string.checkbox_checked else Res.string.checkbox_unchecked
    )

    return focusBorder(color = MaterialTheme.colorScheme.primary, shape = CHECKBOX_SHAPE)
        .clip(shape = CHECKBOX_SHAPE)
        .clickable(role = Role.Checkbox, onClick = onClick)
        .pointerHoverIcon(icon = PointerIcon.Hand)
        .semantics { stateDescription = state }
}

@Preview
@Composable
private fun CheckboxMarkPreview() {
    NotekeaPreviewThemes { CheckboxMark(true) }
}

@Preview
@Composable
private fun checkablePreview() {
    NotekeaPreviewThemes { CheckboxMark(false, Modifier.checkable(false) {}) }
}
