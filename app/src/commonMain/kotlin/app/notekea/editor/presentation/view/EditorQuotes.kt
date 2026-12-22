package app.notekea.editor.presentation.view

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.notekea.core.presentation.designsystem.components.markdown.CALLOUT_BACKGROUND_ALPHA
import app.notekea.core.presentation.designsystem.components.markdown.QUOTE_BAR_DP
import app.notekea.core.presentation.designsystem.components.markdown.calloutColor
import app.notekea.core.presentation.designsystem.components.markdown.calloutIcon
import app.notekea.core.presentation.designsystem.preview.NotekeaPreviewThemes
import app.notekea.core.presentation.designsystem.theme.NotekeaDimensions
import app.notekea.editor.presentation.markdown.ShownQuote
import app.notekea.editor.presentation.markdown.ShownText
import app.notekea.editor.presentation.model.EditorPreviewData
import kotlin.math.roundToInt

/** The margins of a text that is one quote, as it is drawn: beside its bar, or all around in a callout's card. */
internal fun quoteMargins(quote: ShownQuote?): PaddingValues = when {
    quote == null -> PaddingValues()
    quote.header == null -> PaddingValues(start = NotekeaDimensions.SpacingM)
    else -> PaddingValues(NotekeaDimensions.SpacingM)
}

/**
 * What is drawn behind the quotes of the text the field shows ([shown]), placed with its [layout]: a plain quote's bar
 * and a callout's tinted card. A quote among other blocks has no margins of its own, so it goes out of the text's.
 */
@Composable
internal fun BoxScope.QuoteBackgrounds(layout: () -> TextLayoutResult?, shown: () -> ShownText) {
    val result = layout() ?: return
    val text = shown()
    if (text.quotes.isEmpty()) return

    val colors = MaterialTheme.colorScheme
    val isWhole = text.wholeQuote != null
    val margin = if (isWhole) NotekeaDimensions.SpacingM else NotekeaDimensions.SpacingS

    Canvas(Modifier.matchParentSize()) {
        text.quotes.forEach { quote ->
            val (top, bottom) = result.linesOf(text, quote)
            val kind = quote.header?.kind

            if (kind == null) {
                drawRect(
                    colors.outline,
                    Offset(
                        -margin.toPx(),
                        top
                    ),
                    Size(
                        QUOTE_BAR_DP.dp.toPx(),
                        bottom - top
                    )
                )
            } else {
                val above = if (isWhole) margin.toPx() else 0f

                drawRoundRect(
                    calloutColor(kind = kind, colors = colors)
                        .copy(CALLOUT_BACKGROUND_ALPHA),
                    Offset(
                        -margin.toPx(),
                        top - above
                    ),
                    Size(
                        size.width + 2 * margin.toPx(),
                        bottom - top + 2 * above
                    ),
                    CornerRadius(NotekeaDimensions.ControlRadius.toPx())
                )
            }
        }
    }
}

/** The icon of every callout, in the room its first line leaves, and its type's name while it has no title. */
@Composable
internal fun CalloutTitles(layout: () -> TextLayoutResult?, shown: () -> ShownText) {
    val result = layout() ?: return
    val text = shown()

    text.quotes.forEach { quote ->
        val header = quote.header ?: return@forEach
        val color = calloutColor(header.kind, MaterialTheme.colorScheme)
        val place = text.toShown(quote.iconAt)
        val line = result.getLineForOffset(place)

        val x = result.getHorizontalPosition(place, true)
        val top = result.getLineTop(line)
        val height = result.getLineBottom(lineIndex = line) - top

        val iconTop = with(LocalDensity.current) {
            top + (height - NotekeaDimensions.IconSize.toPx()) / 2
        }

        Icon(
            calloutIcon(header.kind),
            null,
            Modifier
                .offset {
                    IntOffset(
                        x.roundToInt(),
                        iconTop.roundToInt()
                    )
                }.size(NotekeaDimensions.IconSize),
            color
        )

        if (!quote.isTitled) {
            Text(
                header.title,
                Modifier.offset {
                    IntOffset(
                        (x + TITLE_START.toPx()).roundToInt(),
                        top.roundToInt()
                    )
                },
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = color
            )
        }
    }
}

/** Where the lines of [quote] start and end, from the top of the text. */
private fun TextLayoutResult.linesOf(shown: ShownText, quote: ShownQuote): Pair<Float, Float> {
    val first = getLineForOffset(shown.toShown(quote.start))
    val last = getLineForOffset(shown.toShown(quote.end))
    return getLineTop(lineIndex = first) to getLineBottom(last)
}

@Preview
@Composable
private fun QuoteBackgroundsPreview() = QuotePreview(PREVIEW_QUOTE)

@Preview
@Composable
private fun CalloutTitlesPreview() = QuotePreview(PREVIEW_CALLOUT)

@Composable
private fun QuotePreview(text: String) {
    val listState = rememberLazyListState()

    val page = remember {
        EditorPageState(
            TextFieldState(text),
            listState,
            FocusRequester(),
            { false }
        )
    }

    NotekeaPreviewThemes {
        EditorWindow(
            page,
            find = null,
            attachments = emptyList(),
            platformConventions = EditorPreviewData.platformConventions,
            onIntent = {}
        )
    }
}

private const val PREVIEW_CALLOUT = "> [!tip]\n> Soak the beans overnight."
private const val PREVIEW_QUOTE = "> A plain quote,\n> of two lines."
private val TITLE_START: Dp = NotekeaDimensions.IconSize + NotekeaDimensions.SpacingS
