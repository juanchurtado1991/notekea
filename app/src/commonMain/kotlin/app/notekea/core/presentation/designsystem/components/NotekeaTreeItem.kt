package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.fields.NotekeaInlineTextField
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val PREVIEW_COUNT = "12"
private const val PREVIEW_FOLDER = "Projects"
private const val PREVIEW_GARDEN = "Garden"
private const val PREVIEW_GARDEN_COUNT = "1"
private const val PREVIEW_LONG = "A very long note title that never fits in the sidebar"
private const val PREVIEW_NOTE = "Tomato plan"
private const val PREVIEW_RENAMED = "Tomato plan 2027"
private const val PREVIEW_WIDTH_DP = 260

/**
 * A row of macOS's source list (2A): indentation by [depth], a chevron for folders ([isExpanded] is null for leaves),
 * an [icon], the [label] or [labelContent], a [badge] and an optional [trailingText]. The [selected] row is filled with
 * the theme's color and its text is white while the tree is [focused], grey otherwise.
 */
@Composable
fun NotekeaTreeItem(
    label: String,
    depth: Int,
    onClick: () -> Unit,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    focused: Boolean = false,
    takesFocus: Boolean = false,
    isExpanded: Boolean? = null,
    onToggleExpanded: (() -> Unit)? = null,
    trailingText: String? = null,
    onClickLabel: String? = null,
    labelContent: (@Composable () -> Unit)? = null,
    badge: (@Composable () -> Unit)? = null,
    iconTint: Color? = null
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small

    Surface(
        modifier
            .fillMaxWidth()
            .height(height = NotekeaDimensions.TreeRowHeight)
            .focusRing(
                isShown = focused && !selected,
                color = colors.primary,
                shape = shape
            ).treeSemantics(
                selected,
                isExpanded,
                onToggleExpanded
            ),
        shape,
        rowColor(selected, focused),
        if (selected && focused) colors.onPrimary else colors.onSurface
    ) {
        // On the filled selection the muted parts take the row's own color, as macOS's source list does.
        val muted = if (selected && focused) LocalContentColor.current else colors.onSurfaceVariant

        Row(
            Modifier
                .focusBorder(color = colors.primary, shape = shape)
                .rowClick(onClick = onClick, onClickLabel = onClickLabel, takesFocus = takesFocus)
                .padding(
                    NotekeaDimensions.SpacingXs + NotekeaDimensions.TreeIndent * depth,
                    end = NotekeaDimensions.SpacingS
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Chevron(muted, isExpanded, onToggleExpanded)

            icon?.let {
                RowIcon(
                    it,
                    selected && focused,
                    iconTint
                )
            }

            Box(Modifier.weight(1f)) {
                labelContent?.invoke() ?: TreeLabel(label)
            }

            badge?.invoke()

            trailingText?.let { TreeCount(it, muted) }
        }
    }
}

/** The keyboard's row's ring, when [isShown]. */
private fun Modifier.focusRing(
    isShown: Boolean,
    color: Color,
    shape: Shape
): Modifier = if (isShown) {
    border(NotekeaDimensions.FocusRingWidth, color, shape)
} else {
    this
}

/**
 * The row's icon, in the row's own color while [selected] in the selection color, else in its [tint] (a file kind's
 * color) or muted, then a gap before the label.
 */
@Composable
private fun RowIcon(icon: ImageVector, selected: Boolean, tint: Color?) {
    val iconColor = when {
        selected -> LocalContentColor.current
        else -> tint ?: MaterialTheme.colorScheme.onSurfaceVariant
    }

    Icon(
        icon,
        null,
        Modifier.size(NotekeaDimensions.IconSize),
        iconColor
    )

    Spacer(Modifier.width(NotekeaDimensions.SpacingS))
}

/** The theme's color while the tree has the keyboard, a grey for a selection without it, else nothing. */
@Composable
private fun rowColor(selected: Boolean, focused: Boolean): Color = when {
    selected && focused -> MaterialTheme.colorScheme.primary
    selected -> MaterialTheme.colorScheme.outline
    else -> Color.Transparent
}

@Composable
private fun Chevron(color: Color, isExpanded: Boolean?, onToggleExpanded: (() -> Unit)?) {
    val toggle = Modifier.focusProperties { canFocus = false }.let { base ->
        if (onToggleExpanded != null) {
            base.clickable(role = Role.Button, onClick = onToggleExpanded)
        } else {
            base
        }
    }

    Box(
        Modifier.size(size = NotekeaDimensions.IconSize).then(toggle),
        Alignment.Center
    ) {
        if (isExpanded != null) {
            Icon(
                if (isExpanded) NotekeaIcons.Collapse else NotekeaIcons.Expand,
                null,
                tint = color
            )
        }
    }

    Spacer(Modifier.width(NotekeaDimensions.SpacingXs))
}

@Composable
private fun TreeLabel(label: String) {
    Text(
        label,
        style = MaterialTheme.typography.bodyMedium,
        color = LocalContentColor.current,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

/** Rows are not focus stops unless they [takesFocus] (the bookmarks): the tree is. */
private fun Modifier.rowClick(
    onClick: () -> Unit,
    takesFocus: Boolean,
    onClickLabel: String?
): Modifier = focusProperties { canFocus = takesFocus }
    .clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)

private fun Modifier.treeSemantics(
    selected: Boolean,
    isExpanded: Boolean?,
    onToggleExpanded: (() -> Unit)?
): Modifier = semantics {
    this.selected = selected

    if (isExpanded != null && onToggleExpanded != null) {
        val toggle = {
            onToggleExpanded()
            true
        }

        if (isExpanded) collapse(action = toggle) else expand(action = toggle)
    }
}

@Preview
@Composable
private fun NotekeaTreeItemPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            NotekeaTreeItem(
                PREVIEW_FOLDER,
                icon = NotekeaIcons.FolderOpen,
                depth = 0,
                onClick = {},
                isExpanded = true,
                onToggleExpanded = {},
                trailingText = PREVIEW_COUNT
            )

            NotekeaTreeItem(
                PREVIEW_GARDEN,
                icon = NotekeaIcons.Folder,
                depth = 1,
                onClick = {},
                isExpanded = false,
                onToggleExpanded = {},
                trailingText = PREVIEW_GARDEN_COUNT
            )

            NotekeaTreeItem(
                PREVIEW_NOTE,
                icon = NotekeaIcons.Note,
                depth = 1,
                onClick = {},
                selected = true,
                focused = true
            )

            NotekeaTreeItem(PREVIEW_LONG, icon = NotekeaIcons.Note, depth = 1, onClick = {})
        }
    }
}

@Preview
@Composable
private fun NotekeaTreeItemRenamingPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            NotekeaTreeItem(
                PREVIEW_NOTE,
                icon = NotekeaIcons.Note,
                depth = 1,
                onClick = {},
                labelContent = {
                    NotekeaInlineTextField(
                        PREVIEW_RENAMED,
                        {},
                        {},
                        {}
                    )
                }
            )

            NotekeaTreeItem(
                PREVIEW_LONG,
                icon = NotekeaIcons.Note,
                depth = 1,
                onClick = {},
                selected = true
            )
        }
    }
}
