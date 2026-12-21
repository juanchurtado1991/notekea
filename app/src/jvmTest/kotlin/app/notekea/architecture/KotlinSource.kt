package app.notekea.architecture

/** A piece of a literal: its text, or the code of a template's expression (`${…}`, `$name`) at [start] until [end]. */
internal sealed interface LiteralPart {
    data class Text(val text: String) : LiteralPart

    data class Code(
        val start: Int,
        val end: Int
    ) : LiteralPart
}

/** A string or char literal of Kotlin source: where it is, and its parts as the program sees them. */
internal data class SourceLiteral(
    val start: Int,
    val end: Int,
    val parts: List<LiteralPart>
)

/** A token of [KotlinSource.code]: a literal, a name, a number or a symbol, at [start] until [end]. */
internal data class SourceToken(
    val start: Int,
    val end: Int,
    val text: String,
    val literal: SourceLiteral? = null,
    val isLineStart: Boolean = false
) {
    val isName: Boolean get() = literal == null && (text.first().isLetter() || text.first() == '_')
}

// A literal's text is decoded (`"\\d"` and `"""\d"""` alike); a template's expression stays code, read as code.

/**
 * Kotlin source read for its literals and tokens ([MarkdownGrammarTest]): [code] is the source with its comments and
 * the text of its literals blanked, every offset kept; the code of a literal's templates stays readable.
 */
internal class KotlinSource(private val source: String) {
    private val blanked = source.toCharArray()
    private val found = mutableListOf<SourceLiteral>()

    val code: String
    val literals: List<SourceLiteral>
    private val literalAt: Map<Int, SourceLiteral>

    /** The tokens of the whole source, outside the literals' templates. */
    val tokens: List<SourceToken>

    init {
        codeFrom(index = 0, isTemplate = false)
        code = blanked.concatToString()
        literals = found.sortedBy { it.start }
        literalAt = literals.associateBy { it.start }
        tokens = tokensOf(start = 0, end = source.length)
    }

    /** The line [offset] is on, counted from 1. */
    fun lineAt(offset: Int): Int = source.take(n = offset).count { it == '\n' } + 1

    /** The tokens of the code from [start] until [end], a literal one token. */
    fun tokensOf(start: Int, end: Int): List<SourceToken> {
        val read = mutableListOf<SourceToken>()
        var at = start
        var isLineStart = true

        while (at < end) {
            val literal = literalAt[at]
            val char = code[at]

            val next = when {
                literal != null -> {
                    literal.end
                }

                char.isWhitespace() -> {
                    at + 1
                }

                char.isLetterOrDigit() || char == '_' -> {
                    wordEnd(at = at)
                }

                char == '`' -> {
                    code.indexOf(
                        char = '`',
                        startIndex = at + 1
                    ) + 1
                }

                else -> {
                    at + symbolLength(at = at)
                }
            }

            val isToken = literal != null || !char.isWhitespace()
            if (char == '\n') isLineStart = true

            if (isToken) {
                read += SourceToken(at, next, source.substring(at, next), literal, isLineStart)
                isLineStart = false
            }

            at = maxOf(next, at + 1)
        }

        return read
    }

    private fun isWordChar(char: Char): Boolean = char.isLetterOrDigit() || char == '_'

    private fun wordEnd(at: Int): Int {
        var end = at
        while (code.getOrNull(index = end)?.let(::isWordChar) == true) end++
        return end
    }

    // A symbol that ends in a word's char ends a word there too: `!in` of `x !in y`, not of `!inside`.
    private fun symbolLength(at: Int): Int = SYMBOLS.firstOrNull {
        val next = code.getOrNull(index = at + it.length)

        val isWordAfter =
            isWordChar(char = it.last()) &&
                next != null &&
                isWordChar(char = next)

        code.startsWith(prefix = it, startIndex = at) && !isWordAfter
    }?.length ?: 1

    // Code from [index] to the end, or to the `}` that closes a template's expression; the index after it.
    private fun codeFrom(index: Int, isTemplate: Boolean): Int {
        var at = index
        var depth = 0

        while (at < source.length) {
            val char = source[at]

            when {
                source.startsWith(prefix = "//", startIndex = at) -> {
                    at = lineCommentEnd(start = at)
                }

                source.startsWith(prefix = "/*", startIndex = at) -> {
                    at = blockCommentEnd(start = at)
                }

                source.startsWith(prefix = RAW, startIndex = at) -> {
                    at = raw(start = at)
                }

                char == '"' -> {
                    at = quoted(start = at)
                }

                char == '\'' -> {
                    at = character(start = at)
                }

                // A name in backticks may hold a quote of its own (`a line's marks`).
                char == '`' -> {
                    at = source.indexOf(
                        char = '`',
                        startIndex = at + 1
                    ).let {
                        if (it < 0) source.length else it + 1
                    }
                }

                char == '}' &&
                    isTemplate &&
                    depth == 0 -> {
                    return at + 1
                }

                else -> {
                    if (char == '{') depth++
                    if (char == '}') depth--
                    at++
                }
            }
        }

        return at
    }

    private fun lineCommentEnd(start: Int): Int {
        val found = source.indexOf(char = '\n', startIndex = start)
        val end = if (found < 0) source.length else found
        blank(from = start, to = end)
        return end
    }

    // Kotlin's block comments nest.
    private fun blockCommentEnd(start: Int): Int {
        var at = start
        var depth = 0

        while (at < source.length) {
            when {
                source.startsWith(prefix = "/*", startIndex = at) -> {
                    depth++
                    at += 2
                }

                source.startsWith(prefix = "*/", startIndex = at) -> {
                    depth--
                    at += 2
                    if (depth == 0) break
                }

                else -> {
                    at++
                }
            }
        }

        blank(from = start, to = at)
        return at
    }

    private fun raw(start: Int): Int {
        val parts = Parts()
        var at = start + RAW.length

        while (isInRaw(at = at)) {
            at = if (source[at] == '$') {
                template(at = at, parts = parts)
            } else {
                parts.char(source[at], at)
            }
        }

        // `""""` ends a raw string with a quote of its own.
        while (source.startsWith(prefix = "$RAW\"", startIndex = at)) {
            parts.char('"', at)
            at++
        }

        return literal(
            start = start,
            end = at + RAW.length,
            parts = parts
        )
    }

    private fun isInRaw(at: Int): Boolean =
        at < source.length && !source.startsWith(prefix = RAW, startIndex = at)

    // A quoted string ends at its quote, or at the line's end when it is left open.
    private fun isInQuoted(at: Int): Boolean = at < source.length && source[at] !in QUOTED_ENDS

    private fun quoted(start: Int): Int {
        val parts = Parts()
        var at = start + 1

        while (isInQuoted(at = at)) {
            at = when (source[at]) {
                '\\' -> escape(at = at, parts = parts)
                '$' -> template(at = at, parts = parts)
                else -> parts.char(source[at], at)
            }
        }

        return literal(
            start = start,
            end = at + 1,
            parts = parts
        )
    }

    private fun character(start: Int): Int {
        val parts = Parts()
        val isEscaped = source[start + 1] == '\\'

        val at = if (isEscaped) {
            escape(
                at = start + 1,
                parts = parts
            )
        } else {
            parts.char(source[start + 1], start + 1)
        }

        return literal(
            start = start,
            end = at + 1,
            parts = parts
        )
    }

    private fun escape(at: Int, parts: Parts): Int {
        val escaped = source[at + 1]

        if (escaped == 'u') {
            val code = source.substring(
                startIndex = at + 2,
                endIndex = at + UNICODE_END
            )

            parts.char(code.toInt(radix = HEX).toChar(), at, length = UNICODE_END)
            return at + UNICODE_END
        }

        parts.char(ESCAPES[escaped] ?: escaped, at, length = 2)
        return at + 2
    }

    // `${…}` or `$name`, kept as code; a `$` alone is itself.
    private fun template(at: Int, parts: Parts): Int {
        if (source.startsWith(prefix = "\${", startIndex = at)) {
            val end = codeFrom(
                index = at + 2,
                isTemplate = true
            )

            parts.code(
                start = at + 2,
                end = end - 1
            )

            return end
        }

        val name = NAME.matchAt(
            input = source,
            index = at + 1
        ) ?: return parts.char('$', at)

        parts.code(
            start = at + 1,
            end = at + 1 + name.value.length
        )

        return at + 1 + name.value.length
    }

    private fun literal(start: Int, end: Int, parts: Parts): Int {
        found += SourceLiteral(
            start = start,
            end = end,
            parts = parts.done()
        )

        parts.textSpans.forEach {
            blank(
                from = it.first,
                to = it.last + 1
            )
        }

        blank(
            from = start,
            to = start + 1
        )

        blank(
            from = end - 1,
            to = end
        )

        return end
    }

    private fun blank(from: Int, to: Int) {
        (from until minOf(to, blanked.size)).forEach {
            if (blanked[it] != '\n') blanked[it] = ' '
        }
    }

    // A literal's parts as they are read: its text, and where that text is written, to be blanked.
    private class Parts {
        private val read = mutableListOf<LiteralPart>()
        private val text = StringBuilder()
        val textSpans = mutableListOf<IntRange>()

        fun char(char: Char, at: Int, length: Int = 1): Int {
            text.append(char)
            textSpans += at until at + length
            return at + 1
        }

        fun code(start: Int, end: Int) {
            flush()
            read += LiteralPart.Code(start = start, end = end)
        }

        fun done(): List<LiteralPart> {
            flush()
            return read.toList()
        }

        private fun flush() {
            if (text.isNotEmpty()) read += LiteralPart.Text(text = text.toString())
            text.clear()
        }
    }

    companion object {
        private const val RAW = "\"\"\""
        private const val QUOTED_ENDS = "\"\n"
        private const val HEX = 16
        private const val UNICODE_END = 6
        private val NAME = Regex(pattern = "[A-Za-z_][A-Za-z0-9_]*")
        private val SYMBOLS =
            listOf("?.", "!!", "==", "!=", "->", "&&", "||", "::", "<=", ">=", "!in", "?:")

        private val ESCAPES = mapOf(
            't' to '\t',
            'n' to '\n',
            'r' to '\r',
            'b' to '\b',
            '0' to '\u0000'
        )
    }
}
