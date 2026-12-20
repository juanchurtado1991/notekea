package app.notekea.architecture

/** A string or char literal of Kotlin source: where it is, and its text as the program sees it. */
internal data class SourceLiteral(
    val start: Int,
    val end: Int,
    val text: String
)

// Each literal's text is decoded (`"\\d"` and `"""\d"""` alike), a template's part read as [TEMPLATE].

/**
 * Kotlin source read for its literals ([MarkdownGrammarTest]): [code] is the source with its comments and the insides
 * of its literals blanked, every offset kept, so a call around a literal is found by its brackets.
 */
internal class KotlinSource(private val source: String) {
    private val blanked = source.toCharArray()
    private val found = mutableListOf<SourceLiteral>()

    val code: String
    val literals: List<SourceLiteral>

    init {
        codeFrom(index = 0, isTemplate = false)
        code = blanked.concatToString()
        literals = found.toList()
    }

    /** The line [offset] is on, counted from 1. */
    fun lineAt(offset: Int): Int = source.take(n = offset).count { it == '\n' } + 1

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
        val text = StringBuilder()
        var at = start + RAW.length

        while (isInRaw(at = at)) {
            at = if (source[at] == '$') {
                template(at = at, text = text)
            } else {
                text.append(source[at])
                at + 1
            }
        }

        // `""""` ends a raw string with a quote of its own.
        while (source.startsWith(prefix = "$RAW\"", startIndex = at)) {
            text.append('"')
            at++
        }

        val inside = start + RAW.length until at

        return literal(
            start = start,
            inside = inside,
            end = at + RAW.length,
            text = text
        )
    }

    private fun isInRaw(at: Int): Boolean =
        at < source.length && !source.startsWith(prefix = RAW, startIndex = at)

    // A quoted string ends at its quote, or at the line's end when it is left open.
    private fun isInQuoted(at: Int): Boolean = at < source.length && source[at] !in QUOTED_ENDS

    private fun quoted(start: Int): Int {
        val text = StringBuilder()
        var at = start + 1

        while (isInQuoted(at = at)) {
            at = when (source[at]) {
                '\\' -> {
                    escape(at = at, text = text)
                }

                '$' -> {
                    template(at = at, text = text)
                }

                else -> {
                    text.append(source[at])
                    at + 1
                }
            }
        }

        return literal(
            start = start,
            inside = start + 1 until at,
            end = at + 1,
            text = text
        )
    }

    private fun character(start: Int): Int {
        val text = StringBuilder()

        val at = if (source[start + 1] == '\\') {
            escape(
                at = start + 1,
                text = text
            )
        } else {
            start + 2
        }

        if (text.isEmpty()) text.append(source[start + 1])

        return literal(
            start = start,
            inside = start + 1 until at,
            end = at + 1,
            text = text
        )
    }

    private fun escape(at: Int, text: StringBuilder): Int {
        val escaped = source[at + 1]

        if (escaped == 'u') {
            val code = source.substring(
                startIndex = at + 2,
                endIndex = at + UNICODE_END
            )

            text.append(code.toInt(radix = HEX).toChar())
            return at + UNICODE_END
        }

        text.append(ESCAPES[escaped] ?: escaped)
        return at + 2
    }

    // `${…}` or `$name`, read as [TEMPLATE]; a `$` alone is itself.
    private fun template(at: Int, text: StringBuilder): Int {
        if (source.startsWith(prefix = "\${", startIndex = at)) {
            text.append(TEMPLATE)

            return codeFrom(
                index = at + 2,
                isTemplate = true
            )
        }

        val name = NAME.matchAt(
            input = source,
            index = at + 1
        )

        text.append(if (name == null) '$' else TEMPLATE)
        return at + 1 + (name?.value?.length ?: 0)
    }

    private fun literal(start: Int, inside: IntRange, end: Int, text: CharSequence): Int {
        found += SourceLiteral(
            start = start,
            end = end,
            text = text.toString()
        )

        blank(
            from = inside.first,
            to = inside.last + 1
        )

        return end
    }

    private fun blank(from: Int, to: Int) {
        (from until minOf(to, blanked.size)).forEach {
            if (blanked[it] != '\n') blanked[it] = ' '
        }
    }

    companion object {
        const val TEMPLATE = '\u0000'
        private const val RAW = "\"\"\""
        private const val QUOTED_ENDS = "\"\n"
        private const val HEX = 16
        private const val UNICODE_END = 6
        private val NAME = Regex(pattern = "[A-Za-z_][A-Za-z0-9_]*")

        private val ESCAPES = mapOf(
            't' to '\t',
            'n' to '\n',
            'r' to '\r',
            'b' to '\b',
            '0' to '\u0000'
        )
    }
}
