package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.time.CalendarDate

/** How frontmatter values are written and read back: quoting, list items and the words YAML gives a type. */
internal object YamlValues {
    const val COMMENT_MARK = "#"
    const val FALSE = "false"
    const val INLINE_CLOSE = "]"
    const val INLINE_OPEN = "["
    const val ITEM_MARK = "-"
    const val TRUE = "true"
    private const val APOSTROPHE = '\''
    private const val ESCAPE = '\\'
    private const val FLOW_INDICATORS = ",[]{}"
    private const val ITEM_SEPARATOR = ','
    private const val ITEM_STARTS = "[,"
    private const val KEY_END = ':'
    private const val QUOTE = '"'
    private const val QUOTES = "'\""
    private const val SPECIAL_STARTS = "-?:,[]{}#&*!|>'\"%@`"
    private val SPECIAL_PARTS = listOf(": ", " #")
    private val TRUE_OR_FALSE = setOf(TRUE, FALSE)
    private val YES_OR_NO = TRUE_OR_FALSE + setOf("yes", "no", "on", "off")
    private val TYPED_WORDS = YES_OR_NO + setOf("null", "~")
    val BLOCK_SCALARS = setOf("|", ">", "|-", ">-", "|+", ">+")
    val LIST_KEYS = setOf("tags", "aliases", "cssclasses", "tag", "alias")
    val NUMBER = Regex("-?\\d+(\\.\\d+)?")

    /** What YAML reads as a timestamp: a date, alone or with a time and a zone. */
    private val DATE_LIKE = Regex(
        "${CalendarDate.ISO_PATTERN}([Tt ]\\d{2}:\\d{2}(:\\d{2}(\\.\\d+)?)?\\s*(Z|[+-]\\d{2}(:?\\d{2})?)?)?"
    )

    /**
     * Whether [text] is true or false, or a day with its time or none: a value that is no word. "No" is one, which may
     * say that there is none.
     */
    fun isBooleanOrMoment(text: String): Boolean = text.lowercase() in TRUE_OR_FALSE || DATE_LIKE.matches(text)

    /** Whether YAML reads [text] as a yes or a no: its own words, the same whatever language the note is in. */
    fun isYesOrNo(text: String): Boolean = text.lowercase() in YES_OR_NO

    fun isComment(line: String): Boolean = line.trimStart().startsWith(COMMENT_MARK)

    /**
     * [text], a value with the space before it, trimmed and without its comment (" draft # for now" is "draft", " # for
     * now" nothing): a `#` after a space and outside quotes starts one, as YAML reads it.
     */
    fun withoutComment(text: String): String {
        var quote: Char? = null
        var index = 0

        while (index < text.length) {
            val char = text[index]

            // `''` inside single quotes is one apostrophe, not the end of the quote.
            val isDoubledApostrophe =
                quote == APOSTROPHE &&
                    char == APOSTROPHE &&
                    text.getOrNull(index = index + 1) == APOSTROPHE

            // Only double quotes have escapes, and `\\` is one of them: read otherwise, `'C:\'` and `"C:\\"` never
            // close, and their comment stays in the value.
            val isEscape = quote == QUOTE && char == ESCAPE

            when {
                isDoubledApostrophe || isEscape -> {
                    index++
                }

                quote != null -> {
                    if (char == quote) quote = null
                }

                opensQuote(text, index) -> {
                    quote = char
                }

                char == COMMENT_MARK.first() &&
                    index > 0 &&
                    text[index - 1].isWhitespace() -> {
                    return text.substring(0, index).trim()
                }
            }

            index++
        }

        return text.trim()
    }

    /**
     * Whether [index] is a quote opening a value: at the value's start or an inline list item's, so the apostrophe in
     * "Don't" is text.
     */
    private fun opensQuote(text: String, index: Int): Boolean {
        if (text[index] !in QUOTES) return false
        val before = text.substring(0, index).trimEnd()
        return before.isEmpty() || before.last() in ITEM_STARTS
    }

    fun isQuoted(text: String): Boolean =
        text.length >= 2 &&
            text.first() == text.last() &&
            (text.first() == QUOTE || text.first() == APOSTROPHE)

    /** Its escapes undone. */
    fun unquoted(text: String): String = when {
        !isQuoted(text) -> text
        text.first() == APOSTROPHE -> text.substring(1, text.lastIndex).replace("''", "'")
        else -> YamlEscapes.decoded(text.substring(1, text.lastIndex))
    }

    /** `[a, "b c"]` as its items. */
    fun inlineItems(text: String): List<String> = scalarItems(
        text.removePrefix(prefix = INLINE_OPEN).removeSuffix(INLINE_CLOSE)
    )

    /** A block list's [line] as its item, still quoted, without the comment after it. */
    fun itemOf(line: String): String = withoutComment(line.trimStart().removePrefix(ITEM_MARK))

    /** Each item of a list [block] as written, by its value: its quotes and the comment on its line included. */
    fun writtenItems(block: FrontmatterBlocks.Block): Map<String, String> {
        val inline = block.inlineList ?: block.inlineValue

        if (inline.isNotEmpty()) {
            return rawItems(
                inline.removePrefix(prefix = INLINE_OPEN).removeSuffix(INLINE_CLOSE)
            ).associateBy { unquoted(it) }
        }

        return block
            .continuation
            .filter { it.trimStart().startsWith(ITEM_MARK) }
            .associate { unquoted(itemOf(it)) to it.trimStart().removePrefix(ITEM_MARK).trim() }
            .filterKeys { it.isNotEmpty() }
    }

    /** `a, b` as its items. */
    fun scalarItems(text: String): List<String> = rawItems(text = text)
        .map {
            unquoted(it)
        }.filter { it.isNotEmpty() }

    /** Split only outside quotes; a quote opens only at an item's start, so the apostrophe in `it's` is text. */
    private fun rawItems(text: String): List<String> {
        val items = mutableListOf<String>()
        var itemStart = 0
        var quote: Char? = null
        var index = 0

        while (index < text.length) {
            val char = text[index]
            val opensQuote = char in QUOTES && isBlankBetween(text, itemStart, index)

            when {
                quote == null && char == ITEM_SEPARATOR -> {
                    items += text.substring(itemStart, index)
                    itemStart = index + 1
                }

                quote == null -> {
                    if (opensQuote) quote = char
                }

                quote == QUOTE && char == ESCAPE -> {
                    index++
                }

                char == quote &&
                    text.getOrNull(index = index + 1) == APOSTROPHE &&
                    quote == APOSTROPHE -> {
                    index++
                }

                char == quote -> {
                    quote = null
                }
            }

            index++
        }

        items += text.substring(itemStart)

        return items.map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun isBlankBetween(
        text: String,
        start: Int,
        end: Int
    ): Boolean = (start until end).all { text[it].isWhitespace() }

    /**
     * [text] as an inline list item, quoted when a comma, bracket or brace would break it: `see [[Note]]` bare is no
     * YAML.
     */
    fun writtenInline(text: String, quote: Char? = null): String = written(
        text,
        quote ?: QUOTE.takeIf {
            text.any {
                it in FLOW_INDICATORS
            }
        }
    )

    /**
     * As it is when that reads back the same, else quoted. [quote] keeps the quotes a property already had, even where
     * none are needed.
     */
    fun written(text: String, quote: Char? = null): String {
        if (quote == null && !needsQuotes(text)) return text

        val fitsApostrophes = quote == APOSTROPHE && !YamlEscapes.needsEscapes(text)

        return if (fitsApostrophes) {
            APOSTROPHE + text.replace("'", "''") + APOSTROPHE
        } else {
            QUOTE + YamlEscapes.encoded(text) + QUOTE
        }
    }

    private fun needsQuotes(text: String): Boolean = text.isNotEmpty() && (
        text != text.trim() ||
            text.lowercase() in TYPED_WORDS ||
            NUMBER.matches(text) ||
            NUMBER_LIKE.matches(text) ||
            DATE_LIKE.matches(text) ||
            text.first() in SPECIAL_STARTS ||
            SPECIAL_PARTS.any { it in text } ||
            text.last() == KEY_END ||
            YamlEscapes.needsEscapes(text)
    )

    // What a YAML reader takes for a number though NUMBER does not: "+34600111222", "1e5", ".5", ".inf", "0x1F".
    private val NUMBER_LIKE = Regex(
        "[+-]?(\\d[\\d_]*(\\.\\d*)?([eE][+-]?\\d+)?|\\.\\d+([eE][+-]?\\d+)?|\\.(inf|nan)|" +
            "0x[0-9a-f]+|0o[0-7]+)",
        RegexOption.IGNORE_CASE
    )
}
