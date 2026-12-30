package app.notekea.core.domain.markdown

object MarkdownBlocks {
    const val FENCE_CHARS = "`~"
    private const val BACKTICK = '`'
    private const val RULE_CHARS = "-*_"
    private const val SETEXT_ONE_CHAR = '='
    private val SETEXT_UNDERLINE = Regex("^ {0,3}(=+|-+)[ \\t]*$")
    private val HARD_BREAK = Regex("(?: {2,}|\\\\)$")
    private const val LINE_BREAK = "\n"

    const val EMBED_OPEN = MarkdownPatterns.EMBED_MARK + MarkdownSyntax.LINK_TEXT_OPEN

    fun isFenceChar(char: Char): Boolean = char in FENCE_CHARS

    fun opensFence(text: CharSequence): Boolean = text.startsWith(MarkdownSyntax.FENCE)

    fun mayBecomeFence(text: CharSequence): Boolean = MarkdownSyntax.FENCE.startsWith(text)

    fun isFenceEnd(char: Char): Boolean = char == BACKTICK || char.isWhitespace()

    fun withoutClosingFence(text: String): String = text.trimEnd().removeSuffix(MarkdownSyntax.FENCE).trimEnd()

    fun fenced(code: String, language: String = ""): String {
        val isFenceHeld = MarkdownSyntax.FENCE in code
        val fence = if (isFenceHeld) MarkdownSyntax.TILDE_FENCE else MarkdownSyntax.FENCE
        return fence + language + LINE_BREAK + code + LINE_BREAK + fence
    }

    fun backtickFenceFor(code: String): String {
        val longest = code
            .split(LINE_BREAK)
            .mapNotNull {
                MarkdownSyntax.FENCE_LINE
                    .find(it)
                    ?.groupValues
                    ?.get(index = 1)
            }.filter {
                it.first() == BACKTICK
            }.maxOfOrNull { it.length } ?: 0

        return BACKTICK.toString().repeat(maxOf(MarkdownSyntax.FENCE.length, longest + 1))
    }

    fun mayHoldQuery(text: CharSequence): Boolean = MarkdownSyntax.QUERY_FENCE in text

    fun isQueryOpening(line: String): Boolean = line.trim() == MarkdownSyntax.QUERY_FENCE

    fun isRule(line: String, isIndentAllowed: Boolean = true): Boolean {
        val isIndented = line.firstOrNull()?.isWhitespace() == true
        return MarkdownSyntax.RULE_LINE.matches(line) && (isIndentAllowed || !isIndented)
    }

    fun isRuleChar(char: Char): Boolean = char in RULE_CHARS

    fun setextLevelOf(line: CharSequence): Int {
        val run = SETEXT_UNDERLINE
            .matchEntire(line)
            ?.groupValues
            ?.get(1) ?: return 0

        return if (run.first() == SETEXT_ONE_CHAR) 1 else 2
    }

    fun isSetextText(line: String, isTagLineText: Boolean = true): Boolean {
        val marks = LineMarks.of(line)
        val isTagLine = !isTagLineText && marks.isHeadingOrTag

        return line.isNotBlank() &&
            !marks.isMarked &&
            !isTagLine
    }

    fun endsInHardBreak(line: String): Boolean = HARD_BREAK.containsMatchIn(line)

    fun opensEmbed(text: CharSequence, startIndex: Int = 0): Boolean = text.startsWith(EMBED_OPEN, startIndex)

    fun mayHoldWikiEmbed(text: CharSequence): Boolean = MarkdownPatterns.WIKI_EMBED_OPEN in text
}
