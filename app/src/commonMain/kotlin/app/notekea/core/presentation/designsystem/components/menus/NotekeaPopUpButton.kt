package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.focusBorder
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val ARROW_BOX_DP = 16
private const val ARROW_INSET_DP = 3
private const val ARROW_RADIUS_DP = 4
private const val PREVIEW_CHOICE = "Español"
private const val PREVIEW_LABEL = "Language"

/**
 * A setting with a few choices, as a macOS pop-up button: the current [choice] with its double arrow; a click opens the
 * [choices] under it, the current one checked, so the button stays in sight. [label] names the setting for screen
 * readers.
 */
@Composable
fun NotekeaPopUpButton(
    choice: String,
    choices: List<NotekeaMenuItem>,
    label: String,
    modifier: Modifier = Modifier
) {
    val menuState = remember { NotekeaContextMenuState() }
    val colors = MaterialTheme.colorScheme

    val belowButton = with(LocalDensity.current) {
        Offset(
            0f,
            NotekeaDimensions.PushButtonHeight.toPx()
        )
    }

    NotekeaContextMenuArea(listOf(choices), modifier, menuState) {
        val shape = RoundedCornerShape(NotekeaDimensions.PushButtonRadius)

        Surface(
            Modifier
                .heightIn(min = NotekeaDimensions.PushButtonHeight)
                .focusBorder(color = colors.primary, shape = shape)
                .clip(shape = shape)
                .clickable(
                    onClickLabel = label,
                    role = Role.DropdownList,
                    onClick = { menuState.open(belowButton) }
                ).pointerHoverIcon(PointerIcon.Hand),
            shape,
            colors.surface,
            border = BorderStroke(NotekeaDimensions.BorderWidth, colors.outline)
        ) {
            Row(
                Modifier.padding(
                    NotekeaDimensions.SpacingS,
                    end = ARROW_INSET_DP.dp
                ),
                Arrangement.spacedBy(NotekeaDimensions.SpacingS),
                Alignment.CenterVertically
            ) {
                // A long folder's path ends in "…" rather than pushing the arrows out of the button.
                Text(
                    choice,
                    Modifier.weight(1f, false),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                PopUpArrows()
            }
        }
    }
}

/** macOS's pop-up arrows: a double chevron on a small square in the theme's color (redesign 5A). */
@Composable
private fun PopUpArrows() {
    Box(
        Modifier
            .size(size = ARROW_BOX_DP.dp)
            .background(
                MaterialTheme.colorScheme.primary,
                RoundedCornerShape(ARROW_RADIUS_DP.dp)
            ),
        Alignment.Center
    ) {
        Icon(
            NotekeaIcons.PopUp,
            null,
            Modifier.size(NotekeaDimensions.BadgeIconSize),
            MaterialTheme.colorScheme.onPrimary
        )
    }
}

@Preview
@Composable
private fun NotekeaPopUpButtonPreview() {
    NotekeaPreviewThemes {
        NotekeaPopUpButton(
            PREVIEW_CHOICE,
            listOf(
                NotekeaMenuItem(PREVIEW_CHOICE, {}, isChecked = true)
            ),
            PREVIEW_LABEL
        )
    }
}
