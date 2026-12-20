package app.notekea.architecture

/**
 * The Markdown grammar's tokens a literal's value holds ([GrammarCopies]), read as a text and as a regex: `#`, `>`, a
 * backtick, `~~`, `**`, `__`, `==`, a link's or embed's brackets, a box, a rule, an embed's width, a setext run, and
 * what opens a line (a list's marker, a table's pipe) or is a whole line (a run of `-` or `=`) where a line is read.
 */
internal object MarkdownTokens {
    /** The tokens of [text], read as written and as the text it matches as a regex ([RegexText]). */
    fun of(text: String, isAnchored: Boolean = false): List<String> {
        val written = inText(text = text, isAnchored = isAnchored)
        return (written + inRegex(pattern = text, isAnchored = isAnchored)).distinct()
    }

    /**
     * The tokens of [text] as written: what opens a line, where a line in it opens, or where [text] does when the read
     * [isAnchored] there (`startsWith`, `==`); a split or a search finds `* ` anywhere, at no line's start. A pipe
     * alone opens a row where a call reads from the start ([isPipeAlone]: `startsWith("|")`), not where it is compared.
     */
    fun inText(
        text: String,
        isAnchored: Boolean = false,
        isPipeAlone: Boolean = false
    ): List<String> {
        val lines = text.split('\n')
        val first = listOfNotNull(lines.first().takeIf { isAnchored })
        val rest = lines.drop(n = 1).map { it.trimStart(' ', '\t') }

        // A setext underline read from a line's start: `startsWith("===")`, `l == "====="`.
        val underline = first.filter { SETEXT_LINE.matches(input = it) }.map { "===" }

        return first.flatMap { headTokens(head = it, isPipeAlone = isPipeAlone) } +
            rest.flatMap { headTokens(head = it, isPipeAlone = false) } +
            underline +
            anywhere(text = text)
    }

    /**
     * The tokens of the text [pattern] matches, its every way, each alternative taken: `(-|1.) ` is `- ` and `1. `.
     * A line's opening is read past `^`, `\n`, `\A` or `\R`, or at the start when the call [isAnchored] it (`matches`).
     */
    fun inRegex(pattern: String, isAnchored: Boolean = false): List<String> {
        val read = runCatching {
            RegexText.normalized(pattern = pattern)
        }.getOrNull() ?: return emptyList()

        val ways = alternativesOf(read = "${RegexText.GROUP_START}$read${RegexText.GROUP_END}")
        val isLineEnding = isAnchored || RegexText.isLineEnding(pattern = pattern)

        val tokens = ways.flatMap { way ->
            val pieces = way.split(RegexText.LINE_START)

            val heads = listOfNotNull(pieces.first().takeIf { isAnchored }) +
                pieces.drop(n = 1).map { it.trimStart(' ', '\t') }

            heads.flatMap { head ->
                headTokens(head = head, isPipeAlone = true) +
                    lineTokens(line = head, isLineEnding = isLineEnding)
            } + anywhere(text = way.replace(RegexText.LINE_START, '\n'))
        }

        val rest = listOfNotNull(
            "#".takeIf {
                RegexText.TAG_BOUNDARY in read
            },
            "===".takeIf {
                val decoded = RegexText.decoded(pattern = pattern)
                SETEXT_RUN.containsMatchIn(input = if (isAnchored) "^$decoded" else decoded)
            }
        )

        return tokens + rest
    }

    private fun alternativesOf(read: String): List<String> {
        val open = read.indexOf(char = RegexText.GROUP_START)

        if (open < 0) {
            return listOf(
                read.replace(
                    oldValue = RegexText.OR.toString(),
                    newValue = ""
                )
            )
        }

        val close = closeOf(read = read, open = open)
        val before = read.substring(startIndex = 0, endIndex = open)
        val rest = read.substring(startIndex = minOf(close + 1, read.length))

        val inner = read.substring(
            startIndex = open + 1,
            endIndex = close
        )

        return splitOuter(inner = inner)
            .flatMap { alternativesOf(read = before + it + rest) }
            .take(n = MAX_WAYS)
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
                parts += inner.substring(startIndex = start, endIndex = at)
                start = at + 1
            }
        }

        return parts + inner.substring(startIndex = start)
    }

    // What opens a line: a list's marker, a table's pipe (alone only in a regex: a `'|'` alone is any pipe).
    private fun headTokens(head: String, isPipeAlone: Boolean): List<String> = listOfNotNull(
        "list".takeIf { LIST_MARKER.containsMatchIn(input = head) },
        "|".takeIf {
            head.startsWith(prefix = "|") && (isPipeAlone || head.length > 1)
        }
    )

    // A whole line of `-` or `=`, a rule's or a setext heading's underline: `^ {0,3}-+[ \t]*$`.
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
        "==".takeIf { HIGHLIGHT.containsMatchIn(input = text) },
        "#".takeIf { HASH.containsMatchIn(input = text) },
        ">".takeIf { QUOTE.containsMatchIn(input = text) },
        "`".takeIf {
            '`' in text
        },
        "box".takeIf { BOX.containsMatchIn(input = text) },
        "---".takeIf { RULE.containsMatchIn(input = text) },
        "|0".takeIf { EMBED_WIDTH.containsMatchIn(input = text) }
    )

    private const val MAX_WAYS = 64

    // Held as written: a link's and an embed's brackets, a callout's, and the inline formats' pairs.
    private val HELD = listOf("[[", "]]", "](", "![", "[!", "~~", "**", "__")

    // A highlight's `==` touching its words (`==x`, `x==`), never an operator's (` == `, `endsWith("==")`) nor a
    // padding's (`={0,2}`); a word a regex reads (`\w`) is [RegexText.OTHER].
    private val HIGHLIGHT = Regex(pattern = "==[\\p{L}\\p{N}\u0005]|[\\p{L}\\p{N}\u0005]==")
    private val SETEXT_LINE = Regex(pattern = " {0,3}={3,}[ \\t]*")

    // A `#` that is no shebang's (`#!`).
    private val HASH = Regex(pattern = "#(?!!)")

    // A `>` that is no `>=`, `=>`, `>>`, arrow's (`->`) or regex group name's end (`(?<year>`), nor one between blanks.
    private val QUOTE = Regex(pattern = "(?<!\\(\\?<\\w{1,32}|[-=>])(?:(?<! )>|>(?! ))(?![=>])")

    // `-`, `*`, `+` or an ordered marker opening a line, a blank after it.
    private val LIST_MARKER = Regex(pattern = "^(?:[-*+\u000F]|\\d{1,9}[.)])[ \\t]")

    private val RULE = Regex(pattern = "-{3}|\\*{3}|_{3}|\u000F{3}")

    // A task's box; any one character between brackets before a blank (`[1] `, `\[(.)\] `) or after a marker.
    private val BOX =
        Regex(pattern = "\\[[ xX]]|\\[[^\\]\\n]][ \\t]|[-*+\u000F][ \\t]\\[[^\\]\\n]]")

    // An embed's width after its `|`: `![[map.png|300]]`.
    private val EMBED_WIDTH = Regex(pattern = "\\|[ \\t]*\\d")

    // A run of `=` a regex repeats where a line opens, as a setext underline, read decoded ([RegexText.decoded]):
    // `^=+`, `^\s*={3,}`, `\n==*`; a run elsewhere is a padding's or an operator's (`[A-Za-z0-9+/]+={0,2}`).
    private val SETEXT_RUN = Regex(
        pattern = "(?:(?<!\\\\)\\^|\\\\[nAR]|\n)(?:[ \\t]|\\\\[sh]|[*+?]|\\{\\d*,?\\d*})*(?:==?[+*{]|===)"
    )
}
