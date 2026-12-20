package app.notekea.core.domain.markdown

/** Inline formats read the same by every reader: bold, italic, both, strikethrough and highlight, and their marks. */
object InlineMarks {
    private const val BOLD_MARKS = "\\*\\*|__"
    private const val STRIKETHROUGH_MARKS = "~~"
    private const val HIGHLIGHT_MARKS = "=="
    private const val FORMAT_CHARS = "`[*_#~="

    val BOLD = paired(marks = BOLD_MARKS)
    val STRIKETHROUGH = paired(marks = STRIKETHROUGH_MARKS)
    val HIGHLIGHT = paired(marks = HIGHLIGHT_MARKS)

    /** Bold, strikethrough or highlight read as plain text reads them: a mark after a `\` opens one too. */
    val PAIRED_PLAIN = paired(
        marks = "$BOLD_MARKS|$STRIKETHROUGH_MARKS|$HIGHLIGHT_MARKS",
        isEscapeRead = false
    )

    val BOLD_ITALIC =
        Regex(pattern = "(?<!\\\\)(\\*\\*\\*)(?=[^\\s*])(.+?)(?<=[^\\s*\\\\])(\\*\\*\\*)")

    val ITALIC = Regex(
        pattern = "((?<![*\\w\\\\])\\*(?![*\\s])|(?<![_\\w\\\\])_(?![_\\s]))(.+?)((?<=[^\\s\\\\])\\1(?!\\w|\\1))"
    )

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
}
