package app.notekea.core.presentation.designsystem.components.markdown

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

/** How much of a callout's color is in its card, here and behind its text in the editor. */
internal const val CALLOUT_BACKGROUND_ALPHA = 0.08f
private const val PREVIEW_BODY = "Soak the beans overnight, or the soup takes twice as long."
private const val PREVIEW_TITLE = "Tip"
private const val PREVIEW_WARNING = "Hot oil"
private const val PREVIEW_WIDTH_DP = 480

/**
 * A callout card (an Obsidian `> [!type]` block, drawn): a background tinted with [color], a header with [icon]
 * and the [title], and the [content] under it. With [onToggle] the callout folds: the header shows a chevron and a
 * click on it shows or hides the content ([isExpanded]), [gap] under it; its title is then not selectable.
 */
@Composable
fun NotekeaCallout(
    title: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    isExpanded: Boolean = true,
    onToggle: (() -> Unit)? = null,
    gap: Dp = NotekeaDimensions.SpacingS,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = MaterialTheme.shapes.small

    Column(
        modifier
            .fillMaxWidth()
            .clip(shape = shape)
            .background(color = color.copy(CALLOUT_BACKGROUND_ALPHA))
            .padding(NotekeaDimensions.SpacingM),
        Arrangement.spacedBy(gap)
    ) {
        if (onToggle == null) {
            CalloutHeader(
                title,
                icon,
                color,
                isExpanded,
                null
            )
        } else {
            // Clicking a foldable title twice in a row folds and unfolds it, instead of selecting it as a word.
            DisableSelection {
                CalloutHeader(
                    title,
                    icon,
                    color,
                    isExpanded,
                    onToggle
                )
            }
        }

        if (isExpanded) content()
    }
}

@Composable
private fun CalloutHeader(
    title: String,
    icon: ImageVector,
    color: Color,
    isExpanded: Boolean,
    onToggle: (() -> Unit)?
) {
    val toggle = onToggle?.let { foldToggle(title, it) } ?: Modifier

    Row(
        Modifier.fillMaxWidth().then(toggle),
        Arrangement.spacedBy(NotekeaDimensions.SpacingS),
        Alignment.CenterVertically
    ) {
        Icon(
            icon,
            null,
            Modifier.size(NotekeaDimensions.IconSize),
            color
        )

        Text(
            title,
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
            color = color
        )

        if (onToggle != null) {
            Icon(
                if (isExpanded) NotekeaIcons.Collapse else NotekeaIcons.Expand,
                null,
                Modifier.size(NotekeaDimensions.IconSize),
                color
            )
        }
    }
}

/** A click folds without leaving a highlight or focus on the title; the hand cursor shows it can be clicked. */
@Composable
private fun foldToggle(title: String, onToggle: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }

    return Modifier
        .focusProperties { canFocus = false }
        .pointerHoverIcon(icon = PointerIcon.Hand)
        .clickable(
            interactionSource,
            null,
            onClickLabel = title,
            role = Role.Button,
            onClick = onToggle
        )
}

@Preview
@Composable
private fun NotekeaCalloutPreview() {
    NotekeaPreviewThemes {
        Column(
            Modifier.width(PREVIEW_WIDTH_DP.dp),
            Arrangement.spacedBy(NotekeaDimensions.SpacingS)
        ) {
            NotekeaCallout(
                PREVIEW_TITLE,
                NotekeaIcons.CalloutTip,
                MaterialTheme.colorScheme.primary
            ) { Text(PREVIEW_BODY, style = MaterialTheme.typography.bodyMedium) }

            NotekeaCallout(
                PREVIEW_WARNING,
                NotekeaIcons.CalloutWarning,
                MaterialTheme.colorScheme.tertiary,
                isExpanded = false,
                onToggle = {}
            ) { Text(PREVIEW_BODY, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
