package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

private const val PREVIEW_ALIAS = "Morning coffee"
private const val PREVIEW_AREPAS = "Arepas"
private const val PREVIEW_CAFE = "Café con leche"
private const val PREVIEW_FOLDER = "Recipes"
private const val PREVIEW_LONG_LINE = "Beans and corn, slowly cooked with rosemary " +
    "until the soup is thick enough to hold a spoon."
private const val PREVIEW_PASTA = "Pasta e fagioli"
private const val PREVIEW_WIDTH_DP = 560

/**
 * One result of a [NotekeaPalette]: a [title] with its matched characters in bold primary ([titleHighlights]), a muted
 * [supportingText] at the end of the line, and an optional [detail] line under it with its own highlights. The
 * [selected] item is the one Enter opens; the keyboard stays in the palette's field, so items are clicked, not focused.
 */
@Composable
fun NotekeaPaletteItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    titleHighlights: List<IntRange> = emptyList(),
    detailHighlights: List<IntRange> = emptyList(),
    selected: Boolean = false,
    supportingText: String? = null,
    detail: String? = null
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier.fillMaxWidth(),
        MaterialTheme.shapes.small,
        if (selected) colors.primaryContainer else colors.surface,
        if (selected) colors.onPrimaryContainer else colors.onSurface
    ) {
        Column(
            Modifier
                .clickable(role = Role.Button, onClick = onClick)
                .padding(
                    NotekeaDimensions.SpacingM,
                    NotekeaDimensions.SpacingS
                ),
            Arrangement.spacedBy(NotekeaDimensions.SpacingXs)
        ) {
            TitleLine(title, titleHighlights, supportingText)

            detail?.let {
                Text(
                    highlighted(
                        it,
                        detailHighlights,
                        colors.primary
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** The title, highlighted, with the muted supporting text (the folder) at the end of the line. */
@Composable
private fun TitleLine(title: String, highlights: List<IntRange>, supportingText: String?) {
    val colors = MaterialTheme.colorScheme

    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            highlighted(title, highlights, colors.primary),
            Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        supportingText?.let {
            Text(
                it,
                Modifier.padding(start = NotekeaDimensions.SpacingM),
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** [text] with the characters of [ranges] bold in [color]; ranges outside the text are ignored. */
@Composable
private fun highlighted(
    text: String,
    ranges: List<IntRange>,
    color: Color
): AnnotatedString = remember(text, ranges, color) {
    buildAnnotatedString {
        append(text)

        ranges
            .filter {
                it.first >= 0 &&
                    it.last < text.length &&
                    !it.isEmpty()
            }.forEach { range ->
                addStyle(
                    SpanStyle(color, fontWeight = FontWeight.Bold),
                    range.first,
                    range.last + 1
                )
            }
    }
}

@Preview
@Composable
private fun NotekeaPaletteItemPreview() {
    NotekeaPreviewThemes {
        Column(Modifier.width(PREVIEW_WIDTH_DP.dp)) {
            NotekeaPaletteItem(
                PREVIEW_AREPAS,
                {},
                titleHighlights = listOf(0..2),
                selected = true,
                supportingText = PREVIEW_FOLDER
            )

            NotekeaPaletteItem(
                PREVIEW_CAFE,
                {},
                detailHighlights = listOf(0..6),
                supportingText = PREVIEW_FOLDER,
                detail = PREVIEW_ALIAS
            )

            NotekeaPaletteItem(
                PREVIEW_PASTA,
                {},
                detailHighlights = listOf(10..13),
                supportingText = PREVIEW_FOLDER,
                detail = PREVIEW_LONG_LINE
            )
        }
    }
}
