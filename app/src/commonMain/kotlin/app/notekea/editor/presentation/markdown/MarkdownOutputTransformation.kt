package app.notekea.editor.presentation.markdown

import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import app.notekea.core.domain.StringPatterns.NEW_LINE_CHAR
import app.notekea.core.domain.markdown.CalloutKind
import app.notekea.editor.presentation.find.FindState

/**
 * Shows the note's text field what [shown] says: only the window of the note (the blocks the cursor is in), without
 * its Markdown marks, highlighted, with [findState]'s matches on top. The field lays out that text
 * alone, while the cursor, selection and undo stay the whole note's.
 */
class MarkdownOutputTransformation(
    private val styles: MarkdownStyles,
    private val shown: () -> ShownText,
    private val calloutColor: (CalloutKind) -> Color = { Color.Unspecified },
    private val findState: () -> FindState? = { null }
) : OutputTransformation {
    override fun TextFieldBuffer.transformOutput() {
        val shown = shown()
        val window = shown.window

        // Between an edit and the next window the text may be shorter than the window: it is shown as it is.
        if (window.max > length) return

        replace(window.max, length, "")

        // A glyph takes the place of one character, so it moves no offset. What is hidden goes from the end, so
        // the rest of the offsets stay the note's.
        shown.glyphs.forEach {
            replace(
                it.index,
                it.index + 1,
                it.value.toString()
            )
        }

        shown.hidden.asReversed().forEach {
            replace(
                it.first,
                it.last + 1,
                ""
            )
        }

        replace(0, window.min, "")

        // Before the styles: added after a title's, it would be a part of the title.
        keepLastLine(shown)

        shown.spans.forEach { span ->
            // The line break that ends a title has its size: a smaller one makes the line taller than the drawn title.
            val isBreakAfter = span.end < length && charAt(index = span.end) == NEW_LINE_CHAR
            val isTitleLine = span.kind in HighlightKind.HEADINGS && isBreakAfter

            addStyle(
                styles.of(span.kind),
                span.start,
                if (isTitleLine) span.end + 1 else span.end
            )
        }

        shown.quotes.forEach { quote ->
            val kind = quote.header?.kind ?: return@forEach

            val title = shown.spans.firstOrNull {
                it.kind == HighlightKind.CALLOUT_TITLE &&
                    it.start >= shown.toShown(quote.iconAt) &&
                    it.end <= shown.toShown(quote.end)
            } ?: return@forEach

            addStyle(
                SpanStyle(calloutColor(kind)),
                title.start,
                title.end
            )
        }

        val find = findState() ?: return

        find.matches.forEachIndexed { index, match ->
            val start = shown.toShown(match.first)
            val end = shown.toShown(match.last + 1)
            val isOutside = match.first < window.min || match.last >= window.max
            if (isOutside || end <= start) return@forEachIndexed
            val style = if (index == find.current) styles.currentFindMatch else styles.findMatch
            addStyle(style, start, end)
        }
    }

    /** An empty last line takes the size of the break before it, a title's: something unseen in it keeps the text's. */
    private fun TextFieldBuffer.keepLastLine(shown: ShownText) {
        val isUnderTitle = shown.text.endsWith(NEW_LINE_CHAR) && shown.spans.any {
            it.kind in HighlightKind.HEADINGS && it.end == shown.text.length - 1
        }

        if (isUnderTitle) append(UNSEEN)
    }

    companion object {
        /** Takes no room: it only gives an empty line its size. */
        const val UNSEEN = '\u200B'
    }
}
