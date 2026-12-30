package app.notekea.architecture

internal object MarkdownTokens {
    fun of(text: String, isAnchored: Boolean = false): List<String> {
        val written = inText(text, isAnchored)
        return (written + inRegex(text, isAnchored)).distinct()
    }

    /** A lone pipe opens a row only when read from the start (`startsWith("|")`), not when compared. */
    fun inText(
        text: String,
        isAnchored: Boolean = false,
        isPipeAlone: Boolean = false
    ): List<String> {
        val lines = text.split('\n')
        val first = listOfNotNull(lines.first().takeIf { isAnchored })
        val rest = lines.drop(n = 1).map { it.trimStart(' ', '\t') }

        val underline = first.filter { SETEXT_LINE.matches(it) }.map { "===" }

        return first.flatMap { headTokens(it, isPipeAlone) } +
            rest.flatMap { headTokens(it, false) } +
            underline +
            anywhere(text)
    }

    fun inRegex(pattern: String, isAnchored: Boolean = false): List<String> {
        val read = runCatching {
            RegexText.normalized(pattern)
        }.getOrNull() ?: return emptyList()

        val ways = alternativesOf("${RegexText.GROUP_START}$read${RegexText.GROUP_END}")
        val isLineEnding = isAnchored || RegexText.isLineEnding(pattern)

        val tokens = ways.flatMap { way ->
            val pieces = way.split(RegexText.LINE_START)

            val heads = listOfNotNull(pieces.first().takeIf { isAnchored }) +
                pieces.drop(n = 1).map { it.trimStart(' ', '\t') }

            heads.flatMap { head ->
                headTokens(head = head, isPipeAlone = true) +
                    lineTokens(head, isLineEnding)
            } + anywhere(way.replace(RegexText.LINE_START, '\n'))
        }

        val rest = listOfNotNull(
            "#".takeIf {
                RegexText.TAG_BOUNDARY in read
            },
            "===".takeIf {
                val decoded = RegexText.decoded(pattern)
                SETEXT_RUN.containsMatchIn(if (isAnchored) "^$decoded" else decoded)
            }
        )

        return tokens + rest
    }

    private fun alternativesOf(read: String): List<String> {
        val open = read.indexOf(RegexText.GROUP_START)

        if (open < 0) {
            return listOf(read.replace(RegexText.OR.toString(), ""))
        }

        val close = closeOf(read, open)
        val before = read.substring(0, open)
        val rest = read.substring(minOf(close + 1, read.length))

        val inner = read.substring(open + 1, close)

        return splitOuter(inner = inner)
            .flatMap { alternativesOf(before + it + rest) }
            .take(MAX_WAYS)
    }

    private fun closeOf(read: String, open: Int): Int {
        var depth = 0

        for (at in open until read.length) {
            if (read[at] == RegexText.GROUP_START) depth++
            if (read[at] == RegexText.GROUP_END) depth--
            if (depth == 0) return at
        }

        return read.length
    }

    private fun splitOuter(inner: String): List<String> {
        val parts = mutableListOf<String>()
        var depth = 0
        var start = 0

        inner.forEachIndexed { at, char ->
            if (char == RegexText.GROUP_START) depth++
            if (char == RegexText.GROUP_END) depth--

            if (char == RegexText.OR && depth == 0) {
                parts += inner.substring(start, at)
                start = at + 1
            }
        }

        return parts + inner.substring(start)
    }

    private fun headTokens(head: String, isPipeAlone: Boolean): List<String> = listOfNotNull(
        "list".takeIf { LIST_MARKER.containsMatchIn(head) },
        "|".takeIf {
            head.startsWith("|") && (isPipeAlone || head.length > 1)
        }
    )

    private fun lineTokens(line: String, isLineEnding: Boolean): List<String> {
        val run = line.trimEnd(' ', '\t')
        if (!isLineEnding || run.isEmpty()) return emptyList()

        return listOfNotNull(
            "---".takeIf {
                run.all { it == '-' }
            },
            "===".takeIf {
                run.all { it == '=' }
            }
        )
    }

    private fun anywhere(text: String): List<String> = HELD.filter {
        it in text
    } + listOfNotNull(
        "==".takeIf { HIGHLIGHT.containsMatchIn(text) },
        "#".takeIf { HASH.containsMatchIn(text) },
        ">".takeIf { QUOTE.containsMatchIn(text) },
        "`".takeIf {
            '`' in text
        },
        "box".takeIf { BOX.containsMatchIn(text) },
        "---".takeIf { RULE.containsMatchIn(text) },
        "|0".takeIf { EMBED_WIDTH.containsMatchIn(text) }
    )

    private const val MAX_WAYS = 64

    private val HELD = listOf("[[", "]]", "](", "![", "[!", "~~", "**", "__")

    // A highlight's `==` touches its words, unlike an operator's or a padding's (`={0,2}`).
    private val HIGHLIGHT = Regex("==[\\p{L}\\p{N}\u0005]|[\\p{L}\\p{N}\u0005]==")
    private val SETEXT_LINE = Regex(" {0,3}={3,}[ \\t]*")

    private val HASH = Regex("#(?!!)")

    // A quote's `>`: not `>=`, `=>`, `>>`, `->`, a regex group name's end, nor between blanks.
    private val QUOTE = Regex("(?<!\\(\\?<\\w{1,32}|[-=>])(?:(?<! )>|>(?! ))(?![=>])")

    private val LIST_MARKER = Regex("^(?:[-*+\u000F]|\\d{1,9}[.)])[ \\t]")

    private val RULE = Regex("-{3}|\\*{3}|_{3}|\u000F{3}")

    private val BOX = Regex("\\[[ xX]]|\\[[^\\]\\n]][ \\t]|[-*+\u000F][ \\t]\\[[^\\]\\n]]")

    private val EMBED_WIDTH = Regex("\\|[ \\t]*\\d")

    // A repeated `=` run is a setext underline only where a line opens, not padding (`={0,2}`).
    private val SETEXT_RUN = Regex(
        "(?:(?<!\\\\)\\^|\\\\[nAR]|\n)(?:[ \\t]|\\\\[sh]|[*+?]|\\{\\d*,?\\d*})*(?:==?[+*{]|===)"
    )
}
