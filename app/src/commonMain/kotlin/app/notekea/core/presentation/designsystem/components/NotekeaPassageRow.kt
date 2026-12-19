package app.notekea.core.presentation.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.core.presentation.designsystem.theme.NotekeaIcons

private const val TEXT_LINES = 2
private const val PASSAGE_GAP_DP = 2
private const val HOVER_ALPHA = 0.05f
private const val ICON_DP = 14
private const val TITLE_ROW_DP = 22
private const val TEXT_START_DP = 22

// The folder gives way to the title: it never takes more than this.
private const val SUBTITLE_MAX_DP = 150
private const val PREVIEW_TITLE = "Tomato soup"
private const val PREVIEW_FOLDER = "Recipes"
private const val PREVIEW_TEXT =
    "Ripe tomatoes roasted with garlic. Summer tomatoes from the beds make it sweeter."
private const val PREVIEW_HIGHLIGHT_START = 35

/**
 * A row that quotes a passage: [icon], [title], a muted [subtitle] and, under the title, two lines of [text] with its
 * [highlights] marked, the icon and the folder in muted gray. Its [actions] show under the
 * pointer or the keyboard, or always when [showsActions]; screen readers get them as [accessibilityActions].
 */
@Composable
fun NotekeaPassageRow(
    title: String,
    subtitle: String,
    text: String,
    highlights: List<IntRange>,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showsActions: Boolean = false,
    accessibilityActions: List<CustomAccessibilityAction> = emptyList(),
    actions: @Composable RowScope.() -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.small

    val interaction = remember { MutableInteractionSource() }

    val isHovered by interaction.collectIsHoveredAsState()

    var hasFocus by remember { mutableStateOf(value = false) }

    val hoverColor = if (isHovered || hasFocus) {
        colors.onSurface.copy(alpha = HOVER_ALPHA)
    } else {
        Color.Transparent
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { hasFocus = it.hasFocus }
            .clip(shape = shape)
            .focusBorder(color = colors.primary, shape = shape)
            .background(color = hoverColor)
            .semantics { customActions = accessibilityActions }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .pointerHoverIcon(icon = PointerIcon.Hand)
            .padding(horizontal = NotekeaDimensions.SpacingM, vertical = NotekeaDimensions.SpacingS)
    ) {
        TitleRow(
            title = title,
            subtitle = subtitle,
            icon = icon,
            showsActions = showsActions ||
                isHovered ||
                hasFocus,
            actions = actions
        )

        Passage(text = text, highlights = highlights)
    }
}

/** The row's icon, title and folder, and its actions at the end while [showsActions]. */
@Composable
private fun TitleRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    showsActions: Boolean,
    actions: @Composable RowScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme

    Row(
        modifier = Modifier.height(height = TITLE_ROW_DP.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(size = ICON_DP.dp),
            tint = colors.onSurfaceVariant
        )

        Spacer(modifier = Modifier.width(width = NotekeaDimensions.SpacingS))

        Row(
            modifier = Modifier.weight(weight = 1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                modifier = Modifier.weight(weight = 1f, fill = false),
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (subtitle.isNotEmpty()) {
                Subtitle(text = subtitle)
            }
        }

        if (showsActions) actions()
    }
}

/** The note's folder after the title as a quiet chip, one color for every folder: a color each looked random. */
@Composable
private fun Subtitle(text: String) {
    Text(
        text = text,
        modifier = Modifier
            .padding(start = NotekeaDimensions.SpacingS)
            .widthIn(max = SUBTITLE_MAX_DP.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.extraSmall
            )
            .padding(horizontal = NotekeaDimensions.SpacingXs),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun Passage(text: String, highlights: List<IntRange>) {
    val colors = MaterialTheme.colorScheme

    Text(
        text = marked(text = text, ranges = highlights, ink = colors.primary),
        modifier = Modifier.padding(start = TEXT_START_DP.dp, top = PASSAGE_GAP_DP.dp),
        color = colors.onSurfaceVariant,
        maxLines = TEXT_LINES,
        overflow = TextOverflow.Ellipsis
    )
}

/** [text] with [ranges] marked in [ink]; a range outside the text, or crossing one before it, is left out. */
private fun marked(
    text: String,
    ranges: List<IntRange>,
    ink: Color
): AnnotatedString = buildAnnotatedString {
    append(text)

    ranges.filter {
        it.first in text.indices && it.last in text.indices
    }.forEach { range ->
        addStyle(
            style = SpanStyle(color = ink, fontWeight = FontWeight.SemiBold),
            start = range.first,
            end = range.last + 1
        )
    }
}

@Preview
@Composable
private fun NotekeaPassageRowPreview() {
    NotekeaPreviewThemes {
        NotekeaPassageRow(
            title = PREVIEW_TITLE,
            subtitle = PREVIEW_FOLDER,
            text = PREVIEW_TEXT,
            highlights = listOf(PREVIEW_HIGHLIGHT_START..PREVIEW_TEXT.lastIndex),
            icon = NotekeaIcons.Note,
            onClick = {}
        )
    }
}
