package app.notekea.core.domain.markdown

object InlineMarks {
    private const val BOLD_STARS = "\\*\\*"
    private const val BOLD_MARKS = "$BOLD_STARS|__"
    private const val STRIKETHROUGH_MARKS = "~~"
    private const val HIGHLIGHT_MARKS = "=="
    private const val FORMAT_CHARS = "`[*_#~="

    val BOLD = paired(BOLD_MARKS)

    val BOLD_MARK = Regex(BOLD_MARKS)
    val STRIKETHROUGH = paired(STRIKETHROUGH_MARKS)
    val HIGHLIGHT = paired(HIGHLIGHT_MARKS)

    val PAIRED_PLAIN = paired("$BOLD_MARKS|$STRIKETHROUGH_MARKS|$HIGHLIGHT_MARKS", false)

    private val LABEL = Regex("^[*_]*([^:*_|]{1,40}?)[*_]*:[*_]*\\s+\\S")

    val BOLD_ITALIC = Regex("(?<!\\\\)(\\*\\*\\*)(?=[^\\s*])(.+?)(?<=[^\\s*\\\\])(\\*\\*\\*)")

    val ITALIC = italic(false)

    val ITALIC_PLAIN = italic(true)

    fun isWords(line: String, openers: String): Boolean {
        val opener = openers.map { Regex.escape(it.toString()) }
        val opening = (listOf(BOLD_STARS, "\\[") + opener).joinToString("|")
        return Regex(pattern = "^(?:$opening)*+[\\p{L}\\p{N}].*").matches(line)
    }

    fun labelOf(text: String): String? = LABEL
        .find(text)
        ?.groupValues
        ?.get(index = 1)

    fun boldWordsIn(text: String): List<String> {
        val boldItalic = BOLD_ITALIC.findAll(text).toList()

        val rest = boldItalic.fold(text) { blanked, span ->
            blanked.replaceRange(span.range, " ".repeat(span.value.length))
        }

        return (boldItalic + BOLD.findAll(rest))
            .sortedBy { it.range.first }
            .map {
                it.groupValues[2]
            }
    }

    fun mayHoldFormat(line: CharSequence): Boolean = line.any {
        it in FORMAT_CHARS
    }

    fun dropped(isSingleDropped: Boolean = false): Regex {
        val stars = if (isSingleDropped) "[*`]+" else "\\*{2,}"
        return Regex("$stars|_{2,}|$STRIKETHROUGH_MARKS|$HIGHLIGHT_MARKS")
    }

    fun isWrapped(selected: String, mark: String): Boolean {
        val isMarked =
            selected.length > 2 * mark.length &&
                selected.startsWith(mark) &&
                selected.endsWith(mark)

        val isBoldOnly =
            mark == MarkdownSyntax.ITALIC &&
                selected.startsWith(MarkdownSyntax.BOLD) &&
                !selected.startsWith(MarkdownSyntax.BOLD_ITALIC)

        return isMarked && !isBoldOnly
    }

    private fun paired(marks: String, isEscapeRead: Boolean = true): Regex = if (isEscapeRead) {
        Regex("(?<!\\\\)($marks)(?=\\S)(.+?)(?<=[^\\s\\\\])(\\1)")
    } else {
        Regex("($marks)(?=\\S)(.+?)(?<=\\S)\\1")
    }

    private fun italic(isPlainRead: Boolean): Regex = if (isPlainRead) {
        Regex("(?<![\\w*\\\\])([*_])(?=[^\\s*_])(.+?)(?<=[^\\s*_])\\1(?![\\w*])")
    } else {
        Regex("((?<![*\\w\\\\])\\*(?![*\\s])|(?<![_\\w\\\\])_(?![_\\s]))(.+?)((?<=[^\\s\\\\])\\1(?!\\w|\\1))")
    }
}
