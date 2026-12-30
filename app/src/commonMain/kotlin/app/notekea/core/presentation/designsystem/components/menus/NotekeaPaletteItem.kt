package app.notekea.core.presentation.designsystem.components.menus

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions

/** One result of a [NotekeaPalette]; the keyboard stays in the palette's field, so items are clicked, not focused. */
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
