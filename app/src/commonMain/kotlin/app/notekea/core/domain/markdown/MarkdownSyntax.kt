package app.notekea.core.domain.markdown

import app.notekea.core.domain.StringPatterns

object MarkdownSyntax {
    const val HEADING_MARK = "#"
    const val BOLD = "**"
    const val ITALIC = "*"
    const val ITALIC_CHAR = '*'
    const val BOLD_ITALIC = "***"
    const val STRIKETHROUGH = "~~"
    const val HIGHLIGHT = "=="
    const val INLINE_CODE = "`"

    const val BULLET = "- "

    const val TASK_BOX = "[ ] "
    const val TASK_BOX_OPEN = "["
    const val TASK_OPEN_STATE = ' '
    const val TASK_DONE_STATE = 'x'
    const val TASK_DONE_STATES = "xX"

    const val NUMBER_DELIMITER = "."
    const val QUOTE = "> "
    const val QUOTE_MARK = '>'
    const val FENCE = "```"

    const val TILDE_FENCE = "~~~~"
    const val QUERY_FENCE = FENCE + "query"
    const val DIVIDER = "---"
    const val TAG_MARK = "#"
    private const val TAG_MARK_CHAR = '#'

    const val TAG_NEST = "/"

    private const val NO_EMOJI_MARK = "[^${StringPatterns.EMOJI_MARKS}]"

    private const val UNTAGGED_WORD_START = "(?<![\\p{L}\\p{M}\\p{N}_$TAG_MARK&&$NO_EMOJI_MARK])"
    private const val WORD_END = "(?![\\p{L}\\p{M}\\p{N}_])"
    const val WIKI_LINK_OPEN = "[["
    const val WIKI_LINK_CLOSE = "]]"

    const val LINK_LABEL_SEPARATOR = "|"
    const val LINK_LABEL_SEPARATOR_ESCAPED = "\\|"
    const val LINK_LABEL_SEPARATOR_CHAR = '|'

    fun inCell(link: String): String = link.replace(LINK_LABEL_SEPARATOR, LINK_LABEL_SEPARATOR_ESCAPED)

    const val HEADING_ANCHOR_CHAR = '#'
    const val BLOCK_ANCHOR_CHAR = '^'
    const val LINK_TEXT_OPEN = "["
    const val LINK_TEXT_CLOSE = "]"
    const val LINK_TARGET_OPEN = "("
    const val LINK_TARGET_CLOSE = ")"

    const val CALLOUT_OPEN = "[!"
    const val CALLOUT_CLOSE = "]"
    const val CALLOUT_FOLDED = "-"

    const val CALLOUT_TYPE_PATTERN = "[^\\]\\s]+"

    const val CALLOUT_TAG_PATTERN = "\\[!$CALLOUT_TYPE_PATTERN]"

    const val CALLOUT_HEADER_PATTERN = "$CALLOUT_TAG_PATTERN[+-]?"

    const val TABLE_COLUMN = "|"
    const val TABLE_ROW_START = "| "
    const val TABLE_CELL_SEPARATOR = " | "
    const val TABLE_ROW_END = " |"
    const val TABLE_DIVIDER_CELL = "---"

    const val QUOTE_PREFIX_PATTERN = "[ \\t]*(?:>[ \\t]*)*+"
    val QUOTE_PREFIX = Regex("^$QUOTE_PREFIX_PATTERN")

    val QUOTE_MARKS = Regex("^\\s{0,3}>(?:\\s?>)*+\\s?")

    val CALLOUT_OPENING = Regex("^($CALLOUT_TAG_PATTERN)[+-]?(?:[ \\t]+|$)")

    const val LIST_MARKER_PATTERN = "(?:[-*+]|\\d{1,9}[.)])"

    val HEADING = Regex("^(#{1,6})[ \\t]+(.*)")

    val LIST_ITEM = Regex("^($QUOTE_PREFIX_PATTERN)($LIST_MARKER_PATTERN)([ \\t]+)(\\[[ xX]][ \\t]+)?")

    val TASK_LINE = Regex("^$QUOTE_PREFIX_PATTERN$LIST_MARKER_PATTERN[ \\t]+\\[([ xX])](?=[ \\t]|$)")

    val RULE_LINE = Regex("^[ \\t]{0,3}(?:(?:-[ \\t]*){3,}+|(?:\\*[ \\t]*){3,}+|(?:_[ \\t]*){3,}+)$")

    val FENCE_LINE = Regex("^\\s{0,3}(`{3,}(?![^`]*`)|~{3,})")

    const val TAG_NAME_PATTERN = "(?!\\p{M})[\\p{L}\\p{M}\\p{N}_/-]*[\\p{L}_/-][\\p{L}\\p{M}\\p{N}_/-]*"
    val TAG_NAME = Regex(TAG_NAME_PATTERN)

    /** A `#` after a letter, digit, `#`, `/`, `&`, `)`, `"`, `\` or `=` is an anchor or link, not a tag. */
    val TAG = Regex("(?<![\\w#/&)\"\\\\=])#($TAG_NAME_PATTERN)")

    fun tagNameOf(written: String, isEveryMarkCut: Boolean = false): String = if (isEveryMarkCut) {
        written.trim { it == TAG_MARK_CHAR }
    } else {
        written.removePrefix(TAG_MARK)
    }

    fun isTagWritten(word: String): Boolean = word.length > TAG_MARK.length && word.startsWith(TAG_MARK)

    fun isOnlyTag(text: String, name: String): Boolean {
        val word = text.trim()
        val isNamed = tagNameOf(written = word).equals(name, true)
        return isTagWritten(word) && isNamed
    }

    fun isTagUnder(name: String, wanted: String): Boolean = name.equals(wanted, true) ||
        name.startsWith(wanted + TAG_NEST, true)

    fun wordsAlone(words: String): Regex = Regex(
        UNTAGGED_WORD_START + Regex.escape(words) + WORD_END,
        RegexOption.IGNORE_CASE
    )

    fun mayHoldTag(line: String): Boolean = TAG_MARK in line
}
