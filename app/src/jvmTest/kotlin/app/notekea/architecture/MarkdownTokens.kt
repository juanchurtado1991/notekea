package app.notekea.architecture

/**
 * The Markdown tokens a text or a regex looks for ([GrammarCopies]): a heading's or a tag's `#`, a quote's `>`, a
 * list's marker and a rule's `---` where a line opens; `[[`, `]]`, `](`, `![`, `[!`, a fence, a task's box and a tag
 * anywhere, and in a regex a rule's dashes too.
 */
internal object MarkdownTokens {
    /** The tokens [text] holds, where a line opens in it ([isAnchored]: at its start too) or anywhere. */
    fun inText(text: String, isAnchored: Boolean): List<String> {
        val lines = text.split('\n')
        val heads = if (isAnchored) lines else lines.drop(n = 1)

        return (
            heads.flatMap { headTokens(head = it.trimStart(' ', '\t')) } + anywhere(text = text)
            ).distinct()
    }

    /** The tokens [pattern] looks for, read as the text it matches; with [isWhole], it matches a whole line. */
    fun inRegex(pattern: String, isWhole: Boolean): List<String> {
        val grouped = RegexText.normalized(pattern = pattern)

        val read = grouped.filterNot {
            it == RegexText.GROUP_START || it == RegexText.GROUP_END
        }

        val pieces = grouped.split(RegexText.LINE_START)
        val heads = if (isWhole) pieces else pieces.drop(n = 1)

        val starts = heads.flatMap { piece ->
            alternativesOf(read = untilAlternative(piece = piece)).flatMap {
                headTokens(head = it.trimStart(' '))
            }
        }

        val rules = listOfNotNull(
            "---".takeIf {
                RULE in read
            },
            "tag".takeIf {
                RegexText.TAG_BOUNDARY in read
            }
        )

        return (starts + anywhere(text = read) + rules).distinct()
    }

    // The piece of a regex a line's start opens, up to the alternative after it: `#` of `^#|x`.
    private fun untilAlternative(piece: String): String {
        var depth = 0

        piece.forEachIndexed { at, char ->
            when (char) {
                RegexText.GROUP_START -> {
                    depth++
                }

                RegexText.GROUP_END -> {
                    depth--
                }

                RegexText.OR -> {
                    if (depth <= 0) {
                        return piece.substring(startIndex = 0, endIndex = at)
                    }
                }
            }
        }

        return piece
    }

    // Each way [read] may be matched, every alternative of each group taken: `(-|1.) ` is `- ` and `1. `.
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
        val rest = read.substring(startIndex = minOf(close + 1, read.length))

        return splitOuter(
            inner = read.substring(
                startIndex = open + 1,
                endIndex = close
            )
        )
            .flatMap {
                alternativesOf(read = read.substring(startIndex = 0, endIndex = open) + it + rest)
            }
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

    /**
     * The tokens of characters looked for together (`setOf('-', '*')`): two list markers or more are a list's, a
     * backtick and a tilde a fence's.
     */
    fun inChars(texts: List<String>, isAnchored: Boolean): List<String> {
        val markers = texts.filter {
            it.length == 1 && it in LIST_MARKERS
        }.distinct()

        val isList = isAnchored && markers.size >= 2

        val isFenceSet = texts.all {
            it.length == 1 && it in FENCE_CHARS
        }

        val isFence = isFenceSet && FENCE_CHARS.all { it.toString() in texts }

        return (
            texts.flatMap {
                inText(text = it, isAnchored = isAnchored)
            } + listOfNotNull("list".takeIf { isList }, "fence".takeIf { isFence })
            )
            .distinct()
    }

    private fun headTokens(head: String): List<String> = listOfNotNull(
        "#".takeIf { head.startsWith(prefix = "#") },
        ">".takeIf {
            head.startsWith(prefix = ">") && !head.startsWith(prefix = ">=")
        },
        "list".takeIf { LIST_MARKER.containsMatchIn(input = head) },
        "---".takeIf { head.startsWith(prefix = "---") }
    )

    private fun anywhere(text: String): List<String> = HELD.filter {
        it in text
    } + listOfNotNull(
        "fence".takeIf { FENCE.containsMatchIn(input = text) },
        "box".takeIf { BOX.containsMatchIn(input = text) },
        "tag".takeIf { TAG.containsMatchIn(input = text) }
    )

    private const val LIST_MARKERS = "-*+"
    private const val FENCE_CHARS = "`~"
    private const val MAX_WAYS = 64
    private val HELD = listOf("[[", "]]", "](", "![", "[!")
    private val LIST_MARKER = Regex(pattern = "^(?:[-*+]|\\d{1,9}[.)])[ \\t]")
    private val FENCE = Regex(pattern = "`{3}|~{3}")
    private const val RULE = "---"

    // A `#` that opens a word: a letter, a regex's class or escape, or a value only known when the app runs.
    private val TAG = Regex(pattern = "(?<![\\p{L}\\p{N}_&])#[\\p{L}\u0005\u0000]")

    // A box of a task's states, or of any one character before a blank (`\[(.)\] `).
    private val BOX = Regex(pattern = "\\[[ xX]]|\\[\u0005] ")
}
