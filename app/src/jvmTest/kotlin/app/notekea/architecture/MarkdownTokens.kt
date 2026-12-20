package app.notekea.architecture

/**
 * The Markdown grammar's tokens a literal's value holds ([GrammarCopies]), read as a text and as a regex: `#`, `>`, a
 * backtick, `~~`, a link's or embed's brackets, a task's box, a rule, a list's marker opening a line, a setext run.
 */
internal object MarkdownTokens {
    /** The tokens of [text], read as written and read as the text it matches as a regex ([RegexText]). */
    fun of(text: String): List<String> = (inText(text = text) + inRegex(pattern = text)).distinct()

    /** The tokens of [text] as written: a list's marker where the text or a line in it opens. */
    fun inText(text: String): List<String> {
        val lines = text.split('\n')
        val heads = listOf(lines.first()) + lines.drop(n = 1).map { it.trimStart(' ', '\t') }
        return heads.flatMap { headTokens(head = it) } + anywhere(text = text)
    }

    /** The tokens of the text [pattern] matches, its every way, each alternative taken: `(-|1.) ` is `- ` and `1. `. */
    fun inRegex(pattern: String): List<String> {
        val read = runCatching {
            RegexText.normalized(pattern = pattern)
        }.getOrNull() ?: return emptyList()

        val ways = alternativesOf(read = "${RegexText.GROUP_START}$read${RegexText.GROUP_END}")

        val tokens = ways.flatMap { way ->
            val pieces = way.split(RegexText.LINE_START)

            val heads = listOf(pieces.first()) + pieces.drop(n = 1).map { it.trimStart(' ', '\t') }

            heads.flatMap {
                headTokens(head = it)
            } + anywhere(text = way.replace(RegexText.LINE_START, '\n'))
        }

        val rest = listOfNotNull(
            "#".takeIf {
                RegexText.TAG_BOUNDARY in read
            },
            "===".takeIf { SETEXT_RUN.containsMatchIn(input = pattern) }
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

    private fun headTokens(head: String): List<String> = listOfNotNull(
        "list".takeIf { LIST_MARKER.containsMatchIn(input = head) }
    )

    private fun anywhere(text: String): List<String> = HELD.filter {
        it in text
    } + listOfNotNull(
        "#".takeIf {
            '#' in text
        },
        ">".takeIf { QUOTE.containsMatchIn(input = text) },
        "`".takeIf {
            '`' in text
        },
        "~~".takeIf {
            "~~" in text
        },
        "box".takeIf { BOX.containsMatchIn(input = text) },
        "---".takeIf { RULE.containsMatchIn(input = text) },
        "list".takeIf { LIST_CLASS.containsMatchIn(input = text) }
    )

    private const val MAX_WAYS = 64
    private val HELD = listOf("[[", "]]", "](", "![", "[!")

    // A `>` that is no `>=`, no arrow's (`->`, `-->`) and no end of a regex's group name (`(?<year>`).
    private val QUOTE = Regex(pattern = "(?<!\\(\\?<\\w{1,32}|-)>(?!=)")

    // `-`, `*`, `+` or an ordered marker opening a line, a blank after it.
    private val LIST_MARKER = Regex(pattern = "^(?:[-*+\u000F]|\\d{1,9}[.)])[ \\t]")

    // A class or an alternation of list markers, a blank after it, anywhere.
    private val LIST_CLASS = Regex(pattern = "\u000F[ \\t]")
    private val RULE = Regex(pattern = "-{3}|\\*{3}|_{3}|\u000F{3}")

    // A task's box, or any one character between brackets before a blank (`[1] `, `\[(.)\] `).
    private val BOX = Regex(pattern = "\\[[ xX]]|\\[[^\\]\\n]][ \\t]")

    // A run of `=` a regex repeats, as a setext underline: `=+`, `={3,}`, `==*`.
    private val SETEXT_RUN = Regex(pattern = "(?<![?<])==?[+{]|==\\*")
}
