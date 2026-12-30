package app.notekea.feature.editor.presentation.markdown

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import app.notekea.feature.editor.presentation.view.NO_LIGATURES

class MarkdownStyles(
    private val byKind: Map<HighlightKind, SpanStyle>,
    val findMatch: SpanStyle,
    val currentFindMatch: SpanStyle
) {
    fun of(kind: HighlightKind): SpanStyle = byKind.getValue(kind)

    companion object {
        private const val CURRENT_FIND_MATCH_ALPHA = 0.55f
        private const val FIND_MATCH_ALPHA = 0.22f

        fun findMatchColor(colorScheme: ColorScheme): Color = colorScheme.tertiary.copy(FIND_MATCH_ALPHA)

        fun from(
            colorScheme: ColorScheme,
            typography: Typography,
            codeFontFamily: FontFamily?
        ): MarkdownStyles {
            // No ligatures or contextual alternates, so code shows each typed character as it is.
            val code = SpanStyle(
                fontFamily = codeFontFamily,
                fontFeatureSettings = NO_LIGATURES,
                background = colorScheme.surfaceVariant
            )

            val headings = listOf(
                typography.displayMedium,
                typography.displaySmall,
                typography.bodyLarge,
                typography.bodyLarge,
                typography.bodyLarge,
                typography.bodyLarge
            ).map { SpanStyle(fontSize = it.fontSize, fontWeight = FontWeight.SemiBold) }

            return MarkdownStyles(
                mapOf(
                    HighlightKind.BOLD to SpanStyle(fontWeight = FontWeight.Bold),
                    HighlightKind.CALLOUT_TITLE to SpanStyle(fontWeight = FontWeight.SemiBold),
                    HighlightKind.CODE_BLOCK to code.copy(background = Color.Unspecified),
                    HighlightKind.CODE_INLINE to code,
                    HighlightKind.HEADING_1 to headings[0],
                    HighlightKind.HEADING_2 to headings[1],
                    HighlightKind.HEADING_3 to headings[2],
                    HighlightKind.HEADING_4 to headings[3],
                    HighlightKind.HEADING_5 to headings[4],
                    HighlightKind.HEADING_6 to headings[5],
                    HighlightKind.HIGHLIGHT to SpanStyle(
                        colorScheme.onSecondaryContainer,
                        background = colorScheme.secondaryContainer
                    ),
                    HighlightKind.ITALIC to SpanStyle(fontStyle = FontStyle.Italic),
                    HighlightKind.LINK to SpanStyle(colorScheme.primary),
                    HighlightKind.MARKER to SpanStyle(colorScheme.onSurfaceVariant),
                    HighlightKind.STRIKETHROUGH to SpanStyle(textDecoration = TextDecoration.LineThrough),
                    HighlightKind.SYNTAX to SpanStyle(colorScheme.onSurfaceVariant),
                    HighlightKind.TAG to SpanStyle(colorScheme.primary),
                    HighlightKind.WIKI_LINK to SpanStyle(colorScheme.primary)
                ),
                SpanStyle(background = findMatchColor(colorScheme)),
                SpanStyle(background = colorScheme.tertiary.copy(CURRENT_FIND_MATCH_ALPHA))
            )
        }
    }
}
