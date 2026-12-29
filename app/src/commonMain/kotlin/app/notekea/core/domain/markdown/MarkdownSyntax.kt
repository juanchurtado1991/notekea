package app.notekea.core.domain.markdown

import app.notekea.core.domain.StringPatterns

/** Markdown and Obsidian marks, named once so every reader and writer agrees on them. */
object MarkdownSyntax {
    const val HEADING_MARK = "#"
    const val BOLD = "**"
    const val ITALIC = "*"
    const val ITALIC_CHAR = '*'
    const val BOLD_ITALIC = "***"
    const val STRIKETHROUGH = "~~"
    const val HIGHLIGHT = "=="
    const val INLINE_CODE = "`"

    /** Any of `-`, `*` and `+` is read as one. */
    const val BULLET = "- "

    /** An unchecked task's box, and the characters a task's state can be. */
    const val TASK_BOX = "[ ] "
    const val TASK_BOX_OPEN = "["
    const val TASK_OPEN_STATE = ' '
    const val TASK_DONE_STATE = 'x'
    const val TASK_DONE_STATES = "xX"

    /** `)` is read too. */
    const val NUMBER_DELIMITER = "."
    const val QUOTE = "> "
    const val QUOTE_MARK = '>'
    const val FENCE = "```"

    /** A run of tildes, which a backtick run never closes. */
    const val TILDE_FENCE = "~~~~"
    const val QUERY_FENCE = FENCE + "query"
    const val DIVIDER = "---"
    const val TAG_MARK = "#"
    private const val TAG_MARK_CHAR = '#'

    const val TAG_NEST = "/"

    private const val NO_EMOJI_MARK = "[^${StringPatterns.EMOJI_MARKS}]"

    // Where a word starts that is no tag's name, and where a word ends: no letter, digit, `_` or tag mark before it,
    // no letter, digit or `_` after it.
    private const val UNTAGGED_WORD_START = "(?<![\\p{L}\\p{M}\\p{N}_$TAG_MARK&&$NO_EMOJI_MARK])"
    private const val WORD_END = "(?![\\p{L}\\p{M}\\p{N}_])"
    const val WIKI_LINK_OPEN = "[["
    const val WIKI_LINK_CLOSE = "]]"

    const val LINK_LABEL_SEPARATOR = "|"
    const val LINK_LABEL_SEPARATOR_ESCAPED = "\\|"
    const val LINK_LABEL_SEPARATOR_CHAR = '|'

    /** [link] for a table's cell: its `|` escaped, so the row keeps its columns. */
    fun inCell(link: String): String = link.replace(LINK_LABEL_SEPARATOR, LINK_LABEL_SEPARATOR_ESCAPED)

    /** After a link's note, a heading (`#`) or a block (`^`) inside it. */
    const val HEADING_ANCHOR_CHAR = '#'
    const val BLOCK_ANCHOR_CHAR = '^'
    const val LINK_TEXT_OPEN = "["
    const val LINK_TEXT_CLOSE = "]"
    const val LINK_TARGET_OPEN = "("
    const val LINK_TARGET_CLOSE = ")"

    /** A callout's header: `[!type]`, `-` after it to start folded. */
    const val CALLOUT_OPEN = "[!"
    const val CALLOUT_CLOSE = "]"
    const val CALLOUT_FOLDED = "-"

    /** No space nor bracket (`tip`, `my-type`). */
    const val CALLOUT_TYPE_PATTERN = "[^\\]\\s]+"

    const val CALLOUT_TAG_PATTERN = "\\[!$CALLOUT_TYPE_PATTERN]"

    /** After a quote's marks: `[!type]`, then `+` or `-`. */
    const val CALLOUT_HEADER_PATTERN = "$CALLOUT_TAG_PATTERN[+-]?"

    const val TABLE_COLUMN = "|"
    const val TABLE_ROW_START = "| "
    const val TABLE_CELL_SEPARATOR = " | "
    const val TABLE_ROW_END = " |"
    const val TABLE_DIVIDER_CELL = "---"

    /** The indentation and quote marks that open a line, before its list marker or its text. */
    const val QUOTE_PREFIX_PATTERN = "[ \\t]*(?:>[ \\t]*)*+"
    val QUOTE_PREFIX = Regex("^$QUOTE_PREFIX_PATTERN")

    /**
     * A quote's marks as CommonMark reads them: up to three spaces, then each `>` with at most one space between and
     * after.
     */
    val QUOTE_MARKS = Regex("^\\s{0,3}>(?:\\s?>)*+\\s?")

    /** A callout's header where a quote's text starts, and the blanks after it: group 1 holds its tag (`[!tip]`). */
    val CALLOUT_OPENING = Regex("^($CALLOUT_TAG_PATTERN)[+-]?(?:[ \\t]+|$)")

    /** `-`, `*` or `+`, or one to nine digits and `.` or `)`, as CommonMark reads it. */
    const val LIST_MARKER_PATTERN = "(?:[-*+]|\\d{1,9}[.)])"

    /** Group 1 holds its marks, group 2 its text. */
    val HEADING = Regex("^(#{1,6})[ \\t]+(.*)")

    /**
     * A list item, also in a quote: group 1 holds its prefix, 2 its marker, 3 the blanks after it and 4 a task's box
     * with the blanks after it.
     */
    val LIST_ITEM = Regex(
        "^($QUOTE_PREFIX_PATTERN)($LIST_MARKER_PATTERN)([ \\t]+)(\\[[ xX]][ \\t]+)?"
    )

    /**
     * A task as Obsidian reads it, also in a quote or callout: `[ ]`, `[x]` or `[X]` then a blank or the line's end.
     * Group 1 holds its state.
     */
    val TASK_LINE = Regex(
        "^$QUOTE_PREFIX_PATTERN$LIST_MARKER_PATTERN[ \\t]+\\[([ xX])](?=[ \\t]|$)"
    )

    /** Three or more `-`, `*` or `_` alone, spaces between them allowed. */
    val RULE_LINE = Regex("^[ \\t]{0,3}(?:(?:-[ \\t]*){3,}+|(?:\\*[ \\t]*){3,}+|(?:_[ \\t]*){3,}+)$")

    /** Up to three spaces, then three or more ` or ~. */
    val FENCE_LINE = Regex("^\\s{0,3}(`{3,}(?![^`]*`)|~{3,})")

    /** Letters with their marks (the vowels of Hindi or Thai), digits, `_`, `-` and `/`, not only digits. */
    const val TAG_NAME_PATTERN = "(?!\\p{M})[\\p{L}\\p{M}\\p{N}_/-]*[\\p{L}_/-][\\p{L}\\p{M}\\p{N}_/-]*"
    val TAG_NAME = Regex(TAG_NAME_PATTERN)

    /**
     * A `#tag`, its name in group 1; a `#` after a letter, digit, `#`, `/`, `&`, `)`, `"`, `\` or `=` is an anchor or
     * link target instead.
     */
    val TAG = Regex("(?<![\\w#/&)\"\\\\=])#($TAG_NAME_PATTERN)")

    /** `#trip` and `trip` are both `trip`. With [isEveryMarkCut], every mark at either end goes (`##trip`, `trip#`). */
    fun tagNameOf(written: String, isEveryMarkCut: Boolean = false): String = if (isEveryMarkCut) {
        written.trim { it == TAG_MARK_CHAR }
    } else {
        written.removePrefix(TAG_MARK)
    }

    /** Its mark, then a name (`#trip`; `#` alone is none). */
    fun isTagWritten(word: String): Boolean = word.length > TAG_MARK.length && word.startsWith(TAG_MARK)

    /** Whether [text] is the tag [name] alone, its mark written once, in any case. */
    fun isOnlyTag(text: String, name: String): Boolean {
        val word = text.trim()
        val isNamed = tagNameOf(written = word).equals(name, true)
        return isTagWritten(word) && isNamed
    }

    /** Whether the tag [name] is [wanted] or nested under it, ignoring case. */
    fun isTagUnder(name: String, wanted: String): Boolean = name.equals(wanted, true) ||
        name.startsWith(wanted + TAG_NEST, true)

    /** [words] alone, in any case and in no tag: "dune" in "Dune's", never in "#dune" nor in "dunes". */
    fun wordsAlone(words: String): Regex = Regex(
        UNTAGGED_WORD_START + Regex.escape(words) + WORD_END,
        RegexOption.IGNORE_CASE
    )

    /** The cheap check before [TAG]. */
    fun mayHoldTag(line: String): Boolean = TAG_MARK in line
}
