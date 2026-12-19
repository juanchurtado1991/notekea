package app.notekea.editor.presentation.markdown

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
        start = offset,
        quoteEnd = offset + quoteLength,
        end = offset + length,
        isHeading = headingLevel != null,
        callout = callout
    )

    /** How the line looks for its opening: a heading's size, a callout's title, its muted marks. */
    fun spans(line: String, offset: Int): List<HighlightSpan> {
        if (headingLevel != null) {
            return listOf(
                HighlightSpan(
                    kind = HighlightKind.HEADINGS[headingLevel - 1],
                    start = offset,
                    end = offset + line.length
                ),
                HighlightSpan(
                    kind = HighlightKind.SYNTAX,
                    start = offset,
                    end = offset + length
                )
            )
        }

        val mark = HighlightSpan(
            kind = HighlightKind.MARKER,
            start = offset,
            end = offset + length
        )

        val title = callout?.let {
            HighlightSpan(
                kind = HighlightKind.CALLOUT_TITLE,
                start = offset + length,
                end = offset + line.length
            )
        }

        return listOfNotNull(mark, title)
    }

    companion object {
        private val HEADING = Regex(pattern = "^(#{1,6})\\s+")
        private val LIST = Regex(pattern = "^\\s*(?:[-*+]|\\d+[.)])\\s+(?:\\[[ xX]]\\s+)?")
        private val QUOTE = Regex(pattern = "^\\s{0,3}>(?:\\s?>)*\\s?")
        private val CALLOUT = Regex(pattern = "^(\\[![^\\]\\s]+])[+-]?(?:[ \\t]+|$)")

        /**
         * How [line] opens; null when it opens with no mark. Only a quote's marks count in code, and a callout's type
         * only on its quote's first line ([isInQuote] false).
         */
        fun of(line: String, isCode: Boolean, isInQuote: Boolean): LineOpening? {
            val quote = QUOTE.find(input = line)?.value.orEmpty()
            val rest = line.substring(startIndex = quote.length)

            if (isCode) {
                return quote.takeIf { it.isNotEmpty() }?.let {
                    LineOpening(length = it.length, quoteLength = it.length)
                }
            }

            val heading = HEADING.find(input = line)

            if (heading != null) {
                return LineOpening(
                    length = heading.value.length,
                    headingLevel = heading.groupValues[1].length
                )
            }

            val callout = CALLOUT.find(input = rest)?.takeIf {
                quote.isNotEmpty() && !isInQuote
            }

            val list = LIST.find(input = rest)?.value.orEmpty()
            val length = quote.length + (callout?.value ?: list).length

            return LineOpening(
                length = length,
                quoteLength = quote.length,
                callout = callout?.groupValues?.get(index = 1)
            ).takeIf { length > 0 }
        }
    }
}
