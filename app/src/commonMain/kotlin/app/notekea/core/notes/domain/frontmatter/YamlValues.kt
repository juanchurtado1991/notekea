package app.notekea.core.notes.domain.frontmatter

import app.notekea.core.domain.time.CalendarDate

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

    private val DATE_LIKE = Regex(
        "${CalendarDate.ISO_PATTERN}([Tt ]\\d{2}:\\d{2}(:\\d{2}(\\.\\d+)?)?\\s*(Z|[+-]\\d{2}(:?\\d{2})?)?)?"
    )

    fun isBooleanOrMoment(text: String): Boolean = text.lowercase() in TRUE_OR_FALSE || DATE_LIKE.matches(text)

    fun isYesOrNo(text: String): Boolean = text.lowercase() in YES_OR_NO

    fun isComment(line: String): Boolean = line.trimStart().startsWith(COMMENT_MARK)

    /** A `#` after a space, outside quotes, starts a comment, as YAML reads it. */
    fun withoutComment(text: String): String {
        var quote: Char? = null
        var index = 0

        while (index < text.length) {
            val char = text[index]

            val isDoubledApostrophe =
                quote == APOSTROPHE &&
                    char == APOSTROPHE &&
                    text.getOrNull(index = index + 1) == APOSTROPHE

            // Only double quotes have escapes: read otherwise, 'C:\' never closes.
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

    /** A quote opens only at a value's or list item's start, so the apostrophe in "Don't" is text. */
    private fun opensQuote(text: String, index: Int): Boolean {
        if (text[index] !in QUOTES) return false
        val before = text.substring(0, index).trimEnd()
        return before.isEmpty() || before.last() in ITEM_STARTS
    }

    fun isQuoted(text: String): Boolean =
        text.length >= 2 &&
            text.first() == text.last() &&
            (text.first() == QUOTE || text.first() == APOSTROPHE)

    fun unquoted(text: String): String = when {
        !isQuoted(text) -> text
        text.first() == APOSTROPHE -> text.substring(1, text.lastIndex).replace("''", "'")
        else -> YamlEscapes.decoded(text.substring(1, text.lastIndex))
    }

    fun inlineItems(text: String): List<String> = scalarItems(
        text.removePrefix(prefix = INLINE_OPEN).removeSuffix(INLINE_CLOSE)
    )

    fun itemOf(line: String): String = withoutComment(line.trimStart().removePrefix(ITEM_MARK))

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

    fun scalarItems(text: String): List<String> = rawItems(text = text)
        .map {
            unquoted(it)
        }.filter { it.isNotEmpty() }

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

    fun writtenInline(text: String, quote: Char? = null): String = written(
        text,
        quote ?: QUOTE.takeIf {
            text.any {
                it in FLOW_INDICATORS
            }
        }
    )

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

    // A YAML reader takes these as numbers though NUMBER does not: "+34600111222", "1e5", ".inf", "0x1F".
    private val NUMBER_LIKE = Regex(
        "[+-]?(\\d[\\d_]*(\\.\\d*)?([eE][+-]?\\d+)?|\\.\\d+([eE][+-]?\\d+)?|\\.(inf|nan)|" +
            "0x[0-9a-f]+|0o[0-7]+)",
        RegexOption.IGNORE_CASE
    )
}
