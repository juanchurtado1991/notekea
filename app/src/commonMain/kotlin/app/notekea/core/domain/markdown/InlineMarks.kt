package app.notekea.core.domain.markdown

/** Inline formats read the same by every reader: bold, italic, both, strikethrough and highlight, and their marks. */
object InlineMarks {
    private const val BOLD_STARS = "\\*\\*"
    private const val BOLD_MARKS = "$BOLD_STARS|__"
    private const val STRIKETHROUGH_MARKS = "~~"
    private const val HIGHLIGHT_MARKS = "=="
    private const val FORMAT_CHARS = "`[*_#~="

    val BOLD = paired(marks = BOLD_MARKS)

    /** Bold's marks alone, `**` or `__`, to read its words as words. */
    val BOLD_MARK = Regex(pattern = BOLD_MARKS)
    val STRIKETHROUGH = paired(marks = STRIKETHROUGH_MARKS)
    val HIGHLIGHT = paired(marks = HIGHLIGHT_MARKS)

    /** Bold, strikethrough or highlight read as plain text reads them: a mark after a `\` opens one too. */
    val PAIRED_PLAIN = paired(
        marks = "$BOLD_MARKS|$STRIKETHROUGH_MARKS|$HIGHLIGHT_MARKS",
        isEscapeRead = false
    )

    private val LABEL = Regex(pattern = "^[*_]*([^:*_|]{1,40}?)[*_]*:[*_]*\\s+\\S")

    val BOLD_ITALIC =
        Regex(pattern = "(?<!\\\\)(\\*\\*\\*)(?=[^\\s*])(.+?)(?<=[^\\s*\\\\])(\\*\\*\\*)")

    val ITALIC = italic(isPlainRead = false)

    /**
     * Italic as plain text reads it, to drop its marks: `*` or `_`, neither mark just inside it, no `*` around it.
     */
    val ITALIC_PLAIN = italic(isPlainRead = true)

    /**
     * Whether [line] is words, bold or not (`**Dune**`), a link (`[[Dune]]`) or what opens with one of [openers]
     * (`"Dune"`): none of a heading, a row, a picture, a tag or a callout opens it.
     */
    fun isWords(line: String, openers: String): Boolean {
        val opener = openers.map { Regex.escape(literal = it.toString()) }
        val opening = (listOf(BOLD_STARS, "\\[") + opener).joinToString(separator = "|")
        return Regex(pattern = "^(?:$opening)*[\\p{L}\\p{N}].*").matches(input = line)
    }

    /**
     * The label that opens [text], a line's words past its marks ([LineMarks]), bold or italic or not: "Rent" of
     * "Rent: 870 €" and of "**Rooms:** 3"; a few words at most, null for none.
     */
    fun labelOf(text: String): String? = LABEL
        .find(input = text)
        ?.groupValues
        ?.get(index = 1)

    /**
     * The words of each bold span of [text], in order, bold italic's too: `***Dune***` is "Dune", where [BOLD] alone
     * reads "*Dune"; marks inside stay (`**_Dune_**` is "_Dune_").
     */
    fun boldWordsIn(text: String): List<String> {
        val boldItalic = BOLD_ITALIC.findAll(input = text).toList()

        val rest = boldItalic.fold(initial = text) { blanked, span ->
            blanked.replaceRange(
                range = span.range,
                replacement = " ".repeat(n = span.value.length)
            )
        }

        return (boldItalic + BOLD.findAll(input = rest))
            .sortedBy { it.range.first }
            .map {
                it.groupValues[2]
            }
    }

    /** Whether [line] holds a character every inline format, code or tag needs: one without any is not searched. */
    fun mayHoldFormat(line: CharSequence): Boolean = line.any {
        it in FORMAT_CHARS
    }

    /**
     * The marks dropped to read words plainly: runs of two `*` or `_` or more, `~~` and `==`; with [isSingleDropped],
     * a lone `*` and a backtick too.
     */
    fun dropped(isSingleDropped: Boolean = false): Regex {
        val stars = if (isSingleDropped) "[*`]+" else "\\*{2,}"
        return Regex(pattern = "$stars|_{2,}|$STRIKETHROUGH_MARKS|$HIGHLIGHT_MARKS")
    }

    /**
     * Whether [selected] starts and ends with [mark] around something (`**corn**`), an italic mark not taking a bold
     * one (`**corn**` is not italic) but taking bold italic (`***corn***`).
     */
    fun isWrapped(selected: String, mark: String): Boolean {
        val isMarked =
            selected.length > 2 * mark.length &&
                selected.startsWith(prefix = mark) &&
                selected.endsWith(suffix = mark)

        val isBoldOnly =
            mark == MarkdownSyntax.ITALIC &&
                selected.startsWith(prefix = MarkdownSyntax.BOLD) &&
                !selected.startsWith(prefix = MarkdownSyntax.BOLD_ITALIC)

        return isMarked && !isBoldOnly
    }

    // [marks] around words with no blank just inside them; with [isEscapeRead], a mark after a `\` is text.
    private fun paired(marks: String, isEscapeRead: Boolean = true): Regex = if (isEscapeRead) {
        Regex(pattern = "(?<!\\\\)($marks)(?=\\S)(.+?)(?<=[^\\s\\\\])(\\1)")
    } else {
        Regex(pattern = "($marks)(?=\\S)(.+?)(?<=\\S)\\1")
    }

    // Italic's two readings: the editor's and the reading's, and plain text's ([ITALIC_PLAIN]).
    private fun italic(isPlainRead: Boolean): Regex = if (isPlainRead) {
        Regex(pattern = "(?<![\\w*\\\\])([*_])(?=[^\\s*_])(.+?)(?<=[^\\s*_])\\1(?![\\w*])")
    } else {
        Regex(
            pattern = "((?<![*\\w\\\\])\\*(?![*\\s])|(?<![_\\w\\\\])_(?![_\\s]))(.+?)((?<=[^\\s\\\\])\\1(?!\\w|\\1))"
        )
    }
}
