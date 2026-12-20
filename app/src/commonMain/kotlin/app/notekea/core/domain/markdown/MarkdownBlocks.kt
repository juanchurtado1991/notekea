package app.notekea.core.domain.markdown

/** Lines read and written whole by their marks, for every reader: fences, query blocks, rules, embeds alone. */
object MarkdownBlocks {
    /** What a fence is a run of: backticks or tildes. */
    const val FENCE_CHARS = "`~"
    private const val BACKTICK = '`'
    private const val RULE_CHARS = "-*_"

    // CommonMark's tab stop, and the indent that makes code.
    private const val TAB_STOP = 4
    private const val SETEXT_ONE_CHAR = '='
    private val SETEXT_UNDERLINE = Regex(pattern = "^ {0,3}(=+|-+)[ \\t]*$")
    private val HARD_BREAK = Regex(pattern = "(?: {2,}|\\\\)$")
    private const val LINE_BREAK = "\n"

    /** How an embed opens, a wiki one or a Markdown one: `![`. */
    const val EMBED_OPEN = MarkdownPatterns.EMBED_MARK + MarkdownSyntax.LINK_TEXT_OPEN

    /** Whether [char] may make a fence. */
    fun isFenceChar(char: Char): Boolean = char in FENCE_CHARS

    /** Whether [text] opens with a fence of backticks. */
    fun opensFence(text: CharSequence): Boolean = text.startsWith(prefix = MarkdownSyntax.FENCE)

    /** Whether [text] may still become a fence of backticks as more is written: "`" and "``" may. */
    fun mayBecomeFence(text: CharSequence): Boolean = MarkdownSyntax.FENCE.startsWith(prefix = text)

    /** Whether [char] may belong to the end of a fence of backticks, blanks included. */
    fun isFenceEnd(char: Char): Boolean = char == BACKTICK || char.isWhitespace()

    /** [text] without the fence of backticks that closes it. */
    fun withoutClosingFence(text: String): String =
        text.trimEnd().removeSuffix(suffix = MarkdownSyntax.FENCE).trimEnd()

    /** [code] in a fenced block, of [language] if named: tildes fence it when it holds a fence of backticks. */
    fun fenced(code: String, language: String = ""): String {
        val isFenceHeld = MarkdownSyntax.FENCE in code
        val fence = if (isFenceHeld) MarkdownSyntax.TILDE_FENCE else MarkdownSyntax.FENCE
        return fence + language + LINE_BREAK + code + LINE_BREAK + fence
    }

    /** A fence of backticks for [code], longer than any fence of backticks in it, which would close it early. */
    fun backtickFenceFor(code: String): String {
        val longest = code
            .split(LINE_BREAK)
            .mapNotNull {
                MarkdownSyntax.FENCE_LINE
                    .find(input = it)
                    ?.groupValues
                    ?.get(index = 1)
            }
            .filter {
                it.first() == BACKTICK
            }
            .maxOfOrNull { it.length } ?: 0

        return BACKTICK.toString().repeat(n = maxOf(MarkdownSyntax.FENCE.length, longest + 1))
    }

    /** Whether [text] may hold a query block: the cheap check before reading its fences. */
    fun mayHoldQuery(text: CharSequence): Boolean = MarkdownSyntax.QUERY_FENCE in text

    /** Whether [line] opens a query block: ```` ```query ```` alone. */
    fun isQueryOpening(line: String): Boolean = line.trim() == MarkdownSyntax.QUERY_FENCE

    /**
     * Whether [line] is a rule: three or more `-`, `*` or `_` alone ([MarkdownSyntax.RULE_LINE]). Without
     * [isIndentAllowed], a rule opens the line, as a block the editor draws whole starts there.
     */
    fun isRule(line: String, isIndentAllowed: Boolean = true): Boolean {
        val isIndented = line.firstOrNull()?.isWhitespace() == true
        return MarkdownSyntax.RULE_LINE.matches(input = line) && (isIndentAllowed || !isIndented)
    }

    /** Whether [char] may make a rule: `-`, `*` or `_`. */
    fun isRuleChar(char: Char): Boolean = char in RULE_CHARS

    /**
     * The level of the setext heading [line] underlines, as CommonMark reads one: 1 under a run of `=`, 2 under one of
     * `-`, up to three spaces before it and blanks after; 0 for none. The line above must be [isSetextText].
     */
    fun setextLevelOf(line: CharSequence): Int {
        val run = SETEXT_UNDERLINE
            .matchEntire(input = line)
            ?.groupValues
            ?.get(1) ?: return 0

        return if (run.first() == SETEXT_ONE_CHAR) 1 else 2
    }

    /**
     * Whether [line], a paragraph's, may be a setext heading's text: not blank, opening with no mark but a row's pipe
     * outside a table ([isTableRow], [TableRow.isInTable]). With [isTagLineText] false a tag line is none (`#tag`).
     */
    fun isSetextText(
        line: String,
        isTableRow: Boolean = false,
        isTagLineText: Boolean = true
    ): Boolean {
        val marks = LineMarks.of(line = line)
        val isTagLine = !isTagLineText && marks.isHeadingOrTag

        // With no delimiter row above, GFM has no table: `| a | b |` over `---` is a title's words.
        val isRowWords =
            marks.isTableRow &&
                marks.quoteDepth == 0 &&
                !isTableRow

        return line.isNotBlank() &&
            (!marks.isMarked || isRowWords) &&
            !isTagLine
    }

    /**
     * Whether [line] goes on a paragraph, as a setext title's earlier words do (`a⏎b⏎---` is the title "a b"):
     * [isSetextText], and neither a rule, an underline nor a fence.
     */
    fun isParagraphLine(line: String, isTableRow: Boolean = false): Boolean =
        isSetextText(line = line, isTableRow = isTableRow) &&
            !isRule(line = line) &&
            setextLevelOf(line = line) == 0 &&
            !MarkdownSyntax.FENCE_LINE.containsMatchIn(input = line)

    /**
     * Whether [line] is indented as code: four columns or more before its words, a tab to the next four. Where no
     * paragraph goes on above it, it opens indented code, as CommonMark reads it.
     */
    fun isCodeIndented(line: String): Boolean {
        var column = 0

        for (char in line) {
            column = when (char) {
                ' ' -> column + 1
                '\t' -> column + TAB_STOP - column % TAB_STOP
                else -> return column >= TAB_STOP
            }
        }

        return false
    }

    // A table's rows above the paragraph are no paragraph's. One pass over the paragraph, its rows read once.

    /**
     * Whether the paragraph the first of [linesUp] ends (lines nearest first) may be a setext title's words, as
     * CommonMark reads it: opened by a line not indented as code (`## H⏎    a` is code), and not going on, lazily,
     * from a list item or a quote right above it (`- item⏎text⏎---` holds a rule).
     */
    fun isOwnParagraph(linesUp: Sequence<String>): Boolean {
        val first = linesUp.firstOrNull() ?: return true

        val opener = linesUp.firstOrNull {
            !isCodeIndented(line = it)
        }

        val isCode =
            isCodeIndented(line = first) && opener?.let { isParagraphLine(line = it) } != true

        if (isCode) return false

        var rows = emptyList<Boolean>()
        var rowsStart = 0

        for ((index, line) in linesUp.withIndex()) {
            val isNewRun =
                TableRow.opensRow(text = line.trimStart()) && index >= rowsStart + rows.size

            if (isNewRun) {
                rows = TableRow.tableRowsUp(linesUp = linesUp.drop(n = index))
                rowsStart = index
            }

            val isTableRow = rows.getOrNull(index = index - rowsStart) == true
            val isWords = !isTableRow && isParagraphLine(line = line)
            if (isWords) continue

            // A list item or a quote whose words a paragraph opens, not a rule (`- - -`) nor a heading (`> # H`).
            val marks = LineMarks.of(line = line)
            val isContainer = marks.isListItem || marks.quoteDepth > 0
            val words = line.substring(startIndex = marks.itemTextStart)

            val isOpenParagraph =
                isContainer &&
                    !isRule(line = line) &&
                    isParagraphLine(line = words)

            return isTableRow || !isOpenParagraph
        }

        return true
    }

    /** Whether [line] ends in CommonMark's hard line break: two spaces or more, or a backslash. */
    fun endsInHardBreak(line: String): Boolean = HARD_BREAK.containsMatchIn(input = line)

    /** Whether [text] opens an embed at [startIndex], wiki or Markdown: `![[file]]`, `![alt](path)`. */
    fun opensEmbed(text: CharSequence, startIndex: Int = 0): Boolean =
        text.startsWith(prefix = EMBED_OPEN, startIndex = startIndex)

    /** Whether [text] may hold a wiki embed: the cheap check before reading its links. */
    fun mayHoldWikiEmbed(text: CharSequence): Boolean = MarkdownPatterns.WIKI_EMBED_OPEN in text
}
