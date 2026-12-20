package app.notekea.core.domain.markdown

/**
 * The marks of Markdown and Obsidian that Notekea reads and writes, named once and shared by the formatter, the list
 * keys, the editor's highlighting and the finders, so they always agree on what a fence, a tag or a list item is.
 */
object MarkdownSyntax {
    const val HEADING_MARK = "#"
    const val BOLD = "**"
    const val ITALIC = "*"
    const val ITALIC_CHAR = '*'
    const val BOLD_ITALIC = "***"
    const val STRIKETHROUGH = "~~"
    const val HIGHLIGHT = "=="
    const val INLINE_CODE = "`"

    /** A bulleted list item's marker; any of `-`, `*` and `+` is read as one. */
    const val BULLET = "- "

    /** An unchecked task's box after a list marker, and the characters a task's state can be. */
    const val TASK_BOX = "[ ] "
    const val TASK_BOX_OPEN = "["
    const val TASK_OPEN_STATE = ' '
    const val TASK_DONE_STATE = 'x'
    const val TASK_DONE_STATES = "xX"

    /** What follows a numbered item's number (`1.`); `)` is read too. */
    const val NUMBER_DELIMITER = "."
    const val QUOTE = "> "
    const val QUOTE_MARK = '>'
    const val FENCE = "```"

    /** A fence for code that holds [FENCE]: a run of tildes, which a run of backticks never closes. */
    const val TILDE_FENCE = "~~~~"
    const val QUERY_FENCE = FENCE + "query"
    const val DIVIDER = "---"
    const val TAG_MARK = "#"
    private const val TAG_MARK_CHAR = '#'

    /** What nests a tag under another: `flashcards/spanish`. */
    const val TAG_NEST = "/"

    // Where a word starts that is no tag's name, and where a word ends: no letter, digit, `_` or tag mark before it,
    // no letter, digit or `_` after it.
    private const val UNTAGGED_WORD_START = "(?<![\\p{L}\\p{N}_$TAG_MARK])"
    private const val WORD_END = "(?![\\p{L}\\p{N}_])"
    const val WIKI_LINK_OPEN = "[["
    const val WIKI_LINK_CLOSE = "]]"

    /** Between a wiki link's target and its label (`[[Note|label]]`). */
    const val LINK_LABEL_SEPARATOR = "|"
    const val LINK_LABEL_SEPARATOR_ESCAPED = "\\|"
    const val LINK_LABEL_SEPARATOR_CHAR = '|'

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

    /** A callout's type, between [CALLOUT_OPEN] and [CALLOUT_CLOSE]: no space nor bracket (`tip`, `my-type`). */
    const val CALLOUT_TYPE_PATTERN = "[^\\]\\s]+"

    /** A callout's type in its brackets: `[!tip]`. */
    const val CALLOUT_TAG_PATTERN = "\\[!$CALLOUT_TYPE_PATTERN]"

    /** A callout's header after its quote's marks, the one rule for every reader: `[!type]`, then `+` or `-`. */
    const val CALLOUT_HEADER_PATTERN = "$CALLOUT_TAG_PATTERN[+-]?"

    /** What starts a table row and separates its cells. */
    const val TABLE_COLUMN = "|"
    const val TABLE_ROW_START = "| "
    const val TABLE_CELL_SEPARATOR = " | "
    const val TABLE_ROW_END = " |"
    const val TABLE_DIVIDER_CELL = "---"

    /**
     * The indentation and quote marks (`> `) that open a line, before its list marker or its text. Every reader of a
     * line's start goes through it, with [LIST_MARKER_PATTERN], [HEADING], [LIST_ITEM] and [TASK_LINE], so the editor,
     * the finders and the chat read a line alike.
     */
    const val QUOTE_PREFIX_PATTERN = "[ \\t]*(?:>[ \\t]*)*"
    val QUOTE_PREFIX = Regex(pattern = "^$QUOTE_PREFIX_PATTERN")

    /**
     * A quote's marks as the views draw them, the editor's highlighting and the rendered list: up to three spaces, then
     * each `>` with at most one space between them and one after, as CommonMark reads a block quote.
     */
    val QUOTE_MARKS = Regex(pattern = "^\\s{0,3}>(?:\\s?>)*\\s?")

    /** A callout's header where a quote's text starts, and the blanks after it: group 1 holds its tag (`[!tip]`). */
    val CALLOUT_OPENING = Regex(pattern = "^($CALLOUT_TAG_PATTERN)[+-]?(?:[ \\t]+|$)")

    /** A list item's marker: `-`, `*` or `+`, or one to nine digits and `.` or `)`, as CommonMark reads it. */
    const val LIST_MARKER_PATTERN = "(?:[-*+]|\\d{1,9}[.)])"

    /** One to six `#` and a space or tab, opening the line: a heading. Group 1 holds its marks, group 2 its text. */
    val HEADING = Regex(pattern = "^(#{1,6})[ \\t]+(.*)")

    /**
     * A list item, also in a quote, and its marks as they show: group 1 holds its prefix ([QUOTE_PREFIX]), 2 its
     * marker, 3 the spaces or tabs after it and 4 a task's box with the spaces after it, when it has one.
     */
    val LIST_ITEM = Regex(
        pattern = "^($QUOTE_PREFIX_PATTERN)($LIST_MARKER_PATTERN)([ \\t]+)(\\[[ xX]][ \\t]+)?"
    )

    /**
     * A task, as Obsidian reads it: a list item, also in a quote or a callout, whose text starts with `[ ]`, `[x]` or
     * `[X]` and a space or the line's end. Group 1 holds its state.
     */
    val TASK_LINE = Regex(
        pattern = "^$QUOTE_PREFIX_PATTERN$LIST_MARKER_PATTERN[ \\t]+\\[([ xX])](?=[ \\t]|$)"
    )

    /** A thematic break (a rule): three or more `-`, `*` or `_` alone, spaces between them allowed. */
    val RULE_LINE =
        Regex(pattern = "^[ \\t]{0,3}(?:(?:-[ \\t]*){3,}|(?:\\*[ \\t]*){3,}|(?:_[ \\t]*){3,})$")

    /** The opening or closing line of a fenced code block: up to three spaces, then three or more ` or ~. */
    val FENCE_LINE = Regex(pattern = "^\\s{0,3}(`{3,}(?![^`]*`)|~{3,})")

    /** A tag's name: letters, digits, `_`, `-` and `/`, not only digits. */
    const val TAG_NAME_PATTERN = "[\\p{L}\\p{N}_/-]*[\\p{L}_/-][\\p{L}\\p{N}_/-]*"
    val TAG_NAME = Regex(pattern = TAG_NAME_PATTERN)

    /**
     * A `#tag` in text, its name in group 1: a `#` not after a letter, digit, `#`, `/`, `&`, `)`, `"`, `\` or `=`,
     * where it is the anchor of an address or a link's target rather than a tag.
     */
    val TAG = Regex(pattern = "(?<![\\w#/&)\"\\\\=])#($TAG_NAME_PATTERN)")

    /**
     * A tag's name as it is written, with its mark or without: `#trip` and `trip` are both `trip`. With
     * [isEveryMarkCut], every mark at either end goes, as a model may write a tag it names (`##trip`, `trip#`).
     */
    fun tagNameOf(written: String, isEveryMarkCut: Boolean = false): String = if (isEveryMarkCut) {
        written.trim { it == TAG_MARK_CHAR }
    } else {
        written.removePrefix(prefix = TAG_MARK)
    }

    /** Whether [word] is written as a tag: its mark, then a name (`#trip`; `#` alone is none). */
    fun isTagWritten(word: String): Boolean =
        word.length > TAG_MARK.length && word.startsWith(prefix = TAG_MARK)

    /** Whether [text] is the tag [name] alone, its mark written once, in any case (`#Flashcards`). */
    fun isOnlyTag(text: String, name: String): Boolean {
        val word = text.trim()
        val isNamed = tagNameOf(written = word).equals(other = name, ignoreCase = true)
        return isTagWritten(word = word) && isNamed
    }

    /** Whether the tag [name] is [wanted] or nested under it (`flashcards/spanish`), whatever their case. */
    fun isTagUnder(name: String, wanted: String): Boolean =
        name.equals(other = wanted, ignoreCase = true) ||
            name.startsWith(prefix = wanted + TAG_NEST, ignoreCase = true)

    /** [words] written alone, in any case and in no tag: "dune" in "Dune's", never in "#dune" nor in "dunes". */
    fun wordsAlone(words: String): Regex = Regex(
        pattern = UNTAGGED_WORD_START + Regex.escape(literal = words) + WORD_END,
        option = RegexOption.IGNORE_CASE
    )

    /** Whether [text] opens a wiki link, closed or not (`see [[Garden plan`): what a model writes as a link. */
    fun opensWikiLink(text: String): Boolean = WIKI_LINK_OPEN in text

    /** Whether [line] may hold a tag, the cheap check before [TAG]: it holds a tag's mark somewhere. */
    fun mayHoldTag(line: String): Boolean = TAG_MARK in line
}
