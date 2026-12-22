package app.notekea.editor.presentation.markdown

import app.notekea.core.domain.markdown.MarkdownSyntax

/**
 * The marks that open a line, its first [length] characters: a heading's `# ` ([headingLevel]), a quote's `> `
 * ([quoteLength]), the type of a callout after it ([callout], `[!tip]` with its brackets) and a list item's `- `,
 * `1. ` or `- [ ] `.
 */
internal data class LineOpening(
    val length: Int,
    val quoteLength: Int = 0,
    val headingLevel: Int? = null,
    val callout: String? = null
) {
    val isQuote: Boolean get() = quoteLength > 0

    /** Its place in a text where the line starts [offset] characters in. */
    fun mark(offset: Int): LineMark = LineMark(
        offset,
        offset + quoteLength,
        offset + length,
        headingLevel != null,
        callout
    )

    /** How the line looks for its opening: a heading's size, a callout's title, its muted marks. */
    fun spans(line: String, offset: Int): List<HighlightSpan> {
        if (headingLevel != null) {
            return listOf(
                HighlightSpan(
                    HighlightKind.HEADINGS[headingLevel - 1],
                    offset,
                    offset + line.length
                ),
                HighlightSpan(
                    HighlightKind.SYNTAX,
                    offset,
                    offset + length
                )
            )
        }

        val mark = HighlightSpan(
            HighlightKind.MARKER,
            offset,
            offset + length
        )

        val title = callout?.let {
            HighlightSpan(
                HighlightKind.CALLOUT_TITLE,
                offset + length,
                offset + line.length
            )
        }

        return listOfNotNull(mark, title)
    }

    companion object {
        /**
         * How [line] opens; null when it opens with no mark. Only a quote's marks count in code, and a callout's type
         * only on its quote's first line ([isInQuote] false).
         */
        fun of(line: String, isCode: Boolean, isInQuote: Boolean): LineOpening? {
            val quote = MarkdownSyntax.QUOTE_MARKS
                .find(line)
                ?.value
                .orEmpty()
            val rest = line.substring(quote.length)

            if (isCode) {
                return quote.takeIf { it.isNotEmpty() }?.let {
                    LineOpening(it.length, it.length)
                }
            }

            val heading = MarkdownSyntax.HEADING.find(line)

            if (heading != null) {
                return LineOpening(
                    heading.groups[2]?.range?.first ?: line.length,
                    headingLevel = heading.groupValues[1].length
                )
            }

            val callout = MarkdownSyntax.CALLOUT_OPENING.find(rest)?.takeIf {
                quote.isNotEmpty() && !isInQuote
            }

            val list = MarkdownSyntax.LIST_ITEM
                .find(rest)
                ?.value
                .orEmpty()
            val length = quote.length + (callout?.value ?: list).length

            return LineOpening(
                length = length,
                quoteLength = quote.length,
                callout = callout?.groupValues?.get(1)
            ).takeIf { length > 0 }
        }
    }
}
