package app.notekea.core.domain.markdown

/** Lines read and written whole by their marks, for every reader: fences, query blocks, rules, embeds alone. */
object MarkdownBlocks {
    /** What a fence is a run of: backticks or tildes. */
    const val FENCE_CHARS = "`~"
    private const val BACKTICK = '`'
    private const val RULE_CHARS = "-*_"
    private const val SETEXT_CHAR = '-'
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

    /** Whether a rule of [char] right under a paragraph's text makes a heading of it instead: dashes do. */
    fun isSetextChar(char: Char): Boolean = char == SETEXT_CHAR

    /** Whether [text] opens an embed at [startIndex], wiki or Markdown: `![[file]]`, `![alt](path)`. */
    fun opensEmbed(text: CharSequence, startIndex: Int = 0): Boolean =
        text.startsWith(prefix = EMBED_OPEN, startIndex = startIndex)

    /** Whether [text] may hold a wiki embed: the cheap check before reading its links. */
    fun mayHoldWikiEmbed(text: CharSequence): Boolean = MarkdownPatterns.WIKI_EMBED_OPEN in text
}
